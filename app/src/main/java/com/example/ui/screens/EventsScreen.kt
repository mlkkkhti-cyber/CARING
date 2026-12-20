package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.MissionDefinition
import com.example.data.model.MissionState
import com.example.data.model.PrivateUser
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.example.core.FeaturePrefs
import com.example.core.WrappedStatsEngine
import com.example.ui.components.CaringTopBar
import com.example.ui.components.DailyBountyCard
import com.example.ui.components.LiveHuntPill
import com.example.ui.components.LocalLowEndMode
import com.example.ui.components.MachinedActionButton
import com.example.ui.components.MachinedIconBadge
import com.example.ui.components.MachinedIconSizes
import com.example.ui.components.MachinedPanel
import com.example.ui.components.SeasonPassAndMasteryDialog
import com.example.ui.components.SegmentedCapsuleTabs
import com.example.ui.components.StreakAndFreezeBanner
import com.example.ui.components.tactilePress
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState

private enum class EventsCategoryTab(val label: String) {
    DAILY_BOUNTY("DAILY & BOUNTY"),
    WEEKLY_OPS("WEEKLY OPS"),
    REWARDS_CAP("QUOTA & BONUS")
}

@Composable
fun EventsScreen(
    userState: DataUiState<PrivateUser?>,
    missionsState: DataUiState<List<MissionState>>,
    discoverState: DataUiState<List<DiscoverPost>>,
    hasUnreadNotifications: Boolean = false,
    onOpenCamera: () -> Unit,
    onOpenRivals: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onClaimMission: (MissionState) -> Unit
) {
    val palette = LocalCaringPalette.current
    val lowEndMode = LocalLowEndMode.current
    val user = (userState as? DataUiState.Success)?.data
    val missions = (missionsState as? DataUiState.Success)?.data.orEmpty()
    val weeklyCount = GameCatalog.effectiveWeeklyCaptureCount(user)
    val resetIn = GameCatalog.formatWeeklyResetCountdown()

    val dailyMissions = remember { GameCatalog.missions.filter { it.cadence == "Daily" } }
    val weeklyMissions = remember { GameCatalog.missions.filter { it.cadence == "Weekly" } }

    val featuredDaily = dailyMissions.firstOrNull()
    val featuredDailyState = featuredDaily?.let { def -> missions.firstOrNull { it.missionKey == def.key } }
    var activeTab by remember { mutableStateOf(EventsCategoryTab.DAILY_BOUNTY) }
    val context = LocalContext.current
    val featurePrefs = remember(context) { FeaturePrefs.getInstance(context) }
    val proState by featurePrefs.state.collectAsState()
    var showPassModal by remember { mutableStateOf(false) }
    val isWeekendSurge = remember { WrappedStatsEngine.isCarsAndCoffeeWeekend() }
    val hasFreeDrop = proState.hasFreeDailyDrop()
    var eventToast by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        CaringTopBar(
            title = "EVENTS",
            userInitial = user?.username ?: "C",
            hasUnreadNotifications = hasUnreadNotifications,
            onOpenMessages = onOpenMessages,
            onOpenNotifications = onOpenNotifications,
            onOpenProfile = onOpenProfile
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            SegmentedCapsuleTabs(
                options = EventsCategoryTab.entries,
                selected = activeTab,
                labelFor = { it.label },
                onSelect = { activeTab = it }
            )
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                if (lowEndMode) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { if (forward) it / 16 else -it / 16 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(160)) { if (forward) -it / 20 else it / 20 })
                }
            },
            label = "eventsCategorySwitch",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                EventsCategoryTab.DAILY_BOUNTY -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (user != null) {
                            item {
                                StreakAndFreezeBanner(
                                    spotStreak = user.spotStreak,
                                    streakFreezes = user.streakFreezes,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        // Weekend 2x XP Cars & Coffee + Live Hunt Pill + Pass Launcher (#24, #25, #26, #29, #30, #80, #93)
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiveHuntPill(
                                    label = if (isWeekendSurge) "2× XP CARS & COFFEE LIVE" else "SEASON PASS & DROPS",
                                    accent = if (isWeekendSurge) RarityLegendary else EmeraldSuccess,
                                    onClick = { showPassModal = true },
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { showPassModal = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = PureWhiteBright),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        if (hasFreeDrop) "PASS • DROP" else "PASS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        item {
                            com.example.ui.components.FloatingProToast(
                                message = eventToast,
                                onDismiss = { eventToast = null },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            val todayUtc = GameCatalog.currentUtcDayKey()
                            val bountyEntry = remember(todayUtc) { GameCatalog.dailyBountyEntry(todayUtc) }
                            DailyBountyCard(
                                bounty = bountyEntry,
                                claimedToday = user?.claimedBountyDay == todayUtc,
                                dayKey = todayUtc,
                                onHuntClick = onOpenCamera,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        if (featuredDaily != null) {
                            item {
                                val progress = featuredDailyState?.progress ?: 0L
                                val completed = featuredDailyState?.completed ?: false
                                val claimed = featuredDailyState?.claimed ?: false
                                MachinedPanel(
                                    cornerRadius = 20.dp,
                                    borderColor = if (completed && !claimed) RarityLegendary else palette.border,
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
                                            Text("TODAY", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                            Text("RESETS DAILY", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                        }
                                        HorizontalDivider(color = palette.border)
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = featuredDaily.title.uppercase(),
                                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 23.sp),
                                                color = PureWhiteBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${featuredDaily.description.uppercase()}  •  +${featuredDaily.rewardXp} XP",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TitaniumSilver
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            if (claimed) {
                                                Text("CLAIMED TODAY  ✓", style = MaterialTheme.typography.labelMedium, color = EmeraldSuccess)
                                            } else if (featuredDailyState != null && featuredDailyState.completed) {
                                                Button(
                                                    onClick = { onClaimMission(featuredDailyState) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier.tactilePress()
                                                ) {
                                                    Text("CLAIM +${featuredDaily.rewardXp} XP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                LinearProgressIndicator(
                                                    progress = { (progress.toFloat() / featuredDaily.target.toFloat()).coerceIn(0.03f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp)),
                                                    color = palette.accent,
                                                    trackColor = palette.innerTile
                                                )
                                                MachinedActionButton(
                                                    text = "GO SPOT NOW",
                                                    leadingIcon = Icons.Default.CameraAlt,
                                                    onClick = onOpenCamera,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                EventsCategoryTab.WEEKLY_OPS -> {
                    val allCheckList = dailyMissions.drop(1) + weeklyMissions
                    val completedCount = allCheckList.count { def ->
                        missions.firstOrNull { it.missionKey == def.key }?.completed == true
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            MachinedPanel(
                                cornerRadius = 20.dp,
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
                                        Text("THIS WEEK", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        Text("$completedCount/${allCheckList.size}  •  ACTIVE", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                    }
                                    HorizontalDivider(color = palette.border)
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        allCheckList.forEach { def ->
                                            MissionChecklistRow(
                                                def = def,
                                                state = missions.firstOrNull { it.missionKey == def.key },
                                                onClaim = onClaimMission
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            MachinedPanel(
                                cornerRadius = 18.dp,
                                onClick = onOpenRivals,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        MachinedIconBadge(
                                            icon = Icons.Outlined.EmojiEvents,
                                            tint = RarityLegendary,
                                            highlighted = true,
                                            size = 32.dp,
                                            iconSize = MachinedIconSizes.Toolbar
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "GLOBAL LEADERBOARD & CREW WARS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhiteBright
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Rivals", tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Small))
                                }
                            }
                        }
                    }
                }

                EventsCategoryTab.REWARDS_CAP -> {
                    val weeklyRatio = (weeklyCount.toFloat() / GameCatalog.WEEKLY_CAPTURE_LIMIT.toFloat()).coerceIn(0f, 1f)
                    val streak = user?.spotStreak ?: 0L
                    val mult = GameCatalog.streakXpMultiplier(streak)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("WEEKLY CAPTURE QUOTA", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                        Text(
                                            text = "$weeklyCount / ${GameCatalog.WEEKLY_CAPTURE_LIMIT}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) palette.accent else PureWhiteBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { weeklyRatio.coerceAtLeast(0.02f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) palette.accent else PureWhiteBright,
                                        trackColor = palette.innerTile
                                    )
                                    Text(
                                        text = "Resets Monday at 00:00 ($resetIn remaining). Live camera captures count toward weekly limits.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TitaniumMuted
                                    )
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
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        MachinedIconBadge(
                                            icon = Icons.Outlined.LocalFireDepartment,
                                            tint = palette.accent,
                                            highlighted = true,
                                            size = 32.dp,
                                            iconSize = MachinedIconSizes.Toolbar
                                        )
                                        Text("STREAK & BONUS MULTIPLIERS", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                    }
                                    Text(
                                        text = "Active Streak: ${streak}D (${mult}x XP) • Freezes ready: ${user?.streakFreezes ?: 0}/${GameCatalog.MAX_STREAK_FREEZES}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• 3D+ Streak = 1.15x XP  •  7D+ = 1.25x XP  •  14D+ = 1.50x XP\n• Daily Bounty Spot = 3x XP & 2x Coins\n• Grail Wishlist Hit = +${GameCatalog.GRAIL_BONUS_XP} XP & +${GameCatalog.GRAIL_BONUS_COINS} Coins\n• Rare OEM Paint = +${GameCatalog.RARE_PAINT_BONUS_XP} XP",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TitaniumSilver
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPassModal) {
        SeasonPassAndMasteryDialog(
            user = user,
            garage = emptyList(),
            proState = proState,
            featurePrefs = featurePrefs,
            onToast = { msg -> eventToast = msg },
            onDismiss = { showPassModal = false }
        )
    }
}

@Composable
private fun MissionChecklistRow(
    def: MissionDefinition,
    state: MissionState?,
    onClaim: (MissionState) -> Unit
) {
    val palette = LocalCaringPalette.current
    val progress = state?.progress ?: 0L
    val completed = state?.completed ?: false
    val claimed = state?.claimed ?: false
    val ratio = (progress.toFloat() / def.target.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (completed || claimed) PureWhiteBright else palette.innerTile)
                        .border(
                            width = 1.dp,
                            color = if (completed || claimed) PureWhiteBright else palette.borderHighlight,
                            shape = RoundedCornerShape(4.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (completed || claimed) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(12.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = def.title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (claimed) PureWhiteBright else TitaniumSilver
                    )
                    Text(
                        text = "${def.description} ($progress/${def.target})",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = TitaniumMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (claimed) {
                Icon(Icons.Default.Check, contentDescription = "Claimed", tint = PureWhiteBright, modifier = Modifier.size(16.dp))
            } else if (state != null && state.completed) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PureWhiteBright,
                    modifier = Modifier.tactilePress { onClaim(state) }
                ) {
                    Text(
                        text = "CLAIM",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = ObsidianBlack,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Text(
                    text = "+${def.rewardXp}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TitaniumSilver
                )
            }
        }
        LinearProgressIndicator(
            progress = { ratio.coerceAtLeast(0.02f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (completed || claimed) PureWhiteBright else palette.accent,
            trackColor = palette.innerTile
        )
    }
}
