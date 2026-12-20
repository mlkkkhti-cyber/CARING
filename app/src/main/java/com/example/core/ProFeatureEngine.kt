package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.model.DiscoverPost
import com.example.data.model.GameCatalog
import com.example.data.model.PrivateUser
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// ─────────────────────────────────────────────────────────────────────────────
// SHOP BANNERS, PFPs & GARAGE FLOOR TEXTURES
// ─────────────────────────────────────────────────────────────────────────────

data class BannerStyle(
    val id: String,
    val name: String,
    val costCoins: Long,
    val startHex: Long,
    val midHex: Long,
    val endHex: Long,
    val accentHex: Long,
    val description: String,
    val limitedEdition: Boolean = false
)

data class PfpStyle(
    val id: String,
    val name: String,
    val costCoins: Long,
    val bgStartHex: Long,
    val bgEndHex: Long,
    val glyphColorHex: Long,
    val glyphKind: String, // "helmet", "apex", "turbo", "flag", "crown", "visor", "shield", "piston", "bolt", "diamond"
    val description: String,
    val limitedEdition: Boolean = false
)

data class GarageFloorStyle(
    val id: String,
    val name: String,
    val costCoins: Long,
    val baseHex: Long,
    val stripeHex: Long,
    val pattern: String, // "asphalt", "titanium", "carbon", "alcantara", "checkered", "marble"
    val description: String,
    val limitedEdition: Boolean = false
)

enum class CatchChime(val id: String, val label: String) {
    OFF("off", "Silent"),
    TELEMETRY("telemetry", "Telemetry Ping"),
    TURBO("turbo", "Turbo Flutter"),
    V10_BLIP("v10", "V10 Rev Blip");

    companion object {
        fun fromId(raw: String?): CatchChime = entries.firstOrNull { it.id == raw } ?: TELEMETRY
    }
}

object ProShopCatalog {
    const val MYSTERY_DROP_COST_COINS = 150L
    const val MYSTERY_DROP_DUPE_REFUND_COINS = 100L

    val banners = listOf(
        BannerStyle("banner_obsidian_pit", "Obsidian Pit", 0L, 0xFF0E1014, 0xFF181C24, 0xFF0B0C0F, 0xFFE11D48, "Matte carbon garage horizon"),
        BannerStyle("banner_monaco_night", "Monaco Harbor", 180L, 0xFF061028, 0xFF0E2B57, 0xFF071A30, 0xFF38BDF8, "Midnight sapphire Riviera lights"),
        BannerStyle("banner_tokyo_neon", "Tokyo Expressway", 240L, 0xFF1A092B, 0xFF3B0E49, 0xFF0B142C, 0xFFFF2D78, "Rainy Shuto neon magenta wash"),
        BannerStyle("banner_alpine_pass", "Stelvio Alpine", 260L, 0xFF0B1921, 0xFF1B3A4B, 0xFF0F2027, 0xFF7DD3FC, "High-altitude mist & steel blue"),
        BannerStyle("banner_redline_grid", "Redline Carbon", 320L, 0xFF28060E, 0xFF5A0D1D, 0xFF110A0D, 0xFFFF3358, "Anodized crimson start-line glow"),
        BannerStyle("banner_gulf_heritage", "Gulf Heritage", 380L, 0xFF10375C, 0xFF1F6F8B, 0xFF6B3E26, 0xFFFF7A00, "Classic endurance blue & papaya"),
        BannerStyle("banner_lemans_dawn", "Le Mans Dawn", 450L, 0xFF1A140B, 0xFF473110, 0xFF12100E, 0xFFF59E0B, "24-hour sunrise gold horizon", true),
        BannerStyle("banner_concours_platinum", "Concours Platinum", 550L, 0xFF161922, 0xFF3A4154, 0xFF111318, 0xFFE5E7EB, "Forged brushed platinum gallery", true)
    )

    val pfps = listOf(
        PfpStyle("pfp_helmet_std", "Track Helmet", 0L, 0xFF1D222C, 0xFF0F1218, 0xFFE11D48, "helmet", "Classic dark motorsport visor"),
        PfpStyle("pfp_crimson_apex", "Crimson Apex", 120L, 0xFF450A1B, 0xFF1C050C, 0xFFFF4D6D, "apex", "Racing triangle crest"),
        PfpStyle("pfp_cyan_turbo", "Boost Turbo", 160L, 0xFF082F49, 0xFF041724, 0xFF00E5FF, "turbo", "Twin-scroll compressor emblem"),
        PfpStyle("pfp_checkered_ace", "Checkered Ace", 200L, 0xFF1F2937, 0xFF111827, 0xFFF3F4F6, "flag", "Podium finish pennant"),
        PfpStyle("pfp_emerald_shield", "Monza Shield", 240L, 0xFF064E3B, 0xFF022C22, 0xFF34D399, "shield", "Heritage racing emerald crest"),
        PfpStyle("pfp_papaya_bolt", "Papaya Voltage", 280L, 0xFF431407, 0xFF1C0903, 0xFFFF6B00, "bolt", "Hybrid hypercar spark"),
        PfpStyle("pfp_titanium_piston", "Forged Piston", 320L, 0xFF1E293B, 0xFF0F172A, 0xFF94A3B8, "piston", "Machined billet engine icon"),
        PfpStyle("pfp_purple_visor", "Midnight Visor", 360L, 0xFF2E1065, 0xFF14072E, 0xFFC084FC, "visor", "Iridescent night-run visor"),
        PfpStyle("pfp_gold_crown", "Paddock Crown", 480L, 0xFF451A03, 0xFF1E0B01, 0xFFFBBF24, "crown", "Collector royalty emblem", true),
        PfpStyle("pfp_hyper_diamond", "Apex Diamond", 620L, 0xFF172554, 0xFF0A1026, 0xFF60A5FA, "diamond", "Ultra-rare collector insignia", true)
    )

    val garageFloors = listOf(
        GarageFloorStyle("floor_carbon", "Carbon Pit-Lane", 0L, 0xFF0D0E10, 0xFF1A1D24, "carbon", "Signature woven dark grid"),
        GarageFloorStyle("floor_asphalt", "Wet Asphalt", 150L, 0xFF101216, 0xFF222833, "asphalt", "Rain-slick street grain"),
        GarageFloorStyle("floor_titanium", "Brushed Titanium", 220L, 0xFF141820, 0xFF2C3442, "titanium", "Fine machined alloy grain"),
        GarageFloorStyle("floor_alcantara", "Alcantara Dark", 260L, 0xFF111114, 0xFF1D1D24, "alcantara", "Soft matte suede backdrop"),
        GarageFloorStyle("floor_checkered", "Checkered Paddock", 320L, 0xFF0F1115, 0xFF1F242E, "checkered", "Subtle finish-line tiles"),
        GarageFloorStyle("floor_marble", "Concours Marble", 420L, 0xFF12141A, 0xFF2A2E3A, "marble", "Polished showroom slate", true)
    )

