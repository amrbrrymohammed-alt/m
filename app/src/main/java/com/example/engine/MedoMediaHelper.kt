package com.example.engine

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.net.toUri
import com.example.data.model.CaptionSegment
import com.example.data.model.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "MedoMediaHelper"

data class MediaProbeResult(
    val localFileUri: String,
    val displayName: String,
    val mimeType: String,
    val mediaType: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long
)

object MedoMediaHelper {

    suspend fun importUriToProjectStorage(
        context: Context,
        projectId: String,
        sourceUri: Uri,
        forcedMediaType: String? = null,
        onProgress: (Float) -> Unit = {}
    ): MediaProbeResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(sourceUri) ?: "application/octet-stream"
        val displayName = queryDisplayName(context, sourceUri)
            ?: "media_${System.currentTimeMillis()}"

        val mediaType = forcedMediaType ?: when {
            rawMime.startsWith("video/") -> "video"
            rawMime.startsWith("image/") -> "image"
            rawMime.startsWith("audio/") -> "audio"
            displayName.endsWith(".mp4", true) || displayName.endsWith(".mov", true) -> "video"
            displayName.endsWith(".mp3", true) || displayName.endsWith(".wav", true) || displayName.endsWith(".m4a", true) -> "audio"
            else -> "image"
        }

        val dir = File(context.filesDir, "media/$projectId").apply { mkdirs() }
        val ext = displayName.substringAfterLast('.', "").take(8).ifBlank {
            when (mediaType) {
                "video" -> "mp4"
                "audio" -> "m4a"
                else -> "jpg"
            }
        }
        val destFile = File(dir, "${UUID.randomUUID().toString().take(8)}_${sanitizeName(displayName)}.$ext")

        val totalSize = queryFileSize(context, sourceUri)
        var copied = 0L
        resolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    output.write(buf, 0, read)
                    copied += read
                    if (totalSize > 0L) {
                        onProgress((copied.toFloat() / totalSize.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
        } ?: error("Unable to open selected media stream")

        onProgress(1f)
        val probe = probeLocalFile(destFile, mediaType, rawMime)
        probe.copy(displayName = displayName)
    }

    fun probeLocalFile(file: File, mediaType: String, mimeType: String): MediaProbeResult {
        var durationMs = if (mediaType == "image") 4000L else 5000L
        var width = 0
        var height = 0
        if (mediaType == "image") {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            width = opts.outWidth.coerceAtLeast(0)
            height = opts.outHeight.coerceAtLeast(0)
        } else {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(500L) ?: durationMs
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
            } catch (e: Exception) {
                Log.w(TAG, "Metadata probe fallback for ${file.name}: ${e.message}")
            } finally {
                retriever.release()
            }
        }
        return MediaProbeResult(
            localFileUri = Uri.fromFile(file).toString(),
            displayName = file.name,
            mimeType = mimeType,
            mediaType = mediaType,
            durationMs = durationMs,
            width = width,
            height = height,
            sizeBytes = file.length()
        )
    }

