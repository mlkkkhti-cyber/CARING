package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.core.ImageProcessor
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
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
}
