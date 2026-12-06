package com.aria.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.aria.music.BuildConfig
import com.aria.music.R
import com.aria.music.constants.AccountNameKey
import com.aria.music.constants.InnerTubeCookieKey
import com.aria.music.constants.SpotifyAccountAvatarUrlKey
import com.aria.music.constants.SpotifyAccountNameKey
import com.aria.music.constants.SpotifySpDcKey
import com.aria.music.utils.rememberPreference

/** One row on the Settings home page. */
data class SettingsEntry(
  val title: String,
  val subtitle: String,
  val icon: Int,
  val badge: Color,
  val onClick: () -> Unit,
  val subtitleIsAlert: Boolean = false,
)

/** Purple card at the top of Settings: who is signed in and which services are connected. */
@Composable
fun SettingsProfileCard(onClick: () -> Unit) {
  val (ytName) = rememberPreference(AccountNameKey, "")
  val (ytCookie) = rememberPreference(InnerTubeCookieKey, "")
  val (spotifyName) = rememberPreference(SpotifyAccountNameKey, "")
  val (spotifyAvatar) = rememberPreference(SpotifyAccountAvatarUrlKey, "")
  val (spotifySpDc) = rememberPreference(SpotifySpDcKey, "")
  val googleConnected = "SAPISID" in ytCookie
  val spotifyConnected = spotifySpDc.isNotBlank()
  val name = spotifyName.ifBlank { ytName }.trim().ifBlank { "Guest" }

  val container = MaterialTheme.colorScheme.primaryContainer
  val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
  val shape = RoundedCornerShape(24.dp)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(container)
        .border(1.dp, onContainer.copy(alpha = 0.12f), shape)
        .clickable(onClick = onClick),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(16.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
      ) {
        if (spotifyAvatar.isNotBlank()) {
          AsyncImage(
            model = spotifyAvatar,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(56.dp).clip(CircleShape),
          )
        } else {
          Icon(
            painter = painterResource(R.drawable.person),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(30.dp),
          )
        }
      }
      Spacer(Modifier.width(14.dp))
      Column(Modifier.weight(1f)) {
        Text(
          text = name,
          color = onContainer,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Accounts & connected services",
          color = onContainer.copy(alpha = 0.75f),
          style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(7.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ServiceChip(if (spotifyConnected) "Spotify ✓" else "Spotify", onContainer)
          ServiceChip(if (googleConnected) "YouTube Music ✓" else "YouTube Music", onContainer)
        }
      }
      Icon(
        painter = painterResource(R.drawable.navigate_next),
        contentDescription = null,
        tint = onContainer.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
private fun ServiceChip(text: String, color: Color) {
  Text(
    text = text,
    color = color,
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.Bold,
    modifier =
      Modifier.clip(CircleShape)
        .background(color.copy(alpha = 0.12f))
        .padding(horizontal = 8.dp, vertical = 3.dp),
  )
}

/** The four big shortcut tiles, two per row. */
@Composable
fun SettingsTiles(tiles: List<SettingsEntry>) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    tiles.chunked(2).forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        row.forEach { SettingsTile(it, Modifier.weight(1f)) }
        if (row.size == 1) Spacer(Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun SettingsTile(entry: SettingsEntry, modifier: Modifier) {
  val shape = RoundedCornerShape(20.dp)
  Column(
    verticalArrangement = Arrangement.SpaceBetween,
    modifier =
      modifier
        .height(100.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), shape)
        .clickable(onClick = entry.onClick)
        .padding(14.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.size(34.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(entry.badge.copy(alpha = 0.2f)),
    ) {
      Icon(
        painter = painterResource(entry.icon),
        contentDescription = null,
        tint = entry.badge,
        modifier = Modifier.size(20.dp),
      )
    }
    Column {
      Text(
        text = entry.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = entry.subtitle,
        style = MaterialTheme.typography.labelSmall,
        color =
          if (entry.subtitleIsAlert) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/** A titled card of rows with coloured icon badges. */
@Composable
fun SettingsBadgeGroup(title: String, entries: List<SettingsEntry>) {
  if (entries.isEmpty()) return
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.ExtraBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
  )
  val shape = RoundedCornerShape(22.dp)
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), shape),
  ) {
    entries.forEachIndexed { i, entry ->
      if (i > 0) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier.fillMaxWidth()
            .clickable(onClick = entry.onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(entry.badge),
        ) {
          Icon(
            painter = painterResource(entry.icon),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
          Text(
            text = entry.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = entry.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color =
              if (entry.subtitleIsAlert) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(
          painter = painterResource(R.drawable.navigate_next),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
      }
    }
  }
  Spacer(Modifier.height(20.dp))
}

@Composable
fun SettingsFooter() {
  Text(
    text = "Aria v${BuildConfig.VERSION_NAME}\nMade by iamutsavrajoria",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
  )
}

object SettingsBadgeColors {
  val purple = Color(0xFF7C4DDB)
  val pink = Color(0xFFE0457B)
  val green = Color(0xFF2FA36B)
  val orange = Color(0xFFE08A1E)
  val blue = Color(0xFF2F7FE0)
  val violet = Color(0xFF8A5CF0)
  val red = Color(0xFFD6455A)
  val teal = Color(0xFF1FA3A3)
  val slate = Color(0xFF5B6475)
  val magenta = Color(0xFFC25FD6)
}
