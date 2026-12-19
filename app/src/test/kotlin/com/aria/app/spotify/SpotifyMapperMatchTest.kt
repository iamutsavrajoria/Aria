package com.aria.app.spotify

import com.aria.music.spotify.SpotifyMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyMapperMatchTest {
  @Test
  fun identicalTitlesAreFullySimilar() {
    assertEquals(1.0, SpotifyMapper.titleSimilarity("Blinding Lights", "Blinding Lights"), 0.0001)
  }

  @Test
  fun unrelatedTitlesScoreLow() {
    assertTrue(SpotifyMapper.titleSimilarity("Blinding Lights", "Yesterday") < 0.5)
  }

  @Test
  fun correctCandidateOutscoresWrongSong() {
    val right =
      SpotifyMapper.matchScore("Blinding Lights", "The Weeknd", 200_000, "Blinding Lights", "The Weeknd", 200)
    val wrong =
      SpotifyMapper.matchScore("Blinding Lights", "The Weeknd", 200_000, "Yesterday", "The Beatles", 125)
    assertTrue(right > wrong)
  }

  @Test
  fun matchScoreStaysInRange() {
    val s = SpotifyMapper.matchScore("A", "B", 100_000, "A", "B", 100)
    assertTrue(s in 0.0..1.0)
  }
}
