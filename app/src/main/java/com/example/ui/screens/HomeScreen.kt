package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ImageProcessor
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.GameCatalog
import com.example.data.model.MissionState
import com.example.data.model.PrivateUser
import com.example.data.model.RarityTier
import com.example.data.model.RecognitionStage
import com.example.data.model.VehicleSighting
import com.example.ui.components.Base64VehicleImage
import com.example.ui.components.CaringApexEmblem
import com.example.ui.components.CaringTopBar
import com.example.ui.components.CircularTickLevelGauge
import com.example.ui.components.CollectibleCarCard
import com.example.ui.components.ConfidenceMeterRow
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedPanel
import com.example.ui.components.MachinedStatTile
import com.example.ui.components.RarityPill
import com.example.ui.components.RaritySegmentMeter
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonInnerTile
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.ImportDetectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class GarageSortOption(val label: String) {
    NEWEST("Newest"),
    RARITY("Rarity"),
    AI_SCORE("AI Score")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userState: DataUiState<PrivateUser?>,
    garageState: DataUiState<List<VehicleSighting>>,
    missionsState: DataUiState<List<MissionState>>,
    importState: ImportDetectionState,
    identifyingImportedId: String?,
    onOpenCamera: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenCardex: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onImportPhotoFromGallery: (Bitmap) -> Unit,
    onDismissImportError: () -> Unit,
    onToggleFavorite: (VehicleSighting) -> Unit,
    onDeleteSighting: (String) -> Unit,
    onIdentifyImported: (VehicleSighting) -> Unit
) {
    val context = LocalContext.current
    val user = (userState as? DataUiState.Success)?.data
    val garage = (garageState as? DataUiState.Success)?.data.orEmpty()
    val missions = (missionsState as? DataUiState.Success)?.data.orEmpty()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(GarageSortOption.NEWEST) }
    var gridColumns by remember { mutableIntStateOf(3) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var activeDetail by remember { mutableStateOf<VehicleSighting?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            ImageProcessor.decodeAndOrientFromUri(context, it)?.let(onImportPhotoFromGallery)
        }
    }

    val verifiedGarage = remember(garage) { garage.filter { !it.imported } }
    val uniqueVerifiedModels = remember(verifiedGarage) {
        verifiedGarage.map { "${it.manufacturer.lowercase()}|${it.model.lowercase()}" }.distinct().size
    }
    val garageValueUsd = remember(garage) { GameCatalog.estimateGarageValueUsd(garage) }
    val duplicateCounts = remember(garage) {
        garage.groupingBy { "${it.manufacturer.lowercase()}|${it.model.lowercase()}" }.eachCount()
    }

    val filteredGarage = remember(garage, searchQuery, selectedFilter, sortOption) {
        garage.filter { item ->
            val qOk = searchQuery.isBlank() ||
                item.manufacturer.contains(searchQuery, true) ||
                item.model.contains(searchQuery, true) ||
                item.generation.contains(searchQuery, true) ||
                item.trim.contains(searchQuery, true)
            val fOk = when (selectedFilter) {
                "All" -> true
                "Verified" -> !item.imported
                "Imported" -> item.imported
                "Favorites" -> item.favorite
                else -> item.rarity.equals(selectedFilter, true)
            }
            qOk && fOk
        }.let { list ->
            when (sortOption) {
                GarageSortOption.NEWEST -> list
                GarageSortOption.RARITY -> list.sortedByDescending { RarityTier.fromLabel(it.rarity).sortWeight }
                GarageSortOption.AI_SCORE -> list.sortedByDescending { it.aiConfidenceModel }
            }
        }
    }

    // Active weekly set / mission banner data
    val weeklyMission = remember(missions) {
        missions.firstOrNull { it.missionKey == "weekly_german_trio" }
    }
    val weeklyProgress = weeklyMission?.progress ?: 0L
    val weeklyTarget = weeklyMission?.target ?: 3L
    val leftCount = (weeklyTarget - weeklyProgress).coerceAtLeast(0L)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Persistent Top Header
            item {
                CaringTopBar(
                    title = "GARAGE",
                    userInitial = user?.username ?: "C",
                    hasUnreadNotifications = true,
                    onOpenMessages = onOpenMessages,
                    onOpenNotifications = onOpenNotifications,
                    onOpenProfile = onOpenProfile
                )
            }

            // Active Set / Challenge Banner Strip (matches Revlo's top status pill)
            item {
                MachinedPanel(
                    cornerRadius = 16.dp,
                    onClick = onOpenEvents,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(CrimsonRed)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "CARDEX SET  •  ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted
                                )
                                Text(
                                    text = "AUTOBAHN PATROL  •  $leftCount LEFT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhiteBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$weeklyProgress/$weeklyTarget CAUGHT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumSilver
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open Events",
                                tint = TitaniumMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Main Hero Level & Telemetry Card
            item {
                if (user != null) {
                    val curLevelBase = GameCatalog.xpForLevel(user.level)
                    val nextLevelBase = GameCatalog.xpForLevel(user.level + 1L)
                    val span = (nextLevelBase - curLevelBase).coerceAtLeast(1L)
                    val progress = ((user.xp - curLevelBase).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                    val toNext = (nextLevelBase - user.xp).coerceAtLeast(0L)
                    val dailyClaimed = user.lastDailyClaimDay == today

                    MachinedPanel(
                        cornerRadius = 22.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Gauge + XP Counter + Action CTA
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularTickLevelGauge(
                                        level = user.level,
                                        progress = progress,
                                        size = 108.dp
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text(
                                                text = GameCatalog.formatSpacedNumber(user.xp),
                                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 27.sp),
                                                color = PureWhiteBright,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "XP",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TitaniumMuted,
                                                modifier = Modifier.padding(bottom = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "${GameCatalog.formatSpacedNumber(toNext)} TO LV ${user.level + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TitaniumMuted
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (!dailyClaimed) CrimsonRed.copy(alpha = 0.22f) else CarbonInnerTile,
                                            border = BorderStroke(
                                                1.dp,
                                                if (!dailyClaimed) CrimsonRed else GraphiteBorder
                                            ),
                                            modifier = Modifier
                                                .clickable {
                                                    if (!dailyClaimed) onClaimDailyReward() else onOpenCamera()
                                                }
                                                .testTag("home_spot_car_button")
                                        ) {
                                            Text(
                                                text = if (!dailyClaimed) "CLAIM DAILY +100 XP" else "SPOT A CAR",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PureWhiteBright,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                // 3 Inner Telemetry Tiles (VERIFIED / VALUE / STREAK)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MachinedStatTile(
                                        value = "$uniqueVerifiedModels/${AutomotiveCatalog.entries.size}",
                                        label = "VERIFIED",
                                        modifier = Modifier.weight(1f)
                                    )
                                    MachinedStatTile(
                                        value = GameCatalog.formatCompactUsd(garageValueUsd),
                                        label = "VALUE",
                                        modifier = Modifier.weight(1f)
                                    )
                                    MachinedStatTile(
                                        value = "${user.dailyStreak}D",
                                        label = if (dailyClaimed) "CATCH TODAY" else "STREAK",
                                        valueColor = if (dailyClaimed) EmeraldSuccess else PureWhiteBright,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            HorizontalDivider(color = GraphiteBorder)

                            // Signature CARING Bottom Telemetry Bar inside Hero Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF101216))
                                    .clickable(onClick = onOpenCardex)
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CaringApexEmblem(
                                        modifier = Modifier.size(15.dp),
                                        tint = PureWhite,
                                        sparkColor = CrimsonRed
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "CARDEX  •  ${user.coins} COINS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${garage.size} CARDS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open Cardex",
                                        tint = TitaniumMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (userState is DataUiState.Loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CrimsonRed)
                    }
                }
            }

            // Action Toolbar Row (Search, AI Import, Filter, Sort, Grid Toggle)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MachinedIconButton(onClick = { showSearchBar = !showSearchBar }) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search Garage",
                                    tint = if (showSearchBar) CrimsonRed else PureWhite,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            MachinedIconButton(
                                onClick = {
                                    onDismissImportError()
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("garage_upload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = "Upload photo for AI detection",
                                    tint = PureWhite,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CarbonElevated,
                                    border = BorderStroke(1.dp, if (selectedFilter != "All") CrimsonRed else GraphiteBorder),
                                    modifier = Modifier.clickable { showFilterMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = PureWhite, modifier = Modifier.size(16.dp))
                                        if (selectedFilter != "All") {
                                            Spacer(Modifier.width(4.dp))
                                            Text(selectedFilter.uppercase(), style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = showFilterMenu,
                                    onDismissRequest = { showFilterMenu = false },
                                    modifier = Modifier.background(CarbonElevated)
                                ) {
                                    listOf("All", "Verified", "Imported", "Favorites", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare").forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt, color = if (opt == selectedFilter) CrimsonRed else PureWhite) },
                                            onClick = {
                                                selectedFilter = opt
                                                showFilterMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            Box {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CarbonElevated,
                                    border = BorderStroke(1.dp, GraphiteBorder),
                                    modifier = Modifier.clickable { showSortMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Sort, contentDescription = "Sort", tint = PureWhite, modifier = Modifier.size(16.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    modifier = Modifier.background(CarbonElevated)
                                ) {
                                    GarageSortOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt.label, color = if (opt == sortOption) CrimsonRed else PureWhite) },
                                            onClick = {
                                                sortOption = opt
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            MachinedIconButton(onClick = { gridColumns = if (gridColumns == 3) 2 else 3 }) {
                                Icon(
                                    imageVector = if (gridColumns == 3) Icons.Default.ViewModule else Icons.Default.GridView,
                                    contentDescription = "Toggle grid density",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearchBar) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search make, model, chassis...", color = TitaniumMuted) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TitaniumMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CrimsonRed,
                                unfocusedBorderColor = GraphiteBorder,
                                focusedTextColor = PureWhite,
                                unfocusedTextColor = PureWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Garage Car Grid or Empty Bay
            if (filteredGarage.isEmpty()) {
                item {
                    MachinedPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_garage),
                                contentDescription = "Empty garage bay",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = if (garage.isEmpty()) "YOUR GARAGE IS EMPTY" else "NO MATCHES FOUND",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhiteBright
                            )
                            Text(
                                text = if (garage.isEmpty()) {
                                    "Tap the center Spotter button to capture a car for XP, or upload a car photo for AI verification."
                                } else {
                                    "Adjust your search or rarity filter above."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumMuted
                            )
                            if (garage.isEmpty()) {
                                Button(
                                    onClick = onOpenCamera,
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("OPEN SPOTTER CAM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                val chunked = filteredGarage.chunked(gridColumns)
                items(chunked) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { sighting ->
                            val key = "${sighting.manufacturer.lowercase()}|${sighting.model.lowercase()}"
                            CollectibleCarCard(
                                sighting = sighting,
                                duplicateCount = duplicateCounts[key] ?: 1,
                                onClick = { activeDetail = sighting },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(gridColumns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Import AI error / progress banner overlay
        if (importState.errorMessage != null && !importState.isDetecting) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CarbonElevated,
                border = BorderStroke(1.2.dp, CrimsonRed),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 104.dp)
                    .testTag("import_detection_error_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "No Car Detected — Not Added to Garage",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrimsonRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(importState.errorMessage, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    }
                    IconButton(onClick = onDismissImportError) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss upload alert", tint = TitaniumSilver)
                    }
                }
            }
        }

        if (importState.isDetecting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                MachinedPanel(
                    cornerRadius = 20.dp,
                    borderColor = CrimsonRed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = CrimsonRed, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("CARING AI Detecting Uploaded Car...", color = PureWhite, style = MaterialTheme.typography.titleMedium)
                        }
                        val currentStep = importState.currentStage?.stepNumber ?: 1
                        RecognitionStage.entries.forEach { stage ->
                            val done = stage.stepNumber < currentStep
                            val active = stage.stepNumber == currentStep
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = when {
                                        done -> EmeraldSuccess
                                        active -> CrimsonRed
                                        else -> GraphiteBorder
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${stage.stepNumber}. ${stage.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (done || active) PureWhite else TitaniumMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Vehicle Detail Modal Sheet
    val latestDetail = activeDetail?.let { cur -> garage.firstOrNull { it.id == cur.id } ?: cur }
    latestDetail?.let { item ->
        SightingDetailModalSheet(
            item = item,
            identifyingImportedId = identifyingImportedId,
            onToggleFavorite = { onToggleFavorite(item) },
            onIdentifyImported = { onIdentifyImported(item) },
            onDeleteSighting = {
                onDeleteSighting(item.id)
                activeDetail = null
            },
            onDismiss = { activeDetail = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SightingDetailModalSheet(
    item: VehicleSighting,
    identifyingImportedId: String?,
    onToggleFavorite: () -> Unit,
    onIdentifyImported: () -> Unit,
    onDeleteSighting: () -> Unit,
    onDismiss: () -> Unit
) {
    val rarity = RarityTier.fromLabel(item.rarity)
    val dateText = item.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(it)
    } ?: "Just now"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CarbonElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Base64VehicleImage(
                    base64 = item.photoBase64,
                    contentDescription = "${item.manufacturer} ${item.model}",
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.68f))
                ) {
                    Icon(
                        imageVector = if (item.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Toggle Favorite",
                        tint = if (item.favorite) CrimsonRed else PureWhite
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (item.imported) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = AmberWarning.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AmberWarning)
                        ) {
                            Text(
                                text = "IMPORTED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberWarning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        RarityPill(rarity = rarity)
                    }
                    RaritySegmentMeter(rarity = rarity)
                }

                Text(
                    text = if (item.imported) "0 XP • 0 COINS" else "+${item.xpAwarded} XP • +${item.coinsAwarded} COINS",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.imported) AmberWarning else RarityLegendary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.manufacturer.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = TitaniumMuted
                )
                Text(
                    text = if (item.imported && item.manufacturer == "Imported") "Imported Car" else item.model,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhiteBright
                )
                Text(
                    text = "Generation: ${item.generation}  |  Years: ${item.yearEstimate}  |  Trim: ${item.trim}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )
            }

            Text(
                text = if (item.imported) {
                    "Uploaded $dateText • Stored in Garage (no XP, achievements, or makes credit)"
                } else {
                    "Spotted $dateText" + if (item.locationCity.isNotBlank()) " in ${item.locationCity}, ${item.locationCountry}" else " • Private Location"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TitaniumMuted
            )

            if (item.imported) {
                val isIdentifying = identifyingImportedId == item.id
                OutlinedButton(
                    onClick = onIdentifyImported,
                    enabled = !isIdentifying,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isIdentifying) {
                        CircularProgressIndicator(color = CrimsonRed, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RE-CHECKING AI...", color = PureWhite)
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("RE-RUN AI LABEL CHECK (0 XP)", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, GraphiteBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI TELEMETRY & QUALITY", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    ConfidenceMeterRow("Model Confidence", item.aiConfidenceModel.toInt())
                    ConfidenceMeterRow("Generation Confidence", item.aiConfidenceGeneration.toInt())
                    ConfidenceMeterRow("Variant / Trim Confidence", item.aiConfidenceVariant.toInt())
                    Text(
                        text = "Photo Quality: ${item.photoQualityScore}/100  •  dHash: ${item.perceptualHash}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            }

            if (item.visualEvidence.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("FORENSIC VISUAL EVIDENCE", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        Text(item.visualEvidence, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                        if (item.researchSources.isNotBlank()) {
                            Text("Sources: ${item.researchSources}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDeleteSighting,
                    border = BorderStroke(1.dp, CrimsonRed),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = CrimsonRed)
                    Spacer(Modifier.width(6.dp))
                    Text("REMOVE", style = MaterialTheme.typography.labelSmall, color = CrimsonRed)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("CLOSE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
