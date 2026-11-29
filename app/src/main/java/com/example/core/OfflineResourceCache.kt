package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SavedQuestion
import com.example.model.SyllabusProgress
import com.example.model.SyllabusTopicItem
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.offlineCacheDataStore: DataStore<Preferences> by preferencesDataStore(name = "gpa_offline_cache")

data class OfflineCacheSnapshot(
    val syllabusTopics: List<SyllabusTopicItem> = emptyList(),
    val syllabusProgress: List<SyllabusProgress> = emptyList(),
    val savedQuestions: List<SavedQuestion> = emptyList(),
    val lastSyncedAtMs: Long = 0L,
    val syllabusDownloadedAtMs: Long = 0L
) {
    val hasOfflineContent: Boolean
        get() = syllabusTopics.isNotEmpty() || syllabusProgress.isNotEmpty() || savedQuestions.isNotEmpty()
}

class OfflineResourceCache(private val context: Context) {

    private fun syllabusDocsKey(scope: String) = stringPreferencesKey("${scope}_syllabus_docs_json")
    private fun syllabusProgressKey(scope: String) = stringPreferencesKey("${scope}_syllabus_progress_json")
    private fun savedQuestionsKey(scope: String) = stringPreferencesKey("${scope}_saved_questions_json")
    private fun lastSyncedKey(scope: String) = longPreferencesKey("${scope}_last_synced_ms")
    private fun syllabusDownloadedKey(scope: String) = longPreferencesKey("${scope}_syllabus_downloaded_ms")

    fun observeSnapshot(userScope: String): Flow<OfflineCacheSnapshot> {
        val safeScope = sanitizeScope(userScope)
        return context.offlineCacheDataStore.data.map { prefs ->
            OfflineCacheSnapshot(
                syllabusTopics = decodeSyllabusTopics(prefs[syllabusDocsKey(safeScope)].orEmpty()),
                syllabusProgress = decodeSyllabusProgress(prefs[syllabusProgressKey(safeScope)].orEmpty()),
                savedQuestions = decodeSavedQuestions(prefs[savedQuestionsKey(safeScope)].orEmpty()),
                lastSyncedAtMs = prefs[lastSyncedKey(safeScope)] ?: 0L,
                syllabusDownloadedAtMs = prefs[syllabusDownloadedKey(safeScope)] ?: 0L
            )
        }
    }

    suspend fun cacheSyllabusDocuments(
        userScope: String,
        topics: List<SyllabusTopicItem>,
        markDownloaded: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val safeScope = sanitizeScope(userScope)
        val encoded = encodeSyllabusTopics(topics)
        context.offlineCacheDataStore.edit { prefs ->
            prefs[syllabusDocsKey(safeScope)] = encoded
            prefs[lastSyncedKey(safeScope)] = nowMs
            if (markDownloaded) {
                prefs[syllabusDownloadedKey(safeScope)] = nowMs
            }
        }
    }

    suspend fun cacheSyllabusProgress(
        userScope: String,
        progress: List<SyllabusProgress>,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val safeScope = sanitizeScope(userScope)
        val encoded = encodeSyllabusProgress(progress)
        context.offlineCacheDataStore.edit { prefs ->
            prefs[syllabusProgressKey(safeScope)] = encoded
            prefs[lastSyncedKey(safeScope)] = nowMs
        }
    }

    suspend fun cacheSavedQuestions(
        userScope: String,
        questions: List<SavedQuestion>,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val safeScope = sanitizeScope(userScope)
        val encoded = encodeSavedQuestions(questions)
        context.offlineCacheDataStore.edit { prefs ->
            prefs[savedQuestionsKey(safeScope)] = encoded
            prefs[lastSyncedKey(safeScope)] = nowMs
        }
    }

    suspend fun cacheAllOfflineResources(
        userScope: String,
        topics: List<SyllabusTopicItem>,
        progress: List<SyllabusProgress>,
        questions: List<SavedQuestion>,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val safeScope = sanitizeScope(userScope)
        val topicsJson = encodeSyllabusTopics(topics)
        val progressJson = encodeSyllabusProgress(progress)
        val questionsJson = encodeSavedQuestions(questions)
        context.offlineCacheDataStore.edit { prefs ->
            prefs[syllabusDocsKey(safeScope)] = topicsJson
            prefs[syllabusProgressKey(safeScope)] = progressJson
            prefs[savedQuestionsKey(safeScope)] = questionsJson
            prefs[lastSyncedKey(safeScope)] = nowMs
            prefs[syllabusDownloadedKey(safeScope)] = nowMs
        }
    }

