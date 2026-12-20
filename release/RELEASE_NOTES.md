# CARING — Official Release Builds

This directory holds official **non-debug (`release`)** APK builds of **CARING** (`com.aistudio.caring.vxkmqp`).

---

## v1.16 (Build 17) — 2026-12-20
- **Full APK:** `release/CARING-v1.16-code17.apk`
  - Size: 47,641,081 bytes (~45.4 MB)
  - SHA-256: `46ce12b4c2679b4f7d869077cd89c4e79131b32411a5ba3c8b2f3f36fcdc3b37`
- **Lite APK:** `release/CARING-Lite-v1.16-code17.apk`
  - Size: 33,832,508 bytes (~32.3 MB)
  - SHA-256: `e2430c68e77096f5282799c061d66c3c046436bcd3869f22c72763511245cc37`
- **Version Code:** `17`
- **Version Name:** `1.16`
- **Highlights:** Username login requiring minimum 2 digits (chiffres), instant guest sign-in with zero admin errors, resilient local repository fallback, fixed opening, and Google Sign-In SHA-1 certificate match.

---

## v1.15 (Build 16) — 2026-12-16
- **Full Release APK:** `release/CARING-v1.15-code16-release.apk`
  - Size: 35,969,803 bytes (~34.3 MB)
  - SHA-256: `70299e94d5a3dafb4f60041164fecad26c204d083a862a524275cafdbacc24d9`
- **Lite Release APK:** `release/CARING-Lite-v1.15-code16-release.apk`
  - Size: 24,844,854 bytes (~23.7 MB, ~11.1 MB smaller)
  - SHA-256: `1a67a20883a3bfcdf0107b45fbbe13316bb66683d874a98981c227ad213d86ac`
- **Build Type:** `release` (non-debuggable, ARM `arm64-v8a` + `armeabi-v7a`, v2/v3 APK signed)
- **Version Code:** `16`
- **Version Name:** `1.15`
- **Highlights:** Added anonymous Guest play (instant spotting and garage collection without account creation), mobile phone SMS authentication, and lightweight CARING Lite edition.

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
