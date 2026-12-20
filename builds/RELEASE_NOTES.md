# CARING — Release Notes & Build Archive

Every code modification or fix increments `versionCode` and `versionName` in `app/build.gradle.kts` and archives a new versioned APK inside `builds/` alongside all previous versions.

---

## v1.16 (Build 17) — 2026-12-20
**Title:** Username System, Instant Guest Access & Reliable Opening  
- **Full APK:** `builds/CARING-v1.16-code17-debug.apk` (47,641,081 bytes, SHA-256: `46ce12b4c2679b4f7d869077cd89c4e79131b32411a5ba3c8b2f3f36fcdc3b37`)
- **Lite APK:** `builds/CARING-Lite-v1.16-code17-debug.apk` (33,832,508 bytes, SHA-256: `e2430c68e77096f5282799c061d66c3c046436bcd3869f22c72763511245cc37`)

### Modifications & Fixes
- **Username System (Min 2 Digits / Chiffres):** Everyone can enter with a unique spotter username containing at least 2 numbers (enforced on login and profile edit), plus quick random suggestions.
- **Instant Guest Access (No Admin Error):** Play as Guest now creates a persistent local session (`Guest_XX`) immediately without failing when anonymous auth is restricted.
- **Opening & Local Repository Fallback:** Fixed startup/session stalls and guarded user, garage, mission, leaderboard, discover feed, crew, comment, daily reward, mission claim, and profile mutations with local fallback so gameplay works smoothly without Firebase Auth errors.
- **Google Sign-In Certificate Match:** Signed with the registered SHA-1 (`bf7c991fa8569238f69d1bd2d7a0c9e8810fea5e`) and added graceful error handling.

---

## v1.15 (Build 16) — 2026-12-16
**Title:** Guest & Phone Authentication, Instant Play & Lite Edition  
- **Full Debug APK:** `builds/CARING-v1.15-code16-debug.apk` (46,760,667 bytes, SHA-256: `6f0373b57bf51e834a0048666774e7484600108aa4f90a4bd68d5bae32af5b0f`)
- **Lite Debug APK:** `builds/CARING-Lite-v1.15-code16-debug.apk` (33,806,628 bytes, SHA-256: `d4fb90491e1a01303ebbf88df7e3e1459ee7025607f5c9930826de73d7997002`)
- **Full Release APK:** `builds/CARING-v1.15-code16-release.apk` (35,969,803 bytes, SHA-256: `70299e94d5a3dafb4f60041164fecad26c204d083a862a524275cafdbacc24d9`)
- **Lite Release APK:** `builds/CARING-Lite-v1.15-code16-release.apk` (24,844,854 bytes, SHA-256: `1a67a20883a3bfcdf0107b45fbbe13316bb66683d874a98981c227ad213d86ac`)

### Modifications
- **Play as Guest:** Spotters can jump directly into camera spotting and garage collection without signing in upfront.
- **Phone Number SMS Login:** Added mobile phone number international SMS verification code flow.
- **CARING Lite Edition:** Strips on-device ML Kit TFLite models (~21 MB lighter), defaults Low-End performance optimizations ON, and provides a smaller, responsive APK for low-spec devices.
- **Legacy Build Purge:** Purged legacy APKs from storage; all historic release details and titles are preserved in `README.md`.

---

## v1.14 (Build 15) — 2026-12-15
**Title:** Roboflow Car AI & Startup Position Telemetry  

### Modifications
- **Roboflow Universe Car Make & Model Recognition:** Added strict `>= 0.80` confidence threshold gating with 800px / 80% JPEG uploads and Searchable Manual Car Picker.
- **Startup Permissions & GPS Position:** Requests Camera and Coarse Location permissions right at launch, automatically applying resolved city and country to user profiles and camera catches.

---

## v1.13 (Build 14) — 2026-12-15
**Title:** Mission Reset Fixes, Direct Contact Email & In-App APK Export  
**APK:** `builds/CARING-v1.13-code14-debug.apk` *(debug-signed, `< 50 MB` GitHub-syncable)*

