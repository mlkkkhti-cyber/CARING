package com.example.ui.components

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun spacedLabel(raw: String): String =
    raw.trim().uppercase().toCharArray().joinToString(" ")

/**
 * Minimalist full-frame photo scan overlay shown while CARING AI detects the captured/uploaded image.
 * Displays the user's actual photo with an animated laser scan beam and minimal "SCANNING..." indicator.
 */
@Composable
fun PhotoScanOverlay(
    bitmap: Bitmap?,
    statusLabel: String = "S C A N N I N G . . .",
    onCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val imgBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    if (onCancel != null) {
        BackHandler { onCancel() }
    }

    val scanFraction = if (lowEndMode) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "photoScanBeam")
        val value by transition.animateFloat(
            initialValue = 0.08f,
            targetValue = 0.92f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scanY"
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("photo_scan_overlay")
    ) {
        if (imgBitmap != null) {
            Image(
                bitmap = imgBitmap,
                contentDescription = "Photo being scanned",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle dark telemetry vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.52f),
                            ObsidianBlack.copy(alpha = 0.22f),
                            ObsidianBlack.copy(alpha = 0.68f)
                        )
                    )
                )
        )

        // Reticle frame + animated laser sweep
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val frameW = w * 0.78f
            val frameH = h * 0.56f
            val left = (w - frameW) / 2f
            val top = (h - frameH) / 2f
            val right = left + frameW
            val bottom = top + frameH
            val cornerLen = 34.dp.toPx()
            val arcRadius = 10.dp.toPx()
            val stroke = 2.2.dp.toPx()
            val reticleColor = PureWhiteBright.copy(alpha = 0.75f)
            val beamColor = palette.accent

            drawLine(reticleColor, Offset(left + arcRadius, top), Offset(left + cornerLen, top), stroke, cap = StrokeCap.Round)
            drawLine(reticleColor, Offset(left, top + arcRadius), Offset(left, top + cornerLen), stroke, cap = StrokeCap.Round)
            drawArc(reticleColor, 180f, 90f, false, Offset(left, top), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

            drawLine(reticleColor, Offset(right - cornerLen, top), Offset(right - arcRadius, top), stroke, cap = StrokeCap.Round)
            drawLine(reticleColor, Offset(right, top + arcRadius), Offset(right, top + cornerLen), stroke, cap = StrokeCap.Round)
            drawArc(reticleColor, 270f, 90f, false, Offset(right - arcRadius * 2, top), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

            drawLine(reticleColor, Offset(left + arcRadius, bottom), Offset(left + cornerLen, bottom), stroke, cap = StrokeCap.Round)
            drawLine(reticleColor, Offset(left, bottom - cornerLen), Offset(left, bottom - arcRadius), stroke, cap = StrokeCap.Round)
            drawArc(reticleColor, 90f, 90f, false, Offset(left, bottom - arcRadius * 2), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

            drawLine(reticleColor, Offset(right - cornerLen, bottom), Offset(right - arcRadius, bottom), stroke, cap = StrokeCap.Round)
            drawLine(reticleColor, Offset(right, bottom - cornerLen), Offset(right, bottom - arcRadius), stroke, cap = StrokeCap.Round)
            drawArc(reticleColor, 0f, 90f, false, Offset(right - arcRadius * 2, bottom - arcRadius * 2), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

            // Horizontal telemetry scan beam + glow halo
            val scanY = top + frameH * scanFraction
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        beamColor.copy(alpha = 0.28f),
                        beamColor.copy(alpha = 0.58f),
                        beamColor.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    startY = scanY - 38.dp.toPx(),
                    endY = scanY + 38.dp.toPx()
                ),
                topLeft = Offset(left + 4.dp.toPx(), scanY - 38.dp.toPx()),
                size = Size(frameW - 8.dp.toPx(), 76.dp.toPx())
            )
            drawLine(
                color = beamColor,
                start = Offset(left + 6.dp.toPx(), scanY),
                end = Offset(right - 6.dp.toPx(), scanY),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = PureWhiteBright.copy(alpha = 0.85f),
                start = Offset(left + 20.dp.toPx(), scanY),
                end = Offset(right - 20.dp.toPx(), scanY),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Minimal bottom pill badge (with optional cancel action)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ObsidianBlack.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.85f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 116.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                    color = PureWhiteBright,
                    fontWeight = FontWeight.Bold
                )
                if (onCancel != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.innerTile,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier
                            .clickable(onClick = onCancel)
                            .testTag("photo_scan_cancel_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel scan",
                                tint = PureWhiteBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "CANCEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fullscreen dimmed/blurred backdrop of the captured photo used during the catch reveal flow.
 */
@Composable
fun BlurredPhotoBackdrop(
    bitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val imgBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (imgBitmap != null) {
            val blurMod = if (!lowEndMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(20.dp)
            } else {
                Modifier
            }
            Image(
                bitmap = imgBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            ObsidianBlack.copy(alpha = 0.62f),
                            ObsidianBlack.copy(alpha = 0.88f)
                        )
                    )
                )
        )
    }
}

/**
 * Step 1: Brushed-metal mystery RARITY card ("TAP TO REVEAL" -> lit 7-segment rarity bar + "TAP TO CONTINUE").
 */
@Composable
fun RarityRevealCard(
    rarity: RarityTier,
    revealed: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val scale by animateFloatAsState(
        targetValue = if (revealed && !lowEndMode) 1.03f else 1f,
        animationSpec = if (lowEndMode) snap() else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "rarityRevealScale"
    )
    val accent by animateColorAsState(
        targetValue = if (revealed) rarity.color else TitaniumMuted,
        animationSpec = if (lowEndMode) snap() else tween(280),
        label = "rarityAccent"
    )

    val metalBrush = Brush.verticalGradient(
        listOf(
            Color(0xFF282B32),
            Color(0xFF1A1C22),
            Color(0xFF13151A)
        )
    )
    val palette = LocalCaringPalette.current
    val borderColor = if (revealed) rarity.color.copy(alpha = 0.85f) else palette.borderHighlight

    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .tactilePress(pressedScale = 0.96f, onClick = onTap)
            .clip(RoundedCornerShape(24.dp))
            .testTag("rarity_reveal_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.4.dp, borderColor),
        shadowElevation = if (lowEndMode) 0.dp else 18.dp
    ) {
        Column(
            modifier = Modifier
                .background(metalBrush)
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Text(
                text = if (revealed) spacedLabel(rarity.label) else "R A R I T Y",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 3.5.sp, fontSize = 15.sp),
                color = accent,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            // 7 large tactile LED segments
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..7) {
                    val lit = revealed && i <= rarity.segmentCount
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (lit) rarity.color
                                else Color(0xFF23262E)
                            )
                            .border(
                                width = 1.dp,
                                color = if (lit) rarity.color.copy(alpha = 0.9f) else Color(0xFF3A3E48),
                                shape = RoundedCornerShape(3.dp)
                            )
                    )
                }
            }

            Text(
                text = if (revealed) "T A P   T O   C O N T I N U E" else "T A P   T O   R E V E A L",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.6.sp, fontSize = 10.sp),
                color = if (revealed) PureWhite else TitaniumMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Step 2: Flippable Discovery & XP Progression Card (New Model / Collected <-> Circular Tick Level Gauge).
 */
