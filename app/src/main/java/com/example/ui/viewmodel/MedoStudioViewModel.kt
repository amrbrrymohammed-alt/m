package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Transformer
import com.example.data.model.AiAutoEditPlan
import com.example.data.model.VideoTemplate
import com.example.data.model.CaptionSegment
import com.example.data.model.ExportSettings
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimelineClip
import com.example.data.model.UserProfile
import com.example.data.model.VideoProject
import com.example.data.repository.MedoRepository
import com.example.engine.MedoAiService
import com.example.engine.MedoMediaHelper
import com.example.engine.MedoSpeechEngine
import com.example.engine.MedoVideoEngine
import com.example.localization.SupportedLanguages
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "MedoStudioVM"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Running(val label: String) : AiTaskState
    data class Streaming(val text: String) : AiTaskState
    data class Done(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface ExportTaskState {
    data object Idle : ExportTaskState
    data class Exporting(val progressPercent: Int) : ExportTaskState
    data class Completed(val file: File, val fileSizeBytes: Long, val galleryUri: Uri?) : ExportTaskState
    data class Error(val message: String) : ExportTaskState
}

@OptIn(UnstableApi::class)
class MedoStudioViewModel(
    private val repository: MedoRepository,
    private val currentUserId: String,
    private val aiService: MedoAiService = MedoAiService()
) : ViewModel() {

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    private val _aiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiState: StateFlow<AiTaskState> = _aiState.asStateFlow()

    private val _lastAutoEditPlan = MutableStateFlow<AiAutoEditPlan?>(null)
    val lastAutoEditPlan: StateFlow<AiAutoEditPlan?> = _lastAutoEditPlan.asStateFlow()

    private val _exportState = MutableStateFlow<ExportTaskState>(ExportTaskState.Idle)
    val exportState: StateFlow<ExportTaskState> = _exportState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _localStorageBytes = MutableStateFlow(0L)
    val localStorageBytes: StateFlow<Long> = _localStorageBytes.asStateFlow()

    @OptIn(UnstableApi::class)
    private var activeTransformer: Transformer? = null

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            handleFlowException("observeUserProfile", error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val projectsState: StateFlow<UiState<List<VideoProject>>> = repository.observeProjects(currentUserId)
        .map<List<VideoProject>, UiState<List<VideoProject>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestore(error)
            if (root == null && error is CancellationException) throw error
            val msg = (root ?: error).localizedMessage ?: "Failed to load projects"
            Log.w(TAG, "observeProjects error", root ?: error)
            emit(UiState.Error(msg))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val activeProject: StateFlow<VideoProject?> = _activeProjectId
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(null)
            else repository.observeProject(currentUserId, pid).catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val activeClips: StateFlow<List<TimelineClip>> = _activeProjectId
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeClips(currentUserId, pid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val activeCaptions: StateFlow<List<CaptionSegment>> = _activeProjectId
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeCaptions(currentUserId, pid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val activeTextOverlays: StateFlow<List<TextOverlayItem>> = _activeProjectId
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeTextOverlays(currentUserId, pid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            try {
                val user = Firebase.auth.currentUser
                if (user != null) {
                    repository.ensureUserProfile(
                        displayName = user.displayName ?: "MEDO Creator",
                        email = user.email ?: "",
                        photoUrl = user.photoUrl?.toString(),
                        preferredLanguage = "en"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Profile init warning: ${e.message}")
            }
        }
    }

    fun selectProject(projectId: String) {
        if (projectId.isNotBlank()) {
            _activeProjectId.value = projectId
        }
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiTaskState.Idle
    }

    fun resetExportState() {
        _exportState.value = ExportTaskState.Idle
    }

    fun refreshLocalStorage(context: Context) {
        viewModelScope.launch {
            val bytes = MedoMediaHelper.calculateAppStorageBytes(context)
            _localStorageBytes.value = bytes
            try {
                repository.updateStorageUsed(bytes)
            } catch (_: Exception) {
            }
        }
    }

    fun clearLocalCache(context: Context) {
        viewModelScope.launch {
            MedoMediaHelper.clearLocalExportsAndCache(context)
            refreshLocalStorage(context)
            _statusMessage.value = "Cache & temp exports cleared."
        }
    }

    fun setLanguage(languageCode: String) {
        viewModelScope.launch {
            try {
                repository.updateUserLanguage(languageCode)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Failed to update language"
            }
        }
    }

    fun updateProfileName(displayName: String) {
        viewModelScope.launch {
            try {
                repository.updateUserDisplayName(displayName)
                _statusMessage.value = "Profile updated."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Failed to update profile"
            }
        }
    }

    suspend fun createNewProjectSync(
        title: String,
        style: String,
        aspectRatio: String,
        resolution: String,
        fps: Int
    ): String {
        val id = repository.createProject(title, style, aspectRatio, resolution, fps)
        _activeProjectId.value = id
        return id
    }

    suspend fun createProjectFromTemplateSync(template: VideoTemplate): String {
        val id = repository.createProject(
            title = template.name,
            style = template.style,
            aspectRatio = template.aspectRatio,
            resolutionLabel = "4K",
            fps = 30
        )
        _activeProjectId.value = id
        repository.saveTextOverlay(
            id,
            TextOverlayItem(
                projectId = id,
                text = template.titlePlaceholder,
                isTitle = true,
                fontKey = "space_grotesk",
                fontSizeSp = 34.0,
                colorHex = "#FFFFFF",
                alignment = "center",
                animationType = "Glow Reveal",
                startMs = 0L,
                endMs = 4000L
            )
        )
        return id
    }

    fun renameProject(project: VideoProject, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            try {
                repository.updateProject(project.copy(title = newTitle.trim().take(120)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Rename failed"
            }
        }
    }

    fun duplicateProject(projectId: String) {
        viewModelScope.launch {
            try {
                val copyId = repository.duplicateProject(projectId)
                _activeProjectId.value = copyId
                _statusMessage.value = "Project duplicated."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Duplicate failed"
            }
        }
    }

    fun deleteProject(context: Context, projectId: String) {
        viewModelScope.launch {
            try {
                repository.deleteProject(projectId)
                MedoMediaHelper.deleteProjectLocalFiles(context, projectId)
                if (_activeProjectId.value == projectId) _activeProjectId.value = null
                refreshLocalStorage(context)
                _statusMessage.value = "Project deleted."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Delete failed"
            }
        }
    }

    fun updateProjectColorAndFormat(project: VideoProject) {
        viewModelScope.launch {
            try {
                repository.updateProject(project)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Update failed"
            }
        }
    }

    fun importMediaUris(
        context: Context,
        projectId: String,
        uris: List<Uri>,
        forcedType: String? = null
    ) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            try {
                val existingClips = activeClips.value
                var nextOrder = existingClips.size
                var cursorMs = existingClips
                    .filter { it.mediaType in listOf("video", "image") }
                    .sumOf { (it.trimEndMs - it.trimStartMs).coerceAtLeast(500L) }

                uris.forEachIndexed { idx, uri ->
                    _uploadProgress.value = (idx.toFloat() / uris.size.toFloat()).coerceIn(0.05f, 0.95f)
                    val probe = MedoMediaHelper.importUriToProjectStorage(
                        context = context,
                        projectId = projectId,
                        sourceUri = uri,
                        forcedMediaType = forcedType
                    ) { fileProg ->
                        _uploadProgress.value = ((idx + fileProg) / uris.size.toFloat()).coerceIn(0f, 1f)
                    }
                    val clip = TimelineClip(
                        projectId = projectId,
                        name = probe.displayName,
                        mediaType = probe.mediaType,
                        localUri = probe.localFileUri,
                        mimeType = probe.mimeType,
                        durationMs = probe.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = probe.durationMs,
                        timelineStartMs = if (probe.mediaType in listOf("video", "image")) cursorMs else 0L,
                        orderIndex = nextOrder++
                    )
                    if (probe.mediaType in listOf("video", "image")) {
                        cursorMs += probe.durationMs
                    }
                    val newId = repository.addClip(projectId, clip)
                    if (_selectedClipId.value == null) _selectedClipId.value = newId
                }
                _uploadProgress.value = null
                refreshLocalStorage(context)
                _statusMessage.value = "${uris.size} file(s) added to project."
            } catch (e: CancellationException) {
                _uploadProgress.value = null
                throw e
            } catch (e: Exception) {
                _uploadProgress.value = null
                _statusMessage.value = e.localizedMessage ?: "Media import failed"
            }
        }
    }

    fun replaceClipMedia(context: Context, projectId: String, oldClip: TimelineClip, newUri: Uri) {
        viewModelScope.launch {
            try {
                val probe = MedoMediaHelper.importUriToProjectStorage(context, projectId, newUri)
                repository.updateClip(
                    projectId,
                    oldClip.copy(
                        name = probe.displayName,
                        mediaType = probe.mediaType,
                        localUri = probe.localFileUri,
                        mimeType = probe.mimeType,
                        durationMs = probe.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = probe.durationMs
                    )
                )
                refreshLocalStorage(context)
                _statusMessage.value = "Media replaced."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Replace failed"
            }
        }
    }

    fun addRoyaltyFreeAudio(context: Context, projectId: String, presetName: String) {
        viewModelScope.launch {
            try {
                val probe = MedoMediaHelper.generateRoyaltyFreeAudioAsset(context, projectId, presetName)
                repository.addClip(
                    projectId,
                    TimelineClip(
                        projectId = projectId,
                        name = probe.displayName,
                        mediaType = probe.mediaType,
                        localUri = probe.localFileUri,
                        mimeType = probe.mimeType,
                        durationMs = probe.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = probe.durationMs,
                        orderIndex = activeClips.value.size
                    )
                )
                refreshLocalStorage(context)
                _statusMessage.value = "$presetName added to Audio Track."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Failed to add audio"
            }
        }
    }

    fun updateClip(projectId: String, clip: TimelineClip) {
        viewModelScope.launch {
            try {
                repository.updateClip(projectId, clip)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Clip update failed"
            }
        }
    }

    fun splitClipAtMidpoint(projectId: String, clip: TimelineClip) {
        val len = clip.trimEndMs - clip.trimStartMs
        if (len < 1000L) {
            _statusMessage.value = "Clip is too short to split."
            return
        }
        val mid = clip.trimStartMs + len / 2L
        viewModelScope.launch {
            try {
                repository.updateClip(projectId, clip.copy(trimEndMs = mid))
                repository.addClip(
                    projectId,
                    clip.copy(
                        id = "",
                        name = "${clip.name} (Part 2)",
                        trimStartMs = mid,
                        orderIndex = clip.orderIndex + 1,
                        createdAt = null,
                        updatedAt = null
                    )
                )
                _statusMessage.value = "Clip split into 2 segments."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Split failed"
            }
        }
    }

    fun duplicateClip(projectId: String, clip: TimelineClip) {
        viewModelScope.launch {
            try {
                repository.addClip(
                    projectId,
                    clip.copy(
                        id = "",
                        name = "${clip.name} (Copy)",
                        orderIndex = activeClips.value.size,
                        createdAt = null,
                        updatedAt = null
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Duplicate clip failed"
            }
        }
    }

    fun deleteClip(projectId: String, clipId: String) {
        viewModelScope.launch {
            try {
                repository.deleteClip(projectId, clipId)
                if (_selectedClipId.value == clipId) _selectedClipId.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Delete clip failed"
            }
        }
    }

    fun moveClipOrder(projectId: String, clip: TimelineClip, delta: Int) {
        val current = activeClips.value.toMutableList()
        val idx = current.indexOfFirst { it.id == clip.id }
        val target = idx + delta
        if (idx < 0 || target !in current.indices) return
        val moved = current.removeAt(idx)
        current.add(target, moved)
        viewModelScope.launch {
            try {
                repository.reorderClips(projectId, current)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Reorder failed"
            }
        }
    }

    fun applyTransitionToAll(projectId: String, transitionName: String, durationMs: Long) {
        val clips = activeClips.value
        if (clips.isEmpty()) return
        viewModelScope.launch {
            try {
                clips.filter { it.mediaType in listOf("video", "image") }.forEach { clip ->
                    repository.updateClip(
                        projectId,
                        clip.copy(transitionName = transitionName, transitionDurationMs = durationMs)
                    )
                }
                _statusMessage.value = "$transitionName applied to all scenes."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Transition apply failed"
            }
        }
    }

    fun runAiAutoEdit(
        context: Context,
        projectId: String,
        prompt: String,
        style: String,
        voiceoverTranscript: String,
        onApplied: () -> Unit
    ) {
        val clips = activeClips.value
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Analyzing media, story pacing, and audio...")
            try {
                val plan = aiService.generateAutoEditPlan(
                    context = context,
                    prompt = prompt,
                    style = style,
                    clips = clips,
                    voiceoverTranscript = voiceoverTranscript
                )
                _lastAutoEditPlan.value = plan

                val visualClips = clips.filter { it.mediaType in listOf("video", "image") }
                val audioClips = clips.filter { it.mediaType !in listOf("video", "image") }

                var cursorMs = 0L
                val updatedVisual = mutableListOf<TimelineClip>()
                val generatedOverlays = mutableListOf<TextOverlayItem>()
                val usedIndices = mutableSetOf<Int>()

                plan.scenes.forEachIndexed { order, decision ->
                    val base = visualClips.getOrNull(decision.clipIndex) ?: return@forEachIndexed
                    if (!usedIndices.add(decision.clipIndex)) return@forEachIndexed
                    val dur = if (base.mediaType == "video") {
                        minOf(decision.durationMs, base.durationMs.coerceAtLeast(1500L))
                    } else decision.durationMs

                    updatedVisual.add(
                        base.copy(
                            trimStartMs = 0L,
                            trimEndMs = dur,
                            timelineStartMs = cursorMs,
                            transitionName = decision.transition,
                            filterName = decision.filter,
                            orderIndex = order
                        )
                    )
                    decision.overlayTitle?.let { titleText ->
                        generatedOverlays.add(
                            TextOverlayItem(
                                projectId = projectId,
                                text = titleText.take(120),
                                isTitle = order == 0,
                                fontKey = "space_grotesk",
                                fontSizeSp = if (order == 0) 34.0 else 24.0,
                                colorHex = "#FFFFFF",
                                alignment = "center",
                                animationType = "Glow Reveal",
                                startMs = cursorMs,
                                endMs = cursorMs + minOf(dur, 3500L)
                            )
                        )
                    }
                    cursorMs += dur
                }

                // Append any remaining visual clips that Gemini didn't explicitly enumerate
                visualClips.forEachIndexed { idx, base ->
                    if (idx !in usedIndices) {
                        val dur = (base.trimEndMs - base.trimStartMs).coerceAtLeast(2500L)
                        updatedVisual.add(
                            base.copy(
                                timelineStartMs = cursorMs,
                                orderIndex = updatedVisual.size
                            )
                        )
                        cursorMs += dur
                    }
                }

                // Apply AI Audio Ducking to music tracks
                val duckFactor = (1.0 - (plan.audioDuckingPercent / 100.0)).coerceIn(0.2, 1.0)
                val updatedAudio = audioClips.mapIndexed { idx, a ->
                    a.copy(
                        volume = if (a.mediaType == "music") duckFactor else a.volume,
                        orderIndex = updatedVisual.size + idx
                    )
                }

                repository.applyAiAutoEditUpdates(
                    projectId = projectId,
                    suggestedStyle = plan.suggestedStyle,
                    orderedUpdatedClips = updatedVisual + updatedAudio,
                    generatedOverlays = generatedOverlays
                )
                _aiState.value = AiTaskState.Done(plan.summary)
                onApplied()
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("AI Auto Edit timed out after 60s. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Auto Edit error", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "AI Auto Edit failed.")
            }
        }
    }

    fun generateAiCaptions(
        context: Context,
        projectId: String,
        scriptOrSpeech: String,
        languageCode: String,
        templateStyle: String
    ) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Generating synchronized captions...")
            try {
                val segments = aiService.generateTimedCaptionsFromMediaOrScript(
                    context = context,
                    clips = activeClips.value,
                    scriptOrSpeechText = scriptOrSpeech,
                    languageCode = languageCode,
                    templateStyle = templateStyle
                )
                repository.replaceCaptions(projectId, segments)
                _aiState.value = AiTaskState.Done("Generated ${segments.size} timed captions.")
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Captions generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Auto Captions failed.")
            }
        }
    }

    fun importSubtitlesFromUri(context: Context, projectId: String, uri: Uri, languageCode: String) {
        viewModelScope.launch {
            try {
                val parsed = MedoMediaHelper.parseSubtitleFile(context, uri, languageCode)
                if (parsed.isEmpty()) {
                    _statusMessage.value = "No subtitle entries found in file."
                } else {
                    repository.replaceCaptions(projectId, parsed)
                    _statusMessage.value = "Imported ${parsed.size} subtitle lines."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Subtitle import failed."
            }
        }
    }

    fun saveCaptionSegment(projectId: String, caption: CaptionSegment) {
        viewModelScope.launch {
            try {
                repository.updateCaption(projectId, caption)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Caption save failed"
            }
        }
    }

    fun applyCaptionTemplateToAll(
        projectId: String,
        templateStyle: String,
        fontSizeSp: Double,
        textColorHex: String,
        bgColorHex: String,
        wordHighlight: Boolean
    ) {
        val current = activeCaptions.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            try {
                current.forEach { cap ->
                    repository.updateCaption(
                        projectId,
                        cap.copy(
                            templateStyle = templateStyle,
                            fontSizeSp = fontSizeSp,
                            textColorHex = textColorHex,
                            bgColorHex = bgColorHex,
                            wordHighlight = wordHighlight
                        )
                    )
                }
                _statusMessage.value = "Applied $templateStyle style."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Style apply failed"
            }
        }
    }

    fun deleteCaptionSegment(projectId: String, captionId: String) {
        viewModelScope.launch {
            try {
                repository.deleteCaption(projectId, captionId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Delete caption failed"
            }
        }
    }

    fun translateAllCaptions(projectId: String, targetLanguageCode: String) {
        val current = activeCaptions.value
        if (current.isEmpty()) {
            _aiState.value = AiTaskState.Error("Add or generate captions first before translating.")
            return
        }
        val lang = SupportedLanguages.byCode(targetLanguageCode)
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Translating to ${lang.nativeName}...")
            try {
                val translated = aiService.translateCaptions(current, lang.code, lang.englishName)
                translated.forEach { seg -> repository.updateCaption(projectId, seg) }
                _aiState.value = AiTaskState.Done("Translated ${translated.size} segments to ${lang.nativeName}.")
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Translation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Translation failed.")
            }
        }
    }

    fun translateCustomText(
        rawText: String,
        targetLanguageCode: String,
        onTranslated: (String) -> Unit
    ) {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return
        val lang = SupportedLanguages.byCode(targetLanguageCode)
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Translating text to ${lang.nativeName}...")
            try {
                val dummySegments = lines.mapIndexed { idx, line ->
                    CaptionSegment(
                        text = line,
                        startMs = idx * 2000L,
                        endMs = (idx + 1) * 2000L,
                        orderIndex = idx
                    )
                }
                val translated = aiService.translateCaptions(dummySegments, lang.code, lang.englishName)
                val joined = translated.mapNotNull { it.translatedText?.takeIf { t -> t.isNotBlank() } }.joinToString("\n")
                _aiState.value = AiTaskState.Done("Translated to ${lang.nativeName}.")
                onTranslated(joined)
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Translation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Translation failed.")
            }
        }
    }

    fun saveTextOverlay(projectId: String, overlay: TextOverlayItem) {
        viewModelScope.launch {
            try {
                repository.saveTextOverlay(projectId, overlay)
                _statusMessage.value = "Text overlay saved."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Save text failed"
            }
        }
    }

    fun deleteTextOverlay(projectId: String, overlayId: String) {
        viewModelScope.launch {
            try {
                repository.deleteTextOverlay(projectId, overlayId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusMessage.value = e.localizedMessage ?: "Delete text failed"
            }
        }
    }

    fun synthesizeVoiceoverToTimeline(
        speechEngine: MedoSpeechEngine,
        projectId: String,
        text: String,
        bcp47Tag: String,
        voiceName: String?,
        speechRate: Float,
        pitch: Float
    ) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Synthesizing AI voiceover audio...")
            try {
                val clip = speechEngine.synthesizeToProjectWav(
                    projectId = projectId,
                    text = text,
                    bcp47Tag = bcp47Tag,
                    voiceName = voiceName,
                    speechRate = speechRate,
                    pitch = pitch
                )
                if (clip != null) {
                    repository.addClip(projectId, clip.copy(orderIndex = activeClips.value.size))
                    _aiState.value = AiTaskState.Done("Voiceover saved & added to Audio Track.")
                } else {
                    _aiState.value = AiTaskState.Error("TTS engine could not synthesize this voice/locale on device.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Voice synthesis failed.")
            }
        }
    }

    fun generateAiScript(topic: String, style: String, languageCode: String, dialectLabel: String?, onResult: (String) -> Unit) {
        val lang = SupportedLanguages.byCode(languageCode)
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Writing script in ${lang.nativeName}...")
            try {
                val script = aiService.generateVoiceoverScript(topic, style, lang.englishName, dialectLabel)
                _aiState.value = AiTaskState.Done("Script ready.")
                onResult(script)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Script generation failed.")
            }
        }
    }

    fun runAiVisionTool(context: Context, clip: TimelineClip, mode: String, languageCode: String) {
        val lang = SupportedLanguages.byCode(languageCode)
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Running AI $mode on ${clip.name}...")
            try {
                val result = aiService.analyzeProjectMedia(context, clip, mode, lang.englishName)
                _aiState.value = AiTaskState.Done(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun askVideoAssistant(prompt: String, languageCode: String) {
        val lang = SupportedLanguages.byCode(languageCode)
        val proj = activeProject.value
        val ctxSummary = "Project: ${proj?.title ?: "None"}, Style: ${proj?.style ?: "N/A"}, Clips: ${activeClips.value.size}, Captions: ${activeCaptions.value.size}"
        viewModelScope.launch {
            _aiState.value = AiTaskState.Running("Thinking...")
            try {
                aiService.streamVideoAssistant(prompt, ctxSummary, lang.englishName).collect { partial ->
                    _aiState.value = AiTaskState.Streaming(partial)
                }
                val final = (_aiState.value as? AiTaskState.Streaming)?.text ?: ""
                _aiState.value = AiTaskState.Done(final)
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Assistant timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Assistant failed.")
            }
        }
    }

    @OptIn(UnstableApi::class)
    fun startRealExport(
        context: Context,
        project: VideoProject,
        settings: ExportSettings
    ) {
        _exportState.value = ExportTaskState.Exporting(1)
        activeTransformer?.cancel()
        activeTransformer = MedoVideoEngine.startExport(
            context = context,
            project = project,
            clips = activeClips.value,
            captions = activeCaptions.value,
            overlays = activeTextOverlays.value,
            settings = settings,
            onProgress = { pct ->
                _exportState.value = ExportTaskState.Exporting(pct)
            },
            onCompleted = { file, _ ->
                if (!file.exists() || file.length() <= 0L) {
                    _exportState.value = ExportTaskState.Error("Export finished but output file was not found.")
                    return@startExport
                }
                val galleryUri = MedoVideoEngine.saveVideoToGallery(context, file, project.title)
                _exportState.value = ExportTaskState.Completed(file, file.length(), galleryUri)
                viewModelScope.launch {
                    try {
                        repository.updateProject(
                            project.copy(
                                status = "exported",
                                resolutionLabel = settings.resolution,
                                fps = settings.fps,
                                aspectRatio = settings.aspectRatio
                            )
                        )
                        refreshLocalStorage(context)
                    } catch (_: Exception) {
                    }
                }
            },
            onError = { msg ->
                _exportState.value = ExportTaskState.Error(msg)
            }
        )
    }

    @OptIn(UnstableApi::class)
    fun cancelExport() {
        activeTransformer?.cancel()
        activeTransformer = null
        _exportState.value = ExportTaskState.Idle
    }

    suspend fun exportBackupJson(projectId: String): String =
        repository.exportProjectBackupJson(projectId)

    suspend fun deleteAccountAndData(context: Context) {
        repository.deleteAllUserData()
        File(context.filesDir, "media").deleteRecursively()
        File(context.filesDir, "exports").deleteRecursively()
        context.cacheDir?.deleteRecursively()
    }

    private fun handleFlowException(tag: String, error: Throwable) {
        val fsErr = unwrapFirestore(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "$tag error", fsErr ?: error)
    }

    private fun unwrapFirestore(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
