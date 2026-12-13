package com.example

import com.example.core.ImageProcessor
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.BoundingBoxNorm
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  private fun sampleCandidate(
    box: BoundingBoxNorm = BoundingBoxNorm(150, 150, 850, 850),
    manufacturer: String = "BMW",
    model: String = "M4",
    rarity: RarityTier = RarityTier.RARE,
    makeConf: Int = 92,
    modelConf: Int = 90
  ) = DetectedVehicleCandidate(
    index = 0,
    box = box,
    manufacturer = manufacturer,
    model = model,
    generation = "G82",
    faceliftStatus = "Pre-facelift",
    yearRange = "2021-2024",
    trim = "Competition",
    specialEdition = "Standard",
    bodyConfig = "Coupe",
    visibleModifications = "Stock",
    rarity = rarity,
    manufacturerConfidence = makeConf,
    modelConfidence = modelConf,
    generationConfidence = 88,
    variantConfidence = 86,
    visualEvidence = listOf("Quad exhaust tips", "M rear diffuser", "G82 taillights"),
    uncertaintyNotes = "",
    badgeMismatchWarning = "None",
    alternatives = emptyList()
  )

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

  @Test
  fun detectorRejectsNonVehicleAndGenericPlaceholders() {
    val engine = VehicleRecognitionEngine()
    val nonCar = engine.finalizeAnalysis(
      photoCondition = "Indoor daylight",
      subjectCategory = "Non_Vehicle",
      presentFlag = false,
      rejection = "Shows a mug on a desk with no automobile present.",
      rawCandidates = listOf(sampleCandidate())
    )
    assertFalse(VehicleRecognitionEngine.hasConfirmedCar(nonCar))
    assertTrue(nonCar.vehicles.isEmpty())
    assertTrue(nonCar.rejectionReason.contains("mug", ignoreCase = true))

    val placeholderCar = sampleCandidate(
      manufacturer = "Unknown",
      model = "Car",
      makeConf = 20,
      modelConf = 20
    )
    val rejected = engine.finalizeAnalysis(
      photoCondition = "Blurry wall",
      subjectCategory = "Automobile",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(placeholderCar)
    )
    assertFalse(VehicleRecognitionEngine.hasConfirmedCar(rejected))
    assertTrue(rejected.vehicles.isEmpty())
  }

  @Test
  fun detectorNormalizesManufacturersAppliesRarityFloorAndRanksHeroCarFirst() {
    val engine = VehicleRecognitionEngine()
    val backgroundVw = sampleCandidate(
      box = BoundingBoxNorm(50, 40, 220, 220),
      manufacturer = "vw",
      model = "Golf",
      rarity = RarityTier.COMMON,
      makeConf = 88,
      modelConf = 85
    )
    val heroPorsche = sampleCandidate(
      box = BoundingBoxNorm(200, 150, 880, 890),
      manufacturer = "porsche ag",
      model = "911 GT3",
      rarity = RarityTier.COMMON,
      makeConf = 96,
      modelConf = 95
    )

    val parsed = engine.finalizeAnalysis(
      photoCondition = "Bright daylight",
      subjectCategory = "Automobile",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(backgroundVw, heroPorsche)
    )
    assertTrue(VehicleRecognitionEngine.hasConfirmedCar(parsed))
    assertEquals(2, parsed.vehicles.size)
    // Hero foreground Porsche should be ranked first over tiny background VW
    val hero = parsed.vehicles.first()
    assertEquals("Porsche", hero.manufacturer)
    assertEquals("911 GT3", hero.model)
    assertEquals(RarityTier.LEGENDARY, hero.rarity)
    assertEquals("Volkswagen", parsed.vehicles[1].manufacturer)
  }
}
