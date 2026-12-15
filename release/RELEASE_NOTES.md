# CARING — Official Release Builds

This directory holds official **non-debug (`release`)** APK builds of **CARING** (`com.aistudio.caring.vxkmqp`).

---

## v1.13 (Build 14) — 2026-12-15
- **APK:** `release/CARING-v1.13-code14-release.apk`
- **Build Type:** `release` (non-debuggable, ARM `arm64-v8a` + `armeabi-v7a`, v2/v3 APK signed)
- **Version Code:** `14`
- **Version Name:** `1.13`
- **Size:** `35,925,587` bytes (~34.3 MB)
- **SHA-256:** `8e1c9a85c482b88cfef8cf3ea176f69f59fbdf83843442b8418a8b322e04545e`
- **Highlights:** Fixed daily/weekly mission rollover resets, scaled duplicate crafting salvage Coins, added cancellable live scan overlay, synced Catch XP/Coin previews, added direct **Contact Us** (`mlkkkhti@gmail.com`), and added **Save APK / Share APK** + `release/versions.json` GitHub discovery.

---

## v1.12 (Build 13) — 2026-12-15
- **APK:** `release/CARING-v1.12-code13-release.apk`
- **Build Type:** `release` (non-debuggable, ARM `arm64-v8a` + `armeabi-v7a`, v2/v3 APK signed)
- **Version Code:** `13`
- **Version Name:** `1.12`
- **Size:** `45,799,515` bytes (~43.7 MB)
- **SHA-256:** `ca8bfb53ea0d7706da0ed626a26433ba0c8e655ec775e9bac855274b3a435892`

### Notes
- If upgrading from a previous `-debug.apk` install (`builds/`), uninstall the debug build first before installing this official release APK (Android requires matching signing certificates across upgrades).
- Rebuilds can be published into `release/` using `./gradlew :app:publishOfficialRelease` after `:app:assembleRelease`.
