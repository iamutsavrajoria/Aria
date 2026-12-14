package com.aria.music.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.aria.music.BuildConfig
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.R
import com.aria.music.extras.component.UpdateInfoDialog
import com.aria.music.extras.updater.autoClearOldApks
import com.aria.music.extras.updater.getAutoUpdateCheckSetting
import com.aria.music.extras.updater.getBetaUpdatesSetting
import com.aria.music.extras.updater.getDownloadedApkCount
import com.aria.music.extras.updater.getUpdateAvailableState
import com.aria.music.extras.updater.getUpdateNotificationsSetting
import com.aria.music.ui.component.IconButton
import com.aria.music.ui.component.Material3SettingsGroup
import com.aria.music.ui.component.Material3SettingsItem
import com.aria.music.ui.utils.backToMain
import com.aria.music.ui.utils.parseMarkdownToSections
import com.aria.music.ui.utils.parseSimpleMarkdown
import com.aria.music.ui.utils.safeOpenUri
import org.json.JSONObject

/**
 * Settings screen for managing app updates, checking for new releases, and displaying the latest
 * release notes ("What's New").
 *
 * @param navController Navigation controller for screen transitions.
 * @param scrollBehavior Top app bar scroll behavior.
 * @param highlightKey Optional key to highlight a specific settings item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSettings(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val scrollState = androidx.compose.foundation.rememberScrollState()

  val context = LocalContext.current
  var autoUpdateEnabled by remember { mutableStateOf(getAutoUpdateCheckSetting(context)) }
  var updateNotificationsEnabled by remember {
    mutableStateOf(getUpdateNotificationsSetting(context))
  }
  var betaUpdatesEnabled by remember { mutableStateOf(getBetaUpdatesSetting(context)) }
  val isUpdateAvailable = getUpdateAvailableState(context) && autoUpdateEnabled
  var apkCount by remember { mutableStateOf(getDownloadedApkCount(context)) }
  var showInfoDialog by remember { mutableStateOf(false) }
  var releaseNotes by remember { mutableStateOf<String?>(null) }
  var latestVersion by remember { mutableStateOf<String?>(null) }
  var checkFailed by remember { mutableStateOf(false) }
  var popupHidden by remember {
    mutableStateOf(com.aria.music.extras.updater.isUpdatePopupHidden(context))
  }

  LaunchedEffect(Unit) {
    autoClearOldApks(context)
    apkCount = getDownloadedApkCount(context)

    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
      try {
        val url =
          java.net.URL("https://api.github.com/repos/iamutsavrajoria/Aria/releases/latest")
        val json = url.openStream().bufferedReader().use { it.readText() }
        val targetRelease = JSONObject(json)
        releaseNotes = com.aria.music.extras.updater.stripInstallSection(targetRelease.getString("body"))
        latestVersion = targetRelease.getString("tag_name").removePrefix("v")
      } catch (e: Exception) {
        checkFailed = true
      }
    }
  }

  if (showInfoDialog) {
    UpdateInfoDialog(onDismiss = { showInfoDialog = false })
  }

  Column(
    Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
      )
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
      ),
    )

    Spacer(modifier = Modifier.height(16.dp))

    val newer = latestVersion?.let { it != BuildConfig.VERSION_NAME.removePrefix("v") } == true
    Material3SettingsGroup(
      scrollState = scrollState,
      title = stringResource(R.string.app_updates_title),
      items =
        listOf(
          Material3SettingsItem(
            icon = painterResource(R.drawable.info),
            title = { Text("Current version") },
            description = { Text(BuildConfig.VERSION_NAME) },
          ),
          Material3SettingsItem(
            isHighlighted = (highlightKey == stringResource(R.string.system_update)),
            icon = painterResource(R.drawable.update),
            title = { Text("Latest version") },
            description = {
              when {
                latestVersion != null && newer ->
                  Text("$latestVersion · update available", color = MaterialTheme.colorScheme.primary)
                latestVersion != null -> Text("$latestVersion · you're up to date")
                checkFailed -> Text("Couldn't check right now")
                else -> Text("Checking…")
              }
            },
            onClick =
              if (newer) {
                { context.safeOpenUri("https://github.com/iamutsavrajoria/Aria/releases/latest") }
              } else null,
          ),
          Material3SettingsItem(
            icon = painterResource(R.drawable.notification),
            title = { Text("Show update popup") },
            description = { Text("Ask when a new version is out") },
            trailingContent = {
              com.aria.music.ui.component.AriaSwitch(
                checked = !popupHidden,
                onCheckedChange = {
                  popupHidden = !it
                  com.aria.music.extras.updater.saveUpdatePopupHidden(context, !it)
                },
              )
            },
            onClick = {
              popupHidden = !popupHidden
              com.aria.music.extras.updater.saveUpdatePopupHidden(context, popupHidden)
            },
          ),
        ),
    )

    Spacer(modifier = Modifier.height(16.dp))

    releaseNotes?.let { notes ->
      com.aria.music.ui.component.PreferenceGroupTitle(title = "What's New")
      androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        colors =
          androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
          val (effectiveDescription, effectiveSections) =
            remember(notes) { parseMarkdownToSections(notes) }

          if (!effectiveDescription.isNullOrBlank()) {
            Text(
              text = parseSimpleMarkdown(effectiveDescription, MaterialTheme.colorScheme.primary),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(bottom = 8.dp),
            )
          }

          if (effectiveSections.isNotEmpty()) {
            effectiveSections.forEachIndexed { sectionIndex, section ->
              if (section.title.isNotBlank()) {
                Text(
                  text = parseSimpleMarkdown(section.title, MaterialTheme.colorScheme.primary),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier =
                    Modifier.padding(
                      top =
                        if (sectionIndex == 0 && effectiveDescription.isNullOrBlank()) 0.dp
                        else 10.dp,
                      bottom = 4.dp,
                    ),
                )
              }
              section.items.forEach { item ->
                if (item.isNotBlank()) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "•",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = parseSimpleMarkdown(item.trim(), MaterialTheme.colorScheme.primary),
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          } else if (effectiveDescription.isNullOrBlank()) {
            Text(
              text = parseSimpleMarkdown(notes, MaterialTheme.colorScheme.primary),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }

    Spacer(modifier = Modifier.height(16.dp))

    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }

  TopAppBar(
    title = { Text(stringResource(R.string.update_settings_title)) },
    navigationIcon = {
      IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
      }
    },
  )
}
