package com.aria.music.ui.screens

import androidx.compose.foundation.background
import com.aria.music.ui.component.glassCard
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.aria.music.R
import com.aria.music.constants.AccountNameKey
import com.aria.music.constants.InnerTubeCookieKey
import com.aria.music.constants.SpotifyAccountAvatarUrlKey
import com.aria.music.constants.SpotifyAccountNameKey
import com.aria.music.constants.SpotifySpDcKey
import com.aria.music.utils.rememberPreference

/** Profile tab: who you are, which services are connected, then your listening stats. */
@Composable
fun ProfileScreen(navController: NavController) {
  StatsScreen(
    navController = navController,
    title = "Profile",
    header = { ProfileHeader(navController) },
  )
}

@Composable
private fun ProfileHeader(navController: NavController) {
  val (ytName) = rememberPreference(AccountNameKey, "")
  val (ytCookie) = rememberPreference(InnerTubeCookieKey, "")
  val (spotifyName) = rememberPreference(SpotifyAccountNameKey, "")
  val (spotifyAvatar) = rememberPreference(SpotifyAccountAvatarUrlKey, "")
  val (spotifySpDc) = rememberPreference(SpotifySpDcKey, "")

  val googleConnected = "SAPISID" in ytCookie
  val spotifyConnected = spotifySpDc.isNotBlank()
  val displayName =
    spotifyName.ifBlank { ytName }.trim().ifBlank { "Guest" }

  val glass = com.aria.music.ui.component.useGlassSurfaces()
  val onCard =
    if (glass) com.aria.music.ui.component.glassCardContentColor()
    else MaterialTheme.colorScheme.onSurface
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier.fillMaxWidth()
          .glassCard(RoundedCornerShape(28.dp))
          .padding(16.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(72.dp)
            .clip(CircleShape)
            .background(
              Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
              ),
            ),
      ) {
        if (spotifyAvatar.isNotBlank()) {
          AsyncImage(
            model = spotifyAvatar,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(72.dp).clip(CircleShape),
          )
        } else {
          Icon(
            painter = painterResource(R.drawable.person),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(36.dp),
          )
        }
      }
      Spacer(Modifier.width(16.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = displayName,
          color = onCard,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text =
            when {
              spotifyConnected && googleConnected -> "Spotify and YouTube Music connected"
              spotifyConnected -> "Spotify connected"
              googleConnected -> "YouTube Music connected"
              else -> "Listening as guest"
            },
          style = MaterialTheme.typography.bodyMedium,
          color = if (glass) onCard.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(Modifier.height(16.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      ProfileAction(
        iconRes = R.drawable.account,
        label = "Accounts",
        onClick = { navController.navigate("settings/account") },
        modifier = Modifier.weight(1f),
      )
      ProfileAction(
        iconRes = R.drawable.star,
        label = "Wrapped",
        onClick = { navController.navigate("wrapped") },
        modifier = Modifier.weight(1f),
      )
      ProfileAction(
        iconRes = R.drawable.music_history,
        label = "History",
        onClick = { navController.navigate("history") },
        modifier = Modifier.weight(1f),
      )
    }

    if (!spotifyConnected || !googleConnected) {
      Spacer(Modifier.height(8.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (!spotifyConnected) {
          ProfileAction(
            iconRes = R.drawable.ic_spotify,
            label = "Connect Spotify",
            onClick = { navController.navigate("settings/spotify_login") },
            modifier = Modifier.weight(1f),
          )
        }
        if (!googleConnected) {
          ProfileAction(
            iconRes = R.drawable.login,
            label = "Sign in to Google",
            onClick = { navController.navigate("login") },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    Spacer(Modifier.height(20.dp))
    Text(
      text = "Your stats",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(4.dp))
  }
}

@Composable
private fun ProfileAction(
  iconRes: Int,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val glass = com.aria.music.ui.component.useGlassSurfaces()
  val onCard =
    if (glass) com.aria.music.ui.component.glassCardContentColor()
    else MaterialTheme.colorScheme.onSurface
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .then(
          if (glass) Modifier.glassCard(RoundedCornerShape(16.dp))
          else
            Modifier.clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 12.dp, horizontal = 8.dp),
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      tint = if (glass) onCard else MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp),
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = label,
      color = onCard,
      style = MaterialTheme.typography.labelLarge,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
