package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Machined Carbon & Obsidian Palette (Baseline / Default constants)
val ObsidianBlack = Color(0xFF0D0E10)
val CarbonSurface = Color(0xFF121417)
val CarbonElevated = Color(0xFF171A1F)
val CarbonCard = Color(0xFF1A1D23)
val CarbonInnerTile = Color(0xFF0F1114)
val GraphiteBorder = Color(0xFF272B33)
val GraphiteSpecHighlight = Color(0xFF363B45)
val CarbonDotColor = Color(0xFF1A1D24)

// CARING Special Touch Accents (Crimson Telemetry + Titanium Monochrome)
val CrimsonRed = Color(0xFFE11D48)
val CrimsonRedBright = Color(0xFFFF3358)
val CrimsonRedDark = Color(0xFF881337)
val TitaniumSilver = Color(0xFFC9CDD6)
val TitaniumMuted = Color(0xFF7D8492)
val PureWhite = Color(0xFFF3F4F6)
val PureWhiteBright = Color(0xFFFFFFFF)

// Rarity Tier Palette (7-Segment Collectible Framing)
val RarityCommon = Color(0xFF8B929E)
val RarityUncommon = Color(0xFF38BDF8)
val RarityRare = Color(0xFF22C55E)
val RarityEpic = Color(0xFFA855F7)
val RarityLegendary = Color(0xFFF59E0B)
val RarityMythic = Color(0xFFFB7185)
val RarityUltraRare = Color(0xFFE11D48)

// League Tiers
val LeagueBronze = Color(0xFFCD7F32)
val LeagueSilver = Color(0xFFC0C7D4)
val LeagueGold = Color(0xFFF59E0B)
val LeaguePlatinum = Color(0xFF38BDF8)
val LeagueDiamond = Color(0xFF60A5FA)
val LeagueTitanium = Color(0xFFA78BFA)
val LeagueObsidian = Color(0xFF94A3B8)
val LeagueApex = Color(0xFFE11D48)

// Semantic Status
val EmeraldSuccess = Color(0xFF22C55E)
val AmberWarning = Color(0xFFF59E0B)
val CoralError = Color(0xFFEF4444)
val CyanTelemetry = Color(0xFF00E5FF)

/**
 * Curated Motorsport App Theme definitions selectable via the Theme Chooser.
 */
enum class CaringAppTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val costCoins: Long,
    val limitedEdition: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val innerTile: Color,
    val dotColor: Color,
    val border: Color,
    val borderHighlight: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDark: Color,
    val secondaryAccent: Color
) {
    OBSIDIAN_CRIMSON(
        id = "theme_obsidian_crimson",
        displayName = "Obsidian Crimson",
        subtitle = "Signature matte carbon with racing crimson telemetry",
        costCoins = 0L,
        limitedEdition = false,
        background = Color(0xFF0D0E10),
        surface = Color(0xFF121417),
        surfaceElevated = Color(0xFF171A1F),
        surfaceCard = Color(0xFF1A1D23),
        innerTile = Color(0xFF0F1114),
        dotColor = Color(0xFF1A1D24),
        border = Color(0xFF272B33),
        borderHighlight = Color(0xFF363B45),
        accent = Color(0xFFE11D48),
        accentBright = Color(0xFFFF3358),
        accentDark = Color(0xFF881337),
        secondaryAccent = Color(0xFF00E5FF)
    ),
    MONACO_MIDNIGHT(
        id = "theme_monaco_midnight",
        displayName = "Monaco Midnight",
        subtitle = "Deep harbor navy carbon with sapphire & electric cyan telemetry",
        costCoins = 250L,
        limitedEdition = false,
        background = Color(0xFF070B14),
        surface = Color(0xFF0C1220),
        surfaceElevated = Color(0xFF111A2C),
        surfaceCard = Color(0xFF152036),
        innerTile = Color(0xFF0A0F1B),
        dotColor = Color(0xFF17233B),
        border = Color(0xFF20304F),
        borderHighlight = Color(0xFF324A75),
        accent = Color(0xFF00B4FF),
        accentBright = Color(0xFF40D1FF),
        accentDark = Color(0xFF0C4A6E),
        secondaryAccent = Color(0xFF38BDF8)
    ),
    BRITISH_RACING(
        id = "theme_british_racing",
        displayName = "British Racing Green",
        subtitle = "Heritage paddock emerald weave with champagne gold highlights",
        costCoins = 300L,
        limitedEdition = false,
        background = Color(0xFF07100C),
        surface = Color(0xFF0C1712),
        surfaceElevated = Color(0xFF112119),
        surfaceCard = Color(0xFF15291F),
        innerTile = Color(0xFF09130E),
        dotColor = Color(0xFF162C22),
        border = Color(0xFF213F31),
        borderHighlight = Color(0xFF335F4A),
        accent = Color(0xFF10B981),
        accentBright = Color(0xFF34D399),
        accentDark = Color(0xFF065F46),
        secondaryAccent = Color(0xFFF59E0B)
    ),
    PAPAYA_TRACK(
        id = "theme_papaya_track",
        displayName = "Papaya Track",
        subtitle = "Stealth asphalt slate with glowing apex papaya telemetry",
        costCoins = 350L,
        limitedEdition = false,
        background = Color(0xFF100C09),
        surface = Color(0xFF17120E),
        surfaceElevated = Color(0xFF1F1813),
        surfaceCard = Color(0xFF251D17),
        innerTile = Color(0xFF130E0B),
        dotColor = Color(0xFF261D17),
        border = Color(0xFF3A2B21),
        borderHighlight = Color(0xFF523C2E),
        accent = Color(0xFFFF6B00),
        accentBright = Color(0xFFFF8C33),
        accentDark = Color(0xFF9A3412),
        secondaryAccent = Color(0xFFFACC15)
    ),
    FROST_TITANIUM(
        id = "theme_frost_titanium",
        displayName = "Frost Titanium",
        subtitle = "Forged gunmetal platinum with glacial chrome & violet sheen",
        costCoins = 450L,
        limitedEdition = true,
        background = Color(0xFF0B0D12),
        surface = Color(0xFF12151D),
        surfaceElevated = Color(0xFF191D28),
        surfaceCard = Color(0xFF1F2432),
        innerTile = Color(0xFF0E1118),
        dotColor = Color(0xFF202535),
        border = Color(0xFF30374C),
        borderHighlight = Color(0xFF4B5575),
        accent = Color(0xFF7DD3FC),
        accentBright = Color(0xFFBAE6FD),
        accentDark = Color(0xFF0369A1),
        secondaryAccent = Color(0xFFA78BFA)
    );

    companion object {
        fun fromId(raw: String?): CaringAppTheme {
            return entries.firstOrNull { it.id == raw?.trim() } ?: OBSIDIAN_CRIMSON
        }
    }
}
