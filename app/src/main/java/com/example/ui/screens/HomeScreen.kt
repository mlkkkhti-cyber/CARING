package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.MissionState
import com.example.data.model.PrivateUser
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.Base64VehicleImage
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.components.RarityPill
import com.example.ui.components.SectionHeader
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
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    userState: DataUiState<PrivateUser?>,
    garageState: DataUiState<List<VehicleSighting>>,
    missionsState: DataUiState<List<MissionState>>,
    onOpenCamera: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenDiscover: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onClaimMission: (MissionState) -> Unit
) {
    val user = (userState as? DataUiState.Success)?.data
    val garage = (garageState as? DataUiState.Success)?.data.orEmpty()
    val missions = (missionsState as? DataUiState.Success)?.data.orEmpty()
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Brand & Player Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CARING",
                        style = MaterialTheme.typography.displaySmall,
                        color = PureWhite
                    )
                    Text(
                        text = if (user != null) "${user.activeTitle} • Lv.${user.level}" else "Initializing Telemetry...",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonRed
                    )
                }
                if (user != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonCard,
                            border = BorderStroke(1.dp, GraphiteBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = "Coins",
                                    tint = RarityLegendary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${user.coins}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        ProfileAvatarBadge(username = user.username, frameId = user.activeFrame, size = 40.dp)
                    }
                }
            }
        }

        // Hero Showcase Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.height(210.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_showcase),
                        contentDescription = "CARING Supercar Showcase",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ObsidianBlack.copy(alpha = 0.92f),
                                        ObsidianBlack.copy(alpha = 0.55f),
                                        ObsidianBlack.copy(alpha = 0.15f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.fillMaxWidth(0.75f)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CrimsonRed.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, CrimsonRed)
                            ) {
                                Text(
                                    text = "AI VISION + WEB INTEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Hunt Rare Machinery",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Identify trims, generations, and limited editions in seconds.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumSilver
                            )
                        }
                        Button(
                            onClick = onOpenCamera,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("home_spot_car_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Spot a Vehicle", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // XP Progress & Daily Check-in Card
        if (user != null) {
            item {
                val curLevelBase = GameCatalog.xpForLevel(user.level)
                val nextLevelBase = GameCatalog.xpForLevel(user.level + 1L)
                val span = (nextLevelBase - curLevelBase).coerceAtLeast(1L)
                val progress = ((user.xp - curLevelBase).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val dailyClaimed = user.lastDailyClaimDay == today

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Level ${user.level} Telemetry",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = "${user.xp} / $nextLevelBase XP • ${user.totalSpots} Spots (${user.rareSpots} Rare+)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TitaniumMuted
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (dailyClaimed) CarbonCard else CrimsonRed.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, if (dailyClaimed) GraphiteBorder else CrimsonRed),
                                modifier = Modifier.clickable(enabled = !dailyClaimed, onClick = onClaimDailyReward)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (dailyClaimed) Icons.Default.CheckCircle else Icons.Default.CardGiftcard,
                                        contentDescription = "Daily Reward",
                                        tint = if (dailyClaimed) EmeraldSuccess else CrimsonRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (dailyClaimed) "Streak ${user.dailyStreak}d" else "Claim Daily",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CrimsonRed,
                            trackColor = GraphiteBorder
                        )
                    }
                }
            }
        } else if (userState is DataUiState.Loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonRed)
                }
            }
        }

        // Recent Spots Carousel
        item {
            SectionHeader(
                title = "Recent Garage Captures",
                subtitle = "${garage.size} vehicles archived",
                actionLabel = "Open Garage",
                onAction = onOpenGarage
            )
            Spacer(Modifier.height(10.dp))
            val verifiedCaptures = remember(garage) { garage.filter { !it.imported } }
            if (verifiedCaptures.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCamera)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_garage),
                            contentDescription = "Empty garage bay",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Your garage bay is empty",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Tap to photograph your first car with Camera for AI verification and XP.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumMuted
                            )
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(verifiedCaptures.take(8), key = { it.id }) { spot ->
                        val rarity = RarityTier.fromLabel(spot.rarity)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CarbonCard,
                            border = BorderStroke(1.dp, GraphiteBorder),
                            modifier = Modifier
                                .width(200.dp)
                                .clickable(onClick = onOpenGarage)
                        ) {
                            Column {
                                Box(modifier = Modifier.height(115.dp).fillMaxWidth()) {
                                    Base64VehicleImage(
                                        base64 = spot.photoBase64,
                                        contentDescription = "${spot.manufacturer} ${spot.model}",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    RarityPill(
                                        rarity = rarity,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    )
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${spot.manufacturer} ${spot.model}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${spot.generation} • ${spot.yearEstimate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Missions & Challenges
        item {
            SectionHeader(
                title = "Active Missions & Events",
                subtitle = "Earn bonus XP & Coins",
                actionLabel = "Community",
                onAction = onOpenDiscover
            )
        }

        items(GameCatalog.missions, key = { it.key }) { def ->
            val state = missions.firstOrNull { it.missionKey == def.key }
            val progress = state?.progress ?: 0L
            val completed = state?.completed ?: false
            val claimed = state?.claimed ?: false
            val ratio = (progress.toFloat() / def.target.toFloat()).coerceIn(0f, 1f)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, if (completed && !claimed) RarityLegendary else GraphiteBorder),
                modifier = Modifier.fillMaxWidth()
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = CrimsonRed.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = def.cadence.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = def.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = def.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TitaniumMuted
                            )
                        }
                        if (claimed) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Claimed",
                                tint = EmeraldSuccess
                            )
                        } else if (completed) {
                            val missionState = checkNotNull(state)
                            Button(
                                onClick = { onClaimMission(missionState) },
                                colors = ButtonDefaults.buttonColors(containerColor = RarityLegendary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Claim", color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(14.dp))
                                    Text("+${def.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                }
                                Text("+${def.rewardCoins} Coins", style = MaterialTheme.typography.labelSmall, color = RarityLegendary)
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (completed) EmeraldSuccess else CrimsonRed,
                            trackColor = GraphiteBorder
                        )
                        Text(
                            text = "$progress/${def.target}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver
                        )
                    }
                }
            }
        }
    }
}
