package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.snap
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Style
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.core.ApkInstallResult
import com.example.core.ApkInstaller
import com.example.core.GitHubUpdateChecker
import com.example.core.GitHubUpdateInfo
import com.example.core.SupportHelper
import com.example.data.model.AchievementDefinition
import com.example.data.model.GameCatalog
import com.example.data.model.LeagueTier
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.CardHolderChooserSection
import com.example.ui.components.CaringCarbonBackground
import com.example.ui.components.CollectibleCarCard
import com.example.ui.components.LeagueCrestBadge
import com.example.ui.components.MachinedActionButton
import com.example.ui.components.MachinedIconBadge
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedIconSizes
import com.example.ui.components.MachinedPanel
import com.example.ui.components.MachinedPillButton
import com.example.ui.components.MachinedStatTile
import com.example.ui.components.ReleaseNotesSection
import com.example.ui.components.SegmentedCapsuleTabs
import com.example.ui.components.ShopCategoryFilter
import com.example.ui.components.ThemeChooserSection
import com.example.ui.components.ValueGrowthChartCard
import com.example.ui.components.tactilePress
import com.example.core.UsernameValidator
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CaringAppTheme
import com.example.ui.theme.CrimsonRed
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
import com.example.ui.viewmodel.GitHubDownloadState
import com.example.ui.viewmodel.GitHubUpdateUiState

enum class ProfileSectionTab(val label: String) {
    OVERVIEW("OVERVIEW"),
    CUSTOMIZE("CUSTOMIZE"),
    SHOP("SHOP"),
    PROGRESS("PROGRESS"),
    SYSTEM("SYSTEM"),
    ACCOUNT("ACCOUNT")
}

private enum class ProgressSubTab(val label: String) {
    LEAGUES("LEAGUES"),
    MEDALS("MEDALS")
}