@Composable
fun DiscoveryAndXpFlipCard(
    rarity: RarityTier,
    isNewModel: Boolean,
    setLabel: String?,
    setProgress: Int,
    setTotal: Int,
    userLevel: Long,
    userXp: Long,
    estimatedXpGain: Long,
    estimatedCoinsGain: Long,
    flippedToXp: Boolean,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val rotation by animateFloatAsState(
        targetValue = if (flippedToXp) 180f else 0f,
        animationSpec = if (lowEndMode) snap() else tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "flipRotation"
    )
    val showingBack = rotation > 90f

    val projectedXp = userXp + estimatedXpGain
    val projectedLevel = GameCatalog.calculateLevel(projectedXp)
    val curBase = GameCatalog.xpForLevel(projectedLevel)
    val nextBase = GameCatalog.xpForLevel(projectedLevel + 1L)
    val span = (nextBase - curBase).coerceAtLeast(1L)
    val gaugeProgress = ((projectedXp - curBase).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val toNext = (nextBase - projectedXp).coerceAtLeast(0L)

    val palette = LocalCaringPalette.current
    val metalBrush = Brush.verticalGradient(
        listOf(
            palette.surfaceCard,
            palette.surfaceElevated,
            palette.surface
        )
    )

    Surface(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = if (lowEndMode) 0f else rotation
                cameraDistance = 12f * density
            }
            .tactilePress(pressedScale = 0.97f, onClick = onFlip)
            .clip(RoundedCornerShape(24.dp))
            .testTag("discovery_flip_card"),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, rarity.color.copy(alpha = 0.72f)),
        shadowElevation = if (lowEndMode) 0.dp else 18.dp
    ) {
        Column(
            modifier = Modifier
                .background(metalBrush)
                .graphicsLayer {
                    // Counter-mirror back face text when rotated > 90°
                    if (!lowEndMode && showingBack) {
                        rotationY = 180f
                    }
                }
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Rarity Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rarity.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = rarity.color,
                    fontWeight = FontWeight.Bold
                )
                RaritySegmentMeter(rarity = rarity)
            }

            if (!showingBack) {
                // Page 0: New Model / Discovery Showcase
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(palette.surfaceCard, palette.innerTile))
                        )
                        .border(1.2.dp, if (isNewModel) EmeraldSuccess else palette.borderHighlight, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (isNewModel) EmeraldSuccess else rarity.color,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isNewModel) "NEW MODEL" else "GARAGE MATCH",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                        color = if (isNewModel) EmeraldSuccess else TitaniumSilver
                    )
                    Text(
                        text = if (isNewModel) "D I S C O V E R E D" else "C O L L E C T E D",
                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.2.sp),
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                if (!setLabel.isNullOrBlank() && setTotal > 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = setLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$setProgress/$setTotal",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (setProgress.toFloat() / setTotal.toFloat()).coerceIn(0f, 1f) },
                            color = rarity.color,
                            trackColor = Color(0xFF282C35),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            } else {
                // Page 1: Circular Level & XP Telemetry Gauge
                CircularTickLevelGauge(
                    level = projectedLevel,
                    progress = gaugeProgress,
                    size = 118.dp
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "+$estimatedXpGain XP  •  +$estimatedCoinsGain COINS",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${GameCatalog.formatSpacedNumber(toNext)} XP TO LV ${projectedLevel + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = TitaniumMuted
                    )
                    if (projectedLevel > userLevel) {
                        Text(
                            text = "LEVEL UP READY!",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Tap to flip + 2-dot page indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "T A P   T O   F L I P",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp, fontSize = 9.5.sp),
                    color = TitaniumMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (!showingBack) PureWhiteBright else Color(0xFF3A3E48))
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (showingBack) PureWhiteBright else Color(0xFF3A3E48))
                    )
                }
            }
        }
    }
}

