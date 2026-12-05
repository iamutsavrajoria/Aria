package com.aria.music.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.aria.music.MainActivity

/**
 * Launcher icons the user can pick from. Each entry is an <activity-alias> in the manifest
 * (named [alias], relative to the app's root package); exactly one alias is enabled at a time.
 * To add an icon: add the alias + mipmap resources, add an entry here and in AppIconSettingsScreen.
 */
enum class AppIconType(val alias: String) {
  DEFAULT("MainActivityAlias"),
  PRISM("IconAliasPrism"),
  GOLD("IconAliasGold"),
  DUSK("IconAliasDusk"),
  FROST("IconAliasFrost"),
  AURORA("IconAliasAurora"),
  SAKURA("IconAliasSakura"),
  SUMMIT("IconAliasSummit"),
  PULSE("IconAliasPulse"),
  CHROME("IconAliasChrome"),
}

object IconUtils {
  fun setIcon(context: Context, iconType: AppIconType) {
    val pm = context.packageManager
    val rootPackage = MainActivity::class.java.name.substringBeforeLast('.')
    // Enable the chosen alias first so the app always has a launcher entry.
    val ordered = listOf(iconType) + AppIconType.entries.filter { it != iconType }
    ordered.forEach { type ->
      pm.setComponentEnabledSetting(
        ComponentName(context, "$rootPackage.${type.alias}"),
        if (type == iconType) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
      )
    }
  }
}