    fun observeIsOnline(): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }

        fun checkOnline(): Boolean {
            val active = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(active) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        trySend(checkOnline())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(checkOnline())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                trySend(hasInternet)
            }
        }

        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()

    companion object {
        private fun sanitizeScope(scope: String): String {
            return scope.trim().ifBlank { "guest" }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        }

        fun encodeSyllabusTopics(topics: List<SyllabusTopicItem>): String {
            val arr = JSONArray()
            topics.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("examType", item.examType)
                    put("subject", item.subject)
                    put("topicEn", item.topicEn)
                    put("topicGu", item.topicGu)
                    put("weightageMarks", item.weightageMarks)
                    put("studyTip", item.studyTip)
                    put("subtopics", JSONArray(item.subtopics))
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeSyllabusTopics(raw: String): List<SyllabusTopicItem> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val subsArr = obj.optJSONArray("subtopics")
                        val subs = buildList {
                            if (subsArr != null) {
                                for (j in 0 until subsArr.length()) {
                                    add(subsArr.optString(j))
                                }
                            }
                        }
                        add(
                            SyllabusTopicItem(
                                id = obj.optString("id"),
                                examType = obj.optString("examType"),
                                subject = obj.optString("subject"),
                                topicEn = obj.optString("topicEn"),
                                topicGu = obj.optString("topicGu"),
                                weightageMarks = obj.optInt("weightageMarks", 0),
                                subtopics = subs,
                                studyTip = obj.optString("studyTip")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeSyllabusProgress(list: List<SyllabusProgress>): String {
            val arr = JSONArray()
            list.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("userId", item.userId)
                    put("topicId", item.topicId)
                    put("examId", item.examId)
                    put("subjectId", item.subjectId)
                    put("completed", item.completed)
                    put("bookmarked", item.bookmarked)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeSyllabusProgress(raw: String): List<SyllabusProgress> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            SyllabusProgress(
                                id = obj.optString("id"),
                                userId = obj.optString("userId"),
                                topicId = obj.optString("topicId"),
                                examId = obj.optString("examId"),
                                subjectId = obj.optString("subjectId"),
                                completed = obj.optBoolean("completed", false),
                                bookmarked = obj.optBoolean("bookmarked", false)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeSavedQuestions(list: List<SavedQuestion>): String {
            val arr = JSONArray()
            list.forEach { sq ->
                val obj = JSONObject().apply {
                    put("id", sq.id)
                    put("userId", sq.userId)
                    put("questionId", sq.questionId)
                    put("testId", sq.testId)
                    put("testTitle", sq.testTitle)
                    put("subject", sq.subject)
                    put("topic", sq.topic)
                    put("questionEn", sq.questionEn)
                    put("questionGu", sq.questionGu)
                    put("optionsEn", JSONArray(sq.optionsEn))
                    put("optionsGu", JSONArray(sq.optionsGu))
                    put("correctIndices", JSONArray(sq.correctIndices))
                    put("explanationEn", sq.explanationEn)
                    put("explanationGu", sq.explanationGu)
                    put("revisionNote", sq.revisionNote)
                }
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeSavedQuestions(raw: String): List<SavedQuestion> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val optEnArr = obj.optJSONArray("optionsEn")
                        val optGuArr = obj.optJSONArray("optionsGu")
                        val correctArr = obj.optJSONArray("correctIndices")
                        val optionsEn = buildList {
                            if (optEnArr != null) {
                                for (j in 0 until optEnArr.length()) add(optEnArr.optString(j))
                            }
                        }
                        val optionsGu = buildList {
                            if (optGuArr != null) {
                                for (j in 0 until optGuArr.length()) add(optGuArr.optString(j))
                            }
                        }
                        val correctIndices = buildList {
                            if (correctArr != null) {
                                for (j in 0 until correctArr.length()) add(correctArr.optInt(j))
                            }
                        }
                        add(
                            SavedQuestion(
                                id = obj.optString("id"),
                                userId = obj.optString("userId"),
                                questionId = obj.optString("questionId"),
                                testId = obj.optString("testId"),
                                testTitle = obj.optString("testTitle"),
                                subject = obj.optString("subject"),
                                topic = obj.optString("topic"),
                                questionEn = obj.optString("questionEn"),
                                questionGu = obj.optString("questionGu"),
                                optionsEn = optionsEn,
                                optionsGu = optionsGu,
                                correctIndices = correctIndices,
                                explanationEn = obj.optString("explanationEn"),
                                explanationGu = obj.optString("explanationGu"),
                                revisionNote = obj.optString("revisionNote")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}
