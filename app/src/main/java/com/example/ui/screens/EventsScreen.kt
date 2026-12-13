package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.RarityTier
import com.example.ui.components.Base64VehicleImage
import com.example.ui.components.CaringTopBar
import com.example.ui.components.MachinedPanel
import com.example.ui.components.RaritySegmentMeter
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonInnerTile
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
    val posts = (discoverState as? DataUiState.Success)?.data.orEmpty()

    val dailyMissions = remember { GameCatalog.missions.filter { it.cadence == "Daily" } }
    val weeklyMissions = remember { GameCatalog.missions.filter { it.cadence == "Weekly" } }
    val specialMissions = remember { GameCatalog.missions.filter { it.cadence == "Seasonal" || it.cadence == "Event" } }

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

        // Featured Seasonal Apex Banner (matches Holiday/Seasonal Event banner style)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1E2D3D),
                                Color(0xFF151922),
                                Color(0xFF111317)
                            )
                        )
                    )
                    .border(1.dp, Color(0xFF33475E), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AcUnit, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "SEASON 2026 EVENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF93C5FD)
                            )
                        }
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess
                        )
                    }
                    HorizontalDivider(color = Color(0xFF283546))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "APEX CIRCUIT",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhiteBright
                            )
                            Text(
                                text = "10 UNIQUE MAKES  •  +1 500 XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumSilver
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF11161E),
                            border = BorderStroke(1.dp, Color(0xFF2C3B4E))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("S26", style = MaterialTheme.typography.titleLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                Text("APEX", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = Color(0xFF7DD3FC))
                            }
                        }
                    }
                }
            }
        }

        // Weekly Show / Community Showcase Card (matches WEEKLY SHOW + ON THE FLOOR strip)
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("WEEKLY SHOW", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldSuccess)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("LIVE", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                        }
                    }

                    HorizontalDivider(color = GraphiteBorder)

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PERFORMANCE & EXOTICS",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhiteBright
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = CarbonInnerTile,
                                border = BorderStroke(1.dp, GraphiteBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("+600 XP", style = MaterialTheme.typography.labelSmall, color = RarityLegendary)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = CarbonInnerTile,
                                border = BorderStroke(1.dp, GraphiteBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("ACTIVE THIS WEEK", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                                }
                            }
                        }

                        Button(
                            onClick = onOpenCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("SPOT FOR THE SHOW", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = GraphiteBorder)

                    // On The Floor 3-card Community Preview
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ON THE FLOOR", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                            Text("${posts.size} CARS", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                        }
                        if (posts.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                posts.take(3).forEach { post ->
                                    val r = RarityTier.fromLabel(post.rarity)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = CarbonCard,
                                        border = BorderStroke(1.dp, r.color.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(onClick = onOpenRivals)
                                    ) {
                                        Column {
                                            Base64VehicleImage(
                                                base64 = post.photoBase64,
                                                contentDescription = "${post.manufacturer} ${post.model}",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(74.dp)
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(r.color.copy(alpha = 0.14f))
                                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = r.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                                    color = r.color,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                RaritySegmentMeter(rarity = r)
                                            }
                                        }
                                    }
                                }
                                repeat((3 - posts.take(3).size).coerceAtLeast(0)) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        } else {
                            Text(
                                text = "Share your next verified sighting to Discover to appear on the floor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumMuted
                            )
                        }
                    }

                    HorizontalDivider(color = GraphiteBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenRivals)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "RANKED ON GLOBAL LEADERBOARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumSilver
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // TODAY Hero Card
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
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Spacer(Modifier.height(4.dp))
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
                            }
                        }
                    }
                }
            }
        }

        // THIS WEEK Checklist Card (matches screenshot square checkboxes + progress lines)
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
                        Text("CLEAR THE BOARD", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                        Text("+BONUS COINS", style = MaterialTheme.typography.labelSmall, color = RarityLegendary)
                    }
                }
            }
        }

        // Special & Seasonal Missions Card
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.NightlightRound, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("SPECIAL PADDOCK EVENTS", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        }
                        Text("LIVE", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                    }
                    HorizontalDivider(color = GraphiteBorder)
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        specialMissions.forEach { def ->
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
                // Square Checkbox matching screenshot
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
