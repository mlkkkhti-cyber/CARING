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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.VehicleSighting
import com.example.data.repository.CraftAction
import com.example.ui.components.CaringApexEmblem
import com.example.ui.components.CaringTopBar
import com.example.ui.components.CircularTickLevelGauge
import com.example.ui.components.CollectibleCarCard
import com.example.ui.components.CollectibleCardViewerOverlay
import com.example.ui.components.CraftingWorkshopSheet
import com.example.ui.components.LocalLowEndMode
import com.example.ui.components.MachinedActionButton
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedPanel
import com.example.ui.components.MachinedPillButton
import com.example.ui.components.MachinedStatTile
import com.example.ui.components.PhotoScanOverlay
import com.example.ui.components.StreakAndFreezeBanner
import com.example.ui.components.ValueGrowthChartCard
import com.example.ui.components.tactilePress
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.DevelopState
import com.example.ui.viewmodel.ImportDetectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class GarageSortOption(val label: String) {
    NEWEST("Newest"),
    RARITY("Rarity"),
    AI_SCORE("AI Score")
}

@Composable
fun HomeScreen(
    userState: DataUiState<PrivateUser?>,
    garageState: DataUiState<List<VehicleSighting>>,
    missionsState: DataUiState<List<MissionState>>,
    importState: ImportDetectionState,
    developState: DevelopState,
    identifyingImportedId: String?,
    activeCardHolder: String = "holder_sleeve",
    onOpenCamera: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenCardex: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCustomize: () -> Unit = {},
    onClaimDailyReward: () -> Unit,
    onImportPhotoFromGallery: (Bitmap) -> Unit,
    onDismissImportError: () -> Unit,
    onDevelopCar: (VehicleSighting) -> Unit,
    onDismissDevelopError: () -> Unit,
    onToggleFavorite: (VehicleSighting) -> Unit,
    onDeleteSighting: (String) -> Unit,
    onIdentifyImported: (VehicleSighting) -> Unit,
    onToggleGrailWishlist: (String, String) -> Unit = { _, _ -> },
    onCraftDuplicates: (List<VehicleSighting>, CraftAction) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val user = (userState as? DataUiState.Success)?.data
    val garage = (garageState as? DataUiState.Success)?.data.orEmpty()
    val missions = (missionsState as? DataUiState.Success)?.data.orEmpty()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val activeCardSkin = user?.activeCardSkin ?: "skin_carbon"
    val wishlistSet = remember(user?.wishlistModels) { user?.wishlistModels.orEmpty().toSet() }

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(GarageSortOption.NEWEST) }
    var gridColumns by remember { mutableIntStateOf(3) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCraftSheet by remember { mutableStateOf(false) }
    var showValueChart by remember { mutableStateOf(true) }
    var activeDetail by remember { mutableStateOf<VehicleSighting?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            ImageProcessor.decodeAndOrientFromUri(
                context = context,
                uri = it,
                maxDimLimit = if (lowEndMode) 1280 else 2048
            )?.let(onImportPhotoFromGallery)
        }
    }

    val verifiedGarage = remember(garage) { garage.filter { !it.imported } }
    val uniqueVerifiedModels = remember(verifiedGarage) {
        verifiedGarage.map { GameCatalog.canonicalVehicleKey(it.manufacturer, it.displayModelTitle()) }.distinct().size
    }
    val garageValueUsd = remember(garage) { GameCatalog.estimateGarageValueUsd(garage) }
    val duplicateCounts = remember(garage) {
        garage.groupingBy { GameCatalog.canonicalVehicleKey(it.manufacturer, it.displayModelTitle()) }.eachCount()
    }
    val craftableGroupsCount = remember(duplicateCounts) {
        duplicateCounts.values.count { it >= 3 }
    }

    val filteredGarage = remember(garage, searchQuery, selectedFilter, sortOption) {
        garage.filter { item ->
            val qOk = searchQuery.isBlank() ||
                item.manufacturer.contains(searchQuery, true) ||
                item.model.contains(searchQuery, true) ||
                item.generation.contains(searchQuery, true) ||
                item.trim.contains(searchQuery, true) ||
                item.paintColor.contains(searchQuery, true)
            val fOk = when (selectedFilter) {
                "All" -> true
                "Developed" -> item.studioPhotoBase64.isNotBlank()
                "Verified" -> !item.imported
                "Imported" -> item.imported
                "Favorites" -> item.favorite
                "Rare Paint" -> GameCatalog.isRareOemPaintSpec(item.paintColor, item.paintFinish)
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
                                    .background(palette.accent)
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
                                            color = if (!dailyClaimed) palette.accent.copy(alpha = 0.22f) else palette.innerTile,
                                            border = BorderStroke(
                                                1.dp,
                                                if (!dailyClaimed) palette.accent else palette.border
                                            ),
                                            modifier = Modifier
                                                .tactilePress {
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
                                        label = if (showValueChart) "VALUE ▲" else "VALUE ▼",
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { showValueChart = !showValueChart }
                                    )
                                    MachinedStatTile(
                                        value = "${user.spotStreak.coerceAtLeast(user.dailyStreak)}D",
                                        label = if (dailyClaimed) "CATCH TODAY" else "STREAK",
                                        valueColor = if (dailyClaimed) EmeraldSuccess else PureWhiteBright,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Weekly Capture Quota Bar (250/wk • Resets Monday 00:00)
                                val weeklyCount = GameCatalog.effectiveWeeklyCaptureCount(user)
                                val resetIn = GameCatalog.formatWeeklyResetCountdown()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "WEEKLY CAPTURES: $weeklyCount/${GameCatalog.WEEKLY_CAPTURE_LIMIT}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) palette.accent else TitaniumSilver
                                    )
                                    Text(
                                        text = "RESETS MON 00:00 ($resetIn)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = TitaniumMuted
                                    )
                                }
                            }

                            HorizontalDivider(color = palette.border)

                            // Signature CARING Bottom Telemetry Bar inside Hero Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.innerTile)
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
                                        sparkColor = palette.accent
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
                        CircularProgressIndicator(color = palette.accent)
                    }
                }
            }

            if (user != null) {
                item {
                    StreakAndFreezeBanner(
                        spotStreak = user.spotStreak,
                        streakFreezes = user.streakFreezes,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                if (showValueChart && garage.isNotEmpty()) {
                    item {
                        ValueGrowthChartCard(
                            garage = garage,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }

            // Action Toolbar Row (Search, AI Import, Craft, Studio, Filter, Sort, Grid Toggle) + Category Filter Pills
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
                                    tint = if (showSearchBar) palette.accent else PureWhite,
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
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (craftableGroupsCount > 0) palette.accent else palette.border),
                                modifier = Modifier
                                    .tactilePress { showCraftSheet = true }
                                    .testTag("garage_craft_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (craftableGroupsCount > 0) "CRAFT ($craftableGroupsCount)" else "CRAFT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (craftableGroupsCount > 0) palette.accent else PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            MachinedIconButton(
                                onClick = onOpenCustomize,
                                modifier = Modifier.testTag("garage_studio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Open Theme & Card Holder Studio",
                                    tint = palette.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, if (selectedFilter != "All") palette.accent else palette.border),
                                    modifier = Modifier.tactilePress { showFilterMenu = true }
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
                                    modifier = Modifier.background(palette.surfaceElevated)
                                ) {
                                    listOf("All", "Developed", "Verified", "Imported", "Favorites", "Rare Paint", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare").forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt, color = if (opt == selectedFilter) palette.accent else PureWhite) },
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
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.tactilePress { showSortMenu = true }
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
                                    modifier = Modifier.background(palette.surfaceElevated)
                                ) {
                                    GarageSortOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt.label, color = if (opt == sortOption) palette.accent else PureWhite) },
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

                    // Quick Garage Category Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Developed", "Verified", "Favorites", "Rare Paint", "Imported").forEach { cat ->
                            MachinedPillButton(
                                text = cat.uppercase(),
                                selected = selectedFilter == cat,
                                onClick = { selectedFilter = cat }
                            )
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
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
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
                                MachinedActionButton(
                                    text = "OPEN SPOTTER CAM",
                                    leadingIcon = Icons.Default.CameraAlt,
                                    onClick = onOpenCamera
                                )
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
                            val key = GameCatalog.canonicalVehicleKey(sighting.manufacturer, sighting.displayModelTitle())
                            CollectibleCarCard(
                                sighting = sighting,
                                duplicateCount = duplicateCounts[key] ?: 1,
                                activeCardSkin = activeCardSkin,
                                activeCardHolder = activeCardHolder,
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
                color = palette.surfaceElevated,
                border = BorderStroke(1.2.dp, palette.accent),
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
                            text = "Not Detected — Not Added to Garage",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accent,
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
            PhotoScanOverlay(
                bitmap = importState.pendingBitmap,
                statusLabel = "S C A N N I N G . . ."
            )
        }
    }

    // Collectible Card Fullscreen Viewer (Revlo-inspired with Develop Studio AI flow)
    val latestDetail = activeDetail?.let { cur -> garage.firstOrNull { it.id == cur.id } ?: cur }
    latestDetail?.let { item ->
        val modelKey = GameCatalog.canonicalVehicleKey(item.manufacturer, item.displayModelTitle())
        CollectibleCardViewerOverlay(
            item = item,
            userCoins = user?.coins ?: 0L,
            developState = developState,
            identifyingImportedId = identifyingImportedId,
            activeCardSkin = activeCardSkin,
            activeCardHolder = activeCardHolder,
            spotterUsername = user?.username ?: "Spotter",
            spotterLevel = user?.level ?: 1L,
            isWishlisted = modelKey in wishlistSet,
            onToggleWishlist = { onToggleGrailWishlist(item.manufacturer, item.displayModelTitle()) },
            onDevelopCar = { onDevelopCar(item) },
            onDismissDevelopError = onDismissDevelopError,
            onToggleFavorite = { onToggleFavorite(item) },
            onIdentifyImported = { onIdentifyImported(item) },
            onDeleteSighting = {
                onDeleteSighting(item.id)
                activeDetail = null
            },
            onDismiss = { activeDetail = null }
        )
    }

    if (showCraftSheet) {
        CraftingWorkshopSheet(
            garage = garage,
            onCraft = { group, action ->
                onCraftDuplicates(group, action)
                showCraftSheet = false
            },
            onDismiss = { showCraftSheet = false }
        )
    }
}
