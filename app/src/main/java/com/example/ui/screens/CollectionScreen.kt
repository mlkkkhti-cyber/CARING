package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.Base64VehicleImage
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
import com.example.ui.viewmodel.DataUiState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    garageState: DataUiState<List<VehicleSighting>>,
    identifyingImportedId: String? = null,
    onOpenCamera: () -> Unit,
    onToggleFavorite: (VehicleSighting) -> Unit,
    onDeleteSighting: (String) -> Unit,
    onIdentifyImported: (VehicleSighting) -> Unit = {}
) {
    val garage = (garageState as? DataUiState.Success)?.data.orEmpty()
    var searchQuery by remember { mutableStateOf("") }
    var selectedRarity by remember { mutableStateOf<String>("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var activeDetail by remember { mutableStateOf<VehicleSighting?>(null) }

    val verifiedGarage = remember(garage) { garage.filter { !it.imported } }
    val uniqueMakes = remember(verifiedGarage) { verifiedGarage.map { it.manufacturer.lowercase() }.distinct().size }
    val rareCount = remember(verifiedGarage) { verifiedGarage.count { RarityTier.fromLabel(it.rarity).isRareOrAbove } }
    val legendaryCount = remember(verifiedGarage) { verifiedGarage.count { RarityTier.fromLabel(it.rarity).isLegendaryOrAbove } }
    val completionPct = remember(verifiedGarage) {
        val uniqueCatalogHits = verifiedGarage.map { "${it.manufacturer} ${it.model}".lowercase() }.distinct().size
        ((uniqueCatalogHits.toFloat() / AutomotiveCatalog.entries.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
    }

    val filtered = remember(garage, searchQuery, selectedRarity, favoritesOnly) {
        garage.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.manufacturer.contains(searchQuery, true) ||
                item.model.contains(searchQuery, true) ||
                item.generation.contains(searchQuery, true) ||
                item.trim.contains(searchQuery, true) ||
                (item.imported && "imported".contains(searchQuery, true))
            val matchesRarity = when (selectedRarity) {
                "All" -> true
                "Imported" -> item.imported
                else -> !item.imported && item.rarity.equals(selectedRarity, true)
            }
            val matchesFav = !favoritesOnly || item.favorite
            matchesQuery && matchesRarity && matchesFav
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Personal Garage",
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite
            )
            Text(
                text = "Verified sightings, chassis codes & rarity stats",
                style = MaterialTheme.typography.bodyMedium,
                color = TitaniumMuted
            )
        }

        // Collection Stats Grid (verified camera spots only)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatTile("Spotted", "${verifiedGarage.size}", Modifier.weight(1f))
                StatTile("Makes", "$uniqueMakes", Modifier.weight(1f))
                StatTile("Rare+", "$rareCount", Modifier.weight(1f))
                StatTile("Legend+", "$legendaryCount", Modifier.weight(1f))
                StatTile("Dex %", "$completionPct%", Modifier.weight(1f))
            }
        }

        // Search & Filter Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search make, model, chassis (e.g. C218, GT3)", color = TitaniumMuted) },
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
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favorites") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonRed,
                        selectedLabelColor = PureWhite
                    )
                )
                listOf("All", "Imported", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare").forEach { r ->
                    FilterChip(
                        selected = selectedRarity == r,
                        onClick = { selectedRarity = r },
                        label = { Text(r) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonRed,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_garage),
                            contentDescription = "Empty collector bay",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Text(
                            text = if (garage.isEmpty()) "No Vehicles Collected Yet" else "No Matches Found",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                        Text(
                            text = if (garage.isEmpty())
                                "Launch the AI Spotter camera to identify your first car and earn XP."
                            else "Adjust your search or rarity filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TitaniumMuted
                        )
                        if (garage.isEmpty()) {
                            Button(
                                onClick = onOpenCamera,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Spot First Car")
                            }
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { sighting ->
                val rarity = RarityTier.fromLabel(sighting.rarity)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeDetail = sighting }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Base64VehicleImage(
                            base64 = sighting.photoBase64,
                            contentDescription = "${sighting.manufacturer} ${sighting.model}",
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (sighting.imported) {
                                    ImportedBadge()
                                } else {
                                    RarityPill(rarity = rarity)
                                }
                                if (sighting.userCorrected) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Human Verified",
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (sighting.imported && sighting.manufacturer == "Imported") {
                                    "Imported Car"
                                } else {
                                    "${sighting.manufacturer} ${sighting.model}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (sighting.imported) {
                                    "Imported • 0 XP • No achievements or makes"
                                } else {
                                    "${sighting.generation} • ${sighting.trim}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (sighting.imported) "Gallery Upload" else sighting.yearEstimate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted
                                )
                                if (!sighting.imported && sighting.locationCity.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(12.dp))
                                        Text(
                                            text = sighting.locationCity,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TitaniumMuted
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(onClick = { onToggleFavorite(sighting) }) {
                            Icon(
                                imageVector = if (sighting.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Toggle Favorite",
                                tint = if (sighting.favorite) CrimsonRed else TitaniumMuted
                            )
                        }
                    }
                }
            }
        }
    }

    val latestDetail = activeDetail?.let { current ->
        garage.firstOrNull { it.id == current.id } ?: current
    }
    latestDetail?.let { item ->
        val dateText = item.createdAt?.toDate()?.let {
            SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(it)
        } ?: "Just now"
        ModalBottomSheet(
            onDismissRequest = { activeDetail = null },
            containerColor = CarbonElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Base64VehicleImage(
                    base64 = item.photoBase64,
                    contentDescription = "${item.manufacturer} ${item.model}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.imported) {
                        ImportedBadge()
                        Text(
                            text = "0 XP • 0 Coins • No Makes",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberWarning
                        )
                    } else {
                        RarityPill(rarity = RarityTier.fromLabel(item.rarity))
                        Text(
                            text = "+${item.xpAwarded} XP  •  +${item.coinsAwarded} Coins",
                            style = MaterialTheme.typography.labelMedium,
                            color = RarityLegendary
                        )
                    }
                }
                Text(
                    text = if (item.imported && item.manufacturer == "Imported") "Imported Car" else "${item.manufacturer} ${item.model}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
                Text(
                    text = if (item.imported) {
                        "Uploaded from device gallery • Stored in Garage only (no achievements, XP, or leaderboard credit)."
                    } else {
                        "Generation: ${item.generation}  |  Years: ${item.yearEstimate}  |  Trim: ${item.trim}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )
                Text(
                    text = if (item.imported) {
                        "Imported: $dateText"
                    } else {
                        "Spotted: $dateText" +
                            if (item.locationCity.isNotBlank()) " in ${item.locationCity}, ${item.locationCountry}" else " (Location private)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = TitaniumMuted
                )

                if (item.imported) {
                    val isIdentifying = identifyingImportedId == item.id
                    OutlinedButton(
                        onClick = { onIdentifyImported(item) },
                        enabled = !isIdentifying,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isIdentifying) {
                            CircularProgressIndicator(color = CrimsonRed, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Identifying label...", color = PureWhite)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            val label = if (item.manufacturer.equals("Imported", ignoreCase = true)) {
                                "Identify Car Label with AI (0 XP)"
                            } else {
                                "Re-run AI Label Check (0 XP)"
                            }
                            Text(label, color = PureWhite)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("AI Calibration & Photo Quality", style = MaterialTheme.typography.titleMedium, color = PureWhite)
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
                        shape = RoundedCornerShape(12.dp),
                        color = CarbonCard,
                        border = BorderStroke(1.dp, GraphiteBorder)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Forensic Visual Evidence", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(item.visualEvidence, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                            if (item.researchSources.isNotBlank()) {
                                Text("Sources: ${item.researchSources}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDeleteSighting(item.id)
                            activeDetail = null
                        },
                        border = BorderStroke(1.dp, CrimsonRed),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = CrimsonRed)
                        Spacer(Modifier.width(6.dp))
                        Text("Remove", color = CrimsonRed)
                    }
                    Button(
                        onClick = { activeDetail = null },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportedBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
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
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CarbonCard,
        border = BorderStroke(1.dp, GraphiteBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
        }
    }
}
