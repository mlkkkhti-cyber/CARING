package com.example.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.TimeUnit

data class GitHubUpdateInfo(
    val repoSlug: String,
    val remoteVersionName: String,
    val remoteVersionCode: Int?,
    val releaseTitle: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val assetName: String,
    val assetSizeBytes: Long?,
    val isUpdateAvailable: Boolean,
    val sourceLabel: String
)

sealed interface ApkInstallResult {
    data object Launched : ApkInstallResult
    data class NeedsPermission(val settingsIntent: Intent) : ApkInstallResult
    data class Failed(val message: String) : ApkInstallResult
}

object ApkInstaller {
    fun buildPackageUri(context: Context, apkFile: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)

    fun buildUnknownSourcesIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun launchApkInstall(context: Context, apkFile: File): ApkInstallResult {
        if (!apkFile.exists() || apkFile.length() < 1024L) {
            return ApkInstallResult.Failed("Downloaded APK package was not found. Please download again.")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            return ApkInstallResult.NeedsPermission(buildUnknownSourcesIntent(context))
        }

        return try {
            val contentUri = buildPackageUri(context, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            ApkInstallResult.Launched
        } catch (e: ActivityNotFoundException) {
            ApkInstallResult.Failed("No Android package installer is available on this device.")
        } catch (e: Exception) {
            ApkInstallResult.Failed(e.localizedMessage ?: "Unable to launch package installer.")
        }
    }
}

object GitHubUpdateChecker {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MIN_VALID_APK_BYTES = 100L * 1024L
    private const val PROGRESS_EMIT_INTERVAL_MS = 75L

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun normalizeRepoSlug(raw: String): String {
        val cleaned = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = cleaned.split("/").filter { it.isNotBlank() }
        if (parts.size < 2) return ""
        val owner = parts[0]
        val repo = parts[1]
        val validRegex = Regex("^[A-Za-z0-9_.-]+$")
        return if (validRegex.matches(owner) && validRegex.matches(repo)) "$owner/$repo" else ""
    }

    fun isRemoteNewer(
        currentVersionName: String,
        currentVersionCode: Int,
        remoteVersionName: String,
        remoteVersionCode: Int?
    ): Boolean {
        if (remoteVersionCode != null && remoteVersionCode > currentVersionCode) {
            return true
        }
        val curParts = parseVersionNumbers(currentVersionName)
        val remParts = parseVersionNumbers(remoteVersionName)
        val maxLen = maxOf(curParts.size, remParts.size)
        for (i in 0 until maxLen) {
            val c = curParts.getOrElse(i) { 0 }
            val r = remParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun isDirectApkDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return false
        }
        val pathOnly = trimmed.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        return pathOnly.endsWith(".apk") ||
            pathOnly.contains("/releases/download/")
    }

    fun isZipApkMagicHeader(firstTwoBytes: ByteArray): Boolean =
        firstTwoBytes.size >= 2 &&
            firstTwoBytes[0] == 0x50.toByte() &&
            firstTwoBytes[1] == 0x4B.toByte()

    fun formatBytesMb(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        return String.format(Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
    }

    fun sanitizeApkFileName(assetName: String, remoteVersionName: String): String {
        val cleaned = assetName.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
        val base = if (cleaned.endsWith(".apk", ignoreCase = true) && cleaned.length > 4) {
            cleaned
        } else {
            val ver = remoteVersionName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "latest" }
            "CARING-v$ver.apk"
        }
        return base
    }

    private fun parseVersionNumbers(version: String): List<Int> {
        val clean = version.trim().removePrefix("v").removePrefix("V")
        return Regex("\\d+").findAll(clean).mapNotNull { it.value.toIntOrNull() }.toList()
    }

    internal fun parseGitHubReleaseJson(
        repoSlug: String,
        rawJson: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): GitHubUpdateInfo? {
        val obj = JSONObject(rawJson.trim())
        val tagName = obj.optString("tag_name", "").trim()
        val name = obj.optString("name", tagName).trim().ifBlank { tagName }
        val htmlUrl = obj.optString("html_url", "https://github.com/$repoSlug/releases").trim()
        val body = obj.optString("body", "").trim()
        val assets = obj.optJSONArray("assets")

        var apkUrl = ""
        var apkName = ""
        var apkSize: Long? = null
        var bestAssetCode = -1
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val aName = a.optString("name", "")
                val dl = a.optString("browser_download_url", "")
                if (aName.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                    val candidateCode = Regex("code(\\d+)", RegexOption.IGNORE_CASE)
                        .find(aName)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    if (apkUrl.isBlank() || candidateCode > bestAssetCode) {
                        bestAssetCode = candidateCode
                        apkName = aName
                        apkUrl = dl
                        val sz = a.optLong("size", -1L)
                        apkSize = if (sz > 0L) sz else null
                    }
                }
            }
        }

        val remoteVersion = tagName.ifBlank { name }.removePrefix("v").removePrefix("V")
        if (remoteVersion.isBlank()) return null

