package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.DeviceLocationHelper
import com.example.core.DevicePosition
import com.example.core.PosterGenerator
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.catalog.CatalogCategory
import com.example.data.model.AlternativeIdentification
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.BlurredPhotoBackdrop
import com.example.ui.components.CatchCollectiblePreviewCard
import com.example.ui.components.ConfidenceMeterRow
import com.example.ui.components.DiscoveryAndXpFlipCard
import com.example.ui.components.MachinedActionButton
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedIconSizes
import com.example.ui.components.RarityRevealCard
import com.example.ui.components.tactilePress
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.CapturePipelineState
import kotlinx.coroutines.launch

private enum class CatchRevealStep {
    RARITY,
    PROGRESS,
    FINAL_CARD
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiVerificationContent(
    state: CapturePipelineState,
    defaultShareLocation: Boolean,
    hasLocationPermission: Boolean = false,
    initialDevicePosition: DevicePosition? = null,
    userLevel: Long = 1L,
    userXp: Long = 0L,
    verifiedGarage: List<VehicleSighting> = emptyList(),
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve",
    wishlistModels: List<String> = emptyList(),
    spotterUsername: String = "Spotter",
    onSelectVehicle: (Int) -> Unit,
    onRunOnlineResearch: (Int) -> Unit,
    onApplyAlternative: (AlternativeIdentification) -> Unit,
    onReportIncorrectAi: (String, String, String) -> Unit,
    onSubmitSighting: (
        manufacturer: String,
        model: String,
        generation: String,
        yearEstimate: String,
        trim: String,
        rarity: RarityTier,
        paintColor: String,
        paintFinish: String,
        userCorrected: Boolean,
        aiSuggestedName: String,
        locationCity: String,
        locationCountry: String,
        latitude: Double?,
        longitude: Double?,
        shareToDiscover: Boolean
    ) -> Unit,
    onDoneReset: () -> Unit,
    onNavigateToGarage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalCaringPalette.current
    val analysis = state.analysis ?: return
    val vehicles = analysis.vehicles
    val candidate = vehicles.getOrNull(state.selectedVehicleIndex) ?: vehicles.first()
    val bmp = state.activeBitmap

    var revealStep by remember(analysis) { mutableStateOf(CatchRevealStep.RARITY) }
    var rarityRevealed by remember(analysis) { mutableStateOf(false) }
    var flippedToXp by remember(analysis) { mutableStateOf(false) }

    var showEditSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    var manufacturer by remember(candidate.index, candidate.manufacturer) { mutableStateOf(candidate.manufacturer) }
    var model by remember(candidate.index, candidate.model) { mutableStateOf(candidate.model) }
    var generation by remember(candidate.index, candidate.generation) { mutableStateOf(candidate.generation) }
    var yearEstimate by remember(candidate.index, candidate.yearRange) { mutableStateOf(candidate.yearRange) }
    var trim by remember(candidate.index, candidate.trim) { mutableStateOf(candidate.trim) }
    var rarity by remember(candidate.index, candidate.rarity) { mutableStateOf(candidate.rarity) }
    var paintColor by remember(candidate.index, candidate.paintColor) { mutableStateOf(candidate.paintColor) }
    var paintFinish by remember(candidate.index, candidate.paintFinish) { mutableStateOf(candidate.paintFinish) }

    val locationGranted = hasLocationPermission || DeviceLocationHelper.hasLocationPermission(context)
    var shareToDiscover by remember { mutableStateOf(true) }
    var includeLocation by remember { mutableStateOf(locationGranted && defaultShareLocation) }
    var locationCity by remember { mutableStateOf(initialDevicePosition?.city.orEmpty()) }
    var locationCountry by remember { mutableStateOf(initialDevicePosition?.country.orEmpty()) }
    var locationLat by remember { mutableStateOf(initialDevicePosition?.latitude) }
    var locationLon by remember { mutableStateOf(initialDevicePosition?.longitude) }

    LaunchedEffect(defaultShareLocation, locationGranted, initialDevicePosition) {
        if (defaultShareLocation && locationGranted) {
            includeLocation = true
            if (locationLat == null && initialDevicePosition != null) {
                locationCity = initialDevicePosition.city
                locationCountry = initialDevicePosition.country
                locationLat = initialDevicePosition.latitude
                locationLon = initialDevicePosition.longitude
            }
            val pos = DeviceLocationHelper.resolveDevicePosition(context)
            if (pos != null) {
                locationCity = pos.city
                locationCountry = pos.country
                locationLat = pos.latitude
                locationLon = pos.longitude
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            includeLocation = true
            scope.launch {
                val pos = DeviceLocationHelper.resolveDevicePosition(context)
                if (pos != null) {
                    locationCity = pos.city
                    locationCountry = pos.country
                    locationLat = pos.latitude
                    locationLon = pos.longitude
                }
            }
        } else {
            includeLocation = false
            locationLat = null
            locationLon = null
        }
    }

    val outcome = state.lastOutcome
    if (outcome != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Icon(
                imageVector = if (outcome.flaggedSuspicious) Icons.Default.Warning else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (outcome.flaggedSuspicious) AmberWarning else EmeraldSuccess,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = if (outcome.flaggedSuspicious) "Sighting Logged (Review Flag)" else "Sighting Saved!",
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite
            )
            Text(
                text = "$manufacturer $model",
                style = MaterialTheme.typography.titleLarge,
                color = palette.accent
            )
            if (outcome.flaggedSuspicious && outcome.flagReason != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberWarning)
                ) {
                    Text(
                        text = outcome.flagReason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "+${outcome.xpAwarded} XP   •   +${outcome.coinsAwarded} Coins",
                            style = MaterialTheme.typography.headlineSmall,
                            color = RarityLegendary
                        )
                        if (outcome.isBountyHit) {
                            Text(
                                text = "DAILY BOUNTY HIT! (3x XP • 2x Coins)",
                                style = MaterialTheme.typography.labelLarge,
                                color = RarityLegendary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (outcome.isGrailHit) {
                            Text(
                                text = "GRAIL CAUGHT! (+${GameCatalog.GRAIL_BONUS_XP} XP • +${GameCatalog.GRAIL_BONUS_COINS} C)",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanTelemetry,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (outcome.rarePaintBonus > 0L) {
                            Text(
                                text = "Rare OEM Paint Variant (+${outcome.rarePaintBonus} XP)",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccess
                            )
                        }
                        if (outcome.newSpotStreak > 0L) {
                            val freezeText = if (outcome.freezeConsumed) " • Streak Freeze used!" else ""
                            Text(
                                text = "${outcome.newSpotStreak}D Spotter Streak (${outcome.streakMultiplier}x XP)$freezeText",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberWarning
                            )
                        }
                        if (outcome.newAchievements.isNotEmpty()) {
                            Text(
                                text = "Achievements Unlocked: ${outcome.newAchievements.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    PosterGenerator.shareVehiclePoster(
                        context = context,
                        sighting = VehicleSighting(
                            manufacturer = manufacturer,
                            model = model,
                            generation = generation,
                            yearEstimate = yearEstimate,
                            trim = trim,
                            rarity = rarity.label,
                            paintColor = paintColor,
                            paintFinish = paintFinish,
                            locationCity = if (includeLocation) locationCity else "",
                            locationCountry = if (includeLocation) locationCountry else ""
                        ),
                        spotterUsername = spotterUsername,
                        spotterLevel = userLevel,
                        overrideBitmap = bmp
                    )
                },
                border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tactilePress()
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("SHARE STORY POSTER", color = CyanTelemetry, fontWeight = FontWeight.Bold)
            }
            MachinedActionButton(
                text = "View in Personal Garage",
                onClick = {
                    onDoneReset()
                    onNavigateToGarage()
                },
                accented = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = onDoneReset,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tactilePress()
            ) {
                Text("Spot Another", color = PureWhite)
            }
        }
        return
    }

    BackHandler(enabled = !showEditSheet && !showReportDialog) {
        when (revealStep) {
            CatchRevealStep.FINAL_CARD -> revealStep = CatchRevealStep.PROGRESS
            CatchRevealStep.PROGRESS -> revealStep = CatchRevealStep.RARITY
            CatchRevealStep.RARITY -> onDoneReset()
        }
    }

    val previewSighting = remember(manufacturer, model, trim, rarity) {
        VehicleSighting(manufacturer = manufacturer, model = model, trim = trim, rarity = rarity.label)
    }
    val displayTitle = previewSighting.displayModelTitle().ifBlank { model }
    val isNewModel = remember(verifiedGarage, manufacturer, displayTitle) {
        verifiedGarage.none {
            it.manufacturer.equals(manufacturer, true) &&
                (it.displayModelTitle().equals(displayTitle, true) || it.model.equals(model, true))
        }
    }
    val todayBounty = remember { GameCatalog.dailyBountyEntry() }
    val isBountyMatch = remember(todayBounty, manufacturer, displayTitle, trim) {
        GameCatalog.matchesBounty(todayBounty, manufacturer, displayTitle, trim)
    }
    val isGrailMatch = remember(wishlistModels, manufacturer, displayTitle, model) {
        val k1 = GameCatalog.canonicalVehicleKey(manufacturer, displayTitle)
        val k2 = GameCatalog.canonicalVehicleKey(manufacturer, model)
        k1 in wishlistModels || k2 in wishlistModels
    }
    val suspiciousOrDup = state.duplicateMatch != null || state.qualityReport?.suspiciousFlatOrSynthetic == true
    val isRarePaint = candidate.isRareOemPaint || GameCatalog.isRareOemPaintSpec(paintColor, paintFinish)
    val estReward = GameCatalog.estimateCatchRewards(
        rarity = rarity,
        photoQualityScore = state.qualityReport?.score ?: 75,
        isNewMakeOrModel = isNewModel,
        isBountyHit = isBountyMatch,
        isGrailHit = isGrailMatch,
        isRarePaint = isRarePaint,
        streakMultiplier = 1.0,
        flagged = suspiciousOrDup
    )
    val estXp = estReward.xp
    val estCoins = estReward.coins

    val setInfo = remember(manufacturer, verifiedGarage, isNewModel) {
        val (setName, makes) = when (manufacturer) {
            in setOf("BMW", "Mercedes-Benz", "Audi", "Porsche", "Volkswagen", "Cupra") ->
                "GERMAN AUTOBAHN" to setOf("BMW", "Mercedes-Benz", "Audi", "Porsche", "Volkswagen", "Cupra")
            in setOf("Ferrari", "Lamborghini", "Maserati", "Pagani", "Alfa Romeo", "Lancia", "Fiat") ->
                "ITALIAN EXOTICS" to setOf("Ferrari", "Lamborghini", "Maserati", "Pagani", "Alfa Romeo", "Lancia", "Fiat")
            in setOf("Nissan", "Toyota", "Honda", "Subaru", "Mazda", "Mitsubishi", "Lexus", "Suzuki") ->
                "JDM LEGENDS" to setOf("Nissan", "Toyota", "Honda", "Subaru", "Mazda", "Mitsubishi", "Lexus", "Suzuki")
            in setOf("Ford", "Shelby", "Chevrolet", "Pontiac", "Dodge", "Cadillac", "Jeep") ->
                "AMERICAN MUSCLE & TRACK" to setOf("Ford", "Shelby", "Chevrolet", "Pontiac", "Dodge", "Cadillac", "Jeep")
            in setOf("McLaren", "Aston Martin", "Bentley", "Rolls-Royce", "Jaguar", "Lotus", "Land Rover", "Mini") ->
                "BRITISH HERITAGE" to setOf("McLaren", "Aston Martin", "Bentley", "Rolls-Royce", "Jaguar", "Lotus", "Land Rover", "Mini")
            else -> null to emptySet()
        }
        if (setName == null) {
            val bikeMatch = AutomotiveCatalog.entries.any {
                it.category == CatalogCategory.BIKE && it.manufacturer.equals(manufacturer, true)
            }
            if (bikeMatch) {
                val bikeEntries = AutomotiveCatalog.entries.filter { it.category == CatalogCategory.BIKE }
                val ownedCount = bikeEntries.count { entry ->
                    verifiedGarage.any {
                        it.manufacturer.equals(entry.manufacturer, true) &&
                            it.displayModelTitle().equals(entry.model, true)
                    }
                } + if (isNewModel) 1 else 0
                Triple("SUPERBIKES & CYCLING", ownedCount.coerceAtMost(bikeEntries.size), bikeEntries.size)
            } else {
                Triple<String?, Int, Int>(null, 0, 0)
            }
        } else {
            val setEntries = AutomotiveCatalog.entries.filter {
                it.category == CatalogCategory.CAR && it.manufacturer in makes
            }
            val ownedCount = setEntries.count { entry ->
                verifiedGarage.any {
                    it.manufacturer.equals(entry.manufacturer, true) &&
                        it.displayModelTitle().equals(entry.model, true)
                }
            } + if (isNewModel) 1 else 0
            Triple(setName, ownedCount.coerceAtMost(setEntries.size), setEntries.size)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BlurredPhotoBackdrop(bitmap = bmp)

        // Top-right Dismiss button across all reveal steps
        MachinedIconButton(
            onClick = onDoneReset,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("catch_close_button")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Discard catch",
                tint = PureWhite,
                modifier = Modifier.size(18.dp)
            )
        }

        when (revealStep) {
            CatchRevealStep.RARITY -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RarityRevealCard(
                        rarity = rarity,
                        revealed = rarityRevealed,
                        onTap = {
                            if (!rarityRevealed) {
                                rarityRevealed = true
                            } else {
                                revealStep = CatchRevealStep.PROGRESS
                            }
                        }
                    )
                }
            }

            CatchRevealStep.PROGRESS -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DiscoveryAndXpFlipCard(
                        rarity = rarity,
                        isNewModel = isNewModel,
                        setLabel = setInfo.first,
                        setProgress = setInfo.second,
                        setTotal = setInfo.third,
                        userLevel = userLevel,
                        userXp = userXp,
                        estimatedXpGain = estXp,
                        estimatedCoinsGain = estCoins,
                        flippedToXp = flippedToXp,
                        onFlip = { flippedToXp = !flippedToXp }
                    )
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = { revealStep = CatchRevealStep.FINAL_CARD },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhiteBright,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth()
                            .height(50.dp)
                            .tactilePress()
                            .testTag("reveal_continue_button")
                    ) {
                        Text(
                            text = "CONTINUE",
                            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            CatchRevealStep.FINAL_CARD -> {
                val subtitle = listOf(
                    trim.takeIf { it.isNotBlank() && !it.equals("Standard", true) && !displayTitle.contains(it, true) },
                    generation.takeIf { it.isNotBlank() && !it.equals("Unverified", true) && !it.equals("Equine", true) }
                ).filterNotNull().joinToString(" • ")

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 24.dp, top = 64.dp, bottom = 118.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (vehicles.size > 1) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            vehicles.forEachIndexed { idx, v ->
                                FilterChip(
                                    selected = idx == state.selectedVehicleIndex,
                                    onClick = { onSelectVehicle(idx) },
                                    label = { Text("#${idx + 1}: ${v.manufacturer} ${v.model}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accent,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }
                    }

                    if (state.duplicateMatch != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberWarning.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AmberWarning),
                            modifier = Modifier
                                .widthIn(max = 316.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = "Duplicate Alert: matches '${state.duplicateMatch.manufacturer} ${state.duplicateMatch.model}' already in Garage (0 XP).",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (state.roboflowDetectedName != null && state.roboflowConfidencePercent != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldSuccess),
                            modifier = Modifier
                                .widthIn(max = 316.dp)
                                .testTag("roboflow_confidence_badge")
                        ) {
                            Text(
                                text = "ROBOFLOW: ${state.roboflowDetectedName} • ${state.roboflowConfidencePercent}% CONFIDENCE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    CatchCollectiblePreviewCard(
                        bitmap = bmp,
                        manufacturer = manufacturer,
                        modelTitle = displayTitle,
                        subtitle = subtitle,
                        rarity = rarity,
                        qualityScore = state.qualityReport?.score ?: 85,
                        locationCity = if (includeLocation) locationCity else "",
                        badgeLabel = when {
                            isBountyMatch -> "DAILY BOUNTY 3X"
                            isGrailMatch -> "GRAIL WISHLIST"
                            isNewModel -> "NEW MODEL"
                            else -> null
                        },
                        activeCardSkin = activeCardSkin,
                        activeCardHolder = activeCardHolder,
                        paintColor = paintColor
                    )

                    if (state.errorMessage != null) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accent
                        )
                    }

                    val wasCorrected = manufacturer != candidate.manufacturer ||
                        model != candidate.model ||
                        generation != candidate.generation ||
                        yearEstimate != candidate.yearRange ||
                        trim != candidate.trim ||
                        paintColor != candidate.paintColor ||
                        paintFinish != candidate.paintFinish

                    Row(
                        modifier = Modifier
                            .widthIn(max = 316.dp)
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Circular brushed-metal [Edit] modal button
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(palette.surfaceCard, palette.surfaceElevated)))
                                .border(1.dp, palette.borderHighlight, CircleShape)
                                .tactilePress { showEditSheet = true }
                                .testTag("edit_catch_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit catch details",
                                tint = PureWhiteBright,
                                modifier = Modifier.size(MachinedIconSizes.CardAction)
                            )
                        }

                        // Primary SAVE CAR pill button
                        Button(
                            onClick = {
                                onSubmitSighting(
                                    manufacturer,
                                    model,
                                    generation,
                                    yearEstimate,
                                    trim,
                                    rarity,
                                    paintColor,
                                    paintFinish,
                                    wasCorrected,
                                    "${candidate.manufacturer} ${candidate.model} (${candidate.generation})",
                                    if (includeLocation) locationCity else "",
                                    if (includeLocation) locationCountry else "",
                                    if (includeLocation) locationLat else null,
                                    if (includeLocation) locationLon else null,
                                    shareToDiscover
                                )
                            },
                            enabled = !state.isSubmitting &&
                                !VehicleRecognitionEngine.isGenericOrBlank(manufacturer) &&
                                !VehicleRecognitionEngine.isGenericOrBlank(model),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PureWhiteBright,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .tactilePress()
                                .testTag("submit_sighting_button")
                        ) {
                            if (state.isSubmitting) {
                                CircularProgressIndicator(
                                    color = ObsidianBlack,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = "SAVE CAR",
                                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.8.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = onDoneReset,
                        modifier = Modifier.testTag("discard_catch_button")
                    ) {
                        Text(
                            text = "DISCARD THIS CATCH",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = TitaniumSilver
                        )
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EDIT & VERIFY TELEMETRY",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Default.Flag, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Report AI", color = palette.accent)
                    }
                }

                // Bounding box preview
                if (bmp != null) {
                    val imgBitmap = remember(bmp) { bmp.asImageBitmap() }
                    val aspect = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.8f, 1.8f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            bitmap = imgBitmap,
                            contentDescription = "Detected bounding box preview",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            vehicles.forEachIndexed { idx, v ->
                                val selected = idx == state.selectedVehicleIndex
                                val boxColor = if (selected) palette.accent else Color(0xFF38BDF8)
                                val left = (v.box.xmin / 1000f) * size.width
                                val top = (v.box.ymin / 1000f) * size.height
                                val right = (v.box.xmax / 1000f) * size.width
                                val bottom = (v.box.ymax / 1000f) * size.height
                                drawRect(
                                    color = boxColor,
                                    topLeft = Offset(left, top),
                                    size = Size((right - left).coerceAtLeast(16f), (bottom - top).coerceAtLeast(16f)),
                                    style = Stroke(width = if (selected) 5f else 3f)
                                )
                            }
                        }
                    }
                }

                if (candidate.badgeMismatchWarning.isNotBlank() &&
                    !candidate.badgeMismatchWarning.equals("None", true)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.accent)
                    ) {
                        Text(
                            text = "Badge vs Hardware Alert: ${candidate.badgeMismatchWarning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Manufacturer / Breed") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = generation,
                        onValueChange = { generation = it },
                        label = { Text("Generation") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = yearEstimate,
                        onValueChange = { yearEstimate = it },
                        label = { Text("Years") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }
                OutlinedTextField(
                    value = trim,
                    onValueChange = { trim = it },
                    label = { Text("Trim / Variant") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paintColor,
                        onValueChange = { paintColor = it },
                        label = { Text("OEM Paint Color") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = paintFinish,
                        onValueChange = { paintFinish = it },
                        label = { Text("Finish (PTS/Matte/Gloss)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RarityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = rarity == tier,
                            onClick = { rarity = tier },
                            label = { Text(tier.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                }

                ConfidenceMeterRow("Manufacturer Confidence", candidate.manufacturerConfidence)
                ConfidenceMeterRow("Model Confidence", candidate.modelConfidence)
                ConfidenceMeterRow("Generation Confidence", candidate.generationConfidence)
                ConfidenceMeterRow("Variant / Trim Confidence", candidate.variantConfidence)

                if (candidate.estimatedSpecs.isNotBlank()) {
                    Text("Specs: ${candidate.estimatedSpecs}", style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                }
                if (candidate.disambiguationNote.isNotBlank()) {
                    Text("Distinction: ${candidate.disambiguationNote}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                }
                if (candidate.visualEvidence.isNotEmpty()) {
                    Text("Visual Evidence:", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    candidate.visualEvidence.forEach { cue ->
                        Text("• $cue", style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                    }
                }

                // On-demand Google Search Grounding
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Online Spec Lookup", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            }
                            if (state.isResearchingOnline) {
                                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                TextButton(onClick = { onRunOnlineResearch(state.selectedVehicleIndex) }) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Verify Online", color = palette.accent)
                                }
                            }
                        }
                        if (candidate.webVerificationSummary.isNotBlank()) {
                            Text(candidate.webVerificationSummary, style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                        }
                        candidate.webSources.forEach { src ->
                            Text(
                                text = "↗ ${src.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                modifier = Modifier.clickable {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url))) }
                                }
                            )
                        }
                    }
                }

                if (candidate.alternatives.isNotEmpty()) {
                    Text("Alternatives (Tap to Apply):", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    candidate.alternatives.forEach { alt ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tactilePress { onApplyAlternative(alt) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${alt.manufacturer} ${alt.model}", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("${alt.trim} • ${alt.yearRange} — ${alt.reason}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                }
                                Text("${alt.confidence}%", style = MaterialTheme.typography.labelMedium, color = RarityLegendary)
                            }
                        }
                    }
                }

                // Location & Discover switches
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Attach Spot Location", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                                    Text(
                                        text = if (includeLocation && locationCity.isNotBlank()) "$locationCity, $locationCountry" else "Optional • Requires permission",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted
                                    )
                                }
                            }
                            Switch(
                                checked = includeLocation,
                                onCheckedChange = { checked ->
                                    if (!checked) {
                                        includeLocation = false
                                        locationCity = ""
                                        locationCountry = ""
                                        locationLat = null
                                        locationLon = null
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            includeLocation = true
                                            scope.launch {
                                                val pos = DeviceLocationHelper.resolveDevicePosition(context)
                                                if (pos != null) {
                                                    locationCity = pos.city
                                                    locationCountry = pos.country
                                                    locationLat = pos.latitude
                                                    locationLon = pos.longitude
                                                }
                                            }
                                        } else {
                                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        }
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Share to Discover Feed", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                                Text("Let other enthusiasts like & comment", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                            }
                            Switch(
                                checked = shareToDiscover,
                                onCheckedChange = { shareToDiscover = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                            )
                        }
                    }
                }

                MachinedActionButton(
                    text = "DONE",
                    onClick = { showEditSheet = false },
                    accented = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showReportDialog) {
        var expectedCar by remember { mutableStateOf("$manufacturer $model") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Report Incorrect AI Result", color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Your verified correction is logged for controlled model evaluation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumMuted
                    )
                    OutlinedTextField(
                        value = expectedCar,
                        onValueChange = { expectedCar = it },
                        label = { Text("Actual Subject") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("What did the AI miss? (taillights, trim, etc.)") },
                        minLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportIncorrectAi(
                            "${candidate.manufacturer} ${candidate.model} (${candidate.generation})",
                            expectedCar,
                            reason.ifBlank { "Incorrect AI identification" }
                        )
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Send Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }
}