    val crewCrestColors = listOf(
        0xFFE11D48L to "Crimson",
        0xFF00E5FFL to "Cyan",
        0xFFF59E0BL to "Gold",
        0xFF10B981L to "Emerald",
        0xFFFF6B00L to "Papaya",
        0xFFA855F7L to "Ultraviolet"
    )

    fun bannerById(id: String): BannerStyle = banners.firstOrNull { it.id == id } ?: banners.first()
    fun pfpById(id: String): PfpStyle = pfps.firstOrNull { it.id == id } ?: pfps.first()
    fun floorById(id: String): GarageFloorStyle = garageFloors.firstOrNull { it.id == id } ?: garageFloors.first()
}

// ─────────────────────────────────────────────────────────────────────────────
// FEATURE PREFERENCES MANAGER (Process-wide Singleton, instant reactive sync)
// ─────────────────────────────────────────────────────────────────────────────

data class OfflineSpotItem(
    val id: String,
    val manufacturer: String,
    val model: String,
    val rarity: String,
    val trim: String,
    val city: String,
    val timestampMs: Long
)

data class ProFeatureState(
    val activeBannerId: String = "banner_obsidian_pit",
    val activePfpId: String = "pfp_helmet_std",
    val activeFloorId: String = "floor_carbon",
    val unlockedProIds: Set<String> = setOf("banner_obsidian_pit", "pfp_helmet_std", "floor_carbon"),
    val pinnedGrailSightingId: String = "",
    val crewCrestColorHex: Long = 0xFFE11D48,
    val catchChime: CatchChime = CatchChime.TELEMETRY,
    val wifiOnlyHd: Boolean = false,
    val privateVaultMode: Boolean = false,
    val driverSafetyLock: Boolean = true,
    val autoLowRamScale: Boolean = true,
    val reactions: Map<String, String> = emptyMap(), // postId -> emoji
    val spotOfTheDayPostId: String = "",
    val spotOfTheDayDayKey: String = "",
    val claimedPassTiers: Set<Int> = emptySet(),
    val prestigeCount: Int = 0,
    val mysteryDropCount: Int = 0,
    val lastFreeDropDayKey: String = "",
    val referralCode: String = "",
    val referralsRedeemed: Int = 0,
    val monthlyContestEntryId: String = "",
    val offlineQueue: List<OfflineSpotItem> = emptyList(),
    val bonusCoinsLocal: Long = 0L,
    val spentCoinsLocal: Long = 0L
) {
    fun effectiveCoins(firestoreCoins: Long): Long =
        (firestoreCoins + bonusCoinsLocal - spentCoinsLocal).coerceAtLeast(0L)

    fun hasFreeDailyDrop(todayKey: String = GameCatalog.currentUtcDayKey()): Boolean =
        lastFreeDropDayKey != todayKey
}

