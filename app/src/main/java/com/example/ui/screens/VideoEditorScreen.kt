package com.example.ui.screens

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.MedoTemplatesCatalog
import com.example.data.model.CaptionSegment
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimelineClip
import com.example.data.model.VideoProject
import com.example.engine.MedoMediaHelper
import com.example.localization.LocalAppStrings
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraSkyBlue
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.CairoArabicFamily
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GlassRimCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianCharcoal
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

private enum class EditorDockTab {
    BASIC, MOTION, TRANSITIONS, EFFECTS, COLOR_BG, TEXT
}

private data class TimelineVisualSpan(
    val clip: TimelineClip,
    val startMs: Long,
    val endMs: Long,
    val effectiveDurationMs: Long
)

@Composable
fun VideoEditorScreen(
    project: VideoProject?,
    clips: List<TimelineClip>,
    captions: List<CaptionSegment>,
    overlays: List<TextOverlayItem>,
    selectedClipId: String?,
    initialTool: String,
    onSelectClip: (String?) -> Unit,
    onUpdateClip: (String, TimelineClip) -> Unit,
    onSplitClip: (String, TimelineClip) -> Unit,
    onDuplicateClip: (String, TimelineClip) -> Unit,
    onDeleteClip: (String, String) -> Unit,
    onApplyTransitionAll: (String, String, Long) -> Unit,
    onUpdateProject: (VideoProject) -> Unit,
    onSaveTextOverlay: (String, TextOverlayItem) -> Unit,
    onDeleteTextOverlay: (String, String) -> Unit,
    onOpenUpload: (String) -> Unit,
    onOpenCaptions: (String) -> Unit,
    onOpenAudio: (String) -> Unit,
    onOpenExport: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val visualClips = remember(clips) { clips.filter { it.mediaType in listOf("video", "image") } }
    val audioClips = remember(clips) { clips.filter { it.mediaType !in listOf("video", "image") } }

    // Build contiguous sequential spans on Track V1
    val visualSpans = remember(visualClips) {
        var cursor = 0L
        visualClips.map { clip ->
            val rawDur = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(500L)
            val effDur = (rawDur / clip.speed.coerceIn(0.25, 4.0)).toLong().coerceAtLeast(400L)
            val span = TimelineVisualSpan(
                clip = clip,
                startMs = cursor,
                endMs = cursor + effDur,
                effectiveDurationMs = effDur
            )
            cursor += effDur
            span
        }
    }

    val totalTimelineDurationMs = remember(visualSpans, audioClips, captions, overlays) {
        val vEnd = visualSpans.lastOrNull()?.endMs ?: 0L
        val aEnd = audioClips.maxOfOrNull {
            it.timelineStartMs + (it.trimEndMs - it.trimStartMs).coerceAtLeast(500L)
        } ?: 0L
        val cEnd = captions.maxOfOrNull { it.endMs } ?: 0L
        val tEnd = overlays.maxOfOrNull { it.endMs } ?: 0L
        maxOf(vEnd, aEnd, cEnd, tEnd, 4000L)
    }

    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var timelineZoom by remember { mutableFloatStateOf(1.0f) }

    LaunchedEffect(totalTimelineDurationMs) {
        if (currentPositionMs > totalTimelineDurationMs) {
            currentPositionMs = totalTimelineDurationMs
        }
    }

    val activePlayheadSpan = remember(visualSpans, currentPositionMs) {
        visualSpans.firstOrNull { currentPositionMs in it.startMs until it.endMs }
            ?: visualSpans.lastOrNull()
    }

    val selectedClip = remember(clips, selectedClipId, activePlayheadSpan) {
        clips.firstOrNull { it.id == selectedClipId }
            ?: activePlayheadSpan?.clip
            ?: visualClips.firstOrNull()
            ?: clips.firstOrNull()
    }

    var activeDockTab by remember(initialTool) {
        mutableStateOf(
            when (initialTool) {
                "transitions" -> EditorDockTab.TRANSITIONS
                "effects" -> EditorDockTab.EFFECTS
                "text" -> EditorDockTab.TEXT
                "color" -> EditorDockTab.COLOR_BG
                else -> EditorDockTab.BASIC
            }
        )
    }

    // Media3 ExoPlayer for video preview & separate ExoPlayer for synced A1 audio track
    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    val audioPlayer = remember { ExoPlayer.Builder(context).build() }
    var loadedVideoUri by remember { mutableStateOf<String?>(null) }
    var loadedAudioUri by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && isPlaying) {
                    val idx = visualSpans.indexOfFirst { it.clip.id == activePlayheadSpan?.clip?.id }
                    if (idx >= 0 && idx + 1 < visualSpans.size) {
                        currentPositionMs = visualSpans[idx + 1].startMs
                    } else {
                        isPlaying = false
                        currentPositionMs = totalTimelineDurationMs
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            audioPlayer.release()
        }
    }

    // Load active video clip URI into ExoPlayer whenever playhead enters a video span
    val targetPreviewVideo = remember(activePlayheadSpan, selectedClip, visualClips) {
        val spanClip = activePlayheadSpan?.clip
        when {
            spanClip?.mediaType == "video" -> spanClip
            selectedClip?.mediaType == "video" && visualSpans.none { it.clip.mediaType == "image" && currentPositionMs in it.startMs until it.endMs } -> selectedClip
            else -> null
        }
    }

    LaunchedEffect(targetPreviewVideo?.id, targetPreviewVideo?.localUri) {
        val uriStr = targetPreviewVideo?.localUri
        if (!uriStr.isNullOrBlank() && uriStr != loadedVideoUri && MedoMediaHelper.isClipSourceAvailable(context, uriStr)) {
            loadedVideoUri = uriStr
            exoPlayer.setMediaItem(MediaItem.fromUri(uriStr.toUri()))
            exoPlayer.prepare()
            val span = visualSpans.firstOrNull { it.clip.id == targetPreviewVideo.id }
            if (span != null) {
                val offset = ((currentPositionMs - span.startMs).coerceAtLeast(0L) * targetPreviewVideo.speed).toLong()
                exoPlayer.seekTo((targetPreviewVideo.trimStartMs + offset).coerceIn(0L, targetPreviewVideo.durationMs))
            }
        } else if (uriStr.isNullOrBlank() || !MedoMediaHelper.isClipSourceAvailable(context, uriStr)) {
            loadedVideoUri = null
            if (exoPlayer.isPlaying) exoPlayer.pause()
        }
    }

    // Apply live playback parameters (speed, volume) to ExoPlayer
    LaunchedEffect(targetPreviewVideo?.speed, targetPreviewVideo?.volume, targetPreviewVideo?.isFrozen) {
        targetPreviewVideo?.let { clip ->
            val spd = if (clip.isFrozen) 0.01f else clip.speed.toFloat().coerceIn(0.25f, 4.0f)
            exoPlayer.playbackParameters = PlaybackParameters(spd)
            exoPlayer.volume = clip.volume.toFloat().coerceIn(0f, 1f)
        }
    }

    // Sync active A1 audio clip with playhead
    val activeAudioClip = remember(audioClips, currentPositionMs) {
        audioClips.firstOrNull { a ->
            val end = a.timelineStartMs + (a.trimEndMs - a.trimStartMs).coerceAtLeast(500L)
            currentPositionMs in a.timelineStartMs until end
        }
    }

    LaunchedEffect(activeAudioClip?.id, activeAudioClip?.localUri) {
        val aUri = activeAudioClip?.localUri
        if (!aUri.isNullOrBlank() && aUri != loadedAudioUri && MedoMediaHelper.isClipSourceAvailable(context, aUri)) {
            loadedAudioUri = aUri
            audioPlayer.setMediaItem(MediaItem.fromUri(aUri.toUri()))
            audioPlayer.prepare()
            audioPlayer.seekTo(
                (activeAudioClip.trimStartMs + (currentPositionMs - activeAudioClip.timelineStartMs)).coerceAtLeast(0L)
            )
        } else if ((aUri == null || !MedoMediaHelper.isClipSourceAvailable(context, aUri)) && audioPlayer.isPlaying) {
            audioPlayer.pause()
        }
    }

    LaunchedEffect(activeAudioClip?.volume) {
        activeAudioClip?.let {
            audioPlayer.volume = it.volume.toFloat().coerceIn(0f, 1f)
        }
    }

    // Drive playback across both Video clips (ExoPlayer) and Image clips / Gaps (ticker)
    LaunchedEffect(isPlaying, activePlayheadSpan?.clip?.id) {
        val span = activePlayheadSpan
        if (!isPlaying) {
            if (exoPlayer.isPlaying) exoPlayer.pause()
            if (audioPlayer.isPlaying) audioPlayer.pause()
            return@LaunchedEffect
        }

        if (activeAudioClip != null && !audioPlayer.isPlaying) {
            audioPlayer.play()
        }

        if (span != null && span.clip.mediaType == "video" && !span.clip.isFrozen) {
            val clip = span.clip
            val desiredClipPos = (clip.trimStartMs + ((currentPositionMs - span.startMs).coerceAtLeast(0L) * clip.speed).toLong())
                .coerceIn(clip.trimStartMs, clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 200L))
            if (abs(exoPlayer.currentPosition - desiredClipPos) > 350L) {
                exoPlayer.seekTo(desiredClipPos)
            }
            if (!exoPlayer.isPlaying) exoPlayer.play()

            while (isPlaying) {
                val clipPos = exoPlayer.currentPosition.coerceAtLeast(clip.trimStartMs)
                val timelinePos = span.startMs + ((clipPos - clip.trimStartMs) / clip.speed.coerceAtLeast(0.25)).toLong()
                currentPositionMs = timelinePos.coerceIn(span.startMs, totalTimelineDurationMs)
                if (clipPos >= clip.trimEndMs || timelinePos >= span.endMs) {
                    val idx = visualSpans.indexOfFirst { it.clip.id == span.clip.id }
                    if (idx >= 0 && idx + 1 < visualSpans.size) {
                        currentPositionMs = visualSpans[idx + 1].startMs
                    } else {
                        isPlaying = false
                        exoPlayer.pause()
                        audioPlayer.pause()
                    }
                    break
                }
                delay(50L)
            }
        } else {
            if (exoPlayer.isPlaying) exoPlayer.pause()
            while (isPlaying) {
                delay(40L)
                val nextPos = currentPositionMs + 40L
                if (nextPos >= totalTimelineDurationMs) {
                    currentPositionMs = totalTimelineDurationMs
                    isPlaying = false
                    audioPlayer.pause()
                    break
                } else {
                    currentPositionMs = nextPos
                    val nextSpan = visualSpans.firstOrNull { nextPos in it.startMs until it.endMs }
                    if (nextSpan != null && nextSpan.clip.id != span?.clip?.id && nextSpan.clip.mediaType == "video") {
                        break
                    }
                }
            }
        }
    }

    val seekTimeline: (Long) -> Unit = { targetMs ->
        val clamped = targetMs.coerceIn(0L, totalTimelineDurationMs)
        currentPositionMs = clamped
        val span = visualSpans.firstOrNull { clamped in it.startMs until it.endMs }
        if (span != null && span.clip.mediaType == "video" && MedoMediaHelper.isClipSourceAvailable(context, span.clip.localUri)) {
            if (span.clip.localUri != loadedVideoUri) {
                loadedVideoUri = span.clip.localUri
                exoPlayer.setMediaItem(MediaItem.fromUri(span.clip.localUri.toUri()))
                exoPlayer.prepare()
            }
            val clipPos = span.clip.trimStartMs + ((clamped - span.startMs) * span.clip.speed).toLong()
            exoPlayer.seekTo(clipPos.coerceIn(0L, span.clip.durationMs.coerceAtLeast(clipPos)))
        }
        val aSpan = audioClips.firstOrNull { a ->
            val end = a.timelineStartMs + (a.trimEndMs - a.trimStartMs).coerceAtLeast(500L)
            clamped in a.timelineStartMs until end
        }
        if (aSpan != null && MedoMediaHelper.isClipSourceAvailable(context, aSpan.localUri)) {
            if (aSpan.localUri != loadedAudioUri) {
                loadedAudioUri = aSpan.localUri
                audioPlayer.setMediaItem(MediaItem.fromUri(aSpan.localUri.toUri()))
                audioPlayer.prepare()
            }
            audioPlayer.seekTo((aSpan.trimStartMs + (clamped - aSpan.timelineStartMs)).coerceAtLeast(0L))
        }
    }

    val aspectRatioFloat = remember(project?.aspectRatio) {
        when (project?.aspectRatio) {
            "9:16" -> 9f / 16f
            "1:1" -> 1f
            "4:5" -> 4f / 5f
            "21:9" -> 21f / 9f
            else -> 16f / 9f
        }
    }

    // Full ColorMatrix reflecting filter + brightness + contrast + saturation + exposure
    val previewColorMatrix = remember(
        project?.brightness,
        project?.contrast,
        project?.saturation,
        project?.exposure,
        activePlayheadSpan?.clip?.filterName,
        selectedClip?.filterName
    ) {
        val activeFilter = activePlayheadSpan?.clip?.filterName ?: selectedClip?.filterName
        val sat = when (activeFilter) {
            "Black & White" -> 0f
            "Vintage" -> 0.58f
            "Cinematic" -> 0.9f
            "Color Effects" -> 1.4f
            else -> (project?.saturation ?: 1.0).toFloat()
        }
        val m = ColorMatrix()
        m.setToSaturation(sat)

        val contrastScale = ((project?.contrast ?: 1.0).toFloat() + if (activeFilter == "Cinematic") 0.14f else 0f)
            .coerceIn(0.4f, 2.2f)
        val brightOffset = (((project?.brightness ?: 0.0) + (project?.exposure ?: 0.0) * 0.5) * 255.0).toFloat() +
            if (activeFilter == "Glow" || activeFilter == "Light Effects") 22f else 0f
        val translate = brightOffset + (1f - contrastScale) * 128f
        val adj = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, translate,
                0f, contrastScale, 0f, 0f, translate,
                0f, 0f, contrastScale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        m.timesAssign(adj)
        m
    }

    // Interpolate keyframe zoom & pan for the active visual span
    val playheadProgress = remember(activePlayheadSpan, currentPositionMs) {
        val span = activePlayheadSpan ?: return@remember 0f
        ((currentPositionMs - span.startMs).toFloat() / span.effectiveDurationMs.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 840.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp, start = 14.dp, end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Studio Header Bar
            item {
                EditorHeaderBar(
                    project = project,
                    strings = strings,
                    onOpenCaptions = onOpenCaptions,
                    onOpenAudio = onOpenAudio,
                    onOpenExport = onOpenExport
                )
            }

            if (isWideLayout) {
                // Wide / Tablet / Foldable Unfolded Layout: Side-by-side Preview + Tool Inspector
                item {
                    Row(
                        modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1.15f)) {
                            ExoPlayerPreviewWindow(
                                project = project,
                                activeClip = activePlayheadSpan?.clip ?: selectedClip,
                                aspectRatioFloat = aspectRatioFloat,
                                previewColorMatrix = previewColorMatrix,
                                exoPlayer = exoPlayer,
                                isPlaying = isPlaying,
                                currentPositionMs = currentPositionMs,
                                totalDurationMs = totalTimelineDurationMs,
                                playheadProgress = playheadProgress,
                                captions = captions,
                                overlays = overlays,
                                onTogglePlay = {
                                    if (!isPlaying && currentPositionMs >= totalTimelineDurationMs) {
                                        seekTimeline(0L)
                                    }
                                    isPlaying = !isPlaying
                                },
                                onSeekMs = seekTimeline,
                                onOpenUpload = { project?.id?.let(onOpenUpload) },
                                stringsPlay = strings.play,
                                stringsPause = strings.pause,
                                stringsUpload = strings.uploadMedia
                            )
                        }
                        Column(
                            modifier = Modifier.weight(0.85f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EditorDockTabRow(
                                activeDockTab = activeDockTab,
                                onSelectTab = { activeDockTab = it }
                            )
                            EditorInspectorCard(
                                project = project,
                                selectedClip = selectedClip,
                                overlays = overlays,
                                activeDockTab = activeDockTab,
                                onUpdateClip = onUpdateClip,
                                onSplitClip = onSplitClip,
                                onDuplicateClip = onDuplicateClip,
                                onDeleteClip = onDeleteClip,
                                onApplyTransitionAll = onApplyTransitionAll,
                                onUpdateProject = onUpdateProject,
                                onSaveTextOverlay = onSaveTextOverlay,
                                onDeleteTextOverlay = onDeleteTextOverlay
                            )
                        }
                    }
                }
            } else {
                // Handheld Vertical Layout: Preview Stage above Multi-Track Timeline
                item {
                    Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                        ExoPlayerPreviewWindow(
                            project = project,
                            activeClip = activePlayheadSpan?.clip ?: selectedClip,
                            aspectRatioFloat = aspectRatioFloat,
                            previewColorMatrix = previewColorMatrix,
                            exoPlayer = exoPlayer,
                            isPlaying = isPlaying,
                            currentPositionMs = currentPositionMs,
                            totalDurationMs = totalTimelineDurationMs,
                            playheadProgress = playheadProgress,
                            captions = captions,
                            overlays = overlays,
                            onTogglePlay = {
                                if (!isPlaying && currentPositionMs >= totalTimelineDurationMs) {
                                    seekTimeline(0L)
                                }
                                isPlaying = !isPlaying
                            },
                            onSeekMs = seekTimeline,
                            onOpenUpload = { project?.id?.let(onOpenUpload) },
                            stringsPlay = strings.play,
                            stringsPause = strings.pause,
                            stringsUpload = strings.uploadMedia
                        )
                    }
                }
            }

            // Synchronized Multi-Track Timeline Visualization
            item {
                MultiTrackTimelineCard(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    title = strings.timelineEditor,
                    visualSpans = visualSpans,
                    audioClips = audioClips,
                    captions = captions,
                    overlays = overlays,
                    selectedClipId = selectedClip?.id,
                    currentPositionMs = currentPositionMs,
                    totalDurationMs = totalTimelineDurationMs,
                    timelineZoom = timelineZoom,
                    onZoomChange = { timelineZoom = it.coerceIn(0.5f, 3.0f) },
                    onSeekMs = {
                        isPlaying = false
                        seekTimeline(it)
                    },
                    onSelectClip = { clip ->
                        onSelectClip(clip.id)
                        val span = visualSpans.firstOrNull { it.clip.id == clip.id }
                        if (span != null) seekTimeline(span.startMs)
                    },
                    onTapTransition = { clip ->
                        onSelectClip(clip.id)
                        activeDockTab = EditorDockTab.TRANSITIONS
                    },
                    onTapTextTrack = { activeDockTab = EditorDockTab.TEXT },
                    onTapCaptionsTrack = { project?.id?.let(onOpenCaptions) },
                    onTapAudioClip = { aClip ->
                        onSelectClip(aClip.id)
                        project?.id?.let(onOpenAudio)
                    },
                    onOpenUpload = { project?.id?.let(onOpenUpload) }
                )
            }

            if (!isWideLayout) {
                item {
                    Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                        EditorDockTabRow(
                            activeDockTab = activeDockTab,
                            onSelectTab = { activeDockTab = it }
                        )
                    }
                }

                item {
                    Box(modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth()) {
                        EditorInspectorCard(
                            project = project,
                            selectedClip = selectedClip,
                            overlays = overlays,
                            activeDockTab = activeDockTab,
                            onUpdateClip = onUpdateClip,
                            onSplitClip = onSplitClip,
                            onDuplicateClip = onDuplicateClip,
                            onDeleteClip = onDeleteClip,
                            onApplyTransitionAll = onApplyTransitionAll,
                            onUpdateProject = onUpdateProject,
                            onSaveTextOverlay = onSaveTextOverlay,
                            onDeleteTextOverlay = onDeleteTextOverlay
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorHeaderBar(
    project: VideoProject?,
    strings: com.example.localization.AppStrings,
    onOpenCaptions: (String) -> Unit,
    onOpenAudio: (String) -> Unit,
    onOpenExport: (String) -> Unit
) {
    Row(
        modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = project?.title ?: strings.videoEditor,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${project?.aspectRatio ?: "16:9"} · ${project?.resolutionLabel ?: "4K"} · ${project?.fps ?: 30} FPS",
                style = MaterialTheme.typography.labelMedium,
                color = AuroraCyan
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            project?.id?.let { pid ->
                IconButton(onClick = { onOpenCaptions(pid) }, modifier = Modifier.testTag("editor_captions_btn")) {
                    Icon(Icons.Default.ClosedCaption, contentDescription = strings.captions, tint = AuroraCyan)
                }
                IconButton(onClick = { onOpenAudio(pid) }, modifier = Modifier.testTag("editor_audio_btn")) {
                    Icon(Icons.Default.GraphicEq, contentDescription = strings.audioStudio, tint = AuroraViolet)
                }
                Button(
                    onClick = { onOpenExport(pid) },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("editor_export_4k_btn")
                ) {
                    Icon(Icons.Default.HighQuality, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("4K", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoPlayerPreviewWindow(
    project: VideoProject?,
    activeClip: TimelineClip?,
    aspectRatioFloat: Float,
    previewColorMatrix: ColorMatrix,
    exoPlayer: ExoPlayer,
    isPlaying: Boolean,
    currentPositionMs: Long,
    totalDurationMs: Long,
    playheadProgress: Float,
    captions: List<CaptionSegment>,
    overlays: List<TextOverlayItem>,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onOpenUpload: () -> Unit,
    stringsPlay: String,
    stringsPause: String,
    stringsUpload: String
) {
    val zoomScale = remember(activeClip, playheadProgress) {
        val start = (activeClip?.keyframeZoomStart ?: 1.0).toFloat()
        val end = (activeClip?.keyframeZoomEnd ?: 1.0).toFloat()
        start + (end - start) * playheadProgress
    }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("exoplayer_preview_window"),
        shape = RoundedCornerShape(24.dp),
        highlighted = true
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // Top stage metadata strip
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x22FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) SuccessMint else AuroraCyan)
                    )
                    Text(
                        text = activeClip?.name ?: "Preview Stage",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 170.dp)
                    )
                }

                Text(
                    text = "${project?.aspectRatio ?: "16:9"} · ${activeClip?.filterName ?: "Original"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Cinema Preview Canvas with Media3 ExoPlayer + Image Layer + Live Overlays/Captions
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF03050A))
                    .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .aspectRatio(aspectRatioFloat, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF090D18))
                        .graphicsLayer {
                            rotationZ = (activeClip?.rotationDeg ?: 0.0).toFloat()
                            scaleX = (if (activeClip?.flipHorizontal == true) -1f else 1f) * zoomScale
                            scaleY = zoomScale
                            translationX = ((activeClip?.keyframePanX ?: 0.0) * 60.0 * playheadProgress).toFloat()
                            translationY = ((activeClip?.keyframePanY ?: 0.0) * 40.0 * playheadProgress).toFloat()
                            alpha = (activeClip?.opacity ?: 1.0).toFloat()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val context = LocalContext.current
                    val strings = LocalAppStrings.current
                    val clipSourceAvailable = remember(activeClip?.localUri) {
                        activeClip != null && MedoMediaHelper.isClipSourceAvailable(context, activeClip.localUri)
                    }
                    when {
                        activeClip != null && !clipSourceAvailable -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(Icons.Default.Movie, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(34.dp))
                                Text(
                                    text = "${activeClip.name}\n${strings.missingLocalFileHint}",
                                    color = WarningAmber,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(onClick = onOpenUpload, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringsUpload, color = TextPrimary)
                                }
                            }
                        }
                        activeClip?.mediaType == "video" -> {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = exoPlayer
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        layoutParams = FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    }
                                },
                                update = { view -> view.player = exoPlayer },
                                modifier = Modifier.fillMaxSize().testTag("media3_player_view")
                            )
                            // Subtle tint layer when filters/temperature are applied to video
                            if (activeClip.filterName == "Black & White") {
                                Box(modifier = Modifier.fillMaxSize().background(Color(0x55181818)))
                            } else if (activeClip.filterName == "Vintage") {
                                Box(modifier = Modifier.fillMaxSize().background(Color(0x33B4690E)))
                            } else if (activeClip.filterName == "Vignette") {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(
                                        Brush.radialGradient(listOf(Color.Transparent, Color(0x99000000)))
                                    )
                                )
                            }
                        }
                        activeClip?.mediaType == "image" -> {
                            AsyncImage(
                                model = activeClip.localUri.toUri(),
                                contentDescription = activeClip.name,
                                contentScale = ContentScale.Crop,
                                colorFilter = ColorFilter.colorMatrix(previewColorMatrix),
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(Icons.Default.Movie, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(34.dp))
                                Text("Add Videos or Photos to Preview", color = TextSecondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                OutlinedButton(onClick = onOpenUpload, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringsUpload, color = TextPrimary)
                                }
                            }
                        }
                    }

                    // Active Text Overlays matched to playhead
                    overlays.filter { currentPositionMs in it.startMs..it.endMs }.take(2).forEach { ov ->
                        val fontFamily = when (ov.fontKey) {
                            "cairo" -> CairoArabicFamily
                            "jetbrains_mono" -> JetBrainsMonoFamily
                            else -> SpaceGroteskFamily
                        }
                        Text(
                            text = ov.text,
                            color = Color.White,
                            fontFamily = fontFamily,
                            fontSize = (ov.fontSizeSp * 0.58f).sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(if (ov.isTitle) Alignment.TopCenter else Alignment.Center)
                                .padding(12.dp)
                                .background(Color(0x6606080F), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    // Active Captions matched to playhead
                    captions.firstOrNull { currentPositionMs in it.startMs..it.endMs }?.let { cap ->
                        Text(
                            text = if (cap.bilingualEnabled && !cap.translatedText.isNullOrBlank()) {
                                "${cap.text}\n${cap.translatedText}"
                            } else cap.text,
                            color = if (cap.wordHighlight) AuroraCyan else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                                .background(Color(0xAA06080F), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Live Scrub Slider
            Slider(
                value = currentPositionMs.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                onValueChange = { onSeekMs(it.toLong()) },
                valueRange = 0f..totalDurationMs.coerceAtLeast(1000L).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = AuroraCyan,
                    activeTrackColor = AuroraCyan,
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier.fillMaxWidth().testTag("editor_scrub_slider")
            )

            // Transport Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { onSeekMs(0L) }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Restart", tint = TextSecondary)
                    }
                    IconButton(onClick = { onSeekMs((currentPositionMs - 2000L).coerceAtLeast(0L)) }) {
                        Icon(Icons.Default.Replay5, contentDescription = "Back 2s", tint = TextSecondary)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(AuroraCyan, AuroraViolet)))
                            .clickable(onClick = onTogglePlay)
                            .testTag("editor_play_pause_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) stringsPause else stringsPlay,
                            tint = ObsidianVoid,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(onClick = { onSeekMs((currentPositionMs + 2000L).coerceAtMost(totalDurationMs)) }) {
                        Icon(Icons.Default.Forward5, contentDescription = "Forward 2s", tint = TextSecondary)
                    }
                }

                Text(
                    text = "${formatTimecode(currentPositionMs)} / ${formatTimecode(totalDurationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )

                OutlinedButton(
                    onClick = onOpenUpload,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("editor_add_media_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Media", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun MultiTrackTimelineCard(
    modifier: Modifier = Modifier,
    title: String,
    visualSpans: List<TimelineVisualSpan>,
    audioClips: List<TimelineClip>,
    captions: List<CaptionSegment>,
    overlays: List<TextOverlayItem>,
    selectedClipId: String?,
    currentPositionMs: Long,
    totalDurationMs: Long,
    timelineZoom: Float,
    onZoomChange: (Float) -> Unit,
    onSeekMs: (Long) -> Unit,
    onSelectClip: (TimelineClip) -> Unit,
    onTapTransition: (TimelineClip) -> Unit,
    onTapTextTrack: () -> Unit,
    onTapCaptionsTrack: () -> Unit,
    onTapAudioClip: (TimelineClip) -> Unit,
    onOpenUpload: () -> Unit
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val dpPerSecond = 44f * timelineZoom
    val pxPerMs = remember(dpPerSecond, density) {
        with(density) { dpPerSecond.dp.toPx() / 1000f }
    }
    val timelineContentWidthDp: Dp = remember(totalDurationMs, dpPerSecond) {
        ((totalDurationMs / 1000f) * dpPerSecond).coerceAtLeast(320f).dp + 64.dp
    }
    val playheadOffsetDp: Dp = remember(currentPositionMs, dpPerSecond) {
        ((currentPositionMs / 1000f) * dpPerSecond).dp
    }

    LiquidGlassCard(
        modifier = modifier.testTag("multi_track_timeline_card"),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Timeline Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = "V1 (${visualSpans.size}) · T1 (${overlays.size}) · CC (${captions.size}) · A1 (${audioClips.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { onZoomChange(timelineZoom - 0.25f) },
                        modifier = Modifier.testTag("timeline_zoom_out_btn")
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out timeline", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = String.format(Locale.US, "%.1fx", timelineZoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = AuroraCyan
                    )
                    IconButton(
                        onClick = { onZoomChange(timelineZoom + 0.25f) },
                        modifier = Modifier.testTag("timeline_zoom_in_btn")
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in timeline", tint = AuroraCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Pinned Track Headers + Scrollable Multi-Track Canvas
            Row(modifier = Modifier.fillMaxWidth()) {
                // Left Fixed Track Labels Column
                Column(
                    modifier = Modifier.width(46.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.height(26.dp), contentAlignment = Alignment.CenterStart) {
                        Text("TIME", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontSize = 9.sp)
                    }
                    TrackBadgePill("V1", AuroraCyan, height = 58.dp)
                    TrackBadgePill("T1", AuroraViolet, height = 34.dp)
                    TrackBadgePill("CC", SuccessMint, height = 34.dp)
                    TrackBadgePill("A1", AuroraSkyBlue, height = 46.dp)
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Synchronized Horizontal Multi-Track Lane Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianVoid.copy(alpha = 0.65f))
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                        .horizontalScroll(scrollState)
                ) {
                    Box(
                        modifier = Modifier
                            .width(timelineContentWidthDp)
                            .padding(vertical = 4.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // 1. Time Ruler (Tap or Drag anywhere to seek playhead)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .pointerInput(pxPerMs, totalDurationMs) {
                                        detectTapGestures { offset ->
                                            val ms = (offset.x / pxPerMs).toLong().coerceIn(0L, totalDurationMs)
                                            onSeekMs(ms)
                                        }
                                    }
                                    .pointerInput(pxPerMs, totalDurationMs) {
                                        detectHorizontalDragGestures { change, _ ->
                                            change.consume()
                                            val ms = (change.position.x / pxPerMs).toLong().coerceIn(0L, totalDurationMs)
                                            onSeekMs(ms)
                                        }
                                    }
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val totalSec = (totalDurationMs / 1000L).toInt() + 1
                                    val stepMs = if (timelineZoom < 0.8f) 2000L else 1000L
                                    var t = 0L
                                    while (t <= totalSec * 1000L) {
                                        val x = t * pxPerMs
                                        val isMajor = t % stepMs == 0L
                                        drawLine(
                                            color = if (isMajor) Color(0x88A8B3CA) else Color(0x386F7B94),
                                            start = Offset(x, if (isMajor) 6f else 14f),
                                            end = Offset(x, size.height),
                                            strokeWidth = if (isMajor) 2f else 1f
                                        )
                                        t += 500L
                                    }
                                    drawLine(
                                        color = Color(0x28FFFFFF),
                                        start = Offset(0f, size.height - 1f),
                                        end = Offset(size.width, size.height - 1f),
                                        strokeWidth = 1f
                                    )
                                }
                                // Second timestamp labels along the ruler
                                val stepSec = if (timelineZoom < 0.8f) 2 else 1
                                val maxSec = (totalDurationMs / 1000L).toInt() + 1
                                for (s in 0..maxSec step stepSec) {
                                    Text(
                                        text = "${s}s",
                                        fontSize = 9.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextMuted,
                                        modifier = Modifier.offset(x = (s * dpPerSecond + 3f).dp, y = 1.dp)
                                    )
                                }
                            }

                            // 2. Track V1: Video & Photos Proportional Blocks + Transition Diamonds
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .background(Color(0x14FFFFFF), RoundedCornerShape(10.dp))
                            ) {
                                if (visualSpans.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(onClick = onOpenUpload)
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
                                        Text("Tap to add videos or photos to Track V1", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                } else {
                                    visualSpans.forEachIndexed { idx, span ->
                                        val xDp = ((span.startMs / 1000f) * dpPerSecond).dp
                                        val wDp = ((span.effectiveDurationMs / 1000f) * dpPerSecond).coerceAtLeast(48f).dp
                                        val isSelected = span.clip.id == selectedClipId

                                        Box(
                                            modifier = Modifier
                                                .offset(x = xDp)
                                                .width(wDp)
                                                .fillMaxHeight()
                                                .padding(vertical = 2.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) AuroraCyan.copy(alpha = 0.28f) else Color(0xFF162033)
                                                )
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) AuroraCyan else Color(0x44FFFFFF),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable { onSelectClip(span.clip) }
                                                .testTag("timeline_clip_${span.clip.id}")
                                        ) {
                                            AsyncImage(
                                                model = span.clip.localUri.toUri(),
                                                contentDescription = span.clip.name,
                                                contentScale = ContentScale.Crop,
                                                alpha = 0.48f,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color(0x44000000), Color(0xAA06080F))
                                                        )
                                                    )
                                            )
                                            // Trim Handle Accents on selected clip
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterStart)
                                                        .width(4.dp)
                                                        .fillMaxHeight(0.65f)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(AuroraCyan)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.CenterEnd)
                                                        .width(4.dp)
                                                        .fillMaxHeight(0.65f)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(AuroraCyan)
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = span.clip.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = String.format(Locale.US, "%.1fs", span.effectiveDurationMs / 1000f),
                                                        fontSize = 9.sp,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        color = AuroraCyan
                                                    )
                                                    if (span.clip.speed != 1.0) {
                                                        Text(
                                                            text = "${span.clip.speed}x",
                                                            fontSize = 9.sp,
                                                            fontFamily = JetBrainsMonoFamily,
                                                            color = SuccessMint
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Transition Diamond between adjacent clips
                                        if (idx < visualSpans.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = xDp + wDp - 11.dp, y = 18.dp)
                                                    .size(22.dp)
                                                    .rotate(45f)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(ObsidianElevated)
                                                    .border(1.dp, GlassRimCyan, RoundedCornerShape(4.dp))
                                                    .clickable { onTapTransition(span.clip) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = span.clip.transitionName ?: "Transition",
                                                    tint = AuroraCyan,
                                                    modifier = Modifier.size(11.dp).rotate(-45f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Track T1: Text & Title Overlays
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(Color(0x107B5CFF), RoundedCornerShape(8.dp))
                                    .clickable(onClick = onTapTextTrack)
                            ) {
                                if (overlays.isEmpty()) {
                                    Text(
                                        text = "T · Text Overlays",
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 10.dp)
                                    )
                                } else {
                                    overlays.forEach { ov ->
                                        val xDp = ((ov.startMs / 1000f) * dpPerSecond).dp
                                        val wDp = (((ov.endMs - ov.startMs).coerceAtLeast(800L) / 1000f) * dpPerSecond)
                                            .coerceAtLeast(42f).dp
                                        Box(
                                            modifier = Modifier
                                                .offset(x = xDp)
                                                .width(wDp)
                                                .fillMaxHeight()
                                                .padding(vertical = 3.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AuroraViolet.copy(alpha = 0.35f))
                                                .border(1.dp, AuroraViolet.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 6.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = ov.text,
                                                fontSize = 10.sp,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Track CC: Captions Lane
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(Color(0x1034D399), RoundedCornerShape(8.dp))
                                    .clickable(onClick = onTapCaptionsTrack)
                            ) {
                                if (captions.isEmpty()) {
                                    Text(
                                        text = "CC · Captions & Subtitles",
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 10.dp)
                                    )
                                } else {
                                    captions.forEach { cap ->
                                        val xDp = ((cap.startMs / 1000f) * dpPerSecond).dp
                                        val wDp = (((cap.endMs - cap.startMs).coerceAtLeast(600L) / 1000f) * dpPerSecond)
                                            .coerceAtLeast(38f).dp
                                        Box(
                                            modifier = Modifier
                                                .offset(x = xDp)
                                                .width(wDp)
                                                .fillMaxHeight()
                                                .padding(vertical = 3.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(SuccessMint.copy(alpha = 0.24f))
                                                .border(1.dp, SuccessMint.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 6.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = cap.text,
                                                fontSize = 10.sp,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // 5. Track A1: Audio / Voiceover / Music / SFX with Waveform Canvas
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .background(Color(0x145BB8FF), RoundedCornerShape(10.dp))
                            ) {
                                if (audioClips.isEmpty()) {
                                    Text(
                                        text = "A1 · Voiceover, Music & SFX",
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 10.dp)
                                    )
                                } else {
                                    audioClips.forEach { aClip ->
                                        val xDp = ((aClip.timelineStartMs / 1000f) * dpPerSecond).dp
                                        val durMs = (aClip.trimEndMs - aClip.trimStartMs).coerceAtLeast(800L)
                                        val wDp = ((durMs / 1000f) * dpPerSecond).coerceAtLeast(54f).dp
                                        val isSelected = aClip.id == selectedClipId
                                        Box(
                                            modifier = Modifier
                                                .offset(x = xDp)
                                                .width(wDp)
                                                .fillMaxHeight()
                                                .padding(vertical = 3.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) AuroraSkyBlue.copy(alpha = 0.34f)
                                                    else Color(0x285BB8FF)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) AuroraCyan else Color(0x665BB8FF),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable { onTapAudioClip(aClip) }
                                        ) {
                                            // Deterministic Audio Waveform Visualization
                                            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp)) {
                                                val barSpacing = 6f
                                                val count = (size.width / barSpacing).toInt().coerceAtLeast(4)
                                                val seed = aClip.id.hashCode().toFloat()
                                                val volFactor = aClip.volume.toFloat().coerceIn(0.15f, 1.5f)
                                                for (i in 0 until count) {
                                                    val amp = (0.28f + 0.65f * abs(sin(i * 0.65f + seed))) * volFactor.coerceAtMost(1f)
                                                    val barH = (size.height * amp).coerceIn(4f, size.height)
                                                    val x = i * barSpacing + 2f
                                                    val yTop = (size.height - barH) / 2f
                                                    drawLine(
                                                        color = AuroraCyan.copy(alpha = 0.52f),
                                                        start = Offset(x, yTop),
                                                        end = Offset(x, yTop + barH),
                                                        strokeWidth = 3f
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = aClip.name,
                                                    fontSize = 10.sp,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (aClip.volume <= 0.01) {
                                                    Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Muted", tint = DangerCoral, modifier = Modifier.size(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Full-Height Playhead Scrubber Needle
                        Box(
                            modifier = Modifier
                                .offset(x = (playheadOffsetDp - 7.dp).coerceAtLeast(0.dp))
                                .width(14.dp)
                                .height(198.dp)
                                .testTag("timeline_playhead"),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val headPath = Path().apply {
                                    moveTo(cx - 7f, 0f)
                                    lineTo(cx + 7f, 0f)
                                    lineTo(cx + 7f, 11f)
                                    lineTo(cx, 19f)
                                    lineTo(cx - 7f, 11f)
                                    close()
                                }
                                drawPath(headPath, color = AuroraCyan)
                                drawLine(
                                    color = AuroraCyan,
                                    start = Offset(cx, 18f),
                                    end = Offset(cx, size.height),
                                    strokeWidth = 3f
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackBadgePill(label: String, color: Color, height: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.42f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EditorDockTabRow(
    activeDockTab: EditorDockTab,
    onSelectTab: (EditorDockTab) -> Unit
) {
    val strings = LocalAppStrings.current
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tabs = listOf(
            EditorDockTab.BASIC to "Basic",
            EditorDockTab.MOTION to "Motion & Keyframes",
            EditorDockTab.TRANSITIONS to strings.transitions,
            EditorDockTab.EFFECTS to strings.effects,
            EditorDockTab.COLOR_BG to "${strings.colorGrading} & BG",
            EditorDockTab.TEXT to strings.textEditor
        )
        items(tabs) { (tab, label) ->
            FilterChip(
                selected = activeDockTab == tab,
                onClick = { onSelectTab(tab) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AuroraCyan.copy(alpha = 0.28f),
                    selectedLabelColor = TextPrimary,
                    labelColor = TextSecondary
                ),
                modifier = Modifier.testTag("editor_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun EditorInspectorCard(
    project: VideoProject?,
    selectedClip: TimelineClip?,
    overlays: List<TextOverlayItem>,
    activeDockTab: EditorDockTab,
    onUpdateClip: (String, TimelineClip) -> Unit,
    onSplitClip: (String, TimelineClip) -> Unit,
    onDuplicateClip: (String, TimelineClip) -> Unit,
    onDeleteClip: (String, String) -> Unit,
    onApplyTransitionAll: (String, String, Long) -> Unit,
    onUpdateProject: (VideoProject) -> Unit,
    onSaveTextOverlay: (String, TextOverlayItem) -> Unit,
    onDeleteTextOverlay: (String, String) -> Unit
) {
    val pid = project?.id ?: return
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (activeDockTab) {
                EditorDockTab.BASIC -> {
                    if (selectedClip == null) {
                        Text("Select or upload a clip to edit.", color = TextSecondary)
                    } else {
                        BasicToolsPanel(
                            clip = selectedClip,
                            project = project,
                            onUpdateClip = { onUpdateClip(pid, it) },
                            onSplit = { onSplitClip(pid, selectedClip) },
                            onDuplicate = { onDuplicateClip(pid, selectedClip) },
                            onDelete = { onDeleteClip(pid, selectedClip.id) },
                            onUpdateProjectRatio = { onUpdateProject(project.copy(aspectRatio = it)) }
                        )
                    }
                }
                EditorDockTab.MOTION -> {
                    if (selectedClip == null) {
                        Text("Select a clip to animate keyframes.", color = TextSecondary)
                    } else {
                        MotionKeyframesPanel(
                            clip = selectedClip,
                            onUpdateClip = { onUpdateClip(pid, it) }
                        )
                    }
                }
                EditorDockTab.TRANSITIONS -> {
                    TransitionsPanel(
                        clip = selectedClip,
                        onUpdateClip = { if (selectedClip != null) onUpdateClip(pid, it) },
                        onApplyAll = { name, dur -> onApplyTransitionAll(pid, name, dur) }
                    )
                }
                EditorDockTab.EFFECTS -> {
                    if (selectedClip == null) {
                        Text("Select a clip to apply filters & effects.", color = TextSecondary)
                    } else {
                        EffectsFiltersPanel(
                            clip = selectedClip,
                            onUpdateClip = { onUpdateClip(pid, it) }
                        )
                    }
                }
                EditorDockTab.COLOR_BG -> {
                    ColorGradingAndBgPanel(
                        project = project,
                        selectedClip = selectedClip,
                        onUpdateProject = onUpdateProject,
                        onUpdateClip = { if (selectedClip != null) onUpdateClip(pid, it) }
                    )
                }
                EditorDockTab.TEXT -> {
                    TextOverlaysPanel(
                        projectId = pid,
                        overlays = overlays,
                        onSave = { onSaveTextOverlay(pid, it) },
                        onDelete = { onDeleteTextOverlay(pid, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicToolsPanel(
    clip: TimelineClip,
    project: VideoProject,
    onUpdateClip: (TimelineClip) -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onUpdateProjectRatio: (String) -> Unit
) {
    var trimStart by remember(clip.id, clip.trimStartMs) { mutableFloatStateOf(clip.trimStartMs.toFloat()) }
    var trimEnd by remember(clip.id, clip.trimEndMs) { mutableFloatStateOf(clip.trimEndMs.toFloat()) }
    var speed by remember(clip.id, clip.speed) { mutableFloatStateOf(clip.speed.toFloat()) }
    var opacity by remember(clip.id, clip.opacity) { mutableFloatStateOf(clip.opacity.toFloat()) }
    var volume by remember(clip.id, clip.volume) { mutableFloatStateOf(clip.volume.toFloat()) }

    Text("Editing: ${clip.name}", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSplit, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.ContentCut, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Split", color = TextPrimary)
        }
        OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = AuroraCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Duplicate", color = TextPrimary)
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = DangerCoral, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Delete", color = DangerCoral)
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { onUpdateClip(clip.copy(rotationDeg = (clip.rotationDeg + 90.0) % 360.0)) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Rotate", color = TextPrimary)
        }
        OutlinedButton(
            onClick = { onUpdateClip(clip.copy(flipHorizontal = !clip.flipHorizontal)) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Flip, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Flip", color = TextPrimary)
        }
        OutlinedButton(
            onClick = { onUpdateClip(clip.copy(isFrozen = !clip.isFrozen)) },
            modifier = Modifier.weight(1f)
        ) {
            Text(if (clip.isFrozen) "Frozen ✓" else "Freeze", color = if (clip.isFrozen) SuccessMint else TextPrimary)
        }
    }

    val maxDur = clip.durationMs.coerceAtLeast(1000L).toFloat()
    Text(
        "Trim Range: ${(trimStart / 1000f).let { String.format(Locale.US, "%.1fs", it) }} – ${(trimEnd / 1000f).let { String.format(Locale.US, "%.1fs", it) }}",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )
    Slider(
        value = trimStart.coerceIn(0f, (trimEnd - 500f).coerceAtLeast(0f)),
        onValueChange = { trimStart = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(trimStartMs = trimStart.toLong())) },
        valueRange = 0f..maxDur,
        colors = SliderDefaults.colors(thumbColor = AuroraCyan, activeTrackColor = AuroraCyan)
    )
    Slider(
        value = trimEnd.coerceIn((trimStart + 500f).coerceAtMost(maxDur), maxDur),
        onValueChange = { trimEnd = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(trimEndMs = trimEnd.toLong())) },
        valueRange = 500f..maxDur,
        colors = SliderDefaults.colors(thumbColor = AuroraViolet, activeTrackColor = AuroraViolet)
    )

    Text("Speed: ${String.format(Locale.US, "%.2fx", speed)} (Slow Motion / Fast Motion)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Slider(
        value = speed,
        onValueChange = { speed = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(speed = speed.toDouble())) },
        valueRange = 0.25f..4.0f,
        colors = SliderDefaults.colors(thumbColor = AuroraCyan, activeTrackColor = AuroraCyan)
    )

    Text("Opacity: ${(opacity * 100).toInt()}% · Volume: ${(volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Slider(
        value = opacity,
        onValueChange = { opacity = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(opacity = opacity.toDouble())) },
        valueRange = 0f..1f
    )
    Slider(
        value = volume,
        onValueChange = { volume = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(volume = volume.toDouble())) },
        valueRange = 0f..2f
    )

    Text("Crop / Canvas Aspect Ratio", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MedoTemplatesCatalog.aspectRatios) { ratio ->
            FilterChip(
                selected = project.aspectRatio == ratio,
                onClick = { onUpdateProjectRatio(ratio) },
                label = { Text(ratio) }
            )
        }
    }
}

@Composable
private fun MotionKeyframesPanel(
    clip: TimelineClip,
    onUpdateClip: (TimelineClip) -> Unit
) {
    var zoomStart by remember(clip.id, clip.keyframeZoomStart) { mutableFloatStateOf(clip.keyframeZoomStart.toFloat()) }
    var zoomEnd by remember(clip.id, clip.keyframeZoomEnd) { mutableFloatStateOf(clip.keyframeZoomEnd.toFloat()) }
    var panX by remember(clip.id, clip.keyframePanX) { mutableFloatStateOf(clip.keyframePanX.toFloat()) }
    var panY by remember(clip.id, clip.keyframePanY) { mutableFloatStateOf(clip.keyframePanY.toFloat()) }

    Text("Keyframe Motion · ${clip.name}", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = false,
            onClick = {
                zoomStart = 1.0f; zoomEnd = 1.25f
                onUpdateClip(clip.copy(keyframeZoomStart = 1.0, keyframeZoomEnd = 1.25))
            },
            label = { Text("Zoom In") }
        )
        FilterChip(
            selected = false,
            onClick = {
                zoomStart = 1.25f; zoomEnd = 1.0f
                onUpdateClip(clip.copy(keyframeZoomStart = 1.25, keyframeZoomEnd = 1.0))
            },
            label = { Text("Zoom Out") }
        )
        FilterChip(
            selected = false,
            onClick = {
                panX = 0.25f; panY = 0f
                onUpdateClip(clip.copy(keyframePanX = 0.25, keyframePanY = 0.0))
            },
            label = { Text("Smooth Pan") }
        )
    }
    Text("Start Scale: ${String.format(Locale.US, "%.2fx", zoomStart)} → End Scale: ${String.format(Locale.US, "%.2fx", zoomEnd)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Slider(
        value = zoomStart,
        onValueChange = { zoomStart = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(keyframeZoomStart = zoomStart.toDouble())) },
        valueRange = 0.5f..2.5f
    )
    Slider(
        value = zoomEnd,
        onValueChange = { zoomEnd = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(keyframeZoomEnd = zoomEnd.toDouble())) },
        valueRange = 0.5f..2.5f
    )
    Text("Pan X: ${String.format(Locale.US, "%.2f", panX)} · Pan Y: ${String.format(Locale.US, "%.2f", panY)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Slider(
        value = panX,
        onValueChange = { panX = it },
        onValueChangeFinished = { onUpdateClip(clip.copy(keyframePanX = panX.toDouble())) },
        valueRange = -1f..1f
    )
}

@Composable
private fun TransitionsPanel(
    clip: TimelineClip?,
    onUpdateClip: (TimelineClip) -> Unit,
    onApplyAll: (String, Long) -> Unit
) {
    var selectedTransition by remember(clip?.transitionName) {
        mutableStateOf(clip?.transitionName ?: "Cross Dissolve")
    }
    var durationMs by remember(clip?.transitionDurationMs) {
        mutableFloatStateOf((clip?.transitionDurationMs ?: 500L).toFloat())
    }

    Text("Transitions Library (${MedoTemplatesCatalog.transitions.size})", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MedoTemplatesCatalog.transitions) { tr ->
            FilterChip(
                selected = selectedTransition == tr,
                onClick = {
                    selectedTransition = tr
                    clip?.let { onUpdateClip(it.copy(transitionName = tr, transitionDurationMs = durationMs.toLong())) }
                },
                label = { Text(tr) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AuroraCyan.copy(alpha = 0.28f),
                    selectedLabelColor = TextPrimary,
                    labelColor = TextSecondary
                )
            )
        }
    }
    Text("Transition Duration: ${(durationMs / 1000f).let { String.format(Locale.US, "%.2fs", it) }}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Slider(
        value = durationMs,
        onValueChange = { durationMs = it },
        onValueChangeFinished = {
            clip?.let { onUpdateClip(it.copy(transitionDurationMs = durationMs.toLong())) }
        },
        valueRange = 200f..3000f
    )
    Button(
        onClick = { onApplyAll(selectedTransition, durationMs.toLong()) },
        colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Apply \"$selectedTransition\" to All Scenes")
    }
}

@Composable
private fun EffectsFiltersPanel(
    clip: TimelineClip,
    onUpdateClip: (TimelineClip) -> Unit
) {
    Text("Filters & Visual Effects", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MedoTemplatesCatalog.filters) { filter ->
            FilterChip(
                selected = clip.filterName == filter,
                onClick = { onUpdateClip(clip.copy(filterName = filter)) },
                label = { Text(filter) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AuroraViolet.copy(alpha = 0.35f),
                    selectedLabelColor = TextPrimary,
                    labelColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun ColorGradingAndBgPanel(
    project: VideoProject,
    selectedClip: TimelineClip?,
    onUpdateProject: (VideoProject) -> Unit,
    onUpdateClip: (TimelineClip) -> Unit
) {
    var brightness by remember(project.brightness) { mutableFloatStateOf(project.brightness.toFloat()) }
    var contrast by remember(project.contrast) { mutableFloatStateOf(project.contrast.toFloat()) }
    var saturation by remember(project.saturation) { mutableFloatStateOf(project.saturation.toFloat()) }
    var exposure by remember(project.exposure) { mutableFloatStateOf(project.exposure.toFloat()) }
    var temperature by remember(project.temperature) { mutableFloatStateOf(project.temperature.toFloat()) }
    var tint by remember(project.tint) { mutableFloatStateOf(project.tint.toFloat()) }
    var highlights by remember(project.highlights) { mutableFloatStateOf(project.highlights.toFloat()) }
    var shadows by remember(project.shadows) { mutableFloatStateOf(project.shadows.toFloat()) }
    var sharpen by remember(project.sharpen) { mutableFloatStateOf(project.sharpen.toFloat()) }

    Text("Color Grading", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)
    val sliders = listOf(
        Triple("Brightness", brightness, -0.5f..0.5f),
        Triple("Contrast", contrast, 0.5f..2.0f),
        Triple("Saturation", saturation, 0f..2.0f),
        Triple("Exposure", exposure, -1f..1f),
        Triple("Temperature", temperature, -0.5f..0.5f),
        Triple("Tint", tint, -0.5f..0.5f),
        Triple("Highlights", highlights, -0.5f..0.5f),
        Triple("Shadows", shadows, -0.5f..0.5f),
        Triple("Sharpen", sharpen, 0f..1f)
    )
    sliders.forEachIndexed { idx, (label, value, range) ->
        Text("$label: ${String.format(Locale.US, "%.2f", value)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Slider(
            value = value,
            onValueChange = { v ->
                when (idx) {
                    0 -> brightness = v
                    1 -> contrast = v
                    2 -> saturation = v
                    3 -> exposure = v
                    4 -> temperature = v
                    5 -> tint = v
                    6 -> highlights = v
                    7 -> shadows = v
                    8 -> sharpen = v
                }
            },
            onValueChangeFinished = {
                onUpdateProject(
                    project.copy(
                        brightness = brightness.toDouble(),
                        contrast = contrast.toDouble(),
                        saturation = saturation.toDouble(),
                        exposure = exposure.toDouble(),
                        temperature = temperature.toDouble(),
                        tint = tint.toDouble(),
                        highlights = highlights.toDouble(),
                        shadows = shadows.toDouble(),
                        sharpen = sharpen.toDouble()
                    )
                )
            },
            valueRange = range
        )
    }

    selectedClip?.let { clip ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Chroma Key & Background Isolation", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text("Isolate green/blue screen & layer alpha", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Switch(
                checked = clip.chromaKeyEnabled,
                onCheckedChange = { onUpdateClip(clip.copy(chromaKeyEnabled = it)) }
            )
        }
    }
}

@Composable
private fun TextOverlaysPanel(
    projectId: String,
    overlays: List<TextOverlayItem>,
    onSave: (TextOverlayItem) -> Unit,
    onDelete: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var isTitle by remember { mutableStateOf(true) }
    var selectedAnim by remember { mutableStateOf("Glow Reveal") }
    var fontKey by remember { mutableStateOf("cairo") }
    var fontSize by remember { mutableFloatStateOf(30f) }

    Text("Text & Title Editor (RTL & Arabic Supported)", style = MaterialTheme.typography.titleSmall, color = AuroraCyan)
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Enter Title or Subtitle", color = TextSecondary) },
        modifier = Modifier.fillMaxWidth().testTag("text_overlay_input"),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedBorderColor = AuroraCyan
        )
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(MedoTemplatesCatalog.textAnimations) { anim ->
            FilterChip(
                selected = selectedAnim == anim,
                onClick = { selectedAnim = anim },
                label = { Text(anim) }
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("space_grotesk" to "Display", "cairo" to "Arabic Cairo", "jetbrains_mono" to "Mono").forEach { (key, label) ->
            FilterChip(
                selected = fontKey == key,
                onClick = { fontKey = key },
                label = { Text(label) }
            )
        }
    }
    Text("Size: ${fontSize.toInt()}sp", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 16f..72f)
    Button(
        onClick = {
            if (text.isNotBlank()) {
                onSave(
                    TextOverlayItem(
                        projectId = projectId,
                        text = text.trim(),
                        isTitle = isTitle,
                        fontKey = fontKey,
                        fontSizeSp = fontSize.toDouble(),
                        animationType = selectedAnim,
                        startMs = 0L,
                        endMs = 4000L
                    )
                )
                text = ""
            }
        },
        colors = ButtonDefaults.buttonColors(containerColor = AuroraCyan, contentColor = ObsidianVoid),
        modifier = Modifier.fillMaxWidth().testTag("add_text_overlay_btn")
    ) {
        Text("Add Text to Timeline", fontWeight = FontWeight.Bold)
    }

    overlays.forEach { ov ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${ov.text} (${ov.animationType})", color = TextPrimary, modifier = Modifier.weight(1f), maxLines = 1)
            IconButton(onClick = { onDelete(ov.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete text", tint = DangerCoral)
            }
        }
    }
}

private fun formatTimecode(ms: Long): String {
    val totalSec = ms / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return String.format(Locale.US, "%02d:%02d.%d", min, sec, tenths)
}
