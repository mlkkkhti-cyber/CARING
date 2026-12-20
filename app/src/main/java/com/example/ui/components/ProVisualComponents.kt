package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BannerStyle
import com.example.core.GarageFloorStyle
import com.example.core.PfpStyle
import com.example.core.StoryPosterExporter
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import kotlin.math.abs

/**
 * Painted motorsport banner strip for Profile header & Shop previews.
 */
@Composable
fun BannerPreviewStrip(
    banner: BannerStyle,
    modifier: Modifier = Modifier,
    height: Dp = 88.dp,
    content: @Composable () -> Unit = {}
) {
    val start = Color(banner.startHex)
    val mid = Color(banner.midHex)
    val end = Color(banner.endHex)
    val accent = Color(banner.accentHex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(start, mid, end)))
            .drawBehind {
                // Diagonal motorsport telemetry stripes
                val step = 36f
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(
                        color = accent.copy(alpha = 0.14f),
                        start = Offset(x, size.height),
                        end = Offset(x + size.height * 0.65f, 0f),
                        strokeWidth = 3f
                    )
                    x += step
                }
                // Horizon speed streak
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.45f), Color.Transparent)),
                    topLeft = Offset(0f, size.height - 6f),
                    size = Size(size.width, 6f)
                )
            }
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        content()
    }
}

/**
 * Custom vector PFP emblem with optional animated avatar frame ring (#72).
 */
