package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.repository.CaringRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.CameraSpotScreen
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CaringTheme
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TitaniumMuted
import com.example.ui.viewmodel.CaringViewModel
import com.example.ui.viewmodel.DataUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_HOME = "home"
const val ROUTE_DISCOVER = "discover"
const val ROUTE_CAMERA = "camera"
const val ROUTE_COLLECTION = "collection"
const val ROUTE_LEADERBOARDS = "leaderboards"
const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab(ROUTE_DISCOVER, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTab(ROUTE_CAMERA, "Camera", Icons.Filled.CameraAlt, Icons.Outlined.CameraAlt),
    NavTab(ROUTE_COLLECTION, "Garage", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    NavTab(ROUTE_LEADERBOARDS, "Ranks", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    NavTab(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            CaringTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBlack) {
                    CaringAppRoot()
                }
            }
        }
    }
}

@Composable
fun CaringAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            CaringMainScaffold(
                currentUserId = user.uid,
                displayName = user.displayName
            )
        }
    }
}

@Composable
fun CaringMainScaffold(
    currentUserId: String,
    displayName: String?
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
                    repository = CaringRepository(db),
                    aiEngine = VehicleRecognitionEngine(),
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
    val captureState by viewModel.captureState.collectAsStateWithLifecycle()
    val encyclopediaResearch by viewModel.encyclopediaResearch.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val identifyingImportedId by viewModel.identifyingImportedId.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val banner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        if (!banner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(banner!!)
            viewModel.clearStatusBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = CarbonSurface) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = CrimsonRed,
                                    indicatorColor = CrimsonRed,
                                    unselectedIconColor = TitaniumMuted,
                                    unselectedTextColor = TitaniumMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = CarbonSurface) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = CrimsonRed,
                                    indicatorColor = CrimsonRed,
                                    unselectedIconColor = TitaniumMuted,
                                    unselectedTextColor = TitaniumMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                userState = userState,
                                garageState = garageState,
                                missionsState = missionsState,
                                onOpenCamera = { navigateToTab(ROUTE_CAMERA) },
                                onOpenGarage = { navigateToTab(ROUTE_COLLECTION) },
                                onOpenDiscover = { navigateToTab(ROUTE_DISCOVER) },
                                onClaimDailyReward = viewModel::claimDailyReward,
                                onClaimMission = viewModel::claimMission
                            )
                        }
                        composable(ROUTE_DISCOVER) {
                            DiscoverScreen(
                                discoverState = discoverState,
                                likedPostIds = likedPostIds,
                                researchState = encyclopediaResearch,
                                onCheckPostLiked = viewModel::checkPostLiked,
                                onToggleLike = viewModel::toggleLikePost,
                                observeComments = viewModel::observeComments,
                                onAddComment = viewModel::addComment,
                                onResearchOnline = viewModel::researchCatalogOnline
                            )
                        }
                        composable(ROUTE_CAMERA) {
                            val defaultLoc = (userState as? DataUiState.Success)?.data?.shareLocationDefault ?: false
                            CameraSpotScreen(
                                captureState = captureState,
                                importState = importState,
                                defaultShareLocation = defaultLoc,
                                onBitmapCaptured = viewModel::setCapturedBitmap,
                                onPhotoImported = { bmp ->
                                    viewModel.importUploadedPhotoToGarage(bmp) {
                                        navigateToTab(ROUTE_COLLECTION)
                                    }
                                },
                                onDismissImportError = viewModel::clearImportError,
                                onRotatePhoto = viewModel::rotateCapturedPhoto,
                                onCropPhoto = viewModel::cropCapturedPhoto,
                                onAnalyzePhoto = viewModel::analyzeCurrentPhoto,
                                onSelectVehicle = viewModel::selectDetectedVehicle,
                                onRunOnlineResearch = viewModel::runOnlineResearchOnCandidate,
                                onApplyAlternative = viewModel::applyAlternativeIdentification,
                                onReportIncorrectAi = viewModel::reportIncorrectAi,
                                onSubmitSighting = viewModel::submitVerifiedSighting,
                                onResetCapture = viewModel::clearCaptureSession,
                                onNavigateToGarage = { navigateToTab(ROUTE_COLLECTION) }
                            )
                        }
                        composable(ROUTE_COLLECTION) {
                            CollectionScreen(
                                garageState = garageState,
                                identifyingImportedId = identifyingImportedId,
                                onOpenCamera = { navigateToTab(ROUTE_CAMERA) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeleteSighting = viewModel::deleteSighting,
                                onIdentifyImported = viewModel::identifyImportedSighting
                            )
                        }
                        composable(ROUTE_LEADERBOARDS) {
                            LeaderboardsScreen(
                                currentUser = (userState as? DataUiState.Success)?.data,
                                leaderboardState = leaderboardState,
                                onToggleFollow = viewModel::toggleFollowPlayer
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                userState = userState,
                                onPurchaseOrEquipCosmetic = viewModel::purchaseOrEquipCosmetic,
                                onUpdateSettings = viewModel::updateProfileSettings,
                                onSubmitAppeal = viewModel::submitAppeal,
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
