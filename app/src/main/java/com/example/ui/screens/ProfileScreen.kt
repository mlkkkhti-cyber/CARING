package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GameCatalog
import com.example.data.model.PrivateUser
import com.example.ui.components.ProfileAvatarBadge
import com.example.ui.components.ReleaseNotesSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.backgroundBrushForId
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

@Composable
fun ProfileScreen(
    userState: DataUiState<PrivateUser?>,
    onPurchaseOrEquipCosmetic: (String) -> Unit,
    onUpdateSettings: (String, String, String, String, Boolean, Boolean) -> Unit,
    onSubmitAppeal: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val user = (userState as? DataUiState.Success)?.data
    var showEditDialog by remember { mutableStateOf(false) }
    var showAppealDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (user != null) {
            // Profile Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(backgroundBrushForId(user.activeBackground))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProfileAvatarBadge(username = user.username, frameId = user.activeFrame, size = 60.dp)
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(user.username, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                                    Text(user.activeTitle, style = MaterialTheme.typography.labelMedium, color = CrimsonRed)
                                    Text(
                                        text = listOf(user.city, user.country).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Global Spotter" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                border = BorderStroke(1.dp, GraphiteBorder)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit", color = PureWhite)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileStatPill("Level", "${user.level}", Modifier.weight(1f))
                            ProfileStatPill("XP", "${user.xp}", Modifier.weight(1f))
                            ProfileStatPill("Coins", "${user.coins}", Modifier.weight(1f))
                            ProfileStatPill("Spots", "${user.totalSpots}", Modifier.weight(1f))
                        }

                        if (user.favoriteVehicle.isNotBlank()) {
                            Text(
                                text = "Showcase Vehicle: ${user.favoriteVehicle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TitaniumSilver
                            )
                        }
                    }
                }
            }

            // Anti-Cheat Trust Status & Appeal
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, if (user.flagCount > 0) AmberWarning else GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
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
                                    color = PureWhite
                                )
                                Text(
                                    text = "Perceptual dHash & rate-limit shield active. Never auto-banned on a single signal.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TitaniumMuted
                                )
                            }
                        }
                        TextButton(onClick = { showAppealDialog = true }) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Appeal", color = CrimsonRed)
                        }
                    }
                }
            }

            // Achievements Section
            item {
                SectionHeader(
                    title = "Achievements",
                    subtitle = "${user.unlockedAchievements.size} / ${GameCatalog.achievements.size} unlocked"
                )
            }
            items(GameCatalog.achievements, key = { it.key }) { ach ->
                val unlocked = ach.key in user.unlockedAchievements
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (unlocked) CarbonElevated else CarbonCard,
                    border = BorderStroke(1.dp, if (unlocked) RarityLegendary else GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (unlocked) RarityLegendary else TitaniumMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ach.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = TitaniumMuted)
                        }
                        Text(
                            text = if (unlocked) "UNLOCKED" else "+${ach.rewardXp} XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) EmeraldSuccess else TitaniumSilver
                        )
                    }
                }
            }

            // Cosmetic Shop Section
            item {
                SectionHeader(
                    title = "Cosmetic Paddock Shop",
                    subtitle = "Spend Coins on Frames, Banners & Titles"
                )
            }
            items(GameCatalog.cosmetics, key = { it.id }) { item ->
                val owned = item.id in user.unlockedCosmetics
                val equipped = user.activeFrame == item.id ||
                    user.activeBackground == item.id ||
                    user.activeTitle == item.name
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, if (equipped) CrimsonRed else GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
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
                                Text("${item.name} (${item.category})", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                if (item.limitedEdition) {
                                    Spacer(Modifier.width(6.dp))
                                    Text("LIMITED", style = MaterialTheme.typography.labelSmall, color = RarityLegendary)
                                }
                            }
                            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TitaniumMuted)
                        }
                        Button(
                            onClick = { onPurchaseOrEquipCosmetic(item.id) },
                            enabled = !equipped && (owned || user.coins >= item.costCoins),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (equipped) CarbonElevated else CrimsonRed
                            )
                        ) {
                            if (equipped) {
                                Text("Equipped")
                            } else if (owned) {
                                Text("Equip")
                            } else {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${item.costCoins}")
                            }
                        }
                    }
                }
            }

            // Version & Release Notes
            item {
                ReleaseNotesSection()
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, CrimsonRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = CrimsonRed)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = CrimsonRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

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
            title = { Text("Edit Profile & Privacy", color = PureWhite) },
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
                        label = { Text("City (optional)") },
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
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }

    if (showAppealDialog) {
        var summary by remember { mutableStateOf("") }
        var explanation by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAppealDialog = false },
            containerColor = CarbonElevated,
            title = { Text("Submit Fair-Play Appeal", color = PureWhite) },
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
}

@Composable
private fun ProfileStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = CarbonCard.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, GraphiteBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
        }
    }
}
