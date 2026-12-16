package com.aria.music.ui.screens.search

import com.aria.music.ui.component.glassCard
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.produceState
import kotlinx.coroutines.sync.withPermit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.music.innertube.models.WatchEndpoint
import com.music.innertube.utils.YouTubeUrlParser
import com.aria.music.LocalDatabase
import com.aria.music.LocalIsPlayerExpanded
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.LocalPlayerConnection
import com.aria.music.R
import com.aria.music.constants.PauseSearchHistoryKey
import com.aria.music.constants.SearchSource
import com.aria.music.constants.SearchSourceKey
import com.aria.music.db.entities.SearchHistory
import com.aria.music.playback.queues.YouTubeQueue
import com.aria.music.utils.rememberEnumPreference
import com.aria.music.utils.rememberPreference
import com.aria.music.viewmodels.HomeViewModel
import com.aria.music.viewmodels.MoodAndGenresViewModel
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class AppleMusicCategory(
  val title: String,
  val searchQuery: String,
  val startColor: Color,
  val endColor: Color,
  val imageUrl: String,
)

private val APPLE_MUSIC_CATEGORIES =
  listOf(
    AppleMusicCategory(
      title = "Live",
      searchQuery = "Live Concert Music",
      startColor = Color(0xFF7C4DDB),
      endColor = Color(0xFF4A2A99),
      imageUrl =
        "https://images.unsplash.com/photo-1501386761578-eac5c94b800a?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Hits",
      searchQuery = "Top Hits",
      startColor = Color(0xFFF59E0B),
      endColor = Color(0xFFD97706),
      imageUrl =
        "https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Alternative",
      searchQuery = "Alternative Rock",
      startColor = Color(0xFF84CC16),
      endColor = Color(0xFF65A30D),
      imageUrl =
        "https://images.unsplash.com/photo-1465847899084-d164df4dedc6?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Pop",
      searchQuery = "Pop Hits",
      startColor = Color(0xFFEC4899),
      endColor = Color(0xFFDB2777),
      imageUrl =
        "https://images.unsplash.com/photo-1529626455594-4ff0802cfb7e?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Hip-Hop",
      searchQuery = "Hip Hop",
      startColor = Color(0xFF3B82F6),
      endColor = Color(0xFF1D4ED8),
      imageUrl =
        "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Country",
      searchQuery = "Country Music",
      startColor = Color(0xFFD97706),
      endColor = Color(0xFFB45309),
      imageUrl =
        "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Dance",
      searchQuery = "Dance Electronic",
      startColor = Color(0xFF10B981),
      endColor = Color(0xFF047857),
      imageUrl =
        "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Rock",
      searchQuery = "Classic Rock",
      startColor = Color(0xFFEF4444),
      endColor = Color(0xFFB91C1C),
      imageUrl =
        "https://images.unsplash.com/photo-1498038432885-c6f3f1b912ee?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Latin",
      searchQuery = "Latin Music",
      startColor = Color(0xFFF43F5E),
      endColor = Color(0xFFBE123C),
      imageUrl =
        "https://images.unsplash.com/photo-1518609878373-06d740f60d8b?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "R&B",
      searchQuery = "R&B Soul",
      startColor = Color(0xFF8B5CF6),
      endColor = Color(0xFF6D28D9),
      imageUrl =
        "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Indie",
      searchQuery = "Indie Pop Folk",
      startColor = Color(0xFF06B6D4),
      endColor = Color(0xFF0E7490),
      imageUrl =
        "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Workout",
      searchQuery = "Workout Motivation Music",
      startColor = Color(0xFFF97316),
      endColor = Color(0xFFC2410C),
      imageUrl =
        "https://images.unsplash.com/photo-1517838277536-f5f99be501cd?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Chill",
      searchQuery = "Chill Vibes",
      startColor = Color(0xFF6366F1),
      endColor = Color(0xFF4338CA),
      imageUrl =
        "https://images.unsplash.com/photo-1518495973542-4542c06a5843?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Party",
      searchQuery = "Party Hits",
      startColor = Color(0xFFA855F7),
      endColor = Color(0xFF7E22CE),
      imageUrl =
        "https://images.unsplash.com/photo-1492684223066-81342ee5ff30?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Focus",
      searchQuery = "Deep Focus Study",
      startColor = Color(0xFF14B8A6),
      endColor = Color(0xFF0F766E),
      imageUrl =
        "https://images.unsplash.com/photo-1434030216411-0b793f4b4173?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Electronic",
      searchQuery = "Electronic EDM",
      startColor = Color(0xFF0284C7),
      endColor = Color(0xFF0369A1),
      imageUrl =
        "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Classical",
      searchQuery = "Classical Essentials",
      startColor = Color(0xFFCA8A04),
      endColor = Color(0xFFA16207),
      imageUrl =
        "https://images.unsplash.com/photo-1507838153414-b4b713384a76?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Jazz",
      searchQuery = "Jazz Classics",
      startColor = Color(0xFF4338CA),
      endColor = Color(0xFF312E81),
      imageUrl =
        "https://images.unsplash.com/photo-1511192336575-5a79af67a629?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "K-Pop",
      searchQuery = "K-Pop Hits",
      startColor = Color(0xFFD946EF),
      endColor = Color(0xFFA21CAF),
      imageUrl =
        "https://images.unsplash.com/photo-1516280440614-37939bbacd81?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Metal",
      searchQuery = "Heavy Metal",
      startColor = Color(0xFF991B1B),
      endColor = Color(0xFF7F1D1D),
      imageUrl =
        "https://images.unsplash.com/photo-1526478806334-5fd488fcaabc?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Soul",
      searchQuery = "Soul Classics",
      startColor = Color(0xFFC2410C),
      endColor = Color(0xFF9A3412),
      imageUrl =
        "https://images.unsplash.com/photo-1516450360452-9312f5e86fc7?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Bollywood",
      searchQuery = "Bollywood Hits",
      startColor = Color(0xFFF59E0B),
      endColor = Color(0xFFB45309),
      imageUrl =
        "https://images.unsplash.com/photo-1533174072545-7a4b6ad7a6c3?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Sleep",
      searchQuery = "Sleep Relaxing Music",
      startColor = Color(0xFF334155),
      endColor = Color(0xFF1E293B),
      imageUrl =
        "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=450&auto=format&fit=crop&q=80",
    ),
    AppleMusicCategory(
      title = "Acoustic",
      searchQuery = "Acoustic Chill",
      startColor = Color(0xFF78350F),
      endColor = Color(0xFF451A03),
      imageUrl =
        "https://images.unsplash.com/photo-1510915361894-db8b60106cb1?w=450&auto=format&fit=crop&q=80",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
  navController: NavController,
  pureBlack: Boolean,
  homeViewModel: HomeViewModel = hiltViewModel(),
  moodAndGenresViewModel: MoodAndGenresViewModel = hiltViewModel(),
) {
  val database = LocalDatabase.current
  val coroutineScope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  val isPlayerExpanded = LocalIsPlayerExpanded.current
  val playerConnection = LocalPlayerConnection.current
  val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

  val moodAndGenresList by moodAndGenresViewModel.moodAndGenres.collectAsState()

  val searchSource = SearchSource.ONLINE
  var query by
    rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
  val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)

  var searchActive by rememberSaveable { mutableStateOf(false) }
  var showSearchContent by remember { mutableStateOf(false) }

  val searchContext = androidx.compose.ui.platform.LocalContext.current
  val speechRecognizerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val spokenText =
          result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spokenText.isNullOrBlank()) {
          query = TextFieldValue(spokenText)
          if (spokenText.isNotEmpty()) {
            focusManager.clearFocus()
            navController.navigate("search/${URLEncoder.encode(spokenText, "UTF-8")}")
            if (!pauseSearchHistory) {
              coroutineScope.launch(Dispatchers.IO) {
                database.query { insert(SearchHistory(query = spokenText)) }
              }
            }
          }
          searchActive = false
        }
      }
    }

  val focusSearchTick by
    (navController.currentBackStackEntry?.savedStateHandle?.getStateFlow("focusSearch", 0L)
        ?: kotlinx.coroutines.flow.MutableStateFlow(0L))
      .collectAsState()
  LaunchedEffect(focusSearchTick) {
    if (focusSearchTick != 0L) {
      searchActive = true
      delay(120)
      runCatching { focusRequester.requestFocus() }
      keyboardController?.show()
    }
  }

  LaunchedEffect(searchActive) {
    if (searchActive) {
      delay(80)
      showSearchContent = true
    } else {
      showSearchContent = false
    }
  }

  BackHandler(enabled = searchActive) {
    searchActive = false
    query = TextFieldValue("")
    focusManager.clearFocus()
    keyboardController?.hide()
  }

  val onSearch: (String) -> Unit = remember {
    { searchQuery ->
      if (searchQuery.isNotEmpty()) {
        searchActive = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        when (val parsedUrl = YouTubeUrlParser.parse(searchQuery)) {
          is YouTubeUrlParser.ParsedUrl.Video -> {
            playerConnection?.playQueue(
              YouTubeQueue(
                WatchEndpoint(videoId = parsedUrl.id),
              ),
            )
          }
          is YouTubeUrlParser.ParsedUrl.Artist -> {
            navController.navigate("artist/${parsedUrl.id}")
          }
          null -> {
            navController.navigate("search/${URLEncoder.encode(searchQuery, "UTF-8")}")
          }
        }

        if (!pauseSearchHistory) {
          coroutineScope.launch(Dispatchers.IO) {
            database.query { insert(SearchHistory(query = searchQuery)) }
          }
        }
      }
    }
  }

  val (spotifySpDcForGenre) = rememberPreference(com.aria.music.constants.SpotifySpDcKey, "")
  val spotifyConnected = spotifySpDcForGenre.isNotBlank()
  val spBrowse by
    produceState(
      initialValue = SPOTIFY_BROWSE.map { BrowseCat(it.first, it.first, it.second) },
      key1 = spotifyConnected,
    ) {
      if (spotifyConnected) {
        val real =
          com.aria.music.spotify.Spotify.browseCategories(50).getOrNull().orEmpty()
        if (real.isNotEmpty()) value = real.map { BrowseCat(it.id, it.name, browseColorFor(it.name)) }
      }
    }
  val (genreSourceRaw, setGenreSource) =
    rememberPreference(com.aria.music.constants.GenreSourceKey, "")
  val genreSource =
    if (!spotifyConnected) "youtube"
    else genreSourceRaw.ifBlank { "youtube" }
  val onCategoryClick: (AppleMusicCategory) -> Unit = { category ->
    val matchingItem =
      moodAndGenresList
        ?.flatMap { it.items }
        ?.firstOrNull { item ->
          item.title.equals(category.title, ignoreCase = true) ||
            item.title.contains(category.title, ignoreCase = true) ||
            category.title.contains(item.title, ignoreCase = true)
        }

    val ytRoute =
      if (matchingItem != null) {
        "youtube_browse/${matchingItem.endpoint.browseId}?params=${matchingItem.endpoint.params}"
      } else {
        "search/${URLEncoder.encode(category.searchQuery, "UTF-8")}"
      }
    if (genreSource == "spotify") {
      // Spotify and YouTube Music side by side on one genre page.
      navController.navigate(
        "genre_mix/${URLEncoder.encode(category.title, "UTF-8")}" +
          "?query=${URLEncoder.encode(category.searchQuery, "UTF-8")}" +
          "&yt=${URLEncoder.encode(ytRoute, "UTF-8")}",
      )
    } else {
      navController.navigate(ytRoute)
    }
  }

  val bottomPadding =
    LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()

  Scaffold(
    topBar = {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(if (pureBlack) Color.Black else MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
      ) {
        // Top Header: Title "Search"
        if (!searchActive) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.search),
              style =
                MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 24.sp,
                ),
            )
          }
        }

        // Material You Stadium-Pill SearchBar
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp)
              .padding(top = if (searchActive) 10.dp else 0.dp, bottom = 12.dp)
              .height(56.dp)
              .then(
                if (com.aria.music.ui.component.useGlassSurfaces()) {
                  Modifier.glassCard(CircleShape)
                } else {
                  Modifier.clip(CircleShape)
                    .background(
                      if (pureBlack) Color.White.copy(alpha = 0.12f)
                      else MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                },
              )
              .clip(CircleShape)
              .clickable {
                if (!searchActive) {
                  searchActive = true
                  focusRequester.requestFocus()
                }
              }
              .padding(horizontal = 12.dp),
          contentAlignment = Alignment.CenterStart,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            IconButton(
              onClick = {
                if (searchActive) {
                  searchActive = false
                  query = TextFieldValue("")
                  focusManager.clearFocus()
                  keyboardController?.hide()
                } else {
                  searchActive = true
                  focusRequester.requestFocus()
                }
              },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                painter =
                  painterResource(
                    if (searchActive) R.drawable.arrow_back else R.drawable.search,
                  ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
              )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(modifier = Modifier.weight(1f)) {
              if (query.text.isEmpty()) {
                Text(
                  text =
                    if (searchSource == SearchSource.ONLINE) "Artists, Songs, Lyrics & More"
                    else stringResource(R.string.search_library),
                  style =
                    TextStyle(
                      color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                      fontSize = 16.sp,
                    ),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = query,
                onValueChange = { query = it },
                modifier =
                  Modifier.fillMaxWidth().focusRequester(focusRequester).onFocusChanged {
                    if (it.isFocused) searchActive = true
                  },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions =
                  KeyboardActions(
                    onSearch = {
                      focusManager.clearFocus(force = true)
                      keyboardController?.hide()
                      searchActive = false
                      onSearch(query.text)
                    },
                  ),
                textStyle =
                  TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              )
            }

            // Right-side actions: Clear / Mic / Source Toggle
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (query.text.isNotEmpty()) {
                IconButton(
                  onClick = { query = TextFieldValue("") },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.close),
                    contentDescription = "Clear",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }
              } else {
                IconButton(
                  onClick = { navController.navigate("recognition") },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = "Identify song",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                  )
                }
                IconButton(
                  onClick = {
                    try {
                      val intent =
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                          putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                          )
                          putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search...")
                        }
                      speechRecognizerLauncher.launch(intent)
                    } catch (e: Exception) {
                      android.widget.Toast.makeText(
                          searchContext,
                          "Voice search isn't available on this device",
                          android.widget.Toast.LENGTH_SHORT,
                        )
                        .show()
                    }
                  },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.mic),
                    contentDescription = "Voice Search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp),
                  )
                }
              }
            }
          }
        }
      }
    },
    containerColor = if (pureBlack) Color.Black else MaterialTheme.colorScheme.background,
  ) { paddingValues ->
    Box(
      modifier = Modifier.fillMaxSize().padding(top = paddingValues.calculateTopPadding()),
    ) {
      if (searchActive && showSearchContent) {
        when (searchSource) {
          SearchSource.LOCAL ->
            LocalSearchScreen(
              query = query.text,
              navController = navController,
              onDismiss = {
                searchActive = false
                focusManager.clearFocus()
                keyboardController?.hide()
              },
              pureBlack = pureBlack,
            )
          SearchSource.ONLINE ->
            OnlineSearchScreen(
              query = query.text,
              onQueryChange = { query = it },
              navController = navController,
              onSearch = {
                searchActive = false
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onSearch(it)
              },
              onDismiss = {
                searchActive = false
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
              },
              pureBlack = pureBlack,
            )
        }
      } else if (!searchActive) {
        // Browse categories: YouTube Music first, Spotify one swipe to the right.
        val browsePages = if (spotifyConnected) listOf("youtube", "spotify") else listOf("youtube")
        val browsePager = androidx.compose.foundation.pager.rememberPagerState(
          initialPage = 0,
          pageCount = { browsePages.size },
        )
        val browseScope = rememberCoroutineScope()
        LaunchedEffect(browsePager.currentPage, browsePages.size) {
          val src = browsePages.getOrNull(browsePager.currentPage) ?: "youtube"
          if (src != genreSourceRaw) setGenreSource(src)
        }
        Column(modifier = Modifier.fillMaxSize()) {
        if (spotifyConnected) {
          Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)) {
            BrowseSourceSwitch(
              selected = browsePages.getOrNull(browsePager.currentPage) ?: "youtube",
              onSelect = { id ->
                browseScope.launch { browsePager.animateScrollToPage(browsePages.indexOf(id).coerceAtLeast(0)) }
              },
            )
          }
        }
        androidx.compose.foundation.pager.HorizontalPager(
          state = browsePager,
          modifier = Modifier.fillMaxSize(),
          userScrollEnabled = browsePages.size > 1,
        ) { browsePage ->
        val pageSource = browsePages[browsePage]
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          contentPadding =
            PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = 4.dp,
              bottom = bottomPadding + 24.dp,
            ),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          if (pageSource == "spotify") {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
              Text("Browse all", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(items = spBrowse, key = { "sp_" + it.id }) { cat ->
              BrowseCard(
                title = cat.title,
                color = cat.color,
                coverKey = "sp_" + cat.title,
                loadCover = { spotifyCoverFor(cat.title) },
              ) {
                navController.navigate(
                  "genre_mix/${URLEncoder.encode(cat.title, "UTF-8")}" +
                    "?query=${URLEncoder.encode(cat.title, "UTF-8")}&src=spotify" +
                    "&cat=${URLEncoder.encode(cat.id, "UTF-8")}",
                )
              }
            }
          } else {
            val sections = moodAndGenresList.orEmpty()
            if (sections.isEmpty()) {
              items(items = APPLE_MUSIC_CATEGORIES, key = { it.title }) { category ->
                BrowseCard(
                  title = category.title,
                  color = browseColorFor(category.title),
                  coverKey = "yt_" + category.title,
                  loadCover = { youtubeCoverFor(category.title) },
                ) {
                  navController.navigate("search/${URLEncoder.encode(category.searchQuery, "UTF-8")}")
                }
              }
            } else {
              sections.forEachIndexed { si, section ->
                item(
                  key = "yt_head_$si",
                  span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                ) {
                  Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(
                  items = section.items,
                  key = { "yt_${si}_${it.title}_${it.endpoint.params}" },
                ) { item ->
                  BrowseCard(
                    title = item.title,
                    color = browseColorFor(item.title),
                    coverKey = "yt_" + item.title,
                    loadCover = { youtubeCoverFor(item.title) },
                  ) {
                    navController.navigate(
                      "youtube_browse/${item.endpoint.browseId}?params=${item.endpoint.params}",
                    )
                  }
                }
              }
            }
          }
        }
        }
        }
      }
    }
  }

  DisposableEffect(lifecycleOwner, isPlayerExpanded) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> {
          if (isPlayerExpanded) {
            keyboardController?.hide()
            focusManager.clearFocus()
          }
        }
        Lifecycle.Event.ON_PAUSE -> {
          focusManager.clearFocus()
          keyboardController?.hide()
        }
        else -> {}
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)

    if (isPlayerExpanded) {
      keyboardController?.hide()
      focusManager.clearFocus()
    }

    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
}

