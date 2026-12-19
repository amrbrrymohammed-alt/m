package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CaptionSegment
import com.example.data.model.TextOverlayItem
import com.example.data.model.TimelineClip
import com.example.data.model.UserProfile
import com.example.data.model.VideoProject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class MedoRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun projectsCol(uid: String) = userDoc(uid).collection("projects")
    private fun projectDoc(uid: String, projectId: String) = projectsCol(uid).document(projectId)
    private fun clipsCol(uid: String, projectId: String) = projectDoc(uid, projectId).collection("clips")
    private fun captionsCol(uid: String, projectId: String) = projectDoc(uid, projectId).collection("captions")
    private fun overlaysCol(uid: String, projectId: String) = projectDoc(uid, projectId).collection("textOverlays")

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val docRef = userDoc(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?,
        preferredLanguage: String = "en"
    ): UserProfile {
        val uid = requireUserId()
        val docRef = userDoc(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return existing
            }
            val profile = UserProfile(
                id = uid,
                userId = uid,
                displayName = displayName.ifBlank { "MEDO Creator" }.take(100),
                email = email.take(160),
                photoUrl = photoUrl?.take(500),
                preferredLanguage = preferredLanguage,
                storageUsedBytes = 0L
            )
            docRef.set(profile.toCreateMap()).await()
            profile
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateUserLanguage(languageCode: String) {
        val uid = requireUserId()
        val docRef = userDoc(uid)
        try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java)
                if (existing != null && existing.createdAt != null) {
                    docRef.set(existing.copy(preferredLanguage = languageCode, updatedAt = null)).await()
                    return
                }
            }
            val currentUser = auth.currentUser
            ensureUserProfile(
                displayName = currentUser?.displayName ?: "MEDO Creator",
                email = currentUser?.email ?: "",
                photoUrl = currentUser?.photoUrl?.toString(),
                preferredLanguage = languageCode
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun updateStorageUsed(storageBytes: Long) {
        val uid = requireUserId()
        val docRef = userDoc(uid)
        try {
            val snap = docRef.get().await()
            val existing = snap.toObject(UserProfile::class.java) ?: return
            if (existing.createdAt == null) return
            docRef.set(existing.copy(storageUsedBytes = storageBytes.coerceAtLeast(0L), updatedAt = null)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun updateUserDisplayName(displayName: String) {
        val cleaned = displayName.trim().take(100)
        if (cleaned.isBlank()) return
        val uid = requireUserId()
        val docRef = userDoc(uid)
        try {
            val snap = docRef.get().await()
            val existing = snap.toObject(UserProfile::class.java) ?: return
            if (existing.createdAt == null) return
            docRef.set(existing.copy(displayName = cleaned, updatedAt = null)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    fun observeProjects(uid: String): Flow<List<VideoProject>> = flow {
        val colRef = projectsCol(uid)
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VideoProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    fun observeProject(uid: String, projectId: String): Flow<VideoProject?> = flow {
        val docRef = projectDoc(uid, projectId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            VideoProject::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun createProject(
        title: String,
        style: String = "Cinematic",
        aspectRatio: String = "16:9",
        resolutionLabel: String = "4K",
        fps: Int = 30
    ): String {
        val uid = requireUserId()
        val docRef = projectsCol(uid).document()
        val project = VideoProject(
            userId = uid,
            title = title.ifBlank { "Untitled Project" },
            style = style,
            aspectRatio = aspectRatio,
            resolutionLabel = resolutionLabel,
            fps = fps,
            status = "draft"
        )
        return try {
            docRef.set(project.toCreateMap()).await()
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun getProject(projectId: String): VideoProject? {
        val uid = requireUserId()
        val docRef = projectDoc(uid, projectId)
        return try {
            docRef.get().await().toObject(
                VideoProject::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }
    }

    suspend fun updateProject(project: VideoProject) {
        val uid = requireUserId()
        require(project.id.isNotBlank()) { "Project ID must not be blank for update" }
        val docRef = projectDoc(uid, project.id)
        try {
            val existing = project.createdAt ?: docRef.get().await().getTimestamp("createdAt")
            requireNotNull(existing) { "Project createdAt must not be null for update" }
            docRef.set(project.copy(userId = uid, createdAt = existing, updatedAt = null)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun duplicateProject(sourceProjectId: String, copySuffix: String = "Copy"): String {
        val uid = requireUserId()
        val src = getProject(sourceProjectId) ?: error("Project not found")
        val newTitle = "${src.title} ($copySuffix)".take(120)
        val newId = createProject(
            title = newTitle,
            style = src.style,
            aspectRatio = src.aspectRatio,
            resolutionLabel = src.resolutionLabel,
            fps = src.fps
        )
        val newProjRef = projectDoc(uid, newId)
        try {
            val clips = clipsCol(uid, sourceProjectId).get().await().toObjects(TimelineClip::class.java)
            val captions = captionsCol(uid, sourceProjectId).get().await().toObjects(CaptionSegment::class.java)
            val overlays = overlaysCol(uid, sourceProjectId).get().await().toObjects(TextOverlayItem::class.java)

            val batch = db.batch()
            clips.forEach { clip ->
                val ref = clipsCol(uid, newId).document()
                batch.set(ref, clip.copy(id = "", userId = uid, projectId = newId).toCreateMap())
            }
            captions.forEach { cap ->
                val ref = captionsCol(uid, newId).document()
                batch.set(ref, cap.copy(id = "", userId = uid, projectId = newId).toCreateMap())
            }
            overlays.forEach { ov ->
                val ref = overlaysCol(uid, newId).document()
                batch.set(ref, ov.copy(id = "", userId = uid, projectId = newId).toCreateMap())
            }
            batch.commit().await()

            val createdSnap = newProjRef.get().await().toObject(VideoProject::class.java)
            if (createdSnap != null && createdSnap.createdAt != null) {
                newProjRef.set(
                    createdSnap.copy(
                        durationMs = src.durationMs,
                        mediaCount = clips.size,
                        captionCount = captions.size,
                        brightness = src.brightness,
                        contrast = src.contrast,
                        saturation = src.saturation,
                        exposure = src.exposure,
                        temperature = src.temperature,
                        tint = src.tint,
                        highlights = src.highlights,
                        shadows = src.shadows,
                        sharpen = src.sharpen,
                        updatedAt = null
                    )
                ).await()
            }
            return newId
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, newProjRef.path)
            throw e
        }
    }

    suspend fun deleteProject(projectId: String) {
        val uid = requireUserId()
        val docRef = projectDoc(uid, projectId)
        try {
            val clips = clipsCol(uid, projectId).get().await().documents
            val captions = captionsCol(uid, projectId).get().await().documents
            val overlays = overlaysCol(uid, projectId).get().await().documents
            val batch = db.batch()
            clips.forEach { batch.delete(it.reference) }
            captions.forEach { batch.delete(it.reference) }
            overlays.forEach { batch.delete(it.reference) }
            batch.delete(docRef)
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observeClips(uid: String, projectId: String): Flow<List<TimelineClip>> = flow {
        val colRef = clipsCol(uid, projectId)
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TimelineClip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun addClip(projectId: String, clip: TimelineClip): String {
        val uid = requireUserId()
        val docRef = clipsCol(uid, projectId).document()
        val prepared = clip.copy(userId = uid, projectId = projectId)
        return try {
            docRef.set(prepared.toCreateMap()).await()
            recalculateProjectMetrics(uid, projectId)
            docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateClip(projectId: String, clip: TimelineClip) {
        val uid = requireUserId()
        require(clip.id.isNotBlank()) { "Clip ID must not be blank for update" }
        val docRef = clipsCol(uid, projectId).document(clip.id)
        try {
            val existing = clip.createdAt ?: docRef.get().await().getTimestamp("createdAt")
            requireNotNull(existing) { "Clip createdAt must not be null for update" }
            docRef.set(clip.copy(userId = uid, projectId = projectId, createdAt = existing, updatedAt = null)).await()
            recalculateProjectMetrics(uid, projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteClip(projectId: String, clipId: String) {
        val uid = requireUserId()
        val docRef = clipsCol(uid, projectId).document(clipId)
        try {
            docRef.delete().await()
            recalculateProjectMetrics(uid, projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun reorderClips(projectId: String, orderedClips: List<TimelineClip>) {
        val uid = requireUserId()
        val path = clipsCol(uid, projectId).path
        try {
            val batch = db.batch()
            var timelineCursor = 0L
            orderedClips.forEachIndexed { index, clip ->
                if (clip.id.isNotBlank() && clip.createdAt != null) {
                    val effectiveDur = ((clip.trimEndMs - clip.trimStartMs).coerceAtLeast(500L) / clip.speed.coerceAtLeast(0.25)).toLong()
                    val isVisual = clip.mediaType in listOf("video", "image")
                    val startMs = if (isVisual) timelineCursor else clip.timelineStartMs
                    if (isVisual) timelineCursor += effectiveDur
                    val ref = clipsCol(uid, projectId).document(clip.id)
                    batch.set(
                        ref,
                        clip.copy(
                            userId = uid,
                            projectId = projectId,
                            orderIndex = index,
                            timelineStartMs = startMs,
                            updatedAt = null
                        )
                    )
                }
            }
            batch.commit().await()
            recalculateProjectMetrics(uid, projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    fun observeCaptions(uid: String, projectId: String): Flow<List<CaptionSegment>> = flow {
        val colRef = captionsCol(uid, projectId)
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CaptionSegment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.orderIndex }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun replaceCaptions(projectId: String, segments: List<CaptionSegment>) {
        val uid = requireUserId()
        val colRef = captionsCol(uid, projectId)
        try {
            val existingDocs = colRef.get().await().documents
            val batch = db.batch()
            existingDocs.forEach { batch.delete(it.reference) }
            segments.forEachIndexed { idx, seg ->
                val ref = colRef.document()
                batch.set(
                    ref,
                    seg.copy(userId = uid, projectId = projectId, orderIndex = idx).toCreateMap()
                )
            }
            batch.commit().await()
            recalculateProjectMetrics(uid, projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colRef.path)
            throw e
        }
    }

    suspend fun updateCaption(projectId: String, caption: CaptionSegment) {
        val uid = requireUserId()
        val docRef = if (caption.id.isNotBlank()) {
            captionsCol(uid, projectId).document(caption.id)
        } else {
            captionsCol(uid, projectId).document()
        }
        try {
            if (caption.id.isBlank()) {
                docRef.set(caption.copy(userId = uid, projectId = projectId).toCreateMap()).await()
            } else {
                val created = caption.createdAt ?: docRef.get().await().getTimestamp("createdAt")
                requireNotNull(created) { "Caption createdAt must not be null for update" }
                docRef.set(
                    caption.copy(
                        userId = uid,
                        projectId = projectId,
                        createdAt = created,
                        updatedAt = null
                    )
                ).await()
            }
            recalculateProjectMetrics(uid, projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteCaption(projectId: String, captionId: String) {
        val uid = requireUserId()
        val docRef = captionsCol(uid, projectId).document(captionId)
        try {
            docRef.delete().await()
            recalculateProjectMetrics(uid, projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    fun observeTextOverlays(uid: String, projectId: String): Flow<List<TextOverlayItem>> = flow {
        val colRef = overlaysCol(uid, projectId)
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TextOverlayItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.startMs }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun saveTextOverlay(projectId: String, overlay: TextOverlayItem) {
        val uid = requireUserId()
        val docRef = if (overlay.id.isNotBlank()) {
            overlaysCol(uid, projectId).document(overlay.id)
        } else {
            overlaysCol(uid, projectId).document()
        }
        try {
            if (overlay.id.isBlank()) {
                docRef.set(overlay.copy(userId = uid, projectId = projectId).toCreateMap()).await()
            } else {
                val created = overlay.createdAt ?: docRef.get().await().getTimestamp("createdAt")
                requireNotNull(created) { "TextOverlay createdAt must not be null for update" }
                docRef.set(
                    overlay.copy(
                        userId = uid,
                        projectId = projectId,
                        createdAt = created,
                        updatedAt = null
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    suspend fun deleteTextOverlay(projectId: String, overlayId: String) {
        val uid = requireUserId()
        val docRef = overlaysCol(uid, projectId).document(overlayId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    suspend fun applyAiAutoEditUpdates(
        projectId: String,
        suggestedStyle: String,
        orderedUpdatedClips: List<TimelineClip>,
        generatedOverlays: List<TextOverlayItem>
    ) {
        val uid = requireUserId()
        val projRef = projectDoc(uid, projectId)
        try {
            val batch = db.batch()
            orderedUpdatedClips.forEach { clip ->
                if (clip.id.isNotBlank() && clip.createdAt != null) {
                    val ref = clipsCol(uid, projectId).document(clip.id)
                    batch.set(ref, clip.copy(userId = uid, projectId = projectId, updatedAt = null))
                }
            }
            generatedOverlays.forEach { ov ->
                val ref = overlaysCol(uid, projectId).document()
                batch.set(ref, ov.copy(userId = uid, projectId = projectId).toCreateMap())
            }
            batch.commit().await()

            val proj = getProject(projectId)
            if (proj != null && proj.createdAt != null) {
                val totalDuration = orderedUpdatedClips
                    .filter { it.mediaType in listOf("video", "image") }
                    .sumOf { ((it.trimEndMs - it.trimStartMs).coerceAtLeast(500L) / it.speed.coerceAtLeast(0.25)).toLong() }
                projRef.set(
                    proj.copy(
                        style = suggestedStyle.take(40),
                        status = "ai_edited",
                        durationMs = totalDuration,
                        mediaCount = orderedUpdatedClips.size,
                        updatedAt = null
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, projRef.path)
            throw e
        }
    }

    suspend fun exportProjectBackupJson(projectId: String): String {
        val uid = requireUserId()
        val project = getProject(projectId) ?: error("Project not found")
        val clips = clipsCol(uid, projectId).get().await().toObjects(TimelineClip::class.java)
        val captions = captionsCol(uid, projectId).get().await().toObjects(CaptionSegment::class.java)
        val overlays = overlaysCol(uid, projectId).get().await().toObjects(TextOverlayItem::class.java)

        return JSONObject().apply {
            put("app", "MEDO AI")
            put("version", 1)
            put("title", project.title)
            put("style", project.style)
            put("aspectRatio", project.aspectRatio)
            put("resolutionLabel", project.resolutionLabel)
            put("fps", project.fps)
            put("durationMs", project.durationMs)
            put("clips", JSONArray(clips.map { clip ->
                JSONObject().apply {
                    put("name", clip.name)
                    put("mediaType", clip.mediaType)
                    put("durationMs", clip.durationMs)
                    put("trimStartMs", clip.trimStartMs)
                    put("trimEndMs", clip.trimEndMs)
                    put("speed", clip.speed)
                    put("filterName", clip.filterName)
                    put("transitionName", clip.transitionName)
                }
            }))
            put("captions", JSONArray(captions.map { cap ->
                JSONObject().apply {
                    put("text", cap.text)
                    put("translatedText", cap.translatedText)
                    put("startMs", cap.startMs)
                    put("endMs", cap.endMs)
                    put("languageCode", cap.languageCode)
                }
            }))
            put("textOverlays", JSONArray(overlays.map { ov ->
                JSONObject().apply {
                    put("text", ov.text)
                    put("startMs", ov.startMs)
                    put("endMs", ov.endMs)
                }
            }))
        }.toString(2)
    }

    suspend fun deleteAllUserData() {
        val uid = requireUserId()
        val projects = projectsCol(uid).get().await().documents
        for (projDoc in projects) {
            deleteProject(projDoc.id)
        }
        try {
            userDoc(uid).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userDoc(uid).path)
            throw e
        }
    }

    private suspend fun recalculateProjectMetrics(uid: String, projectId: String) {
        val projRef = projectDoc(uid, projectId)
        val snap = projRef.get().await()
        val project = snap.toObject(VideoProject::class.java) ?: return
        if (project.createdAt == null) return

        val clips = clipsCol(uid, projectId).get().await().toObjects(TimelineClip::class.java)
        val captions = captionsCol(uid, projectId).get().await().documents
        val visualDuration = clips
            .filter { it.mediaType in listOf("video", "image") }
            .sumOf { ((it.trimEndMs - it.trimStartMs).coerceAtLeast(500L) / it.speed.coerceAtLeast(0.25)).toLong() }
        val maxAudioDuration = clips
            .filter { it.mediaType !in listOf("video", "image") }
            .maxOfOrNull { it.timelineStartMs + (it.trimEndMs - it.trimStartMs).coerceAtLeast(0L) } ?: 0L
        val totalDuration = maxOf(visualDuration, maxAudioDuration)
        val firstThumb = clips.firstOrNull { it.mediaType in listOf("video", "image") }?.localUri

        projRef.set(
            project.copy(
                durationMs = totalDuration,
                mediaCount = clips.size,
                captionCount = captions.size,
                thumbnailLabel = firstThumb ?: project.thumbnailLabel,
                updatedAt = null
            )
        ).await()
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
