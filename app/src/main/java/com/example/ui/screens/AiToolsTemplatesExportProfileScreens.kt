package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.MedoTemplatesCatalog
import com.example.data.model.ExportSettings
import com.example.data.model.TimelineClip
import com.example.data.model.UserProfile
import com.example.data.model.VideoProject
import com.example.data.model.VideoTemplate
import com.example.engine.MedoSpeechEngine
import com.example.engine.MedoVideoEngine
import com.example.localization.LocalAppStrings
import com.example.localization.LocalLanguageCode
import com.example.localization.SupportedLanguages
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.ObsidianCharcoal
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.ExportTaskState
import kotlinx.coroutines.launch
import java.io.File

private data class AiToolItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiToolsHubScreen(
    project: VideoProject?,
    clips: List<TimelineClip>,
    aiState: AiTaskState,
    onEnsureDefaultProject: suspend () -> String,
    onOpenAiAutoEdit: (String) -> Unit,
    onOpenAiVoice: (String) -> Unit,
    onOpenCaptions: (String) -> Unit,
    onOpenAiTranslation: (String) -> Unit,
    onOpenAudioStudio: (String) -> Unit,
    onOpenEditorTool: (String, String) -> Unit,
    onRunAiVisionTool: (TimelineClip, String) -> Unit,
    onAskVideoAssistant: (String) -> Unit,
    onGenerateAiScript: (topic: String, style: String, onResult: (String) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val currentLangCode = LocalLanguageCode.current
    val scope = rememberCoroutineScope()

    var showAssistantSheet by remember { mutableStateOf(false) }
    var assistantPrompt by remember { mutableStateOf("") }
    var showScriptDialog by remember { mutableStateOf(false) }
    var scriptTopic by remember { mutableStateOf("") }
    var scriptResult by remember { mutableStateOf("") }
    var showSttDialog by remember { mutableStateOf(false) }
    var sttTranscript by remember { mutableStateOf("") }
    var sttListening by remember { mutableStateOf(false) }

    val speechEngine = remember { MedoSpeechEngine(context) }
    DisposableEffect(Unit) {
        onDispose { speechEngine.shutdown() }
    }
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            sttListening = true
            speechEngine.startSpeechRecognition(
                bcp47Tag = currentLangCode,
                onResultText = {
                    sttTranscript = it
                    sttListening = false
                },
                onError = { sttListening = false }
            )
        }
    }

    val tools = remember(strings) {
        listOf(
            AiToolItem("auto_edit", strings.aiAutoEdit, "Story-aware scene pacing & sync", Icons.Default.AutoAwesome, AuroraCyan),
            AiToolItem("ai_voice", strings.aiVoice, "50-language TTS narration", Icons.Default.RecordVoiceOver, AuroraViolet),
            AiToolItem("captions", strings.captionsStudio, "9 templates, SRT/VTT & burn-in", Icons.Default.ClosedCaption, AuroraCyan),
            AiToolItem("translate", strings.aiTranslation, "Translate captions in 50 languages", Icons.Default.Translate, SuccessMint),
            AiToolItem("stt", "Speech-to-Text", "Live microphone dictation", Icons.Default.Mic, AuroraCyan),
            AiToolItem("scene", "AI Scene Detection", "Shot & cut analysis via Gemini", Icons.Default.MovieFilter, AuroraViolet),
            AiToolItem("image_analysis", "AI Image Analysis", "Composition, lighting & palette", Icons.Default.ImageSearch, AuroraCyan),
            AiToolItem("reframe", "Smart Reframing", "9:16, 16:9 & 1:1 subject framing", Icons.Default.Crop, SuccessMint),
            AiToolItem("script", "AI Script Assistant", "Generate narration & hooks", Icons.Default.Psychology, AuroraViolet),
            AiToolItem("assistant", "AI Video Assistant", "Streaming Gemini editing coach", Icons.Default.SmartToy, AuroraCyan),
            AiToolItem("audio_enhance", "AI Audio Enhancement", "Ducking, noise clean & EQ", Icons.Default.GraphicEq, AuroraViolet),
            AiToolItem("bg_remove", "Background Removal", "Chroma key & layer isolation", Icons.Default.FilterBAndW, SuccessMint),
            AiToolItem("color_enhance", "AI Video Enhancement", "Color grading & 13 filters", Icons.Default.ColorLens, AuroraCyan)
        )
    }

    val firstVisualClip = remember(clips) { clips.firstOrNull { it.mediaType in listOf("video", "image") } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(strings.aiTools, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(strings.freeAllToolsUnlocked, style = MaterialTheme.typography.bodySmall, color = SuccessMint)
            }
        }

        if (aiState is AiTaskState.Running || aiState is AiTaskState.Streaming || aiState is AiTaskState.Done || aiState is AiTaskState.Error) {
            item {
                LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (aiState) {
                            is AiTaskState.Running -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = AuroraCyan)
                                    Text(aiState.label, color = AuroraCyan)
                                }
                            }
                            is AiTaskState.Streaming -> {
                                Text("MEDO AI Assistant", style = MaterialTheme.typography.labelMedium, color = AuroraCyan)
                                Text(aiState.text, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                            is AiTaskState.Done -> {
                                Text("AI Result", style = MaterialTheme.typography.labelMedium, color = SuccessMint)
                                Text(aiState.message, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                            }
                            is AiTaskState.Error -> {
                                Text(aiState.message, color = DangerCoral, style = MaterialTheme.typography.bodySmall)
                            }
                            else -> {}
                        }
                    }
                }
            }
        }

        items(tools, key = { it.id }) { tool ->
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .testTag("ai_tool_${tool.id}"),
                shape = RoundedCornerShape(20.dp),
                onClick = {
                    scope.launch {
                        val pid = project?.id?.takeIf { it.isNotBlank() } ?: onEnsureDefaultProject()
                        when (tool.id) {
                            "auto_edit" -> onOpenAiAutoEdit(pid)
                            "ai_voice" -> onOpenAiVoice(pid)
                            "captions" -> onOpenCaptions(pid)
                            "translate" -> onOpenAiTranslation(pid)
                            "audio_enhance" -> onOpenAudioStudio(pid)
                            "bg_remove" -> onOpenEditorTool(pid, "color")
                            "color_enhance" -> onOpenEditorTool(pid, "effects")
                            "stt" -> showSttDialog = true
                            "script" -> showScriptDialog = true
                            "assistant" -> showAssistantSheet = true
                            "scene" -> firstVisualClip?.let { onRunAiVisionTool(it, "scene") }
                                ?: onOpenEditorTool(pid, "basic")
                            "image_analysis" -> firstVisualClip?.let { onRunAiVisionTool(it, "image") }
                                ?: onOpenEditorTool(pid, "effects")
                            "reframe" -> firstVisualClip?.let { onRunAiVisionTool(it, "reframe") }
                                ?: onOpenEditorTool(pid, "basic")
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tool.accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(tool.icon, contentDescription = tool.title, tint = tool.accent)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tool.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Text("FREE", style = MaterialTheme.typography.labelSmall, color = SuccessMint)
                }
            }
        }
    }

    if (showAssistantSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAssistantSheet = false },
            containerColor = ObsidianCharcoal,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("MEDO AI Video Assistant", style = MaterialTheme.typography.titleLarge, color = AuroraCyan)
                OutlinedTextField(
                    value = assistantPrompt,
                    onValueChange = { assistantPrompt = it },
                    label = { Text("Ask for editing, pacing, lighting, or hook advice...", color = TextSecondary) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )
                Button(
                    onClick = {
                        if (assistantPrompt.isNotBlank()) onAskVideoAssistant(assistantPrompt)
                    },
                    enabled = assistantPrompt.isNotBlank() && aiState !is AiTaskState.Running,
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ask Gemini Assistant", fontWeight = FontWeight.Bold)
                }
                when (aiState) {
                    is AiTaskState.Streaming -> Text(aiState.text, color = TextPrimary)
                    is AiTaskState.Done -> Text(aiState.message, color = SuccessMint)
                    is AiTaskState.Error -> Text(aiState.message, color = DangerCoral)
                    else -> {}
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showScriptDialog) {
        AlertDialog(
            onDismissRequest = { showScriptDialog = false },
            containerColor = ObsidianElevated,
            title = { Text("AI Script Assistant", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = scriptTopic,
                        onValueChange = { scriptTopic = it },
                        label = { Text("Enter video topic or idea", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    if (scriptResult.isNotBlank()) {
                        Text(scriptResult, color = SuccessMint, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (scriptTopic.isNotBlank()) {
                        onGenerateAiScript(scriptTopic, project?.style ?: "Cinematic") { scriptResult = it }
                    }
                }) { Text("Generate", color = AuroraCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showScriptDialog = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    if (showSttDialog) {
        AlertDialog(
            onDismissRequest = { showSttDialog = false },
            containerColor = ObsidianElevated,
            title = { Text("Speech-to-Text Dictation", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (sttListening) "Listening..." else sttTranscript.ifBlank { "Tap Start Mic to transcribe speech in your language." },
                        color = if (sttListening) AuroraCyan else TextPrimary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        sttListening = true
                        speechEngine.startSpeechRecognition(
                            bcp47Tag = currentLangCode,
                            onResultText = {
                                sttTranscript = it
                                sttListening = false
                            },
                            onError = { sttListening = false }
                        )
                    } else {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }) { Text("Start Mic", color = AuroraCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showSttDialog = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

@Composable
fun TemplatesScreen(
    onUseTemplate: suspend (VideoTemplate) -> String,
    onOpenUpload: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var creatingId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(strings.templates, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("11 Free Editable Studio Templates · Zero Watermarks", style = MaterialTheme.typography.bodySmall, color = SuccessMint)
            }
        }

        items(MedoTemplatesCatalog.templates, key = { it.id }) { template ->
            LiquidGlassCard(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 64.dp, height = 76.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(template.accentHex).copy(alpha = 0.7f), AuroraViolet.copy(alpha = 0.5f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(template.aspectRatio, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(template.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = "${template.category} · ${template.style} · ${template.transition}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Captions: ${template.captionStyle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraCyan
                        )
                    }
                    Button(
                        onClick = {
                            creatingId = template.id
                            scope.launch {
                                val pid = onUseTemplate(template)
                                creatingId = null
                                onOpenUpload(pid)
                            }
                        },
                        enabled = creatingId == null,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("use_template_${template.id}")
                    ) {
                        if (creatingId == template.id) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ObsidianVoid)
                        } else {
                            Text("Use Free", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportStudioScreen(
    project: VideoProject?,
    clips: List<TimelineClip>,
    exportState: ExportTaskState,
    onStartExport: (VideoProject, ExportSettings) -> Unit,
    onCancelExport: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var resolution by remember(project?.resolutionLabel) { mutableStateOf(project?.resolutionLabel ?: "4K") }
    var codec by remember { mutableStateOf("H.264") }
    var fps by remember(project?.fps) { mutableIntStateOf(project?.fps ?: 30) }
    var aspectRatio by remember(project?.aspectRatio) { mutableStateOf(project?.aspectRatio ?: "16:9") }
    var bitrateMbps by remember { mutableFloatStateOf(35f) }
    var audioBitrateKbps by remember { mutableIntStateOf(256) }
    var burnInCaptions by remember { mutableStateOf(true) }

    val hevcSupported = remember { MedoVideoEngine.isHevcSupported() }
    val currentSettings = ExportSettings(
        resolution = resolution,
        codec = codec,
        fps = fps,
        aspectRatio = aspectRatio,
        videoBitrateMbps = bitrateMbps,
        audioBitrateKbps = audioBitrateKbps,
        burnInCaptions = burnInCaptions
    )
    val capability = remember(clips, resolution, aspectRatio) {
        MedoVideoEngine.evaluateResolutionIntegrity(context, clips, currentSettings)
    }

    val durationSec = ((project?.durationMs ?: 0L) / 1000.0).coerceAtLeast(1.0)
    val estimatedBytes = ((bitrateMbps * 1_000_000.0 / 8.0) * durationSec).toLong()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(strings.exportStudio, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("100% Free · No Watermark · Hardware Media3 MP4 Export", style = MaterialTheme.typography.bodySmall, color = SuccessMint)
            }
        }

        // True 4K Integrity Card
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (capability.clampedForIntegrity) Icons.Default.HighQuality else Icons.Default.Verified,
                            contentDescription = null,
                            tint = if (capability.clampedForIntegrity) WarningAmber else SuccessMint
                        )
                        Text(
                            text = "Output: ${capability.effectiveWidth} × ${capability.effectiveHeight} · $fps FPS",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    if (capability.clampedForIntegrity) {
                        Text(
                            text = strings.resolutionWarning4k,
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    } else if (resolution == "4K") {
                        Text(
                            text = "True 4K UHD verified from source media.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessMint
                        )
                    }
                    Text(
                        text = "Estimated size: ${Formatter.formatShortFileSize(context, estimatedBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Export Parameters
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Resolution", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.resolutions) { res ->
                            FilterChip(
                                selected = resolution == res,
                                onClick = { resolution = res },
                                label = { Text(res) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraCyan.copy(alpha = 0.28f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("Codec", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = codec == "H.264", onClick = { codec = "H.264" }, label = { Text("MP4 (H.264)") })
                        FilterChip(
                            selected = codec == "H.265 / HEVC",
                            onClick = { if (hevcSupported) codec = "H.265 / HEVC" },
                            enabled = hevcSupported,
                            label = { Text(if (hevcSupported) "HEVC (H.265)" else "HEVC (Unsupported)") }
                        )
                    }

                    Text("Frame Rate", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.frameRates) { rate ->
                            FilterChip(selected = fps == rate, onClick = { fps = rate }, label = { Text("$rate FPS") })
                        }
                    }

                    Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.aspectRatios) { ratio ->
                            FilterChip(selected = aspectRatio == ratio, onClick = { aspectRatio = ratio }, label = { Text(ratio) })
                        }
                    }

                    Text("Video Bitrate: ${bitrateMbps.toInt()} Mbps", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Slider(value = bitrateMbps, onValueChange = { bitrateMbps = it }, valueRange = 5f..60f)

                    Text("Audio Quality", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(128, 192, 256, 320).forEach { kbps ->
                            FilterChip(selected = audioBitrateKbps == kbps, onClick = { audioBitrateKbps = kbps }, label = { Text("${kbps}k") })
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.burnInCaptions, color = TextPrimary)
                        Switch(checked = burnInCaptions, onCheckedChange = { burnInCaptions = it })
                    }
                }
            }
        }

        // Export Progress / Trigger / Share
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (exportState) {
                        is ExportTaskState.Exporting -> {
                            Text("Rendering MP4... ${exportState.progressPercent}%", color = AuroraCyan, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(
                                progress = { exportState.progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                                color = AuroraCyan
                            )
                            OutlinedButton(onClick = onCancelExport, modifier = Modifier.fillMaxWidth()) {
                                Text(strings.cancel, color = DangerCoral)
                            }
                        }
                        is ExportTaskState.Completed -> {
                            Text(
                                text = "Export Complete · ${Formatter.formatShortFileSize(context, exportState.fileSizeBytes)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = SuccessMint
                            )
                            if (exportState.galleryUri != null) {
                                Text("Saved to Movies/MEDO_AI gallery", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        if (!exportState.file.exists() || exportState.file.length() <= 0L) {
                                            Toast.makeText(context, strings.missingLocalFileHint, Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        val shareUri = FileProvider.getUriForFile(
                                            context,
                                            "${BuildConfig.APPLICATION_ID}.fileprovider",
                                            exportState.file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, shareUri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share MEDO AI Video"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("share_exported_video_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share MP4", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        is ExportTaskState.Error -> {
                            Text(exportState.message, color = DangerCoral, style = MaterialTheme.typography.bodySmall)
                        }
                        else -> {}
                    }

                    if (exportState !is ExportTaskState.Exporting) {
                        Button(
                            onClick = { project?.let { onStartExport(it, currentSettings) } },
                            enabled = project != null && clips.any { it.mediaType in listOf("video", "image") },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_real_export_btn")
                        ) {
                            Icon(Icons.Default.HighQuality, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.exportVideoNow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    projectCount: Int,
    localStorageBytes: Long,
    onUpdateProfileName: (String) -> Unit,
    onShareApp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onOpenStorage: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showEditName by remember { mutableStateOf(false) }
    var nameInput by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "MEDO Creator") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(AuroraCyan.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile!!.photoUrl,
                                contentDescription = profile.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.Person, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(32.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.displayName?.ifBlank { "MEDO Creator" } ?: "MEDO Creator", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("$projectCount Projects · ${Formatter.formatShortFileSize(context, localStorageBytes)} · 100% Free", style = MaterialTheme.typography.labelSmall, color = SuccessMint)
                    }
                    IconButton(onClick = { showEditName = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Name", tint = AuroraCyan)
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileMenuRow(Icons.Default.Share, strings.shareApp, strings.openInChrome, onShareApp)
                ProfileMenuRow(Icons.Default.Language, strings.languageSettings, SupportedLanguages.byCode(LocalLanguageCode.current).nativeName, onOpenLanguageSettings)
                ProfileMenuRow(Icons.Default.Storage, strings.storageManagement, Formatter.formatShortFileSize(context, localStorageBytes), onOpenStorage)
                ProfileMenuRow(Icons.Default.Security, strings.settings, "Privacy, Cloud Sync & Preferences", onOpenSettings)
            }
        }

        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AuroraCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.signOut, color = TextPrimary)
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_delete_account_btn")
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = DangerCoral)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.deleteAccountData, color = DangerCoral)
                }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = ObsidianElevated,
            title = { Text("Edit Profile Name", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfileName(nameInput)
                    showEditName = false
                }) { Text(strings.save, color = AuroraCyan) }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianElevated,
            title = { Text(strings.confirmDelete, color = DangerCoral) },
            text = { Text("This permanently deletes your cloud projects, local media files, and profile.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }) { Text(strings.delete, color = DangerCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = title, tint = AuroraCyan)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
fun SettingsScreen(
    onShareApp: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onOpenStorage: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    var cloudSyncEnabled by remember { mutableStateOf(true) }
    var privacyMaskEmails by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(strings.settings, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Account, Privacy, Sync & Localization", style = MaterialTheme.typography.bodySmall, color = AuroraCyan)
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cloud Project Sync (Firestore)", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("Automatically sync edits, timelines & captions per account", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = cloudSyncEnabled, onCheckedChange = { cloudSyncEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Zero-Watermark & 100% Free Guarantee", color = SuccessMint, style = MaterialTheme.typography.titleSmall)
                            Text("No subscriptions, no paywalls, full 4K exports", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessMint)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Strict Owner-Only Data Isolation", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("Zero-trust security rules protect all user assets", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = privacyMaskEmails, onCheckedChange = { privacyMaskEmails = it })
                    }
                }
            }
        }

        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileMenuRow(Icons.Default.Share, strings.shareApp, strings.openInChrome, onShareApp)
                ProfileMenuRow(Icons.Default.Language, strings.languageSettings, "50 Languages + RTL", onOpenLanguageSettings)
                ProfileMenuRow(Icons.Default.Storage, strings.storageManagement, "Media, Cache & Exports", onOpenStorage)
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(strings.signOut, color = TextPrimary)
                }
                OutlinedButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(strings.deleteAccountData, color = DangerCoral)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ObsidianElevated,
            title = { Text(strings.confirmDelete, color = DangerCoral) },
            text = { Text("Delete all projects, captions, local media, and your profile?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAccount()
                }) { Text(strings.delete, color = DangerCoral) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

@Composable
fun LanguageSettingsScreen(
    currentLangCode: String,
    onSelectLanguage: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) SupportedLanguages.all
        else SupportedLanguages.all.filter {
            it.nativeName.contains(query, true) ||
                it.englishName.contains(query, true) ||
                it.code.contains(query, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.languageSettings, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AuroraCyan) },
                    label = { Text("Search 50 languages...", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("language_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                )
            }
        }

        items(filtered, key = { it.code }) { lang ->
            val selected = lang.code.equals(currentLangCode, ignoreCase = true)
            LiquidGlassCard(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().testTag("lang_item_${lang.code}"),
                shape = RoundedCornerShape(16.dp),
                highlighted = selected,
                onClick = { onSelectLanguage(lang.code) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${lang.number}. ${lang.nativeName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = "${lang.englishName} (${lang.code})" + if (lang.isRtl) " · RTL" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (selected) {
                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = AuroraCyan)
                    }
                }
            }
        }
    }
}

@Composable
fun StorageManagementScreen(
    localStorageBytes: Long,
    onClearCache: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    fun dirBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    val mediaBytes = remember(localStorageBytes) { dirBytes(File(context.filesDir, "media")) }
    val exportsBytes = remember(localStorageBytes) { dirBytes(File(context.filesDir, "exports")) }
    val cacheBytes = remember(localStorageBytes) { dirBytes(context.cacheDir) }
    val freeBytes = remember(localStorageBytes) {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes
        } catch (_: Exception) {
            0L
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Text(strings.storageManagement, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("${strings.storageUsed}: ${Formatter.formatShortFileSize(context, localStorageBytes)} · ${strings.storageAvailable}: ${Formatter.formatShortFileSize(context, freeBytes)}", style = MaterialTheme.typography.bodySmall, color = AuroraCyan)
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StorageRow("Imported Project Media", Formatter.formatShortFileSize(context, mediaBytes))
                    StorageRow("Rendered MP4 Exports", Formatter.formatShortFileSize(context, exportsBytes))
                    StorageRow("Temporary Cache", Formatter.formatShortFileSize(context, cacheBytes))
                    StorageRow("Device Available Space", Formatter.formatShortFileSize(context, freeBytes))
                }
            }
        }

        item {
            Button(
                onClick = onClearCache,
                colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().height(52.dp).testTag("clear_cache_btn")
            ) {
                Text("Clear Cache & Temporary Exports", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StorageRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
    }
}
