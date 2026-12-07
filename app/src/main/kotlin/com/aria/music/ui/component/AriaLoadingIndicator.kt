package com.aria.music.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Aria's loading indicator: a small spinning record. It turns with your finger while you pull,
 * fades in with the pull distance, and spins freely while refreshing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AriaLoadingIndicator(
  state: PullToRefreshState,
  isRefreshing: Boolean,
  modifier: Modifier = Modifier,
) {
  val spin =
    rememberInfiniteTransition(label = "ariaLoader")
      .animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
      )
  val fraction = state.distanceFraction.coerceIn(0f, 1f)
  val visible = if (isRefreshing) 1f else fraction
  val primary = MaterialTheme.colorScheme.primary
  val disc = MaterialTheme.colorScheme.surfaceContainerHighest
  val groove = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
  Canvas(
    modifier =
      modifier
        .size(44.dp)
        .alpha(visible)
        .rotate(if (isRefreshing) spin.value else fraction * 270f),
  ) {
    val c = Offset(size.width / 2, size.height / 2)
    val r = size.minDimension / 2
    drawCircle(disc.copy(alpha = 0.55f), radius = r, center = c)
    drawCircle(Color.White.copy(alpha = 0.28f), radius = r - 0.75f, center = c, style = Stroke(1.5f))
    drawCircle(groove, radius = r * 0.82f, center = c, style = Stroke(1.2f))
    drawCircle(groove, radius = r * 0.64f, center = c, style = Stroke(1.2f))
    // A bright arc and a small label make the rotation easy to see.
    drawArc(
      color = primary,
      startAngle = -60f,
      sweepAngle = 90f,
      useCenter = false,
      topLeft = Offset(c.x - r * 0.9f, c.y - r * 0.9f),
      size = androidx.compose.ui.geometry.Size(r * 1.8f, r * 1.8f),
      style = Stroke(width = r * 0.14f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )
    drawCircle(primary, radius = r * 0.30f, center = c)
    drawCircle(Color.Black.copy(alpha = 0.75f), radius = r * 0.07f, center = c)
  }
}


/**
 * Aria's spinning record for every indeterminate loader (screens, dialogs, buttons). Same call
 * shape as CircularProgressIndicator so it can drop in anywhere. Frosted disc with a light edge.
 */
@Composable
fun AriaSpinner(
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  strokeWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
  trackColor: Color = Color.Unspecified,
  strokeCap: androidx.compose.ui.graphics.StrokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
) {
  val spin =
    rememberInfiniteTransition(label = "ariaSpinner")
      .animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
      )
  val accent = if (color == Color.Unspecified) MaterialTheme.colorScheme.primary else color
  val disc = MaterialTheme.colorScheme.surfaceContainerHighest
  val groove = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
  Canvas(modifier = modifier.size(40.dp).rotate(spin.value)) {
    val c = Offset(size.width / 2, size.height / 2)
    val r = size.minDimension / 2
    drawCircle(disc.copy(alpha = 0.55f), radius = r, center = c)
    drawCircle(Color.White.copy(alpha = 0.28f), radius = r - 0.75f, center = c, style = Stroke(1.5f))
    drawCircle(groove, radius = r * 0.7f, center = c, style = Stroke(1f))
    drawArc(
      color = accent,
      startAngle = -60f,
      sweepAngle = 90f,
      useCenter = false,
      topLeft = Offset(c.x - r * 0.88f, c.y - r * 0.88f),
      size = androidx.compose.ui.geometry.Size(r * 1.76f, r * 1.76f),
      style = Stroke(width = r * 0.16f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
    )
    drawCircle(accent, radius = r * 0.28f, center = c)
    drawCircle(Color.Black.copy(alpha = 0.7f), radius = r * 0.07f, center = c)
  }
}