    fun isClipSourceAvailable(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return try {
            val uri = uriString.toUri()
            when (uri.scheme?.lowercase(Locale.US)) {
                "file", null -> {
                    val path = uri.path ?: return false
                    val f = File(path)
                    f.exists() && f.isFile && f.length() > 0L
                }
                "content" -> {
                    context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                }
                "http", "https" -> true
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun findMissingClips(context: Context, clips: List<TimelineClip>): List<TimelineClip> =
        clips.filter { !isClipSourceAvailable(context, it.localUri) }

    fun inspectMaxSourceResolution(context: Context, clips: List<TimelineClip>): Pair<Int, Int> {
        var maxW = 0
        var maxH = 0
        clips.filter { it.mediaType in listOf("video", "image") }.forEach { clip ->
            if (!isClipSourceAvailable(context, clip.localUri)) return@forEach
            try {
                val uri = clip.localUri.toUri()
                if (clip.mediaType == "image") {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    if (uri.scheme == "file") {
                        val path = uri.path
                        if (!path.isNullOrBlank() && File(path).exists()) {
                            BitmapFactory.decodeFile(path, opts)
                        }
                    } else {
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, opts)
                        }
                    }
                    if (opts.outWidth * opts.outHeight > maxW * maxH) {
                        maxW = opts.outWidth
                        maxH = opts.outHeight
                    }
                } else {
                    val retriever = MediaMetadataRetriever()
                    try {
                        if (uri.scheme == "file") {
                            val path = uri.path
                            if (!path.isNullOrBlank() && File(path).exists()) {
                                retriever.setDataSource(path)
                            }
                        } else {
                            retriever.setDataSource(context, uri)
                        }
                        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        if (w * h > maxW * maxH) {
                            maxW = w
                            maxH = h
                        }
                    } finally {
                        retriever.release()
                    }
                }
            } catch (_: Exception) {
            }
        }
        return maxW to maxH
    }

    suspend fun parseSubtitleFile(context: Context, uri: Uri, languageCode: String): List<CaptionSegment> =
        withContext(Dispatchers.IO) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return@withContext emptyList()
            val lines = content.replace("\r\n", "\n").split("\n")
            val result = mutableListOf<CaptionSegment>()
            var idx = 0
            var i = 0
            while (i < lines.size) {
                val line = lines[i].trim()
                if (line.contains("-->")) {
                    val parts = line.split("-->")
                    if (parts.size == 2) {
                        val start = parseTimestampMs(parts[0].trim())
                        val end = parseTimestampMs(parts[1].trim().substringBefore(" "))
                        val textBuf = mutableListOf<String>()
                        i++
                        while (i < lines.size && lines[i].isNotBlank()) {
                            textBuf.add(lines[i].trim())
                            i++
                        }
                        val joined = textBuf.joinToString(" ").trim()
                        if (joined.isNotEmpty()) {
                            result.add(
                                CaptionSegment(
                                    text = joined,
                                    startMs = start,
                                    endMs = end.coerceAtLeast(start + 400L),
                                    templateStyle = "Modern Captions",
                                    languageCode = languageCode,
                                    orderIndex = idx++
                                )
                            )
                        }
                    }
                }
                i++
            }
            result
        }

    fun formatAsSrt(captions: List<CaptionSegment>): String {
        val sb = StringBuilder()
        captions.sortedBy { it.startMs }.forEachIndexed { index, seg ->
            sb.appendLine(index + 1)
            sb.appendLine("${formatTimestampSrt(seg.startMs)} --> ${formatTimestampSrt(seg.endMs)}")
            val line = if (seg.bilingualEnabled && !seg.translatedText.isNullOrBlank()) {
                "${seg.text}\n${seg.translatedText}"
            } else seg.text
            sb.appendLine(line)
            sb.appendLine()
        }
        return sb.toString()
    }

    fun formatAsVtt(captions: List<CaptionSegment>): String {
        val sb = StringBuilder("WEBVTT\n\n")
        captions.sortedBy { it.startMs }.forEach { seg ->
            sb.appendLine("${formatTimestampVtt(seg.startMs)} --> ${formatTimestampVtt(seg.endMs)}")
            val line = if (seg.bilingualEnabled && !seg.translatedText.isNullOrBlank()) {
                "${seg.text}\n${seg.translatedText}"
            } else seg.text
            sb.appendLine(line)
            sb.appendLine()
        }
        return sb.toString()
    }

