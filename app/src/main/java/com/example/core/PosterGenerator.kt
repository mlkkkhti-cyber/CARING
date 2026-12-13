package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PosterGenerator {

    fun shareVehiclePoster(
        context: Context,
        sighting: VehicleSighting,
        spotterUsername: String,
        spotterLevel: Long,
        overrideBitmap: Bitmap? = null
    ): Boolean {
        val posterFile = generatePosterPng(
            context = context,
            sighting = sighting,
            spotterUsername = spotterUsername,
            spotterLevel = spotterLevel,
            overrideBitmap = overrideBitmap
        ) ?: return false

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            posterFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Spotted ${sighting.manufacturer} ${sighting.displayModelTitle()} [${sighting.rarity}] on CARING"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Story Poster"))
        return true
    }

    fun generatePosterPng(
        context: Context,
        sighting: VehicleSighting,
        spotterUsername: String,
        spotterLevel: Long,
        overrideBitmap: Bitmap? = null
    ): File? {
        val width = 1080
        val height = 1920
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)

        val rarity = RarityTier.fromLabel(sighting.rarity)
        val accentArgb = rarity.color.toArgb()

        // 1. Deep Obsidian Carbon Backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.rgb(10, 11, 15),
                    Color.rgb(18, 20, 27),
                    Color.rgb(10, 11, 14)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle diagonal machined grid lines
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(18, 255, 255, 255)
            strokeWidth = 2f
        }
        for (x in -height..width step 84) {
            canvas.drawLine(x.toFloat(), 0f, (x + height).toFloat(), height.toFloat(), gridPaint)
        }

        // Top Accent Bar
        val topGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 14f, topGlowPaint)

        // 2. Top Brand Header
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.25f
        }
        canvas.drawText("C A R I N G", 76f, 128f, brandPaint)

        val subtitleTopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(176, 184, 198)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText("COLLECTOR FIELD ARCHIVE", 76f, 168f, subtitleTopPaint)

        // Top-right serial score badge
        val serial = sighting.photoQualityScore.coerceIn(1, 999).toString().padStart(3, '0')
        val badgeRect = RectF(width - 260f, 84f, width - 76f, 156f)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(24, 27, 34) }
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBg)
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBorder)
        val serialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("#$serial", badgeRect.centerX(), badgeRect.centerY() + 11f, serialPaint)

        // 3. Central Card Frame
        val cardRect = RectF(68f, 232f, width - 68f, 1584f)
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 20, 26) }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(cardRect, 42f, 42f, cardBgPaint)
        canvas.drawRoundRect(cardRect, 42f, 42f, cardBorderPaint)

        // Vehicle Photo inside upper card region
        val photoBitmap = overrideBitmap
            ?: sighting.studioPhotoBase64.takeIf { it.isNotBlank() }?.let { ImageProcessor.decodeBase64Bitmap(it, lowEndMode = false) }
            ?: sighting.photoBase64.takeIf { it.isNotBlank() }?.let { ImageProcessor.decodeBase64Bitmap(it, lowEndMode = false) }

        val photoRect = RectF(94f, 258f, width - 94f, 1140f)
        canvas.save()
        val clipPath = android.graphics.Path().apply {
            addRoundRect(photoRect, 28f, 28f, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        if (photoBitmap != null) {
            val srcRect = centerCropSrcRect(photoBitmap.width, photoBitmap.height, photoRect.width(), photoRect.height())
            canvas.drawBitmap(photoBitmap, srcRect, photoRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            canvas.drawColor(Color.rgb(12, 13, 18))
        }
        canvas.restore()

        // Rarity Ribbon Strip
        val ribbonRect = RectF(94f, 1164f, width - 94f, 1236f)
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(54, Color.red(accentArgb), Color.green(accentArgb), Color.blue(accentArgb))
        }
        canvas.drawRoundRect(ribbonRect, 16f, 16f, ribbonPaint)

        val rarityTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.18f
        }
        canvas.drawText(rarity.label.uppercase(), 122f, 1210f, rarityTextPaint)

        // 7 LED Rarity Segments on right of ribbon
        val segWidth = 34f
        val segGap = 10f
        val startX = width - 94f - 28f - (7 * segWidth + 6 * segGap)
        for (i in 0 until 7) {
            val active = (i + 1) <= rarity.segmentCount
            val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (active) accentArgb else Color.argb(60, 120, 128, 145)
            }
            val sx = startX + i * (segWidth + segGap)
            canvas.drawRoundRect(RectF(sx, 1192f, sx + segWidth, 1208f), 5f, 5f, segPaint)
        }

        // Make & Model Plate
        val makePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(180, 188, 200)
            textSize = 32f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        canvas.drawText(sighting.manufacturer.uppercase(), 108f, 1306f, makePaint)

        val modelTitle = sighting.displayModelTitle().ifBlank { "Vehicle" }
        val modelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (modelTitle.length > 18) 54f else 66f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(modelTitle.take(26), 108f, 1384f, modelPaint)

        val metaParts = buildList {
            sighting.generation.takeIf { it.isNotBlank() && !it.equals("Unverified", true) }?.let { add(it) }
            sighting.yearEstimate.takeIf { it.isNotBlank() && !it.equals("Unknown", true) }?.let { add(it) }
            sighting.trim.takeIf { it.isNotBlank() && !it.equals("Standard", true) }?.let { add(it) }
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(154, 162, 178)
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        if (metaParts.isNotEmpty()) {
            canvas.drawText(metaParts.joinToString("  •  ").take(42), 108f, 1436f, metaPaint)
        }

        if (sighting.paintColor.isNotBlank()) {
            val finishLabel = if (sighting.paintFinish.isNotBlank()) " (${sighting.paintFinish})" else ""
            val paintInfoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(230, 236, 246)
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("PAINT: ${sighting.paintColor}$finishLabel".take(42), 108f, 1484f, paintInfoPaint)
        }

        val locDateParts = buildList {
            val dateStr = sighting.createdAt?.toDate()?.let {
                SimpleDateFormat("MMM dd, yyyy", Locale.US).format(it).uppercase()
            } ?: SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase()
            add("CAUGHT $dateStr")
            val loc = listOf(sighting.locationCity, sighting.locationCountry).filter { it.isNotBlank() }.joinToString(", ")
            if (loc.isNotBlank()) add(loc.uppercase())
        }
        val footerCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(138, 146, 162)
            textSize = 24f
            letterSpacing = 0.08f
        }
        canvas.drawText(locDateParts.joinToString("  •  ").take(48), 108f, 1546f, footerCardPaint)

        // 4. Bottom Spotter Signature Footer
        val spotterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SPOTTED BY @${spotterUsername.uppercase()}", 76f, 1712f, spotterPaint)

        val statsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val foilTag = if (sighting.craftedFoil) "  •  CRAFTED FOIL" else ""
        canvas.drawText("LEVEL $spotterLevel COLLECTOR$foilTag", 76f, 1756f, statsPaint)

        return try {
            val dir = File(context.cacheDir, "posters").apply { mkdirs() }
            val fileName = "caring_poster_${sighting.id.ifBlank { System.currentTimeMillis().toString() }}.png"
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                outBitmap.compress(Bitmap.CompressFormat.PNG, 94, out)
            }
            outBitmap.recycle()
            file
        } catch (_: Exception) {
            outBitmap.recycle()
            null
        }
    }

    private fun centerCropSrcRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): Rect {
        val srcAspect = srcW.toFloat() / srcH.toFloat().coerceAtLeast(1f)
        val dstAspect = dstW / dstH.coerceAtLeast(1f)
        return if (srcAspect > dstAspect) {
            val targetW = (srcH * dstAspect).toInt().coerceAtLeast(1)
            val left = ((srcW - targetW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + targetW, srcH)
        } else {
            val targetH = (srcW / dstAspect).toInt().coerceAtLeast(1)
            val top = ((srcH - targetH) / 2).coerceAtLeast(0)
            Rect(0, top, srcW, top + targetH)
        }
    }
}