class FeaturePrefs(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val state: StateFlow<ProFeatureState>
        get() = sharedState(appContext, prefs)

    private fun update(block: (ProFeatureState) -> ProFeatureState): ProFeatureState {
        val flow = sharedState(appContext, prefs)
        val next = synchronized(LOCK) {
            val updated = block(flow.value)
            flow.value = updated
            persist(prefs, updated)
            updated
        }
        return next
    }

    fun unlockAndEquipBanner(id: String, costCoins: Long, firestoreCoins: Long = Long.MAX_VALUE): Result<String> {
        val banner = ProShopCatalog.bannerById(id)
        val cur = state.value
        val alreadyOwned = costCoins <= 0L || id in cur.unlockedProIds
        if (!alreadyOwned && cur.effectiveCoins(firestoreCoins) < costCoins) {
            return Result.failure(IllegalStateException("Need $costCoins Coins for ${banner.name} (you have ${cur.effectiveCoins(firestoreCoins)} C)."))
        }
        update { st ->
            val spend = if (id in st.unlockedProIds || costCoins <= 0L) 0L else costCoins
            st.copy(
                activeBannerId = id,
                unlockedProIds = st.unlockedProIds + id,
                spentCoinsLocal = st.spentCoinsLocal + spend
            )
        }
        return Result.success(
            if (alreadyOwned) "Equipped Banner: ${banner.name}" else "Unlocked & equipped ${banner.name}! (-$costCoins C)"
        )
    }

    fun unlockAndEquipPfp(id: String, costCoins: Long, firestoreCoins: Long = Long.MAX_VALUE): Result<String> {
        val pfp = ProShopCatalog.pfpById(id)
        val cur = state.value
        val alreadyOwned = costCoins <= 0L || id in cur.unlockedProIds
        if (!alreadyOwned && cur.effectiveCoins(firestoreCoins) < costCoins) {
            return Result.failure(IllegalStateException("Need $costCoins Coins for ${pfp.name} (you have ${cur.effectiveCoins(firestoreCoins)} C)."))
        }
        update { st ->
            val spend = if (id in st.unlockedProIds || costCoins <= 0L) 0L else costCoins
            st.copy(
                activePfpId = id,
                unlockedProIds = st.unlockedProIds + id,
                spentCoinsLocal = st.spentCoinsLocal + spend
            )
        }
        return Result.success(
            if (alreadyOwned) "Equipped PFP: ${pfp.name}" else "Unlocked & equipped ${pfp.name}! (-$costCoins C)"
        )
    }

    fun unlockAndEquipFloor(id: String, costCoins: Long = ProShopCatalog.floorById(id).costCoins, firestoreCoins: Long = Long.MAX_VALUE): Result<String> {
        val floor = ProShopCatalog.floorById(id)
        val cur = state.value
        val alreadyOwned = costCoins <= 0L || id in cur.unlockedProIds
        if (!alreadyOwned && cur.effectiveCoins(firestoreCoins) < costCoins) {
            return Result.failure(IllegalStateException("Need $costCoins Coins for ${floor.name} (you have ${cur.effectiveCoins(firestoreCoins)} C)."))
        }
        update { st ->
            val spend = if (id in st.unlockedProIds || costCoins <= 0L) 0L else costCoins
            st.copy(
                activeFloorId = id,
                unlockedProIds = st.unlockedProIds + id,
                spentCoinsLocal = st.spentCoinsLocal + spend
            )
        }
        return Result.success(
            if (alreadyOwned) "Equipped Floor: ${floor.name}" else "Unlocked & equipped ${floor.name}! (-$costCoins C)"
        )
    }

    fun setPinnedGrail(sightingId: String) = update { it.copy(pinnedGrailSightingId = sightingId) }
    fun setCrewCrestColor(hex: Long) = update { it.copy(crewCrestColorHex = hex) }
    fun setCatchChime(chime: CatchChime) = update { it.copy(catchChime = chime) }
    fun setWifiOnlyHd(enabled: Boolean) = update { it.copy(wifiOnlyHd = enabled) }
    fun setPrivateVaultMode(enabled: Boolean) = update { it.copy(privateVaultMode = enabled) }
    fun setDriverSafetyLock(enabled: Boolean) = update { it.copy(driverSafetyLock = enabled) }
    fun setAutoLowRamScale(enabled: Boolean) = update { it.copy(autoLowRamScale = enabled) }

    fun toggleReaction(postId: String, emoji: String) = update {
        val next = it.reactions.toMutableMap()
        if (next[postId] == emoji) next.remove(postId) else next[postId] = emoji
        it.copy(reactions = next)
    }

    fun voteSpotOfDay(postId: String) = update {
        val today = GameCatalog.currentUtcDayKey()
        if (it.spotOfTheDayPostId == postId && it.spotOfTheDayDayKey == today) {
            it.copy(spotOfTheDayPostId = "", spotOfTheDayDayKey = "")
        } else {
            it.copy(spotOfTheDayPostId = postId, spotOfTheDayDayKey = today)
        }
    }

    /** Claims a Season Pass tier and actually grants the promised coins, cosmetic unlock, or Mystery Drop. */
    fun claimSeasonTier(tier: Int): String {
        val cur = state.value
        if (tier in cur.claimedPassTiers) return "Tier $tier already claimed."
        var message = "Claimed Tier $tier reward!"
        update { st ->
            if (tier in st.claimedPassTiers) return@update st
            val claimed = st.claimedPassTiers + tier
            when (tier) {
                1 -> {
                    message = "Tier 1 Claimed: +100 Bonus Coins!"
                    st.copy(claimedPassTiers = claimed, bonusCoinsLocal = st.bonusCoinsLocal + 100L)
                }
                2 -> {
                    message = "Tier 2 Claimed: Tokyo Expressway Banner unlocked!"
                    st.copy(claimedPassTiers = claimed, unlockedProIds = st.unlockedProIds + "banner_tokyo_neon")
                }
                3 -> {
                    val pull = pullFromPoolLocked(st)
                    message = "Tier 3 Drop: ${pull.second}"
                    pull.first.copy(claimedPassTiers = claimed)
                }
                4 -> {
                    message = "Tier 4 Claimed: +200 Bonus Coins!"
                    st.copy(claimedPassTiers = claimed, bonusCoinsLocal = st.bonusCoinsLocal + 200L)
                }
                5 -> {
                    message = "Tier 5 Claimed: Midnight Visor PFP unlocked!"
                    st.copy(claimedPassTiers = claimed, unlockedProIds = st.unlockedProIds + "pfp_purple_visor")
                }
                6 -> {
                    message = "Tier 6 Claimed: Brushed Titanium Floor unlocked!"
                    st.copy(claimedPassTiers = claimed, unlockedProIds = st.unlockedProIds + "floor_titanium")
                }
                7 -> {
                    val pull = pullFromPoolLocked(st)
                    message = "Tier 7 Drop: ${pull.second}"
                    pull.first.copy(claimedPassTiers = claimed)
                }
                8 -> {
                    message = "Tier 8 Claimed: +350 Bonus Coins!"
                    st.copy(claimedPassTiers = claimed, bonusCoinsLocal = st.bonusCoinsLocal + 350L)
                }
                9 -> {
                    message = "Tier 9 Claimed: Paddock Crown PFP unlocked!"
                    st.copy(claimedPassTiers = claimed, unlockedProIds = st.unlockedProIds + "pfp_gold_crown")
                }
                else -> {
                    message = "Tier 10 Claimed: Apex Trophy + 500 Bonus Coins!"
                    st.copy(
                        claimedPassTiers = claimed,
                        bonusCoinsLocal = st.bonusCoinsLocal + 500L,
                        unlockedProIds = st.unlockedProIds + "banner_lemans_dawn"
                    )
                }
            }
        }
        return message
    }

    fun incrementPrestige() = update { it.copy(prestigeCount = it.prestigeCount + 1) }

    /** Opens daily free Mystery Supply Drop (1/day) or pays 150 C for an extra crate. */
    fun openMysteryDrop(firestoreCoins: Long = 0L): Result<String> {
        val today = GameCatalog.currentUtcDayKey()
        val cur = state.value
        val isFree = cur.hasFreeDailyDrop(today)
        if (!isFree && cur.effectiveCoins(firestoreCoins) < ProShopCatalog.MYSTERY_DROP_COST_COINS) {
            return Result.failure(
                IllegalStateException("Daily free drop used! Next crate costs ${ProShopCatalog.MYSTERY_DROP_COST_COINS} C (you have ${cur.effectiveCoins(firestoreCoins)} C).")
            )
        }
        var outcome = ""
        update { st ->
            val spend = if (st.hasFreeDailyDrop(today)) 0L else ProShopCatalog.MYSTERY_DROP_COST_COINS
            val (afterPull, label) = pullFromPoolLocked(st)
            outcome = if (spend == 0L) "Daily Drop: $label" else "Crate (-$spend C): $label"
            afterPull.copy(
                lastFreeDropDayKey = today,
                spentCoinsLocal = st.spentCoinsLocal + spend
            )
        }
        return Result.success(outcome)
    }

    private fun pullFromPoolLocked(st: ProFeatureState): Pair<ProFeatureState, String> {
        val pool = mutableListOf<Pair<String, String>>()
        ProShopCatalog.banners.filter { it.id !in st.unlockedProIds }.forEach { pool.add(it.id to "Banner: ${it.name}") }
        ProShopCatalog.pfps.filter { it.id !in st.unlockedProIds }.forEach { pool.add(it.id to "PFP: ${it.name}") }
        ProShopCatalog.garageFloors.filter { it.id !in st.unlockedProIds }.forEach { pool.add(it.id to "Floor: ${it.name}") }
        val won = pool.randomOrNull()
        return if (won != null) {
            st.copy(
                unlockedProIds = st.unlockedProIds + won.first,
                mysteryDropCount = st.mysteryDropCount + 1
            ) to won.second
        } else {
            st.copy(
                bonusCoinsLocal = st.bonusCoinsLocal + ProShopCatalog.MYSTERY_DROP_DUPE_REFUND_COINS,
                mysteryDropCount = st.mysteryDropCount + 1
            ) to "All items owned! +${ProShopCatalog.MYSTERY_DROP_DUPE_REFUND_COINS} C refund"
        }
    }

    fun enterMonthlyContest(sightingId: String) = update { it.copy(monthlyContestEntryId = sightingId) }
    fun markReferralShared() = update { it.copy(referralsRedeemed = it.referralsRedeemed + 1) }

    fun enqueueOfflineSpot(item: OfflineSpotItem) = update {
        it.copy(offlineQueue = (listOf(item) + it.offlineQueue.filterNot { q -> q.id == item.id }).take(30))
    }

    fun removeOfflineSpot(id: String) = update {
        it.copy(offlineQueue = it.offlineQueue.filterNot { q -> q.id == id })
    }

    fun clearOfflineQueue() = update { it.copy(offlineQueue = emptyList()) }

    companion object {
        private const val PREFS_NAME = "caring_pro_features"
        private val LOCK = Any()

        @Volatile
        private var sharedFlow: MutableStateFlow<ProFeatureState>? = null

        fun getInstance(context: Context): FeaturePrefs = FeaturePrefs(context.applicationContext)

        private fun sharedState(context: Context, prefs: android.content.SharedPreferences): MutableStateFlow<ProFeatureState> {
            return sharedFlow ?: synchronized(LOCK) {
                sharedFlow ?: MutableStateFlow(load(prefs)).also { sharedFlow = it }
            }
        }

        private fun load(prefs: android.content.SharedPreferences): ProFeatureState {
            val unlocked = prefs.getStringSet("unlocked_pro", null)?.toSet()
                ?: setOf("banner_obsidian_pit", "pfp_helmet_std", "floor_carbon")
            val reactMap = mutableMapOf<String, String>()
            runCatching {
                val obj = JSONObject(prefs.getString("reactions_json", "{}") ?: "{}")
                obj.keys().forEach { k -> reactMap[k] = obj.optString(k) }
            }
            val tiers = prefs.getStringSet("pass_tiers", emptySet())
                ?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty()
            val queue = mutableListOf<OfflineSpotItem>()
            runCatching {
                val arr = JSONArray(prefs.getString("offline_queue_json", "[]") ?: "[]")
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    queue.add(
                        OfflineSpotItem(
                            id = o.optString("id"),
                            manufacturer = o.optString("make"),
                            model = o.optString("model"),
                            rarity = o.optString("rarity", "Common"),
                            trim = o.optString("trim", "Standard"),
                            city = o.optString("city"),
                            timestampMs = o.optLong("ts")
                        )
                    )
                }
            }
            var refCode = prefs.getString("ref_code", "").orEmpty()
            if (refCode.isBlank()) {
                refCode = "CRG-" + ((1000..9999).random())
                prefs.edit().putString("ref_code", refCode).apply()
            }
            return ProFeatureState(
                activeBannerId = prefs.getString("banner_id", "banner_obsidian_pit") ?: "banner_obsidian_pit",
                activePfpId = prefs.getString("pfp_id", "pfp_helmet_std") ?: "pfp_helmet_std",
                activeFloorId = prefs.getString("floor_id", "floor_carbon") ?: "floor_carbon",
                unlockedProIds = unlocked + setOf("banner_obsidian_pit", "pfp_helmet_std", "floor_carbon"),
                pinnedGrailSightingId = prefs.getString("grail_id", "").orEmpty(),
                crewCrestColorHex = prefs.getLong("crew_color", 0xFFE11D48),
                catchChime = CatchChime.fromId(prefs.getString("catch_chime", "telemetry")),
                wifiOnlyHd = prefs.getBoolean("wifi_only_hd", false),
                privateVaultMode = prefs.getBoolean("private_vault", false),
                driverSafetyLock = prefs.getBoolean("safety_lock", true),
                autoLowRamScale = prefs.getBoolean("auto_low_ram", true),
                reactions = reactMap,
                spotOfTheDayPostId = prefs.getString("sotd_id", "").orEmpty(),
                spotOfTheDayDayKey = prefs.getString("sotd_day", "").orEmpty(),
                claimedPassTiers = tiers,
                prestigeCount = prefs.getInt("prestige", 0),
                mysteryDropCount = prefs.getInt("mystery_drops", 0),
                lastFreeDropDayKey = prefs.getString("last_free_drop_day", "").orEmpty(),
                referralCode = refCode,
                referralsRedeemed = prefs.getInt("referrals_redeemed", 0),
                monthlyContestEntryId = prefs.getString("contest_entry", "").orEmpty(),
                offlineQueue = queue,
                bonusCoinsLocal = prefs.getLong("bonus_coins_local", 0L),
                spentCoinsLocal = prefs.getLong("spent_coins_local", 0L)
            )
        }

        private fun persist(prefs: android.content.SharedPreferences, next: ProFeatureState) {
            val reactJson = JSONObject().apply { next.reactions.forEach { (k, v) -> put(k, v) } }
            val qArr = JSONArray().apply {
                next.offlineQueue.take(30).forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("make", item.manufacturer)
                        put("model", item.model)
                        put("rarity", item.rarity)
                        put("trim", item.trim)
                        put("city", item.city)
                        put("ts", item.timestampMs)
                    })
                }
            }
            prefs.edit()
                .putString("banner_id", next.activeBannerId)
                .putString("pfp_id", next.activePfpId)
                .putString("floor_id", next.activeFloorId)
                .putStringSet("unlocked_pro", next.unlockedProIds)
                .putString("grail_id", next.pinnedGrailSightingId)
                .putLong("crew_color", next.crewCrestColorHex)
                .putString("catch_chime", next.catchChime.id)
                .putBoolean("wifi_only_hd", next.wifiOnlyHd)
                .putBoolean("private_vault", next.privateVaultMode)
                .putBoolean("safety_lock", next.driverSafetyLock)
                .putBoolean("auto_low_ram", next.autoLowRamScale)
                .putString("reactions_json", reactJson.toString())
                .putString("sotd_id", next.spotOfTheDayPostId)
                .putString("sotd_day", next.spotOfTheDayDayKey)
                .putStringSet("pass_tiers", next.claimedPassTiers.map { it.toString() }.toSet())
                .putInt("prestige", next.prestigeCount)
                .putInt("mystery_drops", next.mysteryDropCount)
                .putString("last_free_drop_day", next.lastFreeDropDayKey)
                .putInt("referrals_redeemed", next.referralsRedeemed)
                .putString("contest_entry", next.monthlyContestEntryId)
                .putString("offline_queue_json", qArr.toString())
                .putLong("bonus_coins_local", next.bonusCoinsLocal)
                .putLong("spent_coins_local", next.spentCoinsLocal)
                .apply()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// AUTOMOTIVE KNOWLEDGE
