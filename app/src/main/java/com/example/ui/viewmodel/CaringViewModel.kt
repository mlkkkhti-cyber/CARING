package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ImageProcessor
import com.example.core.PhotoQualityReport
import com.example.data.ai.OnlineSpecResearchResult
import com.example.data.ai.VehicleRecognitionEngine
import com.example.data.model.AlternativeIdentification
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.DiscoverPost
import com.example.data.model.MissionState
import com.example.data.model.MultiVehicleAnalysis
import com.example.data.model.PostComment
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.data.model.RarityTier
import com.example.data.model.RecognitionStage
import com.example.data.model.VehicleSighting
import com.example.data.repository.CaringRepository
import com.example.data.repository.SightingSubmissionOutcome
import com.example.data.repository.SightingSubmissionRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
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
    val qualityReport: PhotoQualityReport? = null,
    val perceptualHash: String = "",
    val duplicateMatch: VehicleSighting? = null,
    val isAnalyzing: Boolean = false,
    val currentStage: RecognitionStage? = null,
    val analysis: MultiVehicleAnalysis? = null,
    val selectedVehicleIndex: Int = 0,
    val errorMessage: String? = null,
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

class CaringViewModel(
    private val repository: CaringRepository,
    private val aiEngine: VehicleRecognitionEngine,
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

    private val _isImportingUpload = MutableStateFlow(false)
    val isImportingUpload: StateFlow<Boolean> = _isImportingUpload.asStateFlow()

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

    fun setCapturedBitmap(bitmap: Bitmap) {
        val report = ImageProcessor.assessPhotoQuality(bitmap)
        val hash = ImageProcessor.computePerceptualHash(bitmap)
        val existingGarage = (garageState.value as? DataUiState.Success)?.data.orEmpty().filter { !it.imported }
        val duplicate = existingGarage.firstOrNull {
            it.perceptualHash.isNotBlank() &&
                ImageProcessor.hammingDistance(hash, it.perceptualHash) <= 6
        }
        _captureState.value = CapturePipelineState(
            activeBitmap = bitmap,
            qualityReport = report,
            perceptualHash = hash,
            duplicateMatch = duplicate
        )
    }

    fun rotateCapturedPhoto() {
        val bmp = _captureState.value.activeBitmap ?: return
        setCapturedBitmap(ImageProcessor.rotateBitmap(bmp, 90f))
    }

    fun cropCapturedPhoto(aspect: Float) {
        val bmp = _captureState.value.activeBitmap ?: return
        setCapturedBitmap(ImageProcessor.cropCenterAspect(bmp, aspect))
    }

    fun clearCaptureSession() {
        _captureState.value = CapturePipelineState()
    }

    fun importUploadedPhotoToGarage(bitmap: Bitmap, onImported: () -> Unit) {
        viewModelScope.launch {
            _isImportingUpload.value = true
            try {
                val report = ImageProcessor.assessPhotoQuality(bitmap)
                val hash = ImageProcessor.computePerceptualHash(bitmap)
                val compressedBase64 = ImageProcessor.compressForFirestoreBase64(bitmap)
                repository.importUploadedPhotoToGarage(
                    photoBase64 = compressedBase64,
                    perceptualHash = hash,
                    photoQualityScore = report.score
                ).onSuccess {
                    _captureState.value = CapturePipelineState()
                    _statusBanner.value = "Photo imported to Garage (0 XP • No achievements or makes awarded)."
                    onImported()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to import image to Garage."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = e.localizedMessage ?: "Failed to import image."
            } finally {
                _isImportingUpload.value = false
            }
        }
    }

    fun identifyImportedSighting(sighting: VehicleSighting) {
        if (!sighting.imported) return
        val bmp = ImageProcessor.decodeBase64Bitmap(sighting.photoBase64) ?: run {
            _statusBanner.value = "Could not decode imported photo."
            return
        }
        viewModelScope.launch {
            _identifyingImportedId.value = sighting.id
            try {
                val result = aiEngine.analyzePhotograph(bmp) { }
                val first = result.vehicles.firstOrNull()
                if (!result.isVehiclePresent || first == null) {
                    _statusBanner.value = "No vehicle clearly detected in imported image."
                } else {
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
                        visualEvidence = first.visualEvidence.joinToString(" • "),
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
        val bmp = _captureState.value.activeBitmap ?: return
        viewModelScope.launch {
            _captureState.update {
                it.copy(
                    isAnalyzing = true,
                    currentStage = RecognitionStage.PREPROCESSING,
                    errorMessage = null,
                    analysis = null,
                    lastOutcome = null
                )
            }
            try {
                val result = aiEngine.analyzePhotograph(bmp) { stage ->
                    _captureState.update { it.copy(currentStage = stage) }
                }
                if (!result.isVehiclePresent || result.vehicles.isEmpty()) {
                    _captureState.update {
                        it.copy(
                            isAnalyzing = false,
                            currentStage = null,
                            errorMessage = "No vehicle clearly detected in frame. Try closer framing or better lighting."
                        )
                    }
                } else {
                    _captureState.update {
                        it.copy(
                            isAnalyzing = false,
                            currentStage = RecognitionStage.COMPLETE,
                            analysis = result,
                            selectedVehicleIndex = 0
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI vehicle recognition timed out", e)
                _captureState.update {
                    it.copy(
                        isAnalyzing = false,
                        currentStage = null,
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
                        errorMessage = e.localizedMessage ?: "AI recognition failed."
                    )
                }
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
                    ImageProcessor.cropNormalizedBox(
                        it,
                        candidate.box.ymin,
                        candidate.box.xmin,
                        candidate.box.ymax,
                        candidate.box.xmax
                    )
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
        userCorrected: Boolean,
        aiSuggestedName: String,
        locationCity: String,
        locationCountry: String,
        shareToDiscover: Boolean
    ) {
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: run {
            _statusBanner.value = "Profile not ready yet."
            return
        }
        val state = _captureState.value
        val bmp = state.activeBitmap ?: return
        val candidate = state.analysis?.vehicles?.getOrNull(state.selectedVehicleIndex)
        val garage = (garageState.value as? DataUiState.Success)?.data.orEmpty()
        val missions = (missionsState.value as? DataUiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _captureState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val compressedBase64 = ImageProcessor.compressForFirestoreBase64(bmp)
            val isNight = state.qualityReport?.lightingCondition?.contains("Night", true) == true
            val req = SightingSubmissionRequest(
                manufacturer = manufacturer,
                model = model,
                generation = generation,
                yearEstimate = yearEstimate,
                trim = trim,
                rarity = rarity,
                photoBase64 = compressedBase64,
                perceptualHash = state.perceptualHash.ifBlank { ImageProcessor.computePerceptualHash(bmp) },
                photoQualityScore = state.qualityReport?.score ?: 75,
                aiConfidenceModel = candidate?.modelConfidence ?: 0,
                aiConfidenceGeneration = candidate?.generationConfidence ?: 0,
                aiConfidenceVariant = candidate?.variantConfidence ?: 0,
                visualEvidence = candidate?.visualEvidence?.joinToString(" • ").orEmpty(),
                researchSources = candidate?.webSources?.joinToString(", ") { "${it.title} (${it.url})" }.orEmpty(),
                userCorrected = userCorrected,
                locationCity = locationCity,
                locationCountry = locationCountry,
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
        val user = (privateUserState.value as? DataUiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.purchaseOrEquipCosmetic(user, itemId)
                .onSuccess { _statusBanner.value = "Cosmetic equipped!" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Cannot equip item." }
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