### Modifications
- **Direct Contact Us Email (`mlkkkhti@gmail.com`):** Added a **CONTACT US & SUPPORT** panel in **Profile -> Account** and a shortcut in **Community**, opening a category-tagged composer that emails `mlkkkhti@gmail.com` directly with app diagnostics.
- **Download App APK Inside App & on GitHub:** Added **SAVE APK** (export directly to device Downloads) and **SHARE APK** inside **Profile -> System -> IN-APP UPDATES**, added `release/versions.json` lookup + direct GitHub APK downloads even when versions match, trimmed `debug` APKs to `x86_64` + `arm64-v8a` (`< 50 MB`) so they sync cleanly to GitHub, and added `.github/workflows/build-apk.yml`.

### Fixes
- **Mission Rollover Reset Fix:** Fixed Daily and Weekly missions staying permanently stuck after completion — stale missions now automatically reset on UTC midnight and Monday rollovers across Firestore, UI, and Catch submissions.
- **Major Gameplay & Stability Fixes:** Aligned Catch XP/Coin preview with Bounty 3x, Grail, Rare Paint, and Quality bonuses; scaled duplicate card salvage rewards by rarity tier (120–1,200 C); added `BackHandler` + `CANCEL` action to `PhotoScanOverlay`; prevented stale midnight dates in Home & Events; and guarded `leaveCrew` against empty-member edge failures.

---

## v1.12 (Build 13) — 2026-12-15
**Title:** In-App GitHub APK Downloader, Progress Bar & Installer  
**APK:** `builds/CARING-v1.12-code13-debug.apk` *(debug-signed)*

### Modifications
- **Search -> Download (Progress Bar) -> Install Flow:** In **Profile -> System -> IN-APP UPDATES**, tapping **SEARCH FOR UPDATES** checks GitHub Releases / `builds/versions.json`, shows a **DOWNLOAD** button when a newer build exists, streams the `.apk` directly inside CARING with a live `LinearProgressIndicator` (`MB / MB • %`) and **CANCEL DOWNLOAD** button, and displays **INSTALL** once finished.
- **In-App APK Verification & FileProvider Installer:** Verifies HTTP status, minimum APK size, and `PK` archive header before caching into `cacheDir/updates/`, exposing it through `FileProvider`, checking `canRequestPackageInstalls()` on Android 8+, and launching Android's package installer without any browser redirects.

---

## v1.11 (Build 12) — 2026-12-14
**Title:** ML Kit, 3-Frame Burst, Multi-Crop Badge AI & Camera Zoom/Focus  
**APK:** `builds/CARING-v1.11-code12-debug.apk` *(debug-signed)*

### Modifications
- **4 New Selectable AI Detector Pipelines:**
  - **#1 ML Kit Box + Gemini Crop (`ml_kit_hybrid`):** Runs on-device ML Kit Object Detection to isolate vehicle bounds first before sending tight high-res crops to Gemini 3.8 Flash.
  - **#3 3-Frame Burst Consensus (`burst_fusion`):** Captures 3 rapid CameraX frames, ranks sharpness & exposure quality locally, and fuses the sharpest views together.
  - **#4 Badge, Grille & Trim Ensemble (`multi_crop_badge`):** Extracts 4 high-resolution sub-crops (full profile, front grille/headlights, rear decklid/badges, and lower wheel/calipers) for trim & performance variant forensics.
  - **#6 Dedicated Auto Vision API (`external_auto_vision_api`):** Calls your configurable `CAR_VISION_API_URL` & `CAR_VISION_API_KEY` Secrets endpoint via OkHttp, falling back automatically to Gemini Crop AI if Secrets are unconfigured.
- **Smooth Camera Zoom & Manual Tap-to-Focus:** Added multi-touch pinch zoom, smooth linear zoom slider, quick optical zoom presets, continuous Auto-Focus (`AF`), and manual tap-to-focus (`FocusMeteringAction`) with animated lock reticle and one-tap return to Auto.

---

## v1.10 (Build 11) — 2026-12-14
**Title:** Resilient Car Detection, Cohesive Machined Icons & Reliability Fixes  
**APK:** `builds/CARING-v1.10-code11-debug.apk` *(debug-signed)*

