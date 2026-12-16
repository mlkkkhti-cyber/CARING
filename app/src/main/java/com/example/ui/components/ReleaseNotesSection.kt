package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver

data class AppReleaseEntry(
    val versionName: String,
    val versionCode: Int,
    val title: String,
    val changes: List<String>
)

private val appReleaseEntries = listOf(
    AppReleaseEntry(
        versionName = "1.15",
        versionCode = 16,
        title = "Guest & Phone Authentication, Instant Play & Lite Edition",
        changes = listOf(
            "Added Play as Guest (anonymous authentication) allowing users to jump directly into vehicle spotting, camera captures, and garage collection instantly without signing in upfront.",
            "Added Phone Number authentication with international SMS verification code delivery.",
            "Published CARING v1.15 Full and Lite editions (debug & official release APKs), purged legacy builds, and consolidated all release details into project README."
        )
    ),
    AppReleaseEntry(
        versionName = "1.14",
        versionCode = 15,
        title = "Roboflow Car AI, Startup Position & CARING Lite Edition",
        changes = listOf(
            "Integrated the Roboflow Universe Car Make & Model Recognition API (strict 80% confidence threshold, 800px / 80% JPEG upload, 'Couldn't identify car — try a clearer angle' prompt, and Searchable Manual Car Picker fallback).",
            "Updated launch flow to request Camera & Position permissions right at startup and automatically apply your resolved city, country, and GPS coordinates to new profiles and captures.",
            "Launched CARING Lite (v1.14-lite): strips heavy offline ML Kit TFLite binaries, enables R8 code & resource shrinking, defaults Low-End performance optimizations ON, and reduces release APK size dramatically."
        )
    ),
    AppReleaseEntry(
        versionName = "1.13",
        versionCode = 14,
        title = "Mission Reset Fixes, Direct Contact Email & In-App APK Export",
        changes = listOf(
            "Fixed daily and weekly missions getting permanently stuck once completed: missions now auto-reset on UTC midnight and weekly Monday rollovers, claim buttons validate active periods cleanly, duplicate salvage rewards scale properly by rarity (120-1200 C), single-member crew leaving handles edge cases safely, live AI scan overlays can be cancelled, and Catch XP/Coin previews include Bounty, Grail, and Rare Paint bonuses.",
            "Added direct Contact Us & Support inside Profile -> Account (and the Community drawer) addressed directly to mlkkkhti@gmail.com with topic categories and one-tap copy.",
            "Added Save APK to Device and Share APK directly inside Profile -> System -> IN-APP UPDATES alongside upgraded GitHub Release & release/versions.json downloading and ABI-trimmed APKs under 50 MB for reliable GitHub availability."
        )
    ),
    AppReleaseEntry(
        versionName = "1.12",
        versionCode = 13,
        title = "In-App GitHub APK Downloader, Progress Bar & Installer",
        changes = listOf(
            "Upgraded Profile -> System -> IN-APP UPDATES with a complete in-app flow: tap SEARCH FOR UPDATES, see available updates with a DOWNLOAD button, watch a live progress bar (MB & %) as the APK streams from GitHub directly inside CARING, then tap INSTALL.",
            "Added OkHttp redirect-safe APK streaming with ZIP/APK integrity verification, cancel support, FileProvider update cache paths, and Android Unknown-Apps permission prompting without ever leaving CARING for a browser."
        )
    ),
    AppReleaseEntry(
        versionName = "1.11",
        versionCode = 12,
        title = "ML Kit, 3-Frame Burst, Multi-Crop Badge AI & Camera Zoom/Focus",
        changes = listOf(
            "Added 4 new selectable AI car detection pipelines in Profile -> System: #1 ML Kit On-Device Box + Gemini Crop, #3 3-Frame Burst Consensus, #4 4-Zone Badge/Grille/Wheel Multi-Crop Ensemble, and #6 Dedicated Auto Vision REST API (via CAR_VISION_API_URL & CAR_VISION_API_KEY Secrets with automatic Gemini fallback).",
            "Upgraded the live Spotter Camera with smooth multi-touch pinch-to-zoom, fluid linear zoom slider, quick optical zoom preset pills, and continuous Auto-Focus paired with manual tap-to-focus & animated target lock reticle."
        )
    ),
    AppReleaseEntry(
        versionName = "1.10",
        versionCode = 11,
        title = "Resilient Car Detection, Cohesive Machined Icons & Reliability Fixes",
        changes = listOf(
            "Fixed car detection failures where the fast Scout stage could abort dark, night, or tight-crop captures prematurely: uncertain Scout frames now escalate cleanly to full-scene multi-stage identification, and malformed or truncated AI JSON triggers automatic model fallback instead of crashing.",
            "Offloaded gallery and CameraX image decoding, EXIF orientation handling (including mirror/flip orientations), and perceptual dHash/quality processing off the main UI thread with automatic temp file cleanup and tighter bitmap memory recycling.",
            "Unified icons across the entire app using cohesive outlined/filled Motorsport icon families, consistent 44dp toolbar bevels, framed 38dp badge tiles in Shop/Notifications/Messages/Events, >= 48dp accessible touch targets, and dynamic unread notification badges.",
            "Fixed Ghost Car live web research results bleeding across different uncollected Cardex entries and enforced automatic flash reset when switching to the front selfie camera."
        )
    ),
    AppReleaseEntry(
        versionName = "1.9",
        versionCode = 10,
        title = "Studio Personalization, Theme & Card Holder Choosers, Categorized Hub",
        changes = listOf(
            "Polished UI motion & tactile feedback with spring-press buttons, smooth tab/screen transitions, and unified machined accent styling across every screen.",
            "Added Live App Theme Chooser with 5 selectable motorsport palettes (Obsidian Crimson, Monaco Midnight, British Racing Green, Papaya Track, Frost Titanium) persisted locally and unlockable in the Paddock Shop.",
            "Added Card Holder Chooser with 6 collector casings (Track Sleeve, One-Touch Mag Case, Graded Telemetry Slab, Paddock Crimson Loader, Forged Carbon Vault, 24K Concours Display) rendered around cards in Garage, Cardex, Showcase, Catch Reveal, and Card Viewer.",
            "Expanded the Paddock Shop to 34 personalization items across Frames, Banners, Titles, Card Skins, Card Holders, and App Themes with category filter pills.",
            "Reorganized screens by category across Profile (Overview, Customize, Shop, Progress, System, Account), Garage filter pills, Cardex (Sets, Makes, Wishlist, All), and Events (Daily & Bounty, Weekly Ops, Quota & Bonus).",
            "Kept update checks, full release notes inspection, and release URL copying strictly inside CARING with zero redirects to external browsers or apps."
        )
    ),
    AppReleaseEntry(
        versionName = "1.8",
        versionCode = 9,
        title = "One-Tap Automatic Update Check & Latest APK Download",
        changes = listOf(
            "Replaced the manual repository form in Profile Settings with a streamlined one-tap 'Check for Updates' button.",
            "Automatically compares the latest GitHub Release (or builds/versions.json) against your installed build and launches the latest APK download immediately whenever a newer version is found."
        )
    ),
    AppReleaseEntry(
        versionName = "1.7",
        versionCode = 8,
        title = "Auto-Scan Capture, Dual-Stage Crop AI & GitHub Direct Updates",
        changes = listOf(
            "Camera captures now trigger AI identification automatically with a full-screen scanning beam directly over your captured photo before launching straight into the Catch UI.",
            "Introduced the Dual-Stage Crop + Gemini 3.8 Flash detector pipeline (fast Scout localization -> high-resolution padded crop + scene context specialist), plus selectable Single-Pass Gemini 4 Hydrogen and Turbo Gemini 3.5 Flash-Lite modes in Settings.",
            "Added GitHub Direct Updates in Profile Settings to check your configured repository's GitHub Releases or builds/versions.json and download new APK updates directly."
        )
    ),
    AppReleaseEntry(
        versionName = "1.6",
        versionCode = 7,
        title = "Paint Variants, Card Skins, Poster Export, Crafting, Map & Crew Wars",
        changes = listOf(
            "Added OEM Paint & Color Variant detection (+25 XP for rare PTS/Matte/Carbon finishes), filterable in Garage and editable before saving.",
            "Added Holographic Card Skins in the Paddock Shop, Shareable 1080x1920 Story Poster PNG export, and an interactive Garage \$ Value 7D/30D growth chart.",
            "Added Grail Car Wishlist (up to 5 pinned targets with +150 XP / +75 C catch bonus), Daily Global Bounty targets (3x XP / 2x Coins), and Spotter Streaks with Streak Freezes.",
            "Added Duplicate Card Crafting (merge 3+ copies into +1 rarity Foil or salvage for Coins), an interactive Spotter Territory Map in Rivals, and 10-member Crew Wars."
        )
    ),
    AppReleaseEntry(
        versionName = "1.5",
        versionCode = 6,
        title = "Unified Shutter, Scan Reveal Flow & Consolidated Cardex",
        changes = listOf(
            "Unified the center dock Apex button as both the Spotter navigation trigger and live camera shutter, removing the extra in-viewfinder shutter button.",
            "Added a live photo scan effect during AI detection and tuned timeouts and framing stages for noticeably faster recognition.",
            "Redesigned the post-scan flow with a multi-step rarity reveal, flippable discovery and XP card, collectible preview card, and slide-up Edit & Telemetry sheet.",
            "Consolidated year and generation duplicates across makes into single Cardex entries with exact variant matching, realistic rarity calibration (such as M4 Competition as Rare), superbike catching, and streamlined Events with the 250/week capture quota."
        )
    ),
    AppReleaseEntry(
        versionName = "1.4",
        versionCode = 5,
        title = "Collectible Card Viewer, AI Studio Develop, Weekly Cap & Low-End Mode",
        changes = listOf(
            "Added full-screen collectible Car Card Viewer with rarity aura glow, serial badge, 7-segment rarity bar, CAUGHT telemetry, interactive 3D card flip (Hero Art <-> Your Shot), and quick Trash / Specs / Favorite / CTA controls.",
            "Added 'DEVELOP THIS' AI Studio Portrait upgrade: spend 100 Coins to transform your real car photo into a studio dark-cyclorama portrait powered by Firebase AI Logic.",
            "Enforced a 250-capture weekly quota on live Camera sightings that resets automatically every Monday at 00:00, with live quota & countdown telemetry on Garage, Spotter Camera, and Settings.",
            "Added smooth spring & fade transitions across navigation and cards, plus a Low-End Device Mode toggle in Profile Settings that reduces overdraw, shadows, decode resolution, and disables heavy animations."
        )
    ),
    AppReleaseEntry(
        versionName = "1.3",
        versionCode = 4,
        title = "Machined Carbon UI Overhaul, Cardex & Leagues",
        changes = listOf(
            "Cloned and refined the dark machined obsidian UI across all screens with custom perforated carbon textures, beveled gunmetal panels, wide-tracked telemetry typography, and a bespoke CARING Apex crest.",
            "Replaced bottom tabs with a floating machined capsule dock and elevated center Apex Spotter trigger, paired with a unified top bar (Community, Notifications, and full-screen Profile modal).",
            "Rebuilt Garage with a circular segmented LED Level gauge, spaced XP telemetry, estimated collection $ VALUE, Active Set banner, upload-to-AI shortcut, and 7-segment collectible car cards.",
            "Launched CARDEX (SETS | MAKES | ALL) featuring curated automotive sets, brand progress bars, uncollected ghost silhouette cards, rarity matrix, and live web spec lookup.",
            "Added dedicated EVENTS (Weekly Show + Today hero quest + This Week square checklist), RIVALS (framed Feed with fire reactions + Board + Regional Divisions), 3-card Fanned Profile Showcase, Leagues ladder, and Metallic Medal Case."
        )
    ),
    AppReleaseEntry(
        versionName = "1.2",
        versionCode = 3,
        title = "Strict Car Detection Gate & Smarter Multi-Stage AI",
        changes = listOf(
            "Uploaded gallery photos now run through full CARING AI detection before entering Garage — non-car images are blocked with a clear explanation instead of being saved.",
            "Enforced strict automobile confirmation on both Camera sightings and Gallery uploads (placeholder/generic 'Unknown' or non-car outputs cannot enter Garage).",
            "Upgraded AI engine with chain-of-thought subject gating (visualInventory + subjectCategory), higher-res 1536px scene analysis, and automatic Pass 2 full-resolution crop-zoom forensic refinement.",
            "Added foreground hero salience ranking for multi-car shots, canonical manufacturer normalization, catalog rarity floor protection, trim disambiguation notes, and engine spec summaries."
        )
    ),
    AppReleaseEntry(
        versionName = "1.1",
        versionCode = 2,
        title = "AI Detector Fix & Camera-vs-Imported Split",
        changes = listOf(
            "Fixed physical-device Firebase App Check token errors by clearing stale debug tokens and using Play/reCAPTCHA App Check when launched outside debug harnesses.",
            "Hardened multi-vehicle AI bounding-box cropping and JSON parsing reliability.",
            "Separated real Camera spotting (awards XP, Coins, Achievements, Missions, Makes & Dex progress) from Gallery Uploads (saved to Garage as IMPORTED with 0 XP and 0 Coins).",
            "Updated Firestore security rules to enforce zero XP/Coin rewards on imported garage entries.",
            "Added versioned release tracking in builds/versions.json and in-app Release Notes."
        )
    ),
    AppReleaseEntry(
        versionName = "1.0",
        versionCode = 1,
        title = "Initial CARING Release",
        changes = listOf(
            "Full CameraX Photography Studio, multi-vehicle AI identification with Google Search grounding, and Confidence/Verification sheet.",
            "Google Sign-In authentication with Firestore-synced Garage, Make-Completion Dex, Achievements, Daily & Weekly Missions, Leaderboards, and Discover feed.",
            "Perceptual dHash duplicate detection, rate-limit shield, and Fair-Play Appeal workflow."
        )
    )
)

@Composable
fun ReleaseNotesSection(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val editionLabel = if (BuildConfig.IS_LITE_EDITION) " • CARING Lite" else ""
        SectionHeader(
            title = "App Version & Release Notes",
            subtitle = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})$editionLabel"
        )

        appReleaseEntries.forEach { entry ->
            val isCurrent = entry.versionCode == BuildConfig.VERSION_CODE
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, if (isCurrent) CrimsonRed else GraphiteBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("release_card_v${entry.versionName}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NewReleases,
                                contentDescription = "Release version icon",
                                tint = if (isCurrent) CrimsonRed else TitaniumSilver,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "v${entry.versionName} (Build ${entry.versionCode}) — ${entry.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (isCurrent) {
                            Text(
                                text = "CURRENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess
                            )
                        }
                    }

                    entry.changes.forEach { change ->
                        Text(
                            text = "• $change",
                            style = MaterialTheme.typography.bodySmall,
                            color = TitaniumMuted
                        )
                    }
                }
            }
        }
    }
}
