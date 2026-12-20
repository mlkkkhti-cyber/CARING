package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LeagueApex
import com.example.ui.theme.LeagueBronze
import com.example.ui.theme.LeagueDiamond
import com.example.ui.theme.LeagueGold
import com.example.ui.theme.LeagueObsidian
import com.example.ui.theme.LeaguePlatinum
import com.example.ui.theme.LeagueSilver
import com.example.ui.theme.LeagueTitanium
import com.example.ui.theme.RarityCommon
import com.example.ui.theme.RarityEpic
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.RarityMythic
import com.example.ui.theme.RarityRare
import com.example.ui.theme.RarityUltraRare
import com.example.ui.theme.RarityUncommon
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.catalog.CarCatalogEntry
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RarityTier(
    val label: String,
    val baseXp: Long,
    val baseCoins: Long,
    val color: Color,
    val sortWeight: Int,
    val segmentCount: Int,
    val estimatedValueUsd: Long
) {
    COMMON("Common", 50L, 15L, RarityCommon, 1, 1, 28_000L),
    UNCOMMON("Uncommon", 100L, 30L, RarityUncommon, 2, 2, 58_000L),
    RARE("Rare", 220L, 65L, RarityRare, 3, 3, 125_000L),
    EPIC("Epic", 450L, 125L, RarityEpic, 4, 5, 290_000L),
    LEGENDARY("Legendary", 850L, 250L, RarityLegendary, 5, 6, 650_000L),
    MYTHIC("Mythic", 1400L, 420L, RarityMythic, 6, 6, 1_850_000L),
    ULTRA_RARE("Ultra Rare", 2000L, 650L, RarityUltraRare, 7, 7, 3_600_000L);

    val isRareOrAbove: Boolean get() = sortWeight >= 3
    val isLegendaryOrAbove: Boolean get() = sortWeight >= 5

    companion object {
        fun fromLabel(raw: String?): RarityTier {
            return entries.firstOrNull { it.label.equals(raw?.trim(), ignoreCase = true) } ?: COMMON
        }
    }
}

