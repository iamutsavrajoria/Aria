package com.aria.music.models

import com.music.innertube.models.YTItem
import com.aria.music.db.entities.LocalItem

data class SimilarRecommendation(
  val title: LocalItem,
  val items: List<YTItem>,
)
