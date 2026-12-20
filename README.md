# CARING — Automotive Intelligence & Cardex

**CARING** is an AI-powered real-world vehicle spotting, recognition, and automotive card collection platform built with Kotlin and Jetpack Compose for Android.

Spot real cars in the wild, identify makes, models, trims, and generations using multi-stage AI vision pipelines, and build your dream automotive Cardex garage with live rarity tiers, XP leveling, and global leaderboards.

---

## 📱 Releases & Version History

### 🌟 v1.17 (Build 18) — CARING Visual Refresh
- **Title:** Revlo-inspired Garage Spotlight, animated hero banner and upgraded spotter identity.
- **UI:** Added a responsive animated spotlight card with car artwork, live garage/streak stats, profile shortcut and hunt action.
- **Build:** Android APK pipeline publishes the refreshed build to GitHub Releases on pushes to the default `main` branch.


All previous releases, features, and fixes are cataloged below.

### 🌟 v1.16 (Build 17) — 2026-12-20
- **Title:** Username System, Instant Guest Access & Reliable Opening
- **Full Edition APK:** `CARING-v1.16-code17.apk` / `CARING-v1.16-code17-debug.apk`
- **Lite Edition APK:** `CARING-Lite-v1.16-code17.apk` / `CARING-Lite-v1.16-code17-debug.apk`
- **Modifications & Fixes:**
  - **Username System (Min 2 Digits / Chiffres):** Added spotter username login and profile validation enforcing at least 2 digits with random suggestions.
  - **Instant Guest Access:** Enabled immediate Play as Guest login (`Guest_XX`) without admin-only Firebase restrictions.
  - **Startup & Local Fallback:** Fixed app opening stalls and added resilient local fallback for garage, missions, rewards, and social streams when offline or playing as guest/username.
  - **Google Sign-In Fix:** Signed APK with matching `google-services.json` SHA-1 and improved fallback error handling.

---

### v1.15 (Build 16) — 2026-12-16
- **Title:** Guest & Phone Authentication, Instant Play & Lite Edition
- **Full Edition APKs:** `CARING-v1.15-code16-release.apk` (Official Release) / `CARING-v1.15-code16-debug.apk` (Debug)
- **Lite Edition APKs:** `CARING-Lite-v1.15-code16-release.apk` (Official Release) / `CARING-Lite-v1.15-code16-debug.apk` (Debug)
- **Modifications & Features:**
  - **Play as Guest (Anonymous Authentication):** Spotters can launch immediately into the camera viewfinder and garage collection without signing in upfront. Progress is preserved locally and in cloud storage.
  - **Phone Number Authentication:** Added international mobile phone SMS verification code login for users without Google accounts.
  - **CARING Lite Edition:** Strips heavy on-device ML Kit TFLite binaries and native libraries (~21 MB reduction), defaults Low-End performance optimizations ON, and provides a nimble, fast-downloading APK for budget hardware.
  - **Legacy Build Purge:** Purged legacy APKs from storage while archiving all release details and checksums in project documentation.

---

### v1.14 (Build 15) — 2026-12-15
- **Title:** Roboflow Car AI, Startup Position & CARING Lite Edition
- **Modifications:**
  - Integrated the Roboflow Universe Car Make & Model Recognition API with strict `>= 0.80` confidence gating, 800px / 80% JPEG compression, and Searchable Manual Car Picker sheet.
  - Added startup permissions flow requesting Camera & Coarse Location immediately upon launch.
  - Auto-resolves city, country, and GPS coordinates from launch to populate new player profiles and attach spot locations.

---

### v1.13 (Build 14) — 2026-12-15
- **Title:** Mission Reset Fixes, Direct Contact Email & In-App APK Export
- **Modifications:**
  - Added direct Contact Us & Support inbox targeting `mlkkkhti@gmail.com` in Profile -> Account and Community.
  - Added Save APK to Device and Share APK controls inside Profile -> System -> IN-APP UPDATES.
  - Upgraded GitHub updater to check GitHub Releases plus `release/versions.json` & `builds/versions.json`.
  - Fixed Daily and Weekly missions never resetting after completion across UTC day and Monday week rollovers.
  - Synced Catch XP and Coin preview with Bounty 3x, Grail, Rare Paint, and Quality bonuses.

---

### v1.12 (Build 13) — 2026-12-15
- **Title:** In-App GitHub APK Downloader, Progress Bar & Installer
- **Modifications:**
  - Added in-app GitHub update search, live LinearProgressIndicator download streaming (`MB / MB • %`), cancel download support, and one-tap install via FileProvider and Android Unknown Apps permission prompt.
  - Added ZIP/APK magic header verification (`0x50 0x4B`) to prevent saving HTML error pages.

---