// ─────────────────────────────────────────────────────────────────────────────

data class ChassisGuideItem(val brand: String, val codes: String, val summary: String)
data class SpotterCheatSheet(val title: String, val clues: List<String>)

object CarKnowledgeEngine {
    fun estimateProductionRarityNote(rarity: RarityTier, model: String): String {
        val m = model.lowercase(Locale.ROOT)
        return when {
            "f40" in m || "f50" in m || "enzo" in m || "laferrari" in m -> "Est. 349–1,311 built • Museum tier"
            "gt3 rs" in m -> "Est. ~2,000–4,000/gen • Track spec"
            "gt2 rs" in m -> "Est. ~1,000 built • Twin-turbo apex"
            "carrera gt" in m -> "1,270 built worldwide • V10 icon"
            "918" in m -> "918 units worldwide • Holy Trinity"
            "clk gtr" in m -> "28 units built • Ultra-rare legend"
            "svj" in m -> "900 coupes / 800 roadsters"
            "p1" in m -> "375 units worldwide"
            "chiron" in m -> "500 units worldwide"
            "senna" in m -> "500 units worldwide"
            rarity == RarityTier.ULTRA_RARE -> "Est. < 500 built globally"
            rarity == RarityTier.MYTHIC -> "Est. 500–1,500 built globally"
            rarity == RarityTier.LEGENDARY -> "Est. 1,500–5,000 built globally"
            rarity == RarityTier.EPIC -> "Low-volume performance production"
            rarity == RarityTier.RARE -> "Limited enthusiast trim"
            rarity == RarityTier.UNCOMMON -> "Elevated sport / luxury series"
            else -> "High-volume street production"
        }
    }