### Modifications
- **Cohesive In-App Icon & Toolbar Overhaul:** Unified Garage, Cardex, Events, Rivals, Card Viewer, Profile, Shop, Notifications, and Messages around consistent Outlined/Filled Motorsport icon families, uniform `44dp` `MachinedToolbarButton` controls, `38dp` framed `MachinedIconBadge` tiles, and accessible `>= 48dp` interactive touch targets.
- **Resilient Multi-Stage Car Detection:** Eliminated hard Scout aborts on dark, angled, or tight-crop shots by escalating uncertain Stage-1 frames cleanly to full-scene identification, added safe fenced/prose JSON extraction with automatic fallback on malformed/truncated responses, and increased Scout output headroom.

### Fixes
- **Smooth Capture & Off-Thread Image Pipeline:** Moved CameraX/gallery EXIF decoding (including flip/mirror orientations), photo quality scoring, dHash hashing, and bounding-box cropping onto background `IO`/`Default` dispatchers with immediate temp-file cleanup and bitmap recycling.
- **UI & State Bug Fixes:** Scoped Ghost Car web research results strictly per vehicle, wired live unread notification & claimable mission badges instead of static dots, reset flash when toggling to the front camera, and replaced deprecated icon references.

---

## v1.9 (Build 10) — 2026-12-14
**Title:** Studio Personalization, Theme & Card Holder Choosers, Categorized Hub  
**APK:** `builds/CARING-v1.9-code10-debug.apk` *(debug-signed)*

### Modifications
- **Smoother UI, Animations & Tactile Controls:** Added spring-scaled tactile press feedback (`MachinedActionButton`, `MachinedPillButton`, `tactilePress`), smoother `AnimatedContent` tab switches, and full dynamic color theming (`LocalCaringPalette`).
- **Live App Theme Chooser (5 Palettes):** Switch anytime between **Obsidian Crimson**, **Monaco Midnight**, **British Racing Green**, **Papaya Track**, and **Frost Titanium** with instant live UI re-theming and DataStore persistence.
- **Card Holder Chooser (6 Collector Casings):** Equip **Track Sleeve**, **One-Touch Mag Case**, **Graded Telemetry Slab**, **Paddock Crimson Loader**, **Forged Carbon Vault**, or **24K Concours Display** around collectible cards in Garage, Cardex, Fanned Showcase, Catch Reveal, and the Card Viewer.
- **Expanded Paddock Shop (34 Items):** Added new Frames, Banners, Titles, Card Skins, Card Holders, and App Themes with quick category filter pills.
- **Categorized Screen Organization:** Structured Profile (`Overview`, `Customize`, `Shop`, `Progress`, `System`, `Account`), Garage category chips (`All`, `Developed`, `Verified`, `Favorites`, `Rare Paint`, `Imported`), Cardex (`Sets`, `Makes`, `Wishlist`, `All`), and Events (`Daily & Bounty`, `Weekly Ops`, `Quota & Bonus`).

### Fixes
- **Strictly In-App Update Inspection:** Replaced external browser redirects during update checks with in-app version verification, a full release notes dialog, and one-tap clipboard URL copying inside Profile -> System.

---

## v1.8 (Build 9) — 2026-12-13
**Title:** One-Tap Automatic Update Check & Latest APK Download  
**APK:** `builds/CARING-v1.8-code9-debug.apk` *(debug-signed)*

### Modifications
- **One-Tap App Updates:** Replaced the manual repository input form in Profile Settings with a single **Check for Updates** button backed by `GITHUB_REPO` Secrets / one-time repo linking.
- **Automatic Latest Verification & Download Launch:** Verifies whether your installed version is up to date; when a newer version exists on GitHub Releases or `builds/versions.json`, it automatically selects the newest APK asset and opens the download directly so Android prompts to install once downloaded.

---

## v1.7 (Build 8) — 2026-12-13
**Title:** Auto-Scan Capture, Dual-Stage Crop AI & GitHub Direct Updates  
**APK:** `builds/CARING-v1.7-code8-debug.apk` *(debug-signed)*

