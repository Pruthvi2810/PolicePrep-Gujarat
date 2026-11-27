package com.example.data

import android.content.Context
import com.example.R
import com.example.core.LocalAccountProfile
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AdminPrivilegeCheck
import com.example.model.AiConversation
import com.example.model.AuditLog
import com.example.model.CommunityMessage
import com.example.model.ExamQuestion
import com.example.model.ExamTestRecord
import com.example.model.FitnessLog
import com.example.model.LeaderboardEntry
import com.example.model.ModerationReport
import com.example.model.PaymentOrder
import com.example.model.RecruitmentNotice
import com.example.model.SyllabusProgress
import com.example.model.TestAttempt
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AcademyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    fun observeUserPrivateInfo(userId: String): Flow<UserPrivateInfo?> = flow {
        val path = "users/$userId/private/info"
        emitAll(
            db.collection("users").document(userId).collection("private").document("info")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    private fun sanitizePhotoUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("https://")) trimmed.take(500) else ""
    }

    private fun sanitizeApplyJob(raw: String): String =
        if (raw in setOf("LRD", "PSI", "BOTH")) raw else "PSI"

    private fun sanitizeReservationCategory(raw: String): String =
        if (raw in setOf("GENERAL", "EWS", "OBC", "SC", "ST", "EX_ARMY", "Unspecified")) raw else "GENERAL"

    private fun sanitizeGender(raw: String): String =
        if (raw in setOf("Male", "Female", "Other", "Unspecified")) raw else "Unspecified"

    suspend fun ensureUserProfileInitialized(
        defaultName: String,
        email: String,
        photoUrl: String = "",
        pendingRegistration: LocalAccountProfile? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val publicRef = db.collection("users").document(uid)
        val privateRef = publicRef.collection("private").document("info")
        val cleanPhoto = sanitizePhotoUrl(photoUrl)

        val reg = pendingRegistration?.takeIf { it.hasAccount }
        val fallbackHandle = defaultName.lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .ifBlank { "cadet" }
            .take(18) + "_" + uid.take(4)
        val resolvedUsername = (reg?.username?.trim()?.takeIf { it.length >= 2 } ?: fallbackHandle).take(30)
        val resolvedApplyJob = sanitizeApplyJob(reg?.applyJob ?: "PSI")
        val resolvedTargetExam = reg?.targetExam?.takeIf {
            it in setOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB")
        } ?: if (resolvedApplyJob == "LRD") "LRD" else "PSI"
        val resolvedDistrict = reg?.district?.trim()?.takeIf { it.length in 2..60 } ?: "Gandhinagar"
        val resolvedFullName = reg?.fullName?.trim()?.ifBlank { null }
            ?: defaultName.ifBlank { resolvedUsername }.take(80)
        val resolvedEmail = email.ifBlank { reg?.email.orEmpty() }.trim().take(120)
        val resolvedMobile = reg?.mobileNumber?.trim().orEmpty().take(20)
        val resolvedDob = reg?.dob?.trim().orEmpty().take(20)
        val resolvedGender = sanitizeGender(reg?.gender ?: "Unspecified")
        val resolvedCategory = sanitizeReservationCategory(reg?.reservationCategory ?: "GENERAL")

        return try {
            val existing = publicRef.get().await()
            if (!existing.exists()) {
                val publicPayload = mapOf(
                    "userId" to uid,
                    "username" to resolvedUsername,
                    "photoUrl" to cleanPhoto,
                    "targetExam" to resolvedTargetExam,
                    "applyJob" to resolvedApplyJob,
                    "district" to resolvedDistrict,
                    "language" to "en",
                    "role" to "free_user",
                    "subscriptionTier" to "free",
                    "totalTests" to 0L,
                    "avgScore" to 0.0,
                    "highestScore" to 0.0,
                    "accuracyPercent" to 0.0,
                    "dailyGoalMinutes" to 60L,
                    "todayStudyMinutes" to 20L,
                    "aiQueriesToday" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                publicRef.set(publicPayload).await()
            } else if (reg != null) {
                val updates = mutableMapOf<String, Any>(
                    "username" to resolvedUsername,
                    "targetExam" to resolvedTargetExam,
                    "applyJob" to resolvedApplyJob,
                    "district" to resolvedDistrict,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhoto.isNotBlank() && existing.getString("photoUrl").isNullOrBlank()) {
                    updates["photoUrl"] = cleanPhoto
                }
                publicRef.update(updates).await()
            } else if (cleanPhoto.isNotBlank() && existing.getString("photoUrl").isNullOrBlank()) {
                publicRef.update(
                    mapOf(
                        "photoUrl" to cleanPhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val existingPrivate = privateRef.get().await()
            if (!existingPrivate.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "fullName" to resolvedFullName,
                    "email" to resolvedEmail,
                    "mobileNumber" to resolvedMobile,
                    "dob" to resolvedDob,
                    "gender" to resolvedGender,
                    "reservationCategory" to resolvedCategory,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privatePayload).await()
            } else if (reg != null) {
                privateRef.update(
                    mapOf(
                        "fullName" to resolvedFullName,
                        "email" to resolvedEmail,
                        "mobileNumber" to resolvedMobile,
                        "dob" to resolvedDob,
                        "gender" to resolvedGender,
                        "reservationCategory" to resolvedCategory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, publicRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentProfile(
        username: String,
        targetExam: String,
        district: String,
        language: String,
        fullName: String,
        mobileNumber: String,
        dob: String,
        gender: String,
        applyJob: String = "PSI",
        reservationCategory: String = "GENERAL",
        email: String? = null,
        photoUrl: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanedUsername = username.trim()
            require(cleanedUsername.length in 2..30) { "Username must be 2 to 30 characters" }
            val resolvedFullName = fullName.trim().ifBlank { cleanedUsername }.take(80)
            val cleanApplyJob = sanitizeApplyJob(applyJob)
            val cleanCategory = sanitizeReservationCategory(reservationCategory)
            val cleanGender = sanitizeGender(gender)

            val publicUpdates = mutableMapOf<String, Any>(
                "username" to cleanedUsername,
                "targetExam" to targetExam,
                "applyJob" to cleanApplyJob,
                "district" to district,
                "language" to language,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) {
                publicUpdates["photoUrl"] = sanitizePhotoUrl(photoUrl)
            }

            db.collection("users").document(uid).update(publicUpdates).await()

            val privateRef = db.collection("users").document(uid).collection("private").document("info")
            val existingPrivate = privateRef.get().await()
            if (existingPrivate.exists()) {
                val privateUpdates = mutableMapOf<String, Any>(
                    "fullName" to resolvedFullName,
                    "mobileNumber" to mobileNumber.trim().take(20),
                    "dob" to dob.trim().take(20),
                    "gender" to cleanGender,
                    "reservationCategory" to cleanCategory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!email.isNullOrBlank()) {
                    privateUpdates["email"] = email.trim().take(120)
                }
                privateRef.update(privateUpdates).await()
            } else {
                privateRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to resolvedFullName,
                        "email" to (email?.takeIf { it.isNotBlank() } ?: auth.currentUser?.email.orEmpty()).trim().take(120),
                        "mobileNumber" to mobileNumber.trim().take(20),
                        "dob" to dob.trim().take(20),
                        "gender" to cleanGender,
                        "reservationCategory" to cleanCategory,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeTestAttempts(userId: String): Flow<List<TestAttempt>> = flow {
        val path = "users/$userId/test_attempts"
        emitAll(
            db.collection("users").document(userId).collection("test_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(TestAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun submitTestAttempt(
        attempt: TestAttempt,
        username: String,
        district: String,
        examType: String,
        currentAttempts: List<TestAttempt>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val attemptId = "att_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/test_attempts/$attemptId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "testId" to attempt.testId,
                "testTitle" to attempt.testTitle.take(140),
                "category" to attempt.category,
                "subject" to attempt.subject.take(80),
                "totalMarks" to attempt.totalMarks,
                "obtainedMarks" to attempt.obtainedMarks,
                "correctCount" to attempt.correctCount,
                "incorrectCount" to attempt.incorrectCount,
                "unattemptedCount" to attempt.unattemptedCount,
                "accuracyPercent" to attempt.accuracyPercent.coerceIn(0.0, 100.0),
                "timeConsumedSec" to attempt.timeConsumedSec.coerceAtLeast(1L),
                "status" to "completed",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()

            // Update aggregate profile metrics safely
            val allScores = currentAttempts.map { it.obtainedMarks } + attempt.obtainedMarks
            val allAcc = currentAttempts.map { it.accuracyPercent } + attempt.accuracyPercent
            val totalCount = allScores.size.toLong()
            val avgScore = if (allScores.isNotEmpty()) allScores.average() else 0.0
            val highest = (allScores.maxOrNull() ?: 0.0).coerceAtLeast(0.0)
            val avgAcc = if (allAcc.isNotEmpty()) allAcc.average().coerceIn(0.0, 100.0) else 0.0
            val minutesAdded = (attempt.timeConsumedSec / 60L).coerceAtLeast(5L)

            db.collection("users").document(uid).update(
                mapOf(
                    "totalTests" to totalCount,
                    "avgScore" to avgScore.coerceAtLeast(0.0),
                    "highestScore" to highest,
                    "accuracyPercent" to avgAcc,
                    "todayStudyMinutes" to FieldValue.increment(minutesAdded),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Publish entry to practice leaderboard (username & district only, zero PII)
            val lbId = "lb_${uid.take(8)}_${attemptId.take(10)}"
            val lbPayload = mapOf(
                "userId" to uid,
                "username" to username.ifBlank { "cadet" }.take(30),
                "district" to district.ifBlank { "Gandhinagar" }.take(60),
                "examType" to examType,
                "testId" to attempt.testId,
                "testTitle" to attempt.testTitle.take(140),
                "score" to attempt.obtainedMarks,
                "accuracyPercent" to attempt.accuracyPercent.coerceIn(0.0, 100.0),
                "timeConsumedSec" to attempt.timeConsumedSec.coerceAtLeast(1L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(lbId).set(lbPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observePublishedTests(userId: String): Flow<List<ExamTestRecord>> = flow {
        val path = "tests"
        emitAll(
            db.collection("tests")
                .whereEqualTo("published", true)
                .snapshots()
                .map { it.toObjects(ExamTestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeTestQuestions(testId: String, userId: String): Flow<List<ExamQuestion>> = flow {
        val path = "tests/$testId/questions"
        emitAll(
            db.collection("tests").document(testId).collection("questions")
                .whereEqualTo("testId", testId)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun fetchTestQuestionsOnce(testId: String): Result<List<ExamQuestion>> {
        requireUserId()
        val path = "tests/$testId/questions"
        return try {
            val snap = db.collection("tests").document(testId).collection("questions")
                .whereEqualTo("testId", testId)
                .whereEqualTo("published", true)
                .get()
                .await()
            val list = snap.toObjects(ExamQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.orderIndex }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeFitnessLogs(userId: String): Flow<List<FitnessLog>> = flow {
        val path = "users/$userId/fitness_logs"
        emitAll(
            db.collection("users").document(userId).collection("fitness_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(FitnessLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addFitnessLog(
        activityType: String,
        distanceMeters: Long,
        durationSeconds: Long,
        notes: String
    ): Result<Unit> {
        val uid = requireUserId()
        val logId = "fit_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/fitness_logs/$logId"
        return try {
            val paceSecPerKm = if (distanceMeters > 0L && durationSeconds > 0L) {
                ((durationSeconds * 1000.0) / distanceMeters).toLong().coerceIn(0L, 3600L)
            } else 0L

            val payload = mapOf(
                "userId" to uid,
                "activityType" to activityType,
                "distanceMeters" to distanceMeters.coerceIn(0L, 100_000L),
                "durationSeconds" to durationSeconds.coerceIn(0L, 86_400L),
                "paceSecPerKm" to paceSecPerKm,
                "notes" to notes.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFitnessLog(logId: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/fitness_logs/$logId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAiConversations(userId: String): Flow<List<AiConversation>> = flow {
        val path = "users/$userId/ai_conversations"
        emitAll(
            db.collection("users").document(userId).collection("ai_conversations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveAiConversation(
        subject: String,
        questionText: String,
        answerText: String,
        language: String
    ): Result<Unit> {
        val uid = requireUserId()
        val convId = "ai_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/ai_conversations/$convId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "subject" to subject.take(80),
                "questionText" to questionText.take(2000),
                "answerText" to answerText.take(12000),
                "language" to language,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "aiQueriesToday" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeSyllabusProgress(userId: String): Flow<List<SyllabusProgress>> = flow {
        val path = "users/$userId/syllabus_progress"
        emitAll(
            db.collection("users").document(userId).collection("syllabus_progress")
                .snapshots()
                .map { it.toObjects(SyllabusProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun toggleSyllabusTopic(
        topicId: String,
        examId: String,
        subjectId: String,
        completed: Boolean,
        bookmarked: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/syllabus_progress/$topicId"
        return try {
            val ref = db.document(path)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "completed" to completed,
                        "bookmarked" to bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "topicId" to topicId,
                        "examId" to examId,
                        "subjectId" to subjectId,
                        "completed" to completed,
                        "bookmarked" to bookmarked,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeRoomMessages(roomId: String, userId: String): Flow<List<CommunityMessage>> = flow {
        val path = "community_rooms/$roomId/messages"
        emitAll(
            db.collection("community_rooms").document(roomId).collection("messages")
                .whereEqualTo("roomId", roomId)
                .whereEqualTo("status", "active")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun sendCommunityMessage(
        roomId: String,
        authorUsername: String,
        text: String
    ): Result<Unit> {
        val uid = requireUserId()
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "community_rooms/$roomId/messages/$msgId"
        return try {
            val cleaned = text.trim()
            require(cleaned.isNotBlank() && cleaned.length <= 1000) { "Message must be 1-1000 characters." }
            require(!cleaned.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))) {
                "External links are not permitted in community rooms."
            }
            val payload = mapOf(
                "roomId" to roomId,
                "authorId" to uid,
                "authorUsername" to authorUsername.ifBlank { "cadet" }.take(30),
                "text" to cleaned,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnMessage(roomId: String, messageId: String): Result<Unit> {
        requireUserId()
        val path = "community_rooms/$roomId/messages/$messageId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun reportMessage(roomId: String, messageId: String, reason: String): Result<Unit> {
        val uid = requireUserId()
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "reports/$reportId"
        return try {
            val payload = mapOf(
                "reporterId" to uid,
                "roomId" to roomId,
                "messageId" to messageId,
                "reason" to reason.trim().ifBlank { "Inappropriate content" }.take(300),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(examType: String, userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("examType", examType)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LeaderboardEntry> { it.score }.thenBy { it.timeConsumedSec })
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeRecruitments(userId: String): Flow<List<RecruitmentNotice>> = flow {
        val path = "recruitments"
        emitAll(
            db.collection("recruitments")
                .whereEqualTo("published", true)
                .snapshots()
                .map { it.toObjects(RecruitmentNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    // --- ADMIN OPERATIONS (Guarded by Firebase Auth Claims + Firestore Rules isAdmin()) ---

    suspend fun verifyAdminAccess(): Result<AdminPrivilegeCheck> {
        val user = auth.currentUser
            ?: return Result.success(AdminPrivilegeCheck(isSignedIn = false))
        return try {
            val tokenResult = user.getIdToken(true).await()
            val claims = tokenResult.claims
            val hasAdminClaim = (claims["admin"] as? Boolean == true) ||
                ((claims["role"] as? String) in setOf("admin", "super_admin"))

            val hasAdminsDoc = try {
                db.collection("admins").document(user.uid).get().await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }

            val firestoreRole = try {
                db.collection("users").document(user.uid).get().await().getString("role").orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ""
            }

            val isBootstrap = user.isEmailVerified &&
                user.email.orEmpty().equals("pruthvi.rr2810@gmail.com", ignoreCase = true)

            Result.success(
                AdminPrivilegeCheck(
                    isSignedIn = true,
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    isEmailVerified = user.isEmailVerified,
                    hasAdminCustomClaim = hasAdminClaim,
                    hasAdminsCollectionDoc = hasAdminsDoc,
                    firestoreUserRole = firestoreRole,
                    isVerifiedBootstrapAdmin = isBootstrap
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            Result.failure(e)
        }
    }

    private fun toQuestionPayload(
        testId: String,
        orderIndex: Int,
        q: ExamQuestion,
        uid: String
    ): Map<String, Any> {
        val normalizedEnOpts = (q.optionsEn + listOf("", "", "", "")).take(4)
        val normalizedGuOpts = (q.optionsGu.ifEmpty { normalizedEnOpts } + listOf("", "", "", "")).take(4)
        val validCorrect = q.correctIndices.filter { it in 0..3 }.ifEmpty { listOf(0) }.take(4)
        return mapOf(
            "testId" to testId,
            "orderIndex" to orderIndex.coerceIn(0, 500),
            "subject" to q.subject.trim().ifBlank { "General Knowledge" }.take(80),
            "topic" to q.topic.trim().take(80),
            "questionEn" to q.questionEn.trim().ifBlank { "Question ${orderIndex + 1}" }.take(2000),
            "questionGu" to q.questionGu.trim().take(2000),
            "optionsEn" to normalizedEnOpts,
            "optionsGu" to normalizedGuOpts,
            "correctIndices" to validCorrect,
            "multiSelect" to q.multiSelect,
            "explanationEn" to q.explanationEn.trim().take(2000),
            "explanationGu" to q.explanationGu.trim().take(2000),
            "published" to true,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun adminPublishTest(
        test: ExamTestRecord,
        questions: List<ExamQuestion> = SeedCatalog.demoTests.first().questions
    ): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: "admin"
        val testId = test.id.ifBlank { "test_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        val path = "tests/$testId"
        return try {
            val effectiveCount = if (questions.isNotEmpty()) questions.size.toLong() else test.questionCount
            val payload = mapOf(
                "title" to test.title.take(140),
                "titleGu" to test.titleGu.take(160),
                "category" to test.category,
                "examType" to test.examType,
                "subject" to test.subject.take(80),
                "difficulty" to test.difficulty,
                "durationMinutes" to test.durationMinutes.coerceIn(1L, 300L),
                "totalMarks" to test.totalMarks.coerceIn(1.0, 1000.0),
                "negativeMarking" to test.negativeMarking.coerceIn(0.0, 5.0),
                "premium" to test.premium,
                "published" to true,
                "questionCount" to effectiveCount.coerceIn(1L, 300L),
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            val testRef = db.document(path)
            batch.set(testRef, payload)
            questions.forEachIndexed { idx, q ->
                val qId = q.id.ifBlank { "q_${idx + 1}" }
                val qRef = testRef.collection("questions").document(qId)
                batch.set(qRef, toQuestionPayload(testId, idx, q, uid))
            }
            batch.commit().await()
            writeAuditLog(uid, email, "PUBLISH_TEST", testId, "Published test (${questions.size} Qs): ${test.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedDemoTestWithQuestions(): Result<Unit> {
        val demoBundle = SeedCatalog.demoTests.first()
        return adminPublishTest(demoBundle.meta, demoBundle.questions)
    }

    suspend fun adminPublishRecruitment(notice: RecruitmentNotice): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: "admin"
        val recId = notice.id.ifBlank { "rec_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        val path = "recruitments/$recId"
        return try {
            val payload = mapOf(
                "title" to notice.title.take(160),
                "department" to notice.department.take(120),
                "advtNo" to notice.advtNo.take(60),
                "examType" to notice.examType.take(40),
                "lastDate" to notice.lastDate.take(40),
                "vacancies" to notice.vacancies.take(40),
                "eligibility" to notice.eligibility.take(500),
                "officialUrl" to notice.officialUrl.take(300),
                "officialSource" to notice.officialSource,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            writeAuditLog(uid, email, "PUBLISH_RECRUITMENT", recId, "Published notice: ${notice.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminFetchReports(): Result<List<ModerationReport>> {
        requireUserId()
        return try {
            val snap = db.collection("reports").get().await()
            val list = snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "reports")
            Result.failure(e)
        }
    }

    suspend fun adminFetchAuditLogs(): Result<List<AuditLog>> {
        requireUserId()
        return try {
            val snap = db.collection("audit_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
            val list = snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "audit_logs")
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(report: ModerationReport, removeMessage: Boolean): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: "admin"
        return try {
            if (removeMessage) {
                db.collection("community_rooms").document(report.roomId)
                    .collection("messages").document(report.messageId)
                    .update(mapOf("status" to "removed", "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
            }
            db.collection("reports").document(report.id)
                .update(mapOf("status" to "reviewed", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            writeAuditLog(
                uid,
                email,
                if (removeMessage) "REMOVE_MESSAGE" else "DISMISS_REPORT",
                report.messageId,
                "Report ${report.id} reviewed"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/${report.id}")
            Result.failure(e)
        }
    }

    fun observePaymentOrders(userId: String): Flow<List<PaymentOrder>> = flow {
        val path = "users/$userId/payment_orders"
        emitAll(
            db.collection("users").document(userId).collection("payment_orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { it.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun markOrderPendingVerification(orderId: String, paymentId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/payment_orders/$orderId"
        return try {
            db.document(path).update(
                mapOf(
                    "razorpayPaymentId" to paymentId.take(128),
                    "status" to "pending_verification",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markOrderFailed(orderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/payment_orders/$orderId"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to "failed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(
        actorId: String,
        actorEmail: String,
        action: String,
        targetId: String,
        details: String
    ) {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        db.collection("audit_logs").document(logId).set(
            mapOf(
                "actorId" to actorId,
                "actorEmail" to actorEmail.take(120),
                "action" to action.take(80),
                "targetId" to targetId.take(128),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