@Composable
fun PfpAvatarBadge(
    pfp: PfpStyle,
    size: Dp = 56.dp,
    animatedRing: Boolean = false,
    ringColor: Color = CyanTelemetry,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val ringAlpha = if (animatedRing && !lowEndMode) {
        val transition = rememberInfiniteTransition(label = "pfpRing")
        val pulse by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
            label = "pfpAlpha"
        )
        pulse
    } else 0.8f

    val bgStart = Color(pfp.bgStartHex)
    val bgEnd = Color(pfp.bgEndHex)
    val glyphColor = Color(pfp.glyphColorHex)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .border(
                width = if (animatedRing) 2.5.dp else 1.5.dp,
                brush = Brush.sweepGradient(
                    listOf(ringColor.copy(alpha = ringAlpha), glyphColor.copy(alpha = ringAlpha), ringColor.copy(alpha = ringAlpha))
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.58f)) {
            val w = this.size.width
            val h = this.size.height
            when (pfp.glyphKind) {
                "apex" -> {
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.08f)
                        lineTo(w * 0.92f, h * 0.88f)
                        lineTo(w * 0.08f, h * 0.88f)
                        close()
                    }
                    drawPath(path, color = glyphColor, style = Stroke(width = w * 0.12f))
                    drawCircle(color = glyphColor, radius = w * 0.1f, center = Offset(w * 0.5f, h * 0.62f))
                }
                "turbo" -> {
                    drawCircle(color = glyphColor, radius = w * 0.36f, style = Stroke(width = w * 0.11f))
                    drawCircle(color = glyphColor, radius = w * 0.12f)
                    drawLine(glyphColor, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.88f, h * 0.14f), strokeWidth = w * 0.11f)
                }
                "flag" -> {
                    val sq = w / 4f
                    for (r in 0..2) for (c in 0..3) {
                        if ((r + c) % 2 == 0) {
                            drawRect(glyphColor, topLeft = Offset(c * sq, h * 0.18f + r * sq), size = Size(sq, sq))
                        }
                    }
                }
                "shield" -> {
                    val p = Path().apply {
                        moveTo(w * 0.5f, h * 0.08f)
                        lineTo(w * 0.88f, h * 0.24f)
                        lineTo(w * 0.80f, h * 0.70f)
                        lineTo(w * 0.5f, h * 0.94f)
                        lineTo(w * 0.20f, h * 0.70f)
                        lineTo(w * 0.12f, h * 0.24f)
                        close()
                    }
                    drawPath(p, color = glyphColor, style = Stroke(width = w * 0.1f))
                    drawLine(glyphColor, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.5f, h * 0.78f), strokeWidth = w * 0.08f)
                }
                "bolt" -> {
                    val p = Path().apply {
                        moveTo(w * 0.60f, h * 0.05f)
                        lineTo(w * 0.22f, h * 0.54f)
                        lineTo(w * 0.52f, h * 0.54f)
                        lineTo(w * 0.38f, h * 0.95f)
                        lineTo(w * 0.80f, h * 0.42f)
                        lineTo(w * 0.50f, h * 0.42f)
                        close()
                    }
                    drawPath(p, color = glyphColor)
                }
                "crown" -> {
                    val p = Path().apply {
                        moveTo(w * 0.1f, h * 0.78f)
                        lineTo(w * 0.15f, h * 0.30f)
                        lineTo(w * 0.38f, h * 0.52f)
                        lineTo(w * 0.50f, h * 0.18f)
                        lineTo(w * 0.62f, h * 0.52f)
                        lineTo(w * 0.85f, h * 0.30f)
                        lineTo(w * 0.9f, h * 0.78f)
                        close()
                    }
                    drawPath(p, color = glyphColor)
                }
                "diamond" -> {
                    val p = Path().apply {
                        moveTo(w * 0.5f, h * 0.08f)
                        lineTo(w * 0.92f, h * 0.42f)
                        lineTo(w * 0.5f, h * 0.92f)
                        lineTo(w * 0.08f, h * 0.42f)
                        close()
                    }
                    drawPath(p, color = glyphColor, style = Stroke(width = w * 0.1f))
                }
                "piston" -> {
                    drawRect(glyphColor, topLeft = Offset(w * 0.22f, h * 0.14f), size = Size(w * 0.56f, h * 0.36f), style = Stroke(width = w * 0.09f))
                    drawLine(glyphColor, Offset(w * 0.5f, h * 0.50f), Offset(w * 0.5f, h * 0.88f), strokeWidth = w * 0.12f)
                    drawCircle(glyphColor, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.84f))
                }
                "visor" -> {
                    drawRoundRect(
                        color = glyphColor,
                        topLeft = Offset(w * 0.10f, h * 0.32f),
                        size = Size(w * 0.80f, h * 0.36f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f, w * 0.18f),
                        style = Stroke(width = w * 0.1f)
                    )
                    drawLine(glyphColor, Offset(w * 0.25f, h * 0.5f), Offset(w * 0.75f, h * 0.5f), strokeWidth = w * 0.06f)
                }
                else -> {
                    // helmet
                    drawArc(
                        color = glyphColor,
                        startAngle = 160f,
                        sweepAngle = 220f,
                        useCenter = false,
                        style = Stroke(width = w * 0.12f)
                    )
                    drawRect(glyphColor, topLeft = Offset(w * 0.35f, h * 0.44f), size = Size(w * 0.52f, h * 0.18f))
                }
            }
        }
    }
}

/**
 * Custom Garage Floor Texture background (#77).
 */
