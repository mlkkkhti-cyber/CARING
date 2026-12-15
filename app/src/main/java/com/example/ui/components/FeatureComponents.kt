package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.CarCatalogEntry
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.data.repository.CraftAction
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import kotlin.math.hypot

data class CardSkinVisuals(
    val skinId: String,
    val label: String,
    val borderBrush: Brush,
    val accentColor: Color,
    val hasHoloSheen: Boolean
)

fun resolveCardSkinVisuals(
    skinId: String,
    craftedFoil: Boolean,
    fallbackAccent: Color
): CardSkinVisuals {
    if (craftedFoil && skinId == "skin_carbon") {
        val foilColors = listOf(Color(0xFF00E5FF), RarityEpic, RarityLegendary, Color(0xFF00E5FF))
        return CardSkinVisuals(
            skinId = "crafted_foil",
            label = "CRAFTED FOIL",
            borderBrush = Brush.linearGradient(foilColors),
            accentColor = fallbackAccent,
            hasHoloSheen = true
        )
    }
    return when (skinId) {
        "skin_crimson" -> CardSkinVisuals(
            skinId = skinId,
            label = "CRIMSON GT",
            borderBrush = Brush.linearGradient(listOf(CrimsonRed, Color(0xFFFF6B6B), CrimsonRed)),
            accentColor = CrimsonRed,
            hasHoloSheen = true
        )
        "skin_prism" -> CardSkinVisuals(
            skinId = skinId,
            label = "PRISM HOLO",
            borderBrush = Brush.linearGradient(
                listOf(Color(0xFF00E5FF), Color(0xFFFF4081), Color(0xFFFFD740), Color(0xFF00E676))
            ),
            accentColor = CyanTelemetry,
            hasHoloSheen = true
        )
        "skin_midnight" -> CardSkinVisuals(
            skinId = skinId,
            label = "MIDNIGHT BLUE",
            borderBrush = Brush.linearGradient(listOf(Color(0xFF2979FF), Color(0xFF00B0FF), Color(0xFF1A237E))),
            accentColor = Color(0xFF40C4FF),
            hasHoloSheen = true
        )
        "skin_emerald" -> CardSkinVisuals(
            skinId = skinId,
            label = "MONZA EMERALD",
            borderBrush = Brush.linearGradient(listOf(EmeraldSuccess, Color(0xFF34D399), Color(0xFF065F46))),
            accentColor = EmeraldSuccess,
            hasHoloSheen = true
        )
        "skin_gold" -> CardSkinVisuals(
            skinId = skinId,
            label = "LE MANS GOLD",
            borderBrush = Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFFFF176), Color(0xFFFF8F00))),
            accentColor = RarityLegendary,
            hasHoloSheen = true
        )
        else -> CardSkinVisuals(
            skinId = "skin_carbon",
            label = if (craftedFoil) "CRAFTED FOIL" else "CARBON",
            borderBrush = Brush.linearGradient(
                listOf(fallbackAccent.copy(alpha = 0.85f), fallbackAccent.copy(alpha = 0.45f))
            ),
            accentColor = fallbackAccent,
            hasHoloSheen = craftedFoil
        )
    }
}

data class CardHolderVisuals(
    val holderId: String,
    val label: String,
    val shortBadge: String,
    val shellBrush: Brush,
    val rimBrush: Brush,
    val claspColor: Color,
    val hasHeaderSlab: Boolean = false,
    val hasCornerRivets: Boolean = false,
    val hasMagClasp: Boolean = false
)