/**
 * Step 3: Final Collectible Preview Card inspired by Revlo's final catch screen.
 */
@Composable
fun CatchCollectiblePreviewCard(
    bitmap: Bitmap?,
    manufacturer: String,
    modelTitle: String,
    subtitle: String,
    rarity: RarityTier,
    qualityScore: Int,
    locationCity: String,
    badgeLabel: String? = null,
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve",
    paintColor: String = "",
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val imgBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val dateLabel = remember {
        SimpleDateFormat("MMM d yyyy", Locale.US).format(Date()).uppercase()
    }
    val serialText = qualityScore.coerceIn(1, 999).toString().padStart(3, '0')
    val skin = resolveCardSkinVisuals(activeCardSkin, craftedFoil = false, fallbackAccent = rarity.color)

    CardHolderFrame(
        holderId = activeCardHolder,
        accentColor = skin.accentColor,
        compact = false,
        modifier = modifier
            .widthIn(max = 316.dp)
            .fillMaxWidth()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.surface,
            border = if (!lowEndMode && skin.hasHoloSheen) BorderStroke(1.8.dp, skin.borderBrush) else BorderStroke(1.6.dp, rarity.color.copy(alpha = 0.85f)),
            shadowElevation = if (lowEndMode) 0.dp else 18.dp
        ) {
            Column {
                // Photo Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(248.dp)
                        .background(palette.background)
                ) {
                    if (imgBitmap != null) {
                        Image(
                            bitmap = imgBitmap,
                            contentDescription = "$manufacturer $modelTitle",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianBlack.copy(alpha = 0.8f),
                        border = BorderStroke(0.8.dp, palette.border),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = serialText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (!badgeLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianBlack.copy(alpha = 0.82f),
                            border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = badgeLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = PureWhiteBright,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Rarity Strip + 7 LED Segments
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rarity.color.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rarity.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontSize = 10.sp),
                        color = rarity.color,
                        fontWeight = FontWeight.Bold
                    )
                    RaritySegmentMeter(rarity = rarity)
                }

                HorizontalDivider(thickness = 1.dp, color = rarity.color.copy(alpha = 0.35f))

                // Make / Model / Caught Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(rarity.color.copy(alpha = 0.09f), palette.surface)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = manufacturer.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = TitaniumMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = modelTitle.ifBlank { "Vehicle" },
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (paintColor.isNotBlank()) {
                        Text(
                            text = "Paint: $paintColor",
                            style = MaterialTheme.typography.labelSmall,
                            color = skin.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = palette.border.copy(alpha = 0.7f))
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (locationCity.isNotBlank()) "CAUGHT  $dateLabel  •  ${locationCity.uppercase()}" else "CAUGHT  $dateLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
                            color = TitaniumMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        CaringApexEmblem(
                            modifier = Modifier.size(13.dp),
                            tint = PureWhite.copy(alpha = 0.78f),
                            sparkColor = palette.accent
                        )
                    }
                }
            }
        }
    }
}
