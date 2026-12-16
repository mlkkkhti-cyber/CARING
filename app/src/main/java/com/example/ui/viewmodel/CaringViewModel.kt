package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.DetectorMethod
import com.example.core.DeviceLocationHelper
import com.example.core.DevicePosition
import com.example.core.GitHubUpdateChecker
import com.example.core.GitHubUpdateInfo
import com.example.core.ImageProcessor
import com.example.core.PerformancePreferences
import com.example.core.PhotoQualityReport
import com.example.data.ai.CarDetectionResult
import com.example.data.ai.CarDetectorService
import com.example.data.ai.OnlineSpecResearchResult
import com.example.data.ai.VehicleRecognitionEngine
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
    val result: OnlineSpecResearchResult? = null,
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
    private val aiEngine: VehicleRecognitionEngine,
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

    val detectorMethod: StateFlow<DetectorMethod> = performancePreferences.detectorMethodFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = DetectorMethod.ROBOFLOW_UNIVERSE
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

    fun setDetectorMethod(method: DetectorMethod) {
        viewModelScope.launch {
            performancePreferences.setDetectorMethod(method)
            _statusBanner.value = "AI Detector set to ${method.title}."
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

    fun setCapturedBitmap(bitmap: Bitmap, autoAnalyze: Boolean = true) {
        setCapturedBurstBitmaps(listOf(bitmap), autoAnalyze = autoAnalyze)
    }

    fun setCapturedBurstBitmaps(bitmaps: List<Bitmap>, autoAnalyze: Boolean = true) {
        if (bitmaps.isEmpty()) return
        analyzeJob?.cancel()
        val capturedNonce = System.nanoTime()
        val primary = bitmaps.first()
        _captureState.value = CapturePipelineState(
            activeBitmap = primary,
            burstBitmaps = bitmaps,
            isAnalyzing = autoAnalyze,
            currentStage = if (autoAnalyze) RecognitionStage.PREPROCESSING else null
        )
        analyzeJob = viewModelScope.launch {
            val ranked = withContext(Dispatchers.Default) {
                ImageProcessor.rankBurstFrames(bitmaps)
            }
            val bestFrame = ranked.firstOrNull()?.bitmap ?: primary
            val report = ranked.firstOrNull()?.quality ?: withContext(Dispatchers.Default) {
                ImageProcessor.assessPhotoQuality(bestFrame)
            }
            val hash = withContext(Dispatchers.Default) {
                ImageProcessor.computePerceptualHash(bestFrame)
            }
            if (_captureState.value.activeBitmap !== primary) return@launch
            val existingGarage = (garageState.value as? DataUiState.Success)?.data.orEmpty().filter { !it.imported }
            val duplicate = existingGarage.firstOrNull {
                it.perceptualHash.isNotBlank() &&
                    ImageProcessor.hammingDistance(hash, it.perceptualHash) <= 6
            }
            _captureState.update {
                it.copy(
                    activeBitmap = bestFrame,
                    burstBitmaps = ranked.map { f -> f.bitmap }.ifEmpty { bitmaps },
                    qualityReport = report,
                    perceptualHash = hash,
                    duplicateMatch = duplicate
                )
            }
            if (autoAnalyze) {
                runRecognitionPipeline(bestFrame, report, ranked.map { it.bitmap }.ifEmpty { bitmaps })
            }
        }
        Log.d(TAG, "Capture session updated ($capturedNonce, frames=${bitmaps.size})")
    }

    fun rotateCapturedPhoto() {
        val bmp = _captureState.value.activeBitmap ?: return
        viewModelScope.launch {
            val rotated = withContext(Dispatchers.Default) { ImageProcessor.rotateBitmap(bmp, 90f) }
            setCapturedBitmap(rotated, autoAnalyze = false)
        }
    }

    fun cropCapturedPhoto(aspect: Float) {
        val bmp = _captureState.value.activeBitmap ?: return
        viewModelScope.launch {
            val cropped = withContext(Dispatchers.Default) { ImageProcessor.cropCenterAspect(bmp, aspect) }
            setCapturedBitmap(cropped, autoAnalyze = false)
        }
    }

    fun clearCaptureSession() {
        analyzeJob?.cancel()
        _captureState.value = CapturePipelineState()
    }

    fun importUploadedPhotoToGarage(bitmap: Bitmap, onImported: () -> Unit) {
        viewModelScope.launch {
            _importState.value = ImportDetectionState(
                isDetecting = true,
                currentStage = RecognitionStage.PREPROCESSING,
                pendingBitmap = bitmap,
                errorMessage = null
            )
            try {
                val blank = withContext(Dispatchers.Default) { ImageProcessor.isUnusableBlankFrame(bitmap) }
                if (blank) {
                    _importState.value = ImportDetectionState(
                        isDetecting = false,
                        errorMessage = "Uploaded image is blank or unreadable. Pick a clearer photo."
                    )
                    return@launch
                }

                val report = withContext(Dispatchers.Default) { ImageProcessor.assessPhotoQuality(bitmap) }
                val result = aiEngine.analyzePhotograph(
                    bitmap = bitmap,
                    qualityHint = report,
                    lowEndMode = lowEndMode.value,
                    detectorMethod = detectorMethod.value
                ) { stage ->
                    _importState.update { it.copy(currentStage = stage) }
                }
                val lead = result.vehicles.firstOrNull()
                if (!VehicleRecognitionEngine.hasConfirmedCar(result) || lead == null) {
                    val reason = result.rejectionReason.ifBlank {
                        "No car or bike detected in this image. Only photos containing a recognizable subject can go into your Garage."
                    }
                    _importState.value = ImportDetectionState(
                        isDetecting = false,
                        currentStage = null,
                        errorMessage = reason
                    )
                    return@launch
                }

                val (hash, compressedBase64) = withContext(Dispatchers.Default) {
                    ImageProcessor.computePerceptualHash(bitmap) to
                        ImageProcessor.compressForFirestoreBase64(bitmap)
                }
                val evidenceText = (lead.visualEvidence + listOfNotNull(
                    lead.disambiguationNote.takeIf { it.isNotBlank() },
                    lead.estimatedSpecs.takeIf { it.isNotBlank() }
                )).joinToString(" • ")

                repository.importUploadedPhotoToGarage(
                    manufacturer = lead.manufacturer,
                    model = lead.model,
                    generation = lead.generation,
                    yearEstimate = lead.yearRange,
                    trim = lead.trim,
                    rarity = lead.rarity,
                    paintColor = lead.paintColor,
                    paintFinish = lead.paintFinish,
                    photoBase64 = compressedBase64,
                    perceptualHash = hash,
                    photoQualityScore = report.score,
                    aiConfidenceModel = lead.modelConfidence,
                    aiConfidenceGeneration = lead.generationConfidence,
                    aiConfidenceVariant = lead.variantConfidence,
                    visualEvidence = evidenceText,
                    researchSources = lead.webSources.joinToString(", ") { "${it.title} (${it.url})" }
                ).onSuccess {
                    _captureState.value = CapturePipelineState()
                    _importState.value = ImportDetectionState()
                    _statusBanner.value = "Detected ${lead.manufacturer} ${lead.model} (${lead.generation}) — Saved to Garage as IMPORTED (0 XP)."
                    onImported()
                }.onFailure { err ->
                    _importState.value = ImportDetectionState(
                        isDetecting = false,
                        errorMessage = err.localizedMessage ?: "Failed to save detected car to Garage."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Imported car detection timed out", e)
                _importState.value = ImportDetectionState(
                    isDetecting = false,
                    errorMessage = "Car detection timed out. Check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Imported car detection failed", e)
                _importState.value = ImportDetectionState(
                    isDetecting = false,
                    errorMessage = e.localizedMessage ?: "AI car detection failed."
                )
            }
        }
    }

    fun identifyImportedSighting(sighting: VehicleSighting) {
        if (!sighting.imported) return
        viewModelScope.launch {
            _identifyingImportedId.value = sighting.id
            try {
                val bmp = withContext(Dispatchers.Default) {
                    ImageProcessor.decodeBase64Bitmap(sighting.photoBase64)
                } ?: run {
                    _statusBanner.value = "Could not decode imported photo."
                    return@launch
                }
                val report = withContext(Dispatchers.Default) { ImageProcessor.assessPhotoQuality(bmp) }
                val result = aiEngine.analyzePhotograph(
                    bitmap = bmp,
                    qualityHint = report,
                    lowEndMode = lowEndMode.value,
                    detectorMethod = detectorMethod.value
                ) { }
                val first = result.vehicles.firstOrNull()
                if (!VehicleRecognitionEngine.hasConfirmedCar(result) || first == null) {
                    _statusBanner.value = result.rejectionReason.ifBlank {
                        "No vehicle clearly detected in imported image."
                    }
                } else {
                    val evidenceText = (first.visualEvidence + listOfNotNull(
                        first.disambiguationNote.takeIf { it.isNotBlank() },
                        first.estimatedSpecs.takeIf { it.isNotBlank() }
                    )).joinToString(" • ")
                    repository.updateImportedSightingDetails(
                        sightingId = sighting.id,
                        manufacturer = first.manufacturer,
                        model = first.model,
                        generation = first.generation,
                        yearEstimate = first.yearRange,
                        trim = first.trim,
                        rarity = first.rarity,
                        aiConfidenceModel = first.modelConfidence,
                        aiConfidenceGeneration = first.generationConfidence,
                        aiConfidenceVariant = first.variantConfidence,
                        visualEvidence = evidenceText,
                        researchSources = first.webSources.joinToString(", ") { "${it.title} (${it.url})" }
                    ).onSuccess {
                        _statusBanner.value = "Identified ${first.manufacturer} ${first.model} (Imported • 0 XP)."
                    }.onFailure { err ->
                        _statusBanner.value = err.localizedMessage ?: "Failed to update imported car."
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Imported car identification failed", e)
                _statusBanner.value = e.localizedMessage ?: "AI identification failed."
            } finally {
                _identifyingImportedId.value = null
            }
        }
    }

    fun analyzeCurrentPhoto() {
        val state = _captureState.value
        val bmp = state.activeBitmap ?: return
        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            runRecognitionPipeline(bmp, state.qualityReport, state.burstBitmaps)
        }
    }

    fun analyzeCurrentPhotoWithGeminiFallback() {
        val state = _captureState.value
        val bmp = state.activeBitmap ?: return
        analyzeJob?.cancel()
        analyzeJob = viewModelScope.launch {
            runRecognitionPipeline(
                bmp = bmp,
                qualityHint = state.qualityReport,
                burstBitmaps = state.burstBitmaps,
                overrideMethod = DetectorMethod.CROP_ENSEMBLE_38
            )
        }
    }

    fun selectManualVehicle(
        manufacturer: String,
        model: String,
        trim: String = "Standard",
        yearEstimate: String = "Unknown",
        generation: String = "Unverified"
    ) {
        val state = _captureState.value
        if (state.activeBitmap == null) return
        val cleanMake = VehicleRecognitionEngine.normalizeManufacturer(manufacturer)
        val (cleanModel, cleanTrim) = VehicleRecognitionEngine.normalizeModelAndTrim(cleanMake, model, trim)
        if (VehicleRecognitionEngine.isGenericOrBlank(cleanMake) || VehicleRecognitionEngine.isGenericOrBlank(cleanModel)) {
            _captureState.update { it.copy(errorMessage = "Enter both a valid Make and Model to continue.") }
            return
        }
        val catalogEntry = AutomotiveCatalog.entries
            .filter { it.manufacturer.equals(cleanMake, ignoreCase = true) }
            .sortedByDescending { it.model.length }
            .firstOrNull { entry ->
                cleanModel.contains(entry.model, ignoreCase = true) ||
                    entry.model.equals(cleanModel, ignoreCase = true)
            }
        val candidate = DetectedVehicleCandidate(
            index = 0,
            box = BoundingBoxNorm(ymin = 100, xmin = 90, ymax = 900, xmax = 910),
            manufacturer = cleanMake,
            model = cleanModel,
            generation = generation.trim().ifBlank { "Unverified" },
            faceliftStatus = "Not applicable",
            yearRange = yearEstimate.trim().ifBlank { "Unknown" },
            trim = cleanTrim,
            specialEdition = "Standard",
            bodyConfig = "Automobile",
            visibleModifications = "Stock",
            rarity = catalogEntry?.rarity ?: RarityTier.COMMON,
            paintColor = "",
            paintFinish = "Gloss",
            isRareOemPaint = false,
            manufacturerConfidence = 100,
            modelConfidence = 100,
            generationConfidence = 80,
            variantConfidence = 80,
            visualEvidence = listOf("Manually selected by Spotter"),
            disambiguationNote = "Manually selected after automatic detection abstention.",
            estimatedSpecs = "",
            uncertaintyNotes = "",
            badgeMismatchWarning = "None",
            alternatives = emptyList()
        )
        val manualAnalysis = MultiVehicleAnalysis(
            photoCondition = state.qualityReport?.lightingCondition ?: "Manual Verification",
            isVehiclePresent = true,
            vehicles = listOf(candidate),
            subjectCategory = "Automobile",
            rejectionReason = ""
        )
        _captureState.update {
            it.copy(
                isAnalyzing = false,
                currentStage = RecognitionStage.COMPLETE,
                analysis = manualAnalysis,
                selectedVehicleIndex = 0,
                errorMessage = null,
                isUnidentified = false,
                unidentifiedTopGuess = null,
                unidentifiedTopConfidence = null,
                missingRoboflowKey = false,
                roboflowDetectedName = null,
                roboflowConfidencePercent = null
            )
        }
    }

    private suspend fun runRecognitionPipeline(
        bmp: Bitmap,
        qualityHint: com.example.core.PhotoQualityReport?,
        burstBitmaps: List<Bitmap> = emptyList(),
        overrideMethod: DetectorMethod? = null
    ) {
        val isBlank = withContext(Dispatchers.Default) { ImageProcessor.isUnusableBlankFrame(bmp) }
        if (isBlank) {
            _captureState.update {
                it.copy(
                    isAnalyzing = false,
                    currentStage = null,
                    analysis = null,
                    isUnidentified = true,
                    errorMessage = "Photo appears blank or unreadable. Capture a clear photo."
                )
            }
            return
        }
        val activeMethod = overrideMethod ?: detectorMethod.value
        _captureState.update {
            it.copy(
                isAnalyzing = true,
                currentStage = RecognitionStage.PREPROCESSING,
                errorMessage = null,
                isUnidentified = false,
                unidentifiedTopGuess = null,
                unidentifiedTopConfidence = null,
                missingRoboflowKey = false,
                roboflowDetectedName = null,
                roboflowConfidencePercent = null,
                analysis = null,
                lastOutcome = null
            )
        }
        try {
            if (activeMethod == DetectorMethod.ROBOFLOW_UNIVERSE) {
                _captureState.update { it.copy(currentStage = RecognitionStage.DETECTION) }
                when (val rfResult = aiEngine.detectViaRoboflow(bmp)) {
                    is CarDetectionResult.Success -> {
                        _captureState.update { it.copy(currentStage = RecognitionStage.IDENTIFICATION) }
                        val mapped = CarDetectorService.toMultiVehicleAnalysis(
                            success = rfResult,
                            photoCondition = "${qualityHint?.lightingCondition ?: "Daylight"} • Roboflow (${rfResult.confidencePercent}%)"
                        )
                        _captureState.update {
                            it.copy(
                                isAnalyzing = false,
                                currentStage = RecognitionStage.COMPLETE,
                                analysis = mapped,
                                selectedVehicleIndex = 0,
                                isUnidentified = false,
                                roboflowDetectedName = rfResult.detectedCarName,
                                roboflowConfidencePercent = rfResult.confidencePercent
                            )
                        }
                    }
                    is CarDetectionResult.Unidentified -> {
                        _captureState.update {
                            it.copy(
                                isAnalyzing = false,
                                currentStage = null,
                                analysis = null,
                                isUnidentified = true,
                                unidentifiedTopGuess = rfResult.topCandidateName,
                                unidentifiedTopConfidence = rfResult.topConfidencePercent,
                                errorMessage = rfResult.message
                            )
                        }
                    }
                    is CarDetectionResult.Error -> {
                        _captureState.update {
                            it.copy(
                                isAnalyzing = false,
                                currentStage = null,
                                analysis = null,
                                isUnidentified = true,
                                missingRoboflowKey = rfResult.isMissingApiKey,
                                errorMessage = rfResult.message
                            )
                        }
                    }
                }
                return
            }

            val result = aiEngine.analyzePhotograph(
                bitmap = bmp,
                qualityHint = qualityHint,
                lowEndMode = lowEndMode.value,
                detectorMethod = activeMethod,
                burstBitmaps = burstBitmaps
            ) { stage ->
                _captureState.update { it.copy(currentStage = stage) }
            }
            if (!VehicleRecognitionEngine.hasConfirmedCar(result)) {
                _captureState.update {
                    it.copy(
                        isAnalyzing = false,
                        currentStage = null,
                        analysis = null,
                        isUnidentified = true,
                        errorMessage = result.rejectionReason.ifBlank {
                            CarDetectorService.UNIDENTIFIED_MESSAGE
                        }
                    )
                }
            } else {
                _captureState.update {
                    it.copy(
                        isAnalyzing = false,
                        currentStage = RecognitionStage.COMPLETE,
                        analysis = result,
                        selectedVehicleIndex = 0,
                        isUnidentified = false
                    )
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI vehicle recognition timed out", e)
            _captureState.update {
                it.copy(
                    isAnalyzing = false,
                    currentStage = null,
                    isUnidentified = true,
                    errorMessage = "AI recognition timed out. Check your connection and retry."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI vehicle recognition failed", e)
            _captureState.update {
                it.copy(
                    isAnalyzing = false,
                    currentStage = null,
                    isUnidentified = true,
                    errorMessage = e.localizedMessage ?: "AI recognition failed."
                )
            }
        }
    }

    fun selectDetectedVehicle(index: Int) {
        val vehicles = _captureState.value.analysis?.vehicles ?: return
        if (index !in vehicles.indices) return
        _captureState.update { it.copy(selectedVehicleIndex = index) }

        val target = vehicles[index]
        if (target.webVerificationSummary.isBlank() && ! _captureState.value.isResearchingOnline) {
            runOnlineResearchOnCandidate(index)
        }
    }

    fun runOnlineResearchOnCandidate(index: Int) {
        val state = _captureState.value
        val analysis = state.analysis ?: return
        val candidate = analysis.vehicles.getOrNull(index) ?: return
        val bmp = state.activeBitmap
        viewModelScope.launch {
            _captureState.update { it.copy(isResearchingOnline = true) }
            try {
                val crop = bmp?.let {
                    withContext(Dispatchers.Default) {
                        ImageProcessor.cropNormalizedBox(
                            it,
                            candidate.box.ymin,
                            candidate.box.xmin,
                            candidate.box.ymax,
                            candidate.box.xmax
                        )
                    }
                }
                val enriched = aiEngine.enrichWithOnlineResearch(candidate, crop)
                _captureState.update { current ->
                    val currentAnalysis = current.analysis ?: return@update current.copy(isResearchingOnline = false)
                    val updatedList = currentAnalysis.vehicles.mapIndexed { idx, item ->
                        if (idx == index) enriched else item
                    }
                    current.copy(
                        isResearchingOnline = false,
                        analysis = currentAnalysis.copy(vehicles = updatedList)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Online research failed", e)
                _captureState.update { it.copy(isResearchingOnline = false) }
            }
        }
    }

    fun applyAlternativeIdentification(alt: AlternativeIdentification) {
        val state = _captureState.value
        val analysis = state.analysis ?: return
        val idx = state.selectedVehicleIndex
        val current = analysis.vehicles.getOrNull(idx) ?: return
        val updated = current.copy(
            manufacturer = alt.manufacturer.ifBlank { current.manufacturer },
            model = alt.model.ifBlank { current.model },
            generation = alt.generation.ifBlank { current.generation },
            trim = alt.trim.ifBlank { current.trim },
            yearRange = alt.yearRange.ifBlank { current.yearRange },
            modelConfidence = alt.confidence.coerceIn(10, 99)
        )
        _captureState.update {
            it.copy(
                analysis = analysis.copy(
                    vehicles = analysis.vehicles.mapIndexed { i, item -> if (i == idx) updated else item }
                )
            )
        }
    }

    fun submitVerifiedSighting(
        manufacturer: String,
        model: String,
        generation: String,
        yearEstimate: String,
        trim: String,
        rarity: RarityTier,
        paintColor: String = "",
        paintFinish: String = "",
        userCorrected: Boolean,
        aiSuggestedName: String,
        locationCity: String,
        locationCountry: String,
        latitude: Double? = null,
        longitude: Double? = null,
        shareToDiscover: Boolean
    ) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: run {
            _statusBanner.value = "Profile not ready yet."
            return
        }
        val state = _captureState.value
        val bmp = state.activeBitmap ?: return
        if (!VehicleRecognitionEngine.hasConfirmedCar(state.analysis)) {
            _captureState.update { it.copy(errorMessage = "Cannot save sighting: no confirmed car detected.") }
            return
        }
        val cleanMake = VehicleRecognitionEngine.normalizeManufacturer(manufacturer)
        val (cleanModel, cleanTrim) = VehicleRecognitionEngine.normalizeModelAndTrim(cleanMake, model, trim)
        if (VehicleRecognitionEngine.isGenericOrBlank(cleanMake) || VehicleRecognitionEngine.isGenericOrBlank(cleanModel)) {
            _captureState.update { it.copy(errorMessage = "Enter a valid manufacturer and model.") }
            return
        }
        if (GameCatalog.effectiveWeeklyCaptureCount(user) >= GameCatalog.WEEKLY_CAPTURE_LIMIT) {
            _captureState.update {
                it.copy(errorMessage = "Weekly capture limit reached (${GameCatalog.WEEKLY_CAPTURE_LIMIT}/${GameCatalog.WEEKLY_CAPTURE_LIMIT}). Resets Monday at 00:00.")
            }
            return
        }
        val candidate = state.analysis?.vehicles?.getOrNull(state.selectedVehicleIndex)
        val garage = (garageState.value as? DataUiState.Success)?.data.orEmpty()
        val missions = (missionsState.value as? DataUiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _captureState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val (compressedBase64, computedHash) = withContext(Dispatchers.Default) {
                val b64 = ImageProcessor.compressForFirestoreBase64(
                    bmp,
                    maxEdge = if (lowEndMode.value) 576 else 720,
                    maxBytes = if (lowEndMode.value) 115_000 else 140_000
                )
                val h = state.perceptualHash.ifBlank { ImageProcessor.computePerceptualHash(bmp) }
                b64 to h
            }
            val isNight = state.qualityReport?.lightingCondition?.contains("Night", true) == true
            val evidenceText = candidate?.let { c ->
                (c.visualEvidence + listOfNotNull(
                    c.disambiguationNote.takeIf { it.isNotBlank() },
                    c.estimatedSpecs.takeIf { it.isNotBlank() }
                )).joinToString(" • ")
            }.orEmpty()
            val resolvedPaintColor = paintColor.trim().ifBlank { candidate?.paintColor.orEmpty() }
            val resolvedPaintFinish = paintFinish.trim().ifBlank { candidate?.paintFinish.orEmpty() }
            val req = SightingSubmissionRequest(
                manufacturer = cleanMake,
                model = cleanModel,
                generation = generation,
                yearEstimate = yearEstimate,
                trim = cleanTrim,
                rarity = rarity,
                paintColor = resolvedPaintColor,
                paintFinish = resolvedPaintFinish,
                isRareOemPaint = candidate?.isRareOemPaint == true ||
                    GameCatalog.isRareOemPaintSpec(resolvedPaintColor, resolvedPaintFinish),
                photoBase64 = compressedBase64,
                perceptualHash = computedHash,
                photoQualityScore = state.qualityReport?.score ?: 75,
                aiConfidenceModel = candidate?.modelConfidence ?: 0,
                aiConfidenceGeneration = candidate?.generationConfidence ?: 0,
                aiConfidenceVariant = candidate?.variantConfidence ?: 0,
                visualEvidence = evidenceText,
                researchSources = candidate?.webSources?.joinToString(", ") { "${it.title} (${it.url})" }.orEmpty(),
                userCorrected = userCorrected,
                locationCity = locationCity,
                locationCountry = locationCountry,
                latitude = latitude,
                longitude = longitude,
                shareToDiscover = shareToDiscover,
                isNightCapture = isNight
            )
            val result = repository.submitSighting(
                user = user,
                currentGarage = garage,
                currentMissions = missions,
                req = req,
                isDuplicateImage = state.duplicateMatch != null || state.qualityReport?.suspiciousFlatOrSynthetic == true
            )
            result.onSuccess { outcome ->
                if (userCorrected && aiSuggestedName.isNotBlank()) {
                    repository.submitAiFeedback(
                        aiSuggested = aiSuggestedName,
                        userCorrected = "$manufacturer $model ($generation, $yearEstimate, $trim)",
                        reason = "User verification edit before submission"
                    )
                }
                _captureState.update {
                    it.copy(isSubmitting = false, lastOutcome = outcome)
                }
            }.onFailure { err ->
                _captureState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to save sighting."
                    )
                }
            }
        }
    }

    fun reportIncorrectAi(aiSuggested: String, correction: String, reason: String) {
        viewModelScope.launch {
            repository.submitAiFeedback(aiSuggested, correction, reason)
                .onSuccess { _statusBanner.value = "AI feedback logged for evaluation. Thank you!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to send report." }
        }
    }

    fun researchCatalogOnline(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _encyclopediaResearch.value = EncyclopediaResearchState(isLoading = true, query = clean)
            try {
                val res = aiEngine.researchVehicleOnline(clean)
                _encyclopediaResearch.value = EncyclopediaResearchState(isLoading = false, query = clean, result = res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Online encyclopedia lookup failed", e)
                _encyclopediaResearch.value = EncyclopediaResearchState(
                    isLoading = false,
                    query = clean,
                    error = e.localizedMessage ?: "Online lookup failed."
                )
            }
        }
    }

    fun toggleFavorite(sighting: VehicleSighting) {
        viewModelScope.launch {
            repository.toggleFavoriteSighting(sighting).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update favorite."
            }
        }
    }

    fun developVehicleToStudio(sighting: VehicleSighting) {
        if (_developState.value.developingSightingId != null) return
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: run {
            _developState.value = DevelopState(errorMessage = "Player profile not loaded yet.")
            return
        }
        val cost = GameCatalog.DEVELOP_CAR_COST_COINS
        if (user.coins < cost) {
            _developState.value = DevelopState(
                errorMessage = "Need $cost Coins to develop this car into Studio art (you have ${user.coins})."
            )
            return
        }
        viewModelScope.launch {
            _developState.value = DevelopState(developingSightingId = sighting.id, errorMessage = null)
            try {
                val sourceBitmap = withContext(Dispatchers.Default) {
                    ImageProcessor.decodeBase64Bitmap(sighting.photoBase64, lowEndMode = false)
                } ?: run {
                    _developState.value = DevelopState(errorMessage = "Could not load original car photo for Studio processing.")
                    return@launch
                }
                val studioBitmap = aiEngine.developStudioCarImage(
                    sourceBitmap = sourceBitmap,
                    manufacturer = sighting.manufacturer,
                    model = sighting.model,
                    generation = sighting.generation,
                    trim = sighting.trim,
                    yearRange = sighting.yearEstimate
                )
                val encodedStudio = withContext(Dispatchers.Default) {
                    ImageProcessor.compressForFirestoreBase64(
                        studioBitmap,
                        maxEdge = if (lowEndMode.value) 576 else 720,
                        maxBytes = 145_000
                    )
                }
                repository.saveDevelopedCarRender(
                    user = user,
                    sightingId = sighting.id,
                    studioPhotoBase64 = encodedStudio,
                    costCoins = cost
                ).onSuccess {
                    _developState.value = DevelopState()
                    _statusBanner.value = "Developed ${sighting.manufacturer} ${sighting.displayModelTitle()} Studio Card! (-$cost Coins)"
                }.onFailure { err ->
                    _developState.value = DevelopState(
                        errorMessage = err.localizedMessage ?: "Failed to save studio artwork. Your coins were not deducted."
                    )
                }
            } catch (e: CancellationException) {
                _developState.value = DevelopState()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio image development failed", e)
                _developState.value = DevelopState(
                    errorMessage = e.localizedMessage ?: "Studio generation failed. Your coins were not deducted."
                )
            }
        }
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
