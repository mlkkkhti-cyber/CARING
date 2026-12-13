package com.example.ui.screens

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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.MissionDefinition
import com.example.data.model.MissionState
import com.example.data.model.PrivateUser
import com.example.ui.components.CaringTopBar
import com.example.ui.components.DailyBountyCard
import com.example.ui.components.MachinedPanel
import com.example.ui.components.StreakAndFreezeBanner
import com.example.ui.theme.CrimsonRed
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

@Composable
fun EventsScreen(
    userState: DataUiState<PrivateUser?>,
    missionsState: DataUiState<List<MissionState>>,
    discoverState: DataUiState<List<DiscoverPost>>,
    onOpenCamera: () -> Unit,
    onOpenRivals: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onClaimMission: (MissionState) -> Unit
) {
    val user = (userState as? DataUiState.Success)?.data
    val missions = (missionsState as? DataUiState.Success)?.data.orEmpty()
    val weeklyCount = GameCatalog.effectiveWeeklyCaptureCount(user)
    val resetIn = GameCatalog.formatWeeklyResetCountdown()

    val dailyMissions = remember { GameCatalog.missions.filter { it.cadence == "Daily" } }
    val weeklyMissions = remember { GameCatalog.missions.filter { it.cadence == "Weekly" } }

    val featuredDaily = dailyMissions.firstOrNull()
    val featuredDailyState = featuredDaily?.let { def -> missions.firstOrNull { it.missionKey == def.key } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CaringTopBar(
                title = "EVENTS",
                userInitial = user?.username ?: "C",
                hasUnreadNotifications = true,
                onOpenMessages = onOpenMessages,
                onOpenNotifications = onOpenNotifications,
                onOpenProfile = onOpenProfile
            )
        }

        if (user != null) {
            item {
                StreakAndFreezeBanner(
                    spotStreak = user.spotStreak,
                    streakFreezes = user.streakFreezes,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item {
            val todayUtc = remember { GameCatalog.currentUtcDayKey() }
            val bountyEntry = remember(todayUtc) { GameCatalog.dailyBountyEntry(todayUtc) }
            DailyBountyCard(
                bounty = bountyEntry,
                claimedToday = user?.claimedBountyDay == todayUtc,
                dayKey = todayUtc,
                onHuntClick = onOpenCamera,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // TODAY Hero Quest Card
        if (featuredDaily != null) {
            item {
                val progress = featuredDailyState?.progress ?: 0L
                val completed = featuredDailyState?.completed ?: false
                val claimed = featuredDailyState?.claimed ?: false
                MachinedPanel(
                    cornerRadius = 20.dp,
                    borderColor = if (completed && !claimed) RarityLegendary else GraphiteBorder,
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
                        HorizontalDivider(color = GraphiteBorder)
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
                            } else if (completed && featuredDailyState != null) {
                                Button(
                                    onClick = { onClaimMission(featuredDailyState) },
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                    shape = RoundedCornerShape(999.dp)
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
                                    color = CrimsonRed,
                                    trackColor = Color(0xFF232730)
                                )
                                Button(
                                    onClick = onOpenCamera,
                                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("GO SPOT NOW", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // THIS WEEK Checklist Card
        item {
            val allCheckList = dailyMissions.drop(1) + weeklyMissions
            val completedCount = allCheckList.count { def ->
                missions.firstOrNull { it.missionKey == def.key }?.completed == true
            }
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
                        Text("$completedCount/${allCheckList.size}  •  WEEKLY", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                    }
                    HorizontalDivider(color = GraphiteBorder)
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
                    HorizontalDivider(color = GraphiteBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "WEEKLY CAP: $weeklyCount/${GameCatalog.WEEKLY_CAPTURE_LIMIT}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) CrimsonRed else TitaniumMuted
                        )
                        Text(
                            text = "RESETS MON 00:00 ($resetIn)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver
                        )
                    }
                }
            }
        }

        // Rivals Leaderboard Shortcut Card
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
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "GLOBAL LEADERBOARD & RIVALS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhiteBright
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open Rivals", tint = TitaniumMuted, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun MissionChecklistRow(
    def: MissionDefinition,
    state: MissionState?,
    onClaim: (MissionState) -> Unit
) {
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
                        .background(if (completed || claimed) PureWhiteBright else Color(0xFF101216))
                        .border(
                            width = 1.dp,
                            color = if (completed || claimed) PureWhiteBright else GraphiteSpecHighlight,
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
            } else if (completed && state != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PureWhiteBright,
                    modifier = Modifier.clickable { onClaim(state) }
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
            color = if (completed || claimed) PureWhiteBright else CrimsonRed,
            trackColor = Color(0xFF21242D)
        )
    }
}