@Composable
fun ProfileScreen(
    userState: DataUiState<PrivateUser?>,
    garage: List<VehicleSighting>,
    leaderboard: List<PublicProfile>,
    userEmail: String?,
    lowEndMode: Boolean = false,
    githubRepo: String = "",
    githubUpdateState: GitHubUpdateUiState = GitHubUpdateUiState.Idle,
    githubDownloadState: GitHubDownloadState = GitHubDownloadState.Idle,
    appTheme: CaringAppTheme = CaringAppTheme.OBSIDIAN_CRIMSON,
    activeCardHolder: String = "holder_sleeve",
    initialSection: ProfileSectionTab = ProfileSectionTab.OVERVIEW,
    onClose: () -> Unit,
    onToggleLowEndMode: (Boolean) -> Unit = {},
    onCheckGithubUpdates: (String?) -> Unit = {},
    onDownloadGithubUpdate: () -> Unit = {},
    onCancelGithubUpdateDownload: () -> Unit = {},
    onSelectOrUnlockTheme: (CaringAppTheme) -> Unit = {},
    onSelectOrUnlockCardHolder: (String) -> Unit = {},
    onPurchaseOrEquipCosmetic: (String) -> Unit,
    onPurchaseStreakFreeze: () -> Unit = {},
    onUpdateSettings: (String, String, String, String, Boolean, Boolean) -> Unit,
    onSubmitAppeal: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uiScope = rememberCoroutineScope()
    val palette = LocalCaringPalette.current
    val user = (userState as? DataUiState.Success)?.data
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var progressSubTab by remember { mutableStateOf(ProgressSubTab.LEAGUES) }
    var shopFilter by remember { mutableStateOf(ShopCategoryFilter.ALL) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showAppealDialog by remember { mutableStateOf(false) }
    var showRepoConfigDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var contactCategory by remember { mutableStateOf(SupportHelper.SUPPORT_CATEGORIES.first()) }
    var copiedSupportEmail by remember { mutableStateOf(false) }
    var contactLaunchFeedback by remember { mutableStateOf<String?>(null) }
    var inAppReleaseNotesInfo by remember { mutableStateOf<GitHubUpdateInfo?>(null) }
    var copiedReleaseUrl by remember { mutableStateOf(false) }
    var pendingInstallPermissionIntent by remember { mutableStateOf<Intent?>(null) }
    var installErrorMsg by remember { mutableStateOf<String?>(null) }
    var apkExportStatus by remember { mutableStateOf<String?>(null) }
    var isExportingApk by remember { mutableStateOf(false) }

    val featurePrefs = remember(context) { com.example.core.FeaturePrefs.getInstance(context) }
    val proState by featurePrefs.state.collectAsState()
    var showWrappedDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showPassportDialog by remember { mutableStateOf(false) }
    var showPassDialog by remember { mutableStateOf(false) }
    var showProSettingsDialog by remember { mutableStateOf(false) }
    var proToast by remember { mutableStateOf<String?>(null) }
    val activeBanner = remember(proState.activeBannerId) { com.example.core.ProShopCatalog.bannerById(proState.activeBannerId) }
    val activePfp = remember(proState.activePfpId) { com.example.core.ProShopCatalog.pfpById(proState.activePfpId) }
    val isVerifiedPhotog = remember(garage) { com.example.core.TrustAndSafetyEngine.isVerifiedPhotographer(garage) }
    val pinnedGrailCar = remember(garage, proState.pinnedGrailSightingId) {
        garage.firstOrNull { it.id == proState.pinnedGrailSightingId }
    }

    val installedApkFile = remember(context) { SupportHelper.resolveInstalledApkFile(context) }
    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { destUri ->
        val src = installedApkFile
        if (destUri != null && src != null) {
            isExportingApk = true
            apkExportStatus = null
            uiScope.launch {
                val res = withContext(Dispatchers.IO) {
                    SupportHelper.exportApkToDocumentUri(context, src, destUri)
                }
                isExportingApk = false
                apkExportStatus = res.fold(
                    onSuccess = { bytes ->
                        "Saved APK (${GitHubUpdateChecker.formatBytesMb(bytes)}) to your device!"
                    },
                    onFailure = { err ->
                        err.localizedMessage ?: "Unable to save APK to device."
                    }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top Modal Header: Username + X close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = (user?.username ?: "SPOTTER").uppercase().toCharArray().joinToString(" "),
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhiteBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (user != null) {
                        val crewPrefix = if (user.crewTag.isNotBlank()) "[${user.crewTag}]  •  " else ""
                        val shownCoins = proState.effectiveCoins(user.coins)
                        Text(
                            text = "$crewPrefix${user.activeTitle.uppercase()}  •  $shownCoins COINS",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                }
                MachinedIconButton(onClick = onClose, modifier = Modifier.testTag("profile_close_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close profile", tint = PureWhite, modifier = Modifier.size(20.dp))
                }
            }

            // Organized Category Tabs (OVERVIEW | CUSTOMIZE | SHOP | PROGRESS | SYSTEM | ACCOUNT)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileSectionTab.entries.forEach { tab ->
                    MachinedPillButton(
                        text = tab.label,
                        selected = activeSection == tab,
                        onClick = { activeSection = tab },
                        modifier = Modifier.testTag("profile_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (user != null) {
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = {
                        if (lowEndMode) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val forward = targetState.ordinal >= initialState.ordinal
                            (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { if (forward) it / 16 else -it / 16 }) togetherWith
                                (fadeOut(tween(150)) + slideOutHorizontally(tween(160)) { if (forward) -it / 20 else it / 20 })
                        }
                    },
                    label = "profileCategorySwitch",
                    modifier = Modifier.weight(1f)
                ) { section ->
                    when (section) {
                        ProfileSectionTab.OVERVIEW -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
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
                                            // Equipped Shop Banner (#75 Grail + #72 Animated PFP + #89 Verified Photographer)
                                            com.example.ui.components.BannerPreviewStrip(
                                                banner = activeBanner,
                                                height = 84.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    com.example.ui.components.PfpAvatarBadge(
                                                        pfp = activePfp,
                                                        size = 56.dp,
                                                        animatedRing = true,
                                                        ringColor = Color(activeBanner.accentHex)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = user.username + if (isVerifiedPhotog) "  ✓" else "",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = PureWhiteBright,
                                                            fontWeight = FontWeight.Black,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = if (pinnedGrailCar != null) "GRAIL: ${pinnedGrailCar.manufacturer} ${pinnedGrailCar.model}"
                                                            else "${activeBanner.name}  •  ${activePfp.name}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = PureWhite.copy(alpha = 0.85f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }

                                            // Pro Hub Quick Launch Strip (#24/#26/#31/#37/#54/#55/#65/#66/#69/#74/#88/#90/#91/#92/#96)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                MachinedPillButton(text = "WRAPPED", selected = false, onClick = { showWrappedDialog = true })
                                                MachinedPillButton(text = "QR CARD", selected = false, onClick = { showQrDialog = true })
                                                MachinedPillButton(text = "PASSPORT", selected = false, onClick = { showPassportDialog = true })
                                                MachinedPillButton(text = "PASS", selected = false, onClick = { showPassDialog = true })
                                                MachinedPillButton(text = "GUIDE", selected = false, onClick = { showGuideDialog = true })
                                                MachinedPillButton(text = "PRO SETUP", selected = false, onClick = { showProSettingsDialog = true })
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                LeagueCrestBadge(
                                                    tier = leagueTier,
                                                    size = 78.dp,
                                                    modifier = Modifier.tactilePress {
                                                        progressSubTab = ProgressSubTab.LEAGUES
                                                        activeSection = ProfileSectionTab.PROGRESS
                                                    }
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
                                                            text = if (proState.privateVaultMode) {
                                                                "PRIVATE VAULT"
                                                            } else {
                                                                listOf(user.city, user.country).filter { it.isNotBlank() }.joinToString(", ").uppercase()
                                                                    .ifBlank { "GLOBAL" }
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (proState.privateVaultMode) CyanTelemetry else TitaniumMuted,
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

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                MachinedStatTile("${garage.size}", "CARDS", Modifier.weight(1f))
                                                MachinedStatTile(GameCatalog.formatCompactUsd(garageValueUsd), "VALUE", Modifier.weight(1f))
                                                MachinedStatTile("${user.spotStreak.coerceAtLeast(user.dailyStreak)}D", "STREAK", Modifier.weight(1f))
                                            }

                                            if (user.favoriteVehicle.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = palette.innerTile,
                                                    border = BorderStroke(1.dp, palette.border),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(8.dp))
                                                            Text(user.favoriteVehicle, style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                                                        }
                                                        Text("SHOWCASE", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                                    }
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { showEditDialog = true },
                                                    border = BorderStroke(1.dp, palette.borderHighlight),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .tactilePress()
                                                ) {
                                                    Text("EDIT PROFILE", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                                                }
                                                MachinedActionButton(
                                                    text = "SHARE",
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
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (garage.isNotEmpty()) {
                                    item {
                                        ValueGrowthChartCard(
                                            garage = garage,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }

                                if (topShowcaseCars.isNotEmpty()) {
                                    item {
                                        FannedShowcaseSpread(
                                            cars = topShowcaseCars,
                                            activeCardSkin = user.activeCardSkin,
                                            activeCardHolder = activeCardHolder
                                        )
                                    }
                                }

                                // Quick Category Navigation Tiles
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MachinedPanel(
                                            cornerRadius = 18.dp,
                                            onClick = { activeSection = ProfileSectionTab.CUSTOMIZE },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(MachinedIconSizes.Small))
                                                    Text("STYLE STUDIO", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                                }
                                                Text(appTheme.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("Themes & Holders →", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                                            }
                                        }
                                        MachinedPanel(
                                            cornerRadius = 18.dp,
                                            onClick = {
                                                progressSubTab = ProgressSubTab.MEDALS
                                                activeSection = ProfileSectionTab.PROGRESS
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(14.dp))
                                                    Text("MEDALS & LEAGUES", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                                }
                                                Text("${user.unlockedAchievements.size}/${GameCatalog.achievements.size} • ${LeagueTier.divisionLabel(user.level)}", style = MaterialTheme.typography.titleSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("Open progress →", style = MaterialTheme.typography.labelSmall, color = TitaniumSilver)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProfileSectionTab.CUSTOMIZE -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                // Active Loadout Summary Bar
                                item {
                                    MachinedPanel(
                                        cornerRadius = 18.dp,
                                        borderColor = palette.accent.copy(alpha = 0.5f),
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
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("PERSONALIZATION STUDIO", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                                Text(
                                                    text = "Balance: ${user.coins} Coins • Switch themes & protective casings live",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TitaniumMuted
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = palette.innerTile,
                                                border = BorderStroke(1.dp, palette.accent),
                                                modifier = Modifier.tactilePress { activeSection = ProfileSectionTab.SHOP }
                                            ) {
                                                Text(
                                                    text = "OPEN SHOP",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.accentBright,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Interactive Theme Chooser
                                item {
                                    ThemeChooserSection(
                                        activeTheme = appTheme,
                                        unlockedCosmetics = user.unlockedCosmetics,
                                        userCoins = user.coins,
                                        onSelectOrUnlockTheme = onSelectOrUnlockTheme,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }

                                // Interactive Card Holder Chooser with live card casing preview
                                item {
                                    CardHolderChooserSection(
                                        activeHolderId = activeCardHolder,
                                        activeCardSkin = user.activeCardSkin,
                                        showcaseCar = topShowcaseCars.firstOrNull(),
                                        unlockedCosmetics = user.unlockedCosmetics,
                                        userCoins = user.coins,
                                        onSelectOrUnlockHolder = onSelectOrUnlockCardHolder,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }

                        ProfileSectionTab.SHOP -> {
                            val filteredShopItems = remember(shopFilter) {
                                GameCatalog.cosmetics.filter { item ->
                                    shopFilter.categoryKey == null || item.category == shopFilter.categoryKey
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("PADDOCK COSMETIC SHOP", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                                                Text(
                                                    text = "${GameCatalog.cosmetics.size} items across Holders, Themes, Skins, Frames & Titles",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TitaniumMuted
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = palette.innerTile,
                                                border = BorderStroke(1.dp, palette.border)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = RarityLegendary, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(5.dp))
                                                    Text("${proState.effectiveCoins(user.coins)}", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Category Filter Chips
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ShopCategoryFilter.entries.forEach { filter ->
                                            MachinedPillButton(
                                                text = filter.label,
                                                selected = shopFilter == filter,
                                                onClick = { shopFilter = filter },
                                                modifier = Modifier.testTag("shop_filter_${filter.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                // Profile Banners, Driver PFPs & Garage Floor Textures (visible in ALL and dedicated tabs!)
                                val showBannersSection = shopFilter == ShopCategoryFilter.ALL || shopFilter == ShopCategoryFilter.BANNERS
                                val showPfpsSection = shopFilter == ShopCategoryFilter.ALL || shopFilter == ShopCategoryFilter.PFPS
                                val showFloorsSection = shopFilter == ShopCategoryFilter.ALL || shopFilter == ShopCategoryFilter.FLOORS
                                val shopCoins = proState.effectiveCoins(user.coins)

                                if (showBannersSection || showPfpsSection || showFloorsSection) {
                                    item {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (showBannersSection) {
                                                Text("PROFILE BANNERS (${com.example.core.ProShopCatalog.banners.size})", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Black)
                                                com.example.core.ProShopCatalog.banners.forEach { banner ->
                                                    val owned = banner.costCoins == 0L || banner.id in proState.unlockedProIds
                                                    val equipped = proState.activeBannerId == banner.id
                                                    val canAfford = owned || shopCoins >= banner.costCoins
                                                    com.example.ui.components.BannerPreviewStrip(banner = banner, height = 70.dp) {
                                                        Row(
                                                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = banner.name + if (banner.limitedEdition) "  ★" else "",
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    color = PureWhiteBright,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Text(banner.description, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                            }
                                                            Button(
                                                                onClick = {
                                                                    featurePrefs.unlockAndEquipBanner(banner.id, banner.costCoins, user.coins)
                                                                        .onSuccess { proToast = it }
                                                                        .onFailure { proToast = it.localizedMessage }
                                                                },
                                                                enabled = !equipped && canAfford,
                                                                colors = ButtonDefaults.buttonColors(containerColor = if (equipped) palette.surfaceElevated else PureWhiteBright, contentColor = if (equipped) PureWhite else ObsidianBlack),
                                                                shape = RoundedCornerShape(999.dp)
                                                            ) {
                                                                Text(when { equipped -> "ACTIVE"; owned -> "EQUIP"; else -> "${banner.costCoins} C" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (showPfpsSection) {
                                                if (showBannersSection) Spacer(Modifier.height(6.dp))
                                                Text("DRIVER PFPs / AVATARS (${com.example.core.ProShopCatalog.pfps.size})", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Black)
                                                com.example.core.ProShopCatalog.pfps.forEach { pfp ->
                                                    val owned = pfp.costCoins == 0L || pfp.id in proState.unlockedProIds
                                                    val equipped = proState.activePfpId == pfp.id
                                                    val canAfford = owned || shopCoins >= pfp.costCoins
                                                    MachinedPanel(cornerRadius = 14.dp, borderColor = if (equipped) palette.accent else palette.border, modifier = Modifier.fillMaxWidth()) {
                                                        Row(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                        ) {
                                                            com.example.ui.components.PfpAvatarBadge(
                                                                pfp = pfp,
                                                                size = 46.dp,
                                                                animatedRing = pfp.limitedEdition || equipped,
                                                                ringColor = Color(pfp.glyphColorHex)
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(pfp.name + if (pfp.limitedEdition) "  ★" else "", style = MaterialTheme.typography.titleSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                                                Text(pfp.description, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                                                            }
                                                            Button(
                                                                onClick = {
                                                                    featurePrefs.unlockAndEquipPfp(pfp.id, pfp.costCoins, user.coins)
                                                                        .onSuccess { proToast = it }
                                                                        .onFailure { proToast = it.localizedMessage }
                                                                },
                                                                enabled = !equipped && canAfford,
                                                                colors = ButtonDefaults.buttonColors(containerColor = if (equipped) palette.surfaceElevated else PureWhiteBright, contentColor = if (equipped) PureWhite else ObsidianBlack),
                                                                shape = RoundedCornerShape(999.dp)
                                                            ) {
                                                                Text(when { equipped -> "ACTIVE"; owned -> "EQUIP"; else -> "${pfp.costCoins} C" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (showFloorsSection) {
                                                if (showBannersSection || showPfpsSection) Spacer(Modifier.height(6.dp))
                                                Text("GARAGE FLOOR TEXTURES (${com.example.core.ProShopCatalog.garageFloors.size})", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Black)
                                                com.example.core.ProShopCatalog.garageFloors.forEach { floor ->
                                                    val owned = floor.costCoins == 0L || floor.id in proState.unlockedProIds
                                                    val equipped = proState.activeFloorId == floor.id
                                                    val canAfford = owned || shopCoins >= floor.costCoins
                                                    MachinedPanel(cornerRadius = 14.dp, borderColor = if (equipped) palette.accent else palette.border, modifier = Modifier.fillMaxWidth()) {
                                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(floor.stripeHex)).border(1.dp, palette.borderHighlight, RoundedCornerShape(10.dp)))
                                                            Spacer(Modifier.width(12.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(floor.name + if (floor.limitedEdition) "  ★" else "", style = MaterialTheme.typography.titleSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                                                Text(floor.description, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                                                            }
                                                            Button(
                                                                onClick = {
                                                                    featurePrefs.unlockAndEquipFloor(floor.id, floor.costCoins, user.coins)
                                                                        .onSuccess { proToast = it }
                                                                        .onFailure { proToast = it.localizedMessage }
                                                                },
                                                                enabled = !equipped && canAfford,
                                                                colors = ButtonDefaults.buttonColors(containerColor = if (equipped) palette.surfaceElevated else PureWhiteBright, contentColor = if (equipped) PureWhite else ObsidianBlack),
                                                                shape = RoundedCornerShape(999.dp)
                                                            ) {
                                                                Text(when { equipped -> "ACTIVE"; owned -> "EQUIP"; else -> "${floor.costCoins} C" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Streak Freeze Consumable Item
                                if (shopFilter == ShopCategoryFilter.ALL) {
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
                                                MachinedIconBadge(
                                                    icon = Icons.Outlined.AcUnit,
                                                    tint = CyanTelemetry,
                                                    highlighted = user.streakFreezes > 0L,
                                                    contentDescription = "Streak Freeze"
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
                                                        containerColor = if (user.streakFreezes >= GameCatalog.MAX_STREAK_FREEZES) palette.surfaceElevated else PureWhiteBright,
                                                        contentColor = if (user.streakFreezes >= GameCatalog.MAX_STREAK_FREEZES) PureWhite else ObsidianBlack
                                                    ),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier
                                                        .tactilePress(enabled = canBuyFreeze)
                                                        .testTag("buy_streak_freeze_button")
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
                                }

                                items(filteredShopItems, key = { it.id }) { item ->
                                    val owned = item.costCoins == 0L || item.id in user.unlockedCosmetics
                                    val equipped = user.activeFrame == item.id ||
                                        user.activeBackground == item.id ||
                                        user.activeTitle == item.name ||
                                        user.activeCardSkin == item.id ||
                                        activeCardHolder == item.id ||
                                        appTheme.id == item.id
                                    MachinedPanel(
                                        cornerRadius = 16.dp,
                                        borderColor = if (equipped) palette.accent else palette.border,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            MachinedIconBadge(
                                                icon = when {
                                                    equipped -> Icons.Filled.CheckCircle
                                                    item.category == "CardHolder" -> Icons.Outlined.Style
                                                    item.category == "AppTheme" -> Icons.Outlined.Palette
                                                    else -> Icons.Outlined.ShoppingBag
                                                },
                                                tint = if (equipped) palette.accent else TitaniumSilver,
                                                highlighted = equipped
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "${item.name} (${item.category})",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = PureWhiteBright,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (item.limitedEdition) {
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("LIMITED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = RarityLegendary)
                                                    }
                                                }
                                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Button(
                                                onClick = {
                                                    when (item.category) {
                                                        "AppTheme" -> onSelectOrUnlockTheme(CaringAppTheme.fromId(item.id))
                                                        "CardHolder" -> onSelectOrUnlockCardHolder(item.id)
                                                        else -> onPurchaseOrEquipCosmetic(item.id)
                                                    }
                                                },
                                                enabled = !equipped && (owned || user.coins >= item.costCoins),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (equipped) palette.surfaceElevated else PureWhiteBright,
                                                    contentColor = if (equipped) PureWhite else ObsidianBlack
                                                ),
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier
                                                    .tactilePress(enabled = !equipped && (owned || user.coins >= item.costCoins))
                                                    .testTag("shop_item_${item.id}")
                                            ) {
                                                when {
                                                    equipped -> Text("EQUIPPED", style = MaterialTheme.typography.labelSmall)
                                                    owned -> Text("EQUIP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    else -> Text("${item.costCoins} C", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProfileSectionTab.PROGRESS -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    SegmentedCapsuleTabs(
                                        options = ProgressSubTab.entries,
                                        selected = progressSubTab,
                                        labelFor = { it.label },
                                        onSelect = { progressSubTab = it }
                                    )
                                }

                                AnimatedContent(
                                    targetState = progressSubTab,
                                    transitionSpec = {
                                        if (lowEndMode) EnterTransition.None togetherWith ExitTransition.None
                                        else fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                    },
                                    label = "progressSubSwitch",
                                    modifier = Modifier.weight(1f)
                                ) { subTab ->
                                    when (subTab) {
                                        ProgressSubTab.LEAGUES -> {
                                            val curTier = LeagueTier.fromLevel(user.level)
                                            val nextTierIdx = (LeagueTier.entries.indexOf(curTier) + 1).coerceAtMost(LeagueTier.entries.lastIndex)
                                            val nextTier = LeagueTier.entries[nextTierIdx]
                                            val nextTierXp = GameCatalog.xpForLevel(nextTier.minLevel)
                                            val xpToNextTier = (nextTierXp - user.xp).coerceAtLeast(0L)

                                            LazyColumn(
                                                modifier = Modifier.fillMaxSize(),
                                                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                                                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                                                color = palette.accent,
                                                                trackColor = palette.innerTile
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
                                                        Box(
                                                            modifier = Modifier.width(24.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(if (isCurrent) 12.dp else 9.dp)
                                                                    .clip(RoundedCornerShape(3.dp))
                                                                    .background(if (reached) PureWhiteBright else Color(0xFF252830))
                                                                    .border(1.dp, if (isCurrent) palette.accent else palette.border, RoundedCornerShape(3.dp))
                                                            )
                                                        }
                                                        Spacer(Modifier.width(10.dp))
                                                        MachinedPanel(
                                                            cornerRadius = 16.dp,
                                                            borderColor = if (isCurrent) palette.accent else palette.border,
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
                                                                                Surface(shape = RoundedCornerShape(4.dp), color = palette.accent) {
                                                                                    Text(
                                                                                        text = "YOU",
                                                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                                                        color = PureWhiteBright,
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
                                        }

                                        ProgressSubTab.MEDALS -> {
                                            val lockedList = GameCatalog.achievements.filter { it.key !in user.unlockedAchievements }
                                            val nextMedal = lockedList.firstOrNull()
                                            LazyColumn(
                                                modifier = Modifier.fillMaxSize(),
                                                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                                                verticalArrangement = Arrangement.spacedBy(16.dp)
                                            ) {
                                                if (nextMedal != null) {
                                                    item {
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
                                                                HorizontalDivider(color = palette.border)
                                                                Column(
                                                                    modifier = Modifier.padding(18.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        Icon(Icons.Default.Whatshot, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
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
                                                            HorizontalDivider(color = palette.border)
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
                                        }
                                    }
                                }
                            }
                        }

                        ProfileSectionTab.SYSTEM -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // In-App Release & Update Checker (zero browser/external redirects)
                                item {
                                    MachinedPanel(
                                        cornerRadius = 20.dp,
                                        borderColor = palette.secondaryAccent.copy(alpha = 0.55f),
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
                                                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("IN-APP UPDATES", style = MaterialTheme.typography.labelMedium, color = PureWhite)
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
                                                            imageVector = Icons.Outlined.Edit,
                                                            contentDescription = "Change update repository",
                                                            tint = TitaniumMuted,
                                                            modifier = Modifier.size(MachinedIconSizes.Toolbar)
                                                        )
                                                    }
                                                }
                                            }
                                            HorizontalDivider(color = palette.border)
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = if (githubRepo.isNotBlank()) {
                                                        "Search $githubRepo for newer releases and download + install updates right inside CARING."
                                                    } else {
                                                        "Link owner/CARING once (or set GITHUB_REPO in Secrets) to search and download updates inside CARING."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TitaniumMuted
                                                )

                                                val isSearching = githubUpdateState is GitHubUpdateUiState.Checking
                                                val isDownloading = githubDownloadState is GitHubDownloadState.Downloading
                                                Button(
                                                    onClick = {
                                                        copiedReleaseUrl = false
                                                        installErrorMsg = null
                                                        if (githubRepo.isNotBlank()) {
                                                            onCheckGithubUpdates(null)
                                                        } else {
                                                            showRepoConfigDialog = true
                                                        }
                                                    },
                                                    enabled = !isSearching && !isDownloading,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = PureWhiteBright,
                                                        contentColor = ObsidianBlack
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(50.dp)
                                                        .tactilePress(enabled = !isSearching && !isDownloading)
                                                        .testTag("check_github_updates_button")
                                                ) {
                                                    if (isSearching) {
                                                        CircularProgressIndicator(
                                                            color = ObsidianBlack,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text("SEARCHING FOR UPDATES...", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    } else {
                                                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(8.dp))
                                                        Text("SEARCH FOR UPDATES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    }
                                                }

                                                when (val st = githubUpdateState) {
                                                    is GitHubUpdateUiState.Error -> {
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = palette.accent.copy(alpha = 0.14f),
                                                            border = BorderStroke(1.dp, palette.accent)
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
                                                        val badgeColor = if (info.isUpdateAvailable) palette.accent else EmeraldSuccess
                                                        val canDirectDownload = remember(info.downloadUrl) {
                                                            GitHubUpdateChecker.isDirectApkDownloadUrl(info.downloadUrl)
                                                        }
                                                        Surface(
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = palette.innerTile,
                                                            border = BorderStroke(1.dp, badgeColor)
                                                        ) {
                                                            Column(
                                                                modifier = Modifier.padding(14.dp),
                                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                        Icon(
                                                                            imageVector = if (info.isUpdateAvailable) Icons.Outlined.CloudDownload else Icons.Default.CloudDone,
                                                                            contentDescription = null,
                                                                            tint = badgeColor,
                                                                            modifier = Modifier.size(MachinedIconSizes.Small)
                                                                        )
                                                                        Text(
                                                                            text = if (info.isUpdateAvailable) {
                                                                                "UPDATE AVAILABLE: v${info.remoteVersionName}"
                                                                            } else {
                                                                                "UP TO DATE (v${info.remoteVersionName})"
                                                                            },
                                                                            style = MaterialTheme.typography.labelMedium,
                                                                            color = badgeColor,
                                                                            fontWeight = FontWeight.Bold
                                                                        )
                                                                    }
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
                                                                    maxLines = 4,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                val sizeHint = info.assetSizeBytes?.let { " • ${GitHubUpdateChecker.formatBytesMb(it)}" }.orEmpty()
                                                                Text(
                                                                    text = "Package: ${info.assetName}$sizeHint • Downloaded & verified inside CARING.",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = TitaniumMuted
                                                                )

                                                                if (info.isUpdateAvailable || canDirectDownload) {
                                                                    when (val dl = githubDownloadState) {
                                                                        is GitHubDownloadState.Idle -> {
                                                                            if (canDirectDownload) {
                                                                                Button(
                                                                                    onClick = {
                                                                                        installErrorMsg = null
                                                                                        onDownloadGithubUpdate()
                                                                                    },
                                                                                    colors = ButtonDefaults.buttonColors(
                                                                                        containerColor = if (info.isUpdateAvailable) palette.accent else palette.surfaceElevated,
                                                                                        contentColor = PureWhiteBright
                                                                                    ),
                                                                                    border = if (info.isUpdateAvailable) null else BorderStroke(1.dp, palette.accent),
                                                                                    shape = RoundedCornerShape(12.dp),
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .height(50.dp)
                                                                                        .tactilePress()
                                                                                        .testTag("download_github_update_button")
                                                                                ) {
                                                                                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                                                    Spacer(Modifier.width(8.dp))
                                                                                    Text(
                                                                                        text = if (info.isUpdateAvailable) "DOWNLOAD UPDATE" else "DOWNLOAD GITHUB APK",
                                                                                        style = MaterialTheme.typography.labelSmall,
                                                                                        fontWeight = FontWeight.Bold
                                                                                    )
                                                                                }
                                                                            } else {
                                                                                Surface(
                                                                                    shape = RoundedCornerShape(10.dp),
                                                                                    color = palette.accent.copy(alpha = 0.12f),
                                                                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
                                                                                ) {
                                                                                    Text(
                                                                                        text = "This GitHub release has no direct .apk asset attached yet.",
                                                                                        style = MaterialTheme.typography.bodySmall,
                                                                                        color = PureWhite,
                                                                                        modifier = Modifier.padding(10.dp)
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                        is GitHubDownloadState.Downloading -> {
                                                                            Column(
                                                                                modifier = Modifier.fillMaxWidth(),
                                                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                            ) {
                                                                                Row(
                                                                                    modifier = Modifier.fillMaxWidth(),
                                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                                    verticalAlignment = Alignment.CenterVertically
                                                                                ) {
                                                                                    Text(
                                                                                        text = "DOWNLOADING APK...",
                                                                                        style = MaterialTheme.typography.labelSmall,
                                                                                        color = PureWhiteBright,
                                                                                        fontWeight = FontWeight.Bold
                                                                                    )
                                                                                    val progressLabel = if (dl.totalBytes > 0L) {
                                                                                        val pct = ((dl.progress ?: 0f) * 100f).toInt().coerceIn(0, 100)
                                                                                        "${GitHubUpdateChecker.formatBytesMb(dl.bytesDownloaded)} / ${GitHubUpdateChecker.formatBytesMb(dl.totalBytes)} • $pct%"
                                                                                    } else {
                                                                                        "${GitHubUpdateChecker.formatBytesMb(dl.bytesDownloaded)} downloaded"
                                                                                    }
                                                                                    Text(
                                                                                        text = progressLabel,
                                                                                        style = MaterialTheme.typography.labelSmall,
                                                                                        color = palette.secondaryAccent
                                                                                    )
                                                                                }
                                                                                if (dl.progress != null) {
                                                                                    LinearProgressIndicator(
                                                                                        progress = { dl.progress },
                                                                                        color = palette.accent,
                                                                                        trackColor = palette.border,
                                                                                        strokeCap = StrokeCap.Round,
                                                                                        modifier = Modifier
                                                                                            .fillMaxWidth()
                                                                                            .height(8.dp)
                                                                                            .testTag("github_download_progress_bar")
                                                                                    )
                                                                                } else {
                                                                                    LinearProgressIndicator(
                                                                                        color = palette.accent,
                                                                                        trackColor = palette.border,
                                                                                        strokeCap = StrokeCap.Round,
                                                                                        modifier = Modifier
                                                                                            .fillMaxWidth()
                                                                                            .height(8.dp)
                                                                                            .testTag("github_download_progress_bar")
                                                                                    )
                                                                                }
                                                                                OutlinedButton(
                                                                                    onClick = onCancelGithubUpdateDownload,
                                                                                    border = BorderStroke(1.dp, palette.borderHighlight),
                                                                                    shape = RoundedCornerShape(10.dp),
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .height(48.dp)
                                                                                        .tactilePress()
                                                                                        .testTag("cancel_github_download_button")
                                                                                ) {
                                                                                    Icon(Icons.Default.Close, contentDescription = null, tint = PureWhiteBright, modifier = Modifier.size(16.dp))
                                                                                    Spacer(Modifier.width(6.dp))
                                                                                    Text("CANCEL DOWNLOAD", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                                                                                }
                                                                            }
                                                                        }
                                                                        is GitHubDownloadState.Downloaded -> {
                                                                            Column(
                                                                                modifier = Modifier.fillMaxWidth(),
                                                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                                                            ) {
                                                                                Row(
                                                                                    modifier = Modifier.fillMaxWidth(),
                                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                                    verticalAlignment = Alignment.CenterVertically
                                                                                ) {
                                                                                    Text(
                                                                                        text = "DOWNLOAD COMPLETE • 100%",
                                                                                        style = MaterialTheme.typography.labelSmall,
                                                                                        color = EmeraldSuccess,
                                                                                        fontWeight = FontWeight.Bold
                                                                                    )
                                                                                    Text(
                                                                                        text = GitHubUpdateChecker.formatBytesMb(dl.sizeBytes),
                                                                                        style = MaterialTheme.typography.labelSmall,
                                                                                        color = TitaniumSilver
                                                                                    )
                                                                                }
                                                                                LinearProgressIndicator(
                                                                                    progress = { 1f },
                                                                                    color = EmeraldSuccess,
                                                                                    trackColor = palette.border,
                                                                                    strokeCap = StrokeCap.Round,
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .height(8.dp)
                                                                                        .testTag("github_download_complete_bar")
                                                                                )
                                                                                Button(
                                                                                    onClick = {
                                                                                        installErrorMsg = null
                                                                                        when (val res = ApkInstaller.launchApkInstall(context, dl.apkFile)) {
                                                                                            is ApkInstallResult.Launched -> Unit
                                                                                            is ApkInstallResult.NeedsPermission -> {
                                                                                                pendingInstallPermissionIntent = res.settingsIntent
                                                                                            }
                                                                                            is ApkInstallResult.Failed -> {
                                                                                                installErrorMsg = res.message
                                                                                            }
                                                                                        }
                                                                                    },
                                                                                    colors = ButtonDefaults.buttonColors(
                                                                                        containerColor = EmeraldSuccess,
                                                                                        contentColor = ObsidianBlack
                                                                                    ),
                                                                                    shape = RoundedCornerShape(12.dp),
                                                                                    modifier = Modifier
                                                                                        .fillMaxWidth()
                                                                                        .height(50.dp)
                                                                                        .tactilePress()
                                                                                        .testTag("install_downloaded_update_button")
                                                                                ) {
                                                                                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                                                                    Spacer(Modifier.width(8.dp))
                                                                                    Text("INSTALL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                                                }
                                                                                installErrorMsg?.let { err ->
                                                                                    Surface(
                                                                                        shape = RoundedCornerShape(10.dp),
                                                                                        color = palette.accent.copy(alpha = 0.14f),
                                                                                        border = BorderStroke(1.dp, palette.accent)
                                                                                    ) {
                                                                                        Text(
                                                                                            text = err,
                                                                                            style = MaterialTheme.typography.bodySmall,
                                                                                            color = PureWhite,
                                                                                            modifier = Modifier.padding(10.dp)
                                                                                        )
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                        is GitHubDownloadState.Failed -> {
                                                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                                Surface(
                                                                                    shape = RoundedCornerShape(10.dp),
                                                                                    color = palette.accent.copy(alpha = 0.14f),
                                                                                    border = BorderStroke(1.dp, palette.accent),
                                                                                    modifier = Modifier.testTag("github_download_error")
                                                                                ) {
                                                                                    Text(
                                                                                        text = dl.message,
                                                                                        style = MaterialTheme.typography.bodySmall,
                                                                                        color = PureWhite,
                                                                                        modifier = Modifier.padding(10.dp)
                                                                                    )
                                                                                }
                                                                                if (canDirectDownload) {
                                                                                    Button(
                                                                                        onClick = {
                                                                                            installErrorMsg = null
                                                                                            onDownloadGithubUpdate()
                                                                                        },
                                                                                        colors = ButtonDefaults.buttonColors(
                                                                                            containerColor = palette.accent,
                                                                                            contentColor = PureWhiteBright
                                                                                        ),
                                                                                        shape = RoundedCornerShape(12.dp),
                                                                                        modifier = Modifier
                                                                                            .fillMaxWidth()
                                                                                            .height(50.dp)
                                                                                            .tactilePress()
                                                                                            .testTag("download_github_update_button")
                                                                                    ) {
                                                                                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                                                        Spacer(Modifier.width(8.dp))
                                                                                        Text("RETRY DOWNLOAD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                                                    }
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }

                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    OutlinedButton(
                                                                        onClick = { inAppReleaseNotesInfo = info },
                                                                        border = BorderStroke(1.dp, palette.borderHighlight),
                                                                        shape = RoundedCornerShape(10.dp),
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .height(48.dp)
                                                                            .tactilePress()
                                                                            .testTag("inapp_release_notes_button")
                                                                    ) {
                                                                        Icon(Icons.AutoMirrored.Outlined.Article, contentDescription = null, tint = PureWhiteBright, modifier = Modifier.size(MachinedIconSizes.Small))
                                                                        Spacer(Modifier.width(6.dp))
                                                                        Text("NOTES", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright)
                                                                    }
                                                                    OutlinedButton(
                                                                        onClick = {
                                                                            clipboard.setText(AnnotatedString(info.downloadUrl))
                                                                            copiedReleaseUrl = true
                                                                        },
                                                                        border = BorderStroke(1.dp, if (copiedReleaseUrl) EmeraldSuccess else palette.borderHighlight),
                                                                        shape = RoundedCornerShape(10.dp),
                                                                        modifier = Modifier
                                                                            .weight(1f)
                                                                            .height(48.dp)
                                                                            .tactilePress()
                                                                            .testTag("copy_release_url_button")
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Outlined.ContentCopy,
                                                                            contentDescription = null,
                                                                            tint = if (copiedReleaseUrl) EmeraldSuccess else PureWhiteBright,
                                                                            modifier = Modifier.size(MachinedIconSizes.Small)
                                                                        )
                                                                        Spacer(Modifier.width(6.dp))
                                                                        Text(
                                                                            text = if (copiedReleaseUrl) "COPIED" else "COPY URL",
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = if (copiedReleaseUrl) EmeraldSuccess else PureWhiteBright,
                                                                            fontWeight = FontWeight.Bold
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    else -> Unit
                                                }

                                                HorizontalDivider(color = palette.border.copy(alpha = 0.7f))

                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    val apkSizeText = installedApkFile?.let { GitHubUpdateChecker.formatBytesMb(it.length()) } ?: "APK"
                                                    Text(
                                                        text = "DOWNLOAD APP APK TO DEVICE ($apkSizeText)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TitaniumSilver,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Save or share the installable CARING .apk file directly from inside the app.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TitaniumMuted
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                if (installedApkFile != null) {
                                                                    saveApkLauncher.launch(SupportHelper.suggestedApkFileName())
                                                                } else {
                                                                    apkExportStatus = "Installed APK file is not accessible in this environment."
                                                                }
                                                            },
                                                            enabled = !isExportingApk,
                                                            border = BorderStroke(1.dp, palette.accent),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(48.dp)
                                                                .tactilePress(enabled = !isExportingApk)
                                                                .testTag("save_apk_to_device_button")
                                                        ) {
                                                            Icon(Icons.Default.SaveAlt, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = if (isExportingApk) "SAVING..." else "SAVE APK",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = PureWhiteBright,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                val src = installedApkFile
                                                                if (src == null) {
                                                                    apkExportStatus = "Installed APK file is not accessible to share."
                                                                } else {
                                                                    isExportingApk = true
                                                                    apkExportStatus = null
                                                                    uiScope.launch {
                                                                        val uriRes = withContext(Dispatchers.IO) {
                                                                            SupportHelper.prepareShareableApkUri(context, src)
                                                                        }
                                                                        isExportingApk = false
                                                                        uriRes.onSuccess { uri ->
                                                                            if (!SupportHelper.launchApkShareSheet(context, uri)) {
                                                                                apkExportStatus = "No share handler found on device."
                                                                            }
                                                                        }.onFailure { err ->
                                                                            apkExportStatus = err.localizedMessage ?: "Failed to prepare APK share."
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                            enabled = !isExportingApk,
                                                            border = BorderStroke(1.dp, palette.borderHighlight),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(48.dp)
                                                                .tactilePress(enabled = !isExportingApk)
                                                                .testTag("share_apk_button")
                                                        ) {
                                                            Icon(Icons.Default.Share, contentDescription = null, tint = PureWhiteBright, modifier = Modifier.size(17.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("SHARE APK", style = MaterialTheme.typography.labelSmall, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                    apkExportStatus?.let { status ->
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = palette.innerTile,
                                                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f))
                                                        ) {
                                                            Text(
                                                                text = status,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = PureWhiteBright,
                                                                modifier = Modifier.padding(10.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Performance & Low-End Mode
                                item {
                                    MachinedPanel(
                                        cornerRadius = 20.dp,
                                        borderColor = if (lowEndMode) EmeraldSuccess else palette.border,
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
                                                    Icon(Icons.Outlined.Speed, contentDescription = null, tint = if (lowEndMode) EmeraldSuccess else palette.accent, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("PERFORMANCE & GRAPHICS", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                                }
                                                Text(
                                                    text = when {
                                                        BuildConfig.IS_LITE_EDITION && lowEndMode -> "LITE EDITION"
                                                        lowEndMode -> "LOW-END ACTIVE"
                                                        else -> "STANDARD"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = if (lowEndMode) EmeraldSuccess else palette.accent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            HorizontalDivider(color = palette.border)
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
                                                    Text("Low-End Device Mode", style = MaterialTheme.typography.titleMedium, color = PureWhiteBright)
                                                    Text(
                                                        text = "Disables carbon dot canvas weave, multi-stop gradients, shadows, 3D card flips, and downsamples card bitmaps for smoother FPS.",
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

                                // Weekly Capture Quota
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
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = palette.accent, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("WEEKLY CAPTURE QUOTA", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                                }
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
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = if (weeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) palette.accent else PureWhiteBright,
                                                trackColor = palette.innerTile
                                            )
                                            Text(
                                                text = "250 live captures max per week • Resets every Monday at 00:00 ($resetIn remaining).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TitaniumMuted
                                            )
                                        }
                                    }
                                }

                                // In-App Release Notes
                                item {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        ReleaseNotesSection()
                                    }
                                }
                            }
                        }

                        ProfileSectionTab.ACCOUNT -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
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
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.Security, contentDescription = null, tint = palette.accent, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("ACCOUNT & PRIVACY", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                                }
                                                TextButton(onClick = { showEditDialog = true }) {
                                                    Text("EDIT", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                                }
                                            }
                                            HorizontalDivider(color = palette.border)
                                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                if (!userEmail.isNullOrBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = palette.innerTile,
                                                        border = BorderStroke(1.dp, palette.border),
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
                                                        colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                                                    )
                                                }
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Text("AUTO-ATTACH LOCATION", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                                                    Switch(
                                                        checked = user.shareLocationDefault,
                                                        onCheckedChange = {
                                                            onUpdateSettings(user.username, user.country, user.city, user.favoriteVehicle, it, user.publicGarage)
                                                        },
                                                        colors = SwitchDefaults.colors(checkedTrackColor = palette.accent)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    MachinedPanel(
                                        cornerRadius = 20.dp,
                                        borderColor = if (user.flagCount > 0) AmberWarning else palette.border,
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
                                                MachinedIconBadge(
                                                    icon = Icons.Outlined.Shield,
                                                    tint = if (user.flagCount == 0L) EmeraldSuccess else AmberWarning,
                                                    highlighted = user.flagCount > 0L
                                                )
                                                Spacer(Modifier.width(12.dp))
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
                                                Icon(Icons.Outlined.Gavel, contentDescription = null, tint = palette.accent, modifier = Modifier.size(MachinedIconSizes.Small))
                                                Spacer(Modifier.width(4.dp))
                                                Text("APPEAL", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                            }
                                        }
                                    }
                                }

                                // Direct Contact Us & Support Panel
                                item {
                                    MachinedPanel(
                                        cornerRadius = 20.dp,
                                        borderColor = palette.secondaryAccent.copy(alpha = 0.6f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .testTag("contact_us_panel")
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
                                                    Icon(Icons.Outlined.MailOutline, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(MachinedIconSizes.Toolbar))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("CONTACT US & SUPPORT", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                                                }
                                                Text(
                                                    text = "DIRECT EMAIL",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = EmeraldSuccess,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            HorizontalDivider(color = palette.border)
                                            Column(
                                                modifier = Modifier.padding(18.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = "Need help with a bug, Car AI recognition, APK update, or feedback? Email our support inbox directly:",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TitaniumSilver
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = palette.innerTile,
                                                    border = BorderStroke(1.dp, palette.border),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = SupportHelper.SUPPORT_EMAIL,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = PureWhiteBright,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    SupportHelper.SUPPORT_CATEGORIES.forEach { cat ->
                                                        MachinedPillButton(
                                                            text = cat,
                                                            selected = contactCategory == cat,
                                                            onClick = { contactCategory = cat }
                                                        )
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            contactLaunchFeedback = null
                                                            showContactDialog = true
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.accent,
                                                            contentColor = PureWhiteBright
                                                        ),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .tactilePress()
                                                            .testTag("contact_us_email_button")
                                                    ) {
                                                        Icon(Icons.Outlined.MailOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("EMAIL DEVELOPER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(SupportHelper.SUPPORT_EMAIL))
                                                            copiedSupportEmail = true
                                                        },
                                                        border = BorderStroke(1.dp, if (copiedSupportEmail) EmeraldSuccess else palette.borderHighlight),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .tactilePress()
                                                            .testTag("copy_support_email_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.ContentCopy,
                                                            contentDescription = "Copy support email",
                                                            tint = if (copiedSupportEmail) EmeraldSuccess else PureWhiteBright,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = if (copiedSupportEmail) "COPIED" else "COPY",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (copiedSupportEmail) EmeraldSuccess else PureWhiteBright,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                                contactLaunchFeedback?.let { msg ->
                                                    Text(
                                                        text = msg,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = AmberWarning
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onSignOut,
                                            border = BorderStroke(1.dp, palette.accent),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .tactilePress()
                                                .testTag("sign_out_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = palette.accent)
                                            Spacer(Modifier.width(8.dp))
                                            Text("SIGN OUT", style = MaterialTheme.typography.labelMedium, color = palette.accent, fontWeight = FontWeight.Bold)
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
        }
    }

    // In-App Release Notes Viewer Modal (keeps everything strictly inside CARING)
    inAppReleaseNotesInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { inAppReleaseNotesInfo = null },
            containerColor = palette.surfaceElevated,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "RELEASE v${info.remoteVersionName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${info.sourceLabel} • ${info.assetName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryAccent
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (info.releaseTitle.isNotBlank()) {
                        Text(info.releaseTitle, style = MaterialTheme.typography.titleSmall, color = PureWhiteBright)
                    }
                    Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall, color = TitaniumSilver)
                    HorizontalDivider(color = palette.border)
                    Text(
                        text = "Endpoint: ${info.downloadUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(info.downloadUrl))
                        copiedReleaseUrl = true
                        inAppReleaseNotesInfo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = PureWhiteBright)
                ) {
                    Text("COPY LINK", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { inAppReleaseNotesInfo = null }) {
                    Text("Close", color = TitaniumSilver)
                }
            }
        )
    }

    // Edit Profile Dialog
    if (showEditDialog && user != null) {
        var username by remember { mutableStateOf(user.username) }
        var country by remember { mutableStateOf(user.country) }
        var city by remember { mutableStateOf(user.city) }
        var favCar by remember { mutableStateOf(user.favoriteVehicle) }
        var shareLoc by remember { mutableStateOf(user.shareLocationDefault) }
        var publicGarage by remember { mutableStateOf(user.publicGarage) }

        val usernameErr = UsernameValidator.getValidationError(username)

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("EDIT PROFILE", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username (min 2 numbers)") },
                        singleLine = true,
                        isError = usernameErr != null,
                        supportingText = {
                            if (usernameErr != null) {
                                Text(usernameErr, color = CrimsonRed, style = MaterialTheme.typography.labelSmall)
                            } else {
                                Text("Must contain at least 2 numbers (e.g. Racer99)", color = TitaniumMuted, style = MaterialTheme.typography.labelSmall)
                            }
                        },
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
                        Switch(checked = shareLoc, onCheckedChange = { shareLoc = it }, colors = SwitchDefaults.colors(checkedTrackColor = palette.accent))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Public Garage & Leaderboards", color = TitaniumSilver, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = publicGarage, onCheckedChange = { publicGarage = it }, colors = SwitchDefaults.colors(checkedTrackColor = palette.accent))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings(username, country, city, favCar, shareLoc, publicGarage)
                        showEditDialog = false
                    },
                    enabled = usernameErr == null,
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
            containerColor = palette.surfaceElevated,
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
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Text("Submit Appeal")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppealDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }

    // Link / Change GitHub Update Repository Dialog
    if (showRepoConfigDialog) {
        var repoDraft by remember(githubRepo) { mutableStateOf(githubRepo) }
        AlertDialog(
            onDismissRequest = { showRepoConfigDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("UPDATE REPOSITORY", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your GitHub repository once (e.g. username/CARING). Future clicks on Search for Updates verify directly in-app.",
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
                    Text("SEARCH NOW", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepoConfigDialog = false }) { Text("Cancel", color = TitaniumSilver) }
            }
        )
    }

    // Android "Install Unknown Apps" Permission Prompt
    pendingInstallPermissionIntent?.let { settingsIntent ->
        AlertDialog(
            onDismissRequest = { pendingInstallPermissionIntent = null },
            containerColor = palette.surfaceElevated,
            title = {
                Text(
                    text = "ALLOW APP INSTALLS",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhiteBright
                )
            },
            text = {
                Text(
                    text = "Allow CARING to install packages from downloaded updates in Android Settings, then return and tap INSTALL.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingInstallPermissionIntent = null
                        runCatching { context.startActivity(settingsIntent) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = ObsidianBlack),
                    modifier = Modifier.testTag("open_install_permission_settings_button")
                ) {
                    Text("OPEN SETTINGS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingInstallPermissionIntent = null }) {
                    Text("Cancel", color = TitaniumSilver)
                }
            }
        )
    }

    // Contact Us Direct Email Composer Dialog
    if (showContactDialog) {
        var subjectTopic by remember(contactCategory) { mutableStateOf(contactCategory) }
        var supportMessage by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            containerColor = palette.surfaceElevated,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("CONTACT DEVELOPER", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright, fontWeight = FontWeight.Bold)
                    Text("To: ${SupportHelper.SUPPORT_EMAIL}", style = MaterialTheme.typography.labelSmall, color = palette.secondaryAccent)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SupportHelper.SUPPORT_CATEGORIES.forEach { cat ->
                            MachinedPillButton(
                                text = cat,
                                selected = subjectTopic == cat,
                                onClick = { subjectTopic = cat }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = supportMessage,
                        onValueChange = { supportMessage = it },
                        label = { Text("Describe issue, car ID note, or feedback") },
                        minLines = 4,
                        maxLines = 7,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = PureWhite, unfocusedTextColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_us_message_input")
                    )
                    Text(
                        text = "Automatically attaches CARING v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE}) diagnostics.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val uri = SupportHelper.buildSupportMailtoUri(
                            category = subjectTopic,
                            message = supportMessage,
                            username = user?.username ?: "Spotter",
                            userId = user?.userId.orEmpty()
                        )
                        val launched = SupportHelper.launchSupportEmail(context, uri)
                        if (launched) {
                            showContactDialog = false
                        } else {
                            clipboard.setText(AnnotatedString(SupportHelper.SUPPORT_EMAIL))
                            copiedSupportEmail = true
                            contactLaunchFeedback = "No email app configured — copied ${SupportHelper.SUPPORT_EMAIL} to clipboard."
                            showContactDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = PureWhiteBright),
                    modifier = Modifier.testTag("contact_us_send_email_button")
                ) {
                    Icon(Icons.Outlined.MailOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SEND EMAIL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showContactDialog = false }) {
                    Text("Cancel", color = TitaniumSilver)
                }
            }
        )
    }

    if (showWrappedDialog) {
        com.example.ui.components.CaringWrappedDialog(
            user = user,
            garage = garage,
            onToast = { msg -> proToast = msg },
            onDismiss = { showWrappedDialog = false }
        )
    }
    if (showQrDialog) {
        com.example.ui.components.QrGarageDialog(
            user = user,
            garageCount = garage.size,
            onToast = { msg -> proToast = msg },
            onDismiss = { showQrDialog = false }
        )
    }
    if (showGuideDialog) {
        com.example.ui.components.SpotterGuideDialog(onDismiss = { showGuideDialog = false })
    }
    if (showPassportDialog) {
        val distPair = remember(user) { com.example.core.WrappedStatsEngine.districtLeaderName(user, emptyList()) }
        com.example.ui.components.PassportAndDistrictDialog(user = user, garage = garage, districtPair = distPair, onDismiss = { showPassportDialog = false })
    }
    if (showPassDialog) {
        com.example.ui.components.SeasonPassAndMasteryDialog(
            user = user,
            garage = garage,
            proState = proState,
            featurePrefs = featurePrefs,
            onToast = { msg -> proToast = msg },
            onDismiss = { showPassDialog = false }
        )
    }
    if (showProSettingsDialog) {
        com.example.ui.components.ProSettingsDialog(
            proState = proState,
            featurePrefs = featurePrefs,
            onToast = { msg -> proToast = msg },
            onDismiss = { showProSettingsDialog = false }
        )
    }
    if (proToast != null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = 28.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            com.example.ui.components.FloatingProToast(
                message = proToast,
                onDismiss = { proToast = null }
            )
        }
    }
}

@Composable
private fun FannedShowcaseSpread(
    cars: List<VehicleSighting>,
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve"
) {
    val lowEndMode = com.example.ui.components.LocalLowEndMode.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (cars.size >= 2) {
            CollectibleCarCard(
                sighting = cars[1],
                activeCardSkin = activeCardSkin,
                activeCardHolder = activeCardHolder,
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
                activeCardHolder = activeCardHolder,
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
            activeCardHolder = activeCardHolder,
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
    val palette = LocalCaringPalette.current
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
                        Brush.verticalGradient(listOf(palette.surfaceElevated, palette.innerTile))
                    }
                )
                .border(
                    1.dp,
                    if (unlocked) PureWhiteBright else palette.border,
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
