package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.core.GitHubUpdateChecker
import com.example.core.ImageProcessor
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("CARING", appName)
  }

  @Test
  fun `perceptual dHash and quality assessment detect synthetic flat vs textured images`() {
    val flat = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.DKGRAY)
    }
    val flatReport = ImageProcessor.assessPhotoQuality(flat)
    assertTrue(flatReport.suspiciousFlatOrSynthetic)

    val gradient = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
    for (x in 0 until 120) {
      for (y in 0 until 120) {
        val v = ((x * 2 + y * 3) % 255)
        gradient.setPixel(x, y, Color.rgb(v, (v + 40) % 255, (255 - v)))
      }
    }
    val hashA = ImageProcessor.computePerceptualHash(gradient)
    val hashB = ImageProcessor.computePerceptualHash(gradient)
    assertEquals(16, hashA.length)
    assertEquals(0, ImageProcessor.hammingDistance(hashA, hashB))
  }

  @Test
  fun `rarity tiers and leveling curve are monotonic`() {
    assertEquals(RarityTier.ULTRA_RARE, RarityTier.fromLabel("Ultra Rare"))
    assertEquals(1L, GameCatalog.calculateLevel(0L))
    assertTrue(GameCatalog.calculateLevel(5000L) > GameCatalog.calculateLevel(500L))
  }

  @Test
  fun `github update checker parses releases and versions json`() {
    val releaseJson = """
      {
        "tag_name": "v1.8",
        "name": "CARING v1.8",
        "html_url": "https://github.com/octocat/CARING/releases/tag/v1.8",
        "body": "Faster crop scout",
        "assets": [
          {
            "name": "CARING-v1.7-code8-debug.apk",
            "browser_download_url": "https://github.com/octocat/CARING/releases/download/v1.8/CARING-v1.7-code8-debug.apk",
            "size": 12000000
          },
          {
            "name": "CARING-v1.8-code9-debug.apk",
            "browser_download_url": "https://github.com/octocat/CARING/releases/download/v1.8/CARING-v1.8-code9-debug.apk",
            "size": 12345678
          }
        ]
      }
    """.trimIndent()
    val parsedRelease = GitHubUpdateChecker.parseGitHubReleaseJson("octocat/CARING", releaseJson, "1.7", 8)
    assertTrue(parsedRelease != null && parsedRelease.isUpdateAvailable)
    assertEquals("1.8", parsedRelease?.remoteVersionName)
    assertEquals(9, parsedRelease?.remoteVersionCode)
    assertEquals("CARING-v1.8-code9-debug.apk", parsedRelease?.assetName)

    val versionsJson = """
      {
        "latestVersion": "1.9",
        "latestVersionCode": 10,
        "versions": [
          {
            "title": "Build 10",
            "apk": "CARING-v1.9-code10-debug.apk",
            "modifications": ["Line A", "Line B"]
          }
        ]
      }
    """.trimIndent()
    val parsedFallback = GitHubUpdateChecker.parseVersionsJson("octocat/CARING", "main", versionsJson, "1.7", 8)
    assertTrue(parsedFallback != null && parsedFallback.isUpdateAvailable)
    assertEquals("https://raw.githubusercontent.com/octocat/CARING/main/builds/CARING-v1.9-code10-debug.apk", parsedFallback?.downloadUrl)
  }

  @Test
  fun `scout box parser sorts foreground hero vehicle first`() {
    val engine = VehicleRecognitionEngine()
    val scoutJson = """
      {
        "photoCondition": "Clear daylight",
        "subjectCategory": "Automobile",
        "isVehiclePresent": true,
        "rejectionReason": "",
        "boxes": [
          { "ymin": 40, "xmin": 50, "ymax": 190, "xmax": 210, "roughLabel": "distant hatchback" },
          { "ymin": 160, "xmin": 140, "ymax": 860, "xmax": 900, "roughLabel": "silver coupe" }
        ]
      }
    """.trimIndent()
    val parsed = engine.parseScoutResult(scoutJson)
    assertTrue(parsed.isVehiclePresent)
    assertEquals(2, parsed.boxes.size)
    assertEquals("silver coupe", parsed.boxes.first().roughLabel)
  }

  @Test
  fun `performance preferences persist live app theme and card holder`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = com.example.core.PerformancePreferences(context)
    prefs.setAppTheme(com.example.ui.theme.CaringAppTheme.BRITISH_RACING.id)
    prefs.setCardHolder("holder_graded_slab")

    val loadedTheme = prefs.appThemeFlow.first()
    val loadedHolder = prefs.cardHolderFlow.first()
    assertEquals(com.example.ui.theme.CaringAppTheme.BRITISH_RACING, loadedTheme)
    assertEquals("holder_graded_slab", loadedHolder)

    val slabVisuals = com.example.ui.components.resolveCardHolderVisuals("holder_graded_slab")
    assertTrue(slabVisuals.hasHeaderSlab)
    assertEquals("CARING • GEM 10", slabVisuals.shortBadge)
  }

  @Test
  fun `safe json parser recovers fenced scout output and rejects truncated json`() {
    org.junit.Assert.assertNull(VehicleRecognitionEngine.parseJsonObjectSafely("{\"vehicles\":[{\"make\":\"BMW\""))
    org.junit.Assert.assertNull(VehicleRecognitionEngine.parseJsonObjectSafely("   "))

    val wrapped = """
      ```json
      {
        "photoCondition": "Night street",
        "subjectCategory": "Automobile",
        "isVehiclePresent": true,
        "boxes": [
          { "ymin": -20, "xmin": 100, "ymax": 1200, "xmax": 950, "roughLabel": "black coupe" },
          { "ymin": 10, "xmin": 10, "ymax": 20, "xmax": 20, "roughLabel": "tiny speck" }
        ]
      }
      ```
    """.trimIndent()
    val parsed = VehicleRecognitionEngine().parseScoutResult(wrapped)
    assertTrue(parsed.isVehiclePresent)
    assertEquals(1, parsed.boxes.size)
    assertEquals(0, parsed.boxes.first().box.ymin)
    assertEquals(1000, parsed.boxes.first().box.ymax)
    assertEquals("black coupe", parsed.boxes.first().roughLabel)
  }

  @Test
  fun `burst frame ranker selects crispest frame and detail sub-crops stay bounded`() {
    val flatFrame = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.GRAY)
    }
    val crispFrame = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
    for (x in 0 until 200) {
      for (y in 0 until 200) {
        val v = if ((x + y) % 2 == 0) 230 else 30
        crispFrame.setPixel(x, y, Color.rgb(v, v, v))
      }
    }

    val best = ImageProcessor.selectBestBurstFrame(listOf(flatFrame, crispFrame))
    assertTrue(best === crispFrame)

    val sub = ImageProcessor.extractDetailSubCrops(crispFrame, ymin = 100, xmin = 100, ymax = 900, xmax = 900)
    assertTrue(sub.profileCrop.width > 100 && sub.profileCrop.height > 100)
    assertTrue(sub.frontGrilleCrop.width > 40 && sub.frontGrilleCrop.height > 40)
    assertTrue(sub.rearBadgeCrop.width > 40 && sub.rearBadgeCrop.height > 40)
    assertTrue(sub.wheelAeroCrop.width > 80 && sub.wheelAeroCrop.height > 30)
  }

  @Test
  fun `external auto vision api json parser normalizes vehicles and bounding boxes`() {
    val apiJson = """
      {
        "detections": [
          {
            "make": "bmw",
            "model": "M4",
            "trim": "Competition",
            "generation": "G82",
            "years": "2021-2024",
            "color": "Isle of Man Green",
            "finish": "Metallic",
            "confidence": 0.94,
            "box": { "ymin": 0.15, "xmin": 0.12, "ymax": 0.85, "xmax": 0.88 }
          }
        ]
      }
    """.trimIndent()
    val parsed = com.example.data.ai.ExternalAutoVisionClient.parseExternalVisionResponse(apiJson)
    assertTrue(parsed != null && parsed.isVehiclePresent)
    val car = parsed!!.vehicles.first()
    assertEquals("BMW", car.manufacturer)
    assertEquals("M4 Competition", car.model)
    assertEquals(94, car.modelConfidence)
    assertEquals(150, car.box.ymin)
    assertEquals(880, car.box.xmax)
  }

  @Test
  fun `apk installer and support helper generate FileProvider uris for updates cache`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val updatesDir = java.io.File(context.cacheDir, "updates").apply { mkdirs() }
    val missingApk = java.io.File(updatesDir, "missing.apk")
    if (missingApk.exists()) missingApk.delete()

    val missingResult = com.example.core.ApkInstaller.launchApkInstall(context, missingApk)
    assertTrue(missingResult is com.example.core.ApkInstallResult.Failed)

    val dummyApk = java.io.File(updatesDir, "CARING-v1.12-code13-debug.apk")
    dummyApk.writeBytes(ByteArray(2048) { if (it == 0) 0x50 else if (it == 1) 0x4B else 0x01 })
    val uri = com.example.core.ApkInstaller.buildPackageUri(context, dummyApk)
    assertEquals("content", uri.scheme)
    assertTrue(uri.toString().contains("${context.packageName}.fileprovider"))
    assertTrue(uri.toString().contains("updates/CARING-v1.12-code13-debug.apk"))

    val shareRes = com.example.core.SupportHelper.prepareShareableApkUri(
      context = context,
      sourceApk = dummyApk,
      versionName = "1.13",
      versionCode = 14,
      isDebug = false
    )
    assertTrue(shareRes.isSuccess)
    val shareUri = shareRes.getOrThrow()
    assertEquals("content", shareUri.scheme)
    assertTrue(shareUri.toString().contains("${context.packageName}.fileprovider"))
    assertTrue(shareUri.toString().contains("updates/CARING-v1.13-code14-release.apk"))

    dummyApk.delete()
    java.io.File(updatesDir, "CARING-v1.13-code14-release.apk").delete()
  }

  @Test
  fun `github update checker prefers official release folder over debug on version tie`() {
    val releaseVersionsJson = """
      {
        "latestVersion": "1.13",
        "latestVersionCode": 14,
        "folder": "release",
        "versions": [
          {
            "title": "Official Release v1.13",
            "apk": "CARING-v1.13-code14-release.apk",
            "sizeBytes": 45700000,
            "modifications": ["Fix missions"]
          }
        ]
      }
    """.trimIndent()
    val buildsVersionsJson = """
      {
        "latestVersion": "1.13",
        "latestVersionCode": 14,
        "folder": "builds",
        "versions": [
          {
            "title": "Debug Build v1.13",
            "apk": "CARING-v1.13-code14-debug.apk",
            "modifications": ["Fix missions"]
          }
        ]
      }
    """.trimIndent()

    val releaseInfo = GitHubUpdateChecker.parseVersionsJson("octocat/CARING", "main", releaseVersionsJson, "1.12", 13, "release")!!
    val buildsInfo = GitHubUpdateChecker.parseVersionsJson("octocat/CARING", "main", buildsVersionsJson, "1.12", 13, "builds")!!
    assertEquals("https://raw.githubusercontent.com/octocat/CARING/main/release/CARING-v1.13-code14-release.apk", releaseInfo.downloadUrl)
    assertEquals(45700000L, releaseInfo.assetSizeBytes)

    val winner = GitHubUpdateChecker.selectPreferredUpdateCandidate(listOf(buildsInfo, releaseInfo))
    assertEquals(releaseInfo.downloadUrl, winner?.downloadUrl)
  }

  @Test
  fun `support helper builds mailto uri for developer inbox and exports apk`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val mailUri = com.example.core.SupportHelper.buildSupportMailtoUri(
      category = "Bug Report",
      message = "Missions reset works great now",
      username = "ApexSpotter",
      userId = "uid_1234567890",
      appVersionName = "1.13",
      appVersionCode = 14
    )
    assertEquals("mailto", mailUri.scheme)
    assertEquals("mlkkkhti@gmail.com", mailUri.schemeSpecificPart.substringBefore('?'))
    assertTrue(mailUri.toString().contains("CARING"))
    assertTrue(mailUri.toString().contains("Bug%20Report"))
    assertTrue(mailUri.toString().contains("Missions%20reset%20works%20great%20now"))

    val tempSrc = java.io.File(context.cacheDir, "test_src.apk")
    tempSrc.writeBytes(ByteArray(4096) { if (it == 0) 0x50 else if (it == 1) 0x4B else 0x05 })
    val exportedOut = java.io.File(context.cacheDir, "exported_copy.apk")
    val exportRes = com.example.core.SupportHelper.exportApkToDocumentUri(
      context,
      tempSrc,
      android.net.Uri.fromFile(exportedOut)
    )
    assertTrue(exportRes.isSuccess)
    assertEquals(4096L, exportedOut.length())

    tempSrc.delete()
    exportedOut.delete()
  }

  @Test
  fun `roboflow car detector encodes 800px NO_WRAP jpeg and sends POST form-urlencoded request`() = kotlinx.coroutines.test.runTest {
    val largeBmp = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.BLUE)
    }
    val base64 = com.example.data.ai.CarDetectorService.prepareBase64Jpeg(largeBmp)
    assertTrue(base64.isNotBlank())
    org.junit.Assert.assertFalse(base64.startsWith("data:image"))
    org.junit.Assert.assertFalse(base64.contains("\n"))
    org.junit.Assert.assertFalse(base64.contains("\r"))

    val decodedBytes = android.util.Base64.decode(base64, android.util.Base64.NO_WRAP)
    val decodedBmp = android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    assertEquals(800, maxOf(decodedBmp.width, decodedBmp.height))

    var capturedMethod = ""
    var capturedUrl = ""
    var capturedContentType = ""
    var capturedBody = ""
    val mockBody = """{"image":{"width":800,"height":400},"predictions":[{"class":"2022 Porsche 911 GT3","confidence":0.91}]}"""
    val mockClient = okhttp3.OkHttpClient.Builder()
      .addInterceptor { chain ->
        val req = chain.request()
        capturedMethod = req.method
        capturedUrl = req.url.toString()
        capturedContentType = req.header("Content-Type") ?: req.body?.contentType()?.toString().orEmpty()
        val buf = okio.Buffer()
        req.body?.writeTo(buf)
        capturedBody = buf.readUtf8()
        okhttp3.Response.Builder()
          .request(req)
          .protocol(okhttp3.Protocol.HTTP_1_1)
          .code(200)
          .message("OK")
          .body(
            with(okhttp3.ResponseBody.Companion) {
              mockBody.toResponseBody(with(okhttp3.MediaType.Companion) { "application/json".toMediaType() })
            }
          )
          .build()
      }
      .build()

    val service = com.example.data.ai.CarDetectorService(
      defaultApiKey = "unit_test_rf_key",
      httpClient = mockClient
    )
    val bitmapResult = service.detectCar(largeBmp)
    assertTrue(bitmapResult is com.example.data.ai.CarDetectionResult.Success)
    val ok = bitmapResult as com.example.data.ai.CarDetectionResult.Success
    assertEquals("2022 Porsche 911 GT3", ok.detectedCarName)
    assertEquals(91, ok.confidencePercent)
    assertEquals("POST", capturedMethod)
    assertEquals("https://detect.roboflow.com/car-make-and-model-recognition/2?api_key=unit_test_rf_key", capturedUrl)
    assertTrue(capturedContentType.startsWith("application/x-www-form-urlencoded"))
    assertEquals(base64, capturedBody)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val imgFile = java.io.File(context.cacheDir, "rf_sample.jpg")
    java.io.FileOutputStream(imgFile).use { out ->
      largeBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
    }
    val fileResult = service.detectCar(imgFile)
    assertTrue(fileResult is com.example.data.ai.CarDetectionResult.Success)
    imgFile.delete()
  }

  @Test
  fun `roboflow detector sorts predictions applies conservative 62 percent threshold and maps make model`() {
    val highJson = """
      {
        "image": { "width": 800, "height": 400 },
        "predictions": [
          { "class": "BMW M3", "confidence": 0.62, "x": 400, "y": 200, "width": 300, "height": 200 },
          { "class": "2022 BMW M4 Competition", "confidence": 0.93, "x": 400, "y": 200, "width": 400, "height": 200 }
        ]
      }
    """.trimIndent()
    val highRes = com.example.data.ai.CarDetectorService.parseRoboflowResponse(highJson)
    assertTrue(highRes is com.example.data.ai.CarDetectionResult.Success)
    val ok = highRes as com.example.data.ai.CarDetectionResult.Success
    assertEquals("2022 BMW M4 Competition", ok.detectedCarName)
    assertEquals(93, ok.confidencePercent)
    assertEquals(1, ok.alternatives.size)
    val okBox = ok.box!!
    assertEquals(250, okBox.xmin)
    assertEquals(750, okBox.xmax)

    val analysis = com.example.data.ai.CarDetectorService.toMultiVehicleAnalysis(ok)
    assertTrue(analysis.isVehiclePresent)
    assertEquals("BMW", analysis.vehicles.first().manufacturer)
    assertEquals("M4 Competition", analysis.vehicles.first().model)
    assertEquals("2022", analysis.vehicles.first().yearRange)

    val boundaryJson = """{"predictions":[{"class":"Porsche 911 GT3","confidence":0.80}]}"""
    assertTrue(com.example.data.ai.CarDetectorService.parseRoboflowResponse(boundaryJson) is com.example.data.ai.CarDetectionResult.Success)

    val lowJson = """{"predictions":[{"class":"BMW M4","confidence":0.619}]}"""
    val lowRes = com.example.data.ai.CarDetectorService.parseRoboflowResponse(lowJson)
    assertTrue(lowRes is com.example.data.ai.CarDetectionResult.Unidentified)
    val unidentified = lowRes as com.example.data.ai.CarDetectionResult.Unidentified
    assertEquals(com.example.data.ai.CarDetectorService.UNIDENTIFIED_MESSAGE, unidentified.message)
    assertEquals("BMW M4", unidentified.topCandidateName)

    val emptyRes = com.example.data.ai.CarDetectorService.parseRoboflowResponse("""{"predictions":[]}""")
    assertTrue(emptyRes is com.example.data.ai.CarDetectionResult.Unidentified)
  }

  @Test
  fun `startup permissions request both camera and position and update when granted`() = kotlinx.coroutines.runBlocking {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val shadowApp = org.robolectric.Shadows.shadowOf(app)

    val initialMissing = com.example.core.DeviceLocationHelper.missingStartupPermissions(app).toSet()
    assertTrue(android.Manifest.permission.CAMERA in initialMissing)
    assertTrue(android.Manifest.permission.ACCESS_COARSE_LOCATION in initialMissing)
    org.junit.Assert.assertNull(com.example.core.DeviceLocationHelper.resolveDevicePosition(app))

    shadowApp.grantPermissions(android.Manifest.permission.CAMERA)
    val afterCameraMissing = com.example.core.DeviceLocationHelper.missingStartupPermissions(app).toSet()
    assertTrue(android.Manifest.permission.CAMERA !in afterCameraMissing)
    assertTrue(android.Manifest.permission.ACCESS_COARSE_LOCATION in afterCameraMissing)

    shadowApp.grantPermissions(android.Manifest.permission.ACCESS_COARSE_LOCATION)
    assertTrue(com.example.core.DeviceLocationHelper.hasCameraPermission(app))
    assertTrue(com.example.core.DeviceLocationHelper.hasLocationPermission(app))
    assertEquals(0, com.example.core.DeviceLocationHelper.missingStartupPermissions(app).size)
    assertTrue(com.example.data.model.PrivateUser().shareLocationDefault)
  }

  @Test
  fun `user session manager persists and restores sessions across instances`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.core.UserSessionManager(context)
    manager.clearSession()
    org.junit.Assert.assertNull(manager.getActiveSession())

    // Login with username
    val userRes = manager.loginWithUsername("Racer99")
    assertTrue(userRes.isSuccess)
    val session = userRes.getOrThrow()
    assertEquals("Racer99", session.username)
    assertEquals("usr_racer99", session.userId)
    org.junit.Assert.assertFalse(session.isGuest)

    // Restores on new manager instance
    val manager2 = com.example.core.UserSessionManager(context)
    val restored = manager2.getActiveSession()
    assertEquals("Racer99", restored?.username)
    assertEquals("usr_racer99", restored?.userId)

    // Guest login
    val guestSession = manager.loginAsGuest()
    assertTrue(guestSession.isGuest)
    assertTrue(guestSession.username.startsWith("Guest_"))
    assertTrue(com.example.core.UsernameValidator.countDigits(guestSession.username) >= 2)

    // Clear session
    manager.clearSession()
    org.junit.Assert.assertNull(manager.getActiveSession())
  }
}

