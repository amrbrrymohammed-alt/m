package com.example.core

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.BuildConfig
import java.io.File

object MedoShareHelper {
    const val MEDO_WEB_URL = "https://ais-pre-w5zxss73gpvhubn2z4lrrn-27420770883.europe-west2.run.app"

    fun openLinkInChrome(context: Context, onError: (String) -> Unit) {
        val uri = MEDO_WEB_URL.toUri()
        val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.android.chrome")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chromeIntent)
        } catch (_: ActivityNotFoundException) {
            val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Open MEDO AI Link"))
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "No browser found to open link.")
            }
        }
    }

    fun copyAppLink(context: Context): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("MEDO AI Link", MEDO_WEB_URL))
            clipboard != null
        } catch (_: Exception) {
            false
        }
    }

    fun shareAppLink(context: Context, onError: (String) -> Unit) {
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "MEDO AI - 4K AI Video Editor")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "MEDO AI — 100% Free 4K AI Video Editor (No Watermark):\n$MEDO_WEB_URL"
                )
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share MEDO AI"))
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Unable to share link.")
        }
    }

    fun shareInstalledApk(context: Context, onError: (String) -> Unit) {
        try {
            val sourcePath = context.applicationInfo?.sourceDir
            if (sourcePath.isNullOrBlank()) {
                onError("APK package path is unavailable on this environment.")
                return
            }
            val sourceApk = File(sourcePath)
            if (!sourceApk.exists() || !sourceApk.canRead()) {
                onError("APK package file not found on device. Use Export -> Generate APK in AI Studio.")
                return
            }
            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val destApk = File(exportsDir, "MEDO_AI_v${BuildConfig.VERSION_NAME}.apk")
            sourceApk.inputStream().use { input ->
                destApk.outputStream().use { output -> input.copyTo(output) }
            }
            if (!destApk.exists() || destApk.length() <= 0L) {
                onError("Failed to prepare APK file for sharing.")
                return
            }
            val apkUri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                destApk
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, apkUri)
                putExtra(Intent.EXTRA_SUBJECT, "MEDO AI Android APK")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share MEDO AI APK"))
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Unable to share APK file.")
        }
    }
}
