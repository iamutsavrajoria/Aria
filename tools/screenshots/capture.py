#!/usr/bin/env python3
"""Drives the debug app on an emulator and saves a screenshot of each screen.

A screen that cannot be reached is listed in report.md instead of stopping the run.
"""
import hashlib
import os
import re
import shlex
import subprocess
import time
import traceback
import urllib.parse
import xml.etree.ElementTree as ET

PKG = "com.aria.music.debug"
MAIN = f"{PKG}/com.aria.music.MainActivity"
GALLERY = f"{PKG}/com.aria.music.debug.WidgetGalleryActivity"
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "output")
QUERY = "Arijit Singh"

done, failed = [], []
size = [1080, 2400]


def adb(*args, binary=False, timeout=60):
    result = subprocess.run(["adb", *args], capture_output=True, timeout=timeout)
    return result.stdout if binary else result.stdout.decode("utf-8", "replace")


def shell(command, **kw):
    return adb("shell", command, **kw)


def nodes():
    for _ in range(3):
        shell("rm -f /sdcard/ui.xml")
        shell("uiautomator dump /sdcard/ui.xml")
        xml = shell("cat /sdcard/ui.xml")
        if xml.startswith("<?xml"):
            break
        time.sleep(2)
    else:
        return []
    found = []
    for node in ET.fromstring(xml).iter("node"):
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node.get("bounds")))
        label = node.get("text") or node.get("content-desc") or ""
        found.append((label, (x1 + x2) // 2, (y1 + y2) // 2, node.get("package")))
    return found


def find(*labels, exact=True):
    current = nodes()
    for wanted in labels:
        for label, x, y, _ in current:
            if (label.lower() == wanted.lower()) if exact else (wanted.lower() in label.lower()):
                return x, y
    return None


def tap_at(x, y, wait=2.5):
    shell(f"input tap {int(x)} {int(y)}")
    time.sleep(wait)


def tap(*labels, wait=2.5, exact=True):
    spot = find(*labels, exact=exact)
    if spot:
        tap_at(*spot, wait=wait)
    return bool(spot)


def hold(x, y, wait=2.5):
    shell(f"input swipe {int(x)} {int(y)} {int(x)} {int(y)} 900")
    time.sleep(wait)


def swipe(x1, y1, x2, y2, wait=2.0):
    w, h = size
    shell(f"input swipe {int(w * x1)} {int(h * y1)} {int(w * x2)} {int(h * y2)} 350")
    time.sleep(wait)


def back(wait=1.5):
    shell("input keyevent 4")
    time.sleep(wait)


def clear_popups():
    """Closes boxes that would cover a screenshot: emulator "not responding" and the app's update offer."""
    for _ in range(3):
        if not (tap("Wait", wait=2) or tap("Don't show again", wait=2)):
            return


def alive():
    return PKG in shell("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'")


def launch(wait=8):
    shell(f"am start -W -n {MAIN}")
    time.sleep(wait)


def go(route, wait=4):
    if not alive():
        launch()
    adb("logcat", "-c")
    shell(f"am start -n {MAIN} --es shot_route {shlex.quote(route)}")
    time.sleep(wait)
    clear_popups()
    # Never photograph a screen under another screen's name: the app has to confirm it moved.
    if f"ok {route}" not in adb("logcat", "-d", "-s", "ShotRoute"):
        raise RuntimeError(f"the app did not open {route}")


def shot(folder, name):
    os.makedirs(os.path.join(OUT, folder), exist_ok=True)
    png = adb("exec-out", "screencap", "-p", binary=True)
    with open(os.path.join(OUT, folder, name + ".png"), "wb") as f:
        f.write(png)
    done.append(f"{folder}/{name}")
    return hashlib.md5(png).hexdigest()


def scrolled(folder, name, pages=3):
    """One shot, then more while scrolling keeps changing the screen."""
    last = shot(folder, name)
    for page in range(2, pages + 1):
        swipe(0.5, 0.75, 0.5, 0.3)
        png = adb("exec-out", "screencap", "-p", binary=True)
        if hashlib.md5(png).hexdigest() == last:
            return
        last = shot(folder, f"{name}-{page}")


def step(label, fn):
    try:
        fn()
        if not alive():
            failed.append(f"{label}: the app closed or crashed")
            launch()
    except Exception as error:  # keep going, report it
        traceback.print_exc()
        failed.append(f"{label}: {error}")


def need(ok, what):
    if not ok:
        raise RuntimeError(f"could not find {what}")


def first_run(folder):
    launch(30)
    if find("Version v", exact=False):
        shot(folder, "update-available")
    clear_popups()
    shot(folder, "welcome")
    if not tap("Continue without signing in", wait=6):
        swipe(0.5, 0.8, 0.5, 0.3)
        if not tap("Continue without signing in", wait=6):
            raise SystemExit("stopped: could not get past the welcome screen")
    clear_popups()
    shot(folder, "pick-a-look")
    need(tap("Dark", wait=6), "the Dark choice")


ROUTES = [
    "home", "podcasts", "search_input", "library", "listen_together", "listen_together_from_topbar",
    "listen_together/chat", "history", "stats", "profile", "local_songs", "wrapped", "mood_and_genres",
    "account", "new_release", "charts_screen", "music_flow", "recognition", "recognition_history",
    "generate", "uptime", "update", "equalizer", "login", "blocked_artists", "disliked_songs",
    "home_row/pod_top_shows", "auto_playlist/liked", "auto_playlist/downloaded", "cache_playlist/cached",
    "top_playlist/50", "bottom_playlist/50", "ambient_settings", "settings", "settings/account",
    "settings/integrations", "settings/appearance", "settings/appearance/theme",
    "settings/appearance/haptics", "settings/appearance/app_icon", "settings/appearance/home_layout",
    "settings/appearance/font", "settings/appearance/liquidglass", "settings/listening_summary",
    "settings/content", "settings/ai", "settings/player", "settings/equalizer", "settings/privacy",
    "settings/backup_restore", "settings/music_flow", "settings/extensions", "settings/discord",
    "settings/lastfm", "settings/discord/experimental", "settings/spotify_import",
    "settings/integrations/listen_together", "settings/update", "settings/aria_connect",
    "settings/about", "settings/changelog", "settings/commits", "settings/navidrome_login",
    "settings/navidrome_dashboard", "settings/jellyfin_login", "settings/jellyfin_dashboard",
    "settings/spotify_login",
]


def routes(folder, wanted):
    for route in wanted:
        def capture(route=route):
            go(route, wait=7 if route in ("home", "podcasts", "charts_screen") else 4)
            name = re.sub(r"[^a-z0-9_]+", "-", route)
            long = route == "home" or route.startswith("settings")
            scrolled(folder, name, pages=6 if route == "home" else 3 if long else 2)
        step(f"{folder}/{route}", capture)


def search(chip=None):
    go("search/" + urllib.parse.quote(QUERY), wait=8)
    if chip:
        need(tap(chip, wait=5), f"the {chip} filter")


def first_result():
    return size[0] * 0.4, size[1] * 0.24


def detail_pages(folder):
    def results():
        search()
        shot(folder, "search-results")
    step(f"{folder}/search-results", results)

    for chip, name in (("Albums", "album"), ("Artists", "artist"), ("Community playlists", "online-playlist")):
        def open_it(chip=chip, name=name):
            search(chip)
            tap_at(*first_result(), wait=8)
            scrolled(folder, name, pages=3)
        step(f"{folder}/{name}", open_it)

        def menu(chip=chip, name=name):
            search(chip)
            hold(*first_result())
            shot(folder, f"menu-{name}")
            back()
        step(f"{folder}/menu-{name}", menu)


def player(folder):
    def play():
        search("Songs")
        hold(*first_result())
        shot(folder, "menu-song")
        back()
        tap_at(*first_result(), wait=12)
        shot(folder, "mini-player")
        go("home", wait=6)
        shot(folder, "home-with-mini-player")
    step(f"{folder}/mini-player", play)

    def now_playing():
        need(tap(QUERY, exact=False, wait=4), "the mini player")
        shot(folder, "now-playing")
    step(f"{folder}/now-playing", now_playing)

    for label, name in (("Queue", "queue"), ("Lyrics", "lyrics"), ("Sleep timer", "sleep-timer"), ("More", "player-menu")):
        def open_panel(label=label, name=name):
            need(tap(label, exact=False, wait=4), f"the {label} button")
            shot(folder, name)
            back()
        step(f"{folder}/{name}", open_panel)

    def queue_by_swipe():
        if f"{folder}/queue" not in done:
            swipe(0.5, 0.95, 0.5, 0.2, wait=3)
            shot(folder, "queue-swiped")
            back()
    step(f"{folder}/queue-swiped", queue_by_swipe)


def library_tabs(folder):
    for chip in ("Playlists", "Songs", "Albums", "Artists", "Podcasts"):
        def open_tab(chip=chip):
            go("library", wait=4)
            need(tap(chip), f"the {chip} tab")
            shot(folder, "library-" + chip.lower())
        step(f"{folder}/library-{chip.lower()}", open_tab)


def widgets():
    shell(f"appwidget grantbind --package {PKG} --user 0")
    index, count = 0, 1
    while index < count:
        adb("logcat", "-c")
        shell(f"am start -S -W -n {GALLERY} --ei index {index}")
        time.sleep(5)
        tap("Wait", wait=2)
        log = adb("logcat", "-d", "-s", "WidgetGallery")
        match = re.search(r"count=(\d+) name=\S*\.(\w+) bound=(\w+)", log)
        if not match:
            failed.append(f"widgets/{index}: did not load")
        else:
            count = int(match[1])
            shot("widgets", match[2])
            if match[3] != "true":
                failed.append(f"widgets/{match[2]}: the system refused to add it")
        index += 1


def set_screen(width, height, density):
    size[0], size[1] = width, height
    shell(f"wm size {width}x{height}")
    shell(f"wm density {density}")
    shell(f"am force-stop {PKG}")
    time.sleep(5)


def main():
    adb("wait-for-device")
    shell("settings put secure immersive_mode_confirmations confirmed")
    shell("cmd uimode night yes")
    shell("settings put global hide_error_dialogs 1")
    time.sleep(60)  # let the emulator finish starting up

    set_screen(1080, 2400, 420)
    first_run("phone")
    if os.path.exists(os.path.join(os.path.dirname(OUT), "quick")):
        # Short trial on a few screens of each kind before spending time on a full run.
        routes("phone", ["history", "stats", "settings", "settings/appearance", "search_input"])
        library_tabs("phone")
        detail_pages("phone")
        player("phone")
        return
    library_tabs("phone")
    routes("phone", ROUTES)
    detail_pages("phone")
    player("phone")
    step("widgets", widgets)

    set_screen(2560, 1600, 320)  # 1280 x 800 dp, landscape tablet
    launch(10)
    routes("tablet", [r for r in ROUTES if r not in ("login", "settings/spotify_login")])
    library_tabs("tablet")
    detail_pages("tablet")
    player("tablet")


if __name__ == "__main__":
    try:
        main()
    finally:
        os.makedirs(OUT, exist_ok=True)
        with open(os.path.join(OUT, "report.md"), "w") as report:
            report.write(f"# Screenshot run\n\nCaptured: {len(done)}\n\n## Not captured\n\n")
            report.write("\n".join(f"- {line}" for line in failed) or "- nothing")
            report.write("\n\n## Captured\n\n" + "\n".join(f"- {line}" for line in done) + "\n")
