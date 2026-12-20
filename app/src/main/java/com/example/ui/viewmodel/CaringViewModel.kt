package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.DeviceLocationHelper
import com.example.core.DevicePosition
import com.example.core.GitHubUpdateChecker
import com.example.core.GitHubUpdateInfo
import com.example.core.ImageProcessor
import com.example.core.PerformancePreferences
import com.example.core.PhotoQualityReport
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.AlternativeIdentification
import com.example.data.model.BoundingBoxNorm
import com.example.data.model.Crew
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.MissionState
import com.example.data.model.MultiVehicleAnalysis
import com.example.data.model.PostComment
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.data.model.RarityTier
import com.example.data.model.RecognitionStage
import com.example.data.model.VehicleSighting
import com.example.data.repository.CaringRepository
import com.example.data.repository.CraftAction
import com.example.data.repository.SightingSubmissionOutcome
import com.example.data.repository.SightingSubmissionRequest
import com.example.ui.theme.CaringAppTheme
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "CaringViewModel"

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class CapturePipelineState(
    val activeBitmap: Bitmap? = null,
    val burstBitmaps: List<Bitmap> = emptyList(),
    val qualityReport: PhotoQualityReport? = null,
    val perceptualHash: String = "",
    val duplicateMatch: VehicleSighting? = null,
    val isAnalyzing: Boolean = false,
    val currentStage: RecognitionStage? = null,
    val analysis: MultiVehicleAnalysis? = null,
    val selectedVehicleIndex: Int = 0,
    val errorMessage: String? = null,
    val isUnidentified: Boolean = false,
    val unidentifiedTopGuess: String? = null,
    val unidentifiedTopConfidence: Int? = null,
    val missingRoboflowKey: Boolean = false,
    val roboflowDetectedName: String? = null,
    val roboflowConfidencePercent: Int? = null,
    val isSubmitting: Boolean = false,
    val lastOutcome: SightingSubmissionOutcome? = null,
    val isResearchingOnline: Boolean = false
)

data class EncyclopediaResearchState(
    val isLoading: Boolean = false,
    val query: String = "",
    val result: String? = null,
    val error: String? = null
)

data class ImportDetectionState(
    val isDetecting: Boolean = false,
    val currentStage: RecognitionStage? = null,
    val pendingBitmap: Bitmap? = null,
    val errorMessage: String? = null
)

data class DevelopState(
    val developingSightingId: String? = null,
    val errorMessage: String? = null
)

sealed interface GitHubDownloadState {
    data object Idle : GitHubDownloadState
    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progress: Float?
    ) : GitHubDownloadState
    data class Downloaded(
        val apkFile: java.io.File,
        val sizeBytes: Long
    ) : GitHubDownloadState
    data class Failed(val message: String) : GitHubDownloadState
}

sealed interface GitHubUpdateUiState {
    data object Idle : GitHubUpdateUiState
    data object Checking : GitHubUpdateUiState
    data class Ready(
        val info: GitHubUpdateInfo,
        val checkTimestampMs: Long = System.currentTimeMillis()
    ) : GitHubUpdateUiState
    data class Error(val message: String) : GitHubUpdateUiState
}

