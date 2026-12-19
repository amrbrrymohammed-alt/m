package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.MedoTemplatesCatalog
import com.example.data.model.CaptionSegment
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.MedoMediaHelper
import com.example.engine.MedoSpeechEngine
import com.example.engine.TtsVoiceOption
import com.example.localization.LocalAppStrings
import com.example.localization.LocalLanguageCode
import com.example.localization.SupportedLanguages
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GlassRimCyan
import com.example.ui.theme.ObsidianCharcoal
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AiTaskState
import kotlinx.coroutines.launch

@Composable
fun CaptionsStudioScreen(
    project: VideoProject?,
    captions: List<CaptionSegment>,
    aiState: AiTaskState,
    onGenerateAiCaptions: (projectId: String, script: String, langCode: String, templateStyle: String) -> Unit,
    onImportSubtitles: (projectId: String, uri: Uri, langCode: String) -> Unit,
    onSaveCaption: (projectId: String, caption: CaptionSegment) -> Unit,
    onDeleteCaption: (projectId: String, captionId: String) -> Unit,
    onApplyTemplateToAll: (projectId: String, templateStyle: String, fontSizeSp: Double, textColorHex: String, bgColorHex: String, wordHighlight: Boolean) -> Unit,
    onOpenAiTranslation: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLangCode = LocalLanguageCode.current
    val context = LocalContext.current

    var scriptOrSpeech by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf("Modern Captions") }
    var fontSizeSp by remember { mutableFloatStateOf(22f) }
    var wordHighlight by remember { mutableStateOf(true) }
    var textColorHex by remember { mutableStateOf("#FFFFFF") }
    var bgColorHex by remember { mutableStateOf("#88090B14") }
    var editingCaption by remember { mutableStateOf<CaptionSegment?>(null) }
    var isListening by remember { mutableStateOf(false) }

    val speechEngine = remember { MedoSpeechEngine(context) }
    DisposableEffect(Unit) {
        onDispose { speechEngine.shutdown() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isListening = true
            speechEngine.startSpeechRecognition(
                bcp47Tag = currentLangCode,
                onResultText = {
                    scriptOrSpeech = it
                    isListening = false
                },
                onError = { isListening = false }
            )
        }
    }

    val srtImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && project != null) {
            onImportSubtitles(project.id, uri, currentLangCode)
        }
    }

    val exportSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip")
    ) { uri ->
        if (uri != null) {
            try {
                val content = MedoMediaHelper.formatAsSrt(captions)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                    ?: Toast.makeText(context, "Unable to write SRT file.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.localizedMessage ?: "Export SRT failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val exportVttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vtt")
    ) { uri ->
        if (uri != null) {
            try {
                val content = MedoMediaHelper.formatAsVtt(captions)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                    ?: Toast.makeText(context, "Unable to write VTT file.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.localizedMessage ?: "Export VTT failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.captionsStudio, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(
                        text = project?.title ?: "No active project",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuroraCyan
                    )
                }
                if (project != null) {
                    OutlinedButton(
                        onClick = { onOpenAiTranslation(project.id) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("captions_translate_nav_btn")
                    ) {
                        Icon(Icons.Default.Translate, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.translateCaptions, color = TextPrimary)
                    }
                }
            }
        }

        // Auto Captions + Speech-to-Text Card
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Auto Captions & Speech-to-Text", style = MaterialTheme.typography.titleMedium, color = AuroraCyan)

                    OutlinedTextField(
                        value = scriptOrSpeech,
                        onValueChange = { scriptOrSpeech = it },
                        label = { Text("Speak, paste script, or leave empty to transcribe project audio", color = TextSecondary) },
                        minLines = 2,
                        trailingIcon = {
                            IconButton(onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    isListening = true
                                    speechEngine.startSpeechRecognition(
                                        bcp47Tag = currentLangCode,
                                        onResultText = {
                                            scriptOrSpeech = it
                                            isListening = false
                                        },
                                        onError = { isListening = false }
                                    )
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }) {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = "Dictate speech",
                                    tint = if (isListening) SuccessMint else AuroraCyan
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("captions_script_input"),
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
                                onGenerateAiCaptions(pid, scriptOrSpeech, currentLangCode, selectedTemplate)
                            }
                        },
                        enabled = !running && project != null,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_auto_captions_btn")
                    ) {
                        if (running) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianVoid)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text((aiState as AiTaskState.Running).label)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.generateCaptions, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { srtImportLauncher.launch(arrayOf("text/*", "application/x-subrip", "*/*")) },
                            enabled = project != null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.importSubtitles, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                project?.let {
                                    editingCaption = CaptionSegment(
                                        projectId = it.id,
                                        text = "",
                                        startMs = (captions.lastOrNull()?.endMs ?: 0L),
                                        endMs = (captions.lastOrNull()?.endMs ?: 0L) + 2500L,
                                        templateStyle = selectedTemplate,
                                        fontSizeSp = fontSizeSp.toDouble(),
                                        textColorHex = textColorHex,
                                        bgColorHex = bgColorHex,
                                        languageCode = currentLangCode,
                                        wordHighlight = wordHighlight,
                                        orderIndex = captions.size
                                    )
                                }
                            },
                            enabled = project != null,
                            modifier = Modifier.weight(1f).testTag("add_manual_caption_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Manual Line", color = TextPrimary)
                        }
                    }

                    if (aiState is AiTaskState.Error) {
                        Text(aiState.message, color = DangerCoral, style = MaterialTheme.typography.bodySmall)
                    } else if (aiState is AiTaskState.Done) {
                        Text(aiState.message, color = SuccessMint, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // 9 Caption Templates & Visual Styling
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Caption Templates (${MedoTemplatesCatalog.captionTemplates.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedoTemplatesCatalog.captionTemplates) { tpl ->
                            FilterChip(
                                selected = selectedTemplate == tpl,
                                onClick = { selectedTemplate = tpl },
                                label = { Text(tpl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Text("Font Size: ${fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Slider(
                        value = fontSizeSp,
                        onValueChange = { fontSizeSp = it },
                        valueRange = 14f..48f,
                        colors = SliderDefaults.colors(thumbColor = AuroraCyan, activeTrackColor = AuroraCyan)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Word-by-Word Highlight", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = wordHighlight, onCheckedChange = { wordHighlight = it })
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("#FFFFFF" to "White", "#4CC9FF" to "Aurora", "#FBBF24" to "Gold", "#34D399" to "Mint").forEach { (hex, label) ->
                            FilterChip(
                                selected = textColorHex == hex,
                                onClick = { textColorHex = hex },
                                label = { Text(label) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            project?.id?.let { pid ->
                                onApplyTemplateToAll(
                                    pid,
                                    selectedTemplate,
                                    fontSizeSp.toDouble(),
                                    textColorHex,
                                    bgColorHex,
                                    wordHighlight
                                )
                            }
                        },
                        enabled = project != null && captions.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Apply Style to All Captions")
                    }
                }
            }
        }

        // Export SRT / VTT Bar
        if (captions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { exportSrtLauncher.launch("${project?.title ?: "captions"}.srt") },
                        modifier = Modifier.weight(1f).testTag("export_srt_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportSrt, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = { exportVttLauncher.launch("${project?.title ?: "captions"}.vtt") },
                        modifier = Modifier.weight(1f).testTag("export_vtt_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = AuroraViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.exportVtt, color = TextPrimary)
                    }
                }
            }
        }

        // Caption Segments List
        item {
            Text(
                text = "Timed Captions (${captions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()
            )
        }

        items(captions, key = { it.id }) { seg ->
            LiquidGlassCard(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                onClick = { editingCaption = seg }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${formatMs(seg.startMs)} → ${formatMs(seg.endMs)} · ${seg.templateStyle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraCyan
                        )
                        Text(text = seg.text, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        if (!seg.translatedText.isNullOrBlank()) {
                            Text(
                                text = seg.translatedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessMint
                            )
                        }
                    }
                    Switch(
                        checked = seg.bilingualEnabled,
                        onCheckedChange = { enabled ->
                            project?.id?.let { pid -> onSaveCaption(pid, seg.copy(bilingualEnabled = enabled)) }
                        }
                    )
                    IconButton(onClick = {
                        project?.id?.let { pid -> onDeleteCaption(pid, seg.id) }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = DangerCoral)
                    }
                }
            }
        }
    }

    // Edit Caption Segment Dialog
    if (editingCaption != null && project != null) {
        val initial = editingCaption!!
        var editText by remember(initial) { mutableStateOf(initial.text) }
        var editTranslated by remember(initial) { mutableStateOf(initial.translatedText.orEmpty()) }
        var startSec by remember(initial) { mutableStateOf((initial.startMs / 1000.0).toString()) }
        var endSec by remember(initial) { mutableStateOf((initial.endMs / 1000.0).toString()) }

        AlertDialog(
            onDismissRequest = { editingCaption = null },
            containerColor = ObsidianElevated,
            title = { Text("Edit Caption Segment", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editText,
                        onValueChange = { editText = it },
                        label = { Text("Caption Text", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    OutlinedTextField(
                        value = editTranslated,
                        onValueChange = { editTranslated = it },
                        label = { Text("Bilingual Translation (Optional)", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startSec,
                            onValueChange = { startSec = it },
                            label = { Text("Start (s)", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                        OutlinedTextField(
                            value = endSec,
                            onValueChange = { endSec = it },
                            label = { Text("End (s)", color = TextSecondary) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val sMs = ((startSec.toDoubleOrNull() ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
                    val eMs = ((endSec.toDoubleOrNull() ?: (sMs / 1000.0 + 2.5)) * 1000.0).toLong().coerceAtLeast(sMs + 400L)
                    if (editText.isNotBlank()) {
                        onSaveCaption(
                            project.id,
                            initial.copy(
                                text = editText.trim(),
                                translatedText = editTranslated.trim().ifBlank { null },
                                bilingualEnabled = editTranslated.isNotBlank(),
                                startMs = sMs,
                                endMs = eMs
                            )
                        )
                    }
                    editingCaption = null
                }) { Text(strings.save, color = AuroraCyan) }
            },
            dismissButton = {
                TextButton(onClick = { editingCaption = null }) { Text(strings.cancel, color = TextSecondary) }
            }
        )
    }
}

@Composable
fun AudioStudioScreen(
    project: VideoProject?,
    clips: List<TimelineClip>,
    onUpdateClip: (String, TimelineClip) -> Unit,
    onSplitClip: (String, TimelineClip) -> Unit,
    onDeleteClip: (String, String) -> Unit,
    onImportAudioMedia: (String, List<Uri>, String) -> Unit,
    onAddRoyaltyFreeAudio: (String, String) -> Unit,
    onOpenAiVoice: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val audioClips = remember(clips) { clips.filter { it.mediaType in listOf("audio", "voiceover", "music", "sfx") } }
    var selectedClipId by remember(audioClips) { mutableStateOf(audioClips.firstOrNull()?.id) }
    val selected = audioClips.firstOrNull { it.id == selectedClipId } ?: audioClips.firstOrNull()

    var noiseReductionEnabled by remember { mutableStateOf(true) }
    var voiceClarityEqEnabled by remember { mutableStateOf(true) }
    var playingClipId by remember { mutableStateOf<String?>(null) }

    val audioPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playingClipId = null
            }
        }
        audioPlayer.addListener(listener)
        onDispose {
            audioPlayer.removeListener(listener)
            audioPlayer.release()
        }
    }

    var pendingType by remember { mutableStateOf("music") }
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty() && project != null) {
            onImportAudioMedia(project.id, uris, pendingType)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.audioStudio, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(project?.title ?: "Audio Mixer & Multi-Track", style = MaterialTheme.typography.bodySmall, color = AuroraCyan)
                }
                project?.let {
                    OutlinedButton(onClick = { onOpenAiVoice(it.id) }, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = AuroraViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiVoice, color = TextPrimary)
                    }
                }
            }
        }

        // Import & Royalty-Free Audio Presets
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                pendingType = "voiceover"
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            enabled = project != null,
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Voiceover", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                pendingType = "music"
                                audioPicker.launch(arrayOf("audio/*"))
                            },
                            enabled = project != null,
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Music", fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Licensed Royalty-Free Tracks & SFX", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf("Cinematic Ambient Pad", "Lo-Fi Chill Pulse", "Sub Bass Impact", "Glass Whoosh Transition")
                        ) { preset ->
                            FilterChip(
                                selected = false,
                                onClick = { project?.let { onAddRoyaltyFreeAudio(it.id, preset) } },
                                label = { Text(preset) },
                                leadingIcon = { Icon(Icons.Default.GraphicEq, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Studio Mixing Enhancements (Auto Ducking, Noise Reduction, Voice Clarity)
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Studio Processing & Auto Ducking", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI Noise Reduction", color = TextPrimary)
                        Switch(checked = noiseReductionEnabled, onCheckedChange = { noiseReductionEnabled = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Voice Clarity EQ", color = TextPrimary)
                        Switch(checked = voiceClarityEqEnabled, onCheckedChange = { voiceClarityEqEnabled = it })
                    }
                    Button(
                        onClick = {
                            project?.let { p ->
                                audioClips.forEach { aClip ->
                                    val duckedVol = if (aClip.mediaType == "music") 0.30 else 1.25
                                    onUpdateClip(p.id, aClip.copy(volume = duckedVol))
                                }
                            }
                        },
                        enabled = project != null && audioClips.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan.copy(alpha = 0.25f), contentColor = AuroraCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Auto-Duck Music Under Voiceover (30%)")
                    }
                }
            }
        }

        // Active Audio Clips Mixer
        items(audioClips, key = { it.id }) { clip ->
            val isSelected = selected?.id == clip.id
            val isPlaying = playingClipId == clip.id
            LiquidGlassCard(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                highlighted = isSelected,
                onClick = { selectedClipId = clip.id }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = {
                                if (isPlaying) {
                                    audioPlayer.pause()
                                    playingClipId = null
                                } else if (!MedoMediaHelper.isClipSourceAvailable(context, clip.localUri)) {
                                    Toast.makeText(context, strings.missingLocalFileHint, Toast.LENGTH_SHORT).show()
                                } else {
                                    audioPlayer.setMediaItem(MediaItem.fromUri(clip.localUri.toUri()))
                                    audioPlayer.prepare()
                                    audioPlayer.play()
                                    playingClipId = clip.id
                                }
                            }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) strings.pause else strings.play,
                                    tint = AuroraCyan
                                )
                            }
                            Column {
                                Text(clip.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${clip.mediaType.uppercase()} · ${(clip.trimEndMs - clip.trimStartMs) / 1000.0}s · Vol ${(clip.volume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { project?.let { onSplitClip(it.id, clip) } }) {
                                Icon(Icons.Default.ContentCut, contentDescription = "Split", tint = AuroraCyan)
                            }
                            IconButton(onClick = { project?.let { onDeleteClip(it.id, clip.id) } }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = DangerCoral)
                            }
                        }
                    }

                    if (isSelected && project != null) {
                        var vol by remember(clip.id, clip.volume) { mutableFloatStateOf(clip.volume.toFloat()) }
                        var fadeIn by remember(clip.id, clip.fadeInMs) { mutableFloatStateOf(clip.fadeInMs.toFloat()) }
                        var fadeOut by remember(clip.id, clip.fadeOutMs) { mutableFloatStateOf(clip.fadeOutMs.toFloat()) }

                        Text("Volume: ${(vol * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Slider(
                            value = vol,
                            onValueChange = { vol = it },
                            onValueChangeFinished = { onUpdateClip(project.id, clip.copy(volume = vol.toDouble())) },
                            valueRange = 0f..2f
                        )
                        Text(
                            "Fade In: ${(fadeIn / 1000f).let { String.format(Locale.US, "%.1fs", it) }} · Fade Out: ${(fadeOut / 1000f).let { String.format(Locale.US, "%.1fs", it) }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Slider(
                            value = fadeIn,
                            onValueChange = { fadeIn = it },
                            onValueChangeFinished = { onUpdateClip(project.id, clip.copy(fadeInMs = fadeIn.toLong())) },
                            valueRange = 0f..4000f
                        )
                        Slider(
                            value = fadeOut,
                            onValueChange = { fadeOut = it },
                            onValueChangeFinished = { onUpdateClip(project.id, clip.copy(fadeOutMs = fadeOut.toLong())) },
                            valueRange = 0f..4000f
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiVoiceGeneratorScreen(
    project: VideoProject?,
    aiState: AiTaskState,
    onEnsureDefaultProject: suspend () -> String,
    onGenerateScript: (topic: String, style: String, langCode: String, dialectLabel: String?, onResult: (String) -> Unit) -> Unit,
    onSynthesizeToProject: (MedoSpeechEngine, projectId: String, text: String, bcp47Tag: String, voiceName: String?, rate: Float, pitch: Float) -> Unit,
    onOpenProjectEditor: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentAppLang = LocalLanguageCode.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedLangCode by remember(currentAppLang) { mutableStateOf(currentAppLang) }
    val selectedLang = remember(selectedLangCode) { SupportedLanguages.byCode(selectedLangCode) }
    var selectedDialect by remember(selectedLangCode) { mutableStateOf(selectedLang.dialects.firstOrNull()) }

    val speechEngine = remember { MedoSpeechEngine(context) }
    var ttsReady by remember { mutableStateOf(false) }
    var voices by remember { mutableStateOf<List<TtsVoiceOption>>(emptyList()) }
    var selectedVoice by remember { mutableStateOf<TtsVoiceOption?>(null) }

    val effectiveBcp47 = selectedDialect?.bcp47Tag ?: selectedLang.code
    val localeSupported = remember(ttsReady, effectiveBcp47) {
        ttsReady && speechEngine.isLocaleSupportedByTts(effectiveBcp47)
    }

    DisposableEffect(Unit) {
        speechEngine.initializeTts { ready ->
            ttsReady = ready
        }
        onDispose { speechEngine.shutdown() }
    }

    LaunchedEffect(ttsReady, effectiveBcp47) {
        if (ttsReady) {
            val found = speechEngine.getAvailableVoicesForLocale(effectiveBcp47)
            voices = found
            selectedVoice = found.firstOrNull()
        }
    }

    var topic by remember { mutableStateOf("") }
    var scriptText by remember { mutableStateOf("Welcome to MEDO AI. Every scene, caption, and voiceover stays 100% free in 4K.") }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var pitch by remember { mutableFloatStateOf(1.0f) }
    var showLangSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(strings.aiVoice, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(
                    text = "Realistic multi-language AI voiceover & AI Script Assistant",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuroraCyan
                )
            }
        }

        // Language & Conditional Dialect Card
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Voice Language", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        OutlinedButton(onClick = { showLangSheet = true }, modifier = Modifier.testTag("ai_voice_lang_picker_btn")) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${selectedLang.nativeName} (${selectedLang.englishName})", color = TextPrimary)
                        }
                    }

                    // Show dialect selector ONLY when supported for the chosen language
                    if (selectedLang.dialects.isNotEmpty()) {
                        Text("Dialect / Regional Accent", style = MaterialTheme.typography.labelMedium, color = AuroraCyan)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(selectedLang.dialects, key = { it.id }) { dialect ->
                                FilterChip(
                                    selected = selectedDialect?.id == dialect.id,
                                    onClick = { selectedDialect = dialect },
                                    label = { Text(dialect.label) }
                                )
                            }
                        }
                    }

                    if (!localeSupported && ttsReady) {
                        Text(
                            text = "Note: On-device TTS voice pack for $effectiveBcp47 may fall back to the default system engine if not downloaded in Android Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    }

                    Text("Voice Profile", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(voices, key = { it.name }) { voice ->
                            FilterChip(
                                selected = selectedVoice?.name == voice.name,
                                onClick = { selectedVoice = voice },
                                label = { Text(voice.label, maxLines = 1) }
                            )
                        }
                    }

                    Text(
                        "Speed: ${String.format(Locale.US, "%.2fx", speechRate)} · Pitch: ${String.format(Locale.US, "%.2fx", pitch)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Slider(value = speechRate, onValueChange = { speechRate = it }, valueRange = 0.6f..1.8f)
                    Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.7f..1.4f)
                }
            }
        }

        // AI Script Writer
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AI Script Assistant (Gemini)", style = MaterialTheme.typography.titleSmall, color = AuroraViolet)
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Video topic (e.g., Documentary about Ancient Petra)", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth().testTag("ai_voice_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Button(
                        onClick = {
                            if (topic.isNotBlank()) {
                                onGenerateScript(
                                    topic,
                                    project?.style ?: "Cinematic",
                                    selectedLang.code,
                                    selectedDialect?.label
                                ) { generated ->
                                    scriptText = generated
                                }
                            }
                        },
                        enabled = topic.isNotBlank() && aiState !is AiTaskState.Running,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Write Script with AI")
                    }
                }
            }
        }

        // Narration Text & Synthesize
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = scriptText,
                        onValueChange = { scriptText = it },
                        label = { Text("Voiceover Text", color = TextSecondary) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("ai_voice_script_input"),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                speechEngine.previewSpeech(
                                    text = scriptText,
                                    bcp47Tag = effectiveBcp47,
                                    voiceName = selectedVoice?.name,
                                    speechRate = speechRate,
                                    pitch = pitch
                                )
                            },
                            enabled = ttsReady && scriptText.isNotBlank(),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AuroraCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Preview", color = TextPrimary)
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    val pid = project?.id?.takeIf { it.isNotBlank() } ?: onEnsureDefaultProject()
                                    onSynthesizeToProject(
                                        speechEngine,
                                        pid,
                                        scriptText,
                                        effectiveBcp47,
                                        selectedVoice?.name,
                                        speechRate,
                                        pitch
                                    )
                                }
                            },
                            enabled = ttsReady && scriptText.isNotBlank() && aiState !is AiTaskState.Running,
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                            modifier = Modifier.weight(1.4f).height(50.dp).testTag("synthesize_voiceover_btn")
                        ) {
                            Text(strings.addToTimeline, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (aiState is AiTaskState.Done) {
                        Text(aiState.message, color = SuccessMint, style = MaterialTheme.typography.bodySmall)
                        project?.id?.let { pid ->
                            TextButton(onClick = { onOpenProjectEditor(pid) }) {
                                Text("Open Timeline Editor →", color = AuroraCyan)
                            }
                        }
                    } else if (aiState is AiTaskState.Error) {
                        Text(aiState.message, color = DangerCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showLangSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLangSheet = false },
            containerColor = ObsidianCharcoal,
            contentColor = TextPrimary
        ) {
            LazyColumn(
                modifier = Modifier.height(420.dp).padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(SupportedLanguages.all, key = { it.code }) { lang ->
                    val selected = lang.code.equals(selectedLangCode, ignoreCase = true)
                    LiquidGlassCard(
                        highlighted = selected,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().clickable {
                            selectedLangCode = lang.code
                            selectedDialect = lang.dialects.firstOrNull()
                            showLangSheet = false
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${lang.number}. ${lang.nativeName} · ${lang.englishName}", color = TextPrimary)
                            if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = AuroraCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiTranslationScreen(
    project: VideoProject?,
    captions: List<CaptionSegment>,
    aiState: AiTaskState,
    onTranslateProjectCaptions: (projectId: String, targetLangCode: String) -> Unit,
    onTranslateCustomText: (rawText: String, targetLangCode: String, onTranslated: (String) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var targetLangCode by remember { mutableStateOf("ar") }
    var search by remember { mutableStateOf("") }
    var customSourceText by remember { mutableStateOf("") }
    var customTranslatedOutput by remember { mutableStateOf("") }

    val filteredLangs = remember(search) {
        if (search.isBlank()) SupportedLanguages.all
        else SupportedLanguages.all.filter {
            it.englishName.contains(search, true) || it.nativeName.contains(search, true) || it.code.contains(search, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Text(strings.aiTranslation, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Translate subtitles & scripts across 50 languages with Gemini AI", style = MaterialTheme.typography.bodySmall, color = AuroraCyan)
            }
        }

        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), highlighted = true) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search 50 Target Languages", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredLangs, key = { it.code }) { lang ->
                            FilterChip(
                                selected = targetLangCode == lang.code,
                                onClick = { targetLangCode = lang.code },
                                label = { Text("${lang.nativeName} (${lang.code})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraCyan.copy(alpha = 0.3f),
                                    selectedLabelColor = TextPrimary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    val targetLang = SupportedLanguages.byCode(targetLangCode)
                    Button(
                        onClick = { project?.let { onTranslateProjectCaptions(it.id, targetLang.code) } },
                        enabled = project != null && captions.isNotEmpty() && aiState !is AiTaskState.Running,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("translate_project_captions_btn")
                    ) {
                        Icon(Icons.Default.Translate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Translate Project Captions (${captions.size}) → ${targetLang.nativeName}", fontWeight = FontWeight.Bold)
                    }

                    if (aiState is AiTaskState.Running) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = AuroraCyan)
                            Text(aiState.label, color = AuroraCyan)
                        }
                    } else if (aiState is AiTaskState.Done) {
                        Text(aiState.message, color = SuccessMint)
                    } else if (aiState is AiTaskState.Error) {
                        Text(aiState.message, color = DangerCoral)
                    }
                }
            }
        }

        // Bilingual Script & Subtitle Text Translator
        item {
            LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Instant Script / Subtitle Translator", style = MaterialTheme.typography.titleSmall, color = AuroraViolet)
                    OutlinedTextField(
                        value = customSourceText,
                        onValueChange = { customSourceText = it },
                        label = { Text("Paste dialogue or script lines here...", color = TextSecondary) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
                    )
                    Button(
                        onClick = {
                            onTranslateCustomText(customSourceText, targetLangCode) { out ->
                                customTranslatedOutput = out
                            }
                        },
                        enabled = customSourceText.isNotBlank() && aiState !is AiTaskState.Running,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Translate Text Now")
                    }
                    if (customTranslatedOutput.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x18FFFFFF))
                                .border(1.dp, GlassRimCyan, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(customTranslatedOutput, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        if (captions.isNotEmpty()) {
            item {
                Text("Bilingual Captions Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth())
            }
            items(captions, key = { it.id }) { seg ->
                LiquidGlassCard(modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(seg.text, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        if (!seg.translatedText.isNullOrBlank()) {
                            Text(seg.translatedText, color = SuccessMint, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", min, sec, tenths)
}
