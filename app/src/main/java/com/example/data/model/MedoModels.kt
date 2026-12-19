package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = "en",
    val storageUsedBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(100),
        "email" to email.take(160),
        "photoUrl" to photoUrl?.take(500),
        "preferredLanguage" to preferredLanguage,
        "storageUsedBytes" to storageUsedBytes.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@IgnoreExtraProperties
data class VideoProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Project",
    val style: String = "Cinematic",
    val aspectRatio: String = "16:9",
    val resolutionLabel: String = "4K",
    val fps: Int = 30,
    val status: String = "draft",
    val durationMs: Long = 0L,
    val mediaCount: Int = 0,
    val captionCount: Int = 0,
    val thumbnailLabel: String? = null,
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val exposure: Double = 0.0,
    val temperature: Double = 0.0,
    val tint: Double = 0.0,
    val highlights: Double = 0.0,
    val shadows: Double = 0.0,
    val sharpen: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title.ifBlank { "Untitled Project" }.take(120),
        "style" to style.ifBlank { "Cinematic" }.take(40),
        "aspectRatio" to aspectRatio,
        "resolutionLabel" to resolutionLabel,
        "fps" to fps.coerceIn(24, 60),
        "status" to status,
        "durationMs" to durationMs.coerceAtLeast(0L),
        "mediaCount" to mediaCount.coerceAtLeast(0),
        "captionCount" to captionCount.coerceAtLeast(0),
        "thumbnailLabel" to thumbnailLabel?.take(500),
        "brightness" to brightness.coerceIn(-1.0, 1.0),
        "contrast" to contrast.coerceIn(0.0, 3.0),
        "saturation" to saturation.coerceIn(0.0, 3.0),
        "exposure" to exposure.coerceIn(-2.0, 2.0),
        "temperature" to temperature.coerceIn(-1.0, 1.0),
        "tint" to tint.coerceIn(-1.0, 1.0),
        "highlights" to highlights.coerceIn(-1.0, 1.0),
        "shadows" to shadows.coerceIn(-1.0, 1.0),
        "sharpen" to sharpen.coerceIn(0.0, 1.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@IgnoreExtraProperties
data class TimelineClip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val name: String = "",
    val mediaType: String = "video",
    val localUri: String = "",
    val mimeType: String = "video/mp4",
    val durationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val timelineStartMs: Long = 0L,
    val speed: Double = 1.0,
    val volume: Double = 1.0,
    val opacity: Double = 1.0,
    val rotationDeg: Double = 0.0,
    val flipHorizontal: Boolean = false,
    val isReversed: Boolean = false,
    val isFrozen: Boolean = false,
    val filterName: String? = "None",
    val transitionName: String? = "Cross Dissolve",
    val transitionDurationMs: Long = 500L,
    val keyframeZoomStart: Double = 1.0,
    val keyframeZoomEnd: Double = 1.0,
    val keyframePanX: Double = 0.0,
    val keyframePanY: Double = 0.0,
    val chromaKeyEnabled: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "projectId" to projectId,
        "name" to name.ifBlank { "Clip" }.take(160),
        "mediaType" to mediaType,
        "localUri" to localUri.take(1000),
        "mimeType" to mimeType.ifBlank { "application/octet-stream" }.take(80),
        "durationMs" to durationMs.coerceAtLeast(0L),
        "trimStartMs" to trimStartMs.coerceAtLeast(0L),
        "trimEndMs" to trimEndMs.coerceAtLeast(0L),
        "timelineStartMs" to timelineStartMs.coerceAtLeast(0L),
        "speed" to speed.coerceIn(0.25, 4.0),
        "volume" to volume.coerceIn(0.0, 2.0),
        "opacity" to opacity.coerceIn(0.0, 1.0),
        "rotationDeg" to rotationDeg.coerceIn(-360.0, 360.0),
        "flipHorizontal" to flipHorizontal,
        "isReversed" to isReversed,
        "isFrozen" to isFrozen,
        "filterName" to filterName?.take(40),
        "transitionName" to transitionName?.take(40),
        "transitionDurationMs" to transitionDurationMs.coerceIn(0L, 5000L),
        "keyframeZoomStart" to keyframeZoomStart.coerceIn(0.5, 3.0),
        "keyframeZoomEnd" to keyframeZoomEnd.coerceIn(0.5, 3.0),
        "keyframePanX" to keyframePanX.coerceIn(-1.0, 1.0),
        "keyframePanY" to keyframePanY.coerceIn(-1.0, 1.0),
        "chromaKeyEnabled" to chromaKeyEnabled,
        "fadeInMs" to fadeInMs.coerceIn(0L, 5000L),
        "fadeOutMs" to fadeOutMs.coerceIn(0L, 5000L),
        "orderIndex" to orderIndex.coerceAtLeast(0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@IgnoreExtraProperties
data class CaptionSegment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val text: String = "",
    val translatedText: String? = null,
    val startMs: Long = 0L,
    val endMs: Long = 2500L,
    val templateStyle: String = "Modern Captions",
    val fontKey: String? = "cairo",
    val fontSizeSp: Double = 22.0,
    val textColorHex: String? = "#FFFFFF",
    val bgColorHex: String? = "#88090B14",
    val languageCode: String = "en",
    val bilingualEnabled: Boolean = false,
    val wordHighlight: Boolean = true,
    val orderIndex: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "projectId" to projectId,
        "text" to text.ifBlank { "..." }.take(500),
        "translatedText" to translatedText?.take(500),
        "startMs" to startMs.coerceAtLeast(0L),
        "endMs" to endMs.coerceAtLeast(startMs),
        "templateStyle" to templateStyle.take(40),
        "fontKey" to fontKey?.take(40),
        "fontSizeSp" to fontSizeSp.coerceIn(10.0, 72.0),
        "textColorHex" to textColorHex?.take(12),
        "bgColorHex" to bgColorHex?.take(12),
        "languageCode" to languageCode.take(16),
        "bilingualEnabled" to bilingualEnabled,
        "wordHighlight" to wordHighlight,
        "orderIndex" to orderIndex.coerceAtLeast(0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>
}

@IgnoreExtraProperties
data class TextOverlayItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val text: String = "",
    val isTitle: Boolean = false,
    val fontKey: String = "space_grotesk",
    val fontSizeSp: Double = 32.0,
    val colorHex: String = "#FFFFFF",
    val alignment: String = "center",
    val animationType: String = "Fade In",
    val startMs: Long = 0L,
    val endMs: Long = 4000L,
    val posX: Double = 0.5,
    val posY: Double = 0.5,
    val hasShadow: Boolean = true,
    val hasOutline: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "projectId" to projectId,
        "text" to text.ifBlank { "Title" }.take(300),
        "isTitle" to isTitle,
        "fontKey" to fontKey.take(40),
        "fontSizeSp" to fontSizeSp.coerceIn(12.0, 96.0),
        "colorHex" to colorHex.take(12),
        "alignment" to alignment,
        "animationType" to animationType.take(40),
        "startMs" to startMs.coerceAtLeast(0L),
        "endMs" to endMs.coerceAtLeast(startMs),
        "posX" to posX.coerceIn(0.0, 1.0),
        "posY" to posY.coerceIn(0.0, 1.0),
        "hasShadow" to hasShadow,
        "hasOutline" to hasOutline,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class VideoTemplate(
    val id: String,
    val name: String,
    val category: String,
    val aspectRatio: String,
    val style: String,
    val defaultDurationSec: Int,
    val transition: String,
    val filter: String,
    val captionStyle: String,
    val titlePlaceholder: String,
    val accentHex: Long
)

data class ExportSettings(
    val resolution: String = "4K",
    val codec: String = "H.264",
    val fps: Int = 30,
    val aspectRatio: String = "16:9",
    val videoBitrateMbps: Float = 35f,
    val audioBitrateKbps: Int = 256,
    val burnInCaptions: Boolean = true
)

data class AiSceneDecision(
    val clipIndex: Int,
    val clipName: String,
    val durationMs: Long,
    val transition: String,
    val filter: String,
    val reason: String,
    val overlayTitle: String? = null
)

data class AiAutoEditPlan(
    val summary: String,
    val suggestedStyle: String,
    val audioDuckingPercent: Int,
    val scenes: List<AiSceneDecision>
)
