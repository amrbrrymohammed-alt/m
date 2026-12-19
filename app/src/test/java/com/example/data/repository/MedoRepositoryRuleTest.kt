package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.CaptionSegment
import com.example.data.model.TimelineClip
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MedoRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun createProjectAndClip_authenticatedOwner_succeedsAndEmits(): Unit = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repo = MedoRepository(firestore)

        val profile = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile("Alice", ALICE_EMAIL, null, "ar")
        }
        assertEquals(uid, profile.userId)

        val projectId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createProject("Aurora Film", "Cinematic", "16:9", "4K", 30)
        }
        assertTrue(projectId.isNotBlank())

        val clipId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.addClip(
                projectId,
                TimelineClip(
                    name = "intro.mp4",
                    mediaType = "video",
                    localUri = "file:///intro.mp4",
                    mimeType = "video/mp4",
                    durationMs = 4000L,
                    trimStartMs = 0L,
                    trimEndMs = 4000L
                )
            )
        }
        assertTrue(clipId.isNotBlank())

        val projects = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeProjects(uid).first { list -> list.any { it.id == projectId } }
        }
        assertEquals(1, projects.first { it.id == projectId }.mediaCount)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.replaceCaptions(
                projectId,
                listOf(
                    CaptionSegment(
                        text = "Welcome to MEDO AI",
                        startMs = 0L,
                        endMs = 2000L,
                        languageCode = "en"
                    )
                )
            )
        }
        val captions = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeCaptions(uid, projectId).first { it.isNotEmpty() }
        }
        assertEquals("Welcome to MEDO AI", captions.first().text)
    }

    @Test
    fun crossUserProjectRead_failsWithPermissionDenied(): Unit = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = MedoRepository(firestore)
        val projectId = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.createProject("Alice Secret Cut", "Documentary")
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = MedoRepository(firestore)

        var thrown: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeProjects(aliceUid).first()
            }
        } catch (t: Throwable) {
            thrown = t
        }
        val fsError = thrown?.unwrapFirestoreException()
        assertNotNull("Expected FirebaseFirestoreException for cross-user read, got $thrown", fsError)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError!!.code)

        // Also ensure Bob cannot read Alice's specific project path directly via Flow
        var detailThrown: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeProject(aliceUid, projectId).first()
            }
        } catch (t: Throwable) {
            detailThrown = t
        }
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            detailThrown?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun unauthenticatedObserveProjects_failsWithPermissionDenied(): Unit = runBlocking {
        auth.signOut()
        val repo = MedoRepository(firestore)
        var thrown: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeProjects("any_user").first()
            }
        } catch (t: Throwable) {
            thrown = t
        }
        val fsError = thrown?.unwrapFirestoreException()
        assertNotNull("Expected FirebaseFirestoreException for unauth read, got $thrown", fsError)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsError!!.code)
    }

    private companion object {
        const val ALICE_EMAIL = "alice_medo@test.com"
        const val BOB_EMAIL = "bob_medo@test.com"
        const val DEFAULT_TIMEOUT_MS = 6000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
