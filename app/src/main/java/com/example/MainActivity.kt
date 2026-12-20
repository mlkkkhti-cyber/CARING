package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Garage
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.DeviceLocationHelper
import com.example.core.DevicePosition
import com.example.core.DetectorMethod
import com.example.core.PerformancePreferences
import com.example.core.UserSessionManager
import com.example.core.configureAppCheck
import com.example.data.model.GameCatalog
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.repository.CaringRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.CaringBottomDock
import com.example.ui.components.CaringCarbonBackground
import com.example.ui.components.LocalLowEndMode
import com.example.ui.components.ROUTE_CAMERA
import com.example.ui.components.ROUTE_COLLECTION
import com.example.ui.components.ROUTE_EVENTS
import com.example.ui.components.ROUTE_HOME
import com.example.ui.components.ROUTE_RIVALS
import com.example.ui.screens.CameraSpotScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesOverlayScreen
import com.example.ui.screens.NotificationsOverlayScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSectionTab
import com.example.ui.screens.RivalsScreen
import com.example.ui.theme.CaringAppTheme
import com.example.ui.theme.CaringTheme
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.TitaniumMuted
import com.example.ui.viewmodel.CaringViewModel
import com.example.ui.viewmodel.DataUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class RailTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val RAIL_TABS = listOf(
    RailTab(ROUTE_HOME, "Garage", Icons.Filled.Garage, Icons.Outlined.Garage),
    RailTab(ROUTE_COLLECTION, "Cardex", Icons.Filled.Style, Icons.Outlined.Style),
    RailTab(ROUTE_CAMERA, "Spot", Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt),
    RailTab(ROUTE_EVENTS, "Events", Icons.Filled.Flag, Icons.Outlined.Flag),
    RailTab(ROUTE_RIVALS, "Rivals", Icons.Filled.Groups, Icons.Outlined.Groups)
)

private sealed interface TopModalOverlay {
    data object None : TopModalOverlay
    data class Profile(val section: ProfileSectionTab = ProfileSectionTab.OVERVIEW) : TopModalOverlay
    data object Notifications : TopModalOverlay
    data object Messages : TopModalOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val appCtx = applicationContext
            val prefs = remember { PerformancePreferences(appCtx) }
            val sessionManager = remember { UserSessionManager(appCtx) }
            val appTheme by prefs.appThemeFlow.collectAsStateWithLifecycle(initialValue = CaringAppTheme.OBSIDIAN_CRIMSON)
            val lowEndMode by prefs.lowEndModeFlow.collectAsStateWithLifecycle(initialValue = BuildConfig.IS_LITE_EDITION)

            CaringTheme(appTheme = appTheme, lowEndMode = lowEndMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LocalCaringPalette.current.background
                ) {
                    CaringAppRoot(sessionManager = sessionManager)
                }
            }
        }
    }
}

@Composable
fun CaringAppRoot(
    sessionManager: UserSessionManager = run {
        val ctx = LocalContext.current
        remember { UserSessionManager(ctx) }
    }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(DeviceLocationHelper.hasCameraPermission(context))
    }
    var hasLocationPermission by remember {
        mutableStateOf(DeviceLocationHelper.hasLocationPermission(context))
    }
    var startupPromptLaunched by rememberSaveable { mutableStateOf(false) }

    val startupPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasCameraPermission = DeviceLocationHelper.hasCameraPermission(context)
        hasLocationPermission = DeviceLocationHelper.hasLocationPermission(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = DeviceLocationHelper.hasCameraPermission(context)
                hasLocationPermission = DeviceLocationHelper.hasLocationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!startupPromptLaunched) {
            startupPromptLaunched = true
            val missing = DeviceLocationHelper.missingStartupPermissions(context)
            if (missing.isNotEmpty()) {
                startupPermissionLauncher.launch(missing)
            }
        }
    }

    val activeSession by sessionManager.sessionFlow.collectAsStateWithLifecycle()
    var firebaseUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
            if (auth.currentUser != null && sessionManager.getActiveSession() == null) {
                sessionManager.loginWithGoogle(
                    uid = auth.currentUser!!.uid,
                    displayName = auth.currentUser!!.displayName,
                    email = auth.currentUser!!.email
                )
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val session = activeSession
    if (session == null && firebaseUser == null) {
        AuthScreen(
            sessionManager = sessionManager,
            onAuthSuccess = { /* sessionFlow updates automatically and launches app */ }
        )
    } else {
        val activeUid = session?.userId ?: firebaseUser?.uid ?: "local_spotter"
        val activeDisplayName = session?.username ?: firebaseUser?.displayName ?: "Spotter01"
        val activeEmail = session?.email ?: firebaseUser?.email

        key(activeUid) {
            CaringMainScaffold(
                currentUserId = activeUid,
                displayName = activeDisplayName,
                userEmail = activeEmail,
                hasCameraPermission = hasCameraPermission,
                hasLocationPermission = hasLocationPermission,
                onSignOutSession = {
                    sessionManager.clearSession()
                },
                onRequestStartupPermissions = {
                    val missing = DeviceLocationHelper.missingStartupPermissions(context)
                    if (missing.isNotEmpty()) {
                        startupPermissionLauncher.launch(missing)
                    }
                },
                onLocationPermissionChanged = { granted ->
                    hasLocationPermission = granted
                }
            )
        }
    }
}