    val chassisCodes = listOf(
        ChassisGuideItem("BMW M3", "E30 → E36 → E46 → E92 → F80 → G80", "E30 boxed arches • E46 iconic I6 • E92 only V8 • G80 tall vertical kidney grille"),
        ChassisGuideItem("Porsche 911", "930 → 964 → 993 → 996 → 997 → 991 → 992", "993 last air-cooled • 996 fried-egg lights • 992 full-width LED tail bar"),
        ChassisGuideItem("Mercedes-AMG C63", "W204 → W205 → W206", "W204 6.2L NA V8 • W205 4.0L Biturbo V8 • W206 turbo hybrid"),
        ChassisGuideItem("Nissan GT-R", "R32 → R33 → R34 → R35", "R32 Godzilla • R34 blue/gold icon • R35 quad round tails & VR38"),
        ChassisGuideItem("Audi RS 6 Avant", "C5 → C6 → C7 → C8", "C6 V10 twin-turbo • C7/C8 4.0T V8 widebody wagon"),
        ChassisGuideItem("Ferrari Mid-V8", "360 → F430 → 458 → 488 → F8 → 296", "458 last NA V8 triple center pipes • 488 side intakes • 296 V6 hybrid"),
        ChassisGuideItem("VW Golf R", "Mk4 R32 → Mk6 → Mk7 → Mk8", "Mk7 twin oval quads • Mk8 blue DRL brow & drift mode"),
        ChassisGuideItem("Toyota Supra", "A70 → A80 → A90", "A80 2JZ curved wing • A90 double-bubble roof & BMW B58")
    )

