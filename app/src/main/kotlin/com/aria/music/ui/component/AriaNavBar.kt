package com.aria.music.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.aria.music.R
import com.aria.music.ui.screens.Screens

private val BarHeight = 60.dp

/**
 * Aria's bottom navigation: a round Profile button on the left, the main tabs in a
 * full-width bar in the middle (with Identify placed between Search and Library), and a
 * round Settings button on the right. The active tab gets a small purple line under it.
 */
@Composable
fun AriaNavBar(
  items: List<Screens>,
  isSelected: (Screens) -> Boolean,
  onItemClick: (Screens, Boolean) -> Unit,
  onIdentifyClick: (() -> Unit)?,
  onProfileClick: () -> Unit,
  onSettingsClick: () -> Unit,
  profileImageUrl: String?,
  profileSelected: Boolean,
  settingsSelected: Boolean,
  pureBlack: Boolean,
  modifier: Modifier = Modifier,
) {
  val containerColor =
    if (pureBlack) Color(0xFF121014) else MaterialTheme.colorScheme.surfaceContainerHigh
  val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    RoundBarButton(
      selected = profileSelected,
      containerColor = containerColor,
      outline = outline,
      contentDescription = "Profile",
      onClick = onProfileClick,
    ) {
      if (profileImageUrl != null) {
        AsyncImage(
          model = profileImageUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(30.dp).clip(CircleShape),
        )
      } else {
        Icon(
          painter = painterResource(R.drawable.person),
          contentDescription = null,
          modifier = Modifier.size(24.dp),
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceEvenly,
      modifier =
        Modifier.weight(1f)
          .height(BarHeight)
          .clip(RoundedCornerShape(22.dp))
          .background(containerColor)
          .border(1.dp, outline, RoundedCornerShape(22.dp)),
    ) {
      val library = items.firstOrNull { it == Screens.Library }
      items
        .filter { it != Screens.Library }
        .forEach { screen ->
          val selected = isSelected(screen)
          BarTab(
            iconRes = if (selected) screen.iconIdActive else screen.iconIdInactive,
            label = stringResource(screen.titleId),
            selected = selected,
            onClick = { onItemClick(screen, selected) },
            modifier = Modifier.weight(1f),
          )
        }
      if (onIdentifyClick != null) {
        BarTab(
          iconRes = R.drawable.mic,
          label = "Identify",
          selected = false,
          onClick = onIdentifyClick,
          modifier = Modifier.weight(1f),
        )
      }
      if (library != null) {
        val selected = isSelected(library)
        BarTab(
          iconRes = if (selected) library.iconIdActive else library.iconIdInactive,
          label = stringResource(library.titleId),
          selected = selected,
          onClick = { onItemClick(library, selected) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    RoundBarButton(
      selected = settingsSelected,
      containerColor = containerColor,
      outline = outline,
      contentDescription = stringResource(R.string.settings),
      onClick = onSettingsClick,
    ) {
      Icon(
        painter = painterResource(R.drawable.settings),
        contentDescription = null,
        modifier = Modifier.size(24.dp),
      )
    }
  }
}

@Composable
private fun RoundBarButton(
  selected: Boolean,
  containerColor: Color,
  outline: Color,
  contentDescription: String,
  onClick: () -> Unit,
  content: @Composable () -> Unit,
) {
  val ring by
    animateColorAsState(
      if (selected) MaterialTheme.colorScheme.primary else outline,
      label = "roundButtonRing",
    )
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier.size(BarHeight)
        .clip(CircleShape)
        .background(containerColor)
        .border(if (selected) 2.dp else 1.dp, ring, CircleShape)
        .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
  ) {
    content()
  }
}

@Composable
private fun BarTab(
  iconRes: Int,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor by
    animateColorAsState(
      if (selected) MaterialTheme.colorScheme.onSurface
      else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
      label = "tabColor",
    )
  val indicatorWidth: Dp by animateDpAsState(if (selected) 18.dp else 0.dp, label = "tabIndicator")
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier =
      modifier
        .fillMaxHeight()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          role = Role.Tab,
          onClick = onClick,
        ),
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = label,
      tint = contentColor,
      modifier = Modifier.size(24.dp),
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      color = contentColor,
      fontSize = 11.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
    )
    Spacer(Modifier.height(3.dp))
    Box(
      modifier =
        Modifier.width(indicatorWidth)
          .height(3.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(MaterialTheme.colorScheme.primary),
    )
  }
}