fun resolveCardHolderVisuals(holderId: String): CardHolderVisuals {
    return when (holderId) {
        "holder_magnetic" -> CardHolderVisuals(
            holderId = holderId,
            label = "One-Touch Mag Case",
            shortBadge = "MAG • UV",
            shellBrush = Brush.verticalGradient(listOf(Color(0xFF28303D), Color(0xFF151921), Color(0xFF222934))),
            rimBrush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFCBD5E1))),
            claspColor = RarityLegendary,
            hasMagClasp = true
        )
        "holder_graded_slab" -> CardHolderVisuals(
            holderId = holderId,
            label = "Graded Telemetry Slab",
            shortBadge = "CARING • GEM 10",
            shellBrush = Brush.verticalGradient(listOf(Color(0xFF20242C), Color(0xFF111318), Color(0xFF1B1F27))),
            rimBrush = Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF475569), Color(0xFFE2E8F0))),
            claspColor = CyanTelemetry,
            hasHeaderSlab = true
        )
        "holder_crimson_toploader" -> CardHolderVisuals(
            holderId = holderId,
            label = "Paddock Crimson Loader",
            shortBadge = "GT LOCK",
            shellBrush = Brush.verticalGradient(listOf(Color(0xFF331117), Color(0xFF150B0E), Color(0xFF280D12))),
            rimBrush = Brush.linearGradient(listOf(Color(0xFFFF4D58), Color(0xFF8E121B), Color(0xFFE62B37))),
            claspColor = Color(0xFFFF5C67),
            hasCornerRivets = true
        )
        "holder_forged_carbon" -> CardHolderVisuals(
            holderId = holderId,
            label = "Forged Carbon Vault",
            shortBadge = "FORGED CF",
            shellBrush = Brush.linearGradient(listOf(Color(0xFF23252B), Color(0xFF0E1014), Color(0xFF2A2D34))),
            rimBrush = Brush.linearGradient(listOf(Color(0xFF6B7280), Color(0xFF1F2937), Color(0xFF9CA3AF))),
            claspColor = PureWhiteBright,
            hasCornerRivets = true
        )
        "holder_24k_showcase" -> CardHolderVisuals(
            holderId = holderId,
            label = "24K Concours Display",
            shortBadge = "CONCOURS • 24K",
            shellBrush = Brush.verticalGradient(listOf(Color(0xFF382C14), Color(0xFF1A150B), Color(0xFF2C2210))),
            rimBrush = Brush.linearGradient(listOf(Color(0xFFFDE047), Color(0xFFB45309), Color(0xFFFACC15))),
            claspColor = Color(0xFFFDE047),
            hasHeaderSlab = true,
            hasCornerRivets = true
        )
        else -> CardHolderVisuals(
            holderId = "holder_sleeve",
            label = "Track Sleeve",
            shortBadge = "SLEEVE",
            shellBrush = Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
            rimBrush = Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
            claspColor = TitaniumMuted
        )
    }
}

