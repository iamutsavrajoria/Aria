package com.aria.music.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Material3MenuGroup(items: List<Material3MenuItemData>, modifier: Modifier = Modifier) {
  // One rounded card per group, rows split by thin dividers; frosted when glass is on.
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .glassCard(RoundedCornerShape(24.dp), MaterialTheme.colorScheme.surfaceContainer),
  ) {
    items.forEachIndexed { index, item ->
      if (index > 0) {
        androidx.compose.material3.HorizontalDivider(
          modifier = Modifier.padding(horizontal = 16.dp),
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        )
      }
      val rowTint = item.cardColors?.containerColor
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .animateContentSize()
            .let { mod ->
              if (rowTint != null && rowTint != androidx.compose.ui.graphics.Color.Unspecified)
                mod.background(rowTint)
              else mod
            }
            .let { mod -> if (item.onClick != null) mod.clickable(onClick = item.onClick) else mod },
      ) {
        if (item.customComposable != null) {
          item.customComposable.invoke()
        } else {
          Material3MenuItemRow(item = item)
        }
      }
    }
  }
}

@Composable
private fun Material3MenuItemRow(item: Material3MenuItemData) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    item.icon?.let { icon ->
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        icon()
      }
      Spacer(modifier = Modifier.width(14.dp))
    }

    Column(modifier = Modifier.weight(1f)) {
      ProvideTextStyle(MaterialTheme.typography.titleMedium) { item.title?.invoke() }

      item.description?.let { desc ->
        Spacer(modifier = Modifier.height(2.dp))
        ProvideTextStyle(
          MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

data class Material3MenuItemData(
  val icon: (@Composable () -> Unit)? = null,
  val title: (@Composable () -> Unit)? = null,
  val description: (@Composable () -> Unit)? = null,
  val onClick: (() -> Unit)? = null,
  val cardColors: CardColors? = null,
  val trailingContent: (@Composable () -> Unit)? = null,
  val customComposable: (@Composable () -> Unit)? = null,
)
