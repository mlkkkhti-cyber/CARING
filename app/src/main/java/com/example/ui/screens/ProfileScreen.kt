package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.core.DetectorMethod
import com.example.data.model.AchievementDefinition
import com.example.data.model.GameCatalog
import com.example.data.model.LeagueTier
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.CaringCarbonBackground
import com.example.ui.components.CollectibleCarCard
import com.example.ui.components.LeagueCrestBadge
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedPanel
import com.example.ui.components.MachinedStatTile
import com.example.ui.components.ReleaseNotesSection
import com.example.ui.components.ValueGrowthChartCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonInnerTile
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.GraphiteSpecHighlight
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.GitHubUpdateUiState

enum class ProfileSectionTab(val label: String) {
    OVERVIEW("OVERVIEW"),
    LEAGUES("LEAGUES"),
    MEDALS("MEDALS"),
    SHOP("SHOP"),
    SETTINGS("ACCOUNT")
}

@Composable
fun ProfileScreen(
    userState: DataUiState<PrivateUser?>,
    garage: List<VehicleSighting>,
    leaderboard: List<PublicProfile>,
    userEmail: String?,
    lowEndMode: Boolean = false,
    detectorMethod: DetectorMethod = DetectorMethod.CROP_ENSEMBLE_38,
    githubRepo: String = "",
    githubUpdateState: GitHubUpdateUiState = GitHubUpdateUiState.Idle,
    initialSection: ProfileSectionTab = ProfileSectionTab.OVERVIEW,
    onClose: () -> Unit,
    onToggleLowEndMode: (Boolean) -> Unit = {},
    onSelectDetectorMethod: (DetectorMethod) -> Unit = {},
    onCheckGithubUpdates: (String?) -> Unit = {},
    onMarkUpdateDownloadDispatched: () -> Unit = {},
    onPurchaseOrEquipCosmetic: (String) -> Unit,
    onPurchaseStreakFreeze: () -> Unit = {},
    onUpdateSettings: (String, String, String, String, Boolean, Boolean) -> Unit,
    onSubmitAppeal: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val user = (userState as? DataUiState.Success)?.data
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAppealDialog by remember { mutableStateOf(false) }
    var showRepoConfigDialog by remember { mutableStateOf(false) }

    LaunchedEffect(githubUpdateState) {
        val ready = githubUpdateState as? GitHubUpdateUiState.Ready ?: return@LaunchedEffect
        if (ready.info.isUpdateAvailable && !ready.autoDownloadDispatched) {
            onMarkUpdateDownloadDispatched()
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(ready.info.downloadUrl))
                )
            }
        }
    }

    val garageValueUsd = remember(garage) { GameCatalog.estimateGarageValueUsd(garage) }
    val myRank = remember(leaderboard, user) {
        val sorted = leaderboard.sortedByDescending { it.xp }
        sorted.indexOfFirst { it.userId == user?.userId }.let { if (it >= 0) it + 1 else null }
    }
    val topShowcaseCars = remember(garage) {
        garage.sortedWith(
            compareByDescending<VehicleSighting> { !it.imported }
                .thenByDescending { it.favorite }
                .thenByDescending { RarityTier.fromLabel(it.rarity).sortWeight }
        ).take(3)
    }

    CaringCarbonBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Modal Header: Username + X close button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = (user?.username ?: "SPOTTER").uppercase().toCharArray().joinToString(" "),
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhiteBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (user != null) {
                            val crewPrefix = if (user.crewTag.isNotBlank()) "[${user.crewTag}]  •  " else ""
                            Text(
                                text = "$crewPrefix${user.activeTitle.uppercase()}  •  ${user.coins} COINS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonRed
                            )
                        }
                    }
                    MachinedIconButton(onClick = onClose, modifier = Modifier.testTag("profile_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Close profile", tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Section Sub-Tabs (OVERVIEW | LEAGUES | MEDALS | SHOP | ACCOUNT)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileSectionTab.entries.forEach { tab ->
                        val selected = activeSection == tab
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) Color(0xFF232730) else CarbonInnerTile,
                            border = BorderStroke(1.dp, if (selected) GraphiteSpecHighlight else GraphiteBorder),
                            modifier = Modifier.clickable { activeSection = tab }
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PureWhiteBright else TitaniumMuted,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (user != null) {
                when (activeSection) {
                    ProfileSectionTab.OVERVIEW -> {
                        // Main Profile Hero Card (Shield + LV + #GLOBAL + Stat Tiles + Edit/Share)
                        item {
                            val leagueTier = LeagueTier.fromLevel(user.level)
                            MachinedPanel(
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        LeagueCrestBadge(
                                            tier = leagueTier,
                                            size = 78.dp,
                                            modifier = Modifier.clickable { activeSection = ProfileSectionTab.LEAGUES }
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "LV ${user.level}",
                                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 27.sp),
                                                color = PureWhiteBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = PureWhiteBright
                                                ) {
                                                    Text(
                                                        text = "#${myRank ?: "—"} GLOBAL",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                        color = ObsidianBlack,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Text(
                                                    text = listOf(user.city, user.country).filter { it.isNotBlank() }.joinToString(", ").uppercase()
                                                        .ifBlank { "GLOBAL" },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TitaniumMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${user.totalSpots} VERIFIED   |   ${user.followingUids.size} FOLLOWING",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = TitaniumSilver
                                            )
                                        }
                                    }

                                    // 3 Inner Stat Tiles: CARDS / VALUE / STREAK
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MachinedStatTile("${garage.size}", "CARDS", Modifier.weight(1f))
                                        MachinedStatTile(GameCatalog.formatCompactUsd(garageValueUsd), "VALUE", Modifier.weight(1f))
                                        MachinedStatTile("${user.spotStreak.coerceAtLeast(user.dailyStreak)}D", "STREAK", Modifier.weight(1f))
                                    }

                                    // Showcase strip
                                    if (user.favoriteVehicle.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = CarbonInnerTile,
                                            border = BorderStroke(1.dp, GraphiteBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(user.favoriteVehicle, style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                                                }
                                                Text("SHOWCASE", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                            }
                                        }
                                    }

                                    // EDIT PROFILE + White SHARE buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { showEditDialog = true },
                                            border = BorderStroke(1.dp, GraphiteSpecHighlight),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text("EDIT PROFILE", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                                        }
                                        Button(
                                            onClick = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "Check out ${user.username} on CARING — Level ${user.level} (${LeagueTier.divisionLabel(user.level)}), ${garage.size} cars valued at ${GameCatalog.formatCompactUsd(garageValueUsd)}!"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Spotter Card"))
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Text("SHARE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // Garage Value Growth Chart
                        if (garage.isNotEmpty()) {
                            item {
                                ValueGrowthChartCard(
                                    garage = garage,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        // 3-Card Fanned Collector Showcase Spread (cloned from Profile screenshot!)
                        if (topShowcaseCars.isNotEmpty()) {
                            item {
                                FannedShowcaseSpread(
                                    cars = topShowcaseCars,
                                    activeCardSkin = user.activeCardSkin
                                )
                            }
                        }

                        // Quick Navigation Cards to Leagues & Medals
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MachinedPanel(
                                    cornerRadius = 18.dp,
                                    onClick = { activeSection = ProfileSectionTab.LEAGUES },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("LEAGUES", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                        Text(LeagueTier.divisionLabel(user.level).uppercase(), style = MaterialTheme.typography.titleMedium, color = LeagueTier.fromLevel(user.level).color, fontWeight = FontWeight.Bold)
                                        Text("View ladder →", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                                    }
                                }
                                MachinedPanel(
                                    cornerRadius = 18.dp,
                                    onClick = { activeSection = ProfileSectionTab.MEDALS },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("MEDAL CASE", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                        Text("${user.unlockedAchievements.size} / ${GameCatalog.achievements.size}", style = MaterialTheme.typography.titleMedium, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                        Text("Open case →", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                                    }
                                }
                            }
                        }
                    }

                    ProfileSectionTab.LEAGUES -> {
                        // Current Season & The Leagues Vertical Timeline (cloned from 01-03-53)
                        item {
                            val curTier = LeagueTier.fromLevel(user.level)
                            val nextTierIdx = (LeagueTier.entries.indexOf(curTier) + 1).coerceAtMost(LeagueTier.entries.lastIndex)
                            val nextTier = LeagueTier.entries[nextTierIdx]
                            val nextTierXp = GameCatalog.xpForLevel(nextTier.minLevel)
                            val xpToNextTier = (nextTierXp - user.xp).coerceAtLeast(0L)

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
                                    Text("CURRENT DIVISION", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = LeagueTier.divisionLabel(user.level).uppercase(),
                                            style = MaterialTheme.typography.displaySmall,
                                            color = curTier.color,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("LV ${user.level}", style = MaterialTheme.typography.titleLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                    }
                                    LinearProgressIndicator(
                                        progress = {
                                            if (curTier == nextTier) 1f
                                            else {
                                                val floorXp = GameCatalog.xpForLevel(curTier.minLevel)
                                                val span = (nextTierXp - floorXp).coerceAtLeast(1L)
                                                ((user.xp - floorXp).toFloat() / span.toFloat()).coerceIn(0.05f, 1f)
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = PureWhiteBright,
                                        trackColor = Color(0xFF232730)
                                    )
                                    Text(
                                        text = if (curTier == nextTier) "TOP DIVISION REACHED" else "${GameCatalog.formatSpacedNumber(xpToNextTier)} XP TO ${nextTier.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = "T H E   L E A G U E S",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhiteBright,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        items(LeagueTier.entries.reversed(), key = { it.label }) { tier ->
                            val isCurrent = LeagueTier.fromLevel(user.level) == tier
                            val reached = user.level >= tier.minLevel
                            val tierXp = GameCatalog.xpForLevel(tier.minLevel)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Timeline Node
                                Box(
                                    modifier = Modifier.width(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isCurrent) 12.dp else 9.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (reached) PureWhiteBright else Color(0xFF252830))
                                            .border(1.dp, if (isCurrent) CrimsonRed else GraphiteBorder, RoundedCornerShape(3.dp))
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                MachinedPanel(
                                    cornerRadius = 16.dp,
                                    borderColor = if (isCurrent) PureWhiteBright else GraphiteBorder,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            LeagueCrestBadge(tier = tier, size = 38.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(
                                                        text = tier.label.uppercase(),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (reached) PureWhiteBright else TitaniumMuted,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    if (isCurrent) {
                                                        Surface(shape = RoundedCornerShape(4.dp), color = PureWhiteBright) {
                                                            Text(
                                                                text = "YOU",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                                color = ObsidianBlack,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "UNIFORM TIER  •  MIN LV ${tier.minLevel}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = TitaniumMuted
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${GameCatalog.formatSpacedNumber(tierXp)} XP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (reached) PureWhite else TitaniumMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    ProfileSectionTab.MEDALS -> {
                        // NEXT MEDAL progress box + 3-column METALLIC MEDAL CASE (cloned from 01-03-06)
                        val lockedList = GameCatalog.achievements.filter { it.key !in user.unlockedAchievements }
                        val nextMedal = lockedList.firstOrNull()
                        item {
                            if (nextMedal != null) {
                                MachinedPanel(
                                    cornerRadius = 20.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "NEXT MEDAL",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                        )
                                        HorizontalDivider(color = GraphiteBorder)
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Whatshot, contentDescription = null, tint = PureWhiteBright, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(nextMedal.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                            }
                                            Text(nextMedal.description, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                                            Text(
                                                text = "PAYS +${nextMedal.rewardXp} XP  •  +${nextMedal.rewardCoins} COINS",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            MachinedPanel(
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("MEDAL CASE", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        Text("${user.unlockedAchievements.size}/${GameCatalog.achievements.size}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                    }
                                    HorizontalDivider(color = GraphiteBorder)
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        GameCatalog.achievements.chunked(3).forEach { rowAchs ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                rowAchs.forEach { ach ->
                                                    val unlocked = ach.key in user.unlockedAchievements
                                                    MedalTile(
                                                        achievement = ach,
                                                        unlocked = unlocked,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                repeat(3 - rowAchs.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ProfileSectionTab.SHOP -> {
                        item {
                            MachinedPanel(
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("PADDOCK COSMETIC SHOP", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                        Text("Spend Coins on Card Skins, Frames, Banners & Streak Freezes", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = CarbonInnerTile, border = BorderStroke(1.dp, GraphiteBorder)) {
                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("${user.coins}", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                                        }
                                    }
                                }
                            }
                        }

                        // Streak Freeze Consumable Item
                        item {
                            val canBuyFreeze = user.streakFreezes < GameCatalog.MAX_STREAK_FREEZES &&
                                user.coins >= GameCatalog.STREAK_FREEZE_COST_COINS
                            MachinedPanel(
                                cornerRadius = 16.dp,
                                borderColor = CyanTelemetry.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AcUnit,
                                        contentDescription = "Streak Freeze",
                                        tint = CyanTelemetry
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Streak Freeze (${user.streakFreezes}/${GameCatalog.MAX_STREAK_FREEZES})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhiteBright
                                        )
                                        Text(
                                            text = "Auto-shields your Spotter Streak if you miss 1 day.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TitaniumMuted
                                        )
                                    }
                                    Button(
                                        onClick = onPurchaseStreakFreeze,
                                        enabled = canBuyFreeze,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (user.streakFreezes >= GameCatalog.MAX_STREAK_FREEZES) CarbonElevated else PureWhiteBright,
                                            contentColor = if (user.streakFreezes >= GameCatalog.MAX_STREAK_FREEZES) PureWhite else ObsidianBlack
                                        ),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("buy_streak_freeze_button")
                                    ) {
                                        if (user.streakFreezes >= GameCatalog.MAX_STREAK_FREEZES) {
                                            Text("MAX", style = MaterialTheme.typography.labelSmall)
                                        } else {
                                            Text("${GameCatalog.STREAK_FREEZE_COST_COINS} C", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        items(GameCatalog.cosmetics, key = { it.id }) { item ->
                            val owned = item.id in user.unlockedCosmetics
                            val equipped = user.activeFrame == item.id ||
                                user.activeBackground == item.id ||
                                user.activeTitle == item.name ||
                                user.activeCardSkin == item.id
                            MachinedPanel(
                                cornerRadius = 16.dp,
                                borderColor = if (equipped) CrimsonRed else GraphiteBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (equipped) Icons.Default.CheckCircle else Icons.Default.ShoppingBag,
                                        contentDescription = null,
                                        tint = if (equipped) CrimsonRed else TitaniumSilver
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("${item.name} (${item.category})", style = MaterialTheme.typography.titleMedium, color = PureWhiteBright)
                                            if (item.limitedEdition) {
                                                Spacer(Modifier.width(6.dp))
                                                Text("LIMITED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = RarityLegendary)
                                            }
                                        }
                                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                                    }
                                    Button(
                                        onClick = { onPurchaseOrEquipCosmetic(item.id) },
                                        enabled = !equipped && (owned || user.coins >= item.costCoins),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (equipped) CarbonElevated else PureWhiteBright,
                                            contentColor = if (equipped) PureWhite else ObsidianBlack
                                        ),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        if (equipped) {
                                            Text("EQUIPPED", style = MaterialTheme.typography.labelSmall)
                                        } else if (owned) {
                                            Text("EQUIP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        } else {
                                            Text("${item.costCoins} C", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ProfileSectionTab.SETTINGS -> {
                        // AI Detector Engine Selector
                        item {
                            MachinedPanel(
                                cornerRadius = 20.dp,
                                borderColor = CrimsonRed.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("detector_method_panel")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Memory, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("AI DETECTOR ENGINE", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        }
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = CrimsonRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    HorizontalDivider(color = GraphiteBorder)
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DetectorMethod.entries.forEach { method ->
                                            val selected = detectorMethod == method
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) Color(0xFF20161B) else CarbonInnerTile,
                                                border = BorderStroke(1.dp, if (selected) CrimsonRed else GraphiteBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSelectDetectorMethod(method) }
                                                    .testTag("detector_method_${method.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = method.title,
                                                        tint = if (selected) CrimsonRed else TitaniumMuted.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = method.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (selected) PureWhiteBright else PureWhite,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = method.subtitle,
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
                        }

                        // One-Tap GitHub App Updates Card
                        item {
                            MachinedPanel(
                                cornerRadius = 20.dp,
                                borderColor = CyanTelemetry.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("github_update_panel")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("APP UPDATES", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumSilver
                                            )
                                            IconButton(
                                                onClick = { showRepoConfigDialog = true },
                                                modifier = Modifier.testTag("configure_github_repo_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Change update repository",
                                                    tint = TitaniumMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = GraphiteBorder)
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = if (githubRepo.isNotBlank()) {
                                                "Checks $githubRepo for the latest release, verifies if v${BuildConfig.VERSION_NAME} is the newest build, and opens the latest APK download automatically if an update is available."
                                            } else {
                                                "Checks GitHub for the latest release, verifies if v${BuildConfig.VERSION_NAME} is the newest build, and downloads the latest APK when an update is found."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TitaniumMuted
                                        )

                                        Button(
                                            onClick = {
                                                if (githubRepo.isNotBlank()) {
                                                    onCheckGithubUpdates(null)
                                                } else {
                                                    showRepoConfigDialog = true
                                                }
                                            },
                                            enabled = githubUpdateState !is GitHubUpdateUiState.Checking,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PureWhiteBright,
                                                contentColor = ObsidianBlack
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("check_github_updates_button")
                                        ) {
                                            if (githubUpdateState is GitHubUpdateUiState.Checking) {
                                                CircularProgressIndicator(
                                                    color = ObsidianBlack,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("CHECKING LATEST VERSION...", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            } else {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("CHECK FOR UPDATES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        when (val st = githubUpdateState) {
                                            is GitHubUpdateUiState.Error -> {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = CrimsonRed.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, CrimsonRed)
                                                ) {
                                                    Text(
                                                        text = st.message,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = PureWhite,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }
                                            }
                                            is GitHubUpdateUiState.Ready -> {
                                                val info = st.info
                                                val badgeColor = if (info.isUpdateAvailable) CrimsonRed else EmeraldSuccess
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = CarbonInnerTile,
                                                    border = BorderStroke(1.dp, badgeColor)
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
                                                            Text(
                                                                text = if (info.isUpdateAvailable) {
                                                                    "NEW VERSION FOUND: v${info.remoteVersionName}"
                                                                } else {
                                                                    "UP TO DATE (LATEST: v${info.remoteVersionName})"
                                                                },
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = badgeColor,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = info.sourceLabel,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = TitaniumMuted
                                                            )
                                                        }
                                                        if (info.releaseTitle.isNotBlank()) {
                                                            Text(info.releaseTitle, style = MaterialTheme.typography.titleSmall, color = PureWhiteBright)
                                                        }
                                                        Text(
                                                            text = info.releaseNotes,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TitaniumSilver,
                                                            maxLines = 6,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (info.isUpdateAvailable) {
                                                            Text(
                                                                text = "Latest APK download started in your browser/Download Manager — tap the downloaded file to install.",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = PureWhite
                                                            )
                                                            Button(
                                                                onClick = {
                                                                    runCatching {
                                                                        context.startActivity(
                                                                            Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl))
                                                                        )
                                                                    }
                                                                },
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = CrimsonRed,
                                                                    contentColor = PureWhiteBright
                                                                ),
                                                                shape = RoundedCornerShape(12.dp),
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(48.dp)
                                                                    .testTag("download_github_update_button")
                                                            ) {
                                                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                                Spacer(Modifier.width(8.dp))
                                                                Text(
                                                                    text = "DOWNLOAD & INSTALL (${info.assetName})",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                        if (info.htmlUrl.isNotBlank() && info.htmlUrl != info.downloadUrl) {
                                                            TextButton(
                                                                onClick = {
                                                                    runCatching {
                                                                        context.startActivity(
                                                                            Intent(Intent.ACTION_VIEW, Uri.parse(info.htmlUrl))
                                                                        )
                                                                    }
                                                                },
                                                                modifier = Modifier.align(Alignment.End)
                                                            ) {
                                                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = TitaniumSilver, modifier = Modifier.size(14.dp))
                                                                Spacer(Modifier.width(4.dp))
                                                                Text("VIEW RELEASE NOTES", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }

                        // Performance & Low-End Mode Card + Weekly Quota Card
                        item {
                            MachinedPanel(
                                cornerRadius = 20.dp,
                                borderColor = if (lowEndMode) EmeraldSuccess else GraphiteBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PERFORMANCE & GRAPHICS",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = if (lowEndMode) "LOW-END ACTIVE" else "STANDARD",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (lowEndMode) EmeraldSuccess else CrimsonRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    HorizontalDivider(color = GraphiteBorder)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(18.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Low-End Device Mode",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PureWhiteBright
                                            )
                                            Text(
                                                text = "Disables carbon dot canvas weave, multi-stop gradients, shadows, 3D card flips, and downsamples card bitmaps (RGB_565) & CameraX preview for smoother FPS and lower RAM usage.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TitaniumMuted
                                            )
                                        }
                                        Switch(
                                            checked = lowEndMode,
                                            onCheckedChange = onToggleLowEndMode,
                                            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldSuccess),
                                            modifier = Modifier.testTag("low_end_mode_switch")
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val weeklyCount = GameCatalog.effectiveWeeklyCaptureCount(user)
                            val weeklyRatio = (weeklyCount.toFloat() / GameCatalog.WEEKLY_CAPTURE_LIMIT.toFloat()).coerceIn(0f, 1f)
                            val resetIn = GameCatalog.formatWeeklyResetCountdown()
                            MachinedPanel(
                                cornerRadius = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("WEEKLY CAPTURE QUOTA", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        Text(
                                            text = "$weeklyCount / ${GameCatalog.WEEKLY_CAPTURE_LIMIT}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) CrimsonRed else PureWhiteBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { weeklyRatio.coerceAtLeast(0.02f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) CrimsonRed else PureWhiteBright,
                                        trackColor = Color(0xFF232730)
                                    )
                                    Text(
                                        text = "250 live captures max per week • Resets every Monday at 00:00 ($resetIn remaining).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TitaniumMuted
                                    )
                                }
                            }
                        }

                        // Privacy & Account Cards (cloned from 01-02-52, 01-03-10, 01-03-19)
                        item {
                            MachinedPanel(
                                cornerRadius = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "ACCOUNT & SYNC",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                    )
                                    HorizontalDivider(color = GraphiteBorder)
                                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (!userEmail.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = CarbonInnerTile,
                                                border = BorderStroke(1.dp, GraphiteBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = userEmail,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = PureWhiteBright,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)
                                                )
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("SIGN-IN METHOD", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                            Text("GOOGLE IDENTITY", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("PUBLIC PROFILE & BOARD", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                            Switch(
                                                checked = user.publicGarage,
                                                onCheckedChange = {
                                                    onUpdateSettings(user.username, user.country, user.city, user.favoriteVehicle, user.shareLocationDefault, it)
                                                },
                                                colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed)
                                            )
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("AUTO-ATTACH LOCATION", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                            Switch(
                                                checked = user.shareLocationDefault,
                                                onCheckedChange = {
                                                    onUpdateSettings(user.username, user.country, user.city, user.favoriteVehicle, it, user.publicGarage)
                                                },
                                                colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Fair-Play Shield & Appeal Card
                        item {
                            MachinedPanel(
                                cornerRadius = 20.dp,
                                borderColor = if (user.flagCount > 0) AmberWarning else GraphiteBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = if (user.flagCount == 0L) EmeraldSuccess else AmberWarning
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (user.flagCount == 0L) "Fair-Play Standing: Verified" else "Review Flags: ${user.flagCount}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PureWhiteBright
                                            )
                                            Text(
                                                text = "Perceptual dHash & rate-limit shield active.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumMuted
                                            )
                                        }
                                    }
                                    TextButton(onClick = { showAppealDialog = true }) {
                                        Icon(Icons.Default.Gavel, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("APPEAL", style = MaterialTheme.typography.labelSmall, color = CrimsonRed)
                                    }
                                }
                            }
                        }

                        // Release Notes
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                ReleaseNotesSection()
                            }
                        }

                        // Sign Out
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onSignOut,
                                    border = BorderStroke(1.dp, CrimsonRed),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = CrimsonRed)
                                    Spacer(Modifier.width(8.dp))
                                    Text("SIGN OUT", style = MaterialTheme.typography.labelMedium, color = CrimsonRed, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "CARING  v${BuildConfig.VERSION_NAME}  (BUILD ${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Profile Dialog
    if (showEditDialog && user != null) {
        var username by remember { mutableStateOf(user.username) }
        var country by remember { mutableStateOf(user.country) }
        var city by remember { mutableStateOf(user.city) }
        var favCar by remember { mutableStateOf(user.favoriteVehicle) }
        var shareLoc by remember { mutableStateOf(user.shareLocationDefault) }
        var publicGarage by remember { mutableStateOf(user.publicGarage) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = CarbonElevated,
            title = { Text("EDIT PROFILE", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("Home City") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = favCar,
                        onValueChange = { favCar = it },
                        label = { Text("Favorite Showcase Vehicle") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Default Location Sharing", color = TitaniumSilver, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = shareLoc, onCheckedChange = { shareLoc = it }, colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Public Garage & Leaderboards", color = TitaniumSilver, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = publicGarage, onCheckedChange = { publicGarage = it }, colors = SwitchDefaults.colors(checkedTrackColor = CrimsonRed))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings(username, country, city, favCar, shareLoc, publicGarage)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack)
                ) {
                    Text("SAVE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }

    // Fair-Play Appeal Dialog
    if (showAppealDialog) {
        var summary by remember { mutableStateOf("") }
        var explanation by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAppealDialog = false },
            containerColor = CarbonElevated,
            title = { Text("SUBMIT FAIR-PLAY APPEAL", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("If a legitimate sighting was flagged by duplicate or rate-limit checks, submit an appeal.", style = MaterialTheme.typography.bodyMedium, color = TitaniumMuted)
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Vehicle / Sighting Summary") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("Explanation (min 5 chars)") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitAppeal(summary, explanation)
                        showAppealDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("Submit Appeal")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppealDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }

    // One-Time Link / Change GitHub Update Repository Dialog
    if (showRepoConfigDialog) {
        var repoDraft by remember(githubRepo) { mutableStateOf(githubRepo) }
        AlertDialog(
            onDismissRequest = { showRepoConfigDialog = false },
            containerColor = CarbonElevated,
            title = { Text("UPDATE REPOSITORY", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your GitHub repository once (e.g. username/CARING). Future clicks on Check for Updates will run automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TitaniumMuted
                    )
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text("GitHub Repo (owner/CARING)") },
                        placeholder = { Text("owner/CARING") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("github_repo_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRepoConfigDialog = false
                        onCheckGithubUpdates(repoDraft)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                    modifier = Modifier.testTag("github_repo_dialog_confirm")
                ) {
                    Text("CHECK NOW", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepoConfigDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }
}

@Composable
private fun FannedShowcaseSpread(
    cars: List<VehicleSighting>,
    activeCardSkin: String = "skin_carbon"
) {
    val lowEndMode = com.example.ui.components.LocalLowEndMode.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (cars.size >= 2) {
            CollectibleCarCard(
                sighting = cars[1],
                activeCardSkin = activeCardSkin,
                onClick = {},
                modifier = Modifier
                    .width(136.dp)
                    .offset(x = (-92).dp, y = 10.dp)
                    .graphicsLayer { rotationZ = if (lowEndMode) 0f else -8f }
            )
        }
        if (cars.size >= 3) {
            CollectibleCarCard(
                sighting = cars[2],
                activeCardSkin = activeCardSkin,
                onClick = {},
                modifier = Modifier
                    .width(136.dp)
                    .offset(x = 92.dp, y = 10.dp)
                    .graphicsLayer { rotationZ = if (lowEndMode) 0f else 8f }
            )
        }
        CollectibleCarCard(
            sighting = cars.first(),
            activeCardSkin = activeCardSkin,
            onClick = {},
            modifier = Modifier
                .width(152.dp)
                .zIndex(2f)
        )
    }
}

@Composable
private fun MedalTile(
    achievement: AchievementDefinition,
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (unlocked) {
                        Brush.verticalGradient(listOf(Color(0xFFF3F4F6), Color(0xFFAEB4C0)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFF1E222A), Color(0xFF13161B)))
                    }
                )
                .border(
                    1.dp,
                    if (unlocked) PureWhiteBright else GraphiteBorder,
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Default.MilitaryTech else Icons.Default.Lock,
                contentDescription = achievement.title,
                tint = if (unlocked) ObsidianBlack else TitaniumMuted,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = achievement.title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = if (unlocked) PureWhite else TitaniumMuted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
