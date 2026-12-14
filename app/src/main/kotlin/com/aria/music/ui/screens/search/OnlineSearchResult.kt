package com.aria.music.ui.screens.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_ALBUM
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_ARTIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_COMMUNITY_PLAYLIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_EPISODE
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_FEATURED_PLAYLIST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_PODCAST
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_SONG
import com.music.innertube.YouTube.SearchFilter.Companion.FILTER_VIDEO
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.models.YTItem
import com.aria.music.LocalDatabase
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.constants.MiniPlayerBottomSpacing
import com.aria.music.constants.MiniPlayerHeight
import com.aria.music.constants.NavigationBarHeight
import com.aria.music.constants.PauseSearchHistoryKey
import com.aria.music.db.entities.SearchHistory
import com.aria.music.models.toMediaMetadata
import com.aria.music.playback.queues.YouTubeQueue
import com.aria.music.ui.component.ChipsRow
import com.aria.music.ui.component.EmptyPlaceholder
import com.aria.music.ui.component.LocalMenuState
import com.aria.music.ui.component.NavigationTitle
import com.aria.music.ui.component.YouTubeListItem
import com.aria.music.ui.component.shimmer.ListItemPlaceHolder
import com.aria.music.ui.component.shimmer.ShimmerHost
import com.aria.music.ui.menu.YouTubeAlbumMenu
import com.aria.music.ui.menu.YouTubeArtistMenu
import com.aria.music.ui.menu.YouTubePlaylistMenu
import com.aria.music.ui.menu.YouTubeSongMenu
import com.aria.music.utils.listItemShape
import com.aria.music.ui.component.glassCard
import com.aria.music.utils.rememberPreference
import com.aria.music.viewmodels.OnlineSearchViewModel
import java.net.URLDecoder
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnlineSearchResult(
  navController: NavController,
  viewModel: OnlineSearchViewModel = hiltViewModel(),
  spotifyViewModel: com.aria.music.viewmodels.SpotifyHomeViewModel = hiltViewModel(),
  pureBlack: Boolean = false,
) {
  val database = LocalDatabase.current
  val menuState = LocalMenuState.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val haptic = LocalHapticFeedback.current
  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

  val coroutineScope = rememberCoroutineScope()
  val lazyListState = rememberLazyListState()
  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)

  val (searchSource, setSearchSource) =
    rememberPreference(com.aria.music.constants.HomeSourceKey, "all")
  var isSearchFocused by remember { mutableStateOf(false) }
  var isInitialFocus by remember { mutableStateOf(true) }

  BackHandler(enabled = isSearchFocused) {
    isSearchFocused = false
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
  }

  val encodedQuery = navController.currentBackStackEntry?.arguments?.getString("query") ?: ""
  val decodedQuery =
    remember(encodedQuery) {
      try {
        URLDecoder.decode(encodedQuery, "UTF-8")
      } catch (e: Exception) {
        encodedQuery
      }
    }

  var query by
    rememberSaveable(stateSaver = TextFieldValue.Saver) {
      mutableStateOf(TextFieldValue(decodedQuery, TextRange(decodedQuery.length)))
    }

  val onSearch: (String) -> Unit = remember {
    { searchQuery ->
      if (searchQuery.isNotEmpty()) {
        isSearchFocused = false
        isInitialFocus = true
        focusManager.clearFocus(force = true)
        keyboardController?.hide()

        navController.navigate("search/${URLEncoder.encode(searchQuery.trim(), "UTF-8")}") {
          popUpTo("search/${URLEncoder.encode(decodedQuery, "UTF-8")}") { inclusive = true }

          if (!pauseSearchHistory) {
            coroutineScope.launch(Dispatchers.IO) {
              database.query { insert(SearchHistory(query = searchQuery)) }
            }
          }
        }
      }
    }
  }

  LaunchedEffect(decodedQuery) {
    isSearchFocused = false
    isInitialFocus = true
    query = TextFieldValue(decodedQuery, TextRange(decodedQuery.length))
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
    delay(400)
    isInitialFocus = false
  }

  val searchFilter by viewModel.filter.collectAsState()
  val searchSummary = viewModel.summaryPage
  val itemsPage by
    remember(searchFilter) {
      derivedStateOf { searchFilter?.value?.let { viewModel.viewStateMap[it] } }
    }

  LaunchedEffect(lazyListState) {
    snapshotFlow { lazyListState.layoutInfo.visibleItemsInfo.any { it.key == "loading" } }
      .collect { shouldLoadMore ->
        if (!shouldLoadMore) return@collect
        viewModel.loadMore()
      }
  }

  val ytItemContent: @Composable LazyItemScope.(YTItem, Int, Int) -> Unit =
    { item: YTItem, index: Int, size: Int ->
      val longClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        menuState.show {
          when (item) {
            is SongItem ->
              YouTubeSongMenu(
                song = item,
                navController = navController,
                onDismiss = menuState::dismiss,
              )
            is AlbumItem ->
              YouTubeAlbumMenu(
                albumItem = item,
                navController = navController,
                onDismiss = menuState::dismiss,
              )
            is ArtistItem ->
              YouTubeArtistMenu(
                artist = item,
                onDismiss = menuState::dismiss,
              )
            is PlaylistItem ->
              YouTubePlaylistMenu(
                playlist = item,
                coroutineScope = coroutineScope,
                onDismiss = menuState::dismiss,
              )
          }
        }
      }
      YouTubeListItem(
        item = item,
        isActive =
          when (item) {
            is SongItem -> mediaMetadata?.id == item.id
            is AlbumItem -> mediaMetadata?.album?.id == item.id
            else -> false
          },
        isPlaying = isPlaying,
        shape = listItemShape(index, size),
        trailingContent = {
          IconButton(
            onClick = longClick,
          ) {
            Icon(
              painter = painterResource(R.drawable.more_vert),
              contentDescription = null,
            )
          }
        },
        modifier =
          Modifier.combinedClickable(
              onClick = {
                when (item) {
                  is SongItem -> {
                    if (item.id == mediaMetadata?.id) {
                      playerConnection.togglePlayPause()
                    } else {
                      playerConnection.playQueue(
                        YouTubeQueue(WatchEndpoint(videoId = item.id), item.toMediaMetadata()),
                      )
                    }
                  }
                  is AlbumItem -> navController.navigate("album/${item.id}")
                  is ArtistItem -> navController.navigate("artist/${item.id}")
                  is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                }
              },
              onLongClick = longClick,
            )
            .animateItem(),
      )
    }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
  ) {
    OutlinedTextField(
      value = query,
      onValueChange = { newQuery -> query = newQuery },
      placeholder = {
        Text(
          text = "Search Aria",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      leadingIcon = {
        IconButton(onClick = { navController.navigateUp() }) {
          Icon(
            painter = painterResource(R.drawable.arrow_back),
            contentDescription = stringResource(R.string.dismiss),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      trailingIcon = {
        if (query.text.isNotEmpty()) {
          IconButton(onClick = { query = TextFieldValue("") }) {
            Icon(
              painter = painterResource(R.drawable.close),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(onSearch = { onSearch(query.text) }),
      singleLine = true,
      shape = RoundedCornerShape(28.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor =
            if (com.aria.music.ui.component.useGlassSurfaces()) Color.Transparent
            else if (pureBlack) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerHigh,
          unfocusedContainerColor =
            if (com.aria.music.ui.component.useGlassSurfaces()) Color.Transparent
            else if (pureBlack) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceContainerHigh,
          focusedBorderColor = Color.Transparent,
          unfocusedBorderColor = Color.Transparent,
        ),
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .then(
            if (com.aria.music.ui.component.useGlassSurfaces())
              Modifier.glassCard(RoundedCornerShape(28.dp))
            else Modifier,
          )
          .onFocusChanged { focusState ->
          if (focusState.isFocused && !isInitialFocus) {
            isSearchFocused = true
          }
        },
    )

    Box(modifier = Modifier.weight(1f)) {
      Column(modifier = Modifier.fillMaxWidth()) {
        ChipsRow(
          chips =
            listOf(
              null to stringResource(R.string.filter_all),
              FILTER_SONG to stringResource(R.string.filter_songs),
              FILTER_VIDEO to stringResource(R.string.filter_videos),
              FILTER_ALBUM to stringResource(R.string.filter_albums),
              FILTER_ARTIST to stringResource(R.string.filter_artists),
              FILTER_COMMUNITY_PLAYLIST to stringResource(R.string.filter_community_playlists),
              FILTER_FEATURED_PLAYLIST to stringResource(R.string.filter_featured_playlists),
              FILTER_PODCAST to stringResource(R.string.filter_podcasts),
              FILTER_EPISODE to stringResource(R.string.filter_episodes),
            ),
          currentValue = searchFilter,
          onValueUpdate = {
            if (viewModel.filter.value != it) {
              viewModel.filter.value = it
            }
            coroutineScope.launch { lazyListState.animateScrollToItem(0) }
          },
          modifier = Modifier.fillMaxWidth(),
        )

        if (searchFilter == null) {
          androidx.compose.foundation.layout.Row(
            horizontalArrangement =
              androidx.compose.foundation.layout.Arrangement.spacedBy(
                8.dp,
                Alignment.CenterHorizontally,
              ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          ) {
            val glass = com.aria.music.ui.component.useGlassSurfaces()
            listOf("all" to "All", "spotify" to "Spotify", "youtube" to "YouTube").forEach {
              (id, label) ->
              val selected = searchSource == id
              val shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.clip(shape)
                    .then(
                      if (glass)
                        Modifier.glassCard(shape).background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.Transparent)
                      else
                        Modifier.background(
                          if (selected) MaterialTheme.colorScheme.secondaryContainer
                          else MaterialTheme.colorScheme.surfaceContainer,
                          shape,
                        )
                    )
                    .clickable { setSearchSource(id) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
              ) {
                Text(
                  label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        LazyColumn(
          state = lazyListState,
          contentPadding = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues(),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (searchFilter == null) {
            // Spotify comes first. A YouTube song is only shown when Spotify did not return it.
            val spotifyShown =
              if (searchSource == "youtube") emptyList()
              else
                viewModel.spotifyTracks.distinctBy {
                  songKey(it.name, it.artists.firstOrNull()?.name.orEmpty())
                }
            val spotifyKeys =
              spotifyShown.map { songKey(it.name, it.artists.firstOrNull()?.name.orEmpty()) }.toSet()
            val summaries =
              if (searchSource == "spotify") emptyList() else searchSummary?.summaries.orEmpty()
            // The artist a search is about comes first: an exact or near-exact name match is the
            // top result, and a song search shows the song's artist as the second result.
            fun normName(v: String) = v.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
            val allYtItems = searchSummary?.summaries.orEmpty().flatMap { it.items }
            val allArtists = allYtItems.filterIsInstance<ArtistItem>()
            val q = normName(query.text)
            val queryArtist =
              if (searchSource == "spotify" || q.length < 2) null
              else
                allArtists.firstOrNull { normName(it.title) == q }
                  ?: allArtists.firstOrNull {
                    val n = normName(it.title)
                    n.length >= 3 && (n.startsWith(q) || q.startsWith(n))
                  }
            val firstSongArtist =
              spotifyShown.firstOrNull()?.artists?.firstOrNull()?.name
                ?: (allYtItems.firstOrNull { it is SongItem } as? SongItem)
                  ?.artists
                  ?.firstOrNull()
                  ?.name
            val songArtist =
              if (searchSource == "spotify" || queryArtist != null || firstSongArtist == null) null
              else allArtists.firstOrNull { normName(it.title) == normName(firstSongArtist) }
            val promotedId = (queryArtist ?: songArtist)?.id
            if (queryArtist != null) {
              item(key = "top_artist_title") { NavigationTitle("Top result") }
              item(key = "top_artist") { ytItemContent(queryArtist, 0, 1) }
            }
            if (songArtist != null && spotifyShown.isEmpty()) {
              item(key = "song_artist_title") { NavigationTitle("Artist") }
              item(key = "song_artist") { ytItemContent(songArtist, 0, 1) }
            }
            val injectArtist: (@Composable LazyItemScope.() -> Unit)? =
              if (songArtist != null && spotifyShown.isNotEmpty()) {
                { ytItemContent(songArtist, 0, 1) }
              } else null
            if (searchSource != "youtube") {
              spotifyResultsSection(
                spotifyShown,
                injectAfterFirst = injectArtist,
              ) { index ->
                spotifyViewModel.playTracks(
                  title = query.text,
                  tracks = spotifyShown,
                  startIndex = index,
                  onQueueReady = { playerConnection.playQueue(it) },
                  onError = {},
                )
              }
            }
            summaries.forEach { summary ->
              val shownItems =
                if (searchSource == "all")
                  summary.items.filterNot {
                    (it is SongItem &&
                      songKey(it.title, it.artists.firstOrNull()?.name.orEmpty()) in spotifyKeys) ||
                      (promotedId != null && it.id == promotedId)
                  }
                else summary.items.filterNot { promotedId != null && it.id == promotedId }
              if (shownItems.isNotEmpty()) {
                item { NavigationTitle(summary.title) }
                itemsIndexed(
                  items = shownItems,
                  key = { index, item -> "${summary.title}/${item.id}/$index" },
                ) { index, item ->
                  ytItemContent(item, index, shownItems.size)
                }
              }
            }

            if (searchSource != "spotify" && searchSummary?.summaries?.isEmpty() == true) {
              item {
                EmptyPlaceholder(
                  icon = R.drawable.search,
                  text = stringResource(R.string.no_results_found),
                )
              }
            }
          } else {
            itemsIndexed(
              items = itemsPage?.items.orEmpty().distinctBy { it.id },
              key = { _, it -> "filtered_${it.id}" },
            ) { index, item ->
              ytItemContent(item, index, itemsPage?.items.orEmpty().distinctBy { it.id }.size)
            }

            if (itemsPage?.continuation != null) {
              item(key = "loading") { ShimmerHost { repeat(3) { ListItemPlaceHolder() } } }
            }

            if (itemsPage?.items?.isEmpty() == true) {
              item {
                EmptyPlaceholder(
                  icon = R.drawable.search,
                  text = stringResource(R.string.no_results_found),
                )
              }
            }
          }

          if (
            searchFilter == null && searchSummary == null ||
              searchFilter != null && itemsPage == null
          ) {
            item { ShimmerHost { repeat(8) { ListItemPlaceHolder() } } }
          }

          item(key = "bottom_spacer") {
            Spacer(
              modifier =
                Modifier.height(MiniPlayerHeight + MiniPlayerBottomSpacing + NavigationBarHeight),
            )
          }
        }
      }
      if (isSearchFocused) {
        OnlineSearchScreen(
          query = query.text,
          onQueryChange = { query = it },
          navController = navController,
          onSearch = onSearch,
          onDismiss = {
            isSearchFocused = false
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
          },
          pureBlack = pureBlack,
        )
      }
    }
  }
}

private fun songKey(title: String, artist: String): String =
  (title + "|" + artist).lowercase().replace(Regex("[^\\p{L}\\p{N}|]"), "")

/** Songs from Spotify, in the same row style as the YouTube results. */
private fun androidx.compose.foundation.lazy.LazyListScope.spotifyResultsSection(
  tracks: List<com.aria.music.spotify.models.SpotifyTrack>,
  injectAfterFirst: (@Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Unit)? = null,
  onPlay: (Int) -> Unit,
) {
  if (tracks.isEmpty()) return
  item(key = "spotify_title") { NavigationTitle("Songs from Spotify") }
  itemsIndexed(tracks.take(8), key = { _, t -> "spotify_${t.id}" }) { index, track ->
    Column {
    androidx.compose.foundation.layout.Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier.fillMaxWidth()
          .clickable { onPlay(index) }
          .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
      coil3.compose.AsyncImage(
        model = com.aria.music.spotify.SpotifyMapper.getTrackThumbnail(track),
        contentDescription = null,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier =
          Modifier.size(48.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
      )
      Spacer(Modifier.width(12.dp))
      Column(Modifier.weight(1f)) {
        Text(
          track.name,
          style = MaterialTheme.typography.bodyLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          track.artists.joinToString { it.name },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (index == 0) injectAfterFirst?.invoke(this@itemsIndexed)
    }
  }
}
