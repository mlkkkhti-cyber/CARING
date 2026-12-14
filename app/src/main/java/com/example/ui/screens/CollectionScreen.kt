package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.catalog.CarCatalogEntry
import com.example.data.catalog.CatalogCategory
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.CaringTopBar
import com.example.ui.components.CollectibleCarCard
import com.example.ui.components.CollectibleCardViewerOverlay
import com.example.ui.components.GhostCarCard
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedIconSizes
import com.example.ui.components.MachinedPanel
import com.example.ui.components.MachinedToolbarButton
import com.example.ui.components.RarityPill
import com.example.ui.components.RaritySegmentMeter
import com.example.ui.components.SegmentedCapsuleTabs
import com.example.ui.components.tactilePress
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.DevelopState
import com.example.ui.viewmodel.EncyclopediaResearchState

private enum class CardexMode(val label: String) {
    SETS("SETS"),
    MAKES("MAKES"),
    WISHLIST("WISHLIST"),
    ALL("ALL")
}

private data class CuratedCarSet(
    val title: String,
    val predicate: (CarCatalogEntry) -> Boolean
)

private val CURATED_SETS = listOf(
    CuratedCarSet("GERMAN AUTOBAHN") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("BMW", "Mercedes-Benz", "Audi", "Porsche", "Volkswagen", "Cupra")
    },
    CuratedCarSet("ITALIAN EXOTICS") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("Ferrari", "Lamborghini", "Maserati", "Pagani", "Alfa Romeo", "Lancia", "Fiat")
    },
    CuratedCarSet("JDM LEGENDS") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("Nissan", "Toyota", "Honda", "Subaru", "Mazda", "Mitsubishi", "Lexus", "Suzuki")
    },
    CuratedCarSet("AMERICAN MUSCLE & TRACK") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("Ford", "Shelby", "Chevrolet", "Pontiac", "Dodge", "Cadillac", "Jeep")
    },
    CuratedCarSet("BRITISH HERITAGE") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("McLaren", "Aston Martin", "Bentley", "Rolls-Royce", "Jaguar", "Lotus", "Land Rover", "Mini")
    },
    CuratedCarSet("FRENCH & NORDIC") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("Bugatti", "Koenigsegg", "Renault", "Peugeot", "Alpine", "Volvo", "Polestar", "Rimac")
    },
    CuratedCarSet("90S GOLDEN ERA") {
        it.category == CatalogCategory.CAR && (
            "199" in it.productionYears ||
                listOf("R32", "R33", "R34", "E36", "E39", "FD3S", "A80", "NA1", "W201", "F40", "F50", "XJ220", "964")
                    .any { code -> it.generation.contains(code, ignoreCase = true) }
            )
    },
    CuratedCarSet("ELECTRIC & HYBRID APEX") {
        it.category == CatalogCategory.CAR && (
            it.manufacturer in setOf("Tesla", "Rivian", "Lucid", "Rimac", "Polestar", "BYD", "Xiaomi") ||
                it.engineSpec.contains("EV", ignoreCase = true) ||
                it.engineSpec.contains("Hybrid", ignoreCase = true) ||
                it.engineSpec.contains("PHEV", ignoreCase = true)
            )
    },
    CuratedCarSet("KOREAN & NEXT-GEN") {
        it.category == CatalogCategory.CAR &&
            it.manufacturer in setOf("Hyundai", "Genesis", "Kia", "BYD", "Xiaomi")
    },
    CuratedCarSet("OFF-ROAD & RALLY") {
        it.category == CatalogCategory.CAR && listOf(
            "4x4", "Dakar", "Raptor", "Defender", "Wrangler", "G-Class", "G 63", "STI",
            "Evolution", "Delta", "Stratos", "Quattro", "037", "Cosworth", "Bronco", "LM002"
        ).any { kw -> it.model.contains(kw, ignoreCase = true) || it.trims.any { t -> t.contains(kw, true) } }
    },
    CuratedCarSet("SUPERBIKES & CYCLING") {
        it.category == CatalogCategory.BIKE
    },
    CuratedCarSet("HYPERCAR APEX") {
        it.rarity == RarityTier.ULTRA_RARE || it.rarity == RarityTier.MYTHIC
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    garageState: DataUiState<List<VehicleSighting>>,
    userInitial: String = "C",
    userCoins: Long = 0L,
    wishlistModels: List<String> = emptyList(),
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve",
    spotterUsername: String = "Spotter",
    spotterLevel: Long = 1L,
    developState: DevelopState = DevelopState(),
    identifyingImportedId: String? = null,
    researchState: EncyclopediaResearchState = EncyclopediaResearchState(),
    hasUnreadNotifications: Boolean = false,
    onOpenCamera: () -> Unit,
    onOpenMessages: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onDevelopCar: (VehicleSighting) -> Unit = {},
    onDismissDevelopError: () -> Unit = {},
    onToggleFavorite: (VehicleSighting) -> Unit,
    onDeleteSighting: (String) -> Unit,
    onIdentifyImported: (VehicleSighting) -> Unit = {},
    onResearchOnline: (String) -> Unit = {},
    onToggleGrailWishlist: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val palette = LocalCaringPalette.current
    val garage = (garageState as? DataUiState.Success)?.data.orEmpty()
    val verifiedGarage = remember(garage) { garage.filter { !it.imported } }
    val importedCount = remember(garage) { garage.count { it.imported } }
    val wishlistSet = remember(wishlistModels) { wishlistModels.toSet() }

    var mode by remember { mutableStateOf(CardexMode.SETS) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRarity by remember { mutableStateOf("All") }
    var showFilterMenu by remember { mutableStateOf(false) }
    var sortOwnedFirst by remember { mutableStateOf(true) }
    var showRaritySheet by remember { mutableStateOf(false) }

    var activeDetail by remember { mutableStateOf<VehicleSighting?>(null) }
    var activeGhostCatalog by remember { mutableStateOf<CarCatalogEntry?>(null) }

    // Precompute catalog ID -> verified sightings map cleanly inside remember for O(1) lookups during scroll
    val matchedByCatalogId = remember(verifiedGarage) {
        fun canonicalModelKey(raw: String): String =
            raw.replace(Regex("\\s*\\([^)]*\\)"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .lowercase()

        val byExactKey = mutableMapOf<String, MutableList<VehicleSighting>>()
        verifiedGarage.forEach { s ->
            val makeKey = s.manufacturer.trim().lowercase()
            val titleKey = canonicalModelKey(s.displayModelTitle())
            if (titleKey.isNotEmpty()) {
                byExactKey.getOrPut("$makeKey|$titleKey") { mutableListOf() }.add(s)
            }
            val rawModelKey = canonicalModelKey(s.model)
            if (rawModelKey.isNotEmpty() && rawModelKey != titleKey) {
                byExactKey.getOrPut("$makeKey|$rawModelKey") { mutableListOf() }.add(s)
            }
        }
        AutomotiveCatalog.entries.associate { entry ->
            val key = "${entry.manufacturer.trim().lowercase()}|${canonicalModelKey(entry.model)}"
            entry.id to byExactKey[key].orEmpty()
        }
    }

    fun findMatchFor(entry: CarCatalogEntry): List<VehicleSighting> =
        matchedByCatalogId[entry.id].orEmpty()

    val collectedCatalogCount = remember(matchedByCatalogId) {
        matchedByCatalogId.values.count { it.isNotEmpty() }
    }
    val collectedMakesCount = remember(verifiedGarage) {
        verifiedGarage.map { it.manufacturer.lowercase() }.distinct().size
    }
    val filteredCatalog = remember(searchQuery, selectedRarity) {
        AutomotiveCatalog.entries.filter { entry ->
            val qOk = searchQuery.isBlank() ||
                entry.manufacturer.contains(searchQuery, true) ||
                entry.model.contains(searchQuery, true) ||
                entry.generation.contains(searchQuery, true) ||
                entry.engineSpec.contains(searchQuery, true)
            val rOk = selectedRarity == "All" || entry.rarity.label.equals(selectedRarity, true)
            qOk && rOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CaringTopBar(
                title = "CARDEX",
                userInitial = userInitial,
                hasUnreadNotifications = hasUnreadNotifications,
                onOpenMessages = onOpenMessages,
                onOpenNotifications = onOpenNotifications,
                onOpenProfile = onOpenProfile
            )
        }

        // Segmented Toggle (SETS | MAKES | ALL)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                SegmentedCapsuleTabs(
                    options = CardexMode.entries,
                    selected = mode,
                    labelFor = { it.label },
                    onSelect = { mode = it }
                )
            }
        }

        // Cardex Completion Summary Card
        item {
            val totalTarget = when (mode) {
                CardexMode.SETS -> CURATED_SETS.size
                CardexMode.MAKES -> AutomotiveCatalog.allManufacturers.size
                CardexMode.WISHLIST -> GameCatalog.MAX_GRAIL_WISHLIST
                CardexMode.ALL -> AutomotiveCatalog.entries.size
            }
            val currentVal = when (mode) {
                CardexMode.SETS -> CURATED_SETS.count { set ->
                    val items = AutomotiveCatalog.entries.filter(set.predicate)
                    items.isNotEmpty() && items.all { findMatchFor(it).isNotEmpty() }
                }
                CardexMode.MAKES -> collectedMakesCount
                CardexMode.WISHLIST -> wishlistModels.size
                CardexMode.ALL -> collectedCatalogCount
            }
            val unitLabel = when (mode) {
                CardexMode.SETS -> "SETS"
                CardexMode.MAKES -> "MAKES"
                CardexMode.WISHLIST -> "GRAILS"
                CardexMode.ALL -> "MODELS"
            }
            val ratio = if (totalTarget > 0) (currentVal.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f) else 0f

            MachinedPanel(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$currentVal",
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp),
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "/$totalTarget  $unitLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = TitaniumMuted,
                                modifier = Modifier.padding(start = 6.dp, bottom = 3.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showRaritySheet = true }
                        ) {
                            Text("RARITY", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Rarity tiers", tint = TitaniumMuted, modifier = Modifier.size(13.dp))
                        }
                    }

                    LinearProgressIndicator(
                        progress = { ratio.coerceAtLeast(0.03f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PureWhiteBright,
                        trackColor = Color(0xFF232730)
                    )

                    Text(
                        text = "$collectedCatalogCount CATALOG HIT(S)  •  ${verifiedGarage.size} CAUGHT  •  $importedCount IMPORTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            }
        }

        // Grail Car Wishlist Strip (max 5 targets, +150 XP / +75 C when spotted)
        item {
            val wishlistEntries = remember(wishlistModels) {
                wishlistModels.mapNotNull { key ->
                    AutomotiveCatalog.entries.firstOrNull { entry ->
                        GameCatalog.canonicalVehicleKey(entry.manufacturer, entry.model) == key
                    }
                }
            }
            MachinedPanel(
                cornerRadius = 18.dp,
                borderColor = if (wishlistModels.isNotEmpty()) palette.accent.copy(alpha = 0.5f) else palette.border,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            Text("GRAIL WISHLIST", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                        }
                        Text(
                            text = "${wishlistModels.size}/${GameCatalog.MAX_GRAIL_WISHLIST}  •  +${GameCatalog.GRAIL_BONUS_XP} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver
                        )
                    }
                    if (wishlistEntries.isEmpty() && wishlistModels.isEmpty()) {
                        Text(
                            text = "Tap any uncollected Ghost Card below to pin up to 5 Grail cars for +150 XP & +75 Coins when spotted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumMuted
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            wishlistModels.forEach { rawKey ->
                                val entry = wishlistEntries.firstOrNull {
                                    GameCatalog.canonicalVehicleKey(it.manufacturer, it.model) == rawKey
                                }
                                val displayLabel = entry?.let { "${it.manufacturer} ${it.model}" }
                                    ?: rawKey.replace("|", " ").uppercase()
                                val makeArg = entry?.manufacturer ?: rawKey.substringBefore("|")
                                val modelArg = entry?.model ?: rawKey.substringAfter("|", rawKey)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.surfaceCard,
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                                    modifier = Modifier.tactilePress {
                                        if (entry != null) activeGhostCatalog = entry
                                        else onToggleGrailWishlist(makeArg, modelArg)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(displayLabel, style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                                        Box(
                                            modifier = Modifier
                                                .clip(androidx.compose.foundation.shape.CircleShape)
                                                .clickable { onToggleGrailWishlist(makeArg, modelArg) }
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove from wishlist",
                                                tint = palette.accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search, Filter & Sort Controls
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
                    MachinedIconButton(onClick = { showSearch = !showSearch }) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search Cardex",
                            tint = if (showSearch) palette.accent else PureWhite,
                            modifier = Modifier.size(MachinedIconSizes.Toolbar)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            if (selectedRarity != "All") {
                                MachinedToolbarButton(
                                    onClick = { showFilterMenu = true },
                                    highlighted = true,
                                    leadingIcon = Icons.Outlined.FilterList,
                                    label = selectedRarity.uppercase()
                                )
                            } else {
                                MachinedIconButton(onClick = { showFilterMenu = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.FilterList,
                                        contentDescription = "Rarity filter",
                                        tint = PureWhite,
                                        modifier = Modifier.size(MachinedIconSizes.Toolbar)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showFilterMenu,
                                onDismissRequest = { showFilterMenu = false },
                                modifier = Modifier.background(palette.surfaceElevated)
                            ) {
                                listOf("All", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare").forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r, color = if (r == selectedRarity) palette.accent else PureWhite) },
                                        onClick = {
                                            selectedRarity = r
                                            showFilterMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        MachinedIconButton(onClick = { sortOwnedFirst = !sortOwnedFirst }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = "Toggle collected first",
                                tint = if (sortOwnedFirst) palette.accent else PureWhite,
                                modifier = Modifier.size(MachinedIconSizes.Toolbar)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search catalog model, make, or generation...", color = TitaniumMuted) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Toolbar)) },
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

        // Main Mode Content
        when (mode) {
            CardexMode.SETS -> {
                items(CURATED_SETS, key = { it.title }) { set ->
                    val setEntries = filteredCatalog.filter(set.predicate)
                    if (setEntries.isNotEmpty()) {
                        val ownedEntries = setEntries.filter { findMatchFor(it).isNotEmpty() }
                        val orderedEntries = if (sortOwnedFirst) {
                            ownedEntries + setEntries.filter { findMatchFor(it).isEmpty() }
                        } else {
                            setEntries
                        }
                        CardexGroupSection(
                            title = set.title,
                            ownedCount = ownedEntries.size,
                            totalCount = setEntries.size,
                            entries = orderedEntries,
                            activeCardSkin = activeCardSkin,
                            activeCardHolder = activeCardHolder,
                            matchFinder = ::findMatchFor,
                            onOwnedClick = { activeDetail = it },
                            onGhostClick = { activeGhostCatalog = it }
                        )
                    }
                }
            }

            CardexMode.MAKES -> {
                val groupedMakes = filteredCatalog.groupBy { it.manufacturer }.toList()
                items(groupedMakes, key = { it.first }) { (make, entries) ->
                    val ownedEntries = entries.filter { findMatchFor(it).isNotEmpty() }
                    val orderedEntries = if (sortOwnedFirst) {
                        ownedEntries + entries.filter { findMatchFor(it).isEmpty() }
                    } else {
                        entries
                    }
                    CardexGroupSection(
                        title = make.uppercase(),
                        ownedCount = ownedEntries.size,
                        totalCount = entries.size,
                        entries = orderedEntries,
                        activeCardSkin = activeCardSkin,
                        activeCardHolder = activeCardHolder,
                        matchFinder = ::findMatchFor,
                        onOwnedClick = { activeDetail = it },
                        onGhostClick = { activeGhostCatalog = it }
                    )
                }
            }

            CardexMode.WISHLIST -> {
                val pinnedEntries = filteredCatalog.filter { entry ->
                    GameCatalog.canonicalVehicleKey(entry.manufacturer, entry.model) in wishlistSet
                }
                if (pinnedEntries.isEmpty()) {
                    item {
                        MachinedPanel(
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("NO GRAIL TARGETS PINNED", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                Text(
                                    text = "Browse Sets, Makes, or All Models and tap any uncollected Ghost Card to pin up to 5 Grail Targets (+150 XP / +75 C when caught).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TitaniumMuted
                                )
                            }
                        }
                    }
                } else {
                    val rows = pinnedEntries.chunked(3)
                    items(rows) { rowEntries ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowEntries.forEach { entry ->
                                val matches = findMatchFor(entry)
                                if (matches.isNotEmpty()) {
                                    CollectibleCarCard(
                                        sighting = matches.first(),
                                        duplicateCount = matches.size,
                                        activeCardSkin = activeCardSkin,
                                        activeCardHolder = activeCardHolder,
                                        onClick = { activeDetail = matches.first() },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    GhostCarCard(
                                        manufacturer = entry.manufacturer,
                                        model = entry.model,
                                        rarity = entry.rarity,
                                        category = entry.category,
                                        onClick = { activeGhostCatalog = entry },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            repeat(3 - rowEntries.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            CardexMode.ALL -> {
                val orderedAll = if (sortOwnedFirst) {
                    filteredCatalog.sortedByDescending { findMatchFor(it).isNotEmpty() }
                } else {
                    filteredCatalog
                }
                val rows = orderedAll.chunked(3)
                items(rows) { rowEntries ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowEntries.forEach { entry ->
                            val matches = findMatchFor(entry)
                            if (matches.isNotEmpty()) {
                                CollectibleCarCard(
                                    sighting = matches.first(),
                                    duplicateCount = matches.size,
                                    activeCardSkin = activeCardSkin,
                                    activeCardHolder = activeCardHolder,
                                    onClick = { activeDetail = matches.first() },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                GhostCarCard(
                                    manufacturer = entry.manufacturer,
                                    model = entry.model,
                                    rarity = entry.rarity,
                                    category = entry.category,
                                    onClick = { activeGhostCatalog = entry },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        repeat(3 - rowEntries.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Owned Vehicle Fullscreen Collectible Card Viewer
    val latestDetail = activeDetail?.let { cur -> garage.firstOrNull { it.id == cur.id } ?: cur }
    latestDetail?.let { item ->
        val modelKey = GameCatalog.canonicalVehicleKey(item.manufacturer, item.displayModelTitle())
        CollectibleCardViewerOverlay(
            item = item,
            userCoins = userCoins,
            developState = developState,
            identifyingImportedId = identifyingImportedId,
            activeCardSkin = activeCardSkin,
            activeCardHolder = activeCardHolder,
            spotterUsername = spotterUsername,
            spotterLevel = spotterLevel,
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

    // Ghost / Uncollected Catalog Vehicle Encyclopedia & Online Spec Research Modal
    activeGhostCatalog?.let { entry ->
        ModalBottomSheet(
            onDismissRequest = { activeGhostCatalog = null },
            containerColor = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RarityPill(rarity = entry.rarity)
                    RaritySegmentMeter(rarity = entry.rarity)
                }
                Text(entry.manufacturer.uppercase(), style = MaterialTheme.typography.labelMedium, color = TitaniumMuted)
                Text(entry.model, style = MaterialTheme.typography.headlineMedium, color = PureWhiteBright)
                Text(
                    text = "Generation: ${entry.generation} (${entry.productionYears})  •  ${entry.engineSpec}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )
                Text("Performance: ${entry.performanceSpec}", style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                Text("Key Trims: ${entry.trims.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)

                MachinedPanel(cornerRadius = 14.dp) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SPOTTER IDENTIFICATION CUES", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        Text(entry.spotterCues, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                    }
                }

                // Online Spec Research Integration (scoped strictly to the currently selected vehicle query)
                val targetQuery = "${entry.manufacturer} ${entry.model} ${entry.generation}"
                val isCurrentResearch = researchState.query == targetQuery
                val isLoadingThis = isCurrentResearch && researchState.isLoading
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("LIVE WEB RESEARCH", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                            }
                            OutlinedButton(
                                onClick = { onResearchOnline(targetQuery) },
                                enabled = !researchState.isLoading,
                                border = BorderStroke(1.dp, palette.border)
                            ) {
                                if (isLoadingThis) {
                                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("FETCH", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                }
                            }
                        }
                        if (isCurrentResearch) {
                            researchState.error?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = palette.accent)
                            }
                            researchState.result?.let { res ->
                                Text(res.summary, style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                                res.sources.take(3).forEach { src ->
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
                    }
                }

                val isGhostWishlisted = GameCatalog.canonicalVehicleKey(entry.manufacturer, entry.model) in wishlistSet
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleGrailWishlist(entry.manufacturer, entry.model) },
                        border = BorderStroke(1.dp, if (isGhostWishlisted) palette.accent else palette.border),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.height(50.dp).tactilePress()
                    ) {
                        Icon(
                            imageVector = if (isGhostWishlisted) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Pin to Grail Wishlist",
                            tint = if (isGhostWishlisted) palette.accent else PureWhite,
                            modifier = Modifier.size(MachinedIconSizes.Toolbar)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGhostWishlisted) "GRAIL PINNED" else "PIN GRAIL",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isGhostWishlisted) palette.accent else PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            activeGhostCatalog = null
                            onOpenCamera()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .tactilePress()
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (entry.category == CatalogCategory.BIKE) "SPOT THIS BIKE" else "SPOT THIS CAR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Rarity Breakdown Modal
    if (showRaritySheet) {
        ModalBottomSheet(
            onDismissRequest = { showRaritySheet = false },
            containerColor = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("RARITY TIER MATRIX", style = MaterialTheme.typography.headlineSmall, color = PureWhiteBright)
                RarityTier.entries.forEach { tier ->
                    val ownedInTier = verifiedGarage.count { RarityTier.fromLabel(it.rarity) == tier }
                    val catalogInTier = AutomotiveCatalog.entries.count { it.rarity == tier }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tier.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = tier.color, fontWeight = FontWeight.Bold)
                                Text("${tier.baseXp} Base XP  •  ${GameCatalog.formatCompactUsd(tier.estimatedValueUsd)} Est.", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RaritySegmentMeter(rarity = tier)
                                Text("$ownedInTier / $catalogInTier", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CardexGroupSection(
    title: String,
    ownedCount: Int,
    totalCount: Int,
    entries: List<CarCatalogEntry>,
    activeCardSkin: String,
    activeCardHolder: String,
    matchFinder: (CarCatalogEntry) -> List<VehicleSighting>,
    onOwnedClick: (VehicleSighting) -> Unit,
    onGhostClick: (CarCatalogEntry) -> Unit
) {
    val palette = LocalCaringPalette.current
    val ratio = if (totalCount > 0) (ownedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.toCharArray().joinToString(" "),
                style = MaterialTheme.typography.labelLarge,
                color = PureWhiteBright
            )
            Text(
                text = "$ownedCount / $totalCount  →",
                style = MaterialTheme.typography.labelSmall,
                color = TitaniumMuted
            )
        }
        LinearProgressIndicator(
            progress = { ratio.coerceAtLeast(0.02f) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (ownedCount == totalCount && totalCount > 0) palette.accent else PureWhite,
            trackColor = palette.innerTile
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                val matches = matchFinder(entry)
                if (matches.isNotEmpty()) {
                    CollectibleCarCard(
                        sighting = matches.first(),
                        duplicateCount = matches.size,
                        activeCardSkin = activeCardSkin,
                        activeCardHolder = activeCardHolder,
                        onClick = { onOwnedClick(matches.first()) },
                        modifier = Modifier.width(124.dp)
                    )
                } else {
                    GhostCarCard(
                        manufacturer = entry.manufacturer,
                        model = entry.model,
                        rarity = entry.rarity,
                        category = entry.category,
                        onClick = { onGhostClick(entry) },
                        modifier = Modifier.width(124.dp)
                    )
                }
            }
        }
    }
}