@Composable
fun GarageFloorSurface(
    floor: GarageFloorStyle,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    val base = Color(floor.baseHex)
    val stripe = Color(floor.stripeHex)
    Box(
        modifier = modifier
            .background(base)
            .drawBehind {
                when (floor.pattern) {
                    "checkered" -> {
                        val cell = 42f
                        val cols = (size.width / cell).toInt() + 1
                        val rows = (size.height / cell).toInt() + 1
                        for (r in 0..rows) for (c in 0..cols) {
                            if ((r + c) % 2 == 0) {
                                drawRect(stripe.copy(alpha = 0.42f), Offset(c * cell, r * cell), Size(cell, cell))
                            }
                        }
                    }
                    "titanium" -> {
                        var y = 0f
                        while (y < size.height) {
                            drawLine(stripe.copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                            y += 10f
                        }
                    }
                    "marble" -> {
                        drawLine(stripe.copy(alpha = 0.55f), Offset(0f, size.height * 0.2f), Offset(size.width, size.height * 0.48f), 2f)
                        drawLine(stripe.copy(alpha = 0.4f), Offset(size.width * 0.1f, size.height * 0.72f), Offset(size.width, size.height * 0.56f), 1.5f)
                    }
                    "asphalt" -> {
                        val step = 28f
                        var y = 0f
                        while (y < size.height) {
                            var x = ((y.toInt() / 28) % 2) * 14f
                            while (x < size.width) {
                                drawCircle(stripe.copy(alpha = 0.45f), radius = 1.8f, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                    else -> {
                        val step = 24f
                        var y = 0f
                        while (y < size.height) {
                            var x = 0f
                            while (x < size.width) {
                                drawCircle(stripe.copy(alpha = 0.5f), radius = 1.5f, center = Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    }
                }
            }
    ) {
        content()
    }
}

/**
 * Interactive Before/After draggable slider comparing raw street photo ↔ Studio Hero card (#13).
 */
@Composable
fun BeforeAfterSlider(
    beforeBase64: String,
    afterBase64: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    var split by remember { mutableFloatStateOf(0.5f) }
    val palette = LocalCaringPalette.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount / size.width.coerceAtLeast(1)
                    split = (split + delta).coerceIn(0.08f, 0.92f)
                }
            }
    ) {
        // After (Developed Studio)
        Base64VehicleImage(
            base64 = afterBase64,
            contentDescription = "$contentDescription studio",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Before (Raw street shot) clipped to split fraction
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * split) {
                        this@drawWithContent.drawContent()
                    }
                }
        ) {
            Base64VehicleImage(
                base64 = beforeBase64,
                contentDescription = "$contentDescription original",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        // Divider line + handle
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val x = size.width * split
                    drawLine(palette.accent, Offset(x, 0f), Offset(x, size.height), strokeWidth = 4f)
                    drawCircle(palette.accent, radius = 18f, center = Offset(x, size.height / 2f))
                    drawCircle(Color.White, radius = 7f, center = Offset(x, size.height / 2f))
                }
        )
        // Corner tags
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.65f)) {
                Text("STREET", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
            }
            Surface(shape = RoundedCornerShape(8.dp), color = palette.accent.copy(alpha = 0.85f)) {
                Text("STUDIO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhiteBright, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
            }
        }
    }
}

/**
 * Technical Blueprint X-Ray flip panel (#19).
 */
@Composable
fun BlueprintSpecPanel(
    sighting: VehicleSighting,
    productionNote: String,
    serialLabel: String,
    modifier: Modifier = Modifier
) {
    val rarity = RarityTier.fromLabel(sighting.rarity)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF061629))
            .border(1.5.dp, CyanTelemetry.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .drawBehind {
                val step = 28f
                var x = 0f
                while (x < size.width) {
                    drawLine(CyanTelemetry.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(CyanTelemetry.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), 1f)
                    y += step
                }
            }
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("BLUEPRINT X-RAY", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
                Text(serialLabel, style = MaterialTheme.typography.labelSmall, color = PureWhite)
            }
            Text("${sighting.manufacturer.uppercase()} ${sighting.displayModelTitle().uppercase()}", style = MaterialTheme.typography.titleMedium, color = PureWhiteBright, fontWeight = FontWeight.ExtraBold)
            Text("CHASSIS: ${sighting.generation.ifBlank { "Standard" }}  •  YEARS: ${sighting.yearEstimate.ifBlank { "N/A" }}", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
            Text("TRIM: ${sighting.trim.ifBlank { "Base" }}  •  COLOR: ${sighting.paintColor.ifBlank { "Factory" }}", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
            Text("RARITY MATH: $productionNote", style = MaterialTheme.typography.labelSmall, color = rarity.color)
            Text(
                "CONFIDENCE: Model ${sighting.aiConfidenceModel}% • Gen ${sighting.aiConfidenceGeneration}% • Trim ${sighting.aiConfidenceVariant}%",
                style = MaterialTheme.typography.labelSmall,
                color = CyanTelemetry
            )
            if (sighting.visualEvidence.isNotBlank()) {
                Text("KEY CUES: ${sighting.visualEvidence.take(140)}", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
            }
        }
    }
}

/**
 * Animated Skeleton Shimmer card placeholder (#67).
 */
@Composable
fun SkeletonShimmerCard(modifier: Modifier = Modifier, height: Dp = 200.dp) {
    val palette = LocalCaringPalette.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerShift"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.surfaceCard, palette.surfaceElevated.copy(alpha = 0.9f), palette.surfaceCard),
                    start = Offset(shift - 300f, 0f),
                    end = Offset(shift, 120f)
                )
            )
            .border(1.dp, palette.border, RoundedCornerShape(18.dp))
    )
}