    suspend fun generateRoyaltyFreeAudioAsset(
        context: Context,
        projectId: String,
        presetName: String
    ): MediaProbeResult = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "media/$projectId").apply { mkdirs() }
        val file = File(dir, "royalty_free_${sanitizeName(presetName)}_${System.currentTimeMillis()}.wav")
        val sampleRate = 44100
        val durationSec = when (presetName) {
            "Cinematic Ambient Pad" -> 8
            "Lo-Fi Chill Pulse" -> 8
            "Sub Bass Impact" -> 2
            "Glass Whoosh Transition" -> 2
            else -> 6
        }
        val numSamples = sampleRate * durationSec
        val pcm = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val env = when {
                t < 0.15 -> t / 0.15
                t > durationSec - 0.35 -> ((durationSec - t) / 0.35).coerceAtLeast(0.0)
                else -> 1.0
            }
            val sample = when (presetName) {
                "Cinematic Ambient Pad" -> {
                    val chord = sin(2 * PI * 110.0 * t) * 0.35 +
                        sin(2 * PI * 164.81 * t) * 0.25 +
                        sin(2 * PI * 220.0 * t) * 0.2 +
                        sin(2 * PI * 277.18 * t) * 0.15
                    chord * env * 0.45
                }
                "Lo-Fi Chill Pulse" -> {
                    val pulse = 0.5 + 0.5 * sin(2 * PI * 1.5 * t)
                    (sin(2 * PI * 146.83 * t) * 0.4 + sin(2 * PI * 220.0 * t) * 0.3) * pulse * env * 0.45
                }
                "Sub Bass Impact" -> {
                    val freq = 95.0 * exp(-2.8 * t) + 32.0
                    sin(2 * PI * freq * t) * exp(-1.6 * t) * 0.75
                }
                "Glass Whoosh Transition" -> {
                    val sweep = 180.0 + 750.0 * sin(PI * (t / durationSec))
                    sin(2 * PI * sweep * t) * sin(PI * (t / durationSec)) * 0.55
                }
                else -> sin(2 * PI * 196.0 * t) * env * 0.35
            }
            pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writeWavFile(file, pcm, sampleRate)
        MediaProbeResult(
            localFileUri = Uri.fromFile(file).toString(),
            displayName = "$presetName (Royalty-Free).wav",
            mimeType = "audio/wav",
            mediaType = if (presetName.contains("Impact") || presetName.contains("Whoosh")) "sfx" else "music",
            durationMs = durationSec * 1000L,
            width = 0,
            height = 0,
            sizeBytes = file.length()
        )
    }

    fun calculateAppStorageBytes(context: Context): Long {
        fun folderSize(dir: File?): Long {
            if (dir == null || !dir.exists()) return 0L
            return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }
        return folderSize(File(context.filesDir, "media")) +
            folderSize(File(context.filesDir, "exports")) +
            folderSize(context.cacheDir)
    }

    fun clearLocalExportsAndCache(context: Context) {
        context.cacheDir?.deleteRecursively()
        File(context.filesDir, "exports").deleteRecursively()
    }

    fun deleteProjectLocalFiles(context: Context, projectId: String) {
        File(context.filesDir, "media/$projectId").deleteRecursively()
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataBytes = pcm.size * 2
        val byteRate = sampleRate * 2
        FileOutputStream(file).use { out ->
            val header = ByteArray(44)
            "RIFF".toByteArray().copyInto(header, 0)
            writeIntLE(header, 4, 36 + dataBytes)
            "WAVE".toByteArray().copyInto(header, 8)
            "fmt ".toByteArray().copyInto(header, 12)
            writeIntLE(header, 16, 16)
            writeShortLE(header, 20, 1)
            writeShortLE(header, 22, 1)
            writeIntLE(header, 24, sampleRate)
            writeIntLE(header, 28, byteRate)
            writeShortLE(header, 32, 2)
            writeShortLE(header, 34, 16)
            "data".toByteArray().copyInto(header, 36)
            writeIntLE(header, 40, dataBytes)
            out.write(header)
            val data = ByteArray(dataBytes)
            for (i in pcm.indices) {
                val s = pcm[i].toInt()
                data[i * 2] = (s and 0xFF).toByte()
                data[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
            }
            out.write(data)
        }
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, v: Int) {
        buf[offset] = (v and 0xFF).toByte()
        buf[offset + 1] = ((v shr 8) and 0xFF).toByte()
        buf[offset + 2] = ((v shr 16) and 0xFF).toByte()
        buf[offset + 3] = ((v shr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, v: Int) {
        buf[offset] = (v and 0xFF).toByte()
        buf[offset + 1] = ((v shr 8) and 0xFF).toByte()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun sanitizeName(name: String): String =
        name.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(32).ifBlank { "asset" }

    private fun parseTimestampMs(raw: String): Long {
        val clean = raw.replace(',', '.')
        val parts = clean.split(':')
        return try {
            when (parts.size) {
                3 -> {
                    val h = parts[0].toLong()
                    val m = parts[1].toLong()
                    val s = (parts[2].toDouble() * 1000).toLong()
                    h * 3_600_000L + m * 60_000L + s
                }
                2 -> {
                    val m = parts[0].toLong()
                    val s = (parts[1].toDouble() * 1000).toLong()
                    m * 60_000L + s
                }
                else -> 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    private fun formatTimestampSrt(ms: Long): String {
        val h = ms / 3_600_000L
        val m = (ms % 3_600_000L) / 60_000L
        val s = (ms % 60_000L) / 1000L
        val milli = ms % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, milli)
    }

    private fun formatTimestampVtt(ms: Long): String {
        val h = ms / 3_600_000L
        val m = (ms % 3_600_000L) / 60_000L
        val s = (ms % 60_000L) / 1000L
        val milli = ms % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d.%03d", h, m, s, milli)
    }
}