enum class LeagueTier(
    val label: String,
    val minLevel: Long,
    val color: Color
) {
    BRONZE("Bronze", 1L, LeagueBronze),
    SILVER("Silver", 4L, LeagueSilver),
    GOLD("Gold", 8L, LeagueGold),
    PLATINUM("Platinum", 14L, LeaguePlatinum),
    DIAMOND("Diamond", 20L, LeagueDiamond),
    TITANIUM("Titanium", 32L, LeagueTitanium),
    OBSIDIAN("Obsidian", 50L, LeagueObsidian),
    APEX("Apex", 80L, LeagueApex);

    companion object {
        fun fromLevel(level: Long): LeagueTier {
            return entries.lastOrNull { level >= it.minLevel } ?: BRONZE
        }

        fun divisionLabel(level: Long): String {
            val tier = fromLevel(level)
            val tierIdx = entries.indexOf(tier)
            val next = entries.getOrNull(tierIdx + 1) ?: return "${tier.label} I"
            val span = (next.minLevel - tier.minLevel).coerceAtLeast(3L)
            val pos = (level - tier.minLevel).coerceAtLeast(0L)
            val div = when {
                pos * 3 >= span * 2 -> "I"
                pos * 3 >= span -> "II"
                else -> "III"
            }
            return "${tier.label} $div"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Spotter",
    val country: String = "",
    val city: String = "",
    val xp: Long = 0L,
    val coins: Long = 100L,
    val level: Long = 1L,
    val totalSpots: Long = 0L,
    val rareSpots: Long = 0L,
    val legendarySpots: Long = 0L,
    val favoriteVehicle: String = "",
    val activeTitle: String = "Street Spotter",
    val activeFrame: String = "carbon_std",
    val activeBackground: String = "obsidian",
    val activeCardSkin: String = "skin_carbon",
    val unlockedCosmetics: List<String> = listOf("carbon_std", "obsidian", "title_street", "skin_carbon", "holder_sleeve", "theme_obsidian_crimson"),
    val unlockedAchievements: List<String> = emptyList(),
    val followingUids: List<String> = emptyList(),
    val wishlistModels: List<String> = emptyList(),
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: String = "",
    val spotStreak: Long = 0L,
    val lastSpotDay: String = "",
    val streakFreezes: Long = 0L,
    val claimedBountyDay: String = "",
    val crewId: String = "",
    val crewTag: String = "",
    val lastSpotEpochMs: Long = 0L,
    val shareLocationDefault: Boolean = true,
    val publicGarage: Boolean = true,
    val flagCount: Long = 0L,
    val weeklyCaptureCount: Long = 0L,
    val weeklyCaptureWeekKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Spotter",
    val country: String = "",
    val city: String = "",
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalSpots: Long = 0L,
    val rareSpots: Long = 0L,
    val legendarySpots: Long = 0L,
    val activeTitle: String = "Street Spotter",
    val activeFrame: String = "carbon_std",
    val activeCardSkin: String = "skin_carbon",
    val crewTag: String = "",
    val favoriteVehicle: String = "",
    val publicGarage: Boolean = true,
    val followersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VehicleSighting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val generation: String = "",
    val yearEstimate: String = "",
    val trim: String = "",
    val rarity: String = "Common",
    val paintColor: String = "",
    val paintFinish: String = "",
    val craftedFoil: Boolean = false,
    val photoBase64: String = "",
    val studioPhotoBase64: String = "",
    val perceptualHash: String = "",
    val photoQualityScore: Long = 0L,
    val aiConfidenceModel: Long = 0L,
    val aiConfidenceGeneration: Long = 0L,
    val aiConfidenceVariant: Long = 0L,
    val visualEvidence: String = "",
    val researchSources: String = "",
    val userCorrected: Boolean = false,
    val locationCity: String = "",
    val locationCountry: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val favorite: Boolean = false,
    val imported: Boolean = false,
    val xpAwarded: Long = 0L,
    val coinsAwarded: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayModelTitle(): String {
        val rawModel = model.trim()
        if (rawModel.isBlank()) return "Unknown"
        val makeLower = manufacturer.trim().lowercase()
        val modelLower = rawModel.lowercase()
        val trimLower = trim.trim().lowercase()

        if (makeLower == "bmw") {
            val baseModel = rawModel
                .replace(Regex("\\s*\\((?:E30|E36|E46|E92|E39|E60(?:\\s*V10)?|F82|G82|F80|G80|F87|G87|F90|G90)\\)", RegexOption.IGNORE_CASE), "")
                .trim()
            if (baseModel.equals("M4", true) || baseModel.equals("M3", true) ||
                baseModel.equals("M2", true) || baseModel.equals("M5", true) ||
                baseModel.equals("M8", true) || baseModel.equals("X5 M", true) ||
                baseModel.equals("X6 M", true)
            ) {
                return when {
                    "csl" in trimLower -> "$baseModel CSL"
                    "gts" in trimLower -> "$baseModel GTS"
                    baseModel.equals("M3", true) && "touring" in trimLower -> "M3 Touring"
                    "competition" in trimLower -> "$baseModel Competition"
                    Regex("\\bcs\\b").containsMatchIn(trimLower) -> "$baseModel CS"
                    else -> baseModel
                }
            }
            if (Regex("^M4\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(rawModel)) {
                return "M4 Competition"
            }
            if (Regex("^M3\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(rawModel)) {
                return "M3 Competition"
            }
        }

        if (makeLower == "nissan" && modelLower.startsWith("skyline gt-r")) {
            return "Skyline GT-R"
        }
        if (makeLower == "honda" && modelLower.startsWith("nsx")) {
            return "NSX"
        }
        if (makeLower == "ford" && (modelLower == "gt (1st gen)" || modelLower == "gt (2nd gen)")) {
            return "GT"
        }
        if (makeLower == "toyota" && (modelLower == "supra (a80)" || modelLower == "gr supra")) {
            return "Supra"
        }
        if (makeLower == "porsche" && modelLower.startsWith("911 turbo (")) {
            return "911 Turbo"
        }

        if (makeLower.startsWith("mercedes")) {
            val isSpecialAmgOrHeritage = listOf(
                "amg", "63", "55", "53", "45", "65", "680", "maybach",
                "gtr", "sls", "slr", "190e", "300 sl", "300 sel", "500e", "black series", "one"
            ).any { it in modelLower }
            if (!isSpecialAmgOrHeritage) {
                return when {
                    Regex("^cls\\s*\\d{3}.*").matches(modelLower) -> "CLS-Class"
                    Regex("^cla\\s*\\d{3}.*").matches(modelLower) -> "CLA-Class"
                    Regex("^clk\\s*\\d{3}.*").matches(modelLower) -> "CLK-Class"
                    Regex("^cle\\s*\\d{3}.*").matches(modelLower) -> "CLE-Class"
                    Regex("^gla\\s*\\d{3}.*").matches(modelLower) -> "GLA-Class"
                    Regex("^glb\\s*\\d{3}.*").matches(modelLower) -> "GLB-Class"
                    Regex("^glc\\s*\\d{3}.*").matches(modelLower) -> "GLC-Class"
                    Regex("^gle\\s*\\d{3}.*").matches(modelLower) -> "GLE-Class"
                    Regex("^glk\\s*\\d{3}.*").matches(modelLower) -> "GLK-Class"
                    Regex("^gls\\s*\\d{3}.*").matches(modelLower) -> "GLS-Class"
                    Regex("^slk\\s*\\d{3}.*").matches(modelLower) -> "SLK / SLC-Class"
                    Regex("^slc\\s*\\d{3}.*").matches(modelLower) -> "SLK / SLC-Class"
                    Regex("^cl\\s*\\d{3}.*").matches(modelLower) -> "CL-Class"
                    Regex("^sl\\s*\\d{3}.*").matches(modelLower) -> "SL-Class"
                    Regex("^a\\s*\\d{3}.*").matches(modelLower) -> "A-Class"
                    Regex("^b\\s*\\d{3}.*").matches(modelLower) -> "B-Class"
                    Regex("^c\\s*\\d{3}.*").matches(modelLower) -> "C-Class"
                    Regex("^e\\s*\\d{3}.*").matches(modelLower) -> "E-Class"
                    Regex("^g\\s*\\d{3}.*").matches(modelLower) -> "G-Class"
                    Regex("^s\\s*\\d{3}.*").matches(modelLower) -> "S-Class"
                    else -> rawModel
                }
            }
        }
        return rawModel
    }
}

@Keep
@IgnoreExtraProperties
data class DiscoverPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorTitle: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val generation: String = "",
    val yearEstimate: String = "",
    val trim: String = "",
    val rarity: String = "Common",
    val paintColor: String = "",
    val photoBase64: String = "",
    val perceptualHash: String = "",
    val locationCity: String = "",
    val locationCountry: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val publicPost: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isDevelopedPost(): Boolean = perceptualHash.startsWith(DEVELOPED_HASH_PREFIX)

    companion object {
        const val DEVELOPED_HASH_PREFIX = "dev_"
        const val DEVELOPED_POST_ID_PREFIX = "dev_"
    }
}

@Keep
@IgnoreExtraProperties
data class Crew(
    @DocumentId val id: String = "",
    val crewId: String = "",
    val name: String = "",
    val tag: String = "",
    val ownerUid: String = "",
    val ownerUsername: String = "",
    val memberUids: List<String> = emptyList(),
    val weeklyValueUsd: Long = 0L,
    val weeklySpots: Long = 0L,
    val weekKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val text: String = "",
    val publicPost: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MissionState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val missionKey: String = "",
    val cadence: String = "Daily",
    val progress: Long = 0L,
    val target: Long = 1L,
    val completed: Boolean = false,
    val claimed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val aiSuggestedVehicle: String = "",
    val userCorrectedVehicle: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AntiCheatAppeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sightingSummary: String = "",
    val explanation: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- AI Recognition Pipeline Domain Models ---

enum class RecognitionStage(val stepNumber: Int, val label: String) {
    PREPROCESSING(1, "Image Quality & Scene Audit"),
    DETECTION(2, "Multi-Vehicle Detection & Subject Gate"),
    IDENTIFICATION(3, "Forensic Crop-Zoom, Trim & Calibration"),
    WEB_RESEARCH(4, "Internet-Connected Spec & Reference Check"),
    COMPLETE(5, "Final Verification Ready")
}

data class BoundingBoxNorm(
    val ymin: Int,
    val xmin: Int,
    val ymax: Int,
    val xmax: Int
)

data class AlternativeIdentification(
    val manufacturer: String,
    val model: String,
    val generation: String,
    val trim: String,
    val yearRange: String,
    val confidence: Int,
    val reason: String
)

data class GroundingSource(
    val title: String,
    val url: String
)

data class DetectedVehicleCandidate(
    val index: Int,
    val box: BoundingBoxNorm,
    val manufacturer: String,
    val model: String,
    val generation: String,
    val faceliftStatus: String,
    val yearRange: String,
    val trim: String,
    val specialEdition: String,
    val bodyConfig: String,
    val visibleModifications: String,
    val rarity: RarityTier,
    val paintColor: String = "",
    val paintFinish: String = "",
    val isRareOemPaint: Boolean = false,
    val manufacturerConfidence: Int,
    val modelConfidence: Int,
    val generationConfidence: Int,
    val variantConfidence: Int,
    val visualEvidence: List<String>,
    val uncertaintyNotes: String,
    val badgeMismatchWarning: String,
    val alternatives: List<AlternativeIdentification>,
    val disambiguationNote: String = "",
    val estimatedSpecs: String = "",
    val webVerificationSummary: String = "",
    val webSearchQueries: List<String> = emptyList(),
    val webSources: List<GroundingSource> = emptyList()
)

data class MultiVehicleAnalysis(
    val photoCondition: String,
    val isVehiclePresent: Boolean,
    val vehicles: List<DetectedVehicleCandidate>,
    val subjectCategory: String = "Automobile",
    val rejectionReason: String = ""
)

// --- Game Catalog Definitions (Missions, Achievements, Cosmetics) ---

data class MissionDefinition(
    val key: String,
    val title: String,
    val description: String,
    val cadence: String,
    val target: Long,
    val rewardXp: Long,
    val rewardCoins: Long
)

data class AchievementDefinition(
    val key: String,
    val title: String,
    val description: String,
    val rewardXp: Long,
    val rewardCoins: Long
)

data class CosmeticItem(
    val id: String,
    val name: String,
    val category: String, // "Frame", "Background", "Title", "CardSkin", "CardHolder", "AppTheme"
    val costCoins: Long,
    val description: String,
    val limitedEdition: Boolean = false
)

object GameCatalog {
    val missions = listOf(
        MissionDefinition("daily_spot_1", "Daily Reconnaissance", "Spot and verify 1 vehicle today", "Daily", 1, 120, 50),
        MissionDefinition("daily_high_res", "Sharp Lens", "Capture a sighting with 80%+ photo quality", "Daily", 1, 150, 65),
        MissionDefinition("weekly_german_trio", "Autobahn Patrol", "Spot 3 German performance vehicles this week", "Weekly", 3, 450, 180),
        MissionDefinition("weekly_rare_hunter", "Exotic Stalker", "Discover 2 Rare or higher vehicles this week", "Weekly", 2, 600, 250)
    )

    val achievements = listOf(
        AchievementDefinition("first_spot", "First Spot", "Log your very first verified sighting", 100, 50),
        AchievementDefinition("first_supercar", "First Supercar", "Spot an Epic, Legendary, Mythic, or Ultra Rare car", 300, 120),
        AchievementDefinition("amg_hunter", "AMG Hunter", "Spot a Mercedes-AMG vehicle", 250, 100),
        AchievementDefinition("bmw_collector", "BMW Collector", "Collect 3 BMW models in your garage", 300, 120),
        AchievementDefinition("ferrari_hunter", "Ferrari Hunter", "Discover a Ferrari in the wild", 450, 200),
        AchievementDefinition("lamborghini_hunter", "Lamborghini Hunter", "Discover a Lamborghini in the wild", 450, 200),
        AchievementDefinition("rare_car_hunter", "Rare Car Hunter", "Collect 5 Rare or higher sightings", 500, 220),
        AchievementDefinition("legendary_collector", "Legendary Collector", "Collect 3 Legendary or higher sightings", 900, 400),
        AchievementDefinition("century_spotter", "100 Cars Spotted", "Reach 100 approved sightings", 2000, 1000)
    )

    val cosmetics = listOf(
        // Avatar Frames (6)
        CosmeticItem("carbon_std", "Carbon Standard", "Frame", 0, "Matte carbon avatar trim"),
        CosmeticItem("crimson_gt", "Crimson GT Rim", "Frame", 150, "Racing red anodized ring"),
        CosmeticItem("titanium_apex", "Titanium Apex", "Frame", 350, "Brushed forged titanium bevel"),
        CosmeticItem("cyan_circuit", "Circuit Telemetry", "Frame", 450, "Electric pit-wall cyan ring"),
        CosmeticItem("emerald_paddock", "British Paddock", "Frame", 550, "Racing green & brushed alloy trim"),
        CosmeticItem("gold_lemans", "Le Mans Gold", "Frame", 750, "Limited endurance podium crest", limitedEdition = true),

        // Profile Banners (5)
        CosmeticItem("obsidian", "Obsidian Pit", "Background", 0, "Deep matte obsidian backdrop"),
        CosmeticItem("carbon_weave", "Carbon Weave", "Background", 200, "Woven twill motorsport banner"),
        CosmeticItem("monaco_harbor", "Monaco Harbor", "Background", 320, "Midnight sapphire Riviera grid glow"),
        CosmeticItem("track_red", "Redline Telemetry", "Background", 400, "Crimson apex light trail", limitedEdition = true),
        CosmeticItem("emerald_chicane", "Emerald Chicane", "Background", 480, "Grand Prix emerald & brushed alloy wash"),

        // Titles (6)
        CosmeticItem("title_street", "Street Spotter", "Title", 0, "Starter spotter rank"),
        CosmeticItem("title_night", "Night Stalker", "Title", 180, "Late-night boulevard & tunnel hunter"),
        CosmeticItem("title_apex", "Apex Hunter", "Title", 250, "Precision track & exotic hunter"),
        CosmeticItem("title_archivist", "Chassis Archivist", "Title", 500, "Master of generations & codes"),
        CosmeticItem("title_paddock", "Paddock Marshal", "Title", 700, "Trusted curator of rare sightings"),
        CosmeticItem("title_mythic", "Mythic Collector", "Title", 1000, "Reserved for ultra-rare hunters", limitedEdition = true),

        // Collectible Card Skins (6)
        CosmeticItem("skin_carbon", "Carbon Standard", "CardSkin", 0, "Machined dark carbon card border"),
        CosmeticItem("skin_crimson", "Crimson GT Foil", "CardSkin", 300, "Anodized racing crimson border & sheen"),
        CosmeticItem("skin_prism", "Prism Holo", "CardSkin", 350, "Refractive prism holographic card trim"),
        CosmeticItem("skin_midnight", "Midnight Blue Foil", "CardSkin", 450, "Deep sapphire anodized foil edge"),
        CosmeticItem("skin_emerald", "Monza Emerald Foil", "CardSkin", 500, "Metallic racing emerald holographic trim"),
        CosmeticItem("skin_gold", "Le Mans Gold Foil", "CardSkin", 600, "Limited podium gold holographic card", limitedEdition = true),

        // Card Holders / Protective Casings (6)
        CosmeticItem("holder_sleeve", "Track Sleeve", "CardHolder", 0, "Crisp clear archival penny sleeve"),
        CosmeticItem("holder_magnetic", "One-Touch Mag Case", "CardHolder", 220, "Frosted acrylic casing with gold magnetic clasp"),
        CosmeticItem("holder_graded_slab", "Graded Telemetry Slab", "CardHolder", 380, "Encapsulated GEM 10 header slab with sealed vault rails"),
        CosmeticItem("holder_crimson_toploader", "Paddock Crimson Loader", "CardHolder", 420, "Anodized crimson bezel with corner hex screws"),
        CosmeticItem("holder_forged_carbon", "Forged Carbon Vault", "CardHolder", 580, "Beveled carbon-fiber collector armor"),
        CosmeticItem("holder_24k_showcase", "24K Concours Display", "CardHolder", 850, "Museum-grade champagne gold showcase enclosure", limitedEdition = true),

        // App Interface Themes (5)
        CosmeticItem("theme_obsidian_crimson", "Obsidian Crimson", "AppTheme", 0, "Signature carbon black & racing crimson UI"),
        CosmeticItem("theme_monaco_midnight", "Monaco Midnight", "AppTheme", 250, "Deep Riviera navy & telemetry cyan palette"),
        CosmeticItem("theme_british_racing", "British Racing", "AppTheme", 300, "Heritage motorsport green & champagne brass"),
        CosmeticItem("theme_papaya_track", "Papaya Track", "AppTheme", 350, "Carbon slate & McLaren-inspired papaya orange"),
        CosmeticItem("theme_frost_titanium", "Frost Titanium", "AppTheme", 450, "Glacial silver & ice-cobalt alloy theme", limitedEdition = true)
    )

    fun calculateLevel(xp: Long): Long {
        if (xp <= 0L) return 1L
        return (1L + kotlin.math.sqrt(xp.toDouble() / 120.0).toLong()).coerceIn(1L, 200L)
    }

    fun xpForLevel(level: Long): Long {
        val l = (level - 1L).coerceAtLeast(0L)
        return l * l * 120L
    }

    fun estimateGarageValueUsd(garage: List<VehicleSighting>): Long {
        return garage.sumOf { sighting ->
            val rarity = RarityTier.fromLabel(sighting.rarity)
            val base = rarity.estimatedValueUsd
            if (sighting.imported) base / 2L else base
        }
    }

    fun formatCompactUsd(amount: Long): String {
        return when {
            amount >= 1_000_000_000L -> "$${amount / 1_000_000_000L}B"
            amount >= 1_000_000L -> {
                val m = amount / 100_000L
                if (m % 10L == 0L || amount >= 10_000_000L) "$${amount / 1_000_000L}M"
                else "$${m / 10}.${m % 10}M"
            }
            amount >= 1_000L -> "$${amount / 1_000L}K"
            else -> "$$amount"
        }
    }

    const val SUPPORT_EMAIL = "mlkkkhti@gmail.com"
    const val WEEKLY_CAPTURE_LIMIT = 250L
    const val DEVELOP_CAR_COST_COINS = 100L
    const val MAX_GRAIL_WISHLIST = 5
    const val MAX_STREAK_FREEZES = 3L
    const val MAX_CREW_MEMBERS = 10
    const val STREAK_FREEZE_COST_COINS = 200L
    const val CRAFT_COMMON_COINS = 120L
    const val CRAFT_UNCOMMON_COINS = 250L
    const val GRAIL_BONUS_XP = 150L
    const val GRAIL_BONUS_COINS = 75L
    const val RARE_PAINT_BONUS_XP = 25L

    data class EstimatedCatchReward(
        val xp: Long,
        val coins: Long
    )

    fun salvageCoinsFor(rarity: RarityTier): Long = when (rarity) {
        RarityTier.COMMON -> CRAFT_COMMON_COINS
        RarityTier.UNCOMMON -> CRAFT_UNCOMMON_COINS
        RarityTier.RARE -> 380L
        RarityTier.EPIC -> 550L
        RarityTier.LEGENDARY -> 750L
        RarityTier.MYTHIC -> 950L
        RarityTier.ULTRA_RARE -> 1200L
    }

    fun effectiveMissionState(
        mission: MissionState,
        nowMs: Long = System.currentTimeMillis()
    ): MissionState {
        val updatedMs = mission.updatedAt?.toDate()?.time ?: return mission
        val stale = when {
            mission.cadence.equals("Daily", ignoreCase = true) ->
                currentUtcDayKey(updatedMs) != currentUtcDayKey(nowMs)
            mission.cadence.equals("Weekly", ignoreCase = true) ->
                currentMondayWeekKey(updatedMs) != currentMondayWeekKey(nowMs)
            else -> false
        }
        return if (stale) {
            mission.copy(progress = 0L, completed = false, claimed = false)
        } else {
            mission
        }
    }

    fun estimateCatchRewards(
        rarity: RarityTier,
        photoQualityScore: Int,
        isNewMakeOrModel: Boolean,
        isBountyHit: Boolean = false,
        isGrailHit: Boolean = false,
        isRarePaint: Boolean = false,
        streakMultiplier: Double = 1.0,
        flagged: Boolean = false
    ): EstimatedCatchReward {
        if (flagged) return EstimatedCatchReward(0L, 0L)
        val qualityBonus = if (photoQualityScore >= 85) 35L else 0L
        val uniquenessBonus = if (isNewMakeOrModel) 60L else 0L
        val grailXpBonus = if (isGrailHit) GRAIL_BONUS_XP else 0L
        val grailCoinBonus = if (isGrailHit) GRAIL_BONUS_COINS else 0L
        val rarePaintBonus = if (isRarePaint) RARE_PAINT_BONUS_XP else 0L
        val baseRarityXp = if (isBountyHit) rarity.baseXp * 3L else rarity.baseXp
        val preMultXp = baseRarityXp + qualityBonus + uniquenessBonus + grailXpBonus + rarePaintBonus
        val xpAwarded = kotlin.math.round(preMultXp * streakMultiplier).toLong().coerceAtMost(5500L)
        val baseRarityCoins = if (isBountyHit) rarity.baseCoins * 2L else rarity.baseCoins
        val coinsAwarded = (baseRarityCoins + (qualityBonus / 3L) + (uniquenessBonus / 3L) + grailCoinBonus).coerceAtMost(1400L)
        return EstimatedCatchReward(xp = xpAwarded, coins = coinsAwarded)
    }

    data class StreakTransition(
        val newStreak: Long,
        val freezeConsumed: Boolean,
        val remainingFreezes: Long
    )

    data class ValueHistoryPoint(
        val dayLabel: String,
        val cumulativeUsd: Long
    )

    fun canonicalVehicleKey(manufacturer: String, model: String): String {
        return "${manufacturer.trim().lowercase()}|${model.trim().lowercase()}"
    }

    fun isRareOemPaintSpec(paintColor: String, paintFinish: String): Boolean {
        val combined = "$paintColor $paintFinish".trim().lowercase()
        if (combined.isBlank()) return false
        return listOf(
            "pts", "paint to sample", "matte", "satin", "carbon", "frozen", "magno",
            "chalk", "crayon", "miami", "ruby star", "verde", "viola", "acid",
            "signal", "british racing", "riviera", "gulf", "iridescent", "chameleon",
            "pearl", "titanium", "bronze", "exposed"
        ).any { it in combined }
    }

    fun nextRarityUpgrade(current: RarityTier): RarityTier? {
        return when (current) {
            RarityTier.COMMON -> RarityTier.UNCOMMON
            RarityTier.UNCOMMON -> RarityTier.RARE
            RarityTier.RARE -> RarityTier.EPIC
            else -> null
        }
    }

    fun currentUtcDayKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US).apply {
            timeInMillis = nowMs
        }
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    private fun parseUtcDayEpochDays(dayKey: String): Long? {
        val parts = dayKey.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US).apply {
            clear()
            set(y, m - 1, d, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / (24L * 60L * 60L * 1000L)
    }

    fun utcDayDelta(previousDayKey: String, currentDayKey: String): Long? {
        val prev = parseUtcDayEpochDays(previousDayKey) ?: return null
        val curr = parseUtcDayEpochDays(currentDayKey) ?: return null
        return curr - prev
    }

    fun dailyBountyEntry(dayKey: String = currentUtcDayKey()): CarCatalogEntry {
        val pool = AutomotiveCatalog.entries.filter {
            it.rarity == RarityTier.UNCOMMON || it.rarity == RarityTier.RARE || it.rarity == RarityTier.EPIC
        }.ifEmpty { AutomotiveCatalog.entries }
        var hash = 17
        for (ch in dayKey) {
            hash = 31 * hash + ch.code
        }
        val idx = kotlin.math.abs(hash) % pool.size
        return pool[idx]
    }

    fun matchesBounty(
        bounty: CarCatalogEntry,
        manufacturer: String,
        model: String,
        trim: String = ""
    ): Boolean {
        if (!bounty.manufacturer.equals(manufacturer.trim(), ignoreCase = true)) return false
        val m = model.trim()
        val t = trim.trim()
        return m.equals(bounty.model, ignoreCase = true) ||
            m.contains(bounty.model, ignoreCase = true) ||
            bounty.model.contains(m, ignoreCase = true) ||
            (t.isNotBlank() && bounty.trims.any { it.equals(t, true) })
    }

    fun computeNextSpotStreak(
        previousStreak: Long,
        previousSpotDay: String,
        currentDayKey: String,
        availableFreezes: Long
    ): StreakTransition {
        val safePrevStreak = previousStreak.coerceAtLeast(0L)
        val safeFreezes = availableFreezes.coerceIn(0L, MAX_STREAK_FREEZES)
        if (previousSpotDay.isBlank()) {
            return StreakTransition(newStreak = 1L, freezeConsumed = false, remainingFreezes = safeFreezes)
        }
        val delta = utcDayDelta(previousSpotDay, currentDayKey)
        return when {
            delta == null || delta <= 0L -> StreakTransition(
                newStreak = safePrevStreak.coerceAtLeast(1L),
                freezeConsumed = false,
                remainingFreezes = safeFreezes
            )
            delta == 1L -> StreakTransition(
                newStreak = safePrevStreak + 1L,
                freezeConsumed = false,
                remainingFreezes = safeFreezes
            )
            delta == 2L && safeFreezes > 0L -> StreakTransition(
                newStreak = safePrevStreak + 1L,
                freezeConsumed = true,
                remainingFreezes = safeFreezes - 1L
            )
            else -> StreakTransition(
                newStreak = 1L,
                freezeConsumed = false,
                remainingFreezes = safeFreezes
            )
        }
    }

    fun streakXpMultiplier(streak: Long): Double {
        return when {
            streak >= 14L -> 1.50
            streak >= 7L -> 1.25
            streak >= 3L -> 1.15
            else -> 1.0
        }
    }

    fun buildValueHistorySeries(
        garage: List<VehicleSighting>,
        windowDays: Int,
        nowMs: Long = System.currentTimeMillis()
    ): List<ValueHistoryPoint> {
        val days = windowDays.coerceIn(2, 60)
        val dayMs = 24L * 60L * 60L * 1000L
        val utc = java.util.TimeZone.getTimeZone("UTC")
        val cal = java.util.Calendar.getInstance(utc, java.util.Locale.US).apply {
            timeInMillis = nowMs
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }
        val endMs = cal.timeInMillis
        val datedSightings = garage.map { sighting ->
            val tsMs = sighting.createdAt?.toDate()?.time ?: nowMs
            val rarity = RarityTier.fromLabel(sighting.rarity)
            val usd = if (sighting.imported) rarity.estimatedValueUsd / 2L else rarity.estimatedValueUsd
            tsMs to usd
        }

        val labelFmt = java.text.SimpleDateFormat("M/d", java.util.Locale.US).apply { timeZone = utc }
        return (days - 1 downTo 0).map { offset ->
            val bucketEnd = endMs - (offset.toLong() * dayMs)
            val cumulative = datedSightings.filter { it.first <= bucketEnd }.sumOf { it.second }
            ValueHistoryPoint(
                dayLabel = labelFmt.format(java.util.Date(bucketEnd)),
                cumulativeUsd = cumulative
            )
        }
    }

    fun currentMondayWeekKey(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): String {
        val cal = java.util.Calendar.getInstance(timeZone, java.util.Locale.US).apply {
            firstDayOfWeek = java.util.Calendar.MONDAY
            timeInMillis = nowMs
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            val dow = get(java.util.Calendar.DAY_OF_WEEK)
            val daysFromMonday = (dow - java.util.Calendar.MONDAY + 7) % 7
            add(java.util.Calendar.DAY_OF_MONTH, -daysFromMonday)
        }
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun nextMondayResetEpochMs(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): Long {
        val cal = java.util.Calendar.getInstance(timeZone, java.util.Locale.US).apply {
            firstDayOfWeek = java.util.Calendar.MONDAY
            timeInMillis = nowMs
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
            val dow = get(java.util.Calendar.DAY_OF_WEEK)
            val daysFromMonday = (dow - java.util.Calendar.MONDAY + 7) % 7
            add(java.util.Calendar.DAY_OF_MONTH, 7 - daysFromMonday)
        }
        return cal.timeInMillis
    }

    fun formatWeeklyResetCountdown(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): String {
        val remainingMs = (nextMondayResetEpochMs(nowMs, timeZone) - nowMs).coerceAtLeast(0L)
        val totalHours = remainingMs / (1000L * 60L * 60L)
        val days = totalHours / 24L
        val hours = totalHours % 24L
        val mins = (remainingMs / (1000L * 60L)) % 60L
        return when {
            days > 0L -> "${days}D ${hours}H"
            hours > 0L -> "${hours}H ${mins}M"
            else -> "${mins}M"
        }
    }

    fun effectiveWeeklyCaptureCount(
        user: PrivateUser?,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()
    ): Long {
        if (user == null) return 0L
        val activeWeekKey = currentMondayWeekKey(nowMs, timeZone)
        return if (user.weeklyCaptureWeekKey == activeWeekKey) {
            user.weeklyCaptureCount.coerceIn(0L, WEEKLY_CAPTURE_LIMIT)
        } else {
            0L
        }
    }

    fun formatSpacedNumber(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val sb = StringBuilder()
        var count = 0
        for (i in raw.length - 1 downTo 0) {
            sb.append(raw[i])
            count++
            if (count % 3 == 0 && i != 0 && raw[i - 1] != '-') {
                sb.append(' ')
            }
        }
        return sb.reverse().toString()
    }
}