### Modifications
- **Instant Auto-Scan Shutter Flow:** Taking a photo immediately displays the live scanner effect directly over the captured image and transitions straight into the 3-step Catch UI without extra confirmation prompts (Studio controls appear only if a scan needs Retry/Adjust).
- **Dual-Stage Bounding-Scout + Tight-Crop Specialist (`gemini-3.8-flash`):** Replaced the single-pass primary pipeline with a fast `gemini-3.5-flash-lite` bounding-box scout feeding high-resolution padded vehicle crops + scene context into `gemini-3.8-flash` (with selectable `Single-Pass Gemini 4 Hydrogen` and `Turbo Gemini 3.5 Flash-Lite` modes in Settings).
- **GitHub Direct App Updates:** Added a GitHub Update Checker in Profile Settings that inspects GitHub Releases (`/releases/latest`) and `builds/versions.json`, displays release notes, and triggers direct `.apk` downloads via the system browser/download manager.

---

## v1.6 (Build 7) — 2026-12-13
**Title:** Paint Variants, Card Skins, Poster Export, Crafting, Map & Crew Wars  
**APK:** `builds/CARING-v1.6-code7-debug.apk` *(debug-signed)*

### Modifications
- **OEM Paint & Color Variant Tracker:** AI detects paint color and finish (`Gloss`, `Metallic`, `Matte/Satin`, `PTS / Special`), awards `+25 XP` for rare OEM finishes, supports editing before save, and adds a **Rare Paint** Garage filter.
- **Holographic Foils & Card Skins:** Added unlockable holographic card borders (`Crimson GT`, `Prism Holo`, `Midnight Blue`, `Le Mans Gold`) in the Paddock Shop, synced across player profiles and rendered on cards and full-screen viewers.
- **Shareable Story Poster Export & `$ VALUE` Growth Chart:** Export crisp `1080x1920` story posters (`FileProvider` PNG) directly from any collectible card or catch confirmation, and inspect your cumulative Garage `$ VALUE` over `7D | 30D` on Garage and Profile.
- **Grail Wishlist, Daily Bounty & Spotter Streaks:** Pin up to 5 target cars in Cardex (`+150 XP / +75 C` bonus when spotted), hunt a synchronized UTC Daily Global Bounty (`3x XP / 2x Coins`), and build Spotter Streaks (`1.15x`–`1.5x` XP) protected by Streak Freezes (`200 C`).
- **Duplicate Crafting, Spotter Map & Crew Wars:** Merge 3+ duplicate models into a `+1 Rarity` Crafted Foil or salvage for Coins, explore geocoded catches on the interactive Rivals `MAP` radar, and form/join 10-member Clubs to compete on weekly `$ VALUE` in Crew Wars.

### Notes
- **AI Studio Portraits (`DEVELOP THIS`):** Kept powered by Firebase AI Logic (`gemini-nano-banana-2.1`) because `perchance.org/api-gen` is a Cloudflare-protected browser site without a native REST API.

---

## v1.5 (Build 6) — 2026-12-13
**Title:** Unified Shutter, Scan Reveal Flow & Consolidated Cardex  
**APK:** `builds/CARING-v1.5-code6-debug.apk` *(debug-signed)*

### Modifications
- **Unified Center Dock Shutter:** The center Apex button in the floating bottom dock now navigates to the Spotter Camera and triggers capture directly on the live viewfinder, eliminating the redundant in-viewfinder shutter button.
- **Photo Scan Overlay & Faster Detection:** Replaced verbose multi-stage scanning checklists with a clean live scan beam effect over your captured or uploaded photo while tightening AI timeouts, resolution scaling, and framing passes for quicker identification.
- **Multi-Step Catch Reveal Flow:** Rebuilt the verification experience into a 3-step collectible reveal (`Rarity -> Discovery & XP Flip Card -> Collectible Card`) with a slide-up Edit & Telemetry sheet, `SAVE CAR`, and `DISCARD THIS CATCH`.
- **Consolidated Cardex & Realistic Rarity:** Merged year/generation duplicates into canonical models (`M3`, `M4`, `M5`, `911 Turbo`, `Skyline GT-R`, `Supra`, `NSX`, `GT`, `CLS-Class`) while keeping dedicated performance trims distinct (`M4 Competition` calibrated as `Rare`, `CLS 63 AMG` / `C 63 AMG` calibrated as `Epic`), expanded makes/models and superbike catching, and removed Weekly Show, Special Paddock Events, and Winter Event while preserving the `250/week` capture quota.

