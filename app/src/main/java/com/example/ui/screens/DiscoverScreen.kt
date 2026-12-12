package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.catalog.CarCatalogEntry
import com.example.data.model.DiscoverPost
import com.example.data.model.PostComment
import com.example.data.model.RarityTier
import com.example.ui.components.Base64VehicleImage
import com.example.ui.components.RarityPill
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.EncyclopediaResearchState
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    discoverState: DataUiState<List<DiscoverPost>>,
    likedPostIds: Set<String>,
    researchState: EncyclopediaResearchState,
    onCheckPostLiked: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    observeComments: (String) -> Flow<List<PostComment>>,
    onAddComment: (String, String) -> Unit,
    onResearchOnline: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRarity by remember { mutableStateOf("All") }
    var selectedManufacturer by remember { mutableStateOf("All") }
    var sortTrending by remember { mutableStateOf(false) }
    var activeCommentPost by remember { mutableStateOf<DiscoverPost?>(null) }
    var activeCatalogEntry by remember { mutableStateOf<CarCatalogEntry?>(null) }

    val posts = (discoverState as? DataUiState.Success)?.data.orEmpty()
    val filteredPosts = remember(posts, searchQuery, selectedRarity, selectedManufacturer, sortTrending) {
        posts.filter { post ->
            val qOk = searchQuery.isBlank() ||
                post.manufacturer.contains(searchQuery, true) ||
                post.model.contains(searchQuery, true) ||
                post.generation.contains(searchQuery, true) ||
                post.locationCity.contains(searchQuery, true) ||
                post.locationCountry.contains(searchQuery, true)
            val rOk = selectedRarity == "All" || post.rarity.equals(selectedRarity, true)
            val mOk = selectedManufacturer == "All" || post.manufacturer.equals(selectedManufacturer, true)
            qOk && rOk && mOk
        }.let { list ->
            if (sortTrending) list.sortedByDescending { it.likesCount + (it.commentsCount * 2L) }
            else list
        }
    }

    val filteredCatalog = remember(searchQuery, selectedRarity, selectedManufacturer) {
        AutomotiveCatalog.entries.filter { entry ->
            val qOk = searchQuery.isBlank() ||
                entry.manufacturer.contains(searchQuery, true) ||
                entry.model.contains(searchQuery, true) ||
                entry.generation.contains(searchQuery, true) ||
                entry.engineSpec.contains(searchQuery, true)
            val rOk = selectedRarity == "All" || entry.rarity.label.equals(selectedRarity, true)
            val mOk = selectedManufacturer == "All" || entry.manufacturer.equals(selectedManufacturer, true)
            qOk && rOk && mOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Discover", style = MaterialTheme.typography.displaySmall, color = PureWhite)
            Text(
                text = "Community sightings & global automotive knowledge base",
                style = MaterialTheme.typography.bodyMedium,
                color = TitaniumMuted
            )
        }

        TabRow(
            selectedTabIndex = activeTab,
            containerColor = ObsidianBlack,
            contentColor = PureWhite,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                    color = CrimsonRed
                )
            }
        ) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Community Feed") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Car Encyclopedia") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            if (activeTab == 0) "Filter by make, model, city, country..."
                            else "Search 45+ cars or research any vehicle online...",
                            color = TitaniumMuted
                        )
                    },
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
                    if (activeTab == 0) {
                        FilterChip(
                            selected = sortTrending,
                            onClick = { sortTrending = !sortTrending },
                            label = { Text("Trending") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CrimsonRed,
                                selectedLabelColor = PureWhite
                            )
                        )
                    }
                    listOf("All", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare").forEach { r ->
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
                    listOf("All", "Mercedes-Benz", "BMW", "Audi", "Porsche", "Ferrari", "Lamborghini", "McLaren", "Nissan", "Toyota", "Bugatti", "Koenigsegg").forEach { m ->
                        FilterChip(
                            selected = selectedManufacturer == m,
                            onClick = { selectedManufacturer = m },
                            label = { Text(if (m == "All") "All Makes" else m) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CarbonCard,
                                selectedLabelColor = CrimsonRed
                            )
                        )
                    }
                }
            }

            if (activeTab == 0) {
                if (discoverState is DataUiState.Loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = CrimsonRed)
                        }
                    }
                } else if (filteredPosts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CarbonCard,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No Community Sightings Yet", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    text = "Capture a car and enable 'Share to Discover Feed' to showcase your spot!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TitaniumMuted
                                )
                            }
                        }
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        LaunchedEffect(post.id) { onCheckPostLiked(post.id) }
                        val isLiked = post.id in likedPostIds
                        val rarity = RarityTier.fromLabel(post.rarity)

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CarbonCard,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(post.authorUsername, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                        Text(post.authorTitle, style = MaterialTheme.typography.labelSmall, color = CrimsonRed)
                                    }
                                    RarityPill(rarity = rarity)
                                }

                                Base64VehicleImage(
                                    base64 = post.photoBase64,
                                    contentDescription = "${post.manufacturer} ${post.model}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                )

                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${post.manufacturer} ${post.model}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = "${post.generation} • ${post.yearEstimate} • ${post.trim}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TitaniumSilver
                                    )
                                    if (post.locationCity.isNotBlank() || post.locationCountry.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = listOf(post.locationCity, post.locationCountry).filter { it.isNotBlank() }.joinToString(", "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumMuted
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onToggleLike(post.id) }) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                    contentDescription = "Like sighting",
                                                    tint = if (isLiked) CrimsonRed else TitaniumSilver
                                                )
                                            }
                                            Text("${post.likesCount}", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                            Spacer(Modifier.width(12.dp))
                                            IconButton(onClick = { activeCommentPost = post }) {
                                                Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Comments", tint = TitaniumSilver)
                                            }
                                            Text("${post.commentsCount}", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        }
                                        IconButton(onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Spotted on CARING: ${post.manufacturer} ${post.model} (${post.generation}, ${post.yearEstimate}) — ${post.rarity}!"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Sighting"))
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share sighting", tint = TitaniumSilver)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Automotive Knowledge Database + Live Online AI Research
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CarbonElevated,
                        border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Live Internet Automotive Research", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                            Text(
                                text = "Need specs on a rare coachbuilt car, JDM trim, or facelift difference? Query Gemini with Google Search.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumMuted
                            )
                            Button(
                                onClick = {
                                    val q = searchQuery.ifBlank { "Porsche 911 GT3 RS 992 vs 991.2" }
                                    onResearchOnline(q)
                                },
                                enabled = !researchState.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (researchState.isLoading) {
                                    CircularProgressIndicator(color = PureWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (searchQuery.isBlank()) "Research Example: 992 GT3 RS" else "Research '$searchQuery' Online")
                                }
                            }

                            researchState.error?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodyMedium, color = CrimsonRed)
                            }
                            researchState.result?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CarbonCard,
                                    border = BorderStroke(1.dp, GraphiteBorder)
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(res.summary, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                        if (res.searchQueries.isNotEmpty()) {
                                            Text(
                                                text = "Search queries: ${res.searchQueries.joinToString(" • ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumMuted
                                            )
                                        }
                                        res.sources.forEach { src ->
                                            Text(
                                                text = "Source: ${src.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CrimsonRed,
                                                modifier = Modifier.clickable {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(filteredCatalog, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CarbonCard,
                        border = BorderStroke(1.dp, GraphiteBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeCatalogEntry = entry }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.manufacturer} ${entry.model}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                RarityPill(rarity = entry.rarity)
                            }
                            Text(
                                text = "Gen: ${entry.generation} (${entry.productionYears}) • ${entry.engineSpec}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumSilver
                            )
                            Text(
                                text = "Spotter Cues: ${entry.spotterCues}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumMuted
                            )
                        }
                    }
                }
            }
        }
    }

    activeCommentPost?.let { post ->
        val comments by observeComments(post.id).collectAsStateWithLifecycle(initialValue = emptyList())
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { activeCommentPost = null },
            containerColor = CarbonElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Comments • ${post.manufacturer} ${post.model}",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
                if (comments.isEmpty()) {
                    Text("No comments yet. Be the first to share spotter notes!", style = MaterialTheme.typography.bodyMedium, color = TitaniumMuted)
                } else {
                    comments.forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(c.authorUsername, style = MaterialTheme.typography.labelMedium, color = CrimsonRed, fontWeight = FontWeight.Bold)
                                Text(c.text, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Add a comment...", color = TitaniumMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonRed,
                            unfocusedBorderColor = GraphiteBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                onAddComment(post.id, commentText)
                                commentText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = CrimsonRed)
                    }
                }
            }
        }
    }

    activeCatalogEntry?.let { entry ->
        ModalBottomSheet(
            onDismissRequest = { activeCatalogEntry = null },
            containerColor = CarbonElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RarityPill(rarity = entry.rarity)
                Text("${entry.manufacturer} ${entry.model}", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text("Generation: ${entry.generation} (${entry.productionYears})", style = MaterialTheme.typography.titleMedium, color = CrimsonRed)
                Text("Powertrain: ${entry.engineSpec}", style = MaterialTheme.typography.bodyLarge, color = PureWhite)
                Text("Performance: ${entry.performanceSpec}", style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                Text("Trims: ${entry.trims.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                Surface(shape = RoundedCornerShape(12.dp), color = CarbonCard, border = BorderStroke(1.dp, GraphiteBorder)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Spotter Identification Cues", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Spacer(Modifier.height(4.dp))
                        Text(entry.spotterCues, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                        Spacer(Modifier.height(6.dp))
                        Text("Reference: ${entry.officialSource}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