### v1.11 (Build 12) — 2026-12-14
- **Title:** ML Kit, 3-Frame Burst, Multi-Crop Badge AI & Camera Zoom/Focus
- **Modifications:**
  - Added 4 selectable AI detector pipelines: Method #1 ML Kit On-Device Box + Gemini Crop (`ml_kit_hybrid`), Method #3 3-Frame Burst Consensus (`burst_fusion`), Method #4 4-Zone Badge/Grille/Wheel Multi-Crop Ensemble (`multi_crop_badge`), and Method #6 Dedicated Auto Vision REST API (`external_auto_vision_api`).
  - Added smooth camera multi-touch pinch-to-zoom, linear zoom slider, quick optical presets, continuous Auto-Focus, and manual tap-to-focus with animated lock reticle.

---

### v1.10 (Build 11) — 2026-12-14
- **Title:** Resilient Car Detection, Cohesive Machined Icons & Reliability Fixes
- **Modifications:**
  - Unified icon family across Garage, Cardex, Events, Rivals, Card Viewer, Profile, and Shop.
  - Handled dark/tight-crop Scout misses with graceful escalation to full-scene identification.
  - Offloaded image EXIF decoding, bitmap quality scoring, and dHash processing to background dispatchers with immediate temporary file cleanup.

---

### v1.9 (Build 10) — 2026-12-14
- **Title:** Studio Personalization, Theme & Card Holder Choosers, Categorized Hub
- **Modifications:**
  - Added live App Theme Chooser (Obsidian Crimson, Monaco Midnight, British Racing Green, Papaya Track, Frost Titanium).
  - Added Card Holder Chooser with 6 protective collector casings rendered on collectible cards.
  - Expanded Paddock Shop to 34 customization items with filter pills.

---

### v1.8 (Build 9) — 2026-12-13
- **Title:** One-Tap Automatic Update Check & Latest APK Download
- **Modifications:**
  - Streamlined GitHub update checks with one-tap repository checking and direct APK download link handling.

---

### v1.7 (Build 8) — 2026-12-13
- **Title:** Auto-Scan Capture, Dual-Stage Crop AI & GitHub Direct Updates
- **Modifications:**
  - Added instant auto-scan shutter flow with live beam overlay.
  - Added Dual-Stage Bounding-Scout + Tight-Crop Specialist (`gemini-3.8-flash`).

---

### v1.6 (Build 7) — 2026-12-13
- **Title:** Paint Variants, Card Skins, Poster Export, Crafting, Map & Crew Wars
- **Modifications:**
  - Added OEM factory paint detection, holographic card skins, 1080x1920 story poster export, and 7D/30D Garage value growth charts.
  - Added Grail Car Wishlist, Daily Global Bounty, Spotter Streaks, Duplicate Crafting, and 10-member Crew Wars.

---

### v1.5 (Build 6) — 2026-12-13
- **Title:** Unified Shutter, Scan Reveal Flow & Consolidated Cardex
- **Modifications:**
  - Unified bottom dock Apex button as live shutter and Spotter navigation trigger.
  - Rebuilt catch reveal flow: Rarity Reveal -> Discovery & XP Flip -> Collectible Card.

---

### v1.4 (Build 5) — 2026-12-13
- **Title:** Collectible Card Viewer, AI Studio Develop, Weekly Cap & Low-End Mode
- **Modifications:**
  - Full-screen 3D interactive card flip viewer.
  - "DEVELOP THIS" studio dark-cyclorama portrait generation.
  - 250 weekly capture limit (Monday 00:00 UTC rollover).
  - Low-End Device Mode for low-spec hardware.

---

### v1.3 (Build 4) — 2026-12-13
- **Title:** Machined Carbon UI Overhaul, Cardex & Leagues
- **Modifications:**
  - Machined obsidian carbon aesthetic with perforated micro-dot canvas and titanium typography.
  - Floating bottom capsule dock and persistent top bar.
  - Curated Cardex sets and uncollected ghost cards.

---

### v1.2 (Build 3) — 2026-12-13
- **Title:** Strict Car Detection Gate & Smarter Multi-Stage AI
- **Modifications:**
  - Blocked non-car images and blank frames from entering Garage.
  - Added foreground hero salience sorting and full-resolution Pass 2 forensic crop refinement.

---

### v1.1 (Build 2) — 2026-12-13
- **Title:** AI Detector Fix & Camera-vs-Imported Split
- **Modifications:**
  - Separated camera captures (XP, Coins, missions) from gallery uploads (Imported, 0 XP).
  - Added Firebase App Check phone compatibility fix.

---

### v1.0 (Build 1) — 2026-12-12
- **Title:** Initial CARING Release
- **Features:**
  - Live CameraX photography studio, AI vehicle identification, Google Sign-In, Firestore garage, Cardex sets, missions, and leaderboards.

---

## 🛠️ Building & Packaging

### Standard (Full) Edition
```bash
./gradlew :app:assembleRelease
```

### Lite Edition (No heavy offline ML Kit models, smaller APK)
```bash
./gradlew :app:assembleRelease -PcaringLite=true
```