        val codeFromAsset = bestAssetCode.takeIf { it > 0 }
        val isNewer = isRemoteNewer(currentVersionName, currentVersionCode, remoteVersion, codeFromAsset)

        return GitHubUpdateInfo(
            repoSlug = repoSlug,
            remoteVersionName = remoteVersion,
            remoteVersionCode = codeFromAsset,
            releaseTitle = name,
            releaseNotes = body.ifBlank { "Published on GitHub Releases." },
            downloadUrl = apkUrl.ifBlank { htmlUrl },
            htmlUrl = htmlUrl,
            assetName = apkName.ifBlank { "GitHub Release Page" },
            assetSizeBytes = apkSize,
            isUpdateAvailable = isNewer,
            sourceLabel = "GitHub Releases"
        )
    }

    internal fun parseVersionsJson(
        repoSlug: String,
        branch: String,
        rawJson: String,
        currentVersionName: String,
        currentVersionCode: Int,
        defaultFolder: String = "builds"
    ): GitHubUpdateInfo? {
        val obj = JSONObject(rawJson.trim())
        val latestName = obj.optString("latestVersion", "").trim()
        val latestCode = obj.optInt("latestVersionCode", -1).takeIf { it > 0 }
        val folder = obj.optString("folder", defaultFolder).trim().trim('/').ifBlank { defaultFolder }
        val versionsArr = obj.optJSONArray("versions")
        val topEntry = versionsArr?.optJSONObject(0)
        val title = topEntry?.optString("title", "CARING v$latestName")?.trim().orEmpty()
        val apkFile = topEntry?.optString("apk", "")?.trim().orEmpty()
        val explicitUrl = topEntry?.optString("downloadUrl", "")?.trim().orEmpty()
        val apkSize = topEntry?.optLong("sizeBytes", -1L)?.takeIf { it > 0L }
        val modsArr = topEntry?.optJSONArray("modifications")
        val notes = buildString {
            if (modsArr != null) {
                for (i in 0 until modsArr.length()) {
                    val line = modsArr.optString(i).trim()
                    if (line.isNotBlank()) {
                        if (isNotEmpty()) append('\n')
                        append("• ").append(line)
                    }
                }
            }
        }.ifBlank { "Archived APK on GitHub ($branch branch)." }

        if (latestName.isBlank()) return null

        val rawApkUrl = when {
            explicitUrl.isNotBlank() -> explicitUrl
            apkFile.isNotBlank() -> "https://raw.githubusercontent.com/$repoSlug/$branch/$folder/$apkFile"
            else -> "https://github.com/$repoSlug/tree/$branch/$folder"
        }
        val isNewer = isRemoteNewer(currentVersionName, currentVersionCode, latestName, latestCode)

        return GitHubUpdateInfo(
            repoSlug = repoSlug,
            remoteVersionName = latestName,
            remoteVersionCode = latestCode,
            releaseTitle = title,
            releaseNotes = notes,
            downloadUrl = rawApkUrl,
            htmlUrl = "https://github.com/$repoSlug/tree/$branch/$folder",
            assetName = apkFile.ifBlank { "$folder/ archive" },
            assetSizeBytes = apkSize,
            isUpdateAvailable = isNewer,
            sourceLabel = "GitHub $folder/ ($branch)"
        )
    }

    internal fun selectPreferredUpdateCandidate(candidates: List<GitHubUpdateInfo>): GitHubUpdateInfo? {
        if (candidates.isEmpty()) return null
        return candidates.maxWithOrNull { a, b ->
            val cmpVersion = when {
                isRemoteNewer(a.remoteVersionName, a.remoteVersionCode ?: 0, b.remoteVersionName, b.remoteVersionCode) -> -1
                isRemoteNewer(b.remoteVersionName, b.remoteVersionCode ?: 0, a.remoteVersionName, a.remoteVersionCode) -> 1
                else -> 0
            }
            if (cmpVersion != 0) {
                cmpVersion
            } else {
                val aDirect = if (isDirectApkDownloadUrl(a.downloadUrl)) 1 else 0
                val bDirect = if (isDirectApkDownloadUrl(b.downloadUrl)) 1 else 0
                if (aDirect != bDirect) {
                    aDirect.compareTo(bDirect)
                } else {
                    val aOfficial = if (a.sourceLabel.contains("release", ignoreCase = true)) 1 else 0
                    val bOfficial = if (b.sourceLabel.contains("release", ignoreCase = true)) 1 else 0
                    aOfficial.compareTo(bOfficial)
                }
            }
        }
    }

    suspend fun checkForUpdates(
        repoInput: String,
        currentVersionName: String,
        currentVersionCode: Int
    ): Result<GitHubUpdateInfo> = withContext(Dispatchers.IO) {
        val slug = normalizeRepoSlug(repoInput)
        if (slug.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid GitHub repository like owner/CARING.")
            )
        }

        val candidates = mutableListOf<GitHubUpdateInfo>()
        var lastError: String? = null

        // 1. Try official GitHub Releases (/releases/latest, then /releases?per_page=1)
        val releaseEndpoints = listOf(
            "https://api.github.com/repos/$slug/releases/latest",
            "https://api.github.com/repos/$slug/releases?per_page=1"
        )
        for (url in releaseEndpoints) {
            val res = httpGet(url, accept = "application/vnd.github+json")
            if (res.isSuccess) {
                val body = res.getOrThrow()
                val parsed = if (body.trimStart().startsWith("[")) {
                    val arr = JSONArray(body.trim())
                    val first = arr.optJSONObject(0)
                    first?.let {
                        parseGitHubReleaseJson(slug, it.toString(), currentVersionName, currentVersionCode)
                    }
                } else {
                    parseGitHubReleaseJson(slug, body, currentVersionName, currentVersionCode)
                }
                if (parsed != null) {
                    candidates += parsed
                    break
                }
            } else {
                lastError = res.exceptionOrNull()?.message
            }
        }

        // 2. Also inspect repo's release/versions.json and builds/versions.json (main or master branch)
        for (branch in listOf("main", "master")) {
            var foundOnBranch = false
            for (folder in listOf("release", "builds")) {
                val versionsUrl = "https://raw.githubusercontent.com/$slug/$branch/$folder/versions.json"
                val res = httpGet(versionsUrl, accept = "application/json")
                if (res.isSuccess) {
                    val parsed = parseVersionsJson(
                        repoSlug = slug,
                        branch = branch,
                        rawJson = res.getOrThrow(),
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        defaultFolder = folder
                    )
                    if (parsed != null) {
                        candidates += parsed
                        foundOnBranch = true
                    }
                } else if (lastError == null) {
                    lastError = res.exceptionOrNull()?.message
                }
            }
            if (foundOnBranch) break
        }

        val best = selectPreferredUpdateCandidate(candidates)
        if (best != null) {
            return@withContext Result.success(best)
        }

        Result.failure(
            IllegalStateException(
                lastError ?: "No GitHub Releases, release/versions.json, or builds/versions.json found in $slug. Make sure the repository is public."
            )
        )
    }

    suspend fun downloadApkToFile(
        downloadUrl: String,
        destFile: File,
        expectedSizeBytes: Long? = null,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isDirectApkDownloadUrl(downloadUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException("No direct .apk download asset is attached to this release.")
            )
        }

        val updatesDir = destFile.parentFile
            ?: return@withContext Result.failure(IllegalStateException("Invalid update destination folder."))
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }
        // Clean older APK downloads in cache/updates/ to keep storage lean
        updatesDir.listFiles()?.forEach { existing ->
            if (existing.isFile) {
                existing.delete()
            }
        }

        val partFile = File(updatesDir, "${destFile.name}.part")
        val request = Request.Builder()
            .url(downloadUrl)
            .header("User-Agent", "CARING-Android-Updater")
            .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            .build()

        val call = downloadClient.newCall(request)
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("GitHub download failed (HTTP ${response.code}).")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(
                        IllegalStateException("GitHub returned an empty APK response.")
                    )

                val totalBytes = body.contentLength().takeIf { it > 0L }
                    ?: expectedSizeBytes?.takeIf { it > 0L }
                    ?: -1L

                onProgress(0L, totalBytes)

                val buffer = ByteArray(16 * 1024)
                var downloaded = 0L
                var lastEmitMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= PROGRESS_EMIT_INTERVAL_MS || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastEmitMs = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)

                if (!partFile.exists() || partFile.length() < MIN_VALID_APK_BYTES) {
                    partFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded file is incomplete or too small to be a valid APK.")
                    )
                }

                val magic = ByteArray(2)
                val headerRead = partFile.inputStream().use { it.read(magic) }
                if (headerRead < 2 || !isZipApkMagicHeader(magic)) {
                    partFile.delete()
                    return@withContext Result.failure(
                        IllegalStateException("Downloaded file is not a valid Android APK package.")
                    )
                }

                if (destFile.exists()) {
                    destFile.delete()
                }
                if (!partFile.renameTo(destFile)) {
                    partFile.copyTo(destFile, overwrite = true)
                    partFile.delete()
                }

                Result.success(destFile)
            }
        } catch (ce: CancellationException) {
            call.cancel()
            partFile.delete()
            throw ce
        } catch (e: Exception) {
            partFile.delete()
            Result.failure(
                IllegalStateException("Download interrupted: ${e.localizedMessage ?: "network error"}", e)
            )
        }
    }

    private fun httpGet(urlString: String, accept: String): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "CARING-Android-Updater")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { s ->
                BufferedReader(InputStreamReader(s)).use { it.readText() }
            }.orEmpty()
            if (code in 200..299) {
                Result.success(text)
            } else {
                val hint = if (code == 404) "Repository or release not found (HTTP 404)" else "GitHub returned HTTP $code"
                Result.failure(IllegalStateException(hint))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Network error contacting GitHub: ${e.localizedMessage ?: "unreachable"}", e))
        } finally {
            conn?.disconnect()
        }
    }
}
