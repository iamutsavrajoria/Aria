package com.aria.music.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One entry in the disc carousel. */
data class DiscItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val thumbnailUrl: String?,
)

private fun floorMod(a: Int, n: Int) = ((a % n) + n) % n

/**
 * Featured songs as records on one continuous track. The position is a single float: 0.0 is the
 * first record centred, 1.0 the second, and so on, wrapping round. Dragging, tapping a neighbour,
 * the dots and the automatic advance all just animate that one number, so every move is a glide.
 * The records keep turning at a constant speed. Tapping the centred record plays that song only.
 */
@Composable
fun DiscCarousel(
  items: List<DiscItem>,
  playingId: String?,
  isPlaying: Boolean,
  onPlay: (DiscItem) -> Unit,
  onLongPress: (DiscItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  val n = items.size
  val pos = remember { Animatable(0f) }
  val scope = rememberCoroutineScope()
  var interaction by remember { mutableIntStateOf(0) }
  var dragging by remember { mutableStateOf(false) }
  val currentOnPlay by rememberUpdatedState(onPlay)
  val currentOnLong by rememberUpdatedState(onLongPress)

  fun glideTo(target: Int) {
    interaction++
    scope.launch {
      pos.animateTo(
        target.toFloat(),
        spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessLow * 1.6f),
      )
    }
  }

  // Constant-speed spin shared by every record; read only while drawing so nothing recomposes.
  val spin = rememberInfiniteTransition(label = "spin")
  val rotation =
    spin.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
      label = "rot",
    )

  // Move on every few seconds, whatever is playing. Any touch restarts the wait.
  LaunchedEffect(n, interaction) {
    if (n < 2) return@LaunchedEffect
    while (true) {
      delay(4500)
      if (!dragging && !pos.isRunning) {
        pos.animateTo(
          pos.value.roundToInt() + 1f,
          tween(900, easing = FastOutSlowInEasing),
        )
      }
    }
  }

  val centreIndex = floorMod(pos.value.roundToInt(), n)

  Box(modifier = modifier.fillMaxWidth()) {
    // The current cover, blurred, behind everything: the panel takes on the song's colours.
    Crossfade(
      targetState = items[centreIndex].thumbnailUrl,
      animationSpec = tween(600),
      modifier = Modifier.matchParentSize(),
      label = "panelCover",
    ) { url ->
      AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().blur(14.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded).graphicsLayer { alpha = 0.3f },
      )
    }
    Box(
      Modifier.matchParentSize().background(MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)),
    )
  Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
    BoxWithConstraints(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxWidth().height(290.dp).pointerInput(n) {
          var startPos = 0f
          detectHorizontalDragGestures(
            onDragStart = {
              dragging = true
              startPos = pos.value
              scope.launch { pos.stop() }
            },
            onDragEnd = {
              dragging = false
              val moved = pos.value - startPos
              val base = startPos.roundToInt()
              glideTo(
                when {
                  moved > 0.12f -> base + 1
                  moved < -0.12f -> base - 1
                  else -> base
                },
              )
            },
            onDragCancel = {
              dragging = false
              glideTo(pos.value.roundToInt())
            },
            onHorizontalDrag = { change, amount ->
              change.consume()
              val spacingPx = size.width * 0.5f
              scope.launch { pos.snapTo(pos.value - amount / spacingPx) }
            },
          )
        },
    ) {
      val discSize = min(250f, maxWidth.value * 0.64f).dp
      val spacing = discSize * 0.86f
      val base = floor(pos.value).toInt()
      // Only the records near the centre are drawn: two either side.
      for (k in (base - 1)..(base + 2)) {
        val item = items[floorMod(k, n)]
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(discSize)
              .zIndex(2f - abs(k - pos.value))
              .graphicsLayer {
                val d = k - pos.value
                val ad = abs(d).coerceAtMost(1.6f)
                translationX = d * spacing.toPx()
                val sc = 1f - 0.26f * ad
                scaleX = sc
                scaleY = sc
                alpha = (1f - 0.45f * ad).coerceIn(0f, 1f)
              }
              .clip(CircleShape)
              .combinedClickable(
                onClick = {
                  if (k == pos.value.roundToInt()) currentOnPlay(item) else glideTo(k)
                },
                onLongClick = { currentOnLong(item) },
              ),
        ) {
          VinylDisc(modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation.value })
          AsyncImage(
            model = item.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(discSize * 0.46f)
                .clip(CircleShape)
                .border(3.dp, Color.Black.copy(alpha = 0.6f), CircleShape),
          )
          Box(
            modifier =
              Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    val current = items[centreIndex]
    Text(
      text = current.title,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier =
        Modifier.fillMaxWidth().padding(horizontal = 32.dp).graphicsLayer {
          alpha = (1f - 2f * abs(pos.value - pos.value.roundToInt())).coerceIn(0f, 1f)
        },
    )
    Text(
      text = current.subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier =
        Modifier.fillMaxWidth().padding(horizontal = 32.dp).graphicsLayer {
          alpha = (1f - 2f * abs(pos.value - pos.value.roundToInt())).coerceIn(0f, 1f)
        },
    )
    Spacer(Modifier.height(10.dp))
    Row(
      horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
      modifier = Modifier.fillMaxWidth(),
    ) {
      items.indices.forEach { i ->
        val selected = i == centreIndex
        Box(
          modifier =
            Modifier.height(6.dp)
              .width(if (selected) 18.dp else 6.dp)
              .clip(CircleShape)
              .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
              )
              .clickable {
                // Take the shortest way round to the chosen record.
                val cur = pos.value.roundToInt()
                var diff = floorMod(i - floorMod(cur, n), n)
                if (diff > n / 2) diff -= n
                if (diff != 0) glideTo(cur + diff)
              },
        )
      }
    }
    Spacer(Modifier.height(8.dp))
  }
  }
}

/** Black record with grooves and a light sheen; the sheen makes the rotation visible. */
@Composable
private fun VinylDisc(modifier: Modifier = Modifier) {
  val accent = MaterialTheme.colorScheme.primary
  Canvas(modifier = modifier) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(Color(0xFF111015), radius = r, center = c)
    var gr = r * 0.97f
    var i = 0
    while (gr > r * 0.5f) {
      drawCircle(
        color = Color.White.copy(alpha = if (i % 3 == 0) 0.07f else 0.035f),
        radius = gr,
        center = c,
        style = Stroke(width = 1f),
      )
      gr -= r * 0.025f
      i++
    }
    drawCircle(
      brush =
        Brush.sweepGradient(
          0f to Color.Transparent,
          0.08f to Color.White.copy(alpha = 0.16f),
          0.16f to Color.Transparent,
          0.5f to Color.Transparent,
          0.58f to accent.copy(alpha = 0.18f),
          0.66f to Color.Transparent,
          1f to Color.Transparent,
          center = c,
        ),
      radius = r,
      center = c,
    )
    drawCircle(
      color = accent.copy(alpha = 0.5f),
      radius = r - 1.5f,
      center = c,
      style = Stroke(width = 2f),
    )
  }
}