class CaringViewModel(
    private val repository: CaringRepository,
    private val performancePreferences: PerformancePreferences,
    private val currentUserId: String,
    initialDisplayName: String?
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(defaultMessage: String): StateFlow<DataUiState<T>> =
        map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(TAG, defaultMessage, rootError)
                emit(DataUiState.Error(rootError.localizedMessage ?: defaultMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataUiState.Loading
            )

    val privateUserState: StateFlow<DataUiState<PrivateUser?>> =
        repository.observePrivateUser(currentUserId)
            .toUiState("Failed to load player profile")

    val garageState: StateFlow<DataUiState<List<VehicleSighting>>> =
        repository.observeGarage(currentUserId)
            .toUiState("Failed to load car collection")

    val missionsState: StateFlow<DataUiState<List<MissionState>>> =
        repository.observeMissions(currentUserId)
            .toUiState("Failed to load missions")

    val leaderboardState: StateFlow<DataUiState<List<PublicProfile>>> =
        repository.observePublicLeaderboard()
            .toUiState("Failed to load leaderboard")

    val discoverFeedState: StateFlow<DataUiState<List<DiscoverPost>>> =
        repository.observeDiscoverFeed()
            .toUiState("Failed to load discover feed")

    val crewsState: StateFlow<DataUiState<List<Crew>>> =
        repository.observeCrews()
            .toUiState("Failed to load crews")

    private val _captureState = MutableStateFlow(CapturePipelineState())
    val captureState: StateFlow<CapturePipelineState> = _captureState.asStateFlow()

    private val _encyclopediaResearch = MutableStateFlow(EncyclopediaResearchState())
    val encyclopediaResearch: StateFlow<EncyclopediaResearchState> = _encyclopediaResearch.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _identifyingImportedId = MutableStateFlow<String?>(null)
    val identifyingImportedId: StateFlow<String?> = _identifyingImportedId.asStateFlow()

    private val _importState = MutableStateFlow(ImportDetectionState())
    val importState: StateFlow<ImportDetectionState> = _importState.asStateFlow()

    private val _developState = MutableStateFlow(DevelopState())
    val developState: StateFlow<DevelopState> = _developState.asStateFlow()

    val lowEndMode: StateFlow<Boolean> = performancePreferences.lowEndModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = BuildConfig.IS_LITE_EDITION
        )


    val githubRepo: StateFlow<String> = performancePreferences.githubRepoFlow
        .map { saved ->
            GitHubUpdateChecker.normalizeRepoSlug(saved)
                .ifBlank { GitHubUpdateChecker.normalizeRepoSlug(BuildConfig.GITHUB_REPO) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = GitHubUpdateChecker.normalizeRepoSlug(BuildConfig.GITHUB_REPO)
        )

    val appTheme: StateFlow<CaringAppTheme> = performancePreferences.appThemeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = CaringAppTheme.OBSIDIAN_CRIMSON
        )

    val cardHolder: StateFlow<String> = performancePreferences.cardHolderFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = "holder_sleeve"
        )

    private val _githubUpdateState = MutableStateFlow<GitHubUpdateUiState>(GitHubUpdateUiState.Idle)
    val githubUpdateState: StateFlow<GitHubUpdateUiState> = _githubUpdateState.asStateFlow()

    private val _githubDownloadState = MutableStateFlow<GitHubDownloadState>(GitHubDownloadState.Idle)
    val githubDownloadState: StateFlow<GitHubDownloadState> = _githubDownloadState.asStateFlow()

    private val _devicePosition = MutableStateFlow<DevicePosition?>(null)
    val devicePosition: StateFlow<DevicePosition?> = _devicePosition.asStateFlow()

    private var positionAppliedToProfile = false
    private var analyzeJob: Job? = null
    private var downloadUpdateJob: Job? = null

    fun refreshDevicePosition(context: Context) {
        if (!DeviceLocationHelper.hasLocationPermission(context)) return
        viewModelScope.launch {
            val resolved = DeviceLocationHelper.resolveDevicePosition(context.applicationContext)
            if (resolved != null) {
                _devicePosition.value = resolved
            }
        }
    }

    fun syncInitialPositionToProfile(user: PrivateUser, pos: DevicePosition) {
        if (positionAppliedToProfile) return
        val hasRealPlace = pos.city.isNotBlank() || pos.country.isNotBlank()
        if (!hasRealPlace) return
        val needsLocationSync = user.city.isBlank() &&
            (user.country.isBlank() || user.country.equals("Global", ignoreCase = true))
        if (!needsLocationSync) {
            positionAppliedToProfile = true
            return
        }
        positionAppliedToProfile = true
        viewModelScope.launch {
            repository.updateProfileSettings(
                username = user.username,
                country = pos.country.ifBlank { user.country },
                city = pos.city,
                favoriteVehicle = user.favoriteVehicle,
                shareLocationDefault = true,
                publicGarage = user.publicGarage
            )
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(initialDisplayName).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Account initialization failed."
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearImportError() {
        _importState.update { it.copy(errorMessage = null) }
    }

    fun clearDevelopError() {
        _developState.update { it.copy(errorMessage = null) }
    }

    fun setLowEndMode(enabled: Boolean) {
        viewModelScope.launch {
            performancePreferences.setLowEndMode(enabled)
            if (enabled) {
                ImageProcessor.trimCacheForLowEnd()
            }
            _statusBanner.value = if (enabled) {
                "Low-End Performance Mode enabled — lighter rendering & smoother frame pacing active."
            } else {
                "Standard High-Fidelity Mode enabled."
            }
        }
    }


    fun setGithubRepo(repoSlug: String) {
        viewModelScope.launch {
            val normalized = GitHubUpdateChecker.normalizeRepoSlug(repoSlug).ifBlank { repoSlug.trim() }
            performancePreferences.setGithubRepo(normalized)
        }
    }

    fun checkForGitHubUpdates(repoOverride: String? = null) {
        val raw = repoOverride ?: githubRepo.value
        val slug = GitHubUpdateChecker.normalizeRepoSlug(raw)
            .ifBlank { GitHubUpdateChecker.normalizeRepoSlug(BuildConfig.GITHUB_REPO) }
        if (slug.isEmpty()) {
            _githubUpdateState.value = GitHubUpdateUiState.Error("GitHub repository is not linked yet.")
            return
        }
        downloadUpdateJob?.cancel()
        downloadUpdateJob = null
        _githubDownloadState.value = GitHubDownloadState.Idle
        viewModelScope.launch {
            performancePreferences.setGithubRepo(slug)
            _githubUpdateState.value = GitHubUpdateUiState.Checking
            GitHubUpdateChecker.checkForUpdates(
                repoInput = slug,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            ).onSuccess { info ->
                _githubUpdateState.value = GitHubUpdateUiState.Ready(
                    info = info,
                    checkTimestampMs = System.currentTimeMillis()
                )
            }.onFailure { err ->
                _githubUpdateState.value = GitHubUpdateUiState.Error(
                    err.localizedMessage ?: "Unable to reach GitHub releases for $slug."
                )
            }
        }
    }

    fun downloadLatestUpdate(cacheDir: java.io.File) {
        val ready = _githubUpdateState.value as? GitHubUpdateUiState.Ready ?: return
        val info = ready.info
        if (!GitHubUpdateChecker.isDirectApkDownloadUrl(info.downloadUrl)) {
            _githubDownloadState.value = GitHubDownloadState.Failed(
                "This GitHub release does not contain a direct .apk asset."
            )
            return
        }
        downloadUpdateJob?.cancel()
        val expectedTotal = info.assetSizeBytes ?: -1L
        _githubDownloadState.value = GitHubDownloadState.Downloading(
            bytesDownloaded = 0L,
            totalBytes = expectedTotal,
            progress = if (expectedTotal > 0L) 0f else null
        )
        downloadUpdateJob = viewModelScope.launch {
            try {
                val updatesDir = java.io.File(cacheDir, "updates")
                val fileName = GitHubUpdateChecker.sanitizeApkFileName(
                    assetName = info.assetName,
                    remoteVersionName = info.remoteVersionName
                )
                val destFile = java.io.File(updatesDir, fileName)
                val result = GitHubUpdateChecker.downloadApkToFile(
                    downloadUrl = info.downloadUrl,
                    destFile = destFile,
                    expectedSizeBytes = info.assetSizeBytes,
                    onProgress = { bytesRead, totalBytes ->
                        val ratio = if (totalBytes > 0L) {
                            (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            null
                        }
                        _githubDownloadState.value = GitHubDownloadState.Downloading(
                            bytesDownloaded = bytesRead,
                            totalBytes = totalBytes,
                            progress = ratio
                        )
                    }
                )
                result.onSuccess { downloadedFile ->
                    _githubDownloadState.value = GitHubDownloadState.Downloaded(
                        apkFile = downloadedFile,
                        sizeBytes = downloadedFile.length()
                    )
                }.onFailure { err ->
                    _githubDownloadState.value = GitHubDownloadState.Failed(
                        err.localizedMessage ?: "APK download failed."
                    )
                }
            } catch (ce: CancellationException) {
                _githubDownloadState.value = GitHubDownloadState.Idle
                throw ce
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadUpdateJob?.cancel()
        downloadUpdateJob = null
        _githubDownloadState.value = GitHubDownloadState.Idle
    }

    fun selectOrUnlockTheme(theme: CaringAppTheme) {
        val user = (privateUserState.value as? DataUiState.Success)?.data
        val isOwned = theme.costCoins == 0L || (user != null && theme.id in user.unlockedCosmetics)
        viewModelScope.launch {
            if (isOwned) {
                performancePreferences.setAppTheme(theme.id)
                _statusBanner.value = "Theme switched to ${theme.displayName}."
            } else if (user != null) {
                repository.purchaseOrEquipCosmetic(user, theme.id)
                    .onSuccess {
                        performancePreferences.setAppTheme(theme.id)
                        _statusBanner.value = "Unlocked & applied ${theme.displayName}!"
                    }
                    .onFailure {
                        _statusBanner.value = it.localizedMessage ?: "Cannot unlock theme."
                    }
            } else {
                _statusBanner.value = "Profile not ready yet."
            }
        }
    }

    fun selectOrUnlockCardHolder(holderId: String) {
        val item = GameCatalog.cosmetics.firstOrNull { it.id == holderId && it.category == "CardHolder" } ?: return
        val user = (privateUserState.value as? DataUiState.Success)?.data
        val isOwned = item.costCoins == 0L || (user != null && item.id in user.unlockedCosmetics)
        viewModelScope.launch {
            if (isOwned) {
                performancePreferences.setCardHolder(item.id)
                _statusBanner.value = "Card holder switched to ${item.name}."
            } else if (user != null) {
                repository.purchaseOrEquipCosmetic(user, item.id)
                    .onSuccess {
                        performancePreferences.setCardHolder(item.id)
                        _statusBanner.value = "Unlocked & equipped ${item.name}!"
                    }
                    .onFailure {
                        _statusBanner.value = it.localizedMessage ?: "Cannot unlock card holder."
                    }
            } else {
                _statusBanner.value = "Profile not ready yet."
            }
        }
    }

    fun reportImportDecodeFailure(message: String) {
        _statusBanner.value = message
    }

    fun clearResearchState() {
        _encyclopediaResearch.value = EncyclopediaResearchState()
    }

    fun clearCaptureSession() {
        analyzeJob?.cancel()
        _captureState.value = CapturePipelineState()
    }

    fun importUploadedPhotoToGarage(bitmap: Bitmap, onImported: () -> Unit) {
        // Scanning and AI photo import disabled.
    }

    fun identifyImportedSighting(sighting: VehicleSighting) {
        // AI identification disabled.
    }

    fun researchCatalogOnline(query: String) {
        // Online AI research disabled.
    }

    fun toggleFavorite(sighting: VehicleSighting) {
        viewModelScope.launch {
            repository.toggleFavoriteSighting(sighting).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update favorite."
            }
        }
    }

    fun developVehicleToStudio(sighting: VehicleSighting) {
        // AI Studio image generation disabled.
    }

    fun deleteSighting(sightingId: String) {
        viewModelScope.launch {
            repository.deleteSighting(sightingId)
                .onSuccess { _statusBanner.value = "Sighting removed from garage." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete sighting." }
        }
    }

    fun claimDailyReward() {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.claimDailyReward(user)
                .onSuccess { coins -> _statusBanner.value = "Daily check-in claimed: +100 XP & +$coins Coins!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Already claimed today." }
        }
    }

    fun claimMission(mission: MissionState) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.claimMissionReward(user, mission)
                .onSuccess { _statusBanner.value = "Mission reward claimed!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not claim reward." }
        }
    }

    fun purchaseOrEquipCosmetic(itemId: String) {
        val item = GameCatalog.cosmetics.firstOrNull { it.id == itemId }
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.purchaseOrEquipCosmetic(user, itemId)
                .onSuccess {
                    when (item?.category) {
                        "AppTheme" -> {
                            performancePreferences.setAppTheme(item.id)
                            _statusBanner.value = "${item.name} theme activated!"
                        }
                        "CardHolder" -> {
                            performancePreferences.setCardHolder(item.id)
                            _statusBanner.value = "${item.name} holder equipped!"
                        }
                        else -> _statusBanner.value = "Cosmetic equipped!"
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Cannot equip item." }
        }
    }

    fun purchaseStreakFreeze() {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.purchaseStreakFreeze(user)
                .onSuccess { count -> _statusBanner.value = "Streak Freeze acquired! ($count/${GameCatalog.MAX_STREAK_FREEZES} ready)" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not purchase Streak Freeze." }
        }
    }

    fun toggleGrailWishlist(manufacturer: String, model: String) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.toggleGrailWishlist(user, manufacturer, model)
                .onSuccess { added ->
                    _statusBanner.value = if (added) {
                        "Pinned $manufacturer $model to Grail Wishlist!"
                    } else {
                        "Removed $manufacturer $model from Grail Wishlist."
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not update Grail Wishlist." }
        }
    }

    fun craftDuplicateCards(duplicates: List<VehicleSighting>, action: CraftAction) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.craftDuplicateCards(user, duplicates, action)
                .onSuccess { msg -> _statusBanner.value = msg }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Crafting failed." }
        }
    }

    fun createCrew(name: String, tag: String) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createCrew(user, name, tag)
                .onSuccess { crew -> _statusBanner.value = "Founded [${crew.tag}] ${crew.name}!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not create crew." }
        }
    }

    fun joinCrew(crew: Crew) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinCrew(user, crew)
                .onSuccess { _statusBanner.value = "Joined [${crew.tag}] ${crew.name}!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not join crew." }
        }
    }

    fun leaveCrew(crew: Crew) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.leaveCrew(user, crew)
                .onSuccess { _statusBanner.value = "Left [${crew.tag}] ${crew.name}." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not leave crew." }
        }
    }

    fun updateProfileSettings(
        username: String,
        country: String,
        city: String,
        favoriteVehicle: String,
        shareLocationDefault: Boolean,
        publicGarage: Boolean
    ) {
        viewModelScope.launch {
            repository.updateProfileSettings(
                username = username,
                country = country,
                city = city,
                favoriteVehicle = favoriteVehicle,
                shareLocationDefault = shareLocationDefault,
                publicGarage = publicGarage
            ).onSuccess {
                _statusBanner.value = "Profile saved."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save profile."
            }
        }
    }

    fun toggleFollowPlayer(targetUid: String) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.toggleFollowPlayer(user, targetUid).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Follow action failed."
            }
        }
    }

    fun checkPostLiked(postId: String) {
        viewModelScope.launch {
            val liked = repository.isPostLikedByMe(postId)
            _likedPostIds.update { if (liked) it + postId else it - postId }
        }
    }

    fun toggleLikePost(postId: String) {
        viewModelScope.launch {
            repository.toggleLikePost(postId).onSuccess { nowLiked ->
                _likedPostIds.update { if (nowLiked) it + postId else it - postId }
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Like failed."
            }
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = repository.observeComments(postId)

    fun addComment(postId: String, text: String) {
        val username = (privateUserState.value as? DataUiState.Success)?.data?.username ?: "Spotter"
        viewModelScope.launch {
            repository.addComment(postId, username, text).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to post comment."
            }
        }
    }

    fun submitAppeal(sightingSummary: String, explanation: String) {
        viewModelScope.launch {
            repository.submitAppeal(sightingSummary, explanation)
                .onSuccess { _statusBanner.value = "Appeal submitted for review." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Appeal submission failed." }
        }
    }
}