### Fixes
- Provisioned Firebase App Check and hardened token auto-refresh.
- Fixed Cardex exact variant matching so spotting a base model no longer checks off Competition/AMG trims.

---

## v1.4 (Build 5) — 2026-12-13
**Title:** Collectible Card Viewer, AI Studio Develop, Weekly Cap & Low-End Mode  
**APK:** `builds/CARING-v1.4-code5-debug.apk` *(debug-signed)*

### Modifications
- **Revlo-Inspired Collectible Card Viewer:** Full-screen card showcase featuring rarity glow borders, top-left serial pill, 7-segment rarity meter, tracked uppercase make + bold model, `CAUGHT` date + `CaringApexEmblem`, interactive 3D Y-axis card flip (`TAP FOR YOUR SHOT` / `TAP FOR HERO ART`), quick delete/telemetry/favorite actions, and wide white pill CTA (`DEVELOP THIS • 100 C` or `SHARE`).
- **AI Studio Car Development (`DEVELOP THIS`):** Spend 100 earned Coins to generate a moody studio dark-cyclorama photograph from your spotted car photo using Firebase AI Logic (`gemini-nano-banana-2.1`), deducting Coins atomically only after the studio render saves.
- **250 Weekly Capture Quota (Monday 00:00 Reset):** Added a 250-capture weekly limit on live Camera spots anchored to `yyyy-MM-dd` Monday `00:00` week keys, complete with live quota readouts, countdown timers, and shutter lock when full.
- **Smooth Animations & Low-End Device Mode:** Added clean spring/fade animations in Standard mode plus a DataStore-persisted **Low-End Device Mode** in Profile Settings that disables carbon dot-matrix Canvas texture, gradients, shadows, 3D card flip animations, switches CameraX preview to `COMPATIBLE` mode, and downsamples card thumbnails (`RGB_565` + `inSampleSize = 2`).

### Fixes
- Synchronized Garage, Collection, Camera, and Profile Settings screens with atomic coin deduction, strict weekly cap enforcement in Firestore security rules, and memory-trimmed image caching for low-RAM devices.

---

## v1.3 (Build 4) — 2026-12-13
**Title:** Machined Carbon UI Overhaul, Cardex & Leagues  
**APK:** `builds/CARING-v1.3-code4-debug.apk` *(debug-signed)*

### Modifications
- **Machined Carbon Aesthetic & CARING Signature Touch:** Full perforated micro-dot obsidian canvas, beveled gunmetal panels with top specular sheen, tracked uppercase monospace telemetry headers, pure titanium CTA pills, crimson AI highlights, and custom geometric CARING Apex emblem.
- **Floating Capsule Dock & Persistent Top Bar:** Floating rounded bottom dock with centered elevated circular Apex button, plus persistent top-bar Community, Notifications (with crimson unread badge), and full-screen Profile overlay.
- **Garage Telemetry Hub:** Added circular radial LED level tick gauge, spaced XP readout, estimated collection `$ VALUE`, Active Set strip, 2/3-column collectible car cards with 7-segment rarity bars, and direct gallery AI upload shortcut.
- **CARDEX (`SETS | MAKES | ALL`):** Curated automotive collections and brand rows showing both collected car cards and uncollected dark ghost silhouette cards with Rarity Matrix and Google Search spec lookup.
- **Events, Rivals, Profile Showcase, Leagues & Medal Case:** Dedicated Events hub (Weekly Show + Today hero + This Week square checklist), Rivals (`FEED` with fire reactions, `BOARD`, `CREWS`), 3-card fanned profile spread, Bronze-to-Apex Leagues ladder, and metallic Medal Case.

### Fixes
- Refined bottom inset clearance across Studio, Verification, Cardex, Garage, Events, and Rivals behind the floating navigation dock.

---

## v1.2 (Build 3) — 2026-12-13
**Title:** Strict Car Detection Gate & Smarter Multi-Stage AI  
**APK:** `builds/CARING-v1.2-code3-debug.apk` *(debug-signed)*

