package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.OfflineResourceCache
import com.example.data.SeedCatalog
import com.example.model.SavedQuestion
import com.example.model.SyllabusProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Gujarat Police Academy", appName)
  }

  @Test
  fun `offline resource cache persists syllabus documents and saved resources in datastore`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cache = OfflineResourceCache(context)
    val sampleTopics = SeedCatalog.syllabusTopics.take(2)
    val sampleProgress = listOf(
      SyllabusProgress(
        id = sampleTopics.first().id,
        userId = "cadet_uid_1",
        topicId = sampleTopics.first().id,
        examId = sampleTopics.first().examType,
        subjectId = sampleTopics.first().subject,
        completed = true,
        bookmarked = true
      )
    )
    val sampleSavedQuestions = listOf(
      SavedQuestion(
        id = "test_1__q_1",
        userId = "cadet_uid_1",
        questionId = "q_1",
        testId = "test_1",
        testTitle = "PSI Law Mock",
        subject = "Law",
        topic = "BNS",
        questionEn = "Which code replaced IPC?",
        questionGu = "IPC ને કોણે બદલ્યું?",
        optionsEn = listOf("BNS", "BNSS", "BSA", "CrPC"),
        optionsGu = listOf("BNS", "BNSS", "BSA", "CrPC"),
        correctIndices = listOf(0),
        explanationEn = "Bharatiya Nyaya Sanhita replaced IPC.",
        explanationGu = "ભારતીય ન્યાય સંહિતાએ IPC ની જગ્યા લીધી.",
        revisionNote = "Effective July 1, 2024"
      )
    )

    cache.cacheAllOfflineResources(
      userScope = "cadet_uid_1",
      topics = sampleTopics,
      progress = sampleProgress,
      questions = sampleSavedQuestions,
      nowMs = 1_760_000_000_000L
    )

    val loaded = cache.observeSnapshot("cadet_uid_1").first()
    assertTrue(loaded.hasOfflineContent)
    assertEquals(2, loaded.syllabusTopics.size)
    assertEquals(sampleTopics.first().topicEn, loaded.syllabusTopics.first().topicEn)
    assertEquals(1, loaded.syllabusProgress.size)
    assertTrue(loaded.syllabusProgress.first().bookmarked)
    assertEquals(1, loaded.savedQuestions.size)
    assertEquals("Effective July 1, 2024", loaded.savedQuestions.first().revisionNote)
    assertEquals(1_760_000_000_000L, loaded.lastSyncedAtMs)
    assertEquals(1_760_000_000_000L, loaded.syllabusDownloadedAtMs)

    val otherScope = cache.observeSnapshot("cadet_uid_other").first()
    assertTrue(otherScope.syllabusTopics.isEmpty())
    assertTrue(otherScope.savedQuestions.isEmpty())
  }
}