@Composable
fun CardHolderFrame(
    holderId: String,
    accentColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val lowEndMode = LocalLowEndMode.current
    if (holderId == "holder_sleeve" || holderId.isBlank()) {
        Box(modifier = modifier) { content() }
        return
    }
    val visuals = resolveCardHolderVisuals(holderId)
    val outerRadius = if (compact) 17.dp else 28.dp
    val innerPad = if (compact) 4.dp else 8.dp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(outerRadius))
            .background(visuals.shellBrush)
            .border(
                width = if (compact) 1.2.dp else 1.8.dp,
                brush = visuals.rimBrush,
                shape = RoundedCornerShape(outerRadius)
            )
            .padding(
                start = innerPad,
                end = innerPad,
                top = if (visuals.hasHeaderSlab) (if (compact) 4.dp else 7.dp) else innerPad,
                bottom = innerPad
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (visuals.hasHeaderSlab) {
                Surface(
                    shape = RoundedCornerShape(if (compact) 6.dp else 10.dp),
                    color = Color(0xFF0A0B0E).copy(alpha = 0.88f),
                    border = BorderStroke(0.8.dp, visuals.claspColor.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 6.dp else 12.dp,
                            vertical = if (compact) 3.dp else 5.dp
                        ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = visuals.shortBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 7.sp else 9.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = visuals.claspColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .size(if (compact) 6.dp else 8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }
            } else if (visuals.hasMagClasp) {
                Box(
                    modifier = Modifier
                        .width(if (compact) 28.dp else 44.dp)
                        .height(if (compact) 5.dp else 7.dp)
                        .clip(CircleShape)
                        .background(visuals.claspColor)
                        .border(0.8.dp, PureWhiteBright.copy(alpha = 0.6f), CircleShape)
                )
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                content()
                if (visuals.hasCornerRivets && !lowEndMode) {
                    val rivetSize = if (compact) 4.5.dp else 7.dp
                    val rivetPad = if (compact) 4.dp else 7.dp
                    listOf(
                        Alignment.TopStart,
                        Alignment.TopEnd,
                        Alignment.BottomStart,
                        Alignment.BottomEnd
                    ).forEach { align ->
                        Box(
                            modifier = Modifier
                                .align(align)
                                .padding(rivetPad)
                                .size(rivetSize)
                                .clip(CircleShape)
                                .background(visuals.claspColor.copy(alpha = 0.9f))
                                .border(0.6.dp, ObsidianBlack, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StreakAndFreezeBanner(
    spotStreak: Long,
    streakFreezes: Long,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val mult = GameCatalog.streakXpMultiplier(spotStreak)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceCard,
        border = BorderStroke(
            1.dp,
            if (spotStreak >= 3L) RarityLegendary.copy(alpha = 0.7f) else palette.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (spotStreak > 0L) palette.accent.copy(alpha = 0.2f) else palette.innerTile
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = "Spotter streak",
                        tint = if (spotStreak > 0L) AmberWarning else TitaniumMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "${spotStreak}D SPOTTER STREAK",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhiteBright
                    )
                    Text(
                        text = if (mult > 1.0) "${mult}x XP Boost active on verified spots" else "Spot 3+ consecutive days for XP boost",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mult > 1.0) EmeraldSuccess else TitaniumMuted
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.innerTile,
                border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = if (streakFreezes > 0) 0.7f else 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AcUnit,
                        contentDescription = "Streak freezes",
                        tint = CyanTelemetry,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$streakFreezes/${GameCatalog.MAX_STREAK_FREEZES}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun DailyBountyCard(
    bounty: CarCatalogEntry,
    claimedToday: Boolean,
    dayKey: String,
    onHuntClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_bounty_card"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceCard,
        border = BorderStroke(1.2.dp, if (claimedToday) EmeraldSuccess.copy(alpha = 0.75f) else RarityLegendary.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            (if (claimedToday) EmeraldSuccess else RarityLegendary).copy(alpha = 0.14f),
                            palette.surfaceCard
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (claimedToday) Icons.Default.CheckCircle else Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = if (claimedToday) EmeraldSuccess else RarityLegendary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DAILY BOUNTY • $dayKey",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (claimedToday) EmeraldSuccess else RarityLegendary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = (if (claimedToday) EmeraldSuccess else palette.accent).copy(alpha = 0.22f)
                ) {
                    Text(
                        text = if (claimedToday) "CLAIMED" else "3X XP • 2X COINS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (claimedToday) EmeraldSuccess else PureWhiteBright,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${bounty.manufacturer} ${bounty.model}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${bounty.generation} • ${bounty.rarity.label} • ${bounty.performanceSpec}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!claimedToday) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onHuntClick,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = PureWhiteBright),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp).tactilePress()
                    ) {
                        Text("HUNT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ValueGrowthChartCard(
    garage: List<VehicleSighting>,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    var windowDays by remember { mutableIntStateOf(7) }
    val series = remember(garage, windowDays) {
        GameCatalog.buildValueHistorySeries(garage, windowDays)
    }
    val startVal = series.firstOrNull()?.cumulativeUsd ?: 0L
    val endVal = series.lastOrNull()?.cumulativeUsd ?: 0L
    val deltaVal = (endVal - startVal).coerceAtLeast(0L)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("value_growth_chart_card"),
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceCard,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "GARAGE \$ VALUE GROWTH",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhiteBright
                    )
                    Text(
                        text = "${GameCatalog.formatCompactUsd(endVal)} total  •  +${GameCatalog.formatCompactUsd(deltaVal)} (${windowDays}D)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 30).forEach { w ->
                        val selected = windowDays == w
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) palette.accent else palette.innerTile,
                            border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                            modifier = Modifier.tactilePress { windowDays = w }
                        ) {
                            Text(
                                text = "${w}D",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PureWhiteBright else TitaniumSilver,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.innerTile)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (series.size < 2) return@Canvas
                    val maxVal = (series.maxOf { it.cumulativeUsd }).coerceAtLeast(100_000L).toFloat()
                    val stepX = size.width / (series.size - 1).coerceAtLeast(1)
                    val linePath = Path()
                    val fillPath = Path()

                    val pts = series.mapIndexed { idx, p ->
                        val x = idx * stepX
                        val normY = (p.cumulativeUsd.toFloat() / maxVal).coerceIn(0f, 1f)
                        val y = size.height - (normY * (size.height * 0.85f)) - (size.height * 0.06f)
                        Offset(x, y)
                    }

                    pts.forEachIndexed { idx, pt ->
                        if (idx == 0) {
                            linePath.moveTo(pt.x, pt.y)
                            fillPath.moveTo(pt.x, size.height)
                            fillPath.lineTo(pt.x, pt.y)
                        } else {
                            linePath.lineTo(pt.x, pt.y)
                            fillPath.lineTo(pt.x, pt.y)
                        }
                    }
                    pts.lastOrNull()?.let { last ->
                        fillPath.lineTo(last.x, size.height)
                        fillPath.close()
                    }

                    // Reference grid line
                    drawLine(
                        color = palette.border.copy(alpha = 0.5f),
                        start = Offset(0f, size.height * 0.5f),
                        end = Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(
                                EmeraldSuccess.copy(alpha = 0.35f),
                                EmeraldSuccess.copy(alpha = 0.02f)
                            )
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = EmeraldSuccess,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    pts.lastOrNull()?.let { last ->
                        drawCircle(color = EmeraldSuccess, radius = 4.5.dp.toPx(), center = last)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = series.firstOrNull()?.dayLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TitaniumMuted
                )
                Text(
                    text = series.getOrNull(series.size / 2)?.dayLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TitaniumMuted
                )
                Text(
                    text = series.lastOrNull()?.dayLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TitaniumSilver
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CraftingWorkshopSheet(
    garage: List<VehicleSighting>,
    onCraft: (List<VehicleSighting>, CraftAction) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCaringPalette.current
    val craftGroups = remember(garage) {
        garage.groupBy {
            GameCatalog.canonicalVehicleKey(it.manufacturer, it.displayModelTitle())
        }.values.filter { it.size >= 3 }
            .sortedByDescending { it.size }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DUPLICATE CRAFTING WORKSHOP",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Merge 3+ copies into +1 Rarity Foil or salvage 2 extras for Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumSilver
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close workshop", tint = TitaniumSilver)
                }
            }

            if (craftGroups.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceCard,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(28.dp))
                        Text("No models with 3+ copies yet", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            "Spot the same model 3 times to forge a Crafted Foil upgrade or mint bonus Coins.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumSilver
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    items(craftGroups, key = { it.first().id }) { group ->
                        val lead = group.first()
                        val rarity = RarityTier.fromLabel(lead.rarity)
                        val upgradable = group.any { !it.craftedFoil && GameCatalog.nextRarityUpgrade(RarityTier.fromLabel(it.rarity)) != null }
                        val nextRarity = GameCatalog.nextRarityUpgrade(rarity)
                        val salvageCoins = GameCatalog.salvageCoinsFor(rarity)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceCard,
                            border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${lead.manufacturer} ${lead.displayModelTitle()}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureWhiteBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${group.size} copies  •  Current: ${rarity.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rarity.color
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.innerTile
                                    ) {
                                        Text(
                                            text = "×${group.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhiteBright,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (upgradable && nextRarity != null) {
                                        Button(
                                            onClick = { onCraft(group, CraftAction.UPGRADE_RARITY) },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = PureWhiteBright),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).tactilePress()
                                        ) {
                                            Text(
                                                "UPGRADE -> ${nextRarity.label.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onCraft(group, CraftAction.MINT_COINS) },
                                        border = BorderStroke(1.dp, RarityLegendary.copy(alpha = 0.75f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            "SALVAGE +${salvageCoins} C",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RarityLegendary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private data class MapPinData(
    val id: String,
    val title: String,
    val subtitle: String,
    val rarity: RarityTier,
    val latitude: Double,
    val longitude: Double,
    val isMine: Boolean,
    val photoBase64: String,
    val cityCountry: String,
    val paintColor: String
)

@Composable
fun SpotterMapSection(
    garage: List<VehicleSighting>,
    discoverPosts: List<DiscoverPost>,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    var filterMode by remember { mutableIntStateOf(0) } // 0 = All, 1 = Mine, 2 = Community
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var selectedPin by remember { mutableStateOf<MapPinData?>(null) }

    val allPins = remember(garage, discoverPosts) {
        val myPins = garage.mapNotNull { s ->
            val lat = s.latitude ?: return@mapNotNull null
            val lon = s.longitude ?: return@mapNotNull null
            MapPinData(
                id = "my_${s.id}",
                title = "${s.manufacturer} ${s.displayModelTitle()}",
                subtitle = "MY GARAGE • ${s.rarity.uppercase()}",
                rarity = RarityTier.fromLabel(s.rarity),
                latitude = lat,
                longitude = lon,
                isMine = true,
                photoBase64 = s.studioPhotoBase64.ifBlank { s.photoBase64 },
                cityCountry = listOf(s.locationCity, s.locationCountry).filter { it.isNotBlank() }.joinToString(", "),
                paintColor = s.paintColor
            )
        }
        val communityPins = discoverPosts.mapNotNull { p ->
            val lat = p.latitude ?: return@mapNotNull null
            val lon = p.longitude ?: return@mapNotNull null
            MapPinData(
                id = "comm_${p.id}",
                title = "${p.manufacturer} ${p.model}",
                subtitle = "BY @${p.authorUsername.uppercase()} • ${p.rarity.uppercase()}",
                rarity = RarityTier.fromLabel(p.rarity),
                latitude = lat,
                longitude = lon,
                isMine = false,
                photoBase64 = p.photoBase64,
                cityCountry = listOf(p.locationCity, p.locationCountry).filter { it.isNotBlank() }.joinToString(", "),
                paintColor = p.paintColor
            )
        }
        myPins + communityPins
    }

    val visiblePins = remember(allPins, filterMode) {
        when (filterMode) {
            1 -> allPins.filter { it.isMine }
            2 -> allPins.filter { !it.isMine }
            else -> allPins
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("spotter_map_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("ALL (${allPins.size})", "MY SPOTS", "COMMUNITY").forEachIndexed { idx, label ->
                val selected = filterMode == idx
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) palette.accent else palette.surfaceCard,
                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                    modifier = Modifier.tactilePress { filterMode = idx }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) PureWhiteBright else TitaniumSilver,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(palette.background)
                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(visiblePins) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        zoom = (zoom * zoomChange).coerceIn(1f, 8f)
                        val maxPanX = canvasSize.width * (zoom - 1f) * 0.5f
                        val maxPanY = canvasSize.height * (zoom - 1f) * 0.5f
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                            y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                }
                .pointerInput(visiblePins, zoom, panOffset, canvasSize) {
                    detectTapGestures { tapPos ->
                        val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                        val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                        val hit = visiblePins.minByOrNull { pin ->
                            val sx = ((pin.longitude + 180.0) / 360.0).toFloat() * w
                            val sy = ((90.0 - pin.latitude) / 180.0).toFloat() * h
                            val px = (sx - w / 2f) * zoom + w / 2f + panOffset.x
                            val py = (sy - h / 2f) * zoom + h / 2f + panOffset.y
                            hypot(tapPos.x - px, tapPos.y - py)
                        }
                        if (hit != null) {
                            val sx = ((hit.longitude + 180.0) / 360.0).toFloat() * w
                            val sy = ((90.0 - hit.latitude) / 180.0).toFloat() * h
                            val px = (sx - w / 2f) * zoom + w / 2f + panOffset.x
                            val py = (sy - h / 2f) * zoom + h / 2f + panOffset.y
                            if (hypot(tapPos.x - px, tapPos.y - py) <= 44.dp.toPx()) {
                                selectedPin = hit
                            } else {
                                selectedPin = null
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Latitude & Longitude telemetry grid lines
                val gridColor = palette.border.copy(alpha = 0.42f)
                for (lonStep in -150..150 step 30) {
                    val baseX = ((lonStep + 180f) / 360f) * w
                    val px = (baseX - w / 2f) * zoom + w / 2f + panOffset.x
                    if (px in 0f..w) {
                        drawLine(gridColor, Offset(px, 0f), Offset(px, h), strokeWidth = 1.dp.toPx())
                    }
                }
                for (latStep in -60..60 step 30) {
                    val baseY = ((90f - latStep) / 180f) * h
                    val py = (baseY - h / 2f) * zoom + h / 2f + panOffset.y
                    if (py in 0f..h) {
                        drawLine(gridColor, Offset(0f, py), Offset(w, py), strokeWidth = 1.dp.toPx())
                    }
                }
                // Equator & Prime Meridian highlights
                val eqY = (0.5f * h - h / 2f) * zoom + h / 2f + panOffset.y
                if (eqY in 0f..h) {
                    drawLine(palette.accent.copy(alpha = 0.35f), Offset(0f, eqY), Offset(w, eqY), strokeWidth = 1.2.dp.toPx())
                }

                visiblePins.forEach { pin ->
                    val baseX = ((pin.longitude + 180.0) / 360.0).toFloat() * w
                    val baseY = ((90.0 - pin.latitude) / 180.0).toFloat() * h
                    val px = (baseX - w / 2f) * zoom + w / 2f + panOffset.x
                    val py = (baseY - h / 2f) * zoom + h / 2f + panOffset.y
                    val isSel = selectedPin?.id == pin.id
                    val pinColor = if (pin.isMine) pin.rarity.color else CyanTelemetry

                    drawCircle(
                        color = pinColor.copy(alpha = if (isSel) 0.45f else 0.24f),
                        radius = (if (isSel) 18.dp else 11.dp).toPx(),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = pinColor,
                        radius = (if (isSel) 7.5.dp else 5.5.dp).toPx(),
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = PureWhiteBright,
                        radius = 2.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            // Legend Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.surfaceElevated.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(palette.accent))
                        Text("Mine", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(CyanTelemetry))
                        Text("Community", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                }
            }

            // Zoom Controls
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, palette.borderHighlight.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .tactilePress { zoom = (zoom * 1.4f).coerceAtMost(8f) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = PureWhite, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, palette.borderHighlight.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .tactilePress { zoom = (zoom / 1.4f).coerceAtLeast(1f) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = PureWhite, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, palette.borderHighlight.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .tactilePress {
                            zoom = 1f
                            panOffset = Offset.Zero
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Reset map", tint = TitaniumSilver, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                    }
                }
            }

            if (visiblePins.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(22.dp))
                        Text("No Geocoded Spots Yet", style = MaterialTheme.typography.titleSmall, color = PureWhiteBright)
                        Text(
                            "Enable Location Sharing when saving a Spot to pin your sighting coordinates onto the live territory radar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumSilver
                        )
                    }
                }
            }
        }

        selectedPin?.let { pin ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceCard,
                border = BorderStroke(1.dp, pin.rarity.color.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Base64VehicleImage(
                        base64 = pin.photoBase64,
                        contentDescription = pin.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(pin.subtitle, style = MaterialTheme.typography.labelSmall, color = pin.rarity.color)
                        Text(pin.title, style = MaterialTheme.typography.titleSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                        val locText = pin.cityCountry.ifBlank {
                            String.format(java.util.Locale.US, "%.2f°, %.2f°", pin.latitude, pin.longitude)
                        }
                        Text(
                            text = if (pin.paintColor.isNotBlank()) "$locText • ${pin.paintColor}" else locText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver
                        )
                    }
                    IconButton(onClick = { selectedPin = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close pin", tint = TitaniumMuted)
                    }
                }
            }
        }
    }
}
