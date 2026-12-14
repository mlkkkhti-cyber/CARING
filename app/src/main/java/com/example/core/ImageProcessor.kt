package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PhotoQualityReport(
    val score: Int,
    val lightingCondition: String,
    val sharpnessLabel: String,
    val resolutionLabel: String,
    val summaryTip: String,
    val suspiciousFlatOrSynthetic: Boolean
)

data class RankedBurstFrame(
    val bitmap: Bitmap,
    val quality: PhotoQualityReport,
    val originalIndex: Int
)

data class VehicleDetailSubCrops(
    val profileCrop: Bitmap,
    val frontGrilleCrop: Bitmap,
    val rearBadgeCrop: Bitmap,
    val wheelAeroCrop: Bitmap
)

object ImageProcessor {
    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun decodeAndOrientFromUri(context: Context, uri: Uri, maxDimLimit: Int = 2048): Bitmap? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            decodeAndOrientBytes(bytes, maxDimLimit)
        } catch (_: Exception) {
            null
        }
    }

    fun decodeAndOrientFromFile(file: File, maxDimLimit: Int = 2048): Bitmap? {
        return try {
            if (!file.exists()) return null
            val bytes = file.readBytes()
            decodeAndOrientBytes(bytes, maxDimLimit)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeAndOrientBytes(bytes: ByteArray, maxDimLimit: Int = 2048): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
        val sampleSize = if (maxDim > maxDimLimit) {
            var s = 1
            while (maxDim / s > maxDimLimit) s *= 2
            s
        } else 1

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            if (maxDimLimit <= 1280) {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
        }
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

        val orientation = try {
            bytes.inputStream().use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return raw
        }
        val transformed = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (transformed !== raw) {
            raw.recycle()
        }
        return transformed
    }

    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun cropCenterAspect(source: Bitmap, targetAspect: Float): Bitmap {
        val srcW = source.width
        val srcH = source.height
        val currentAspect = srcW.toFloat() / srcH.toFloat()
        if (abs(currentAspect - targetAspect) < 0.02f) return source

        val (cropW, cropH) = if (currentAspect > targetAspect) {
            (srcH * targetAspect).roundToInt().coerceAtLeast(1) to srcH
        } else {
            srcW to (srcW / targetAspect).roundToInt().coerceAtLeast(1)
        }
        val x = ((srcW - cropW) / 2).coerceAtLeast(0)
        val y = ((srcH - cropH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(source, x, y, cropW.coerceAtMost(srcW - x), cropH.coerceAtMost(srcH - y))
    }

    fun cropNormalizedBox(source: Bitmap, ymin: Int, xmin: Int, ymax: Int, xmax: Int): Bitmap {
        return cropNormalizedBoxPadded(source, ymin, xmin, ymax, xmax, padFraction = 0f)
    }

    fun cropNormalizedBoxPadded(
        source: Bitmap,
        ymin: Int,
        xmin: Int,
        ymax: Int,
        xmax: Int,
        padFraction: Float = 0.08f
    ): Bitmap {
        if (source.width < 4 || source.height < 4) return source
        val safeXmin = xmin.coerceIn(0, 990)
        val safeYmin = ymin.coerceIn(0, 990)
        val safeXmax = xmax.coerceIn(safeXmin + 10, 1000)
        val safeYmax = ymax.coerceIn(safeYmin + 10, 1000)

        val padX = ((safeXmax - safeXmin) * padFraction).roundToInt()
        val padY = ((safeYmax - safeYmin) * padFraction).roundToInt()

        val pXmin = (safeXmin - padX).coerceIn(0, 990)
        val pYmin = (safeYmin - padY).coerceIn(0, 990)
        val pXmax = (safeXmax + padX).coerceIn(pXmin + 10, 1000)
        val pYmax = (safeYmax + padY).coerceIn(pYmin + 10, 1000)

        val x1 = ((pXmin / 1000f) * source.width).roundToInt().coerceIn(0, source.width - 2)
        val y1 = ((pYmin / 1000f) * source.height).roundToInt().coerceIn(0, source.height - 2)
        val x2 = ((pXmax / 1000f) * source.width).roundToInt().coerceIn(x1 + 1, source.width)
        val y2 = ((pYmax / 1000f) * source.height).roundToInt().coerceIn(y1 + 1, source.height)
        val w = (x2 - x1).coerceIn(1, source.width - x1)
        val h = (y2 - y1).coerceIn(1, source.height - y1)
        return Bitmap.createBitmap(source, x1, y1, w, h)
    }

    fun isUnusableBlankFrame(source: Bitmap): Boolean {
        if (source.width < 32 || source.height < 32) return true
        val sample = Bitmap.createScaledBitmap(source, 48, 48, true)
        var edgeEnergy = 0.0
        var flatCount = 0
        val total = 48 * 48
        var prevLum = luminance(sample.getPixel(0, 0))
        for (y in 0 until 48) {
            for (x in 0 until 48) {
                val lum = luminance(sample.getPixel(x, y))
                val diff = abs(lum - prevLum)
                edgeEnergy += diff
                if (diff < 2) flatCount++
                prevLum = lum
            }
        }
        val avgEdge = edgeEnergy / total
        val flatRatio = flatCount.toDouble() / total
        if (sample !== source) sample.recycle()
        return avgEdge < 0.7 && flatRatio > 0.97
    }

    fun scaleForGemini(source: Bitmap, maxEdge: Int = 1280): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxEdge) return source
        val ratio = maxEdge.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (w * ratio).roundToInt().coerceAtLeast(1),
            (h * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    }

    fun compressForFirestoreBase64(source: Bitmap, maxEdge: Int = 720, maxBytes: Int = 140_000): String {
        val scaled = scaleForGemini(source, maxEdge)
        var quality = 82
        val baos = ByteArrayOutputStream()
        do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
            quality -= 10
        } while (baos.size() > maxBytes && quality >= 32)
        if (scaled !== source) scaled.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeBase64Bitmap(base64: String, lowEndMode: Boolean = false): Bitmap? {
        if (base64.isBlank()) return null
        val key = base64.take(32) + "_" + base64.length + if (lowEndMode) "_low" else ""
        bitmapCache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val opts = BitmapFactory.Options().apply {
                if (lowEndMode) {
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inSampleSize = 2
                }
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.also {
                bitmapCache.put(key, it)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun trimCacheForLowEnd() {
        bitmapCache.trimToSize(6 * 1024)
    }

    /**
     * Computes a 64-bit Difference Hash (dHash) over a 9x8 grayscale downsample.
     */
    fun computePerceptualHash(source: Bitmap): String {
        val small = Bitmap.createScaledBitmap(source, 9, 8, true)
        var hash = 0UL
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = luminance(small.getPixel(x, y))
                val right = luminance(small.getPixel(x + 1, y))
                if (left > right) {
                    hash = hash or (1UL shl bit)
                }
                bit++
            }
        }
        if (small !== source) small.recycle()
        return hash.toString(16).padStart(16, '0')
    }

    fun hammingDistance(hexA: String, hexB: String): Int {
        if (hexA.length != 16 || hexB.length != 16) return 64
        return try {
            val a = hexA.toULong(16)
            val b = hexB.toULong(16)
            (a xor b).countOneBits()
        } catch (_: Exception) {
            64
        }
    }

    fun assessPhotoQuality(source: Bitmap): PhotoQualityReport {
        val sample = Bitmap.createScaledBitmap(source, 96, 96, true)
        var sumLum = 0.0
        var edgeEnergy = 0.0
        var flatCount = 0
        val total = 96 * 96
        var prevLum = 0
        for (y in 0 until 96) {
            for (x in 0 until 96) {
                val lum = luminance(sample.getPixel(x, y))
                sumLum += lum
                if (x > 0) {
                    val diff = abs(lum - prevLum)
                    edgeEnergy += diff
                    if (diff < 2) flatCount++
                }
                prevLum = lum
            }
        }
        val avgLum = sumLum / total
        val avgEdge = edgeEnergy / total
        val flatRatio = flatCount.toDouble() / total
        if (sample !== source) sample.recycle()

        val lightingLabel = when {
            avgLum < 45 -> "Low Light / Night"
            avgLum > 215 -> "Overexposed"
            else -> "Balanced Exposure"
        }
        val sharpnessLabel = when {
            avgEdge >= 11.0 -> "Crisp Detail"
            avgEdge >= 5.5 -> "Clear"
            else -> "Soft / Motion Blur"
        }
        val minDim = min(source.width, source.height)
        val resLabel = when {
            minDim >= 1000 -> "HD Ready"
            minDim >= 480 -> "Standard"
            else -> "Low Resolution"
        }

        var score = 55
        score += when (lightingLabel) {
            "Balanced Exposure" -> 20
            "Low Light / Night" -> 8
            else -> 5
        }
        score += when (sharpnessLabel) {
            "Crisp Detail" -> 20
            "Clear" -> 12
            else -> 0
        }
        score += when (resLabel) {
            "HD Ready" -> 5
            "Standard" -> 2
            else -> -12
        }
        val clamped = score.coerceIn(15, 99)
        val suspicious = flatRatio > 0.88 || avgEdge < 1.2
        val tip = when {
            suspicious -> "Very low texture variance detected — avoid blank walls or solid screenshots."
            lightingLabel == "Low Light / Night" -> "Night capture detected — AI will rely on taillight & silhouette cues."
            sharpnessLabel == "Soft / Motion Blur" -> "Slight motion blur — hold steady for sharper badge & trim detection."
            resLabel == "Low Resolution" -> "Low-resolution image — closer framing improves trim accuracy."
            else -> "Optimal clarity for badge, aero, and headlight verification."
        }
        return PhotoQualityReport(
            score = clamped,
            lightingCondition = lightingLabel,
            sharpnessLabel = sharpnessLabel,
            resolutionLabel = resLabel,
            summaryTip = tip,
            suspiciousFlatOrSynthetic = suspicious
        )
    }

    fun rankBurstFrames(frames: List<Bitmap>): List<RankedBurstFrame> {
        if (frames.isEmpty()) return emptyList()
        return frames.mapIndexed { idx, bmp ->
            RankedBurstFrame(
                bitmap = bmp,
                quality = assessPhotoQuality(bmp),
                originalIndex = idx
            )
        }.sortedWith(
            compareByDescending<RankedBurstFrame> { it.quality.score }
                .thenByDescending { !it.quality.suspiciousFlatOrSynthetic }
                .thenByDescending {
                    when (it.quality.sharpnessLabel) {
                        "Crisp Detail" -> 2
                        "Clear" -> 1
                        else -> 0
                    }
                }
                .thenBy { it.originalIndex }
        )
    }

    fun selectBestBurstFrame(frames: List<Bitmap>): Bitmap? =
        rankBurstFrames(frames).firstOrNull()?.bitmap

    fun extractDetailSubCrops(
        source: Bitmap,
        ymin: Int,
        xmin: Int,
        ymax: Int,
        xmax: Int
    ): VehicleDetailSubCrops {
        val safeXmin = xmin.coerceIn(0, 960)
        val safeYmin = ymin.coerceIn(0, 960)
        val safeXmax = xmax.coerceIn(safeXmin + 40, 1000)
        val safeYmax = ymax.coerceIn(safeYmin + 40, 1000)
        val boxW = safeXmax - safeXmin
        val boxH = safeYmax - safeYmin

        val profile = cropNormalizedBoxPadded(source, safeYmin, safeXmin, safeYmax, safeXmax, padFraction = 0.08f)

        // Front/grille/headlight detail zone (left-to-center lower-mid band)
        val frontGrille = cropNormalizedBoxPadded(
            source = source,
            ymin = safeYmin + (boxH * 0.28f).roundToInt(),
            xmin = safeXmin,
            ymax = safeYmin + (boxH * 0.88f).roundToInt(),
            xmax = safeXmin + (boxW * 0.56f).roundToInt(),
            padFraction = 0.03f
        )

        // Rear trunk/badge/taillight/diffuser detail zone (right/upper-mid to lower-right)
        val rearBadge = cropNormalizedBoxPadded(
            source = source,
            ymin = safeYmin + (boxH * 0.22f).roundToInt(),
            xmin = safeXmin + (boxW * 0.44f).roundToInt(),
            ymax = safeYmin + (boxH * 0.86f).roundToInt(),
            xmax = safeXmax,
            padFraction = 0.03f
        )

        // Lower wheel, brake caliper & side aero band
        val wheelAero = cropNormalizedBoxPadded(
            source = source,
            ymin = safeYmin + (boxH * 0.48f).roundToInt(),
            xmin = safeXmin + (boxW * 0.08f).roundToInt(),
            ymax = safeYmax,
            xmax = safeXmin + (boxW * 0.92f).roundToInt(),
            padFraction = 0.02f
        )

        return VehicleDetailSubCrops(
            profileCrop = profile,
            frontGrilleCrop = frontGrille,
            rearBadgeCrop = rearBadge,
            wheelAeroCrop = wheelAero
        )
    }

    private fun luminance(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b).roundToInt()
    }
}
