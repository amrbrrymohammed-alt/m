package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.example.data.MedoTemplatesCatalog
import com.example.data.model.AiAutoEditPlan
import com.example.data.model.AiSceneDecision
import com.example.data.model.CaptionSegment
import com.example.data.model.TimelineClip
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import kotlin.math.max

private const val TAG = "MedoAiService"

class MedoAiService {

    private val generalModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private val autoEditModel by lazy {
        val sceneSchema = Schema.obj(
            properties = mapOf(
                "clipIndex" to Schema.integer("Zero-based index of the input clip"),
                "clipName" to Schema.string("Name of the clip"),
                "durationMs" to Schema.integer("Recommended display duration in ms (1500..15000)"),
                "transition" to Schema.enumeration(MedoTemplatesCatalog.transitions),
                "filter" to Schema.enumeration(MedoTemplatesCatalog.filters),
                "reason" to Schema.string("Why this clip belongs at this position in the narrative"),
                "overlayTitle" to Schema.string("Optional concise on-screen title or hook")
            ),
            optionalProperties = listOf("overlayTitle")
        )
        val planSchema = Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Concise narrative plan summary"),
                "suggestedStyle" to Schema.enumeration(MedoTemplatesCatalog.videoStyles),
                "audioDuckingPercent" to Schema.integer("Recommended background music ducking percentage 0..80"),
                "scenes" to Schema.array(sceneSchema, "Ordered sequence of edited scenes")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
            }
        )
    }

    private val captionsModel by lazy {
        val segSchema = Schema.obj(
            properties = mapOf(
                "text" to Schema.string("Caption phrase text"),
                "startMs" to Schema.integer("Start timestamp in milliseconds"),
                "endMs" to Schema.integer("End timestamp in milliseconds")
            )
        )
        val wrapperSchema = Schema.obj(
            properties = mapOf(
                "languageCode" to Schema.string("Detected ISO language code"),
                "segments" to Schema.array(segSchema, "Timed caption segments")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = wrapperSchema
            }
        )
    }

    private val translationModel by lazy {
        val itemSchema = Schema.obj(
            properties = mapOf(
                "index" to Schema.integer("Original zero-based segment index"),
                "translatedText" to Schema.string("Natural, context-aware translation")
            )
        )
        val wrapperSchema = Schema.obj(
            properties = mapOf(
                "targetLanguage" to Schema.string("Target language name or code"),
                "translations" to Schema.array(itemSchema, "Translated caption items")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = wrapperSchema
            }
        )
    }

    suspend fun generateAutoEditPlan(
        context: Context,
        prompt: String,
        style: String,
        clips: List<TimelineClip>,
        voiceoverTranscript: String
    ): AiAutoEditPlan = withContext(Dispatchers.IO) {
        val visualClips = clips.filter { it.mediaType in listOf("video", "image") }
        require(visualClips.isNotEmpty()) { "Add at least one photo or video clip first." }

        val thumbnails = visualClips.take(8).mapIndexed { index, clip ->
            index to extractPreviewBitmap(context, clip)
        }

        val response = withTimeout(60_000L) {
            autoEditModel.generateContent(
                content {
                    text(
                        """
                        You are MEDO AI's Senior Video Editor. Create a meaningful, story-driven video edit plan (NOT random ordering).
                        User Vision Prompt: "$prompt"
                        Requested Style: "$style"
                        Voiceover / Narration Context: "${voiceoverTranscript.ifBlank { "No separate voiceover provided; pace rhythmically to visual narrative." }}"
                        
                        Input visual clips (${visualClips.size} total):
                        ${visualClips.mapIndexed { idx, c -> "- Clip #$idx: name=${c.name}, type=${c.mediaType}, durationMs=${c.durationMs}" }.joinToString("\n")}
                        
                        Order ALL ${visualClips.size} clips logically by story arc, visual energy, and timing. Pick appropriate durationMs, transition, filter, and optional concise overlayTitle.
                        """.trimIndent()
                    )
                    thumbnails.forEach { (idx, bmp) ->
                        if (bmp != null) {
                            text("Visual preview for Clip #$idx (${visualClips[idx].name}):")
                            image(bmp)
                        }
                    }
                }
            )
        }

        val jsonText = response.text ?: throw IllegalStateException("AI Auto Edit returned empty output.")
        val json = JSONObject(jsonText)
        val scenesJson = json.getJSONArray("scenes")
        val decisions = mutableListOf<AiSceneDecision>()
        for (i in 0 until scenesJson.length()) {
            val s = scenesJson.getJSONObject(i)
            val idx = s.optInt("clipIndex", i).coerceIn(0, visualClips.lastIndex)
            decisions.add(
                AiSceneDecision(
                    clipIndex = idx,
                    clipName = s.optString("clipName", visualClips[idx].name),
                    durationMs = s.optLong("durationMs", 3500L).coerceIn(1500L, 15000L),
                    transition = s.optString("transition", "Cross Dissolve"),
                    filter = s.optString("filter", "Cinematic"),
                    reason = s.optString("reason", "Narrative continuity"),
                    overlayTitle = s.optString("overlayTitle").takeIf { it.isNotBlank() && it != "null" }
                )
            )
        }

        AiAutoEditPlan(
            summary = json.optString("summary", "AI story sequence generated."),
            suggestedStyle = json.optString("suggestedStyle", style),
            audioDuckingPercent = json.optInt("audioDuckingPercent", 35).coerceIn(0, 80),
            scenes = decisions
        )
    }

    suspend fun generateTimedCaptionsFromMediaOrScript(
        context: Context,
        clips: List<TimelineClip>,
        scriptOrSpeechText: String,
        languageCode: String,
        templateStyle: String
    ): List<CaptionSegment> = withContext(Dispatchers.IO) {
        val totalDurationMs = max(
            3000L,
            clips.filter { it.mediaType in listOf("video", "image") }
                .sumOf { (it.trimEndMs - it.trimStartMs).coerceAtLeast(1000L) }
        )

        val audioClip = clips.firstOrNull { it.mediaType in listOf("voiceover", "audio", "video") }
        val audioPayload = audioClip?.let { readMediaBytesUnderLimit(context, it.localUri, 15 * 1024 * 1024) }

        val response = withTimeout(60_000L) {
            captionsModel.generateContent(
                content {
                    text(
                        """
                        Generate accurate, natural timed subtitle segments for a video in language "$languageCode".
                        Total timeline duration is ${totalDurationMs}ms.
                        Split captions into readable lines (2 to 6 words per segment) with realistic startMs and endMs timestamps within 0..$totalDurationMs.
                        ${if (scriptOrSpeechText.isNotBlank()) "Reference speech / script text:\n$scriptOrSpeechText" else "Transcribe or align spoken audio cleanly."}
                        """.trimIndent()
                    )
                    if (audioPayload != null) {
                        val mime = if (audioClip.mimeType.startsWith("audio/") || audioClip.mimeType.startsWith("video/")) {
                            audioClip.mimeType
                        } else "audio/mp4"
                        inlineData(audioPayload, mime)
                    }
                }
            )
        }

        val raw = response.text ?: throw IllegalStateException("AI Captions returned empty response.")
        val json = JSONObject(raw)
        val detectedLang = json.optString("languageCode", languageCode).ifBlank { languageCode }
        val arr = json.getJSONArray("segments")
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val start = obj.optLong("startMs", i * 2500L).coerceAtLeast(0L)
                val end = obj.optLong("endMs", start + 2200L).coerceAtLeast(start + 500L)
                val text = obj.optString("text", "").trim()
                if (text.isNotEmpty()) {
                    add(
                        CaptionSegment(
                            text = text,
                            startMs = start,
                            endMs = end,
                            templateStyle = templateStyle,
                            languageCode = detectedLang,
                            orderIndex = i
                        )
                    )
                }
            }
        }
    }

    suspend fun translateCaptions(
        segments: List<CaptionSegment>,
        targetLanguageCode: String,
        targetLanguageName: String
    ): List<CaptionSegment> = withContext(Dispatchers.IO) {
        if (segments.isEmpty()) return@withContext emptyList()
        val numbered = segments.mapIndexed { idx, s -> "[$idx] ${s.text}" }.joinToString("\n")
        val response = withTimeout(60_000L) {
            translationModel.generateContent(
                """
                Translate these video captions accurately into $targetLanguageName ($targetLanguageCode).
                Keep tone natural for subtitles and preserve concise line length.
                Segments:
                $numbered
                """.trimIndent()
            )
        }
        val raw = response.text ?: throw IllegalStateException("Translation returned empty output.")
        val json = JSONObject(raw)
        val arr = json.getJSONArray("translations")
        val translatedMap = mutableMapOf<Int, String>()
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            translatedMap[item.optInt("index", i)] = item.optString("translatedText", "")
        }
        segments.mapIndexed { idx, seg ->
            seg.copy(
                translatedText = translatedMap[idx]?.takeIf { it.isNotBlank() } ?: seg.translatedText,
                bilingualEnabled = true
            )
        }
    }

    suspend fun analyzeProjectMedia(
        context: Context,
        clip: TimelineClip,
        taskMode: String,
        languageName: String
    ): String = withContext(Dispatchers.IO) {
        val bmp = extractPreviewBitmap(context, clip)
        val promptText = when (taskMode) {
            "scene" -> "Analyze this clip (${clip.name}, ${clip.durationMs}ms) for AI Scene Detection in $languageName. Identify shot type, lighting, suggested cut timestamps, and ideal transition."
            "reframe" -> "Analyze subject framing in this clip (${clip.name}) in $languageName and recommend Smart Reframing coordinates (16:9 vs 9:16 vs 1:1) so the main subject stays centered."
            else -> "Analyze this image/video frame (${clip.name}) in $languageName: describe composition, color palette, mood, and best MEDO AI filter/color grading preset."
        }
        val response = withTimeout(45_000L) {
            generalModel.generateContent(
                content {
                    text(promptText)
                    if (bmp != null) image(bmp)
                }
            )
        }
        response.text ?: "Analysis complete."
    }

    suspend fun generateVoiceoverScript(
        topic: String,
        style: String,
        languageName: String,
        dialectLabel: String?
    ): String = withContext(Dispatchers.IO) {
        val dialectInfo = if (!dialectLabel.isNullOrBlank()) "using the $dialectLabel dialect" else ""
        val response = withTimeout(45_000L) {
            generalModel.generateContent(
                """
                Write a natural, engaging voiceover narration script in $languageName $dialectInfo.
                Topic: $topic
                Video Style: $style
                Output clean spoken lines only (around 4-6 short impactful sentences ready for Text-to-Speech).
                """.trimIndent()
            )
        }
        response.text ?: throw IllegalStateException("Script Assistant returned empty text.")
    }

    fun streamVideoAssistant(
        prompt: String,
        projectContext: String,
        languageName: String
    ): Flow<String> = flow {
        val fullPrompt = """
            You are MEDO AI Video Assistant inside a professional 4K multi-track mobile video editor.
            Respond in $languageName. Keep advice actionable, concise, and tailored to the user's current timeline:
            $projectContext
            
            User question: $prompt
        """.trimIndent()
        val acc = StringBuilder()
        try {
            withTimeout(60_000L) {
                generalModel.generateContentStream(fullPrompt).collect { chunk ->
                    acc.append(chunk.text.orEmpty())
                    emit(acc.toString())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Video assistant stream error", e)
            throw e
        }
    }

    private fun extractPreviewBitmap(context: Context, clip: TimelineClip): Bitmap? {
        if (!MedoMediaHelper.isClipSourceAvailable(context, clip.localUri)) return null
        return try {
            val uri = clip.localUri.toUri()
            if (clip.mediaType == "image") {
                val input = if (uri.scheme == "file") {
                    val file = File(uri.path ?: return null)
                    if (!file.exists()) return null
                    file.inputStream()
                } else {
                    context.contentResolver.openInputStream(uri)
                }
                input?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    val bmp = BitmapFactory.decodeStream(stream, null, opts)
                    bmp?.let { scaleDownBitmap(it, 512) }
                }
            } else if (clip.mediaType == "video") {
                val retriever = MediaMetadataRetriever()
                try {
                    if (uri.scheme == "file") {
                        val path = uri.path ?: return null
                        if (!File(path).exists()) return null
                        retriever.setDataSource(path)
                    } else {
                        retriever.setDataSource(context, uri)
                    }
                    val frame = retriever.getFrameAtTime(
                        (clip.trimStartMs.coerceAtLeast(0L) + 500L) * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    )
                    frame?.let { scaleDownBitmap(it, 512) }
                } finally {
                    retriever.release()
                }
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "Could not decode thumbnail for ${clip.name}: ${e.message}")
            null
        }
    }

    private fun scaleDownBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val ratio = max(src.width, src.height).toFloat() / maxDim.toFloat()
        if (ratio <= 1f) return src
        val w = (src.width / ratio).toInt().coerceAtLeast(1)
        val h = (src.height / ratio).toInt().coerceAtLeast(1)
        return src.scale(w, h)
    }

    private fun readMediaBytesUnderLimit(context: Context, uriStr: String, maxBytes: Int): ByteArray? {
        if (!MedoMediaHelper.isClipSourceAvailable(context, uriStr)) return null
        return try {
            val uri = uriStr.toUri()
            val stream = if (uri.scheme == "file") {
                val file = File(uri.path ?: return null)
                if (!file.exists()) return null
                file.inputStream()
            } else {
                context.contentResolver.openInputStream(uri)
            }
            stream?.use { input ->
                val bytes = input.readBytes()
                if (bytes.size <= maxBytes) bytes else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not read inline audio bytes: ${e.message}")
            null
        }
    }
}