    val cheatSheets = listOf(
        SpotterCheatSheet(
            "Porsche 911 Carrera vs GT3 vs GT3 RS",
            listOf(
                "Carrera: clean smooth hood, pop-up spoiler, outer dual/quad pipes",
                "GT3: dual hood nostrils, swan-neck wing, center twin exhausts, center-lock wheels",
                "GT3 RS: giant roof-high DRS wing, deep front fender louver cutouts, aero side blades"
            )
        ),
        SpotterCheatSheet(
            "BMW 3 Series vs Real M3",
            listOf(
                "Real M3 always has flared box rear fenders & twin-stalk M mirrors",
                "Quad clustered exhaust pipes (not outer dual rectangles)",
                "Carbon roof on G80/F80 coupe/sedan unless sunroof optioned"
            )
        ),
        SpotterCheatSheet(
            "Mercedes AMG Line vs Real AMG 63",
            listOf(
                "Real 63 AMG has wider front track, flared arches & quad squared/trapezoid pipes",
                "Look for 'V8 BITURBO' or '6.3' fender badges & large cross-drilled rotors",
                "Panamericana vertical grille slats come standard on newer AMG 63 models"
            )
        ),
        SpotterCheatSheet(
            "Audi S-Line vs Real RS",
            listOf(
                "Two massive oval RS tailpipes (S models have quad small round tips)",
                "Blistered quattro fender haunches & honeycomb grille without vertical chrome",
                "Red brake calipers + perforated wave rotors"
            )
        )
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// TRUST, ANTI-CHEAT & DEVICE GUARD
// ─────────────────────────────────────────────────────────────────────────────

object TrustAndSafetyEngine {
    /** Heuristic moiré / screen-capture detector measuring high-frequency pixel grid transitions. */
    fun detectScreenMoireRisk(bitmap: Bitmap): Pair<Boolean, Int> {
        return runCatching {
            val w = min(96, bitmap.width.coerceAtLeast(1))
            val h = min(96, bitmap.height.coerceAtLeast(1))
            val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
            var highFreqH = 0
            var highFreqV = 0
            var total = 0
            for (y in 1 until h - 1) {
                for (x in 1 until w - 1) {
                    val p = Color.red(scaled.getPixel(x, y))
                    val l = Color.red(scaled.getPixel(x - 1, y))
                    val r = Color.red(scaled.getPixel(x + 1, y))
                    val u = Color.red(scaled.getPixel(x, y - 1))
                    val d = Color.red(scaled.getPixel(x, y + 1))
                    val lapH = abs(2 * p - l - r)
                    val lapV = abs(2 * p - u - d)
                    if (lapH in 18..55) highFreqH++
                    if (lapV in 18..55) highFreqV++
                    total++
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            val ratio = if (total == 0) 0.0 else ((highFreqH + highFreqV).toDouble() / (total * 2.0))
            val score = (ratio * 260.0).toInt().coerceIn(0, 100)
            (score >= 76) to score
        }.getOrDefault(false to 0)
    }

    /** Hamming distance duplicate check on perceptual hash strings. */
    fun isNearDuplicateHash(hashA: String, hashB: String, maxDiff: Int = 3): Boolean {
        if (hashA.length < 8 || hashB.length < 8) return false
        val len = min(hashA.length, hashB.length)
        var diff = 0
        for (i in 0 until len) {
            if (hashA[i] != hashB[i]) diff++
            if (diff > maxDiff) return false
        }
        return true
    }

    fun isVerifiedPhotographer(garage: List<VehicleSighting>): Boolean {
        if (garage.size < 8) return false
        val liveCount = garage.count { !it.imported }
        val avgQuality = garage.map { it.photoQualityScore }.average()
        return (liveCount.toDouble() / garage.size) >= 0.7 && avgQuality >= 72.0
    }

    fun isLowRamDevice(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.isLowRamDevice || am.memoryClass <= 192
    }

    fun isOnWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun shouldDownsampleForSavings(context: Context, proState: ProFeatureState): Boolean {
        val dataSaver = proState.wifiOnlyHd && !isOnWifi(context)
        val lowRam = proState.autoLowRamScale && isLowRamDevice(context)
        return dataSaver || lowRam
    }

    /** Adaptive WebP thumbnail encoder to save bandwidth & memory. */
    fun encodeAdaptiveWebp(bitmap: Bitmap, maxEdge: Int = 480, quality: Int = 68): ByteArray {
        val scale = min(1f, maxEdge.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
        } else bitmap
        val out = ByteArrayOutputStream()
        val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
        target.compress(fmt, quality, out)
        if (target !== bitmap) target.recycle()
        return out.toByteArray()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// WRAPPED, MASTERY, SEASON PASS, PASSPORT, SERIAL & DISTRICT
// ─────────────────────────────────────────────────────────────────────────────

data class BrandMasteryProgress(
    val brand: String,
    val count: Int,
    val tier: Int,
    val nextTarget: Int,
    val perkLabel: String
)

data class SeasonTierReward(
    val tier: Int,
    val xpRequired: Long,
    val rewardTitle: String
)

data class CaringWrappedSummary(
    val totalSpots: Int,
    val developedCount: Int,
    val estimatedTotalHp: Int,
    val topBrand: String,
    val rarestCarLabel: String,
    val countriesCount: Int,
    val totalValueUsd: Long,
    val archetype: String,
    val rarityCounts: Map<RarityTier, Int>
)

object WrappedStatsEngine {
    val masteryBrands = listOf("Porsche", "BMW", "Mercedes-Benz", "Ferrari", "Lamborghini", "Audi", "Nissan", "Toyota", "McLaren")

    fun computeBrandMastery(garage: List<VehicleSighting>): List<BrandMasteryProgress> {
        return masteryBrands.map { brand ->
            val count = garage.count { it.manufacturer.equals(brand, ignoreCase = true) }
            val (tier, nextTarget, perk) = when {
                count >= 15 -> Triple(4, 15, "Grand Master Title")
                count >= 8 -> Triple(3, 15, "+15% Brand XP")
                count >= 4 -> Triple(2, 8, "+10% Brand Coins")
                count >= 1 -> Triple(1, 4, "Collector Badge")
                else -> Triple(0, 1, "Spot 1 to unlock")
            }
            BrandMasteryProgress(brand, count, tier, nextTarget, perk)
        }
    }

    val seasonTiers = (1..10).map { tier ->
        val xpReq = tier * 500L
        val reward = when (tier) {
            1 -> "+100 Bonus Coins"
            2 -> "Tokyo Expressway Banner"
            3 -> "Free Mystery Supply Drop"
            4 -> "+200 Bonus Coins"
            5 -> "Midnight Visor PFP"
            6 -> "Brushed Titanium Floor"
            7 -> "Free Mystery Supply Drop"
            8 -> "+350 Bonus Coins"
            9 -> "Paddock Crown PFP"
            else -> "Le Mans Dawn Banner + 500 C"
        }
        SeasonTierReward(tier, xpReq, reward)
    }

    fun isCarsAndCoffeeWeekend(nowMs: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        return day == Calendar.SATURDAY || day == Calendar.SUNDAY
    }

    fun computeWrapped(garage: List<VehicleSighting>): CaringWrappedSummary {
        val developed = garage.count { it.studioPhotoBase64.isNotBlank() }
        val estHp = garage.sumOf { s ->
            when (RarityTier.fromLabel(s.rarity)) {
                RarityTier.COMMON -> 195
                RarityTier.UNCOMMON -> 310
                RarityTier.RARE -> 460
                RarityTier.EPIC -> 610
                RarityTier.LEGENDARY -> 740
                RarityTier.MYTHIC -> 860
                RarityTier.ULTRA_RARE -> 1020
            }
        }
        val topBrand = garage.groupingBy { it.manufacturer.ifBlank { "Unknown" } }
            .eachCount()
            .maxByOrNull { it.value }?.key ?: "None yet"
        val rarest = garage.maxByOrNull { RarityTier.fromLabel(it.rarity).sortWeight }
        val rarestLabel = rarest?.let { "${it.manufacturer} ${it.displayModelTitle()}" } ?: "No spots yet"
        val countries = garage.mapNotNull { it.locationCountry.trim().takeIf { c -> c.isNotBlank() } }.toSet().size
        val value = GameCatalog.estimateGarageValueUsd(garage)
        val rarityCounts = garage.groupingBy { RarityTier.fromLabel(it.rarity) }.eachCount()
        val archetype = when {
            garage.any { RarityTier.fromLabel(it.rarity) == RarityTier.ULTRA_RARE } -> "Hypercar Royalty"
            developed >= 5 -> "Studio Curator"
            countries >= 3 -> "Global Spotter"
            garage.size >= 25 -> "Street Archivist"
            garage.isNotEmpty() -> "Rising Hunter"
            else -> "Rookie Spotter"
        }
        return CaringWrappedSummary(garage.size, developed, estHp, topBrand, rarestLabel, countries, value, archetype, rarityCounts)
    }

    fun countryPassport(garage: List<VehicleSighting>): Map<String, Int> {
        return garage.mapNotNull { it.locationCountry.trim().takeIf { c -> c.isNotBlank() } }
            .groupingBy { it.uppercase(Locale.ROOT) }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .associate { it.key to it.value }
    }

    fun cityHotspots(garage: List<VehicleSighting>): List<Pair<String, Int>> {
        return garage.mapNotNull { it.locationCity.trim().takeIf { c -> c.isNotBlank() } }
            .groupingBy { it.uppercase(Locale.ROOT) }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(6)
            .map { it.key to it.value }
    }

    fun formatCardSerial(sighting: VehicleSighting, allGarage: List<VehicleSighting>): String {
        val sorted = allGarage.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
        val idx = sorted.indexOfFirst { it.id == sighting.id }.let { if (it >= 0) it + 1 else 1 }
        val city = sighting.locationCity.ifBlank { "GLOBAL" }.uppercase(Locale.ROOT).take(12)
        return "#${idx.toString().padStart(4, '0')} $city"
    }

    fun hasTwinSpotInGarage(post: DiscoverPost, garage: List<VehicleSighting>): Boolean {
        return garage.any {
            it.manufacturer.equals(post.manufacturer, true) &&
                it.displayModelTitle().equals(post.model, true)
        }
    }

    fun isFirstGlobalDiscovery(sighting: VehicleSighting, feed: List<DiscoverPost>): Boolean {
        if (sighting.imported) return false
        return feed.none {
            it.manufacturer.equals(sighting.manufacturer, true) &&
                it.model.equals(sighting.displayModelTitle(), true)
        }
    }

    fun districtLeaderName(user: PrivateUser?, feed: List<DiscoverPost>): Pair<String, String> {
        val city = user?.city?.ifBlank { "Global District" } ?: "Global District"
        val topLocalAuthor = feed
            .filter { city == "Global District" || it.locationCity.equals(city, true) }
            .groupingBy { it.authorUsername.ifBlank { "Driver" } }
            .eachCount()
            .maxByOrNull { it.value }?.key
        val crownHolder = topLocalAuthor ?: user?.username ?: "Unclaimed"
        return city to crownHolder
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// AUDIO CHIME SYNTHESIZER (Leak-safe native AudioTrack)
// ─────────────────────────────────────────────────────────────────────────────

object CatchChimePlayer {
    fun play(chime: CatchChime) {
        if (chime == CatchChime.OFF) return
        Thread {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val durationMs = when (chime) {
                    CatchChime.TELEMETRY -> 180
                    CatchChime.TURBO -> 260
                    CatchChime.V10_BLIP -> 340
                    CatchChime.OFF -> 0
                }
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = 1.0 - (i.toDouble() / numSamples)
                    val sample = when (chime) {
                        CatchChime.TELEMETRY -> {
                            val freq = if (t < 0.08) 880.0 else 1320.0
                            sin(2.0 * PI * freq * t) * env * 0.45
                        }
                        CatchChime.TURBO -> {
                            val flutter = 0.55 + 0.45 * sin(2.0 * PI * 28.0 * t)
                            val freq = 1400.0 - 700.0 * (i.toDouble() / numSamples)
                            sin(2.0 * PI * freq * t) * flutter * env * 0.4
                        }
                        CatchChime.V10_BLIP -> {
                            val freq = 220.0 + 480.0 * sin(PI * (i.toDouble() / numSamples))
                            (sin(2.0 * PI * freq * t) + 0.5 * sin(4.0 * PI * freq * t) + 0.25 * sin(6.0 * PI * freq * t)) * env * 0.28
                        }
                        CatchChime.OFF -> 0.0
                    }
                    pcm[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }
                val minBuf = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                val bufSize = maxOf(minBuf, pcm.size * 2)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    Thread.sleep((durationMs + 90).toLong())
                }
            } catch (_: Throwable) {
                // Swallow audio failures on muted/emulated hardware
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }.start()
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// STORY 9:16, PRINTABLE POSTER, WRAPPED & 3D INTERACTIVE WEB CARD EXPORTER
// ─────────────────────────────────────────────────────────────────────────────

object StoryPosterExporter {
    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    suspend fun shareStoryOrPoster(
        context: Context,
        sighting: VehicleSighting,
        username: String,
        serialLabel: String,
        isPoster: Boolean
    ): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val w = 1080
            val h = if (isPoster) 1520 else 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            var photoBmp: Bitmap? = null
            try {
                val canvas = Canvas(bmp)
                val rarity = RarityTier.fromLabel(sighting.rarity)
                val accent = rarity.color.toArgbCompat()

                val bgPaint = Paint().apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#0D0E10"), Color.parseColor("#181B22"), Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

                // Soft rarity radial spotlight
                canvas.drawRect(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    Paint().apply {
                        shader = RadialGradient(w * 0.5f, h * 0.28f, w * 0.65f, (accent and 0x00FFFFFF) or 0x33000000, Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    }
                )

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 8f
                    color = accent
                }
                canvas.drawRoundRect(RectF(42f, 42f, w - 42f, h - 42f), 42f, 42f, borderPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 52f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    letterSpacing = 0.16f
                }
                canvas.drawText("CARING", 86f, 140f, titlePaint)

                val serialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    textSize = 28f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(serialLabel.take(22), w - 86f, 136f, serialPaint)

                val photoB64 = sighting.studioPhotoBase64.ifBlank { sighting.photoBase64 }
                photoBmp = ImageProcessor.decodeBase64Bitmap(photoB64, lowEndMode = false)
                val imgTop = 210f
                val imgBottom = if (isPoster) 960f else 1240f
                val imgRect = RectF(78f, imgTop, w - 78f, imgBottom)
                val localPhoto = photoBmp
                if (localPhoto != null) {
                    val clip = Path().apply { addRoundRect(imgRect, 28f, 28f, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(clip)
                    val srcRatio = localPhoto.width.toFloat() / localPhoto.height.coerceAtLeast(1)
                    val dstRatio = imgRect.width() / imgRect.height()
                    val drawRect = if (srcRatio > dstRatio) {
                        val drawW = imgRect.height() * srcRatio
                        val left = imgRect.centerX() - drawW / 2f
                        RectF(left, imgRect.top, left + drawW, imgRect.bottom)
                    } else {
                        val drawH = imgRect.width() / srcRatio
                        val top = imgRect.centerY() - drawH / 2f
                        RectF(imgRect.left, top, imgRect.right, top + drawH)
                    }
                    canvas.drawBitmap(localPhoto, null, drawRect, Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.restore()
                } else {
                    canvas.drawRoundRect(imgRect, 28f, 28f, Paint().apply { color = Color.parseColor("#1A1D24") })
                }

                // Studio / Live badge inside frame
                val badgeLabel = if (sighting.studioPhotoBase64.isNotBlank()) "STUDIO HERO" else if (!sighting.imported) "LIVE CAMERA VERIFIED" else "GARAGE IMPORT"
                canvas.drawRoundRect(RectF(108f, imgTop + 28f, 450f, imgTop + 82f), 20f, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CC0D0E10") })
                canvas.drawText(badgeLabel, 132f, imgTop + 65f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 24f; typeface = Typeface.DEFAULT_BOLD })

                val yBase = imgBottom + 98f
                canvas.drawText(
                    sighting.rarity.uppercase(Locale.ROOT),
                    86f,
                    yBase,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 34f; typeface = Typeface.DEFAULT_BOLD; letterSpacing = 0.14f }
                )
                canvas.drawText(
                    sighting.manufacturer.uppercase(Locale.ROOT),
                    86f,
                    yBase + 66f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#9CA3AF"); textSize = 38f; typeface = Typeface.DEFAULT_BOLD }
                )
                canvas.drawText(
                    sighting.displayModelTitle().take(22),
                    86f,
                    yBase + 146f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 72f; typeface = Typeface.DEFAULT_BOLD }
                )
                val meta = listOf(sighting.generation, sighting.trim, sighting.yearEstimate, sighting.paintColor)
                    .filter { it.isNotBlank() && !it.equals("Unverified", true) }
                    .joinToString("  •  ")
                canvas.drawText(
                    meta.take(48),
                    86f,
                    yBase + 206f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C9CDD6"); textSize = 28f }
                )
                val prodNote = CarKnowledgeEngine.estimateProductionRarityNote(rarity, sighting.model)
                canvas.drawText(
                    prodNote,
                    86f,
                    yBase + 258f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7DD3FC"); textSize = 24f; typeface = Typeface.DEFAULT_BOLD }
                )

                canvas.drawLine(86f, h - 142f, w - 86f, h - 142f, Paint().apply { color = Color.parseColor("#2A2F3A"); strokeWidth = 3f })
                canvas.drawText(
                    "Spotted by $username" + if (sighting.locationCity.isNotBlank()) "  •  ${sighting.locationCity}" else "",
                    86f,
                    h - 86f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C9CDD6"); textSize = 28f }
                )

                val postersDir = File(context.cacheDir, "posters").apply { mkdirs() }
                val file = File(postersDir, "caring_export_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 94, it) }

                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "Spotted ${sighting.manufacturer} ${sighting.displayModelTitle()} (${sighting.rarity}) on CARING!")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, if (isPoster) "Print / Share Studio Poster" else "Share 9:16 Story"))
                }
            } finally {
                runCatching { photoBmp?.recycle() }
                runCatching { bmp.recycle() }
            }
        }
    }

    /** Shares a polished 1080x1350 CARING Wrapped summary card PNG. */
    suspend fun shareWrappedSummary(
        context: Context,
        username: String,
        summary: CaringWrappedSummary
    ): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val w = 1080
            val h = 1350
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bmp)
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.parseColor("#0D0E10"), Color.parseColor("#1D1024"), Shader.TileMode.CLAMP)
                })
                canvas.drawRoundRect(RectF(42f, 42f, w - 42f, h - 42f), 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 8f; color = Color.parseColor("#E11D48")
                })
                canvas.drawText("CARING WRAPPED", 90f, 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E11D48"); textSize = 36f; typeface = Typeface.DEFAULT_BOLD; letterSpacing = 0.18f
                })
                canvas.drawText(username.uppercase(Locale.ROOT), 90f, 232f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE; textSize = 66f; typeface = Typeface.DEFAULT_BOLD
                })
                canvas.drawText("ARCHETYPE: ${summary.archetype.uppercase(Locale.ROOT)}", 90f, 320f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#00E5FF"); textSize = 34f; typeface = Typeface.DEFAULT_BOLD
                })
                val rows = listOf(
                    "TOTAL SPOTS" to "${summary.totalSpots}",
                    "STUDIO DEVELOPED" to "${summary.developedCount}",
                    "EST. TOTAL HP" to "${summary.estimatedTotalHp} HP",
                    "GARAGE VALUE" to GameCatalog.formatCompactUsd(summary.totalValueUsd),
                    "COUNTRIES" to "${summary.countriesCount}",
                    "TOP BRAND" to summary.topBrand.uppercase(Locale.ROOT),
                    "RAREST FIND" to summary.rarestCarLabel.take(28)
                )
                var y = 460f
                rows.forEach { (k, v) ->
                    canvas.drawText(k, 90f, y, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#9CA3AF"); textSize = 26f; typeface = Typeface.DEFAULT_BOLD })
                    canvas.drawText(v, 90f, y + 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 44f; typeface = Typeface.DEFAULT_BOLD })
                    y += 116f
                }
                val postersDir = File(context.cacheDir, "posters").apply { mkdirs() }
                val file = File(postersDir, "caring_wrapped_${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 94, it) }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "My CARING Wrapped: ${summary.archetype} • ${summary.totalSpots} cars spotted!")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, "Share CARING Wrapped"))
                }
            } finally {
                runCatching { bmp.recycle() }
            }
        }
    }

    /**
     * Shareable standalone HTML card viewer with cleanly re-encoded JPEG (never truncated Base64!)
     * and interactive 3D pointer tilt + holographic foil shimmer.
     */
    suspend fun shareInteractiveWebCard(
        context: Context,
        sighting: VehicleSighting,
        username: String,
        serialLabel: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val rawB64 = sighting.studioPhotoBase64.ifBlank { sighting.photoBase64 }
            val safeImgB64 = runCatching {
                val bmp = ImageProcessor.decodeBase64Bitmap(rawB64, lowEndMode = false)
                if (bmp != null) {
                    val scale = min(1f, 920f / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
                    val resized = if (scale < 1f) {
                        Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt().coerceAtLeast(1), (bmp.height * scale).toInt().coerceAtLeast(1), true)
                    } else bmp
                    val out = ByteArrayOutputStream()
                    resized.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    if (resized !== bmp) resized.recycle()
                    bmp.recycle()
                    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                } else ""
            }.getOrDefault("")

            val rarity = RarityTier.fromLabel(sighting.rarity)
            val accentHex = String.format(Locale.US, "#%06X", rarity.color.toArgbCompat() and 0xFFFFFF)
            val safeTitle = escapeHtml("${sighting.manufacturer} ${sighting.displayModelTitle()}")
            val safeRarity = escapeHtml(sighting.rarity)
            val safeMeta = escapeHtml(listOf(sighting.generation, sighting.trim, sighting.yearEstimate).filter { it.isNotBlank() }.joinToString(" • "))
            val safeUser = escapeHtml(username)
            val safeSerial = escapeHtml(serialLabel)
            val imgTag = if (safeImgB64.isNotBlank()) {
                """<img src="data:image/jpeg;base64,$safeImgB64" alt="$safeTitle">"""
            } else {
                """<div class="ph">CARING</div>"""
            }
            val html = """
                <!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                <title>$safeTitle — CARING Card</title>
                <style>
                *{box-sizing:border-box}
                body{margin:0;min-height:100vh;display:grid;place-items:center;background:radial-gradient(circle at top,#1a1d28,#0d0e10);color:#fff;font-family:system-ui,-apple-system,sans-serif;padding:20px;perspective:1100px}
                .card{position:relative;width:100%;max-width:390px;background:linear-gradient(155deg,#1d212b,#0f1116);border:2px solid $accentHex;border-radius:26px;overflow:hidden;box-shadow:0 28px 70px rgba(0,0,0,.65);transform-style:preserve-3d;transition:transform .12s ease-out}
                .shine{position:absolute;inset:0;pointer-events:none;background:radial-gradient(circle at var(--mx,50%) var(--my,20%),rgba(255,255,255,.22),transparent 48%);mix-blend-mode:screen}
                img{width:100%;aspect-ratio:4/3;object-fit:cover;display:block}
                .ph{width:100%;aspect-ratio:4/3;display:grid;place-items:center;background:#161922;color:$accentHex;font-weight:900;letter-spacing:.2em}
                .b{padding:20px}.r{color:$accentHex;font-weight:800;font-size:12px;letter-spacing:.16em;text-transform:uppercase}
                h1{margin:6px 0 4px;font-size:25px;line-height:1.15}.m{color:#9ca3af;font-size:13px}
                .f{margin-top:16px;padding-top:12px;border-top:1px solid rgba(255,255,255,.1);font-size:11px;color:#9ca3af;display:flex;justify-content:space-between}
                </style></head>
                <body><div class="card" id="c"><div class="shine"></div>$imgTag<div class="b">
                <div class="r">$safeRarity</div><h1>$safeTitle</h1><div class="m">$safeMeta</div>
                <div class="f"><span>Spotted by $safeUser</span><span>$safeSerial</span></div></div></div>
                <script>
                const c=document.getElementById('c');
                function tilt(x,y){const r=c.getBoundingClientRect();const px=(x-r.left)/r.width;const py=(y-r.top)/r.height;
                c.style.setProperty('--mx',(px*100)+'%');c.style.setProperty('--my',(py*100)+'%');
                c.style.transform=`rotateY(${'$'}{((px-.5)*16).toFixed(2)}deg) rotateX(${'$'}{((.5-py)*14).toFixed(2)}deg)`;}
                document.addEventListener('pointermove',e=>tilt(e.clientX,e.clientY));
                document.addEventListener('pointerleave',()=>{c.style.transform='rotateY(0) rotateX(0)';});
                </script></body></html>
            """.trimIndent()
            val postersDir = File(context.cacheDir, "posters").apply { mkdirs() }
            val file = File(postersDir, "caring_card_${sighting.id}.html")
            file.writeText(html)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "CARING Card: $safeTitle")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(Intent.createChooser(intent, "Share Interactive Web Card"))
            }
        }
    }

    /** Generates deterministic 21x21 QR-like visual matrix encoding a driver tag. */
    fun buildDeterministicMatrix(seedText: String, size: Int = 21): Array<BooleanArray> {
        val digest = MessageDigest.getInstance("SHA-256").digest(seedText.toByteArray())
        val grid = Array(size) { BooleanArray(size) }
        fun drawFinder(ox: Int, oy: Int) {
            for (r in 0..6) for (c in 0..6) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val center = r in 2..4 && c in 2..4
                grid[oy + r][ox + c] = border || center
            }
        }
        drawFinder(0, 0)
        drawFinder(size - 7, 0)
        drawFinder(0, size - 7)
        var bit = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inFinder = (r < 8 && c < 8) || (r < 8 && c >= size - 8) || (r >= size - 8 && c < 8)
                if (inFinder) continue
                val byteIdx = (bit / 8) % digest.size
                val b = (digest[byteIdx].toInt() shr (bit % 8)) and 1
                grid[r][c] = b == 1
                bit++
            }
        }
        return grid
    }
}

private fun androidx.compose.ui.graphics.Color.toArgbCompat(): Int {
    return Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
}