### Modifications
- **AI Detection Required for Imported Photos:** Gallery uploads now pass through the full CARING AI multi-stage detector (with live 5-stage progress) before entering Garage. Detected cars save with their real make, model, generation, year, trim, and confidence while keeping `IMPORTED` status (`0 XP`, `0 Coins`, excluded from Makes, Dex %, Achievements, Missions, and Discover).
- **Strict Non-Car Gate (Camera & Upload):** Photos with no automobile detected (people, objects, blank/blurry frames, non-cars, or unidentified placeholders) are blocked from entering the Garage with a clear explanation card.
- **Smarter Multi-Stage AI Engine:**
  - Added chain-of-thought subject gating (`visualInventory`, `subjectCategory`, `rejectionReason`) and `1536px` scene analysis.
  - Added **Pass 2 Full-Res Crop-Zoom Forensic Refinement** that crops around the primary vehicle directly from the full-resolution image to inspect badges, exhausts, diffusers, calipers, and lights.
  - Added **Foreground Hero Salience Ranking** so the main car is selected #1 even in crowded parking lots, plus canonical manufacturer normalization, catalog rarity floors, engine specs, and trim disambiguation notes.

### Fixes
- Fixed gallery uploads saving into Garage even when no car was present or detected.
- Fixed generic `"Unknown"` placeholder responses and low-confidence guesses slipping past verification.

---

## v1.1 (Build 2) — 2026-12-13
**Title:** AI Detector Fix & Camera-vs-Imported Split  
**APK:** `builds/CARING-v1.1-code2-debug.apk` *(debug-signed)*

### Fixes
- **Firebase App Check on Physical Phones:** Fixed `"Firebase App Check token is invalid."` when running the installed APK outside a debug test harness. `AppCheckInit` now tracks harness-injected debug tokens and automatically clears stale debug store UUIDs, falling back to `RecaptchaAppCheckProviderFactory` on real devices.
- **Multi-Vehicle Crop Safety:** Hardened `ImageProcessor.cropNormalizedBox` coordinate clamping and bounds checking to prevent out-of-bounds crop failures.
- **AI JSON Parsing:** Hardened `VehicleRecognitionEngine` response trimming and multi-vehicle parsing reliability.

### Modifications
- **Camera vs. Gallery Upload Separation:**
  - **Camera Captures** run the full CARING AI detector and award XP, Coins, Achievements, Daily/Weekly Missions, Make/Dex stats, and Discover/Leaderboard credit.
  - **Gallery Uploads** save directly to the user's Garage badged as **IMPORTED** with `0 XP`, `0 Coins`, and exclusion from Makes, Dex %, Achievements, Missions, and Home Recent Captures.
- **Optional Garage AI Label Helper:** Imported cars in Garage include an optional `"Identify Car Label with AI (0 XP)"` action to populate make/model/trim metadata without awarding XP or Coins.
- **Firestore Rules Enforcement:** Updated `firestore.rules` so imported garage documents are validated to require `xpAwarded == 0` and `coinsAwarded == 0`.
- **Release Versioning & In-App Changelog:** Added `ReleaseNotesSection` to the Profile screen, updated `builds/versions.json`, and established per-update APK archiving in `builds/`.

---

## v1.0 (Build 1) — 2026-12-12
**Title:** Initial CARING Release  
**APK:** `builds/CARING-v1.0-code1-debug.apk` *(debug-signed)*

### Features
- **Photography Studio & CARING AI Detector:** Live CameraX capture, exposure/sharpness scoring, perceptual dHash, multi-vehicle localization, Google Search grounding, confidence breakdown, and human verification.
- **Garage, Dex & Gamification:** Firestore-synced personal collection, Make-Completion Dex, XP/Leveling, Coin economy, Cosmetic Paddock Shop, Achievements, and Daily/Weekly Missions.
- **Social & Fair Play:** Discover community feed with likes/comments, Global/Country/Rarity Leaderboards, and Fair-Play duplicate/rate-limit shield with appeal submissions.

---

## Release Signing Note
- APKs built automatically in this cloud workspace are signed with `debugConfig` (`debug.keystore`).
- To produce a Play-ready release-signed APK or AAB, generate/download it from the **AI Studio Settings** menu or configure `KEYSTORE_PATH` (or `my-upload-key.jks`), `STORE_PASSWORD`, and `KEY_PASSWORD` before running `./gradlew :app:assembleRelease :app:archiveApkVersion`.
