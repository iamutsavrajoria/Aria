package com.aria.music.ui.component

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A LazyRow that always settles on a whole item instead of stopping half-way between two. */
@Composable
fun SnapLazyRow(
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
  content: LazyListScope.() -> Unit,
) {
  val state = rememberLazyListState()
  LazyRow(
    state = state,
    modifier = modifier,
    contentPadding = contentPadding,
    horizontalArrangement = horizontalArrangement,
    flingBehavior = rememberSnapFlingBehavior(state),
    content = content,
  )
}
