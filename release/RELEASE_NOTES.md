# CARING — Official Release Builds

This directory holds official **non-debug (`release`)** APK builds of **CARING** (`com.aistudio.caring.vxkmqp`).

---

## v1.12 (Build 13) — 2026-12-15
- **APK:** `release/CARING-v1.12-code13-release.apk`
- **Build Type:** `release` (non-debuggable, v2/v3 APK signed)
- **Version Code:** `13`
- **Version Name:** `1.12`
- **Size:** `70,672,706` bytes (~67.4 MB)
- **SHA-256:** `c6e2d53cdac06d973017c4dea2f9ce271cc7be519656416d99a5ba52aac477a7`

### Notes
- If upgrading from a previous `-debug.apk` install (`builds/`), uninstall the debug build first before installing this official release APK (Android requires matching signing certificates across upgrades).
- Rebuilds can be published into `release/` using `./gradlew :app:publishOfficialRelease` after `:app:assembleRelease`.
