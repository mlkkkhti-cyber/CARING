package com.example.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.model.GameCatalog
import java.io.File
import java.io.FileInputStream

object SupportHelper {
    const val SUPPORT_EMAIL = GameCatalog.SUPPORT_EMAIL

    val SUPPORT_CATEGORIES = listOf(
        "Bug Report",
        "Car AI / ID",
        "Updates / APK",
        "Account",
        "Suggestion"
    )

    fun buildSupportMailtoUri(
        category: String,
        message: String,
        username: String,
        userId: String,
        appVersionName: String = BuildConfig.VERSION_NAME,
        appVersionCode: Int = BuildConfig.VERSION_CODE,
        androidVersion: String = Build.VERSION.RELEASE ?: "Android",
        deviceModel: String = listOf(Build.MANUFACTURER, Build.MODEL)
            .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
            .joinToString(" ")
            .ifBlank { "Android Device" }
    ): Uri {
        val cleanCategory = category.trim().ifBlank { "Support" }
        val cleanMessage = message.trim()
        val subject = "[CARING v$appVersionName] $cleanCategory"
        val body = buildString {
            if (cleanMessage.isNotBlank()) {
                append(cleanMessage)
                append("\n\n")
            } else {
                append("Describe your issue or feedback above this line.\n\n")
            }
            append("--- CARING Diagnostics ---\n")
            append("App: v").append(appVersionName).append(" (Build ").append(appVersionCode).append(")\n")
            append("Edition: ").append(if (BuildConfig.IS_LITE_EDITION) "CARING Lite" else "CARING Full").append('\n')
            append("Build Type: ").append(if (BuildConfig.DEBUG) "Debug" else "Official Release").append('\n')
            append("Spotter: ").append(username.ifBlank { "Spotter" }).append('\n')
            if (userId.isNotBlank()) {
                append("Account ID: ").append(userId.take(12)).append('\n')
            }
            append("Device: ").append(deviceModel).append(" (Android ").append(androidVersion).append(')')
        }
        return Uri.parse(
            "mailto:$SUPPORT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
        )
    }

    fun launchSupportEmail(context: Context, mailtoUri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun resolveInstalledApkFile(context: Context): File? {
        val path = context.applicationInfo?.sourceDir ?: return null
        val file = File(path)
        return file.takeIf { it.exists() && it.canRead() && it.length() > 1024L }
    }

    fun suggestedApkFileName(
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        isDebug: Boolean = BuildConfig.DEBUG,
        isLite: Boolean = BuildConfig.IS_LITE_EDITION
    ): String {
        val suffix = if (isDebug) "debug" else "release"
        val cleanVer = versionName.trim()
            .removeSuffix("-lite")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "1.0" }
        val editionTag = if (isLite || versionName.contains("lite", ignoreCase = true)) "-Lite" else ""
        return "CARING${editionTag}-v$cleanVer-code$versionCode-$suffix.apk"
    }

    fun exportApkToDocumentUri(
        context: Context,
        sourceApk: File,
        destUri: Uri
    ): Result<Long> {
        if (!sourceApk.exists() || !sourceApk.canRead() || sourceApk.length() < 1024L) {
            return Result.failure(IllegalStateException("Installed APK package is not readable on this device."))
        }
        return try {
            val out = context.contentResolver.openOutputStream(destUri)
                ?: return Result.failure(IllegalStateException("Unable to open destination file for APK export."))
            var totalBytes = 0L
            out.use { output ->
                FileInputStream(sourceApk).use { input ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            }
            Result.success(totalBytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun prepareShareableApkUri(
        context: Context,
        sourceApk: File,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        isDebug: Boolean = BuildConfig.DEBUG
    ): Result<Uri> {
        if (!sourceApk.exists() || !sourceApk.canRead() || sourceApk.length() < 1024L) {
            return Result.failure(IllegalStateException("Installed APK package is not available to share."))
        }
        return try {
            val updatesDir = File(context.cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            val fileName = suggestedApkFileName(versionName, versionCode, isDebug)
            val staged = File(updatesDir, fileName)
            val sourceCanonical = sourceApk.canonicalPath
            val stagedCanonical = staged.canonicalPath
            updatesDir.listFiles()?.forEach { old ->
                if (old.isFile &&
                    old.name.endsWith(".apk", ignoreCase = true) &&
                    old.canonicalPath != sourceCanonical &&
                    old.canonicalPath != stagedCanonical
                ) {
                    old.delete()
                }
            }
            if (sourceCanonical != stagedCanonical) {
                sourceApk.copyTo(staged, overwrite = true)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", staged)
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchApkShareSheet(
        context: Context,
        apkUri: Uri,
        versionName: String = BuildConfig.VERSION_NAME
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_SUBJECT, "CARING v$versionName Android APK")
            putExtra(Intent.EXTRA_TEXT, "CARING v$versionName Android APK installer")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share CARING APK").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
