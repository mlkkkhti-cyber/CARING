# CARING — Official Release Builds

This directory holds official **non-debug (`release`)** APK builds of **CARING** (`com.aistudio.caring.vxkmqp`).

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