@Composable
fun CaringMainScaffold(
    currentUserId: String,
    displayName: String?,
    userEmail: String?,
    hasCameraPermission: Boolean,
    hasLocationPermission: Boolean,
    onRequestStartupPermissions: () -> Unit,
    onLocationPermissionChanged: (Boolean) -> Unit,
    onSignOutSession: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CaringViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CaringViewModel(
                    repository = CaringRepository(
                        db = db,
                        activeUserId = currentUserId,
                        activeUsername = displayName
                    ),
                    aiEngine = VehicleRecognitionEngine(),
                    performancePreferences = PerformancePreferences(app.applicationContext),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val userState by viewModel.privateUserState.collectAsStateWithLifecycle()
    val garageState by viewModel.garageState.collectAsStateWithLifecycle()
    val missionsState by viewModel.missionsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverFeedState.collectAsStateWithLifecycle()
    val crewsState by viewModel.crewsState.collectAsStateWithLifecycle()
    val captureState by viewModel.captureState.collectAsStateWithLifecycle()
    val encyclopediaResearch by viewModel.encyclopediaResearch.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val identifyingImportedId by viewModel.identifyingImportedId.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val developState by viewModel.developState.collectAsStateWithLifecycle()
    val lowEndMode by viewModel.lowEndMode.collectAsStateWithLifecycle()
    val detectorMethod by viewModel.detectorMethod.collectAsStateWithLifecycle()
    val githubRepo by viewModel.githubRepo.collectAsStateWithLifecycle()
    val githubUpdateState by viewModel.githubUpdateState.collectAsStateWithLifecycle()
    val githubDownloadState by viewModel.githubDownloadState.collectAsStateWithLifecycle()
    val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
    val cardHolder by viewModel.cardHolder.collectAsStateWithLifecycle()
    val devicePosition by viewModel.devicePosition.collectAsStateWithLifecycle()
    val banner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.refreshDevicePosition(context.applicationContext)
        }
    }

    val mainFeaturePrefs = remember(context) { com.example.core.FeaturePrefs.getInstance(context) }
    val lastOutcome = captureState.lastOutcome
    LaunchedEffect(lastOutcome) {
        if (lastOutcome != null) {
            com.example.core.CatchChimePlayer.play(mainFeaturePrefs.state.value.catchChime)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        if (!banner.isNullOrBlank()) {
            if (banner!!.startsWith("Developed ")) {
                com.example.core.CatchChimePlayer.play(mainFeaturePrefs.state.value.catchChime)
            }
            snackbarHostState.showSnackbar(banner!!)
            viewModel.clearStatusBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var activeOverlay by remember { mutableStateOf<TopModalOverlay>(TopModalOverlay.None) }

    fun navigateToTab(route: String) {
        activeOverlay = TopModalOverlay.None
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentUser = (userState as? DataUiState.Success)?.data
    val garage = (garageState as? DataUiState.Success)?.data.orEmpty()
    val missions = (missionsState as? DataUiState.Success)?.data.orEmpty()
    val leaderboard = (leaderboardState as? DataUiState.Success)?.data.orEmpty()
    val discoverPosts = (discoverState as? DataUiState.Success)?.data.orEmpty()

    LaunchedEffect(currentUser?.userId, currentUser?.city, currentUser?.country, devicePosition) {
        val u = currentUser
        val pos = devicePosition
        if (u != null && pos != null) {
            viewModel.syncInitialPositionToProfile(u, pos)
        }
    }

    val hasClaimableEvents = remember(missions) { missions.any { it.completed && !it.claimed } }
    val hasUnreadNotifications = remember(missions, discoverPosts, currentUser) {
        hasClaimableEvents || discoverPosts.any { it.authorId == currentUser?.userId && it.likesCount > 0L }
    }

    var cameraShutterTrigger by remember { mutableIntStateOf(0) }
    val weeklyCaptureCount = GameCatalog.effectiveWeeklyCaptureCount(currentUser)
    val isLiveCameraShutter = currentRoute == ROUTE_CAMERA &&
        activeOverlay is TopModalOverlay.None &&
        captureState.activeBitmap == null &&
        captureState.analysis == null &&
        !importState.isDetecting &&
        !captureState.isAnalyzing
    val isShutterEnabled = weeklyCaptureCount < GameCatalog.WEEKLY_CAPTURE_LIMIT

    val palette = LocalCaringPalette.current

    CompositionLocalProvider(LocalLowEndMode provides lowEndMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            CaringCarbonBackground {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = palette.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            RAIL_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab.route == ROUTE_CAMERA && isLiveCameraShutter) {
                                            if (isShutterEnabled) cameraShutterTrigger++
                                        } else {
                                            navigateToTab(tab.route)
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = PureWhiteBright,
                                        selectedTextColor = palette.accent,
                                        indicatorColor = palette.accent,
                                        unselectedIconColor = TitaniumMuted,
                                        unselectedTextColor = TitaniumMuted
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            enterTransition = {
                                if (lowEndMode) EnterTransition.None
                                else fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 24 }
                            },
                            exitTransition = {
                                if (lowEndMode) ExitTransition.None
                                else fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { -it / 30 }
                            },
                            popEnterTransition = {
                                if (lowEndMode) EnterTransition.None
                                else fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 24 }
                            },
                            popExitTransition = {
                                if (lowEndMode) ExitTransition.None
                                else fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { it / 30 }
                            }
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    userState = userState,
                                    garageState = garageState,
                                    missionsState = missionsState,
                                    importState = importState,
                                    developState = developState,
                                    identifyingImportedId = identifyingImportedId,
                                    activeCardHolder = cardHolder,
                                    hasUnreadNotifications = hasUnreadNotifications,
                                    onOpenCamera = { navigateToTab(ROUTE_CAMERA) },
                                    onOpenEvents = { navigateToTab(ROUTE_EVENTS) },
                                    onOpenCardex = { navigateToTab(ROUTE_COLLECTION) },
                                    onOpenMessages = { activeOverlay = TopModalOverlay.Messages },
                                    onOpenNotifications = { activeOverlay = TopModalOverlay.Notifications },
                                    onOpenProfile = { activeOverlay = TopModalOverlay.Profile() },
                                    onOpenCustomize = { activeOverlay = TopModalOverlay.Profile(ProfileSectionTab.CUSTOMIZE) },
                                    onClaimDailyReward = viewModel::claimDailyReward,
                                    onImportPhotoFromGallery = { bmp ->
                                        viewModel.importUploadedPhotoToGarage(bmp) {}
                                    },
                                    onImportDecodeFailure = viewModel::reportImportDecodeFailure,
                                    onDismissImportError = viewModel::clearImportError,
                                    onDevelopCar = viewModel::developVehicleToStudio,
                                    onDismissDevelopError = viewModel::clearDevelopError,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onDeleteSighting = viewModel::deleteSighting,
                                    onIdentifyImported = viewModel::identifyImportedSighting,
                                    onToggleGrailWishlist = viewModel::toggleGrailWishlist,
                                    onCraftDuplicates = viewModel::craftDuplicateCards
                                )
                            }
                            composable(ROUTE_COLLECTION) {
                                CollectionScreen(
                                    garageState = garageState,
                                    userInitial = currentUser?.username ?: "C",
                                    userCoins = currentUser?.coins ?: 0L,
                                    wishlistModels = currentUser?.wishlistModels.orEmpty(),
                                    activeCardSkin = currentUser?.activeCardSkin ?: "skin_carbon",
                                    activeCardHolder = cardHolder,
                                    spotterUsername = currentUser?.username ?: "Spotter",
                                    spotterLevel = currentUser?.level ?: 1L,
                                    developState = developState,
                                    identifyingImportedId = identifyingImportedId,
                                    researchState = encyclopediaResearch,
                                    hasUnreadNotifications = hasUnreadNotifications,
                                    onOpenCamera = { navigateToTab(ROUTE_CAMERA) },
                                    onOpenMessages = { activeOverlay = TopModalOverlay.Messages },
                                    onOpenNotifications = { activeOverlay = TopModalOverlay.Notifications },
                                    onOpenProfile = { activeOverlay = TopModalOverlay.Profile() },
                                    onDevelopCar = viewModel::developVehicleToStudio,
                                    onDismissDevelopError = viewModel::clearDevelopError,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onDeleteSighting = viewModel::deleteSighting,
                                    onIdentifyImported = viewModel::identifyImportedSighting,
                                    onToggleGrailWishlist = viewModel::toggleGrailWishlist,
                                    onResearchOnline = viewModel::researchCatalogOnline
                                )
                            }
                            composable(ROUTE_CAMERA) {
                                val defaultLoc = (currentUser?.shareLocationDefault ?: true) || hasLocationPermission
                                val dailyTitle = GameCatalog.missions.firstOrNull { it.cadence == "Daily" }?.title ?: "Daily Reconnaissance"
                                CameraSpotScreen(
                                    captureState = captureState,
                                    importState = importState,
                                    shutterTrigger = cameraShutterTrigger,
                                    detectorMethod = detectorMethod,
                                    defaultShareLocation = defaultLoc,
                                    hasCameraPermissionFromApp = hasCameraPermission,
                                    hasLocationPermission = hasLocationPermission,
                                    initialDevicePosition = devicePosition,
                                    onRequestStartupPermissions = onRequestStartupPermissions,
                                    onLocationPermissionChanged = { granted ->
                                        onLocationPermissionChanged(granted)
                                        if (granted) {
                                            viewModel.refreshDevicePosition(context.applicationContext)
                                        }
                                    },
                                    totalSpots = currentUser?.totalSpots ?: 0L,
                                    userCoins = currentUser?.coins ?: 0L,
                                    userLevel = currentUser?.level ?: 1L,
                                    userXp = currentUser?.xp ?: 0L,
                                    garage = garage,
                                    weeklyCaptureCount = weeklyCaptureCount,
                                    weeklyCaptureLimit = GameCatalog.WEEKLY_CAPTURE_LIMIT,
                                    weeklyResetCountdown = GameCatalog.formatWeeklyResetCountdown(),
                                    todayQuestTitle = dailyTitle,
                                    activeCardSkin = currentUser?.activeCardSkin ?: "skin_carbon",
                                    activeCardHolder = cardHolder,
                                    wishlistModels = currentUser?.wishlistModels.orEmpty(),
                                    spotterUsername = currentUser?.username ?: "Spotter",
                                    onBitmapCaptured = { bmp -> viewModel.setCapturedBitmap(bmp, autoAnalyze = true) },
                                    onBurstCaptured = { frames -> viewModel.setCapturedBurstBitmaps(frames, autoAnalyze = true) },
                                    onPhotoImported = { bmp ->
                                        viewModel.importUploadedPhotoToGarage(bmp) {
                                            navigateToTab(ROUTE_HOME)
                                        }
                                    },
                                    onDismissImportError = viewModel::clearImportError,
                                    onRotatePhoto = viewModel::rotateCapturedPhoto,
                                    onCropPhoto = viewModel::cropCapturedPhoto,
                                    onAnalyzePhoto = viewModel::analyzeCurrentPhoto,
                                    onAnalyzeWithGeminiFallback = viewModel::analyzeCurrentPhotoWithGeminiFallback,
                                    onManualVehicleSelected = viewModel::selectManualVehicle,
                                    onSelectVehicle = viewModel::selectDetectedVehicle,
                                    onRunOnlineResearch = viewModel::runOnlineResearchOnCandidate,
                                    onApplyAlternative = viewModel::applyAlternativeIdentification,
                                    onReportIncorrectAi = viewModel::reportIncorrectAi,
                                    onSubmitSighting = viewModel::submitVerifiedSighting,
                                    onResetCapture = viewModel::clearCaptureSession,
                                    onNavigateToGarage = { navigateToTab(ROUTE_HOME) }
                                )
                            }
                            composable(ROUTE_EVENTS) {
                                EventsScreen(
                                    userState = userState,
                                    missionsState = missionsState,
                                    discoverState = discoverState,
                                    hasUnreadNotifications = hasUnreadNotifications,
                                    onOpenCamera = { navigateToTab(ROUTE_CAMERA) },
                                    onOpenRivals = { navigateToTab(ROUTE_RIVALS) },
                                    onOpenMessages = { activeOverlay = TopModalOverlay.Messages },
                                    onOpenNotifications = { activeOverlay = TopModalOverlay.Notifications },
                                    onOpenProfile = { activeOverlay = TopModalOverlay.Profile() },
                                    onClaimMission = viewModel::claimMission
                                )
                            }
                            composable(ROUTE_RIVALS) {
                                RivalsScreen(
                                    currentUser = currentUser,
                                    discoverState = discoverState,
                                    leaderboardState = leaderboardState,
                                    garage = garage,
                                    crewsState = crewsState,
                                    likedPostIds = likedPostIds,
                                    researchState = encyclopediaResearch,
                                    hasUnreadNotifications = hasUnreadNotifications,
                                    onOpenMessages = { activeOverlay = TopModalOverlay.Messages },
                                    onOpenNotifications = { activeOverlay = TopModalOverlay.Notifications },
                                    onOpenProfile = { activeOverlay = TopModalOverlay.Profile() },
                                    onOpenLeagues = { activeOverlay = TopModalOverlay.Profile(ProfileSectionTab.PROGRESS) },
                                    onCheckPostLiked = viewModel::checkPostLiked,
                                    onToggleLike = viewModel::toggleLikePost,
                                    observeComments = viewModel::observeComments,
                                    onAddComment = viewModel::addComment,
                                    onToggleFollow = viewModel::toggleFollowPlayer,
                                    onResearchOnline = viewModel::researchCatalogOnline,
                                    onCreateCrew = viewModel::createCrew,
                                    onJoinCrew = viewModel::joinCrew,
                                    onLeaveCrew = viewModel::leaveCrew,
                                    onOpenCamera = { navigateToTab(ROUTE_CAMERA) }
                                )
                            }
                        }

                        if (!useRail && activeOverlay is TopModalOverlay.None) {
                            CaringBottomDock(
                                currentRoute = currentRoute,
                                onNavigate = ::navigateToTab,
                                hasClaimableEvents = hasClaimableEvents,
                                isShutterArmed = isLiveCameraShutter,
                                isShutterEnabled = isShutterEnabled,
                                onCenterClick = {
                                    if (isLiveCameraShutter) {
                                        if (isShutterEnabled) cameraShutterTrigger++
                                    } else {
                                        navigateToTab(ROUTE_CAMERA)
                                    }
                                },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 96.dp)
                        )
                    }
                }

                // Full-Screen Profile / Notifications / Messages Modals (X close button + BackHandler)
                AnimatedVisibility(
                    visible = activeOverlay !is TopModalOverlay.None,
                    enter = if (lowEndMode) EnterTransition.None else slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
                    exit = if (lowEndMode) ExitTransition.None else slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut()
                ) {
                    when (val ov = activeOverlay) {
                        is TopModalOverlay.Profile -> {
                            ProfileScreen(
                                userState = userState,
                                garage = garage,
                                leaderboard = leaderboard,
                                userEmail = userEmail,
                                lowEndMode = lowEndMode,
                                githubRepo = githubRepo,
                                githubUpdateState = githubUpdateState,
                                githubDownloadState = githubDownloadState,
                                appTheme = appTheme,
                                activeCardHolder = cardHolder,
                                initialSection = ov.section,
                                onClose = { activeOverlay = TopModalOverlay.None },
                                onToggleLowEndMode = viewModel::setLowEndMode,
                                onCheckGithubUpdates = { repo -> viewModel.checkForGitHubUpdates(repo) },
                                onDownloadGithubUpdate = { viewModel.downloadLatestUpdate(context.applicationContext.cacheDir) },
                                onCancelGithubUpdateDownload = viewModel::cancelUpdateDownload,
                                onSelectOrUnlockTheme = viewModel::selectOrUnlockTheme,
                                onSelectOrUnlockCardHolder = viewModel::selectOrUnlockCardHolder,
                                onPurchaseOrEquipCosmetic = viewModel::purchaseOrEquipCosmetic,
                                onPurchaseStreakFreeze = viewModel::purchaseStreakFreeze,
                                onUpdateSettings = viewModel::updateProfileSettings,
                                onSubmitAppeal = viewModel::submitAppeal,
                                onSignOut = {
                                    activeOverlay = TopModalOverlay.None
                                    onSignOutSession()
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }

                        is TopModalOverlay.Notifications -> {
                            NotificationsOverlayScreen(
                                user = currentUser,
                                missions = missions,
                                discoverPosts = discoverPosts,
                                onClose = { activeOverlay = TopModalOverlay.None },
                                onOpenEvents = { navigateToTab(ROUTE_EVENTS) },
                                onOpenReleaseNotes = { activeOverlay = TopModalOverlay.Profile(ProfileSectionTab.SYSTEM) }
                            )
                        }

                        is TopModalOverlay.Messages -> {
                            MessagesOverlayScreen(
                                user = currentUser,
                                leaderboard = leaderboard,
                                onClose = { activeOverlay = TopModalOverlay.None },
                                onOpenRivalsBoard = { navigateToTab(ROUTE_RIVALS) },
                                onOpenAppeals = { activeOverlay = TopModalOverlay.Profile(ProfileSectionTab.ACCOUNT) }
                            )
                        }

                        TopModalOverlay.None -> Unit
                    }
                }
            }
        }
    }
}
