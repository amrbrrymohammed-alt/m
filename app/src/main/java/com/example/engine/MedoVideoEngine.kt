package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodecList
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import androidx.core.net.toUri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import androidx.media3.transformer.DefaultEncoderFactory
import com.example.data.model.CaptionSegment
import com.example.data.model.ExportSettings
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import java.io.File

@OptIn(UnstableApi::class)
object MedoVideoEngine {

    data class ResolutionCapability(
        val requestedLabel: String,
        val targetWidth: Int,
        val targetHeight: Int,
        val maxSourceWidth: Int,
        val maxSourceHeight: Int,
        val isTrueNative4k: Boolean,
        val clampedForIntegrity: Boolean,
        val effectiveWidth: Int,
        val effectiveHeight: Int
    )

    fun isHevcSupported(): Boolean {
        return try {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            list.codecInfos.any { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(MimeTypes.VIDEO_H265, ignoreCase = true) }
            }
        } catch (_: Exception) {
            false
        }
    }

    fun evaluateResolutionIntegrity(
        context: Context,
        clips: List<TimelineClip>,
        settings: ExportSettings
    ): ResolutionCapability {
        val (baseW, baseH) = dimensionsForPreset(settings.resolution, settings.aspectRatio)
        val (srcW, srcH) = MedoMediaHelper.inspectMaxSourceResolution(context, clips)
        val has4kSource = maxOf(srcW, srcH) >= 3840
        // Never artificially upscale low-resolution video and label it true 4K
        val shouldClamp = settings.resolution == "4K" && srcW > 0 && srcH > 0 && !has4kSource
        val effectiveH = if (shouldClamp) {
            minOf(baseH, maxOf(srcW, srcH).coerceAtLeast(720))
        } else baseH
        val effectiveW = if (shouldClamp) {
            val ratio = baseW.toFloat() / baseH.toFloat()
            ((effectiveH * ratio).toInt() / 2) * 2
        } else baseW

        return ResolutionCapability(
            requestedLabel = settings.resolution,
            targetWidth = baseW,
            targetHeight = baseH,
            maxSourceWidth = srcW,
            maxSourceHeight = srcH,
            isTrueNative4k = has4kSource || (srcW == 0 && settings.resolution == "4K"),
            clampedForIntegrity = shouldClamp,
            effectiveWidth = effectiveW,
            effectiveHeight = effectiveH
        )
    }

    fun dimensionsForPreset(resolution: String, aspectRatio: String): Pair<Int, Int> {
        val shortEdge = when (resolution) {
            "720p" -> 720
            "1080p" -> 1080
            "1440p" -> 1440
            else -> 2160
        }
        return when (aspectRatio) {
            "9:16" -> shortEdge to ((shortEdge * 16f / 9f).toInt() / 2 * 2)
            "1:1" -> shortEdge to shortEdge
            "4:5" -> shortEdge to ((shortEdge * 5f / 4f).toInt() / 2 * 2)
            "21:9" -> ((shortEdge * 21f / 9f).toInt() / 2 * 2) to shortEdge
            else -> ((shortEdge * 16f / 9f).toInt() / 2 * 2) to shortEdge
        }
    }

    fun buildClipVideoEffects(clip: TimelineClip, project: VideoProject): List<Effect> {
        val effects = mutableListOf<Effect>()

        if (clip.rotationDeg != 0.0 || clip.keyframeZoomEnd != 1.0 || clip.flipHorizontal) {
            val builder = ScaleAndRotateTransformation.Builder()
            if (clip.rotationDeg != 0.0) builder.setRotationDegrees(clip.rotationDeg.toFloat())
            val scaleX = (if (clip.flipHorizontal) -1f else 1f) * clip.keyframeZoomEnd.toFloat().coerceIn(0.5f, 3f)
            val scaleY = clip.keyframeZoomEnd.toFloat().coerceIn(0.5f, 3f)
            builder.setScale(scaleX, scaleY)
            effects.add(builder.build())
        }

        when (clip.filterName) {
            "Black & White" -> effects.add(RgbFilter.createGrayscaleFilter())
            "Vintage" -> effects.add(RgbFilter.createInvertedFilter().let {
                HslAdjustment.Builder().adjustSaturation(-35f).adjustHue(12f).build()
            })
            "Cinematic" -> {
                effects.add(Contrast(0.18f))
                effects.add(HslAdjustment.Builder().adjustSaturation(-10f).build())
            }
            "Color Effects" -> effects.add(HslAdjustment.Builder().adjustSaturation(28f).build())
            "Glow", "Light Effects" -> effects.add(Brightness(0.12f))
        }

        if (project.brightness != 0.0) {
            effects.add(Brightness(project.brightness.toFloat().coerceIn(-0.8f, 0.8f)))
        }
        if (project.contrast != 1.0) {
            effects.add(Contrast((project.contrast - 1.0).toFloat().coerceIn(-0.8f, 1.0f)))
        }
        if (project.saturation != 1.0) {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation(((project.saturation - 1.0) * 100.0).toFloat().coerceIn(-100f, 100f))
                    .build()
            )
        }
        return effects
    }

    fun startExport(
        context: Context,
        project: VideoProject,
        clips: List<TimelineClip>,
        captions: List<CaptionSegment>,
        overlays: List<TextOverlayItem>,
        settings: ExportSettings,
        onProgress: (Int) -> Unit,
        onCompleted: (File, ExportResult) -> Unit,
        onError: (String) -> Unit
    ): Transformer? {
        val visualClips = clips.filter { it.mediaType in listOf("video", "image") }
        if (visualClips.isEmpty()) {
            onError("No video or photo clips in timeline to export.")
            return null
        }

        val audioClips = clips.filter { it.mediaType in listOf("audio", "voiceover", "music", "sfx") }
        val missingClips = MedoMediaHelper.findMissingClips(context, visualClips + audioClips)
        if (missingClips.isNotEmpty()) {
            val names = missingClips.take(3).joinToString(", ") { it.name }
            onError("الملف غير موجود / Missing local media file(s): $names. Please replace or re-import before exporting.")
            return null
        }

        val capability = evaluateResolutionIntegrity(context, clips, settings)
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeTitle = project.title.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "MEDO_Export" }
        val outputFile = File(exportsDir, "${safeTitle}_${capability.effectiveHeight}p_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val videoEditedItems = visualClips.map { clip ->
            val mediaItemBuilder = MediaItem.Builder().setUri(clip.localUri.toUri())
            if (clip.mediaType == "image") {
                val dur = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(1500L)
                mediaItemBuilder.setImageDurationMs(dur)
            } else if (clip.trimStartMs > 0L || (clip.trimEndMs > clip.trimStartMs && clip.trimEndMs < clip.durationMs)) {
                mediaItemBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 500L))
                        .build()
                )
            }

            val videoEffects = buildClipVideoEffects(clip, project).toMutableList()
            val audioProcessors = mutableListOf<AudioProcessor>()
            if (clip.speed != 1.0 && clip.mediaType == "video") {
                val sonic = SonicAudioProcessor().apply {
                    setSpeed(clip.speed.toFloat().coerceIn(0.25f, 4.0f))
                }
                audioProcessors.add(sonic)
            }

            EditedMediaItem.Builder(mediaItemBuilder.build())
                .setFrameRate(settings.fps.coerceIn(24, 60))
                .setRemoveAudio(clip.volume <= 0.01)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.withAudioAndVideoFrom(videoEditedItems)

        val sequences = mutableListOf(videoSequence)
        if (audioClips.isNotEmpty()) {
            val audioItems = audioClips.map { aClip ->
                val item = MediaItem.Builder()
                    .setUri(aClip.localUri.toUri())
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(aClip.trimStartMs)
                            .setEndPositionMs(aClip.trimEndMs.coerceAtLeast(aClip.trimStartMs + 500L))
                            .build()
                    )
                    .build()
                EditedMediaItem.Builder(item).build()
            }
            sequences.add(
                EditedMediaItemSequence.withAudioFrom(audioItems)
                    .buildUpon()
                    .setIsLooping(false)
                    .build()
            )
        }

        val globalEffects = mutableListOf<Effect>()
        globalEffects.add(
            Presentation.createForWidthAndHeight(
                capability.effectiveWidth,
                capability.effectiveHeight,
                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
            )
        )

        // Render burned-in captions or primary title overlay onto output video when requested
        val overlayBmp = createBurnInOverlayBitmap(
            width = 1280,
            height = 720,
            titleText = overlays.firstOrNull()?.text,
            captionText = if (settings.burnInCaptions) captions.firstOrNull()?.let {
                if (it.bilingualEnabled && !it.translatedText.isNullOrBlank()) "${it.text}\n${it.translatedText}" else it.text
            } else null
        )
        if (overlayBmp != null) {
            globalEffects.add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBmp))))
        }

        val composition = Composition.Builder(sequences)
            .setEffects(Effects(emptyList(), globalEffects))
            .build()

        val useHevc = settings.codec.contains("265", true) || settings.codec.contains("HEVC", true)
        val mimeType = if (useHevc && isHevcSupported()) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                    .setBitrate((settings.videoBitrateMbps * 1_000_000).toInt().coerceAtLeast(2_000_000))
                    .build()
            )
            .build()

        val mainHandler = Handler(Looper.getMainLooper())
        lateinit var transformer: Transformer
        val progressHolder = ProgressHolder()
        val progressRunnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(progressHolder.progress.coerceIn(0, 99))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }

        transformer = Transformer.Builder(context)
            .setVideoMimeType(mimeType)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoderFactory)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    mainHandler.removeCallbacks(progressRunnable)
                    onProgress(100)
                    onCompleted(outputFile, exportResult)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    mainHandler.removeCallbacks(progressRunnable)
                    onError(exportException.localizedMessage ?: "Export failed (${exportException.errorCodeName})")
                }
            })
            .build()

        transformer.start(composition, outputFile.absolutePath)
        mainHandler.post(progressRunnable)
        return transformer
    }

    fun saveVideoToGallery(context: Context, file: File, title: String): Uri? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "${title.ifBlank { "MEDO_AI" }}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/MEDO_AI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(itemUri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            itemUri
        } catch (_: Exception) {
            null
        }
    }

    private fun createBurnInOverlayBitmap(
        width: Int,
        height: Int,
        titleText: String?,
        captionText: String?
    ): Bitmap? {
        if (titleText.isNullOrBlank() && captionText.isNullOrBlank()) return null
        val bmp = createBitmap(width, height)
        val canvas = Canvas(bmp)

        if (!titleText.isNullOrBlank()) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 46f
                textAlign = Paint.Align.CENTER
                setShadowLayer(8f, 0f, 3f, Color.BLACK)
            }
            canvas.drawText(titleText, width / 2f, 92f, paint)
        }

        if (!captionText.isNullOrBlank()) {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
            }
            val layout = StaticLayout.Builder.obtain(
                captionText,
                0,
                captionText.length,
                textPaint,
                width - 140
            ).build()
            val boxTop = height - layout.height - 64f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, 9, 11, 20)
            }
            canvas.drawRoundRect(
                RectF(56f, boxTop - 16f, width - 56f, height - 40f),
                20f,
                20f,
                bgPaint
            )
            canvas.withTranslation(70f, boxTop) {
                layout.draw(this)
            }
        }
        return bmp
    }
}
