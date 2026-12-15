package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.LeagueTier
import com.example.data.model.MissionState
import com.example.data.model.PrivateUser
import com.example.ui.components.CaringCarbonBackground
import com.example.ui.components.LeagueCrestBadge
import com.example.ui.components.MachinedIconBadge
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedIconSizes
import com.example.ui.components.MachinedPanel
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver

@Composable
fun NotificationsOverlayScreen(
    user: PrivateUser?,
    missions: List<MissionState>,
    discoverPosts: List<DiscoverPost>,
    onClose: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenReleaseNotes: () -> Unit
) {
    BackHandler(onBack = onClose)

    val claimableCount = missions.count { it.completed && !it.claimed }
    val myLikedPosts = discoverPosts.filter { it.authorId == user?.userId && it.likesCount > 0L }

    CaringCarbonBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "N O T I F I C A T I O N S",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhiteBright
                    )
                    MachinedIconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close notifications", tint = PureWhite, modifier = Modifier.size(MachinedIconSizes.TopBar))
                    }
                }
            }

            // HQ Update Banner (matches "FROM REVLO HQ • NEW")
            item {
                MachinedPanel(
                    cornerRadius = 20.dp,
                    borderColor = CrimsonRed.copy(alpha = 0.6f),
                    onClick = onOpenReleaseNotes,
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
                        MachinedIconBadge(
                            icon = Icons.Outlined.Campaign,
                            tint = CrimsonRed,
                            highlighted = true
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "FROM CARING HQ  •  v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = CrimsonRed
                            )
                            Text(
                                text = "Machined Carbon UI, Cardex Sets & Leagues",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhiteBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tap to view full changelog & build telemetry.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumMuted
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Small))
                    }
                }
            }

            item {
                Text(
                    text = "T O D A Y",
                    style = MaterialTheme.typography.labelMedium,
                    color = TitaniumSilver,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            if (claimableCount > 0) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenEvents)
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MachinedIconBadge(
                            icon = Icons.Outlined.AutoAwesome,
                            tint = RarityLegendary,
                            highlighted = true
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$claimableCount MISSION REWARD(S) READY",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhiteBright
                            )
                            Text(
                                text = "Open Events to claim your completed XP and Coins.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumMuted
                            )
                        }
                    }
                }
            }

            item {
                val tier = LeagueTier.fromLevel(user?.level ?: 1L)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LeagueCrestBadge(tier = tier, size = 38.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DIVISION: ${LeagueTier.divisionLabel(user?.level ?: 1L).uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhiteBright
                        )
                        Text(
                            text = "${user?.totalSpots ?: 0} verified captures • ${user?.unlockedAchievements?.size ?: 0} medals unlocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumMuted
                        )
                    }
                }
            }

            if (myLikedPosts.isNotEmpty()) {
                item {
                    Text(
                        text = "C O M M U N I T Y   R E A C T I O N S",
                        style = MaterialTheme.typography.labelMedium,
                        color = TitaniumSilver,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                items(myLikedPosts.take(5), key = { it.id }) { post ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MachinedIconBadge(
                            icon = Icons.Outlined.LocalFireDepartment,
                            tint = CrimsonRed,
                            highlighted = true
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${post.likesCount} FIRE REACTION(S) ON YOUR ${post.model.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhiteBright
                            )
                            Text(
                                text = "${post.manufacturer} ${post.model} • ${post.commentsCount} comments",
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

@Composable
fun MessagesOverlayScreen(
    user: PrivateUser?,
    leaderboard: List<com.example.data.model.PublicProfile>,
    onClose: () -> Unit,
    onOpenRivalsBoard: () -> Unit,
    onOpenAppeals: () -> Unit,
    onContactSupport: () -> Unit = onOpenAppeals
) {
    BackHandler(onBack = onClose)

    CaringCarbonBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "C O M M U N I T Y",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhiteBright
                    )
                    MachinedIconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close community panel", tint = PureWhite, modifier = Modifier.size(MachinedIconSizes.TopBar))
                    }
                }
            }

            item {
                Text(
                    text = "FOLLOWED SPOTTERS & DIVISIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TitaniumMuted,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            val following = leaderboard.filter { it.userId in user?.followingUids.orEmpty() }
            if (following.isEmpty()) {
                item {
                    MachinedPanel(
                        cornerRadius = 18.dp,
                        onClick = onOpenRivalsBoard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MachinedIconBadge(
                                icon = Icons.Outlined.Groups,
                                tint = TitaniumSilver
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("FOLLOW TOP SPOTTERS", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                Text("Head to Rivals Board to follow players and compare collections.", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Small))
                        }
                    }
                }
            } else {
                items(following, key = { it.userId }) { friend ->
                    val tier = LeagueTier.fromLevel(friend.level)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenRivalsBoard)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LeagueCrestBadge(tier = tier, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(friend.username.uppercase(), style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                            Text(
                                text = "${friend.activeTitle} • ${friend.totalSpots} spots • ${GameCatalog.formatSpacedNumber(friend.xp)} XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = TitaniumMuted
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Small))
                    }
                    HorizontalDivider(color = GraphiteBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))
                }
            }

            item {
                MachinedPanel(
                    cornerRadius = 18.dp,
                    onClick = onOpenAppeals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MachinedIconBadge(
                            icon = Icons.Outlined.Gavel,
                            tint = CrimsonRed,
                            highlighted = true
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FAIR-PLAY APPEALS & SETTINGS", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                            Text("Review duplicate shield standing or submit an appeal.", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Small))
                    }
                }
            }

            item {
                MachinedPanel(
                    cornerRadius = 18.dp,
                    onClick = onContactSupport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MachinedIconBadge(
                            icon = Icons.Outlined.MailOutline,
                            tint = PureWhiteBright,
                            highlighted = true
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CONTACT US (${GameCatalog.SUPPORT_EMAIL})", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                            Text("Send bug reports, feedback, or APK help directly to the developer.", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TitaniumMuted, modifier = Modifier.size(MachinedIconSizes.Small))
                    }
                }
            }
        }
    }
}
