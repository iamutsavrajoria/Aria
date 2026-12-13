package com.aria.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Colour for text and icons sitting on a floating header chip, following the theme and glass. */
@Composable
fun floatingChipContentColor(): Color {
  val glass = LocalGlassEffectConfig.current
  return when {
    glass.isEnabledFor(GlassComponent.NAV_BAR) && glass.textColor.isSpecified -> glass.textColor
    glass.isEnabledFor(GlassComponent.NAV_BAR) ->
      if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White
    else -> MaterialTheme.colorScheme.onSurface
  }
}

/**
 * The floating surface used by the Home header: liquid glass when glass is on for the bar,
 * otherwise a tinted container from the current theme with a soft outline and shadow.
 */
@Composable
fun Modifier.floatingChip(shape: CornerBasedShape = RoundedCornerShape(percent = 50)): Modifier {
  val glass = LocalGlassEffectConfig.current
  val useGlass = glass.isEnabledFor(GlassComponent.NAV_BAR)
  val base = this.shadow(6.dp, shape).clip(shape)
  return if (useGlass) {
    base.liquidGlass(config = glass, shape = shape)
      .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
  } else {
    base.background(MaterialTheme.colorScheme.surfaceContainerHigh)
      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), shape)
  }
}

/** Round floating icon button for the Home header. */
@Composable
fun FloatingHeaderButton(
  iconRes: Int,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .padding(horizontal = 8.dp)
        .size(48.dp)
        .floatingChip(CircleShape)
        .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = contentDescription,
      tint = floatingChipContentColor(),
      modifier = Modifier.size(24.dp),
    )
  }
}

/** True when the liquid glass effect is switched on for floating surfaces. */
@Composable
fun useGlassSurfaces(): Boolean = LocalGlassEffectConfig.current.isEnabledFor(GlassComponent.NAV_BAR)

/**
 * Card surface for Settings and Profile: liquid glass when glass is on, otherwise a themed
 * container with a hairline outline. [tint] is used instead of the container colour when given.
 */
@Composable
fun Modifier.glassCard(
  shape: CornerBasedShape,
  tint: Color? = null,
): Modifier {
  // Page content cannot use the real backdrop glass: the backdrop is a capture of this very page,
  // so a glass surface inside it would end up drawing itself. This is a frosted look instead:
  // a translucent gradient fill with a light edge, tinted by the theme.
  return if (useGlassSurfaces()) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val base = if (dark) Color.White else Color.Black
    this.clip(shape)
      .background(Brush.verticalGradient(listOf(base.copy(alpha = 0.14f), base.copy(alpha = 0.07f))))
      .border(
        1.dp,
        Brush.verticalGradient(listOf(base.copy(alpha = 0.32f), base.copy(alpha = 0.08f))),
        shape,
      )
  } else {
    this.clip(shape)
      .background(tint ?: MaterialTheme.colorScheme.surfaceContainer)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), shape)
  }
}

/** Text and icon colour on a [glassCard]; follows glass, otherwise the theme. */
@Composable
fun glassCardContentColor(fallback: Color = MaterialTheme.colorScheme.onSurface): Color =
  if (useGlassSurfaces()) floatingChipContentColor() else fallback

/** Helpers for call sites that cannot use the extension syntax directly. */
object GlassHelpers {
  @Composable
  fun Modifier.glassPill(): Modifier = glassCard(RoundedCornerShape(percent = 50))
}

/** [glassCard] when glass is on; unchanged otherwise. For buttons on artist, album and playlist pages. */
@Composable
fun Modifier.glassIfOn(shape: CornerBasedShape): Modifier =
  if (useGlassSurfaces()) glassCard(shape) else this

/** Primary button colours, or see-through ones with themed content when glass is on. */
@Composable
fun glassPrimaryButtonColors(): androidx.compose.material3.ButtonColors =
  if (useGlassSurfaces())
    androidx.compose.material3.ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      contentColor = floatingChipContentColor(),
    )
  else
    androidx.compose.material3.ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    )

/** Content colour for the icon and text inside a [glassPrimaryButtonColors] button. */
@Composable
fun glassPrimaryContentColor(): Color =
  if (useGlassSurfaces()) floatingChipContentColor() else MaterialTheme.colorScheme.onPrimary

/** Toggle-button colours that let the glass show through when it is on; the default otherwise. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun glassToggleColors(): androidx.compose.material3.ToggleButtonColors =
  if (useGlassSurfaces())
    androidx.compose.material3.ToggleButtonDefaults.toggleButtonColors(
      containerColor = Color.Transparent,
      contentColor = floatingChipContentColor(),
    )
  else androidx.compose.material3.ToggleButtonDefaults.toggleButtonColors()

/** Text-button colours for the Play (primary) and Shuffle (secondary) pills; see-through when glass is on. */
@Composable
fun glassTextColors(primary: Boolean): androidx.compose.material3.ButtonColors =
  if (useGlassSurfaces())
    androidx.compose.material3.ButtonDefaults.textButtonColors(
      containerColor = Color.Transparent,
      contentColor = floatingChipContentColor(),
    )
  else if (primary)
    androidx.compose.material3.ButtonDefaults.textButtonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    )
  else
    androidx.compose.material3.ButtonDefaults.textButtonColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** Secondary (Shuffle) button colours for filled Buttons. */
@Composable
fun glassSecondaryButtonColors(): androidx.compose.material3.ButtonColors =
  if (useGlassSurfaces())
    androidx.compose.material3.ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      contentColor = floatingChipContentColor(),
    )
  else
    androidx.compose.material3.ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.surfaceVariant,
      contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

/** Content colour inside a [glassSecondaryButtonColors] button. */
@Composable
fun glassSecondaryContentColor(): Color =
  if (useGlassSurfaces()) floatingChipContentColor() else MaterialTheme.colorScheme.onSurfaceVariant

/**
 * IconButton for headers and settings: a frosted glass circle with themed icon colour when glass
 * is on, a plain IconButton otherwise.
 */
@Composable
fun GlassIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  colors: androidx.compose.material3.IconButtonColors =
    androidx.compose.material3.IconButtonDefaults.iconButtonColors(),
  content: @Composable () -> Unit,
) {
  if (useGlassSurfaces()) {
    androidx.compose.material3.IconButton(
      onClick = onClick,
      modifier = modifier.glassCard(CircleShape),
      enabled = enabled,
      colors =
        androidx.compose.material3.IconButtonDefaults.iconButtonColors(
          contentColor = floatingChipContentColor(),
        ),
      content = content,
    )
  } else {
    androidx.compose.material3.IconButton(
      onClick = onClick,
      modifier = modifier,
      enabled = enabled,
      colors = colors,
      content = content,
    )
  }
}