@Composable
fun AppleMusicCategoryCard(
  category: AppleMusicCategory,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = com.aria.music.ui.component.useGlassSurfaces()
  val shape = RoundedCornerShape(20.dp)
  val titleColor =
    if (glass) com.aria.music.ui.component.glassCardContentColor()
    else androidx.compose.ui.graphics.lerp(category.startColor, MaterialTheme.colorScheme.onSurface, 0.35f)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(100.dp)
        .then(
          if (glass) {
            // Glass: a faint wash of the genre colour inside the frosted card.
            Modifier.glassCard(shape, category.startColor.copy(alpha = 0.22f))
          } else {
            // Without glass: lightly tinted card, coloured title, like the settings groups.
            Modifier.clip(shape)
              .background(MaterialTheme.colorScheme.surfaceContainer)
              .background(category.startColor.copy(alpha = 0.18f))
          },
        )
        .clip(shape)
        .clickable(onClick = onClick),
  ) {
    AsyncImage(
      model = category.imageUrl,
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .offset(x = 14.dp, y = 10.dp)
          .size(76.dp)
          .graphicsLayer { rotationZ = 22f }
          .shadow(10.dp, RoundedCornerShape(12.dp))
          .clip(RoundedCornerShape(12.dp)),
    )
    Text(
      text = category.title,
      color = titleColor,
      fontSize = 17.sp,
      fontWeight = FontWeight.ExtraBold,
      lineHeight = 21.sp,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp, end = 64.dp),
    )
  }
}

