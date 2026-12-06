package com.aria.music.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.aria.music.ui.utils.scrollToOnHighlight

@Composable
fun Material3SettingsGroup(
  title: String? = null,
  compact: Boolean = false,
  scrollState: ScrollState? = null,
  items: List<Material3SettingsItem>,
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    title?.let {
      Text(
        text = it.uppercase(),
        style =
          MaterialTheme.typography.labelLarge.copy(
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
          ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
          Modifier.padding(
            bottom = if (compact) 4.dp else 8.dp,
            top = if (compact) 4.dp else 8.dp,
            start = 8.dp,
          ),
      )
    }

    val cardShape = RoundedCornerShape(22.dp)
    val glass = useGlassSurfaces() && !compact
    val content = if (glass) floatingChipContentColor() else MaterialTheme.colorScheme.onSurface
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .then(if (glass) Modifier.glassCard(cardShape) else Modifier.glassCard(cardShape))
          .animateContentSize(),
    ) {
      items.forEachIndexed { index, item ->
        if (index > 0) {
          HorizontalDivider(
            modifier = Modifier.padding(start = if (compact) 62.dp else 70.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
          )
        }
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                if (item.isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent,
              ),
        ) {
          Material3SettingsItemRow(
            item = item,
            compact = compact,
            scrollState = scrollState,
            badgeColor =
              if (glass) content.copy(alpha = 0.16f)
              else
                SettingsBadgePalette[(index + (title?.hashCode() ?: 0)).mod(SettingsBadgePalette.size)]
                  .copy(alpha = 0.16f),
            iconColor =
              if (glass) content
              else SettingsBadgePalette[(index + (title?.hashCode() ?: 0)).mod(SettingsBadgePalette.size)],
            titleColor = if (glass) content else MaterialTheme.colorScheme.onSurface,
            subtitleColor =
              if (glass) content.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

private val SettingsBadgePalette =
  listOf(
    Color(0xFF7C4DDB), Color(0xFFE0457B), Color(0xFF2FA36B), Color(0xFFE08A1E),
    Color(0xFF2F7FE0), Color(0xFF1FA3A3), Color(0xFFD6455A), Color(0xFF8A5CF0),
  )

@Composable
private fun Material3SettingsItemRow(
  item: Material3SettingsItem,
  compact: Boolean = false,
  scrollState: ScrollState? = null,
  badgeColor: Color = Color.Gray,
  iconColor: Color = Color.White,
  titleColor: Color = Color.Unspecified,
  subtitleColor: Color = Color.Unspecified,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(
          enabled = item.enabled && item.onClick != null,
          onClick = { item.onClick?.invoke() },
        )
        .then(
          if (scrollState != null) Modifier.scrollToOnHighlight(scrollState, item.isHighlighted)
          else Modifier,
        )
        .padding(
          horizontal = if (compact) 14.dp else 16.dp,
          vertical = if (compact) 10.dp else 13.dp,
        ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (item.customIcon != null) {
      Box(
        modifier =
          Modifier.size(if (compact) 34.dp else 40.dp)
            .clip(item.iconShape ?: RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        item.customIcon.invoke()
      }
      Spacer(modifier = Modifier.width(if (compact) 14.dp else 20.dp))
    } else
      item.icon?.let { icon ->
        if (item.tintIcon) {
          val badge = if (item.enabled) badgeColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
          Box(
            modifier =
              Modifier.size(if (compact) 32.dp else 38.dp)
                .clip(item.iconShape ?: RoundedCornerShape(12.dp))
                .background(badge),
            contentAlignment = Alignment.Center,
          ) {
            if (item.showBadge) {
              BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.error) }) {
                Icon(painter = icon, contentDescription = null, tint = iconColor,
                  modifier = Modifier.size(if (compact) 18.dp else 22.dp))
              }
            } else {
              Icon(painter = icon, contentDescription = null, tint = iconColor,
                modifier = Modifier.size(if (compact) 18.dp else 22.dp))
            }
          }
        } else {
          Image(
            painter = icon,
            contentDescription = null,
            modifier =
              Modifier.size(if (compact) 32.dp else 38.dp)
                .clip(item.iconShape ?: RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop,
          )
        }

        Spacer(modifier = Modifier.width(if (compact) 12.dp else 14.dp))
      }

    Column(modifier = Modifier.weight(1f)) {
      ProvideTextStyle(
        MaterialTheme.typography.titleMedium.copy(
          fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
          color =
            if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            else titleColor.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.onSurface,
        ),
      ) {
        item.title()
      }

      item.description?.let { desc ->
        Spacer(modifier = Modifier.height(2.dp))
        ProvideTextStyle(
          MaterialTheme.typography.bodySmall.copy(
            color =
              if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              else subtitleColor.takeIf { it != Color.Unspecified }
                ?: MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        ) {
          desc()
        }
      }
    }

    item.trailingContent?.let { trailing ->
      Spacer(modifier = Modifier.width(8.dp))
      trailing()
    }
  }
}

data class Material3SettingsItem(
  val icon: Painter? = null,
  val customIcon: (@Composable () -> Unit)? = null,
  val title: @Composable () -> Unit,
  val description: (@Composable () -> Unit)? = null,
  val trailingContent: (@Composable () -> Unit)? = null,
  val showBadge: Boolean = false,
  val isHighlighted: Boolean = false,
  val tintIcon: Boolean = true,
  val iconShape: Shape? = null,
  val enabled: Boolean = true,
  val onClick: (() -> Unit)? = null,
)
