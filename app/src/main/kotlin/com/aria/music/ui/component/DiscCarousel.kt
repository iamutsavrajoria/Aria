package com.aria.music.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlin.math.min

/** One entry in the disc carousel. */
data class DiscItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val thumbnailUrl: String?,
)

/**
 * Featured songs shown as a vinyl disc in the middle with the previous and next covers peeking
 * in from the edges. The round cover in the centre stays still while the grooves spin, and they
 * keep turning, and the carousel moves to the next song by itself. Swipe or tap a side cover to
 * change song; tap the disc to play.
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
  var index by rememberSaveable { mutableIntStateOf(0) }
  if (index >= items.size) index = 0
  val current = items[index]
  val prev = items[(index - 1 + items.size) % items.size]
  val next = items[(index + 1) % items.size]

  // The record never stops turning; it just turns a bit faster for the song that's playing.
  val playingThis = isPlaying && playingId == current.id
  val rotation = remember { Animatable(0f) }
  LaunchedEffect(playingThis) {
    val period = if (playingThis) 4000 else 7000
    while (true) {
      val start = rotation.value % 360f
      rotation.snapTo(start)
      rotation.animateTo(start + 360f, tween(durationMillis = period, easing = LinearEasing))
    }
  }
  // Move on to the next featured song every few seconds, unless that song is playing.
  LaunchedEffect(index, items.size, playingThis) {
    if (!playingThis && items.size > 1) {
      delay(6000)
      index = (index + 1) % items.size
    }
  }

  var dragTotal by remember { mutableFloatStateOf(0f) }
  val goPrev = { index = (index - 1 + items.size) % items.size }
  val goNext = { index = (index + 1) % items.size }

  Column(modifier = modifier.fillMaxWidth()) {
    BoxWithConstraints(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier.fillMaxWidth().height(300.dp).pointerInput(items.size) {
          detectHorizontalDragGestures(
            onDragStart = { dragTotal = 0f },
            onDragEnd = {
              if (abs(dragTotal) > 60f) {
                if (dragTotal < 0) goNext() else goPrev()
              }
              dragTotal = 0f
            },
            onDragCancel = { dragTotal = 0f },
            onHorizontalDrag = { change, amount ->
              change.consume()
              dragTotal += amount
            },
          )
        },
    ) {
      val discSize = min(260f, maxWidth.value * 0.66f).dp
      val sideWidth = 110.dp
      val sideHeight = 220.dp

      // Side covers peek in from the edges; half of each one sits off screen.
      SideCover(
        url = prev.thumbnailUrl,
        onClick = goPrev,
        modifier =
          Modifier.align(Alignment.CenterStart)
            .offset(x = -sideWidth / 2)
            .width(sideWidth)
            .height(sideHeight),
      )
      SideCover(
        url = next.thumbnailUrl,
        onClick = goNext,
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .offset(x = sideWidth / 2)
            .width(sideWidth)
            .height(sideHeight),
      )

      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(discSize)
            .clip(CircleShape)
            .combinedClickable(
              onClick = { onPlay(current) },
              onLongClick = { onLongPress(current) },
            ),
      ) {
        VinylDisc(modifier = Modifier.fillMaxSize().rotate(rotation.value))
        AnimatedContent(
          targetState = current.thumbnailUrl,
          transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
          label = "discCover",
        ) { url ->
          AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(discSize * 0.46f)
                .clip(CircleShape)
                .border(3.dp, Color.Black.copy(alpha = 0.6f), CircleShape),
          )
        }
        // Spindle hole
        Box(
          modifier =
            Modifier.size(10.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surface),
        )
      }
    }

    Spacer(Modifier.height(10.dp))
    Text(
      text = current.title,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
    )
    Text(
      text = current.subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
    )
    Spacer(Modifier.height(10.dp))
    Row(
      horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
      modifier = Modifier.fillMaxWidth(),
    ) {
      items.indices.forEach { i ->
        val selected = i == index
        Box(
          modifier =
            Modifier.height(6.dp)
              .width(if (selected) 18.dp else 6.dp)
              .clip(CircleShape)
              .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
              )
              .clickable { index = i },
        )
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun SideCover(url: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
  AsyncImage(
    model = url,
    contentDescription = null,
    contentScale = ContentScale.Crop,
    modifier =
      modifier
        .graphicsLayer { alpha = 0.85f }
        .clip(RoundedCornerShape(20.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .clickable(onClick = onClick),
  )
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