private class BrowseCat(val id: String, val title: String, val color: Color)

private val SPOTIFY_BROWSE =
  listOf(
    "Pop" to Color(0xFFE8115B),
    "Hip-Hop" to Color(0xFFBA5D07),
    "Rock" to Color(0xFF7358FF),
    "Indie" to Color(0xFF477D95),
    "Dance & Electronic" to Color(0xFFD84000),
    "Bollywood" to Color(0xFF8D67AB),
    "Punjabi" to Color(0xFF1E3264),
    "Chill" to Color(0xFF0D7377),
    "Workout" to Color(0xFF148A08),
    "Focus" to Color(0xFF503750),
    "Party" to Color(0xFFAF2896),
    "Romance" to Color(0xFFB02897),
    "Sleep" to Color(0xFF1E3264),
    "Jazz" to Color(0xFF8D67AB),
    "Classical" to Color(0xFF7D4B32),
    "Devotional" to Color(0xFFBA5D07),
  )

private val BROWSE_PALETTE =
  listOf(
    Color(0xFFC0392B), Color(0xFF2E6DA4), Color(0xFFB9770E), Color(0xFF7D3C98),
    Color(0xFF1E8449), Color(0xFFB03A6A), Color(0xFF117A65), Color(0xFFD35400),
    Color(0xFF5B4A9E), Color(0xFF117864), Color(0xFF8E44AD), Color(0xFF2874A6),
  )

