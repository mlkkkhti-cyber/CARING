package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.ImageProcessor
import com.example.data.model.RarityTier
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver

@Composable
fun RarityPill(rarity: RarityTier, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = rarity.color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.7f))
    ) {
        Text(
            text = rarity.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = rarity.color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun Base64VehicleImage(
    base64: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fullRes: Boolean = false
) {
    val palette = LocalCaringPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val proState by androidx.compose.runtime.remember(context) { com.example.core.FeaturePrefs.getInstance(context) }.state.collectAsState()
    val shouldSaveData = androidx.compose.runtime.remember(context, proState.wifiOnlyHd, proState.autoLowRamScale) {
        com.example.core.TrustAndSafetyEngine.shouldDownsampleForSavings(context, proState)
    }
    val lowEndMode = (LocalLowEndMode.current || shouldSaveData) && !fullRes
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = base64,
        key2 = lowEndMode
    ) {
        value = if (base64.isBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                ImageProcessor.decodeBase64Bitmap(base64, lowEndMode = lowEndMode)?.asImageBitmap()
            }
        }
    }
    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(palette.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = contentDescription,
                tint = TitaniumMuted,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

@Composable
fun ConfidenceMeterRow(
    label: String,
    percent: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val clamped = percent.coerceIn(0, 100)
    val barColor = when {
        clamped >= 85 -> EmeraldSuccess
        clamped >= 60 -> RarityLegendary
        else -> palette.accent
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TitaniumSilver
            )
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.labelMedium,
                color = barColor,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { clamped / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = barColor,
            trackColor = palette.border
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalCaringPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
            }
        }
    }
}

@Composable
fun ProfileAvatarBadge(
    username: String,
    frameId: String,
    size: Dp = 44.dp
) {
    val palette = LocalCaringPalette.current
    val frameBrush = when (frameId) {
        "crimson_gt" -> Brush.linearGradient(listOf(Color(0xFFE62B37), Color(0xFFFF6B6B)))
        "titanium_apex" -> Brush.linearGradient(listOf(PureWhite, TitaniumMuted))
        "cyan_circuit" -> Brush.linearGradient(listOf(CyanTelemetry, Color(0xFF00B8D4)))
        "emerald_paddock" -> Brush.linearGradient(listOf(EmeraldSuccess, Color(0xFF065F46)))
        "gold_lemans" -> Brush.linearGradient(listOf(Color(0xFFFDE047), RarityLegendary))
        else -> Brush.linearGradient(listOf(palette.borderHighlight, TitaniumMuted))
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.surfaceCard)
            .border(2.2.dp, frameBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = username.take(2).uppercase().ifBlank { "CR" },
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
    }
}

fun backgroundBrushForId(backgroundId: String): Brush {
    return when (backgroundId) {
        "carbon_weave" -> Brush.linearGradient(
            listOf(Color(0xFF1A1D24), Color(0xFF0E1015), Color(0xFF232730))
        )
        "monaco_harbor" -> Brush.linearGradient(
            listOf(Color(0xFF0B1F3A), Color(0xFF0D1420), Color(0xFF0A2A3B))
        )
        "track_red" -> Brush.linearGradient(
            listOf(Color(0xFF320A12), Color(0xFF14151B), Color(0xFF090A0D))
        )
        "emerald_chicane" -> Brush.linearGradient(
            listOf(Color(0xFF092A1E), Color(0xFF0E1613), Color(0xFF162721))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFF151821), Color(0xFF0B0C10))
        )
    }
}
