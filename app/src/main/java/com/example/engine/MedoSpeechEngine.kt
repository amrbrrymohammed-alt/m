package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.TimelineClip
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

private const val TAG = "MedoSpeechEngine"

data class TtsVoiceOption(
    val name: String,
    val label: String,
    val isMaleHint: Boolean,
    val localeTag: String
)

class MedoSpeechEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isReady = false

    fun initializeTts(onInitialized: (Boolean) -> Unit) {
        if (tts != null && isReady) {
            onInitialized(true)
            return
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
            onInitialized(isReady)
        }
    }

    fun getAvailableVoicesForLocale(bcp47Tag: String): List<TtsVoiceOption> {
        val engine = tts ?: return defaultVoiceChoices(bcp47Tag)
        val locale = Locale.forLanguageTag(bcp47Tag)
        val matching = try {
            engine.voices
                ?.filter { it.locale.language == locale.language }
                ?.take(8)
                ?.mapIndexed { idx, voice ->
                    val genderHint = voice.name.contains("male", true) && !voice.name.contains("female", true)
                    TtsVoiceOption(
                        name = voice.name,
                        label = "${voice.locale.displayName} · Voice ${idx + 1}",
                        isMaleHint = genderHint,
                        localeTag = voice.locale.toLanguageTag()
                    )
                }
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        return matching.ifEmpty { defaultVoiceChoices(bcp47Tag) }
    }

    fun isLocaleSupportedByTts(bcp47Tag: String): Boolean {
        val engine = tts ?: return false
        val res = engine.isLanguageAvailable(Locale.forLanguageTag(bcp47Tag))
        return res >= TextToSpeech.LANG_AVAILABLE
    }

    fun previewSpeech(
        text: String,
        bcp47Tag: String,
        voiceName: String?,
        speechRate: Float,
        pitch: Float
    ) {
        val engine = tts ?: return
        if (!isReady || text.isBlank()) return
        applyVoiceConfig(engine, bcp47Tag, voiceName, speechRate, pitch)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "preview_${System.currentTimeMillis()}")
    }

    suspend fun synthesizeToProjectWav(
        projectId: String,
        text: String,
        bcp47Tag: String,
        voiceName: String?,
        speechRate: Float,
        pitch: Float
    ): TimelineClip? = suspendCancellableCoroutine { cont ->
        val engine = tts
        if (engine == null || !isReady || text.isBlank()) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        applyVoiceConfig(engine, bcp47Tag, voiceName, speechRate, pitch)
        val dir = File(context.filesDir, "media/$projectId").apply { mkdirs() }
        val outFile = File(dir, "ai_voice_${System.currentTimeMillis()}.wav")
        val utteranceId = "medo_tts_${System.currentTimeMillis()}"

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) {
                if (id == utteranceId && cont.isActive) {
                    val probe = MedoMediaHelper.probeLocalFile(outFile, "voiceover", "audio/wav")
                    cont.resume(
                        TimelineClip(
                            projectId = projectId,
                            name = "AI Voice (${bcp47Tag}).wav",
                            mediaType = "voiceover",
                            localUri = Uri.fromFile(outFile).toString(),
                            mimeType = "audio/wav",
                            durationMs = probe.durationMs,
                            trimStartMs = 0L,
                            trimEndMs = probe.durationMs
                        )
                    )
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId && cont.isActive) cont.resume(null)
            }

            override fun onError(id: String?, errorCode: Int) {
                if (id == utteranceId && cont.isActive) cont.resume(null)
            }
        })

        val res = engine.synthesizeToFile(text, null, outFile, utteranceId)
        if (res != TextToSpeech.SUCCESS && cont.isActive) {
            cont.resume(null)
        }
    }

    fun startSpeechRecognition(
        bcp47Tag: String,
        onResultText: (String) -> Unit,
        onError: (String) -> Unit
    ): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("On-device Speech Recognition service is not available on this device.")
            return null
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                onError("Speech recognition error code: $error")
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull().orEmpty()
                if (text.isNotBlank()) onResultText(text)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) onResultText(partial)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "SpeechRecognizer start failed", e)
            onError(e.localizedMessage ?: "Failed to start microphone speech recognition")
        }
        return recognizer
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }

    private fun applyVoiceConfig(
        engine: TextToSpeech,
        bcp47Tag: String,
        voiceName: String?,
        speechRate: Float,
        pitch: Float
    ) {
        val locale = Locale.forLanguageTag(bcp47Tag)
        engine.language = locale
        if (!voiceName.isNullOrBlank()) {
            engine.voices?.firstOrNull { it.name == voiceName }?.let { engine.voice = it }
        }
        engine.setSpeechRate(speechRate.coerceIn(0.5f, 2.0f))
        engine.setPitch(pitch.coerceIn(0.6f, 1.5f))
    }

    private fun defaultVoiceChoices(bcp47Tag: String) = listOf(
        TtsVoiceOption("studio_female", "Studio Female ($bcp47Tag)", isMaleHint = false, localeTag = bcp47Tag),
        TtsVoiceOption("studio_male", "Studio Male ($bcp47Tag)", isMaleHint = true, localeTag = bcp47Tag)
    )
}
