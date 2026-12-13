package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.model.AlternativeIdentification
import com.example.data.model.RarityTier
import com.example.ui.components.ConfidenceMeterRow
import com.example.ui.components.RarityPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.CapturePipelineState
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.coroutines.resume

@Composable
fun AiVerificationContent(
    state: CapturePipelineState,
    defaultShareLocation: Boolean,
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
        userCorrected: Boolean,
        aiSuggestedName: String,
        locationCity: String,
        locationCountry: String,
        shareToDiscover: Boolean
    ) -> Unit,
    onDoneReset: () -> Unit,
    onNavigateToGarage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val analysis = state.analysis ?: return
    val vehicles = analysis.vehicles
    val candidate = vehicles.getOrNull(state.selectedVehicleIndex) ?: vehicles.first()
    val bmp = state.activeBitmap

    var editMode by remember(candidate.index, candidate.manufacturer, candidate.model) { mutableStateOf(false) }
    var manufacturer by remember(candidate.index, candidate.manufacturer) { mutableStateOf(candidate.manufacturer) }
    var model by remember(candidate.index, candidate.model) { mutableStateOf(candidate.model) }
    var generation by remember(candidate.index, candidate.generation) { mutableStateOf(candidate.generation) }
    var yearEstimate by remember(candidate.index, candidate.yearRange) { mutableStateOf(candidate.yearRange) }
    var trim by remember(candidate.index, candidate.trim) { mutableStateOf(candidate.trim) }
    var rarity by remember(candidate.index, candidate.rarity) { mutableStateOf(candidate.rarity) }

    var shareToDiscover by remember { mutableStateOf(true) }
    var includeLocation by remember { mutableStateOf(defaultShareLocation) }
    var locationCity by remember { mutableStateOf("") }
    var locationCountry by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            includeLocation = true
            scope.launch {
                val (c, co) = resolveCityCountry(context)
                locationCity = c
                locationCountry = co
            }
        } else {
            includeLocation = false
        }
    }

    val outcome = state.lastOutcome
    if (outcome != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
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
                text = if (outcome.flaggedSuspicious) "Sighting Logged (Review Flag)" else "Sighting Verified!",
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite
            )
            Text(
                text = "$manufacturer $model ($generation)",
                style = MaterialTheme.typography.titleLarge,
                color = CrimsonRed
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
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder),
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

            Button(
                onClick = {
                    onDoneReset()
                    onNavigateToGarage()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("View in Personal Garage", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onDoneReset,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Spot Another Car", color = PureWhite)
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Photo with Multi-Vehicle Detection Bounding Boxes
        if (bmp != null) {
            val imgBitmap = remember(bmp) { bmp.asImageBitmap() }
            val aspect = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.65f, 1.8f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    bitmap = imgBitmap,
                    contentDescription = "Analyzed car photograph",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    vehicles.forEachIndexed { idx, v ->
                        val selected = idx == state.selectedVehicleIndex
                        val boxColor = if (selected) CrimsonRed else Color(0xFF38BDF8)
                        val left = (v.box.xmin / 1000f) * size.width
                        val top = (v.box.ymin / 1000f) * size.height
                        val right = (v.box.xmax / 1000f) * size.width
                        val bottom = (v.box.ymax / 1000f) * size.height
                        drawRect(
                            color = boxColor,
                            topLeft = Offset(left, top),
                            size = Size((right - left).coerceAtLeast(16f), (bottom - top).coerceAtLeast(16f)),
                            style = Stroke(width = if (selected) 6f else 3f)
                        )
                    }
                }
            }
        }

        // Multi-vehicle switcher when > 1 vehicle detected
        if (vehicles.size > 1) {
            Text(
                text = "Multiple Vehicles Detected (${vehicles.size}) — Select one to verify:",
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite
            )
            Row(
                modifier = Modifier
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
                            selectedContainerColor = CrimsonRed,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }

        // Condition & Duplicate / Mismatch Alerts
        Text(
            text = "Capture Assessment: ${analysis.photoCondition}",
            style = MaterialTheme.typography.labelSmall,
            color = TitaniumMuted
        )

        if (state.duplicateMatch != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberWarning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberWarning)
            ) {
                Text(
                    text = "Duplicate Alert: Visually matches '${state.duplicateMatch.manufacturer} ${state.duplicateMatch.model}' already in your garage. Submitting will withhold XP/Coins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (candidate.badgeMismatchWarning.isNotBlank() &&
            !candidate.badgeMismatchWarning.equals("None", true)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CrimsonRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CrimsonRed)
            ) {
                Text(
                    text = "Badge vs Hardware Alert: ${candidate.badgeMismatchWarning}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Primary AI Identification Dossier Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CarbonCard,
            border = BorderStroke(1.dp, GraphiteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RarityPill(rarity = rarity)
                    Row {
                        TextButton(onClick = { editMode = !editMode }) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = TitaniumSilver, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (editMode) "Done Editing" else "Correct AI", color = TitaniumSilver)
                        }
                        TextButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (!editMode) {
                    Text(
                        text = "$manufacturer $model",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    Text(
                        text = "Generation: $generation (${candidate.faceliftStatus})  •  Est. Years: $yearEstimate",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumSilver
                    )
                    Text(
                        text = "Trim: $trim  •  Edition: ${candidate.specialEdition}  •  Body: ${candidate.bodyConfig}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumSilver
                    )
                    if (!candidate.visibleModifications.equals("Stock", true) && candidate.visibleModifications.isNotBlank()) {
                        Text(
                            text = "Visible Mods: ${candidate.visibleModifications}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RarityLegendary
                        )
                    }
                    if (candidate.estimatedSpecs.isNotBlank()) {
                        Text(
                            text = "Specs: ${candidate.estimatedSpecs}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumSilver
                        )
                    }
                    if (candidate.disambiguationNote.isNotBlank()) {
                        Text(
                            text = "Distinction: ${candidate.disambiguationNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = manufacturer,
                        onValueChange = { manufacturer = it },
                        label = { Text("Manufacturer") },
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
                        label = { Text("Trim / Performance Version") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RarityTier.entries.forEach { tier ->
                            FilterChip(
                                selected = rarity == tier,
                                onClick = { rarity = tier },
                                label = { Text(tier.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = CrimsonRed, selectedLabelColor = PureWhite)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                ConfidenceMeterRow("Manufacturer Confidence", candidate.manufacturerConfidence)
                ConfidenceMeterRow("Model Confidence", candidate.modelConfidence)
                ConfidenceMeterRow("Generation Confidence", candidate.generationConfidence)
                ConfidenceMeterRow("Variant / Trim Confidence", candidate.variantConfidence)

                if (candidate.uncertaintyNotes.isNotBlank()) {
                    Text(
                        text = "Assessment Notes: ${candidate.uncertaintyNotes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumMuted
                    )
                }
            }
        }

        // Visual Evidence
        if (candidate.visualEvidence.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Visual Evidence Observed", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    candidate.visualEvidence.forEach { cue ->
                        Text("• $cue", style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                    }
                }
            }
        }

        // Internet-Connected Research Citations (Google Search Grounding)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CarbonElevated,
            border = BorderStroke(1.dp, GraphiteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Online Spec Verification", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    }
                    if (state.isResearchingOnline) {
                        CircularProgressIndicator(color = CrimsonRed, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        TextButton(onClick = { onRunOnlineResearch(state.selectedVehicleIndex) }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Verify Online", color = CrimsonRed)
                        }
                    }
                }
                if (candidate.webVerificationSummary.isNotBlank()) {
                    Text(candidate.webVerificationSummary, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                } else {
                    Text(
                        text = "Tap 'Verify Online' to cross-reference official specs and facelift distinctions via Google Search.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumMuted
                    )
                }
                if (candidate.webSearchQueries.isNotEmpty()) {
                    Text(
                        text = "Queries: ${candidate.webSearchQueries.joinToString(" • ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
                candidate.webSources.forEach { src ->
                    Text(
                        text = "↗ ${src.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonRed,
                        modifier = Modifier.clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url))) }
                        }
                    )
                }
            }
        }

        // Alternative Identifications
        if (candidate.alternatives.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Alternative Possibilities (Tap to Select)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    candidate.alternatives.forEach { alt ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonElevated,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onApplyAlternative(alt) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${alt.manufacturer} ${alt.model} (${alt.generation})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text("${alt.trim} • ${alt.yearRange} — ${alt.reason}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                }
                                Text("${alt.confidence}%", style = MaterialTheme.typography.labelMedium, color = RarityLegendary)
                            }
                        }
                    }
                }
            }
        }

        // Location & Community Sharing Options
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CarbonCard,
            border = BorderStroke(1.dp, GraphiteBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Attach Spot Location", style = MaterialTheme.typography.titleMedium, color = PureWhite)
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
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    includeLocation = true
                                    scope.launch {
                                        val (c, co) = resolveCityCountry(context)
                                        locationCity = c
                                        locationCountry = co
                                    }
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Share to Discover Feed", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("Let other enthusiasts like & comment", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                    }
                    Switch(
                        checked = shareToDiscover,
                        onCheckedChange = { shareToDiscover = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed)
                    )
                }
            }
        }

        if (state.errorMessage != null) {
            Text(state.errorMessage, style = MaterialTheme.typography.bodyMedium, color = CrimsonRed)
        }

        val wasCorrected = manufacturer != candidate.manufacturer ||
            model != candidate.model ||
            generation != candidate.generation ||
            yearEstimate != candidate.yearRange ||
            trim != candidate.trim

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDoneReset,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.weight(0.4f).height(52.dp)
            ) {
                Text("Retake", color = PureWhite)
            }
            Button(
                onClick = {
                    onSubmitSighting(
                        manufacturer,
                        model,
                        generation,
                        yearEstimate,
                        trim,
                        rarity,
                        wasCorrected,
                        "${candidate.manufacturer} ${candidate.model} (${candidate.generation})",
                        if (includeLocation) locationCity else "",
                        if (includeLocation) locationCountry else "",
                        shareToDiscover
                    )
                },
                enabled = !state.isSubmitting &&
                    !VehicleRecognitionEngine.isGenericOrBlank(manufacturer) &&
                    !VehicleRecognitionEngine.isGenericOrBlank(model),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                modifier = Modifier
                    .weight(0.6f)
                    .height(52.dp)
                    .testTag("submit_sighting_button")
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Submit Sighting", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showReportDialog) {
        var expectedCar by remember { mutableStateOf("$manufacturer $model") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = CarbonElevated,
            title = { Text("Report Incorrect AI Result", color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Your verified correction is logged for controlled model evaluation (never blindly treated as global ground truth).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumMuted
                    )
                    OutlinedTextField(
                        value = expectedCar,
                        onValueChange = { expectedCar = it },
                        label = { Text("Actual Vehicle") },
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
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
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

@Suppress("MissingPermission")
private suspend fun resolveCityCountry(context: Context): Pair<String, String> {
    return try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val loc = client.lastLocation.await() ?: return "" to ""
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            var res = "" to ""
            val addr = suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(loc.latitude, loc.longitude, 1) { list ->
                    val first = list.firstOrNull()
                    if (cont.isActive) {
                        cont.resume(
                            (first?.locality ?: first?.subAdminArea.orEmpty()) to first?.countryName.orEmpty()
                        )
                    }
                }
            }
            res = addr
            res
        } else {
            @Suppress("DEPRECATION")
            val first = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()
            (first?.locality ?: first?.subAdminArea.orEmpty()) to first?.countryName.orEmpty()
        }
    } catch (_: Exception) {
        "" to ""
    }
}