private fun browseColorFor(title: String): Color =
  BROWSE_PALETTE[(title.hashCode() and 0x7fffffff) % BROWSE_PALETTE.size]

@Composable
private fun BrowseSourceSwitch(selected: String, onSelect: (String) -> Unit) {
  val glass = com.aria.music.ui.component.useGlassSurfaces()
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .height(44.dp)
        .then(
          if (glass) Modifier.glassCard(RoundedCornerShape(22.dp))
          else Modifier.clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    listOf("youtube" to "YouTube Music", "spotify" to "Spotify").forEach { (id, label) ->
      val on = selected == id
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable { onSelect(id) },
      ) {
        Text(
          label,
          fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
          color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

private val browseCoverCache = java.util.concurrent.ConcurrentHashMap<String, String>()
private val browseCoverGate = kotlinx.coroutines.sync.Semaphore(4)

/** A real playlist cover for a browse card. Picked at random once per app run, so it changes. */
@Composable
private fun rememberBrowseCover(key: String, load: suspend () -> String?): String? {
  var url by androidx.compose.runtime.remember(key) {
    androidx.compose.runtime.mutableStateOf(browseCoverCache[key])
  }
  LaunchedEffect(key) {
    if (url == null) {
      val found =
        try {
          browseCoverGate.withPermit { load() }
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
          throw e
        } catch (_: Exception) {
          null
        }
      if (found != null) {
        browseCoverCache[key] = found
        url = found
      }
    }
  }
  return url
}

private suspend fun spotifyCoverFor(title: String): String? =
  com.aria.music.spotify.Spotify
    .search(title, types = listOf("playlist"), limit = 10, offset = (0..6).random())
    .getOrNull()
    ?.playlists
    ?.items
    .orEmpty()
    .mapNotNull { it.images.firstOrNull()?.url }
    .randomOrNull()

private suspend fun youtubeCoverFor(title: String): String? =
  com.music.innertube.YouTube
    .search("$title music", com.music.innertube.YouTube.SearchFilter.FILTER_FEATURED_PLAYLIST)
    .getOrNull()
    ?.items
    .orEmpty()
    .filterIsInstance<com.music.innertube.models.PlaylistItem>()
    .mapNotNull { it.thumbnail }
    .randomOrNull()

@Composable
private fun BrowseCard(
  title: String,
  color: Color,
  coverKey: String,
  loadCover: suspend () -> String?,
  onClick: () -> Unit,
) {
  val cover = rememberBrowseCover(coverKey, loadCover)
  val glass = com.aria.music.ui.component.useGlassSurfaces()
  val shape = RoundedCornerShape(14.dp)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(92.dp)
        .then(
          if (glass) Modifier.glassCard(shape, color.copy(alpha = 0.25f))
          else Modifier.clip(shape).border(2.dp, color, shape),
        )
        .clip(shape)
        .clickable(onClick = onClick),
  ) {
    Text(
      text = title,
      color = if (glass) MaterialTheme.colorScheme.onSurface else color,
      fontWeight = FontWeight.Bold,
      fontSize = 17.sp,
      maxLines = 2,
      modifier = Modifier.padding(14.dp).fillMaxWidth(0.62f),
    )
    Box(
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .offset(x = 10.dp, y = 8.dp)
          .size(62.dp)
          .rotate(20f)
          .clip(RoundedCornerShape(8.dp))
          .background(color.copy(alpha = 0.35f)),
    ) {
      if (cover != null) {
        coil3.compose.AsyncImage(
          model = cover,
          contentDescription = null,
          contentScale = androidx.compose.ui.layout.ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}
