@file:OptIn(ExperimentalMaterial3Api::class)

package com.aria.music.ui.screens.settings

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import com.aria.music.ui.component.GlassIconButton

import android.app.Activity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.navigation.NavController
import com.aria.music.LocalPlayerAwareWindowInsets
import com.aria.music.R
import com.aria.music.constants.AppIconTypeKey
import com.aria.music.utils.AppIconType
import com.aria.music.utils.IconUtils
import com.aria.music.utils.rememberEnumPreference
import kotlinx.coroutines.launch

@Composable
fun AppIconSettingsScreen(
  navController: NavController,
  activity: Activity,
  snackbarHostState: SnackbarHostState,
) {
  val (appIconType, onAppIconTypeChange) =
    rememberEnumPreference(AppIconTypeKey, defaultValue = AppIconType.DEFAULT)
  val coroutineScope = rememberCoroutineScope()

  fun handleIconChange(iconType: AppIconType) {
    if (appIconType == iconType) return
    onAppIconTypeChange(iconType)
    IconUtils.setIcon(activity, iconType)
    coroutineScope.launch {
      val result =
        snackbarHostState.showSnackbar(
          message = "Icon updated, restart to apply",
          actionLabel = "Restart",
        )
      if (result == SnackbarResult.ActionPerformed) {
        val packageManager = activity.packageManager
        val intent = packageManager.getLaunchIntentForPackage(activity.packageName)
        if (intent != null) {
          val componentName = intent.component
          val mainIntent = android.content.Intent.makeRestartActivityTask(componentName)
          activity.startActivity(mainIntent)
          Runtime.getRuntime().exit(0)
        }
      }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        title = { Text("App Icon", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          GlassIconButton(onClick = { navController.navigateUp() }) {
            Icon(painter = painterResource(R.drawable.arrow_back), contentDescription = "Back")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    val icons =
      listOf(
          AppIconOption(
            AppIconType.DEFAULT,
            "Aria",
            "The default Aria icon",
            R.mipmap.ic_launcher,
          ),
          AppIconOption(AppIconType.PRISM, "Prism", "Glassy neon note", R.mipmap.ic_launcher_prism),
          AppIconOption(AppIconType.SUMMIT, "Summit", "Starry mountain night", R.mipmap.ic_launcher_summit),
          AppIconOption(AppIconType.GOLD, "Onyx", "Black and white", R.mipmap.ic_launcher_gold),
          AppIconOption(AppIconType.CHROME, "Spectrum", "Rainbow glass", R.mipmap.ic_launcher_chrome),
          AppIconOption(AppIconType.DUSK, "Neon city", "Synthwave skyline", R.mipmap.ic_launcher_dusk),
          AppIconOption(AppIconType.AURORA, "Aurora", "Purple light waves", R.mipmap.ic_launcher_aurora),
          AppIconOption(AppIconType.SAKURA, "Forest", "Moonlit pines", R.mipmap.ic_launcher_sakura),
          AppIconOption(AppIconType.FROST, "Frost", "Silver waves", R.mipmap.ic_launcher_frost),
          AppIconOption(AppIconType.PULSE, "Pop", "Pop-art dots", R.mipmap.ic_launcher_pulse),
        )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.surface)
          .verticalScroll(rememberScrollState())
          .windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
          )
          .padding(innerPadding)
          .padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Choose your launcher icon",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
      )

      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        icons.chunked(3).forEach { rowIcons ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowIcons.forEach { option ->
              AppIconTile(
                option = option,
                isSelected = (appIconType == option.type),
                onClick = { handleIconChange(option.type) },
                modifier = Modifier.weight(1f),
              )
            }
            repeat(3 - rowIcons.size) { Spacer(Modifier.weight(1f)) }
          }
        }
      }

      Spacer(
        modifier =
          Modifier.windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
          ),
      )
      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

data class AppIconOption(
  val type: AppIconType,
  val title: String,
  val description: String,
  val iconRes: Int,
)

@Composable
fun AppIconRow(option: AppIconOption, isSelected: Boolean, onClick: () -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val context = LocalContext.current
    val bitmap =
      remember(option.iconRes) {
        val drawable = ContextCompat.getDrawable(context, option.iconRes)
        drawable?.toBitmap(width = 192, height = 192)?.asImageBitmap()
      }

    Box(
      modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center,
    ) {
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = null,
          modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
        )
      }
    }

    Spacer(modifier = Modifier.width(20.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = option.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = option.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.width(8.dp))
    RadioButton(selected = isSelected, onClick = onClick)
  }
}

/** One icon in the picker grid. The launcher icon is drawn with its safe-zone crop, so artwork stays inside the box. */
@Composable
fun AppIconTile(
  option: AppIconOption,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val bitmap =
    remember(option.iconRes) {
      ContextCompat.getDrawable(context, option.iconRes)
        ?.toBitmap(width = 324, height = 324)
        ?.asImageBitmap()
    }
  val shape = RoundedCornerShape(22.dp)
  Column(
    modifier =
      modifier
        .clip(shape)
        .background(
          if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
          else MaterialTheme.colorScheme.surfaceContainerHigh,
        )
        .then(
          if (isSelected)
            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape)
          else Modifier,
        )
        .clickable(onClick = onClick)
        .padding(vertical = 14.dp, horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)),
      contentAlignment = Alignment.Center,
    ) {
      if (bitmap != null) {
        // An adaptive icon is a 108dp canvas of which only the middle 72dp is shown on a phone.
        Image(
          bitmap = bitmap,
          contentDescription = option.title,
          contentScale = androidx.compose.ui.layout.ContentScale.Crop,
          modifier =
            Modifier.fillMaxSize().graphicsLayer {
              scaleX = 1.5f
              scaleY = 1.5f
            },
        )
      }
    }
    Spacer(Modifier.height(8.dp))
    Text(
      option.title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
    Text(
      option.description,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
    )
  }
}
