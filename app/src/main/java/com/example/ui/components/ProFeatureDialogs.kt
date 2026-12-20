package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.CarKnowledgeEngine
import com.example.core.CatchChime
import com.example.core.CatchChimePlayer
import com.example.core.FeaturePrefs
import com.example.core.ProFeatureState
import com.example.core.ProShopCatalog
import com.example.core.StoryPosterExporter
import com.example.core.WrappedStatsEngine
import com.example.data.model.GameCatalog
import com.example.data.model.PrivateUser
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import kotlinx.coroutines.launch

@Composable
private fun ProModalFrame(
    title: String,
    subtitle: String = "",
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalCaringPalette.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.borderHighlight),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = PureWhiteBright, fontWeight = FontWeight.Black)
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                        }
                    }
                    MachinedIconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    content()
                }
            }
        }
    }
}

/** CARING Wrapped collection recap dialog with PNG share. */
@Composable
fun CaringWrappedDialog(
    user: PrivateUser?,
    garage: List<VehicleSighting>,
    onToast: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = LocalCaringPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val summary = remember(garage) { WrappedStatsEngine.computeWrapped(garage) }
    var sharing by remember { mutableStateOf(false) }

    ProModalFrame("CARING WRAPPED", "${user?.username ?: "Driver"} • Collection Recap", onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surfaceCard,
            border = BorderStroke(1.5.dp, palette.accent)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("YOUR ARCHETYPE", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(summary.archetype.uppercase(), style = MaterialTheme.typography.headlineSmall, color = PureWhiteBright, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MachinedStatTile("SPOTS", "${summary.totalSpots}", modifier = Modifier.weight(1f))
            MachinedStatTile("DEVELOPED", "${summary.developedCount}", modifier = Modifier.weight(1f))
            MachinedStatTile("COUNTRIES", "${summary.countriesCount}", modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MachinedStatTile("EST. TOTAL HP", "${summary.estimatedTotalHp}", modifier = Modifier.weight(1f))
            MachinedStatTile("GARAGE VALUE", GameCatalog.formatCompactUsd(summary.totalValueUsd), modifier = Modifier.weight(1f))
        }
        MachinedPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TOP BRAND: ${summary.topBrand.uppercase()}", style = MaterialTheme.typography.labelLarge, color = RarityLegendary)
                Text("RAREST FIND: ${summary.rarestCarLabel}", style = MaterialTheme.typography.bodyMedium, color = PureWhiteBright)
            }
        }
        if (summary.rarityCounts.isNotEmpty()) {
            MachinedPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RARITY BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
                    val maxCount = summary.rarityCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                    RarityTier.entries.reversed().forEach { tier ->
                        val count = summary.rarityCounts[tier] ?: 0
                        if (count > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tier.label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = tier.color, modifier = Modifier.width(76.dp))
                                LinearProgressIndicator(
                                    progress = { (count.toFloat() / maxCount).coerceIn(0.08f, 1f) },
                                    color = tier.color,
                                    trackColor = palette.innerTile,
                                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                            }
                        }
                    }
                }
            }
        }
        Button(
            onClick = {
                sharing = true
                scope.launch {
                    val res = StoryPosterExporter.shareWrappedSummary(context, user?.username ?: "Driver", summary)
                    sharing = false
                    res.onFailure { onToast(it.localizedMessage ?: "Couldn't export Wrapped card.") }
                }
            },
            enabled = !sharing,
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = PureWhiteBright),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (sharing) "PREPARING CARD..." else "SHARE WRAPPED CARD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
        }
    }
}

/** Chassis Decoder + Spotter Cheat-Sheets. */
@Composable
fun SpotterGuideDialog(onDismiss: () -> Unit) {
    var showCheats by remember { mutableStateOf(false) }
    val palette = LocalCaringPalette.current
    ProModalFrame("SPOTTER GUIDE", "Chassis codes & real trim tells", onDismiss) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showCheats = false },
                colors = ButtonDefaults.buttonColors(containerColor = if (!showCheats) palette.accent else palette.innerTile),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("CHASSIS CODES", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright) }
            Button(
                onClick = { showCheats = true },
                colors = ButtonDefaults.buttonColors(containerColor = if (showCheats) palette.accent else palette.innerTile),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("CHEAT SHEETS", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright) }
        }
        if (!showCheats) {
            CarKnowledgeEngine.chassisCodes.forEach { item ->
                MachinedPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.brand.uppercase(), style = MaterialTheme.typography.labelLarge, color = CyanTelemetry, fontWeight = FontWeight.Bold)
                        Text(item.codes, style = MaterialTheme.typography.bodyMedium, color = PureWhiteBright, fontWeight = FontWeight.SemiBold)
                        Text(item.summary, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                    }
                }
            }
        } else {
            CarKnowledgeEngine.cheatSheets.forEach { sheet ->
                MachinedPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(sheet.title, style = MaterialTheme.typography.titleSmall, color = RarityLegendary, fontWeight = FontWeight.Bold)
                        sheet.clues.forEach { clue ->
                            Text("• $clue", style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                        }
                    }
                }
            }
        }
    }
}

