package com.example

import com.example.core.ImageProcessor
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun catalogHasRichManufacturersAndDistinguishesTrims() {
    assertTrue(AutomotiveCatalog.entries.size >= 45)
    assertTrue(AutomotiveCatalog.allManufacturers.contains("Mercedes-Benz"))
    assertTrue(AutomotiveCatalog.allManufacturers.contains("Porsche"))
    val cls63 = AutomotiveCatalog.entries.first { it.id == "mb_c218_cls63" }
    val cls350 = AutomotiveCatalog.entries.first { it.id == "mb_c218_cls350" }
    assertTrue(cls63.rarity.sortWeight > cls350.rarity.sortWeight)
  }

  @Test
  fun gameCatalogMissionsAchievementsAndXpCurveAreValid() {
    assertEquals(6, GameCatalog.missions.size)
    assertEquals(9, GameCatalog.achievements.size)
    assertTrue(GameCatalog.xpForLevel(5) > GameCatalog.xpForLevel(2))
    assertEquals(1L, GameCatalog.calculateLevel(0L))
    assertEquals(RarityTier.COMMON, RarityTier.fromLabel("unknown_tier"))
    assertEquals(RarityTier.ULTRA_RARE, RarityTier.fromLabel("Ultra Rare"))
  }

  @Test
  fun perceptualHammingDistanceDetectsIdenticalAndDissimilarHashes() {
    assertEquals(0, ImageProcessor.hammingDistance("0123456789abcdef", "0123456789abcdef"))
    assertEquals(1, ImageProcessor.hammingDistance("0000000000000000", "0000000000000001"))
    assertEquals(64, ImageProcessor.hammingDistance("0000000000000000", "ffffffffffffffff"))
    assertEquals(64, ImageProcessor.hammingDistance("short", "0000000000000000"))
  }
}
