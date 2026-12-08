package com.aria.music.ui.menu

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.music.innertube.YouTube
import com.music.innertube.utils.parseCookieString
import com.aria.music.LocalDatabase
import com.aria.music.R
import com.aria.music.constants.AddToPlaylistSortDescendingKey
import com.aria.music.constants.AddToPlaylistSortTypeKey
import com.aria.music.constants.InnerTubeCookieKey
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.flow.first
import com.aria.music.constants.ListThumbnailSize
import com.aria.music.constants.PlaylistSortType
import com.aria.music.db.entities.Playlist
import com.aria.music.ui.component.CreatePlaylistDialog
import com.aria.music.ui.component.DefaultDialog
import com.aria.music.ui.component.ListDialog
import com.aria.music.ui.component.ListItem
import com.aria.music.ui.component.PlaylistListItem
import com.aria.music.ui.component.SortHeader
import com.aria.music.utils.listItemShape
import com.aria.music.utils.rememberEnumPreference
import com.aria.music.utils.rememberPreference
import com.aria.music.viewmodels.PlaylistsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AddToPlaylistDialog(
  isVisible: Boolean,
  allowSyncing: Boolean = true,
  initialTextFieldValue: String? = null,
  onGetSong: suspend (Playlist) -> List<String>,
  onDismiss: () -> Unit,
  viewModel: PlaylistsViewModel = hiltViewModel(),
) {
  val database = LocalDatabase.current
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val (sortType, onSortTypeChange) =
    rememberEnumPreference(AddToPlaylistSortTypeKey, PlaylistSortType.NAME)
  val (sortDescending, onSortDescendingChange) =
    rememberPreference(AddToPlaylistSortDescendingKey, false)
  val playlists by viewModel.allPlaylists.collectAsState()
  val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
  val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }
  var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }

  var showDuplicateDialog by remember { mutableStateOf(false) }
  var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
  var songIds by remember { mutableStateOf<List<String>?>(null) }
  var duplicates by remember { mutableStateOf(emptyList<String>()) }
  var searchQuery by rememberSaveable { mutableStateOf("") }
  val (spotifySpDc) = rememberPreference(com.aria.music.constants.SpotifySpDcKey, "")
  val spotifyConnected = spotifySpDc.isNotBlank()
  // 0 = Aria (on this device), 1 = YouTube Music (synced), 2 = Spotify
  var tab by rememberSaveable { mutableStateOf(0) }
  var spotifyLists by remember {
    mutableStateOf<List<com.aria.music.spotify.models.SpotifyPlaylist>>(emptyList())
  }
  var spotifyLoading by remember { mutableStateOf(false) }
  LaunchedEffect(tab, spotifyConnected) {
    if (tab == 2 && spotifyConnected && spotifyLists.isEmpty()) {
      spotifyLoading = true
      val me = com.aria.music.spotify.Spotify.me().getOrNull()
      val myId = me?.id
      val myName = me?.displayName
      val all = com.aria.music.spotify.Spotify.myPlaylists(limit = 50).getOrNull()?.items.orEmpty()
      // Playlists you can change: yours (id, name or uri match), collaborative, or no owner info.
      // Spotify-made ones (Blend, Daily Mix, editorial) are never editable.
      fun spotifyMade(p: com.aria.music.spotify.models.SpotifyPlaylist): Boolean {
        val o = p.owner
        return o?.id.equals("spotify", true) ||
          p.name.contains("Blend", true) && p.collaborative.not() && o?.id != myId
      }
      fun mine(p: com.aria.music.spotify.models.SpotifyPlaylist): Boolean {
        val o = p.owner ?: return true
        return p.collaborative ||
          (myId != null && (o.id.equals(myId, true) || o.uri?.contains(myId, true) == true)) ||
          (!myName.isNullOrBlank() && o.displayName.equals(myName, true))
      }
      val owned = all.filter { mine(it) && !spotifyMade(it) }
      // If the owner data does not match anything, show everything except Spotify-made lists
      // rather than an empty tab.
      spotifyLists = owned.ifEmpty { all.filter { !spotifyMade(it) } }
      spotifyLoading = false
    }
  }
  val filteredPlaylists =
    remember(playlists, searchQuery, tab) {
      val byTab =
        when (tab) {
          0 -> playlists.filter { it.playlist.browseId == null }
          1 -> playlists.filter { it.playlist.browseId != null }
          else -> emptyList()
        }
      if (searchQuery.isBlank()) {
        byTab
      } else {
        byTab.filter { it.playlist.name.contains(searchQuery, ignoreCase = true) }
      }
    }
  val filteredSpotify =
    remember(spotifyLists, searchQuery) {
      if (searchQuery.isBlank()) spotifyLists
      else spotifyLists.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
  val createRowCount = if (tab == 2) 0 else 1

  if (isVisible) {
    val totalItemsCount = createRowCount + filteredPlaylists.size
    ListDialog(
      onDismiss = onDismiss,
    ) {
      item {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
          val tabs =
            buildList {
              add(0 to "Aria")
              add(1 to "YouTube")
              if (spotifyConnected) add(2 to "Spotify")
            }
          tabs.forEach { (id, label) ->
            androidx.compose.material3.FilterChip(
              selected = tab == id,
              onClick = { tab = id },
              label = { Text(label) },
            )
          }
        }
      }

      if (tab != 2) item {
        ListItem(
          title = stringResource(R.string.create_playlist),
          thumbnailContent = {
            Image(
              painter = painterResource(R.drawable.add),
              contentDescription = null,
              colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
              modifier = Modifier.size(ListThumbnailSize),
            )
          },
          shape = listItemShape(index = 0, count = totalItemsCount),
          modifier = Modifier.clickable { showCreatePlaylistDialog = true },
        )
      }

      if (playlists.isNotEmpty()) {
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text(
                text = stringResource(R.string.search),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
              )
            },
            leadingIcon = {
              Icon(
                painter = painterResource(R.drawable.search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor =
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                cursorColor = MaterialTheme.colorScheme.primary,
              ),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          )
        }
      }

      if (playlists.isNotEmpty()) {
        item {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp),
          ) {
            SortHeader(
              sortType = sortType,
              sortDescending = sortDescending,
              onSortTypeChange = onSortTypeChange,
              onSortDescendingChange = onSortDescendingChange,
              sortTypeText = { sortType ->
                when (sortType) {
                  PlaylistSortType.CREATE_DATE -> R.string.sort_by_create_date
                  PlaylistSortType.NAME -> R.string.sort_by_name
                  PlaylistSortType.SONG_COUNT -> R.string.sort_by_song_count
                  PlaylistSortType.LAST_UPDATED -> R.string.sort_by_last_updated
                }
              },
            )
          }
        }
      }

      if (filteredPlaylists.isEmpty() && searchQuery.isNotEmpty()) {
        item {
          Text(
            text = stringResource(R.string.no_results_found),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            textAlign = TextAlign.Center,
          )
        }
      }

      itemsIndexed(filteredPlaylists) { index, playlist ->
        PlaylistListItem(
          playlist = playlist,
          shape = listItemShape(index = index + createRowCount, count = totalItemsCount),
          modifier =
            Modifier.clickable {
              selectedPlaylist = playlist
              coroutineScope.launch {
                val ids = songIds ?: withContext(Dispatchers.IO) { onGetSong(playlist) }
                songIds = ids
                val dupes =
                  withContext(Dispatchers.IO) { database.playlistDuplicates(playlist.id, ids) }
                duplicates = dupes
                if (dupes.isNotEmpty()) {
                  showDuplicateDialog = true
                } else {
                  onDismiss()
                  withContext(Dispatchers.IO) {
                    database.addSongToPlaylist(playlist, ids)
                    playlist.playlist.browseId?.let { plist ->
                      ids.forEach { YouTube.addToPlaylist(plist, it) }
                    }
                  }
                  Toast.makeText(
                      context,
                      context.getString(R.string.added_to_playlist, playlist.playlist.name),
                      Toast.LENGTH_SHORT,
                    )
                    .show()
                }
              }
            },
        )
      }

      if (tab == 2) {
        if (spotifyLoading) {
          item {
            Text(
              "Loading your Spotify playlists…",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              textAlign = TextAlign.Center,
            )
          }
        }
        itemsIndexed(filteredSpotify, key = { _, it -> it.id }) { index, sp ->
          ListItem(
            title = sp.name,
            subtitle = "Spotify",
            thumbnailContent = {
              coil3.compose.AsyncImage(
                model = sp.images.firstOrNull()?.url,
                contentDescription = null,
                modifier =
                  Modifier.size(ListThumbnailSize)
                    .clip(RoundedCornerShape(8.dp)),
              )
            },
            shape = listItemShape(index = index, count = filteredSpotify.size),
            modifier =
              Modifier.clickable {
                coroutineScope.launch {
                  val ids = songIds ?: withContext(Dispatchers.IO) { onGetSong(Playlist(com.aria.music.db.entities.PlaylistEntity(name = sp.name), 0, emptyList())) }
                  onDismiss()
                  val added =
                    withContext(Dispatchers.IO) {
                      val uris = mutableListOf<String>()
                      for (id in ids) {
                        val song = database.song(id).first() ?: continue
                        val artist = song.artists.firstOrNull()?.name.orEmpty()
                        val hit =
                          com.aria.music.spotify.Spotify
                            .search("${song.song.title} $artist", listOf("track"), limit = 3)
                            .getOrNull()
                            ?.tracks
                            ?.items
                            .orEmpty()
                            .firstOrNull { t ->
                              t.name.contains(song.song.title.take(12), ignoreCase = true) ||
                                song.song.title.contains(t.name.take(12), ignoreCase = true)
                            }
                        hit?.let { uris.add(it.uri ?: "spotify:track:${it.id}") }
                      }
                      if (uris.isEmpty()) 0
                      else if (
                        com.aria.music.spotify.Spotify.addTracksToPlaylist(sp.id, uris).isSuccess
                      ) uris.size
                      else -1
                    }
                  Toast.makeText(
                      context,
                      when {
                        added > 0 -> "Added to ${sp.name} on Spotify"
                        added == 0 -> "Couldn't find this song on Spotify"
                        else -> "Couldn't add to ${sp.name}. Is it your playlist?"
                      },
                      Toast.LENGTH_SHORT,
                    )
                    .show()
                }
              },
          )
        }
      }
    }
  }

  if (showCreatePlaylistDialog) {
    CreatePlaylistDialog(
      onDismiss = { showCreatePlaylistDialog = false },
      initialTextFieldValue = initialTextFieldValue,
      allowSyncing = allowSyncing,
    )
  }

  if (showDuplicateDialog) {
    DefaultDialog(
      title = { Text(stringResource(R.string.duplicates)) },
      buttons = {
        TextButton(
          onClick = {
            showDuplicateDialog = false
            onDismiss()
            val targetPlaylist = selectedPlaylist ?: return@TextButton
            val toRemoveSongIds = duplicates.toSet()
            coroutineScope.launch(Dispatchers.IO) {
              val maps =
                database.playlistSongMaps(targetPlaylist.id, 0).filter {
                  it.songId in toRemoveSongIds
                }
              database.transaction {
                maps.forEach { map ->
                  move(map.playlistId, map.position, Int.MAX_VALUE)
                  delete(map.copy(position = Int.MAX_VALUE))
                }
              }
              targetPlaylist.playlist.browseId?.let { browseId ->
                maps.forEach { map ->
                  map.setVideoId?.let { setVideoId ->
                    YouTube.removeFromPlaylist(browseId, map.songId, setVideoId)
                  }
                }
              }
              withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    context.getString(
                      R.string.removed_song_from_playlist,
                      targetPlaylist.playlist.name,
                    ),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            }
          },
        ) {
          Text(
            text = stringResource(R.string.remove_from_playlist),
            color = MaterialTheme.colorScheme.error,
          )
        }

        TextButton(
          onClick = {
            showDuplicateDialog = false
            onDismiss()
            val targetPlaylist = selectedPlaylist ?: return@TextButton
            val nonDuplicates = songIds.orEmpty().filter { !duplicates.contains(it) }
            coroutineScope.launch(Dispatchers.IO) {
              if (nonDuplicates.isNotEmpty()) {
                database.transaction {
                  addSongToPlaylist(targetPlaylist, nonDuplicates)
                }
                targetPlaylist.playlist.browseId?.let { plist ->
                  nonDuplicates.forEach { YouTube.addToPlaylist(plist, it) }
                }
              }
              withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    context.getString(R.string.added_to_playlist, targetPlaylist.playlist.name),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            }
          },
        ) {
          Text(stringResource(R.string.skip_duplicates))
        }

        TextButton(
          onClick = {
            showDuplicateDialog = false
            onDismiss()
            val targetPlaylist = selectedPlaylist ?: return@TextButton
            val allIds = songIds.orEmpty()
            coroutineScope.launch(Dispatchers.IO) {
              database.transaction { addSongToPlaylist(targetPlaylist, allIds) }
              targetPlaylist.playlist.browseId?.let { plist ->
                allIds.forEach { YouTube.addToPlaylist(plist, it) }
              }
              withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    context.getString(R.string.added_to_playlist, targetPlaylist.playlist.name),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            }
          },
        ) {
          Text(stringResource(R.string.add_anyway))
        }

        TextButton(onClick = { showDuplicateDialog = false }) {
          Text(stringResource(android.R.string.cancel))
        }
      },
      onDismiss = { showDuplicateDialog = false },
    ) {
      Text(
        text =
          if (duplicates.size == 1) {
            stringResource(R.string.duplicates_description_single)
          } else {
            stringResource(R.string.duplicates_description_multiple, duplicates.size)
          },
        textAlign = TextAlign.Start,
        modifier = Modifier.align(Alignment.Start),
      )
    }
  }
}