/** Season Pass, Brand Mastery, Daily Free Mystery Drop, Prestige & Monthly Contest. */
@Composable
fun SeasonPassAndMasteryDialog(
    user: PrivateUser?,
    garage: List<VehicleSighting>,
    proState: ProFeatureState,
    featurePrefs: FeaturePrefs,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCaringPalette.current
    val mastery = remember(garage) { WrappedStatsEngine.computeBrandMastery(garage) }
    val xp = user?.xp ?: 0L
    val level = user?.level ?: 1L
    val effectiveCoins = proState.effectiveCoins(user?.coins ?: 0L)
    val freeDropAvailable = proState.hasFreeDailyDrop()
    var lastDrop by remember { mutableStateOf("") }

    ProModalFrame(
        "SEASON PASS & MASTERY",
        "Prestige Lv ${proState.prestigeCount} • $effectiveCoins C available",
        onDismiss
    ) {
        // Mystery Supply Drop (1 Free/day, extra crates 150 C)
        MachinedPanel(cornerRadius = 16.dp, borderColor = RarityLegendary.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RarityLegendary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (freeDropAvailable) "DAILY FREE SUPPLY DROP" else "MYSTERY SUPPLY DROP",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (lastDrop.isNotBlank()) lastDrop
                        else if (freeDropAvailable) "1 free pull ready today! Banner, PFP, or Floor"
                        else "Pull another random cosmetic for ${ProShopCatalog.MYSTERY_DROP_COST_COINS} C",
                        style = MaterialTheme.typography.bodySmall,
                        color = TitaniumSilver
                    )
                }
                Button(
                    onClick = {
                        featurePrefs.openMysteryDrop(user?.coins ?: 0L)
                            .onSuccess { won ->
                                lastDrop = won
                                onToast(won)
                            }
                            .onFailure { err ->
                                onToast(err.localizedMessage ?: "Not enough coins for another drop.")
                            }
                    },
                    enabled = freeDropAvailable || effectiveCoins >= ProShopCatalog.MYSTERY_DROP_COST_COINS,
                    colors = ButtonDefaults.buttonColors(containerColor = RarityLegendary, contentColor = ObsidianBlack),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        if (freeDropAvailable) "FREE" else "${ProShopCatalog.MYSTERY_DROP_COST_COINS} C",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Monthly Photo Contest
        val topDeveloped = garage.firstOrNull { it.studioPhotoBase64.isNotBlank() } ?: garage.firstOrNull()
        val enteredCar = garage.firstOrNull { it.id == proState.monthlyContestEntryId }
        MachinedPanel(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MONTHLY CONTEST: RAINY NEON", style = MaterialTheme.typography.labelLarge, color = CyanTelemetry, fontWeight = FontWeight.Bold)
                Text(
                    if (enteredCar != null) "Entered: ${enteredCar.manufacturer} ${enteredCar.displayModelTitle()}"
                    else "Submit your best developed car to compete for the Concours banner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TitaniumMuted
                )
                Button(
                    onClick = {
                        if (topDeveloped != null) {
                            featurePrefs.enterMonthlyContest(topDeveloped.id)
                            onToast("Entered ${topDeveloped.manufacturer} ${topDeveloped.displayModelTitle()}!")
                        } else {
                            onToast("Spot a car first to enter the contest.")
                        }
                    },
                    enabled = topDeveloped != null,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (enteredCar != null) "UPDATE ENTRY" else "ENTER CONTEST", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (level >= 100L) {
            Button(
                onClick = {
                    featurePrefs.incrementPrestige()
                    onToast("Prestige #${proState.prestigeCount + 1} unlocked!")
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("PRESTIGE RANK UP (APEX EMBLEM)", fontWeight = FontWeight.Black) }
        }

        // Season Battle Pass with real rewards
        val maxTierXp = WrappedStatsEngine.seasonTiers.last().xpRequired.coerceAtLeast(1L)
        Text("SEASON MOTORSPORT PASS ($xp XP)", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
        LinearProgressIndicator(
            progress = { (xp.toFloat() / maxTierXp).coerceIn(0f, 1f) },
            color = EmeraldSuccess,
            trackColor = palette.innerTile,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
        )
        WrappedStatsEngine.seasonTiers.forEach { tier ->
            val unlocked = xp >= tier.xpRequired
            val claimed = tier.tier in proState.claimedPassTiers
            MachinedPanel(cornerRadius = 12.dp, borderColor = if (unlocked && !claimed) EmeraldSuccess else if (unlocked) EmeraldSuccess.copy(alpha = 0.45f) else palette.border, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("T${tier.tier}", style = MaterialTheme.typography.titleSmall, color = if (unlocked) EmeraldSuccess else TitaniumMuted, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tier.rewardTitle, style = MaterialTheme.typography.bodySmall, color = PureWhiteBright, fontWeight = FontWeight.SemiBold)
                        Text("${tier.xpRequired} XP", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                    }
                    Button(
                        onClick = {
                            val msg = featurePrefs.claimSeasonTier(tier.tier)
                            onToast(msg)
                        },
                        enabled = unlocked && !claimed,
                        colors = ButtonDefaults.buttonColors(containerColor = if (claimed) palette.innerTile else PureWhiteBright, contentColor = if (claimed) TitaniumMuted else ObsidianBlack),
                        modifier = Modifier.height(48.dp)
                    ) { Text(if (claimed) "DONE" else if (unlocked) "CLAIM" else "LOCKED", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }

        // Brand Mastery
        HorizontalDivider(color = palette.border)
        Text("MANUFACTURER MASTERY", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
        mastery.forEach { m ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${m.brand} (Tier ${m.tier})", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                    Text("${m.count}/${m.nextTarget} • ${m.perkLabel}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                }
                LinearProgressIndicator(
                    progress = { (m.count.toFloat() / m.nextTarget.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    color = palette.accent,
                    trackColor = palette.innerTile,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

/** Country Passport + Real City Hotspots + King of District + Heatmap. */
@Composable
fun PassportAndDistrictDialog(
    user: PrivateUser?,
    garage: List<VehicleSighting>,
    districtPair: Pair<String, String>,
    onDismiss: () -> Unit
) {
    val passport = remember(garage) { WrappedStatsEngine.countryPassport(garage) }
    val cityHotspots = remember(garage) { WrappedStatsEngine.cityHotspots(garage) }
    ProModalFrame("WORLD HUNT & HEATMAP", "Districts, Passport Stamps & Zones", onDismiss) {
        MachinedPanel(cornerRadius = 16.dp, borderColor = RarityLegendary.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RarityLegendary)
                Column {
                    Text("KING OF ${districtPair.first.uppercase()}", style = MaterialTheme.typography.labelLarge, color = RarityLegendary, fontWeight = FontWeight.Black)
                    Text("Current leader: ${districtPair.second}", style = MaterialTheme.typography.bodySmall, color = PureWhiteBright)
                }
            }
        }
        RarityHeatGrid(garage = garage, cityLabel = user?.city.orEmpty())
        if (cityHotspots.isNotEmpty()) {
            HorizontalDivider(color = LocalCaringPalette.current.border)
            Text("YOUR TOP SPOTTING CITIES", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
            cityHotspots.forEach { (city, count) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(15.dp))
                        Text(city, style = MaterialTheme.typography.bodySmall, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                    }
                    Text("$count cars", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                }
            }
        }
        HorizontalDivider(color = LocalCaringPalette.current.border)
        Text("COUNTRY PASSPORT STAMPS (${passport.size})", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
        if (passport.isEmpty()) {
            Text("Spot cars with Location enabled to collect metallic country stamps!", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
        } else {
            passport.forEach { (country, count) ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = CyanTelemetry, modifier = Modifier.size(16.dp))
                        Text(country, style = MaterialTheme.typography.bodyMedium, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                    }
                    Text("$count spots", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                }
            }
        }
    }
}

/** QR Garage Card Dialog with Copy Toast & Share Sheet. */
@Composable
fun QrGarageDialog(
    user: PrivateUser?,
    garageCount: Int,
    onToast: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val tag = "caring://driver/${user?.username ?: "driver"}?spots=$garageCount"
    ProModalFrame("QR GARAGE CARD", "Flash at car meets to connect", onDismiss) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CaringQrMatrixCanvas(payload = tag)
            Text(user?.username ?: "Driver", style = MaterialTheme.typography.titleLarge, color = PureWhiteBright, fontWeight = FontWeight.Black)
            Text("$garageCount verified cars • Level ${user?.level ?: 1}", style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(tag))
                        onToast("Garage link copied!")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalCaringPalette.current.innerTile, contentColor = PureWhiteBright),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("COPY", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Check out my CARING garage (${user?.username ?: "Driver"} — $garageCount cars spotted): $tag")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Driver Tag"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalCaringPalette.current.accent),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SHARE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Pro Settings Sheet: Catch Chime, Crew Crest Color, Data Saver, Privacy, Safety, Referral, Offline Queue. */
@Composable
fun ProSettingsDialog(
    proState: ProFeatureState,
    featurePrefs: FeaturePrefs,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalCaringPalette.current
    val clipboard = LocalClipboardManager.current

    ProModalFrame("PRO CONTROLS & SAFETY", "Audio, crest, privacy, data saver & queue", onDismiss) {
        Text("SIGNATURE CATCH CHIME", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CatchChime.entries.forEach { chime ->
                val selected = proState.catchChime == chime
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.accent.copy(alpha = 0.24f) else palette.innerTile,
                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .tactilePress {
                            featurePrefs.setCatchChime(chime)
                            CatchChimePlayer.play(chime)
                        }
                ) {
                    Text(
                        chime.label.split(" ").first(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = PureWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                    )
                }
            }
        }

        // Crew Crest Color Picker
        Text("CREW CREST COLOR", style = MaterialTheme.typography.labelSmall, color = CyanTelemetry, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ProShopCatalog.crewCrestColors.forEach { (hex, name) ->
                val selected = proState.crewCrestColorHex == hex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) PureWhiteBright else palette.borderHighlight, CircleShape)
                        .clickable {
                            featurePrefs.setCrewCrestColor(hex)
                            onToast("Crew crest set to $name")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = name, tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = palette.border)
        ProToggleRow("Wi-Fi Only HD", "Save mobile data on Discover feed photos", proState.wifiOnlyHd) { featurePrefs.setWifiOnlyHd(it) }
        ProToggleRow("Auto Low-RAM Scaler", "Lower texture resolution on budget phones", proState.autoLowRamScale) { featurePrefs.setAutoLowRamScale(it) }
        ProToggleRow("Private Vault Mode", "Hide your city label from Profile showcase", proState.privateVaultMode) { featurePrefs.setPrivateVaultMode(it) }
        ProToggleRow("Passenger Safety Lock", "Show parked-car reminder in Camera", proState.driverSafetyLock) { featurePrefs.setDriverSafetyLock(it) }

        MachinedPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("INVITE FRIEND PACK", style = MaterialTheme.typography.labelLarge, color = RarityLegendary, fontWeight = FontWeight.Bold)
                    Text("Code: ${proState.referralCode} • Shared: ${proState.referralsRedeemed}", style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                }
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString("Join me on CARING! Referral code: ${proState.referralCode}"))
                        featurePrefs.markReferralShared()
                        onToast("Referral code ${proState.referralCode} copied!")
                    },
                    modifier = Modifier.height(48.dp)
                ) { Text("COPY", style = MaterialTheme.typography.labelSmall) }
            }
        }

        MachinedPanel(cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OFFLINE QUEUE (${proState.offlineQueue.size})", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                        Text(
                            if (proState.offlineQueue.isEmpty()) "All spots synced cleanly." else "Saved safely if signal drops while spotting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumMuted
                        )
                    }
                    if (proState.offlineQueue.isNotEmpty()) {
                        Button(
                            onClick = {
                                featurePrefs.clearOfflineQueue()
                                onToast("Offline queue cleared!")
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text("CLEAR", style = MaterialTheme.typography.labelSmall) }
                    }
                }
                proState.offlineQueue.take(4).forEach { q ->
                    Text(
                        "• ${q.manufacturer} ${q.model} (${q.rarity})" + if (q.city.isNotBlank()) " — ${q.city}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalCaringPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = palette.accent))
    }
}