/**
 * Compact live hunt status pill (#80).
 */
@Composable
fun LiveHuntPill(
    label: String,
    accent: Color = EmeraldSuccess,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .tactilePress(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Quick reaction sticker bar (#43): 🔥 👑 ⚡ 🏁 💀.
 */
@Composable
fun ReactionStickerBar(
    selectedEmoji: String?,
    onSelectEmoji: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val emojis = listOf("🔥", "👑", "⚡", "🏁", "💀")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.forEach { emoji ->
            val active = selectedEmoji == emoji
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (active) palette.accent.copy(alpha = 0.24f) else palette.innerTile,
                border = BorderStroke(1.dp, if (active) palette.accent else palette.border),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .tactilePress { onSelectEmoji(emoji) }
            ) {
                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text(emoji, fontSize = 15.sp)
                }
            }
        }
    }
}

/**
 * Anonymous delayed rarity heatmap grid (#31).
 */
@Composable
fun RarityHeatGrid(
    garage: List<VehicleSighting>,
    cityLabel: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val zones = remember(garage, cityLabel) {
        val base = listOf("DOWNTOWN", "HARBOR", "TUNNEL", "HILLS", "AIRPORT", "OLD TOWN", "AVENUE", "CIRCUIT", "GARAGE")
        base.mapIndexed { idx, name ->
            val seed = abs((cityLabel + name).hashCode())
            val bonus = garage.count { RarityTier.fromLabel(it.rarity).ordinal >= 2 }
            val heat = ((seed % 70) + 15 + (idx * 3) + (bonus * 4)).coerceIn(10, 99)
            name to heat
        }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("ANONYMOUS RARITY HEATMAP (6H DELAYED)", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
        for (row in zones.chunked(3)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (zone, heat) ->
                    val heatColor = when {
                        heat >= 75 -> Color(0xFFE11D48)
                        heat >= 50 -> Color(0xFFF59E0B)
                        else -> Color(0xFF00E5FF)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = heatColor.copy(alpha = (heat / 220f).coerceIn(0.12f, 0.42f)),
                        border = BorderStroke(1.dp, heatColor.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(zone, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text("$heat%", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Deterministic scannable-style QR Garage Card (#92).
 */
@Composable
fun CaringQrMatrixCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val grid = remember(payload) { StoryPosterExporter.buildDeterministicMatrix(payload, 21) }
    Box(
        modifier = modifier
            .size(196.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / grid.size
            for (r in grid.indices) {
                for (c in grid[r].indices) {
                    if (grid[r][c]) {
                        drawRect(
                            color = Color(0xFF0D0E10),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell + 0.5f, cell + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Non-blocking auto-dismissing toast pill for Pro actions.
 */
@Composable
fun FloatingProToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    androidx.compose.runtime.LaunchedEffect(message) {
        if (message != null) {
            kotlinx.coroutines.delay(2400)
            onDismiss()
        }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = message != null,
        enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it / 2 },
        exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.85f)),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = PureWhiteBright,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

