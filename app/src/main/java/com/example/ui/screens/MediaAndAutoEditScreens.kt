package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.example.data.MedoTemplatesCatalog
import com.example.data.model.AiAutoEditPlan
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.MedoMediaHelper
import com.example.engine.MedoSpeechEngine
import com.example.localization.LocalAppStrings
import com.example.localization.LocalLanguageCode
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AiTaskState
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun UploadMediaScreen(
    project: VideoProject?,
    clips: List<TimelineClip>,
    uploadProgress: Float?,
    onEnsureDefaultProject: suspend () -> String,
    onImportVisualMedia: (String, List<Uri>) -> Unit,
    onImportAudioMedia: (String, List<Uri>, String) -> Unit,
    onImportSubtitles: (String, Uri) -> Unit,
    onAddRoyaltyFreeAudio: (String, String) -> Unit,
    onReplaceClip: (String, TimelineClip, Uri) -> Unit,
    onMoveClip: (String, TimelineClip, Int) -> Unit,
    onDeleteClip: (String, String) -> Unit,
    onOpenAiAutoEdit: (String) -> Unit,
    onOpenVideoEditor: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingAudioType by remember { mutableStateOf("audio") }
    var replacingClip by remember { mutableStateOf<TimelineClip?>(null) }

    val visualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val pid = project?.id?.takeIf { it.isNotBlank() } ?: onEnsureDefaultProject()
                onImportVisualMedia(pid, uris)
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val pid = project?.id?.takeIf { it.isNotBlank() } ?: onEnsureDefaultProject()
                onImportAudioMedia(pid, uris, pendingAudioType)
            }
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val pid = project?.id?.takeIf { it.isNotBlank() } ?: onEnsureDefaultProject()
                onImportSubtitles(pid, uri)
            }
        }
    }

    val replacePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = replacingClip
        val pid = project?.id
        if (uri != null && target != null && !pid.isNullOrBlank()) {
            onReplaceClip(pid, target, uri)
        }
        replacingClip = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(
                    text = strings.uploadMedia,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = project?.title ?: strings.createNewProject,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuroraCyan
                )
            }
        }

        if (uploadProgress != null) {
            item {
                LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Importing media... ${(uploadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = AuroraCyan
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { uploadProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = AuroraCyan
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pick_photos_videos_button")
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.addPhotosVideos, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pendingAudioType = "voiceover"
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.weight(1f).testTag("pick_voiceover_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voiceover", color = TextPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                pendingAudioType = "music"
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            modifier = Modifier.weight(1f).testTag("pick_music_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = AuroraViolet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Music / SFX", color = TextPrimary, maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { subtitlePicker.launch(arrayOf("text/*", "application/x-subrip", "*/*")) },
                        modifier = Modifier.fillMaxWidth().testTag("import_subtitles_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.ClosedCaption, contentDescription = null, tint = AuroraCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.importSubtitles, color = TextPrimary)
                    }
                }
            }
        }

        // Royalty-free built-in music & SFX presets
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(
                    text = "Licensed Royalty-Free Audio & SFX",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                val presets = listOf(
                    "Cinematic Ambient Pad",
                    "Lo-Fi Chill Pulse",
                    "Sub Bass Impact",
                    "Glass Whoosh Transition"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                scope.launch {
                                    val pid = project?.id?.takeIf { it.isNotBlank() } ?: onEnsureDefaultProject()
                                    onAddRoyaltyFreeAudio(pid, preset)
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp)) },
                            label = { Text(preset) },
                            colors = FilterChipDefaults.filterChipColors(labelColor = TextPrimary)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Project Media (${clips.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            )
        }

        items(clips, key = { it.id }) { clip ->
            val isSourceAvailable = remember(clip.localUri) {
                MedoMediaHelper.isClipSourceAvailable(context, clip.localUri)
            }
            LiquidGlassCard(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x22FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSourceAvailable && clip.mediaType in listOf("image", "video")) {
                            AsyncImage(
                                model = clip.localUri.toUri(),
                                contentDescription = clip.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AudioFile,
                                contentDescription = null,
                                tint = if (isSourceAvailable) AuroraCyan else WarningAmber
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = clip.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${clip.mediaType.uppercase(Locale.US)} · ${(clip.durationMs / 1000.0).let { String.format(Locale.US, "%.1fs", it) }} · ${clip.mimeType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                        if (!isSourceAvailable) {
                            Text(
                                text = strings.missingLocalFileHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = { project?.id?.let { onMoveClip(it, clip, -1) } }) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = TextSecondary)
                        }
                        IconButton(onClick = { project?.id?.let { onMoveClip(it, clip, 1) } }) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = TextSecondary)
                        }
                        if (clip.mediaType in listOf("image", "video")) {
                            IconButton(onClick = {
                                replacingClip = clip
                                replacePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            }) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Replace", tint = AuroraCyan)
                            }
                        }
                        IconButton(onClick = { project?.id?.let { onDeleteClip(it, clip.id) } }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = DangerCoral)
                        }
                    }
                }
            }
        }

        if (project != null && clips.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenAiAutoEdit(project.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("upload_to_auto_edit_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiAutoEdit, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onOpenVideoEditor(project.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("upload_to_editor_button")
                    ) {
                        Text(strings.videoEditor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AiAutoEditScreen(
    project: VideoProject?,
    clips: List<TimelineClip>,
    aiState: AiTaskState,
    lastPlan: AiAutoEditPlan?,
    onRunAiAutoEdit: (projectId: String, prompt: String, style: String, voiceoverText: String, onDone: () -> Unit) -> Unit,
    onOpenUpload: (String) -> Unit,
    onOpenEditor: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val langCode = LocalLanguageCode.current

    var prompt by remember {
        mutableStateOf("Create a cinematic story arc: open with wide establishing visuals, build emotional momentum during the middle, and finish with a bold climax.")
    }
    var selectedStyle by remember(project?.style) { mutableStateOf(project?.style ?: "Cinematic") }
    var voiceoverText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val speechEngine = remember { MedoSpeechEngine(context) }
    DisposableEffect(Unit) {
        onDispose { speechEngine.shutdown() }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isListening = true
            speechEngine.startSpeechRecognition(
                bcp47Tag = langCode,
                onResultText = { text ->
                    voiceoverText = text
                    isListening = false
                },
                onError = { isListening = false }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(
                    text = strings.aiAutoEdit,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Semantic scene ordering, voiceover sync, transitions, filters & audio ducking powered by Gemini",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        if (clips.none { it.mediaType in listOf("video", "image") } && project != null) {
            item {
                LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Add photos or video clips first so AI Auto Edit can inspect and sequence them.",
                            color = TextPrimary
                        )
                        Button(
                            onClick = { onOpenUpload(project.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid)
                        ) {
                            Text(strings.uploadMedia, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text(strings.describeVideoPrompt, color = TextSecondary) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("auto_edit_prompt_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AuroraCyan
                        )
                    )

                    Text(strings.selectVideoStyle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.videoStyles) { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(style) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = voiceoverText,
                        onValueChange = { voiceoverText = it },
                        label = { Text("Voiceover Script / Spoken Context (Optional)", color = TextSecondary) },
                        trailingIcon = {
                            IconButton(onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    isListening = true
                                    speechEngine.startSpeechRecognition(
                                        bcp47Tag = langCode,
                                        onResultText = {
                                            voiceoverText = it
                                            isListening = false
                                        },
                                        onError = { isListening = false }
                                    )
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = "Dictate voiceover",
                                    tint = if (isListening) SuccessMint else AuroraCyan
                                )
                            }
                        },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AuroraCyan
                        )
                    )

                    val running = aiState is AiTaskState.Running
                    Button(
                        onClick = {
                            project?.id?.let { pid ->
                                onRunAiAutoEdit(pid, prompt, selectedStyle, voiceoverText) {
                                    onOpenEditor(pid)
                                }
                            }
                        },
                        enabled = !running && project != null && clips.any { it.mediaType in listOf("video", "image") },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("run_ai_auto_edit_button")
                    ) {
                        if (running) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianVoid)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text((aiState as AiTaskState.Running).label)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.generateAutoEdit, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (aiState is AiTaskState.Error) {
                        Text(aiState.message, color = DangerCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (lastPlan != null) {
            item {
                LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI Edit Plan · ${lastPlan.suggestedStyle}", style = MaterialTheme.typography.titleMedium, color = AuroraCyan)
                        Text(lastPlan.summary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text("Audio Ducking: ${lastPlan.audioDuckingPercent}%", style = MaterialTheme.typography.labelSmall, color = SuccessMint)
                        lastPlan.scenes.forEachIndexed { idx, scene ->
                            Text(
                                text = "${idx + 1}. ${scene.clipName} (${scene.durationMs / 1000}s) · ${scene.transition} · ${scene.filter}\n    ${scene.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
