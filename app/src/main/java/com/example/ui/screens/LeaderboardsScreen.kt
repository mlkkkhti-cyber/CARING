package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DataUiState

@Composable
fun LeaderboardsScreen(
    currentUser: PrivateUser?,
    leaderboardState: DataUiState<List<PublicProfile>>,
    onToggleFollow: (String) -> Unit
) {
    val allProfiles = (leaderboardState as? DataUiState.Success)?.data.orEmpty()
    val tabs = listOf("Global", "Country", "City", "Weekly", "Monthly", "Friends")
    var selectedTab by remember { mutableStateOf("Global") }

    val filtered = remember(allProfiles, selectedTab, currentUser) {
        val base = when (selectedTab) {
            "Country" -> {
                val c = currentUser?.country.orEmpty()
                if (c.isBlank()) allProfiles else allProfiles.filter { it.country.equals(c, true) }
            }
            "City" -> {
                val city = currentUser?.city.orEmpty()
                if (city.isBlank()) allProfiles else allProfiles.filter { it.city.equals(city, true) }
            }
            "Friends" -> {
                val following = currentUser?.followingUids.orEmpty().toSet()
                allProfiles.filter { it.userId == currentUser?.userId || it.userId in following }
            }
            "Weekly" -> allProfiles.sortedByDescending { (it.rareSpots * 250L) + it.xp }
            "Monthly" -> allProfiles.sortedByDescending { (it.legendarySpots * 600L) + it.xp }
            else -> allProfiles.sortedByDescending { it.xp }
        }
        base
    }

    val myRank = remember(filtered, currentUser) {
        filtered.indexOfFirst { it.userId == currentUser?.userId }.let { if (it >= 0) it + 1 else null }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Leaderboards", style = MaterialTheme.typography.displaySmall, color = PureWhite)
            Text(
                text = "Verified spotter rankings • ${myRank?.let { "Your Rank: #$it" } ?: "Syncing rank"}",
                style = MaterialTheme.typography.bodyMedium,
                color = TitaniumMuted
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonRed,
                            selectedLabelColor = PureWhite
                        )
                    )
                }
            }
        }

        if (leaderboardState is DataUiState.Loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonRed)
                }
            }
        } else if (filtered.isEmpty()) {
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
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(36.dp))
                        Text("No ranked spotters in this division yet", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(
                            text = "Set your Country/City in Profile or follow other players to populate this board.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TitaniumMuted
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, item -> item.userId }) { idx, profile ->
                val rank = idx + 1
                val isMe = profile.userId == currentUser?.userId
                val isFollowing = profile.userId in currentUser?.followingUids.orEmpty()
                val rankColor = when (rank) {
                    1 -> RarityLegendary
                    2 -> TitaniumSilver
                    3 -> Color(0xFFCD7F32)
                    else -> TitaniumMuted
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMe) CarbonElevated else CarbonCard,
                    border = BorderStroke(1.dp, if (isMe) CrimsonRed else GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(rankColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#$rank",
                                style = MaterialTheme.typography.labelMedium,
                                color = rankColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        ProfileAvatarBadge(username = profile.username, frameId = profile.activeFrame, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.username + if (isMe) " (You)" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.activeTitle} • Lv.${profile.level} • ${profile.totalSpots} spots",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (profile.country.isNotBlank()) {
                                Text(
                                    text = listOf(profile.city, profile.country).filter { it.isNotBlank() }.joinToString(", "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumSilver
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${profile.xp} XP",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrimsonRed,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${profile.rareSpots} Rare+",
                                style = MaterialTheme.typography.labelSmall,
                                color = RarityLegendary
                            )
                        }
                        if (!isMe) {
                            Spacer(Modifier.width(6.dp))
                            IconButton(onClick = { onToggleFollow(profile.userId) }) {
                                Icon(
                                    imageVector = if (isFollowing) Icons.Default.PersonRemove else Icons.Default.PersonAdd,
                                    contentDescription = if (isFollowing) "Unfollow" else "Follow",
                                    tint = if (isFollowing) CrimsonRed else TitaniumSilver
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
