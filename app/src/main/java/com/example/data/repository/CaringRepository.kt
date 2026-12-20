package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiFeedback
import com.example.data.model.AntiCheatAppeal
import com.example.data.model.Crew
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.MissionState
import com.example.data.model.PostComment
import com.example.data.model.PrivateUser
import com.example.data.model.PublicProfile
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun isGenericOrBlankName(raw: String): Boolean {
    val clean = raw.trim().lowercase(Locale.US)
    return clean.isEmpty() || clean in setOf("unknown", "unidentified", "car", "vehicle", "automobile", "n/a", "none")
}

data class SightingSubmissionRequest(
    val manufacturer: String,
    val model: String,
    val generation: String,
    val yearEstimate: String,
    val trim: String,
    val rarity: RarityTier,
    val paintColor: String = "",
    val paintFinish: String = "",
    val isRareOemPaint: Boolean = false,
    val photoBase64: String,
    val perceptualHash: String,
    val photoQualityScore: Int,
    val aiConfidenceModel: Int,
    val aiConfidenceGeneration: Int,
    val aiConfidenceVariant: Int,
    val visualEvidence: String,
    val researchSources: String,
    val userCorrected: Boolean,
    val locationCity: String,
    val locationCountry: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val shareToDiscover: Boolean,
    val isNightCapture: Boolean
)

data class SightingSubmissionOutcome(
    val xpAwarded: Long,
    val coinsAwarded: Long,
    val newAchievements: List<String>,
    val flaggedSuspicious: Boolean,
    val flagReason: String?,
    val isBountyHit: Boolean = false,
    val isGrailHit: Boolean = false,
    val newSpotStreak: Long = 0L,
    val freezeConsumed: Boolean = false,
    val streakMultiplier: Double = 1.0,
    val rarePaintBonus: Long = 0L
)

enum class CraftAction {
    UPGRADE_RARITY,
    MINT_COINS
}

class CaringRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val activeUserId: String? = null,
    private val activeUsername: String? = null
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val _localUserFlow = MutableStateFlow<PrivateUser?>(null)
    private val _localGarageFlow = MutableStateFlow<List<VehicleSighting>>(emptyList())
    private val _localMissionsFlow = MutableStateFlow<List<MissionState>>(emptyList())

    private fun requireUserId(): String {
        return auth.currentUser?.uid ?: activeUserId ?: "local_spotter"
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    suspend fun ensureUserInitialized(displayName: String?): Result<Unit> {
        val uid = requireUserId()
        val safeName = (displayName ?: activeUsername).orEmpty().trim().take(28)
            .ifBlank { "Spotter_${uid.takeLast(4)}" }
            .let { if (it.length < 2) "Spotter01" else it }
        val userPath = "users/$uid"
        val profilePath = "player_profiles/$uid"

        if (_localUserFlow.value == null || _localUserFlow.value?.userId != uid) {
            _localUserFlow.value = PrivateUser(
                id = uid,
                userId = uid,
                username = safeName,
                country = "Global",
                city = "",
                xp = 0L,
                coins = 100L,
                level = 1L,
                totalSpots = 0L,
                rareSpots = 0L,
                legendarySpots = 0L,
                favoriteVehicle = "",
                activeTitle = "Street Spotter",
                activeFrame = "carbon_std",
                activeBackground = "obsidian",
                activeCardSkin = "skin_carbon",
                unlockedCosmetics = listOf("carbon_std", "obsidian", "title_street", "skin_carbon", "holder_sleeve", "theme_obsidian_crimson"),
                shareLocationDefault = true,
                publicGarage = true,
                createdAt = com.google.firebase.Timestamp.now(),
                updatedAt = com.google.firebase.Timestamp.now()
            )
        }

        if (_localMissionsFlow.value.isEmpty()) {
            _localMissionsFlow.value = GameCatalog.missions.map { def ->
                MissionState(
                    userId = uid,
                    missionKey = def.key,
                    cadence = def.cadence,
                    progress = 0L,
                    target = def.target,
                    completed = false,
                    claimed = false,
                    updatedAt = com.google.firebase.Timestamp.now()
                )
            }
        }

        if (auth.currentUser == null) {
            return Result.success(Unit)
        }

        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "username" to safeName,
                    "country" to "Global",
                    "city" to "",
                    "xp" to 0L,
                    "coins" to 100L,
                    "level" to 1L,
                    "totalSpots" to 0L,
                    "rareSpots" to 0L,
                    "legendarySpots" to 0L,
                    "favoriteVehicle" to "",
                    "activeTitle" to "Street Spotter",
                    "activeFrame" to "carbon_std",
                    "activeBackground" to "obsidian",
                    "activeCardSkin" to "skin_carbon",
                    "unlockedCosmetics" to listOf("carbon_std", "obsidian", "title_street", "skin_carbon", "holder_sleeve", "theme_obsidian_crimson"),
                    "unlockedAchievements" to emptyList<String>(),
                    "followingUids" to emptyList<String>(),
                    "wishlistModels" to emptyList<String>(),
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to "",
                    "spotStreak" to 0L,
                    "lastSpotDay" to "",
                    "streakFreezes" to 0L,
                    "claimedBountyDay" to "",
                    "crewId" to "",
                    "crewTag" to "",
                    "lastSpotEpochMs" to 0L,
                    "weeklyCaptureCount" to 0L,
                    "weeklyCaptureWeekKey" to GameCatalog.currentMondayWeekKey(),
                    "shareLocationDefault" to true,
                    "publicGarage" to true,
                    "flagCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()
            } else if (!snap.contains("weeklyCaptureWeekKey") || !snap.contains("weeklyCaptureCount")) {
                userRef.update(
                    mapOf(
                        "weeklyCaptureCount" to 0L,
                        "weeklyCaptureWeekKey" to GameCatalog.currentMondayWeekKey(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val profileRef = db.collection("player_profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "username" to safeName,
                    "country" to "Global",
                    "city" to "",
                    "xp" to 0L,
                    "level" to 1L,
                    "totalSpots" to 0L,
                    "rareSpots" to 0L,
                    "legendarySpots" to 0L,
                    "activeTitle" to "Street Spotter",
                    "activeFrame" to "carbon_std",
                    "activeCardSkin" to "skin_carbon",
                    "crewTag" to "",
                    "favoriteVehicle" to "",
                    "publicGarage" to true,
                    "followersCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profilePayload).await()
            }

            // Seed missing missions & reset stale daily/weekly missions on rollover
            val missionsCol = userRef.collection("missions")
            val existingSnap = missionsCol.get().await()
            val existingByKey = existingSnap.documents.associateBy { it.id }
            val nowMs = System.currentTimeMillis()
            val missionBatch = db.batch()
            var hasMissionWrites = false
            GameCatalog.missions.forEach { def ->
                val doc = existingByKey[def.key]
                if (doc == null) {
                    missionBatch.set(
                        missionsCol.document(def.key),
                        mapOf(
                            "userId" to uid,
                            "missionKey" to def.key,
                            "cadence" to def.cadence,
                            "progress" to 0L,
                            "target" to def.target,
                            "completed" to false,
                            "claimed" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    hasMissionWrites = true
                } else {
                    val state = doc.toObject(MissionState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (state != null) {
                        val effective = GameCatalog.effectiveMissionState(state, nowMs)
                        if (effective.progress != state.progress ||
                            effective.completed != state.completed ||
                            effective.claimed != state.claimed
                        ) {
                            missionBatch.update(
                                missionsCol.document(def.key),
                                mapOf(
                                    "progress" to 0L,
                                    "completed" to false,
                                    "claimed" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            hasMissionWrites = true
                        }
                    }
                }
            }
            if (hasMissionWrites) {
                missionBatch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$userPath / $profilePath")
            Result.failure(e)
        }
    }

    fun observePrivateUser(userId: String): Flow<PrivateUser?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        if (auth.currentUser == null) {
            emitAll(_localUserFlow)
            return@flow
        }
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    val remote = snap.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote != null) {
                        _localUserFlow.value = remote
                        remote
                    } else {
                        _localUserFlow.value
                    }
                }
                .catch { error ->
                    Log.w("CaringRepo", "observePrivateUser fallback: ${error.message}")
                    val fallback = _localUserFlow.value
                    if (fallback != null) emit(fallback)
                    else emit(PrivateUser(id = uid, userId = uid, username = activeUsername ?: "Spotter01"))
                }
        )
    }

    fun observeGarage(userId: String): Flow<List<VehicleSighting>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/garage"
        if (auth.currentUser == null) {
            emitAll(_localGarageFlow)
            return@flow
        }
        emitAll(
            db.collection("users").document(uid).collection("garage")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(VehicleSighting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    _localGarageFlow.value = remote
                    remote
                }
                .catch { error ->
                    Log.w("CaringRepo", "observeGarage fallback: ${error.message}")
                    emit(_localGarageFlow.value)
                }
        )
    }

    fun observeMissions(userId: String): Flow<List<MissionState>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/missions"
        if (auth.currentUser == null) {
            emitAll(_localMissionsFlow)
            return@flow
        }
        emitAll(
            db.collection("users").document(uid).collection("missions")
                .snapshots()
                .map { snap ->
                    val nowMs = System.currentTimeMillis()
                    val remote = snap.toObjects(MissionState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { GameCatalog.effectiveMissionState(it, nowMs) }
                    _localMissionsFlow.value = remote
                    remote
                }
                .catch { error ->
                    Log.w("CaringRepo", "observeMissions fallback: ${error.message}")
                    emit(_localMissionsFlow.value)
                }
        )
    }

    fun observePublicLeaderboard(): Flow<List<PublicProfile>> = flow {
        val path = "player_profiles"
        if (auth.currentUser == null) {
            val cur = _localUserFlow.value
            val sample = if (cur != null) {
                listOf(
                    PublicProfile(
                        id = cur.userId,
                        userId = cur.userId,
                        username = cur.username,
                        country = cur.country.ifBlank { "Global" },
                        city = cur.city,
                        xp = cur.xp,
                        level = cur.level,
                        totalSpots = cur.totalSpots,
                        rareSpots = cur.rareSpots,
                        legendarySpots = cur.legendarySpots,
                        activeTitle = cur.activeTitle,
                        activeFrame = cur.activeFrame,
                        activeCardSkin = cur.activeCardSkin,
                        favoriteVehicle = cur.favoriteVehicle,
                        publicGarage = true,
                        followersCount = 0L,
                        createdAt = cur.createdAt,
                        updatedAt = cur.updatedAt
                    )
                )
            } else emptyList()
            emit(sample)
            return@flow
        }
        emitAll(
            db.collection(path)
                .whereEqualTo("publicGarage", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w("CaringRepo", "observePublicLeaderboard fallback: ${error.message}")
                    emit(emptyList())
                }
        )
    }

    fun observeDiscoverFeed(): Flow<List<DiscoverPost>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "discover_feed"
        val baseQuery = db.collection(path)
            .whereEqualTo("publicPost", true)
            .limit(MAX_DISCOVER_FETCH)
        emitAll(
            baseQuery
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiscoverPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.isDevelopedPost() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(MAX_DISCOVER_VISIBLE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w("CaringRepo", "observeDiscoverFeed fallback: ${error.message}")
                    emit(emptyList())
                }
        )
    }

    fun observeCrews(): Flow<List<Crew>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "crews"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    val activeWeek = GameCatalog.currentMondayWeekKey()
                    snap.toObjects(Crew::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { crew ->
                            if (crew.weekKey == activeWeek) crew.weeklyValueUsd else 0L
                        }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w("CaringRepo", "observeCrews fallback: ${error.message}")
                    emit(emptyList())
                }
        )
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "discover_feed/$postId/comments"
        emitAll(
            db.collection("discover_feed").document(postId).collection("comments")
                .whereEqualTo("publicPost", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w("CaringRepo", "observeComments fallback: ${error.message}")
                    emit(emptyList())
                }
        )
    }

    suspend fun isPostLikedByMe(postId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("discover_feed").document(postId)
                .collection("likes").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun toggleLikePost(postId: String): Result<Boolean> {
        val path = "discover_feed/$postId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("discover_feed").document(postId)
            val likeRef = postRef.collection("likes").document(uid)
            val liked = likeRef.get().await().exists()
            val batch = db.batch()
            if (liked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!liked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(postId: String, username: String, text: String): Result<Unit> {
        val cleanText = text.trim().take(300)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Comment cannot be empty"))
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "discover_feed/$postId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("discover_feed").document(postId)
            val commentRef = postRef.collection("comments").document(commentId)
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "authorId" to uid,
                    "authorUsername" to username.take(30).ifBlank { "Spotter" },
                    "text" to cleanText,
                    "publicPost" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSighting(
        user: PrivateUser,
        currentGarage: List<VehicleSighting>,
        currentMissions: List<MissionState>,
        req: SightingSubmissionRequest,
        isDuplicateImage: Boolean
    ): Result<SightingSubmissionOutcome> {
        val uid = requireUserId()
        if (isGenericOrBlankName(req.manufacturer) ||
            isGenericOrBlankName(req.model)
        ) {
            return Result.failure(IllegalArgumentException("No car detected — a valid make and model are required."))
        }
        val activeWeekKey = GameCatalog.currentMondayWeekKey()
        val currentWeeklyCount = GameCatalog.effectiveWeeklyCaptureCount(user)
        if (currentWeeklyCount >= GameCatalog.WEEKLY_CAPTURE_LIMIT) {
            return Result.failure(
                IllegalStateException("Weekly capture limit reached (${GameCatalog.WEEKLY_CAPTURE_LIMIT}/${GameCatalog.WEEKLY_CAPTURE_LIMIT}). Resets Monday at 00:00.")
            )
        }
        val sightingId = "spot_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "users/$uid/garage/$sightingId"
        return try {
            val nowMs = System.currentTimeMillis()
            val tooFast = (nowMs - user.lastSpotEpochMs) in 1L..15_000L
            val flagged = isDuplicateImage || tooFast
            val flagReason = when {
                isDuplicateImage -> "Near-duplicate photograph detected via perceptual dHash — rewards withheld to protect fair play."
                tooFast -> "Submission rate limit triggered (<15s since last sighting) — rewards withheld pending cool-down."
                else -> null
            }

            // Compute fair XP & Coins (no rewards for duplicate/rate-limited submissions; imported gallery uploads never count)
            val verifiedGarage = currentGarage.filter { !it.imported }
            val submittedDisplayTitle = VehicleSighting(
                manufacturer = req.manufacturer,
                model = req.model,
                trim = req.trim
            ).displayModelTitle()
            val isNewMakeOrModel = verifiedGarage.none {
                it.manufacturer.equals(req.manufacturer, ignoreCase = true) &&
                    (it.model.equals(req.model, ignoreCase = true) ||
                        it.displayModelTitle().equals(submittedDisplayTitle, ignoreCase = true))
            }

            val todayUtc = GameCatalog.currentUtcDayKey(nowMs)
            val dailyBounty = GameCatalog.dailyBountyEntry(todayUtc)
            val isBountyHit = !flagged &&
                user.claimedBountyDay != todayUtc &&
                GameCatalog.matchesBounty(dailyBounty, req.manufacturer, req.model, req.trim)

            val canonicalKey = GameCatalog.canonicalVehicleKey(req.manufacturer, req.model)
            val canonicalDisplayKey = GameCatalog.canonicalVehicleKey(req.manufacturer, submittedDisplayTitle)
            val isGrailHit = !flagged && (canonicalKey in user.wishlistModels || canonicalDisplayKey in user.wishlistModels)

            val isRarePaint = req.isRareOemPaint || GameCatalog.isRareOemPaintSpec(req.paintColor, req.paintFinish)
            val rarePaintBonus = if (!flagged && isRarePaint) GameCatalog.RARE_PAINT_BONUS_XP else 0L

            val streakTransition = if (flagged) {
                GameCatalog.StreakTransition(user.spotStreak, false, user.streakFreezes)
            } else {
                GameCatalog.computeNextSpotStreak(
                    previousStreak = user.spotStreak,
                    previousSpotDay = user.lastSpotDay,
                    currentDayKey = todayUtc,
                    availableFreezes = user.streakFreezes
                )
            }
            val streakMult = if (flagged) 1.0 else GameCatalog.streakXpMultiplier(streakTransition.newStreak)

            val rewards = GameCatalog.estimateCatchRewards(
                rarity = req.rarity,
                photoQualityScore = req.photoQualityScore,
                isNewMakeOrModel = isNewMakeOrModel,
                isBountyHit = isBountyHit,
                isGrailHit = isGrailHit,
                isRarePaint = isRarePaint,
                streakMultiplier = streakMult,
                flagged = flagged
            )
            val xpAwarded = rewards.xp
            val coinsAwarded = rewards.coins

            val newXp = user.xp + xpAwarded
            val newLevel = GameCatalog.calculateLevel(newXp)
            val newTotal = user.totalSpots + 1L
            val newRare = user.rareSpots + if (req.rarity.isRareOrAbove) 1L else 0L
            val newLegendary = user.legendarySpots + if (req.rarity.isLegendaryOrAbove) 1L else 0L
            val newFlagCount = user.flagCount + if (flagged) 1L else 0L

            // Check achievements unlocked
            val updatedGaragePreview = verifiedGarage + VehicleSighting(
                manufacturer = req.manufacturer,
                model = req.model,
                rarity = req.rarity.label
            )
            val unlockedSet = user.unlockedAchievements.toMutableSet()
            val newlyUnlocked = mutableListOf<String>()
            fun unlockIf(key: String, condition: Boolean) {
                if (condition && unlockedSet.add(key)) newlyUnlocked.add(key)
            }
            unlockIf("first_spot", newTotal >= 1L)
            unlockIf("first_supercar", req.rarity.sortWeight >= RarityTier.EPIC.sortWeight)
            unlockIf("amg_hunter", req.manufacturer.contains("Mercedes", true) && req.model.contains("AMG", true))
            unlockIf("bmw_collector", updatedGaragePreview.count { it.manufacturer.equals("BMW", true) } >= 3)
            unlockIf("ferrari_hunter", req.manufacturer.equals("Ferrari", true))
            unlockIf("lamborghini_hunter", req.manufacturer.equals("Lamborghini", true))
            unlockIf("rare_car_hunter", newRare >= 5L)
            unlockIf("legendary_collector", newLegendary >= 3L)
            unlockIf("century_spotter", newTotal >= 100L)

            val batch = db.batch()
            val garageRef = db.collection("users").document(uid).collection("garage").document(sightingId)
            val garageDocMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "manufacturer" to req.manufacturer.trim().take(60).ifBlank { "Unknown" },
                "model" to req.model.trim().take(80).ifBlank { "Unknown" },
                "generation" to req.generation.trim().take(60).ifBlank { "Unverified" },
                "yearEstimate" to req.yearEstimate.trim().take(30).ifBlank { "Unknown" },
                "trim" to req.trim.trim().take(80).ifBlank { "Standard" },
                "rarity" to req.rarity.label,
                "paintColor" to req.paintColor.trim().take(60),
                "paintFinish" to req.paintFinish.trim().take(40),
                "craftedFoil" to false,
                "photoBase64" to req.photoBase64.take(440_000),
                "studioPhotoBase64" to "",
                "perceptualHash" to req.perceptualHash.take(64),
                "photoQualityScore" to req.photoQualityScore.toLong().coerceIn(0, 100),
                "aiConfidenceModel" to req.aiConfidenceModel.toLong().coerceIn(0, 100),
                "aiConfidenceGeneration" to req.aiConfidenceGeneration.toLong().coerceIn(0, 100),
                "aiConfidenceVariant" to req.aiConfidenceVariant.toLong().coerceIn(0, 100),
                "visualEvidence" to req.visualEvidence.take(800),
                "researchSources" to req.researchSources.take(800),
                "userCorrected" to req.userCorrected,
                "locationCity" to req.locationCity.take(60),
                "locationCountry" to req.locationCountry.take(60),
                "latitude" to req.latitude,
                "longitude" to req.longitude,
                "favorite" to false,
                "imported" to false,
                "xpAwarded" to xpAwarded,
                "coinsAwarded" to coinsAwarded,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(garageRef, garageDocMap)

            val userRef = db.collection("users").document(uid)
            val favVehicle = user.favoriteVehicle.ifBlank { "${req.manufacturer} ${req.model}".take(100) }
            val userUpdateMap = mutableMapOf<String, Any>(
                "xp" to newXp,
                "coins" to (user.coins + coinsAwarded),
                "level" to newLevel,
                "totalSpots" to newTotal,
                "rareSpots" to newRare,
                "legendarySpots" to newLegendary,
                "favoriteVehicle" to favVehicle,
                "unlockedAchievements" to unlockedSet.toList().take(50),
                "lastSpotEpochMs" to nowMs,
                "weeklyCaptureCount" to (currentWeeklyCount + 1L),
                "weeklyCaptureWeekKey" to activeWeekKey,
                "flagCount" to newFlagCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!flagged) {
                userUpdateMap["spotStreak"] = streakTransition.newStreak
                userUpdateMap["lastSpotDay"] = todayUtc
                userUpdateMap["streakFreezes"] = streakTransition.remainingFreezes
                if (isBountyHit) {
                    userUpdateMap["claimedBountyDay"] = todayUtc
                }
            }
            batch.update(userRef, userUpdateMap)

            val profileRef = db.collection("player_profiles").document(uid)
            batch.update(
                profileRef,
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalSpots" to newTotal,
                    "rareSpots" to newRare,
                    "legendarySpots" to newLegendary,
                    "favoriteVehicle" to favVehicle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Discover Feed now showcases ONLY developed Studio Hero cars to keep the feed fast and crash-free
            // under heavy concurrent play. Vehicles are published automatically in saveDevelopedCarRender().

            if (!flagged && user.crewId.isNotBlank()) {
                val crewRef = db.collection("crews").document(user.crewId)
                val crewSnap = runCatching { crewRef.get().await() }.getOrNull()
                val crew = crewSnap?.toObject(Crew::class.java)
                if (crew != null && uid in crew.memberUids) {
                    val baseValue = if (crew.weekKey == activeWeekKey) crew.weeklyValueUsd else 0L
                    val baseSpots = if (crew.weekKey == activeWeekKey) crew.weeklySpots else 0L
                    batch.update(
                        crewRef,
                        mapOf(
                            "weeklyValueUsd" to (baseValue + req.rarity.estimatedValueUsd),
                            "weeklySpots" to (baseSpots + 1L),
                            "weekKey" to activeWeekKey,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            if (!flagged) {
                val isGermanPerf = req.manufacturer.lowercase() in listOf("mercedes-benz", "bmw", "audi", "porsche")
                currentMissions.forEach { rawMission ->
                    val effective = GameCatalog.effectiveMissionState(rawMission, nowMs)
                    val wasReset = effective.progress != rawMission.progress ||
                        effective.completed != rawMission.completed ||
                        effective.claimed != rawMission.claimed
                    if (!effective.completed) {
                        val nextProgress = when (effective.missionKey) {
                            "daily_spot_1" -> effective.progress + 1L
                            "daily_high_res" -> if (req.photoQualityScore >= 80) effective.progress + 1L else effective.progress
                            "weekly_german_trio" -> if (isGermanPerf) effective.progress + 1L else effective.progress
                            "weekly_rare_hunter" -> if (req.rarity.isRareOrAbove) effective.progress + 1L else effective.progress
                            else -> effective.progress
                        }.coerceAtMost(effective.target)
                        if (nextProgress != effective.progress || wasReset) {
                            batch.update(
                                userRef.collection("missions").document(effective.missionKey),
                                mapOf(
                                    "progress" to nextProgress,
                                    "completed" to (nextProgress >= effective.target),
                                    "claimed" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else if (wasReset) {
                        batch.update(
                            userRef.collection("missions").document(effective.missionKey),
                            mapOf(
                                "progress" to effective.progress,
                                "completed" to false,
                                "claimed" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            val localSighting = VehicleSighting(
                id = sightingId,
                userId = uid,
                manufacturer = req.manufacturer.trim().take(60).ifBlank { "Unknown" },
                model = req.model.trim().take(80).ifBlank { "Unknown" },
                generation = req.generation.trim().take(60).ifBlank { "Unverified" },
                yearEstimate = req.yearEstimate.trim().take(30).ifBlank { "Unknown" },
                trim = req.trim.trim().take(80).ifBlank { "Standard" },
                rarity = req.rarity.label,
                paintColor = req.paintColor.trim().take(60),
                paintFinish = req.paintFinish.trim().take(40),
                photoBase64 = req.photoBase64.take(440_000),
                perceptualHash = req.perceptualHash.take(64),
                photoQualityScore = req.photoQualityScore.toLong(),
                aiConfidenceModel = req.aiConfidenceModel.toLong(),
                aiConfidenceGeneration = req.aiConfidenceGeneration.toLong(),
                aiConfidenceVariant = req.aiConfidenceVariant.toLong(),
                visualEvidence = req.visualEvidence.take(800),
                researchSources = req.researchSources.take(800),
                userCorrected = req.userCorrected,
                locationCity = req.locationCity.take(60),
                locationCountry = req.locationCountry.take(60),
                latitude = req.latitude,
                longitude = req.longitude,
                xpAwarded = xpAwarded,
                coinsAwarded = coinsAwarded,
                createdAt = com.google.firebase.Timestamp.now(),
                updatedAt = com.google.firebase.Timestamp.now()
            )
            _localGarageFlow.value = listOf(localSighting) + _localGarageFlow.value.filter { it.id != sightingId }
            val updatedUser = user.copy(
                xp = newXp,
                coins = user.coins + coinsAwarded,
                level = newLevel,
                totalSpots = newTotal,
                rareSpots = newRare,
                legendarySpots = newLegendary,
                favoriteVehicle = favVehicle,
                unlockedAchievements = unlockedSet.toList().take(50),
                lastSpotEpochMs = nowMs,
                weeklyCaptureCount = (currentWeeklyCount + 1L),
                weeklyCaptureWeekKey = activeWeekKey,
                dailyStreak = if (streakTransition.newStreak > user.spotStreak) user.dailyStreak + 1 else user.dailyStreak,
                spotStreak = streakTransition.newStreak,
                lastSpotDay = todayUtc,
                streakFreezes = streakTransition.remainingFreezes,
                claimedBountyDay = if (isBountyHit) todayUtc else user.claimedBountyDay
            )
            _localUserFlow.value = updatedUser

            if (auth.currentUser != null) {
                try {
                    batch.commit().await()
                } catch (e: Exception) {
                    Log.w("CaringRepo", "Failed to commit batch to Firestore: ${e.message}")
                }
            }
            Result.success(
                SightingSubmissionOutcome(
                    xpAwarded = xpAwarded,
                    coinsAwarded = coinsAwarded,
                    newAchievements = newlyUnlocked,
                    flaggedSuspicious = flagged,
                    flagReason = flagReason,
                    isBountyHit = isBountyHit,
                    isGrailHit = isGrailHit,
                    newSpotStreak = streakTransition.newStreak,
                    freezeConsumed = streakTransition.freezeConsumed,
                    streakMultiplier = streakMult,
                    rarePaintBonus = rarePaintBonus
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun importUploadedPhotoToGarage(
        manufacturer: String,
        model: String,
        generation: String,
        yearEstimate: String,
        trim: String,
        rarity: RarityTier,
        paintColor: String = "",
        paintFinish: String = "",
        photoBase64: String,
        perceptualHash: String,
        photoQualityScore: Int,
        aiConfidenceModel: Int,
        aiConfidenceGeneration: Int,
        aiConfidenceVariant: Int,
        visualEvidence: String,
        researchSources: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (isGenericOrBlankName(manufacturer) ||
            isGenericOrBlankName(model)
        ) {
            return Result.failure(IllegalArgumentException("No car detected in uploaded image — not added to Garage."))
        }
        val sightingId = "imp_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "users/$uid/garage/$sightingId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "manufacturer" to manufacturer.trim().take(60),
                    "model" to model.trim().take(80),
                    "generation" to generation.trim().take(60).ifBlank { "Unverified" },
                    "yearEstimate" to yearEstimate.trim().take(30).ifBlank { "Unknown" },
                    "trim" to trim.trim().take(80).ifBlank { "Standard" },
                    "rarity" to rarity.label,
                    "paintColor" to paintColor.trim().take(60),
                    "paintFinish" to paintFinish.trim().take(40),
                    "craftedFoil" to false,
                    "photoBase64" to photoBase64.take(440_000),
                    "studioPhotoBase64" to "",
                    "perceptualHash" to perceptualHash.take(64),
                    "photoQualityScore" to photoQualityScore.toLong().coerceIn(0, 100),
                    "aiConfidenceModel" to aiConfidenceModel.toLong().coerceIn(0, 100),
                    "aiConfidenceGeneration" to aiConfidenceGeneration.toLong().coerceIn(0, 100),
                    "aiConfidenceVariant" to aiConfidenceVariant.toLong().coerceIn(0, 100),
                    "visualEvidence" to visualEvidence.ifBlank { "Detected from imported photo (0 XP • No achievements or makes)." }.take(800),
                    "researchSources" to researchSources.take(800),
                    "userCorrected" to false,
                    "locationCity" to "",
                    "locationCountry" to "",
                    "favorite" to false,
                    "imported" to true,
                    "xpAwarded" to 0L,
                    "coinsAwarded" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDevelopedCarRender(
        user: PrivateUser,
        sighting: VehicleSighting,
        studioPhotoBase64: String,
        costCoins: Long = GameCatalog.DEVELOP_CAR_COST_COINS
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (studioPhotoBase64.isBlank()) {
            return Result.failure(IllegalArgumentException("Generated studio image cannot be blank."))
        }
        if (user.coins < costCoins) {
            return Result.failure(IllegalStateException("Insufficient coins ($costCoins Coins required)."))
        }
        val sightingId = sighting.id
        val garagePath = "users/$uid/garage/$sightingId"
        val cleanStudio = studioPhotoBase64.take(440_000)
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "coins" to (user.coins - costCoins),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.document(garagePath),
                mapOf(
                    "studioPhotoBase64" to cleanStudio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Showcase developed studio cars in the public Discover Feed (uses dedicated doc ID so rules allow create)
            if (user.publicGarage) {
                val postId = "${DiscoverPost.DEVELOPED_POST_ID_PREFIX}$sightingId".take(128)
                val taggedHash = (DiscoverPost.DEVELOPED_HASH_PREFIX + sighting.perceptualHash.ifBlank { "studio01" }).take(64)
                val postRef = db.collection("discover_feed").document(postId)
                batch.set(
                    postRef,
                    mapOf(
                        "authorId" to uid,
                        "authorUsername" to user.username.take(30).ifBlank { "Spotter" },
                        "authorTitle" to user.activeTitle.take(40).ifBlank { "Street Spotter" },
                        "manufacturer" to sighting.manufacturer.trim().take(60).ifBlank { "Unknown" },
                        "model" to sighting.model.trim().take(80).ifBlank { "Unknown" },
                        "generation" to sighting.generation.trim().take(60).ifBlank { "Unverified" },
                        "yearEstimate" to sighting.yearEstimate.trim().take(30).ifBlank { "Unknown" },
                        "trim" to sighting.trim.trim().take(80).ifBlank { "Standard" },
                        "rarity" to RarityTier.fromLabel(sighting.rarity).label,
                        "paintColor" to sighting.paintColor.trim().take(60),
                        "photoBase64" to cleanStudio,
                        "perceptualHash" to taggedHash,
                        "locationCity" to sighting.locationCity.take(60),
                        "locationCountry" to sighting.locationCountry.take(60),
                        "latitude" to sighting.latitude,
                        "longitude" to sighting.longitude,
                        "likesCount" to 0L,
                        "commentsCount" to 0L,
                        "publicPost" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, garagePath)
            Result.failure(e)
        }
    }

    suspend fun updateImportedSightingDetails(
        sightingId: String,
        manufacturer: String,
        model: String,
        generation: String,
        yearEstimate: String,
        trim: String,
        rarity: RarityTier,
        aiConfidenceModel: Int,
        aiConfidenceGeneration: Int,
        aiConfidenceVariant: Int,
        visualEvidence: String,
        researchSources: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/garage/$sightingId"
        return try {
            db.document(path).update(
                mapOf(
                    "manufacturer" to manufacturer.trim().take(60).ifBlank { "Imported" },
                    "model" to model.trim().take(80).ifBlank { "Gallery Vehicle" },
                    "generation" to generation.trim().take(60).ifBlank { "Imported" },
                    "yearEstimate" to yearEstimate.trim().take(30).ifBlank { "N/A" },
                    "trim" to trim.trim().take(80).ifBlank { "Uploaded Photo" },
                    "rarity" to rarity.label,
                    "aiConfidenceModel" to aiConfidenceModel.toLong().coerceIn(0, 100),
                    "aiConfidenceGeneration" to aiConfidenceGeneration.toLong().coerceIn(0, 100),
                    "aiConfidenceVariant" to aiConfidenceVariant.toLong().coerceIn(0, 100),
                    "visualEvidence" to visualEvidence.take(800),
                    "researchSources" to researchSources.take(800),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteSighting(sighting: VehicleSighting): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/garage/${sighting.id}"
        return try {
            db.document(path).update(
                mapOf(
                    "favorite" to !sighting.favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSighting(sightingId: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/garage/$sightingId"
        _localGarageFlow.value = _localGarageFlow.value.filter { it.id != sightingId }
        if (auth.currentUser == null) return Result.success(Unit)
        return try {
            db.document(path).delete().await()
            runCatching { db.collection("discover_feed").document(sightingId).delete().await() }
            runCatching {
                db.collection("discover_feed")
                    .document("${DiscoverPost.DEVELOPED_POST_ID_PREFIX}$sightingId".take(128))
                    .delete()
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyReward(user: PrivateUser): Result<Long> {
        val uid = requireUserId()
        val today = todayKey()
        if (user.lastDailyClaimDay == today) {
            return Result.failure(IllegalStateException("Daily reward already claimed today."))
        }
        val path = "users/$uid"
        val nextStreak = user.dailyStreak + 1L
        val bonusCoins = (75L + (nextStreak.coerceAtMost(7L) * 15L))
        val bonusXp = 100L
        val nextXp = user.xp + bonusXp
        _localUserFlow.value = user.copy(
            xp = nextXp,
            coins = user.coins + bonusCoins,
            level = GameCatalog.calculateLevel(nextXp),
            dailyStreak = nextStreak,
            lastDailyClaimDay = today
        )
        if (auth.currentUser == null) return Result.success(bonusCoins)
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "xp" to nextXp,
                    "coins" to (user.coins + bonusCoins),
                    "level" to GameCatalog.calculateLevel(nextXp),
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimDay" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(uid),
                mapOf(
                    "xp" to nextXp,
                    "level" to GameCatalog.calculateLevel(nextXp),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(bonusCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimMissionReward(user: PrivateUser, mission: MissionState): Result<Unit> {
        val uid = requireUserId()
        val def = GameCatalog.missions.firstOrNull { it.key == mission.missionKey }
            ?: return Result.failure(IllegalArgumentException("Unknown mission"))
        val effective = GameCatalog.effectiveMissionState(mission)
        if (!effective.completed || effective.claimed) {
            return Result.failure(IllegalStateException("Mission not claimable"))
        }
        val path = "users/$uid/missions/${mission.missionKey}"
        val nextXp = user.xp + def.rewardXp
        _localMissionsFlow.value = _localMissionsFlow.value.map {
            if (it.missionKey == mission.missionKey) it.copy(claimed = true) else it
        }
        _localUserFlow.value = user.copy(
            xp = nextXp,
            coins = user.coins + def.rewardCoins,
            level = GameCatalog.calculateLevel(nextXp)
        )
        if (auth.currentUser == null) return Result.success(Unit)
        return try {
            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "claimed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "xp" to nextXp,
                    "coins" to (user.coins + def.rewardCoins),
                    "level" to GameCatalog.calculateLevel(nextXp),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(uid),
                mapOf(
                    "xp" to nextXp,
                    "level" to GameCatalog.calculateLevel(nextXp),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseOrEquipCosmetic(user: PrivateUser, itemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val item = GameCatalog.cosmetics.firstOrNull { it.id == itemId }
            ?: return Result.failure(IllegalArgumentException("Unknown cosmetic item"))
        val alreadyOwned = item.costCoins == 0L || itemId in user.unlockedCosmetics
        if (!alreadyOwned && user.coins < item.costCoins) {
            return Result.failure(IllegalStateException("Insufficient coins (${item.costCoins} required)"))
        }
        val path = "users/$uid"
        return try {
            val newCoins = if (alreadyOwned) user.coins else user.coins - item.costCoins
            val newUnlocked = (user.unlockedCosmetics + itemId).distinct().take(40)
            val updates = mutableMapOf<String, Any>(
                "coins" to newCoins,
                "unlockedCosmetics" to newUnlocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val profileUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            when (item.category) {
                "Frame" -> {
                    updates["activeFrame"] = item.id
                    profileUpdates["activeFrame"] = item.id
                }
                "Background" -> updates["activeBackground"] = item.id
                "Title" -> {
                    updates["activeTitle"] = item.name
                    profileUpdates["activeTitle"] = item.name
                }
                "CardSkin" -> {
                    updates["activeCardSkin"] = item.id
                    profileUpdates["activeCardSkin"] = item.id
                }
            }
            val batch = db.batch()
            batch.update(db.collection("users").document(uid), updates)
            batch.update(db.collection("player_profiles").document(uid), profileUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseStreakFreeze(user: PrivateUser): Result<Long> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (user.streakFreezes >= GameCatalog.MAX_STREAK_FREEZES) {
            return Result.failure(IllegalStateException("Streak Freeze inventory full (max ${GameCatalog.MAX_STREAK_FREEZES})."))
        }
        val cost = GameCatalog.STREAK_FREEZE_COST_COINS
        if (user.coins < cost) {
            return Result.failure(IllegalStateException("Need $cost Coins for a Streak Freeze."))
        }
        val nextFreezes = (user.streakFreezes + 1L).coerceAtMost(GameCatalog.MAX_STREAK_FREEZES)
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "coins" to (user.coins - cost),
                    "streakFreezes" to nextFreezes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextFreezes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGrailWishlist(
        user: PrivateUser,
        manufacturer: String,
        model: String
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val key = GameCatalog.canonicalVehicleKey(manufacturer, model)
        if (key.isBlank() || key == "|") return Result.failure(IllegalArgumentException("Invalid model"))
        val alreadyPinned = key in user.wishlistModels
        if (!alreadyPinned && user.wishlistModels.size >= GameCatalog.MAX_GRAIL_WISHLIST) {
            return Result.failure(IllegalStateException("Grail Wishlist is full (${GameCatalog.MAX_GRAIL_WISHLIST}/${GameCatalog.MAX_GRAIL_WISHLIST}). Unpin one first."))
        }
        val updated = if (alreadyPinned) user.wishlistModels - key else (user.wishlistModels + key).distinct().take(GameCatalog.MAX_GRAIL_WISHLIST)
        val path = "users/$uid"
        return try {
            db.document(path).update(
                mapOf(
                    "wishlistModels" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(!alreadyPinned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun craftDuplicateCards(
        user: PrivateUser,
        duplicates: List<VehicleSighting>,
        action: CraftAction
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (duplicates.size < 3) {
            return Result.failure(IllegalStateException("Need at least 3 copies of the same model to craft."))
        }
        val ordered = duplicates.sortedWith(
            compareByDescending<VehicleSighting> { !it.imported }
                .thenByDescending { it.favorite }
                .thenByDescending { it.photoQualityScore }
        )
        val path = "users/$uid/garage"
        return try {
            val batch = db.batch()
            val message = when (action) {
                CraftAction.UPGRADE_RARITY -> {
                    val target = ordered.firstOrNull {
                        !it.craftedFoil && GameCatalog.nextRarityUpgrade(RarityTier.fromLabel(it.rarity)) != null
                    } ?: return Result.failure(IllegalStateException("No eligible non-crafted copy (Common–Rare) to upgrade."))
                    val nextTier = GameCatalog.nextRarityUpgrade(RarityTier.fromLabel(target.rarity))
                        ?: return Result.failure(IllegalStateException("Maximum crafted tier reached."))
                    val sacrifice = ordered.filter { it.id != target.id }.take(2)
                    if (sacrifice.size < 2) {
                        return Result.failure(IllegalStateException("Need 2 duplicate copies to merge."))
                    }
                    batch.update(
                        db.collection("users").document(uid).collection("garage").document(target.id),
                        mapOf(
                            "rarity" to nextTier.label,
                            "craftedFoil" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    sacrifice.forEach { dupe ->
                        batch.delete(db.collection("users").document(uid).collection("garage").document(dupe.id))
                    }
                    "Upgraded ${target.displayModelTitle()} to ${nextTier.label} Crafted Foil!"
                }
                CraftAction.MINT_COINS -> {
                    val keeper = ordered.first()
                    val sacrifice = ordered.filter { it.id != keeper.id }.take(2)
                    if (sacrifice.size < 2) {
                        return Result.failure(IllegalStateException("Need 2 duplicate copies to salvage."))
                    }
                    val rarity = RarityTier.fromLabel(keeper.rarity)
                    val coinsReward = GameCatalog.salvageCoinsFor(rarity)
                    sacrifice.forEach { dupe ->
                        batch.delete(db.collection("users").document(uid).collection("garage").document(dupe.id))
                    }
                    batch.update(
                        db.collection("users").document(uid),
                        mapOf(
                            "coins" to (user.coins + coinsReward),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    "Salvaged 2 duplicates of ${keeper.displayModelTitle()} for +$coinsReward Coins!"
                }
            }
            batch.commit().await()
            Result.success(message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCrew(user: PrivateUser, rawName: String, rawTag: String): Result<Crew> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (user.crewId.isNotBlank()) {
            return Result.failure(IllegalStateException("Leave your current crew before creating a new one."))
        }
        val cleanName = rawName.trim().take(30)
        val cleanTag = rawTag.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(5)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Crew name must be at least 2 characters."))
        if (cleanTag.length < 2) return Result.failure(IllegalArgumentException("Crew tag must be 2–5 letters/numbers."))

        val crewId = "crew_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val weekKey = GameCatalog.currentMondayWeekKey()
        val path = "crews/$crewId"
        return try {
            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "crewId" to crewId,
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "ownerUid" to uid,
                    "ownerUsername" to user.username.take(30).ifBlank { "Spotter" },
                    "memberUids" to listOf(uid),
                    "weeklyValueUsd" to 0L,
                    "weeklySpots" to 0L,
                    "weekKey" to weekKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "crewId" to crewId,
                    "crewTag" to cleanTag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(uid),
                mapOf(
                    "crewTag" to cleanTag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(
                Crew(
                    id = crewId,
                    crewId = crewId,
                    name = cleanName,
                    tag = cleanTag,
                    ownerUid = uid,
                    ownerUsername = user.username,
                    memberUids = listOf(uid),
                    weekKey = weekKey
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinCrew(user: PrivateUser, crew: Crew): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (user.crewId.isNotBlank()) {
            return Result.failure(IllegalStateException("Leave your current crew first."))
        }
        if (uid in crew.memberUids) return Result.success(Unit)
        if (crew.memberUids.size >= GameCatalog.MAX_CREW_MEMBERS) {
            return Result.failure(IllegalStateException("Crew is full (${GameCatalog.MAX_CREW_MEMBERS}/${GameCatalog.MAX_CREW_MEMBERS})."))
        }
        val path = "crews/${crew.crewId}"
        return try {
            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "memberUids" to (crew.memberUids + uid).distinct(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "crewId" to crew.crewId,
                    "crewTag" to crew.tag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(uid),
                mapOf(
                    "crewTag" to crew.tag,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveCrew(user: PrivateUser, crew: Crew): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "crews/${crew.crewId}"
        return try {
            val remaining = crew.memberUids.filter { it != uid }
            val batch = db.batch()
            when {
                remaining.isEmpty() && crew.ownerUid == uid -> batch.delete(db.document(path))
                remaining.isNotEmpty() -> {
                    batch.update(
                        db.document(path),
                        mapOf(
                            "memberUids" to remaining,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "crewId" to "",
                    "crewTag" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(uid),
                mapOf(
                    "crewTag" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        username: String,
        country: String,
        city: String,
        favoriteVehicle: String,
        shareLocationDefault: Boolean,
        publicGarage: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val cleanName = username.trim().take(30)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Username must be at least 2 characters"))
        }
        _localUserFlow.value = _localUserFlow.value?.copy(
            username = cleanName,
            country = country.trim().take(60),
            city = city.trim().take(60),
            favoriteVehicle = favoriteVehicle.trim().take(100),
            shareLocationDefault = shareLocationDefault,
            publicGarage = publicGarage
        )
        if (auth.currentUser == null) return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "username" to cleanName,
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(60),
                    "favoriteVehicle" to favoriteVehicle.trim().take(100),
                    "shareLocationDefault" to shareLocationDefault,
                    "publicGarage" to publicGarage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(uid),
                mapOf(
                    "username" to cleanName,
                    "country" to country.trim().take(60),
                    "city" to city.trim().take(60),
                    "favoriteVehicle" to favoriteVehicle.trim().take(100),
                    "publicGarage" to publicGarage,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowPlayer(user: PrivateUser, targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        if (uid == targetUid) return Result.success(Unit)
        val isFollowing = targetUid in user.followingUids
        val nextFollowing = if (isFollowing) {
            user.followingUids - targetUid
        } else {
            (user.followingUids + targetUid).distinct().take(200)
        }
        val path = "users/$uid"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "followingUids" to nextFollowing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("player_profiles").document(targetUid),
                mapOf(
                    "followersCount" to FieldValue.increment(if (isFollowing) -1L else 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAiFeedback(
        aiSuggested: String,
        userCorrected: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val fid = "fb_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/ai_feedback/$fid"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "aiSuggestedVehicle" to aiSuggested.trim().take(140).ifBlank { "Unknown" },
                    "userCorrectedVehicle" to userCorrected.trim().take(140).ifBlank { "Unknown" },
                    "reason" to reason.trim().take(400).ifBlank { "User correction" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAppeal(sightingSummary: String, explanation: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val cleanExplanation = explanation.trim().take(500)
        if (cleanExplanation.length < 5) {
            return Result.failure(IllegalArgumentException("Please provide at least 5 characters explaining your appeal."))
        }
        val aid = "ap_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/appeals/$aid"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "sightingSummary" to sightingSummary.trim().take(140).ifBlank { "Flagged sighting" },
                    "explanation" to cleanExplanation,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    companion object {
        private const val MAX_DISCOVER_FETCH = 60L
        private const val MAX_DISCOVER_VISIBLE = 25
    }
}
