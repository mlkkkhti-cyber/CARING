# CARING — Release Notes & Build Archive

Every code modification or fix increments `versionCode` and `versionName` in `app/build.gradle.kts` and archives a new versioned APK inside `builds/` alongside all previous versions.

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
