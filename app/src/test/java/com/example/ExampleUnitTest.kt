package com.example

import com.example.core.DetectorMethod
import com.example.core.GitHubUpdateChecker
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
    assertTrue(AutomotiveCatalog.entries.size >= 100)
    assertTrue(AutomotiveCatalog.allManufacturers.contains("Mercedes-Benz"))
    assertTrue(AutomotiveCatalog.allManufacturers.contains("Porsche"))
    val cls63 = AutomotiveCatalog.entries.first { it.id == "mb_c218_cls63" }
    val clsClass = AutomotiveCatalog.entries.first { it.id == "mb_c218_cls350" }
    assertEquals("CLS-Class", clsClass.model)
    assertTrue(cls63.rarity.sortWeight > clsClass.rarity.sortWeight)

    val m4Comp = AutomotiveCatalog.entries.first { it.id == "bmw_m4_comp" }
    assertEquals("M4 Competition", m4Comp.model)
    assertEquals(RarityTier.RARE, m4Comp.rarity)

    // Consolidated year/generation models appear once per canonical model
    assertEquals(1, AutomotiveCatalog.entries.count { it.manufacturer == "BMW" && it.model == "M3" })
    assertEquals(1, AutomotiveCatalog.entries.count { it.manufacturer == "BMW" && it.model == "M4" })
    assertEquals(1, AutomotiveCatalog.entries.count { it.manufacturer == "Nissan" && it.model == "Skyline GT-R" })
    assertEquals(1, AutomotiveCatalog.entries.count { it.manufacturer == "Toyota" && it.model == "Supra" })
    assertEquals(1, AutomotiveCatalog.entries.count { it.manufacturer == "Honda" && it.model == "NSX" })
    assertEquals(1, AutomotiveCatalog.entries.count { it.manufacturer == "Ford" && it.model == "GT" })
  }

  @Test
  fun gameCatalogMissionsAchievementsAndXpCurveAreValid() {
    assertEquals(4, GameCatalog.missions.size)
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

  @Test
  fun leagueTierValuationAndFormattingWorkAccurately() {
    assertEquals(com.example.data.model.LeagueTier.BRONZE, com.example.data.model.LeagueTier.fromLevel(1L))
    assertEquals(com.example.data.model.LeagueTier.TITANIUM, com.example.data.model.LeagueTier.fromLevel(37L))
    assertEquals(com.example.data.model.LeagueTier.APEX, com.example.data.model.LeagueTier.fromLevel(100L))
    assertTrue(com.example.data.model.LeagueTier.divisionLabel(37L).startsWith("Titanium"))

    assertEquals(1, RarityTier.COMMON.segmentCount)
    assertEquals(7, RarityTier.ULTRA_RARE.segmentCount)

    val sightings = listOf(
      com.example.data.model.VehicleSighting(rarity = "Rare", imported = false),
      com.example.data.model.VehicleSighting(rarity = "Legendary", imported = true)
    )
    // Rare verified = 125_000, Legendary imported = 650_000 / 2 = 325_000 -> total 450_000
    assertEquals(450_000L, GameCatalog.estimateGarageValueUsd(sightings))
    assertEquals("$450K", GameCatalog.formatCompactUsd(450_000L))
    assertEquals("$2.3M", GameCatalog.formatCompactUsd(2_300_000L))
    assertEquals("103 920", GameCatalog.formatSpacedNumber(103_920L))
  }

  @Test
  fun weeklyCaptureQuotaResetsMondayZeroAndDevelopCosts100Coins() {
    assertEquals(250L, GameCatalog.WEEKLY_CAPTURE_LIMIT)
    assertEquals(100L, GameCatalog.DEVELOP_CAR_COST_COINS)

    val tz = java.util.TimeZone.getTimeZone("UTC")
    val cal = java.util.Calendar.getInstance(tz)

    // Sunday 2026-12-13 23:59:59 UTC belongs to week starting Monday 2026-12-07
    cal.set(2026, java.util.Calendar.DECEMBER, 13, 23, 59, 59)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    val sundayLateMs = cal.timeInMillis
    val weekDec07 = GameCatalog.currentMondayWeekKey(sundayLateMs, tz)
    assertEquals("2026-12-07", weekDec07)

    // Monday 2026-12-14 00:00:00 UTC rolls into new week starting Monday 2026-12-14
    cal.set(2026, java.util.Calendar.DECEMBER, 14, 0, 0, 0)
    val mondayMidnightMs = cal.timeInMillis
    val weekDec14 = GameCatalog.currentMondayWeekKey(mondayMidnightMs, tz)
    assertEquals("2026-12-14", weekDec14)

    val userLastWeek = com.example.data.model.PrivateUser(
      weeklyCaptureCount = 250L,
      weeklyCaptureWeekKey = weekDec07
    )
    assertEquals(250L, GameCatalog.effectiveWeeklyCaptureCount(userLastWeek, sundayLateMs, tz))
    assertEquals(0L, GameCatalog.effectiveWeeklyCaptureCount(userLastWeek, mondayMidnightMs, tz))
    assertEquals(mondayMidnightMs, GameCatalog.nextMondayResetEpochMs(sundayLateMs, tz))
    assertEquals("0M", GameCatalog.formatWeeklyResetCountdown(sundayLateMs, tz))
    assertEquals("7D 0H", GameCatalog.formatWeeklyResetCountdown(mondayMidnightMs, tz))
  }

  @Test
  fun modelNormalizationAndMultiSubjectCategoriesWorkProperly() {
    val (m4CompModel, _) = VehicleRecognitionEngine.normalizeModelAndTrim("BMW", "M4", "Competition")
    assertEquals("M4 Competition", m4CompModel)

    val (m3Merged, _) = VehicleRecognitionEngine.normalizeModelAndTrim("BMW", "M3 (E46)", "Standard")
    assertEquals("M3", m3Merged)

    val (clsModel, clsTrim) = VehicleRecognitionEngine.normalizeModelAndTrim("Mercedes-Benz", "CLS 550", "Standard")
    assertEquals("CLS-Class", clsModel)
    assertEquals("CLS 550", clsTrim)

    val (skylineModel, _) = VehicleRecognitionEngine.normalizeModelAndTrim("Nissan", "Skyline GT-R (R34)", "V-Spec")
    assertEquals("Skyline GT-R", skylineModel)

    val engine = VehicleRecognitionEngine()
    val bikeAnalysis = engine.finalizeAnalysis(
      photoCondition = "Daylight",
      subjectCategory = "Motorcycle_Or_Bike",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(
        sampleCandidate(manufacturer = "Ducati", model = "Panigale V4 S", rarity = RarityTier.RARE)
      )
    )
    assertTrue(VehicleRecognitionEngine.hasConfirmedCar(bikeAnalysis))
    assertEquals("Ducati", bikeAnalysis.vehicles.first().manufacturer)

    val horseAnalysis = engine.finalizeAnalysis(
      photoCondition = "Outdoor",
      subjectCategory = "Horse",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(
        sampleCandidate(manufacturer = "Arabian", model = "Bay Arabian", rarity = RarityTier.RARE)
      )
    )
    assertTrue(VehicleRecognitionEngine.hasConfirmedCar(horseAnalysis))
    assertEquals("Arabian", horseAnalysis.vehicles.first().manufacturer)
  }

  @Test
  fun aiConfidenceIsCappedByVisibleEvidenceDistanceAndContradictions() {
    val engine = VehicleRecognitionEngine()

    val sparseEvidence = engine.finalizeAnalysis(
      photoCondition = "Daylight",
      subjectCategory = "Automobile",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(
        sampleCandidate().copy(
          visualEvidence = listOf("Visible grille"),
          uncertaintyNotes = ""
        )
      )
    ).vehicles.first()
    assertTrue(sparseEvidence.manufacturerConfidence <= 62)
    assertTrue(sparseEvidence.modelConfidence <= 62)

    val distantSubject = engine.finalizeAnalysis(
      photoCondition = "Daylight",
      subjectCategory = "Automobile",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(
        sampleCandidate(
          box = BoundingBoxNorm(300, 300, 420, 420)
        ).copy(
          visualEvidence = listOf("Quad exhaust tips", "Distinctive rear diffuser", "G82 tail lamps", "Competition wheels"),
          generation = "G82",
          generationConfidence = 95
        )
      )
    ).vehicles.first()
    assertTrue(distantSubject.modelConfidence <= 52)

    val unverifiedGeneration = engine.finalizeAnalysis(
      photoCondition = "Daylight",
      subjectCategory = "Automobile",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(
        sampleCandidate().copy(
          generation = "Unverified",
          generationConfidence = 95,
          visualEvidence = listOf("Quad exhaust tips", "Distinctive rear diffuser", "G82 tail lamps")
        )
      )
    ).vehicles.first()
    assertTrue(unverifiedGeneration.generationConfidence <= 25)

    val badgeMismatch = engine.finalizeAnalysis(
      photoCondition = "Daylight",
      subjectCategory = "Automobile",
      presentFlag = true,
      rejection = "",
      rawCandidates = listOf(
        sampleCandidate().copy(
          badgeMismatchWarning = "Badge does not match visible exhaust hardware",
          variantConfidence = 95
        )
      )
    ).vehicles.first()
    assertTrue(badgeMismatch.modelConfidence <= 55)
    assertTrue(badgeMismatch.variantConfidence <= 55)
  }

  @Test
  fun dailyBountyStreaksCraftingPaintAndValueHistoryWork() {
    val bountyA = GameCatalog.dailyBountyEntry("2026-12-13")
    val bountyB = GameCatalog.dailyBountyEntry("2026-12-13")
    assertEquals(bountyA.id, bountyB.id)
    assertTrue(GameCatalog.matchesBounty(bountyA, bountyA.manufacturer, bountyA.model))
    assertFalse(GameCatalog.matchesBounty(bountyA, "NonExistentMake", bountyA.model))

    // Consecutive day increments streak
    val nextDay = GameCatalog.computeNextSpotStreak(
      previousStreak = 2L,
      previousSpotDay = "2026-12-12",
      currentDayKey = "2026-12-13",
      availableFreezes = 1L
    )
    assertEquals(3L, nextDay.newStreak)
    assertFalse(nextDay.freezeConsumed)
    assertEquals(1.15, GameCatalog.streakXpMultiplier(nextDay.newStreak), 0.001)

    // Skipping 1 day consumes a streak freeze and preserves progression
    val missedOneWithFreeze = GameCatalog.computeNextSpotStreak(
      previousStreak = 6L,
      previousSpotDay = "2026-12-11",
      currentDayKey = "2026-12-13",
      availableFreezes = 2L
    )
    assertEquals(7L, missedOneWithFreeze.newStreak)
    assertTrue(missedOneWithFreeze.freezeConsumed)
    assertEquals(1L, missedOneWithFreeze.remainingFreezes)
    assertEquals(1.25, GameCatalog.streakXpMultiplier(missedOneWithFreeze.newStreak), 0.001)

    // Rarity upgrades & OEM paint variants
    assertEquals(RarityTier.UNCOMMON, GameCatalog.nextRarityUpgrade(RarityTier.COMMON))
    assertEquals(RarityTier.EPIC, GameCatalog.nextRarityUpgrade(RarityTier.RARE))
    assertEquals(null, GameCatalog.nextRarityUpgrade(RarityTier.ULTRA_RARE))
    assertTrue(GameCatalog.isRareOemPaintSpec("PTS Viola Metallic", "PTS / Special"))
    assertFalse(GameCatalog.isRareOemPaintSpec("Silver", "Metallic"))
    assertEquals("porsche|911 gt3", GameCatalog.canonicalVehicleKey(" Porsche ", " 911 GT3 "))

    // Value history chart buckets
    val now = 1_765_600_000_000L
    val series = GameCatalog.buildValueHistorySeries(
      garage = listOf(com.example.data.model.VehicleSighting(rarity = "Epic", imported = false)),
      windowDays = 7,
      nowMs = now
    )
    assertEquals(7, series.size)
    assertEquals(290_000L, series.last().cumulativeUsd)
  }

  @Test
  fun githubUpdateCheckerNormalizesSlugsAndComparesSemver() {
    assertEquals("octocat/CARING", GitHubUpdateChecker.normalizeRepoSlug("https://github.com/octocat/CARING.git"))
    assertEquals("octocat/CARING", GitHubUpdateChecker.normalizeRepoSlug("octocat/CARING/"))
    assertEquals("", GitHubUpdateChecker.normalizeRepoSlug("invalid-slug"))

    assertTrue(GitHubUpdateChecker.isRemoteNewer("1.6", 7, "1.7", 8))
    assertTrue(GitHubUpdateChecker.isRemoteNewer("1.6", 7, "1.6", 8))
    assertFalse(GitHubUpdateChecker.isRemoteNewer("1.7", 8, "1.7", 8))
    assertFalse(GitHubUpdateChecker.isRemoteNewer("1.7", 8, "1.6", 7))
  }

  @Test
  fun detectorMethodFromIdSupportsAllEnginesAndFallsBackToRoboflow() {
    assertEquals(DetectorMethod.ROBOFLOW_UNIVERSE, DetectorMethod.fromId(null))
    assertEquals(DetectorMethod.ROBOFLOW_UNIVERSE, DetectorMethod.fromId("unknown_id"))
    assertEquals(DetectorMethod.ROBOFLOW_UNIVERSE, DetectorMethod.fromId("roboflow_universe"))
    assertEquals(DetectorMethod.CROP_ENSEMBLE_38, DetectorMethod.fromId("crop_ensemble_38"))
    assertEquals(DetectorMethod.ML_KIT_HYBRID, DetectorMethod.fromId("ml_kit_hybrid"))
    assertEquals(DetectorMethod.BURST_FUSION, DetectorMethod.fromId("burst_fusion"))
    assertEquals(DetectorMethod.MULTI_CROP_BADGE, DetectorMethod.fromId("multi_crop_badge"))
    assertEquals(DetectorMethod.EXTERNAL_AUTO_VISION_API, DetectorMethod.fromId("external_auto_vision_api"))
    assertEquals(DetectorMethod.SINGLE_SHOT_HYDROGEN, DetectorMethod.fromId("single_shot_hydrogen"))
    assertEquals(DetectorMethod.TURBO_LITE_35, DetectorMethod.fromId("turbo_lite_35"))
  }

  @Test
  fun mlKitCoordinateNormalizerMapsAndFiltersSmallBoxes() {
    val box = com.example.data.ai.OnDeviceVehicleLocalizer.normalizeRectToBox(
      left = 200,
      top = 100,
      right = 1800,
      bottom = 900,
      imageWidth = 2000,
      imageHeight = 1000,
      roughLabel = "Sports Car"
    )
    assertTrue(box != null)
    assertEquals(100, box!!.box.xmin)
    assertEquals(900, box.box.xmax)
    assertEquals(100, box.box.ymin)
    assertEquals(900, box.box.ymax)

    // Tiny speck (<4%) should be filtered out
    val tiny = com.example.data.ai.OnDeviceVehicleLocalizer.normalizeRectToBox(
      left = 10,
      top = 10,
      right = 30,
      bottom = 30,
      imageWidth = 2000,
      imageHeight = 2000
    )
    assertEquals(null, tiny)
  }

  @Test
  fun appThemesCardHoldersAndExpandedCosmeticsMatchCatalogRules() {
    assertEquals(5, com.example.ui.theme.CaringAppTheme.entries.size)
    assertEquals(com.example.ui.theme.CaringAppTheme.OBSIDIAN_CRIMSON, com.example.ui.theme.CaringAppTheme.fromId(null))
    assertEquals(com.example.ui.theme.CaringAppTheme.OBSIDIAN_CRIMSON, com.example.ui.theme.CaringAppTheme.fromId("missing_theme"))
    assertEquals(com.example.ui.theme.CaringAppTheme.PAPAYA_TRACK, com.example.ui.theme.CaringAppTheme.fromId("theme_papaya_track"))

    // Firestore security rule cap allows up to 40 unlocked cosmetics per user profile
    assertTrue(GameCatalog.cosmetics.size <= 40)
    assertTrue(GameCatalog.cosmetics.any { it.category == "CardHolder" && it.id == "holder_sleeve" })
    assertTrue(GameCatalog.cosmetics.count { it.category == "CardHolder" } >= 6)
    assertTrue(GameCatalog.cosmetics.any { it.category == "AppTheme" && it.id == "theme_obsidian_crimson" })
    assertEquals(5, GameCatalog.cosmetics.count { it.category == "AppTheme" })

    val starter = com.example.data.model.PrivateUser()
    assertTrue("holder_sleeve" in starter.unlockedCosmetics)
    assertTrue("theme_obsidian_crimson" in starter.unlockedCosmetics)
    assertTrue("skin_carbon" in starter.unlockedCosmetics)
  }

  @Test
  fun jsonExtractorHandlesFencesAndSurroundingProse() {
    val fenced = "```json\n{\"isVehiclePresent\":true,\"boxes\":[]}\n```"
    assertEquals("{\"isVehiclePresent\":true,\"boxes\":[]}", VehicleRecognitionEngine.extractJsonObject(fenced))

    val proseWrapped = "Sure, here is the telemetry:\n```\n{\"subjectCategory\":\"Automobile\"}\n```\nDone."
    assertEquals("{\"subjectCategory\":\"Automobile\"}", VehicleRecognitionEngine.extractJsonObject(proseWrapped))
  }

  @Test
  fun githubApkDownloadHelpersValidateUrlsHeadersFilenamesAndSizes() {
    assertTrue(GitHubUpdateChecker.isDirectApkDownloadUrl("https://github.com/octocat/CARING/releases/download/v1.12/CARING-v1.12-code13-debug.apk"))
    assertTrue(GitHubUpdateChecker.isDirectApkDownloadUrl("https://github.com/octocat/CARING/raw/main/builds/CARING-v1.11-code12-debug.apk"))
    assertFalse(GitHubUpdateChecker.isDirectApkDownloadUrl("https://github.com/octocat/CARING/releases/tag/v1.12"))
    assertFalse(GitHubUpdateChecker.isDirectApkDownloadUrl("ftp://example.com/app.apk"))

    assertTrue(GitHubUpdateChecker.isZipApkMagicHeader(byteArrayOf(0x50, 0x4B, 0x03, 0x04)))
    assertFalse(GitHubUpdateChecker.isZipApkMagicHeader(byteArrayOf(0x3C, 0x21))) // <!DOCTYPE html
    assertFalse(GitHubUpdateChecker.isZipApkMagicHeader(byteArrayOf(0x50)))

    assertEquals("0.0 MB", GitHubUpdateChecker.formatBytesMb(0L))
    assertEquals("1.0 MB", GitHubUpdateChecker.formatBytesMb(1024L * 1024L))
    assertEquals("CARING-v1.12-code13-debug.apk", GitHubUpdateChecker.sanitizeApkFileName("CARING-v1.12-code13-debug.apk", "1.12"))
    assertEquals("CARING-v1.12.apk", GitHubUpdateChecker.sanitizeApkFileName("GitHub Release Page", "1.12"))
    assertTrue(GitHubUpdateChecker.isDirectApkDownloadUrl("https://raw.githubusercontent.com/octocat/CARING/main/release/CARING-v1.13-code14-release.apk"))
  }

  @Test
  fun missionRolloverResetsDailyAndWeeklyMissionsAndRewardsScaleProperly() {
    val utc = java.util.TimeZone.getTimeZone("UTC")
    val cal = java.util.Calendar.getInstance(utc).apply {
      set(2026, java.util.Calendar.DECEMBER, 14, 15, 0, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val mondayMs = cal.timeInMillis
    val sameDayLaterMs = mondayMs + (2L * 60L * 60L * 1000L)
    val nextDayMs = mondayMs + (24L * 60L * 60L * 1000L)

    val completedDaily = com.example.data.model.MissionState(
      missionKey = "daily_spot_1",
      cadence = "Daily",
      progress = 1L,
      target = 1L,
      completed = true,
      claimed = true,
      updatedAt = com.google.firebase.Timestamp(java.util.Date(mondayMs))
    )
    // Same UTC day stays completed/claimed
    val sameDayEffective = GameCatalog.effectiveMissionState(completedDaily, sameDayLaterMs)
    assertTrue(sameDayEffective.completed)
    assertTrue(sameDayEffective.claimed)
    assertEquals(1L, sameDayEffective.progress)

    // Next UTC day resets progress, completed, and claimed
    val nextDayEffective = GameCatalog.effectiveMissionState(completedDaily, nextDayMs)
    assertFalse(nextDayEffective.completed)
    assertFalse(nextDayEffective.claimed)
    assertEquals(0L, nextDayEffective.progress)

    // Weekly mission stays active on Tuesday, resets next Monday
    val completedWeekly = com.example.data.model.MissionState(
      missionKey = "weekly_german_trio",
      cadence = "Weekly",
      progress = 3L,
      target = 3L,
      completed = true,
      claimed = true,
      updatedAt = com.google.firebase.Timestamp(java.util.Date(mondayMs))
    )
    assertTrue(GameCatalog.effectiveMissionState(completedWeekly, nextDayMs).completed)
    val nextMondayMs = mondayMs + (7L * 24L * 60L * 60L * 1000L)
    val nextWeekEffective = GameCatalog.effectiveMissionState(completedWeekly, nextMondayMs)
    assertFalse(nextWeekEffective.completed)
    assertFalse(nextWeekEffective.claimed)
    assertEquals(0L, nextWeekEffective.progress)

    // Scaled duplicate salvage coins
    assertEquals(120L, GameCatalog.salvageCoinsFor(RarityTier.COMMON))
    assertEquals(250L, GameCatalog.salvageCoinsFor(RarityTier.UNCOMMON))
    assertTrue(GameCatalog.salvageCoinsFor(RarityTier.EPIC) > GameCatalog.salvageCoinsFor(RarityTier.RARE))
    assertTrue(GameCatalog.salvageCoinsFor(RarityTier.LEGENDARY) > GameCatalog.salvageCoinsFor(RarityTier.EPIC))

    // Catch reward calculation consistency
    val bountyGrail = GameCatalog.estimateCatchRewards(
      rarity = RarityTier.RARE,
      photoQualityScore = 90,
      isNewMakeOrModel = true,
      isBountyHit = true,
      isGrailHit = true,
      isRarePaint = true,
      streakMultiplier = 1.0,
      flagged = false
    )
    assertEquals(930L, bountyGrail.xp) // (220*3) + 35 + 60 + 150 + 25
    assertEquals(236L, bountyGrail.coins) // (65*2) + 11 + 20 + 75
    assertEquals(0L, GameCatalog.estimateCatchRewards(RarityTier.LEGENDARY, 95, true, flagged = true).xp)
    assertEquals("mlkkkhti@gmail.com", GameCatalog.SUPPORT_EMAIL)
  }

  @Test
  fun usernameValidatorEnforcesMinimumTwoDigitsAndValidLengths() {
    // Valid: has at least 2 digits
    assertTrue(com.example.core.UsernameValidator.isValid("Racer99"))
    assertTrue(com.example.core.UsernameValidator.isValid("Spotter07"))
    assertTrue(com.example.core.UsernameValidator.isValid("Speed_12"))
    assertTrue(com.example.core.UsernameValidator.isValid("Turbo2026"))

    // Invalid: less than 2 digits (chiffres)
    assertFalse(com.example.core.UsernameValidator.isValid("Ferrari"))
    assertFalse(com.example.core.UsernameValidator.isValid("Racer1"))
    assertFalse(com.example.core.UsernameValidator.isValid("A1")) // too short (< 3 chars)
    assertFalse(com.example.core.UsernameValidator.isValid(""))

    // Validation error messages
    val errorZeroDigits = com.example.core.UsernameValidator.getValidationError("Ferrari")
    assertTrue(errorZeroDigits != null && errorZeroDigits.contains("at least 2 numbers"))

    val errorOneDigit = com.example.core.UsernameValidator.getValidationError("Racer1")
    assertTrue(errorOneDigit != null && errorOneDigit.contains("1 more needed"))

    // Guest generation always satisfies minimum 2 digits
    for (i in 1..20) {
      val guest = com.example.core.UsernameValidator.generateGuestUsername()
      assertTrue(com.example.core.UsernameValidator.isValid(guest))
      assertTrue(guest.startsWith("Guest_"))
    }

    // ensureTwoDigits guarantees at least 2 digits
    val fixedNoDigits = com.example.core.UsernameValidator.ensureTwoDigits("Alex")
    assertTrue(com.example.core.UsernameValidator.countDigits(fixedNoDigits) >= 2)
  }
}

