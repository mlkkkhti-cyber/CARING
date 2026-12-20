package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Crew
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.LeagueTier
import com.example.data.model.PostComment
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.Base64VehicleImage
import com.example.ui.components.CaringTopBar
import com.example.ui.components.LeagueCrestBadge
import com.example.ui.components.MachinedActionButton
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedIconSizes
import com.example.ui.components.MachinedPanel
import com.example.ui.components.MachinedPillButton
import com.example.ui.components.MachinedToolbarButton
import com.example.ui.components.RaritySegmentMeter
import com.example.ui.components.SegmentedCapsuleTabs
import com.example.ui.components.SpotterMapSection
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
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.EncyclopediaResearchState
import kotlinx.coroutines.flow.Flow

private enum class RivalsTab(val label: String) {
    FEED("FEED"),
    BOARD("BOARD"),
    MAP("MAP"),
    CREWS("CREWS")
}

private enum class BoardScope(val label: String) {
    ALL_TIME("ALL-TIME"),
    SEASON("RARE+")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RivalsScreen(
    currentUser: PrivateUser?,
    discoverState: DataUiState<List<DiscoverPost>>,
    leaderboardState: DataUiState<List<PublicProfile>>,
    garage: List<VehicleSighting> = emptyList(),
    crewsState: DataUiState<List<Crew>> = DataUiState.Loading,
    likedPostIds: Set<String>,
    researchState: EncyclopediaResearchState,
    hasUnreadNotifications: Boolean = false,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLeagues: () -> Unit,
    onCheckPostLiked: (String) -> Unit,
    onToggleLike: (String) -> Unit,
    observeComments: (String) -> Flow<List<PostComment>>,
    onAddComment: (String, String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onResearchOnline: (String) -> Unit,
    onCreateCrew: (String, String) -> Unit = { _, _ -> },
    onJoinCrew: (Crew) -> Unit = {},
    onLeaveCrew: (Crew) -> Unit = {},
    onOpenCamera: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalCaringPalette.current
    var activeTab by remember { mutableStateOf(RivalsTab.FEED) }
    var boardScope by remember { mutableStateOf(BoardScope.ALL_TIME) }
    var regionFilter by remember { mutableStateOf("Global") }
    var showRegionMenu by remember { mutableStateOf(false) }
    var showEncyclopediaModal by remember { mutableStateOf(false) }
    var showCreateCrewDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchField by remember { mutableStateOf(false) }
    var activeCommentPost by remember { mutableStateOf<DiscoverPost?>(null) }
    val rivalsContext = androidx.compose.ui.platform.LocalContext.current
    val rivalsPrefs = remember(rivalsContext) { com.example.core.FeaturePrefs.getInstance(rivalsContext) }
    val rivalsProState by rivalsPrefs.state.collectAsState()
    val dataSaverActive = remember(rivalsContext, rivalsProState.wifiOnlyHd, rivalsProState.autoLowRamScale) {
        rivalsProState.wifiOnlyHd && !com.example.core.TrustAndSafetyEngine.isOnWifi(rivalsContext)
    }
    var showHeatmapDialog by remember { mutableStateOf(false) }

    val posts = (discoverState as? DataUiState.Success)?.data.orEmpty()
    val profiles = (leaderboardState as? DataUiState.Success)?.data.orEmpty()
    val crews = (crewsState as? DataUiState.Success)?.data.orEmpty()
    val districtPair = remember(currentUser, posts) {
        com.example.core.WrappedStatsEngine.districtLeaderName(currentUser, posts)
    }

    val filteredPosts = remember(posts, regionFilter, currentUser) {
        when (regionFilter) {
            "Country" -> {
                val c = currentUser?.country.orEmpty()
                if (c.isBlank()) posts else posts.filter { it.locationCountry.equals(c, true) }
            }
            "City" -> {
                val city = currentUser?.city.orEmpty()
                if (city.isBlank()) posts else posts.filter { it.locationCity.equals(city, true) }
            }
            "Friends" -> {
                val following = currentUser?.followingUids.orEmpty().toSet()
                posts.filter { it.authorId == currentUser?.userId || it.authorId in following }
            }
            else -> posts
        }
    }

    val filteredBoard = remember(profiles, regionFilter, boardScope, searchQuery, currentUser) {
        val scoped = when (regionFilter) {
            "Country" -> {
                val c = currentUser?.country.orEmpty()
                if (c.isBlank()) profiles else profiles.filter { it.country.equals(c, true) }
            }
            "City" -> {
                val city = currentUser?.city.orEmpty()
                if (city.isBlank()) profiles else profiles.filter { it.city.equals(city, true) }
            }
            "Friends" -> {
                val following = currentUser?.followingUids.orEmpty().toSet()
                profiles.filter { it.userId == currentUser?.userId || it.userId in following }
            }
            else -> profiles
        }.filter {
            searchQuery.isBlank() || it.username.contains(searchQuery, true) || it.city.contains(searchQuery, true)
        }
        when (boardScope) {
            BoardScope.ALL_TIME -> scoped.sortedByDescending { it.xp }
            BoardScope.SEASON -> scoped.sortedByDescending { (it.rareSpots * 350L) + (it.legendarySpots * 850L) + it.xp }
        }
    }

    val allTimeRank = remember(profiles, currentUser) {
        val sorted = profiles.sortedByDescending { it.xp }
        sorted.indexOfFirst { it.userId == currentUser?.userId }.let { if (it >= 0) it + 1 else null }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CaringTopBar(
                title = "RIVALS",
                userInitial = currentUser?.username ?: "C",
                hasUnreadNotifications = hasUnreadNotifications,
                onOpenMessages = onOpenMessages,
                onOpenNotifications = onOpenNotifications,
                onOpenProfile = onOpenProfile
            )
        }

        // Segmented Bar (FEED | BOARD | CREWS) + Encyclopedia + Region Picker
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SegmentedCapsuleTabs(
                    options = RivalsTab.entries,
                    selected = activeTab,
                    labelFor = { it.label },
                    onSelect = { activeTab = it }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        MachinedToolbarButton(
                            onClick = { showRegionMenu = true },
                            highlighted = regionFilter != "Global",
                            leadingIcon = Icons.Outlined.Public,
                            trailingIcon = Icons.Default.KeyboardArrowDown
                        )
                        DropdownMenu(
                            expanded = showRegionMenu,
                            onDismissRequest = { showRegionMenu = false },
                            modifier = Modifier.background(palette.surfaceElevated)
                        ) {
                            listOf("Global", "Country", "City", "Friends").forEach { scopeOpt ->
                                DropdownMenuItem(
                                    text = { Text(scopeOpt, color = if (scopeOpt == regionFilter) palette.accent else PureWhite) },
                                    onClick = {
                                        regionFilter = scopeOpt
                                        showRegionMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            RivalsTab.FEED -> {
                // Quick Feed Scope Toggle (Global / Following) + Data Saver pill
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MachinedPillButton(
                            text = "GLOBAL",
                            selected = regionFilter == "Global",
                            onClick = { regionFilter = "Global" }
                        )
                        MachinedPillButton(
                            text = "FOLLOWING",
                            selected = regionFilter == "Friends",
                            onClick = { regionFilter = "Friends" }
                        )
                        if (dataSaverActive) {
                            Spacer(Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    "DATA SAVER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // King of the District + Heatmap Launcher
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.example.ui.components.LiveHuntPill(
                            label = "KING OF ${districtPair.first.uppercase()}: ${districtPair.second}",
                            accent = RarityLegendary,
                            onClick = { showHeatmapDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.6f)),
                            modifier = Modifier.tactilePress { showHeatmapDialog = true }
                        ) {
                            Text("HEATMAP", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                }

                // Spot of the Day Hero Banner (now interactive!)
                val todayKey = com.example.data.model.GameCatalog.currentUtcDayKey()
                val sotdPost = posts.firstOrNull { rivalsProState.spotOfTheDayDayKey == todayKey && it.id == rivalsProState.spotOfTheDayPostId }
                    ?: posts.maxByOrNull { it.likesCount }
                if (sotdPost != null) {
                    val isVotedHero = rivalsProState.spotOfTheDayDayKey == todayKey && rivalsProState.spotOfTheDayPostId == sotdPost.id
                    item {
                        MachinedPanel(
                            cornerRadius = 16.dp,
                            borderColor = RarityLegendary.copy(alpha = if (isVotedHero) 0.95f else 0.55f),
                            onClick = { rivalsPrefs.voteSpotOfDay(sotdPost.id) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SPOT OF THE DAY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = RarityLegendary, fontWeight = FontWeight.Black)
                                    Text("${sotdPost.manufacturer} ${sotdPost.model} • ${sotdPost.authorUsername}", style = MaterialTheme.typography.bodySmall, color = PureWhiteBright, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    if (isVotedHero) "VOTED ★" else "TAP TO VOTE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVotedHero) RarityLegendary else CyanTelemetry,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (discoverState is DataUiState.Loading) {
                    items(2) {
                        com.example.ui.components.SkeletonShimmerCard(
                            height = 280.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else if (filteredPosts.isEmpty()) {
                    item {
                        MachinedPanel(
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("NO DEVELOPED CARS FEATURED YET", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                Text(
                                    text = "Develop a car into a Studio Hero Card inside your Garage to showcase it here. Only developed cars appear in the feed to keep it fast and lag-free.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TitaniumMuted
                                )
                                MachinedActionButton(
                                    text = "SPOT NOW",
                                    onClick = onOpenCamera
                                )
                            }
                        }
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                        LaunchedEffect(post.id) { onCheckPostLiked(post.id) }
                        val isLiked = post.id in likedPostIds
                        val rarity = RarityTier.fromLabel(post.rarity)

                        // Full-width framed collectible post matching Revlo Feed screenshot
                        MachinedPanel(
                            cornerRadius = 20.dp,
                            borderColor = rarity.color.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Author & Flame/Comment Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.authorUsername.uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhiteBright,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val locText = listOf(post.locationCity, post.locationCountry)
                                            .filter { it.isNotBlank() }
                                            .joinToString(", ")
                                            .uppercase()
                                        Text(
                                            text = locText.ifBlank { post.authorTitle.uppercase() },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = TitaniumMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        // Tactile Fire Reaction Button
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isLiked) palette.accent.copy(alpha = 0.22f) else palette.innerTile,
                                            border = BorderStroke(1.dp, if (isLiked) palette.accent else palette.border),
                                            modifier = Modifier.tactilePress { onToggleLike(post.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isLiked) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                                                    contentDescription = "Fire reaction",
                                                    tint = if (isLiked) palette.accent else TitaniumSilver,
                                                    modifier = Modifier.size(MachinedIconSizes.Small)
                                                )
                                                if (post.likesCount > 0L) {
                                                    Spacer(Modifier.width(5.dp))
                                                    Text(
                                                        text = "${post.likesCount}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = PureWhite
                                                    )
                                                }
                                            }
                                        }
                                        // Tactile Comment Button
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.innerTile,
                                            border = BorderStroke(1.dp, palette.border),
                                            modifier = Modifier.tactilePress { activeCommentPost = post }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                                    contentDescription = "Comments",
                                                    tint = TitaniumSilver,
                                                    modifier = Modifier.size(MachinedIconSizes.Small)
                                                )
                                                if (post.commentsCount > 0L) {
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("${post.commentsCount}", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Full-bleed car frame
                                Base64VehicleImage(
                                    base64 = post.photoBase64,
                                    contentDescription = "${post.manufacturer} ${post.model}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                )

                                // Rarity + Twin Spot Badge + 7-Segment LED Strip
                                val isTwinSpot = remember(post.manufacturer, post.model, garage) {
                                    com.example.core.WrappedStatsEngine.hasTwinSpotInGarage(post, garage)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rarity.color.copy(alpha = 0.14f))
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = rarity.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rarity.color,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (isTwinSpot) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = CyanTelemetry.copy(alpha = 0.2f),
                                                border = BorderStroke(0.8.dp, CyanTelemetry.copy(alpha = 0.7f))
                                            ) {
                                                Text(
                                                    "TWIN SPOT",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                    color = CyanTelemetry,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    RaritySegmentMeter(rarity = rarity)
                                }

                                HorizontalDivider(color = rarity.color.copy(alpha = 0.3f))

                                // Make & Model Card Footer
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.manufacturer.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TitaniumMuted
                                        )
                                        Text(
                                            text = post.model,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = PureWhiteBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (post.generation.isNotBlank() || post.trim.isNotBlank()) {
                                            Text(
                                                text = listOf(post.generation, post.trim, post.yearEstimate).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumSilver
                                            )
                                        }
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

                                // Reaction Stickers (#43) + Spot of the Day Vote (#44)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    com.example.ui.components.ReactionStickerBar(
                                        selectedEmoji = rivalsProState.reactions[post.id],
                                        onSelectEmoji = { emoji -> rivalsPrefs.toggleReaction(post.id, emoji) }
                                    )
                                    val votedToday = rivalsProState.spotOfTheDayPostId == post.id &&
                                        rivalsProState.spotOfTheDayDayKey == com.example.data.model.GameCatalog.currentUtcDayKey()
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (votedToday) RarityLegendary.copy(alpha = 0.22f) else palette.innerTile,
                                        border = BorderStroke(1.dp, if (votedToday) RarityLegendary else palette.border),
                                        modifier = Modifier.fillMaxWidth().tactilePress { rivalsPrefs.voteSpotOfDay(post.id) }
                                    ) {
                                        Text(
                                            text = if (votedToday) "★ VOTED SPOT OF THE DAY" else "☆ VOTE FOR SPOT OF THE DAY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (votedToday) RarityLegendary else TitaniumSilver,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            RivalsTab.BOARD -> {
                // Dual Rank Summary Card (ALL-TIME | LEAGUE)
                item {
                    val myLevel = currentUser?.level ?: 1L
                    val myTier = LeagueTier.fromLevel(myLevel)
                    MachinedPanel(
                        cornerRadius = 20.dp,
                        onClick = onOpenLeagues,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("ALL-TIME", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                Text(
                                    text = "#${allTimeRank ?: "—"}",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = PureWhiteBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "OF ${profiles.size}  •  ${GameCatalog.formatSpacedNumber(currentUser?.xp ?: 0L)} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted
                                )
                            }
                            VerticalDivider(
                                modifier = Modifier
                                    .height(64.dp)
                                    .padding(horizontal = 12.dp),
                                color = palette.border
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("LEAGUE", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(13.dp))
                                }
                                Text(
                                    text = LeagueTier.divisionLabel(myLevel).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = myTier.color,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "LV $myLevel  •  ${currentUser?.rareSpots ?: 0} RARE+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted
                                )
                            }
                        }
                    }
                }

                // Scope Switcher + Search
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
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                SegmentedCapsuleTabs(
                                    options = BoardScope.entries,
                                    selected = boardScope,
                                    labelFor = { it.label },
                                    onSelect = { boardScope = it }
                                )
                                Text(
                                    text = regionFilter.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted
                                )
                            }
                            MachinedIconButton(onClick = { showSearchField = !showSearchField }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search Leaderboard",
                                    tint = if (showSearchField) palette.accent else PureWhite,
                                    modifier = Modifier.size(MachinedIconSizes.Toolbar)
                                )
                            }
                        }

                        if (showSearchField) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search spotter or city...", color = TitaniumMuted) },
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

                if (leaderboardState is DataUiState.Loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accent)
                        }
                    }
                } else {
                    itemsIndexed(filteredBoard, key = { _, p -> p.userId }) { idx, profile ->
                        val rank = idx + 1
                        val isMe = profile.userId == currentUser?.userId
                        val isFollowing = profile.userId in currentUser?.followingUids.orEmpty()
                        val tier = LeagueTier.fromLevel(profile.level)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isMe) palette.surfaceElevated else Color.Transparent)
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$rank",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (rank <= 3) PureWhiteBright else TitaniumMuted,
                                modifier = Modifier.width(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    val crewPrefix = if (profile.crewTag.isNotBlank()) "[${profile.crewTag}] " else ""
                                    Text(
                                        text = crewPrefix + profile.username + if (isMe) " (YOU)" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhiteBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (rank <= 3) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = "Podium Rank",
                                            tint = if (rank == 1) RarityLegendary else TitaniumSilver,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (profile.rareSpots >= 3) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Verified Collector",
                                            tint = Color(0xFF93C5FD),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = listOf(profile.city, profile.country).filter { it.isNotBlank() }.joinToString(", ").uppercase()
                                        .ifBlank { profile.activeTitle.uppercase() },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = TitaniumMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LeagueCrestBadge(tier = tier, size = 30.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = GameCatalog.formatSpacedNumber(profile.xp),
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold
                            )
                            if (!isMe) {
                                IconButton(
                                    onClick = { onToggleFollow(profile.userId) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isFollowing) Icons.Outlined.PersonRemove else Icons.Outlined.PersonAdd,
                                        contentDescription = if (isFollowing) "Unfollow" else "Follow",
                                        tint = if (isFollowing) palette.accent else TitaniumMuted,
                                        modifier = Modifier.size(MachinedIconSizes.Toolbar)
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(10.dp))
                            }
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.45f), modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }

            RivalsTab.MAP -> {
                item {
                    SpotterMapSection(
                        garage = garage,
                        discoverPosts = posts,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            RivalsTab.CREWS -> {
                item {
                    val myCrew = remember(crews, currentUser) {
                        val cid = currentUser?.crewId
                        val uid = currentUser?.userId
                        crews.firstOrNull {
                            (!cid.isNullOrBlank() && it.crewId == cid) ||
                                (uid != null && uid in it.memberUids)
                        }
                    }
                    MachinedPanel(
                        cornerRadius = 20.dp,
                        borderColor = if (myCrew != null) CyanTelemetry.copy(alpha = 0.65f) else palette.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (myCrew != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(20.dp))
                                        Text("[${myCrew.tag}] ${myCrew.name.uppercase()}", style = MaterialTheme.typography.titleMedium, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = palette.innerTile) {
                                        Text(
                                            text = "${myCrew.memberUids.size}/${GameCatalog.MAX_CREW_MEMBERS} MEMBERS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyanTelemetry,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "WEEKLY VALUE: ${GameCatalog.formatCompactUsd(myCrew.weeklyValueUsd)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldSuccess
                                    )
                                    Text(
                                        text = "${myCrew.weeklySpots} SPOTS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhiteBright
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onLeaveCrew(myCrew) },
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.8f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().tactilePress()
                                ) {
                                    Text("LEAVE CREW", style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("CREW WARS", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                        Text(
                                            text = "Form or join a 10-spotter club to combine weekly \$ Value.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TitaniumMuted
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { showCreateCrewDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.tactilePress()
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("FOUND A CREW", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    val sortedCrews = remember(crews) {
                        crews.sortedByDescending { it.weeklyValueUsd }
                    }
                    MachinedPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("WEEKLY CREW WARS", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                            if (crewsState is DataUiState.Loading) {
                                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(22.dp))
                                }
                            } else if (sortedCrews.isEmpty()) {
                                Text(
                                    text = "No crews founded yet. Be the first to found a club!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TitaniumMuted
                                )
                            } else {
                                sortedCrews.forEachIndexed { idx, crew ->
                                    val isInCrew = currentUser?.crewId == crew.crewId || currentUser?.userId in crew.memberUids
                                    val canJoin = currentUser?.crewId.isNullOrBlank() && crew.memberUids.size < GameCatalog.MAX_CREW_MEMBERS
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.innerTile,
                                        border = BorderStroke(1.dp, if (isInCrew) CyanTelemetry else palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#${idx + 1}  [${crew.tag}] ${crew.name}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = PureWhiteBright,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${crew.memberUids.size}/${GameCatalog.MAX_CREW_MEMBERS} members • ${crew.weeklySpots} spots • ${GameCatalog.formatCompactUsd(crew.weeklyValueUsd)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSuccess
                                                )
                                            }
                                            if (canJoin) {
                                                Button(
                                                    onClick = { onJoinCrew(crew) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.height(34.dp).tactilePress()
                                                ) {
                                                    Text("JOIN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                            } else if (isInCrew) {
                                                Text("YOUR CREW", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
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
                            Text("REGIONAL PADDOCK DIVISIONS", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                            Text(
                                text = "Compare verified spots within your Country or City division and follow top spotters.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        regionFilter = "Country"
                                        activeTab = RivalsTab.BOARD
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).tactilePress()
                                ) {
                                    Text("COUNTRY BOARD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        regionFilter = "Friends"
                                        activeTab = RivalsTab.BOARD
                                    },
                                    border = BorderStroke(1.dp, palette.borderHighlight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).tactilePress()
                                ) {
                                    Text("FOLLOWING", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                                }
                            }
                        }
                    }
                }

                item {
                    MachinedPanel(
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if ((currentUser?.flagCount ?: 0L) == 0L) EmeraldSuccess else AmberWarning,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if ((currentUser?.flagCount ?: 0L) == 0L) "FAIR-PLAY SHIELD: VERIFIED" else "REVIEW FLAGS: ${currentUser?.flagCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhiteBright
                                )
                                Text(
                                    text = "Camera sightings earn full division XP; gallery uploads stay unranked in your private garage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TitaniumMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCrewDialog) {
        var crewName by remember { mutableStateOf("") }
        var crewTag by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCrewDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("Found a Spotter Crew", color = PureWhiteBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Crews hold up to 10 spotters and pool weekly Garage \$ Value on Crew Wars.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TitaniumSilver
                    )
                    OutlinedTextField(
                        value = crewName,
                        onValueChange = { if (it.length <= 28) crewName = it },
                        label = { Text("Crew Name (e.g. Apex Midnight)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = crewTag,
                        onValueChange = { crewTag = it.filter { ch -> ch.isLetterOrDigit() }.uppercase().take(5) },
                        label = { Text("Tag (2-5 chars, e.g. APEX)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCrew(crewName, crewTag)
                        showCreateCrewDialog = false
                    },
                    enabled = crewName.trim().length >= 3 && crewTag.trim().length in 2..5,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Create Crew")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCrewDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }

    // Comments Sheet
    activeCommentPost?.let { post ->
        val comments by observeComments(post.id).collectAsStateWithLifecycle(initialValue = emptyList())
        var commentText by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { activeCommentPost = null },
            containerColor = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("COMMENTS  •  ${post.manufacturer.uppercase()} ${post.model.uppercase()}", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                if (comments.isEmpty()) {
                    Text("No comments yet. Share spotter notes below!", style = MaterialTheme.typography.bodyMedium, color = TitaniumMuted)
                } else {
                    comments.forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(c.authorUsername.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(c.text, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Add a comment...", color = TitaniumMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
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
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment", tint = palette.accent)
                    }
                }
            }
        }
    }


    if (showHeatmapDialog) {
        com.example.ui.components.PassportAndDistrictDialog(
            user = currentUser,
            garage = emptyList(),
            districtPair = districtPair,
            onDismiss = { showHeatmapDialog = false }
        )
    }
}
