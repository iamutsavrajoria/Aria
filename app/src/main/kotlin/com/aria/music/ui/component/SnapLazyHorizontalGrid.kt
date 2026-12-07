package com.aria.music.ui.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aria.music.ui.utils.SnapLayoutInfoProvider

/** A LazyHorizontalGrid that always settles on a whole column instead of stopping half-way. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SnapLazyHorizontalGrid(
  rows: GridCells,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(0.dp),
  horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
  verticalArrangement: Arrangement.Vertical = Arrangement.Top,
  content: LazyGridScope.() -> Unit,
) {
  val state = rememberLazyGridState()
  val provider = remember(state) { SnapLayoutInfoProvider(state) { _, _ -> 0f } }
  LazyHorizontalGrid(
    rows = rows,
    state = state,
    modifier = modifier,
    contentPadding = contentPadding,
    horizontalArrangement = horizontalArrangement,
    verticalArrangement = verticalArrangement,
    flingBehavior = rememberSnapFlingBehavior(provider),
    content = content,
  )
}
