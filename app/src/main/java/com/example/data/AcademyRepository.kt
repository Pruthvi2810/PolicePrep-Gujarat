package com.example.data

import android.content.Context
import com.example.R
import com.example.core.LocalAccountProfile
import com.example.core.MediaAttachmentUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AcademyNotification
import com.example.model.AdminDirectMessage
import com.example.model.AdminPrivilegeCheck
import com.example.model.AdminUserDetail
import com.example.model.AiConversation
import com.example.model.AuditLog
import com.example.model.CommunityMessage
import com.example.model.ExamQuestion
import com.example.model.ExamTestRecord
import com.example.model.FitnessLog
import com.example.model.FirestoreSubscriptionPack
import com.example.model.ForumReply
import com.example.model.ForumThread
import com.example.model.LeaderboardEntry
import com.example.model.ModerationReport
import com.example.model.PaymentOrder
import com.example.model.RecruitmentNotice
import com.example.model.SavedQuestion
import com.example.model.SyllabusProgress
import com.example.model.TestAttempt
import com.example.model.UserGrowthStats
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
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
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

    private fun requireSafeDocId(rawId: String, label: String): String {
        val clean = rawId.trim()
        require(Regex("^[a-zA-Z0-9_-]{1,128}$").matches(clean)) {
            "Invalid $label identifier."
        }
        return clean
    }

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
        val tokenResult = runCatching { auth.currentUser?.getIdToken(false)?.await() }.getOrNull()
        val authPhone = auth.currentUser?.phoneNumber.orEmpty().trim().take(20)
        val authEmail = auth.currentUser?.email.orEmpty().trim().take(120)
        val isPhoneVerified = authPhone.isNotBlank()
        val hasEmailOtpClaim = tokenResult?.claims?.get("email_otp_verified") == true
        val isGoogleVerified = tokenResult?.signInProvider == "google.com" &&
            (auth.currentUser?.isEmailVerified == true)
        val resolvedOtpVerified = isPhoneVerified || hasEmailOtpClaim || isGoogleVerified
        val resolvedOtpChannel = when {
            isPhoneVerified -> "mobile"
            hasEmailOtpClaim -> "email"
            isGoogleVerified -> "google"
            else -> ""
        }
        val resolvedEmail = if ((isGoogleVerified || hasEmailOtpClaim) && authEmail.isNotBlank()) {
            authEmail
        } else {
            email.ifBlank { reg?.email.orEmpty() }.trim().take(120)
        }
        val resolvedMobile = if (isPhoneVerified) {
            authPhone
        } else {
            reg?.mobileNumber?.trim()?.takeIf { it.isNotBlank() } ?: authPhone
        }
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
                    "otpVerified" to resolvedOtpVerified,
                    "otpChannel" to resolvedOtpChannel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privatePayload).await()
            } else if (reg != null) {
                val privateUpdates = mutableMapOf<String, Any>(
                    "fullName" to resolvedFullName,
                    "email" to resolvedEmail,
                    "mobileNumber" to resolvedMobile,
                    "dob" to resolvedDob,
                    "gender" to resolvedGender,
                    "reservationCategory" to resolvedCategory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedOtpVerified) {
                    privateUpdates["otpVerified"] = true
                    privateUpdates["otpChannel"] = resolvedOtpChannel
                }
                privateRef.update(privateUpdates).await()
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
                "timeConsumedSec" to attempt.timeConsumedSec.coerceAtLeast(5L),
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
        notes: String,
        distanceCentimeters: Long = distanceMeters * 100L
    ): Result<Unit> {
        val uid = requireUserId()
        val logId = "fit_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/fitness_logs/$logId"
        return try {
            val resolvedCm = distanceCentimeters.coerceIn(0L, 10_000_000L)
            val resolvedMeters = if (distanceMeters > 0L) distanceMeters.coerceIn(0L, 100_000L)
            else ((resolvedCm + 50L) / 100L).coerceIn(0L, 100_000L)
            val paceSecPerKm = if (resolvedCm > 0L && durationSeconds > 0L) {
                ((durationSeconds * 100_000.0) / resolvedCm).toLong().coerceIn(0L, 3600L)
            } else 0L

            val payload = mapOf(
                "userId" to uid,
                "activityType" to activityType,
                "distanceMeters" to resolvedMeters,
                "distanceCentimeters" to resolvedCm,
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
        return try {
            val safeLogId = requireSafeDocId(logId, "fitness log")
            val path = "users/$uid/fitness_logs/$safeLogId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/fitness_logs")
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
        return try {
            val safeTopicId = requireSafeDocId(topicId, "syllabus topic")
            val path = "users/$uid/syllabus_progress/$safeTopicId"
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
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/syllabus_progress")
            Result.failure(e)
        }
    }

    fun savedQuestionDocId(testId: String, questionId: String): String {
        val safeTestId = requireSafeDocId(testId, "test")
        val safeQuestionId = requireSafeDocId(questionId, "question")
        return "${safeTestId.take(60)}__${safeQuestionId.take(60)}"
    }

    fun observeSavedQuestions(userId: String): Flow<List<SavedQuestion>> = flow {
        val path = "users/$userId/saved_questions"
        emitAll(
            db.collection("users").document(userId).collection("saved_questions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(SavedQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun saveQuestionBookmark(
        testId: String,
        testTitle: String,
        question: ExamQuestion,
        revisionNote: String = ""
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val safeTestId = requireSafeDocId(testId.ifBlank { question.testId.ifBlank { "demo_test" } }, "test")
            val safeQuestionId = requireSafeDocId(question.id, "question")
            val bookmarkId = savedQuestionDocId(safeTestId, safeQuestionId)
            val path = "users/$uid/saved_questions/$bookmarkId"
            val normalizedEn = (question.optionsEn + listOf("", "", "", "")).take(4)
            val normalizedGu = (question.optionsGu.ifEmpty { normalizedEn } + listOf("", "", "", "")).take(4)
            val validCorrect = question.correctIndices.filter { it in 0..3 }.ifEmpty { listOf(0) }.take(4)
            val payload = mapOf(
                "userId" to uid,
                "questionId" to safeQuestionId,
                "testId" to safeTestId,
                "testTitle" to testTitle.trim().ifBlank { "Mock Test" }.take(140),
                "subject" to question.subject.trim().ifBlank { "General Knowledge" }.take(80),
                "topic" to question.topic.trim().take(80),
                "questionEn" to question.questionEn.trim().ifBlank { "Question" }.take(2000),
                "questionGu" to question.questionGu.trim().take(2000),
                "optionsEn" to normalizedEn,
                "optionsGu" to normalizedGu,
                "correctIndices" to validCorrect,
                "explanationEn" to question.explanationEn.trim().take(2000),
                "explanationGu" to question.explanationGu.trim().take(2000),
                "revisionNote" to revisionNote.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/saved_questions")
            Result.failure(e)
        }
    }

    suspend fun removeQuestionBookmark(bookmarkId: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            val safeBookmarkId = requireSafeDocId(bookmarkId, "saved question")
            val path = "users/$uid/saved_questions/$safeBookmarkId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/saved_questions")
            Result.failure(e)
        }
    }

    suspend fun updateQuestionRevisionNote(bookmarkId: String, revisionNote: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            val safeBookmarkId = requireSafeDocId(bookmarkId, "saved question")
            val path = "users/$uid/saved_questions/$safeBookmarkId"
            db.document(path).update(
                mapOf(
                    "revisionNote" to revisionNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/saved_questions")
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
        return try {
            val safeRoomId = requireSafeDocId(roomId, "community room")
            val path = "community_rooms/$safeRoomId/messages/$msgId"
            val cleaned = text.trim()
            require(cleaned.isNotBlank() && cleaned.length <= 1000) { "Message must be 1-1000 characters." }
            require(!cleaned.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))) {
                "External links are not permitted in community rooms."
            }
            val payload = mapOf(
                "roomId" to safeRoomId,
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
            handleFirestoreError(e, OperationType.CREATE, "community_rooms/$roomId/messages")
            Result.failure(e)
        }
    }

    suspend fun deleteOwnMessage(roomId: String, messageId: String): Result<Unit> {
        requireUserId()
        return try {
            val safeRoomId = requireSafeDocId(roomId, "community room")
            val safeMsgId = requireSafeDocId(messageId, "message")
            val path = "community_rooms/$safeRoomId/messages/$safeMsgId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "community_rooms/messages")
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

    fun observeForumThreads(userId: String): Flow<List<ForumThread>> = flow {
        val path = "forum_threads"
        emitAll(
            db.collection("forum_threads")
                .whereEqualTo("status", "active")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ForumThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    fun observeForumReplies(threadId: String, userId: String): Flow<List<ForumReply>> = flow {
        val safeThreadId = requireSafeDocId(threadId, "forum thread")
        val path = "forum_threads/$safeThreadId/replies"
        emitAll(
            db.collection("forum_threads").document(safeThreadId).collection("replies")
                .whereEqualTo("threadId", safeThreadId)
                .whereEqualTo("status", "active")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ForumReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createForumThread(
        authorUsername: String,
        threadType: String,
        examType: String,
        subject: String,
        title: String,
        body: String
    ): Result<Unit> {
        val uid = requireUserId()
        val threadId = "thr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "forum_threads/$threadId"
        return try {
            val cleanType = if (threadType in setOf("question", "study_tip")) threadType else "question"
            val cleanExam = if (examType in setOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB", "ALL")) examType else "PSI"
            val cleanSubject = subject.trim().ifBlank { "General" }.take(80)
            require(cleanSubject.length >= 2) { "Subject must be at least 2 characters." }
            val cleanTitle = title.trim()
            require(cleanTitle.length in 5..140) { "Title must be 5 to 140 characters." }
            require(!cleanTitle.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))) {
                "External links are not permitted in forum titles."
            }
            val cleanBody = body.trim()
            require(cleanBody.length in 10..3000) { "Post details must be 10 to 3000 characters." }
            require(!cleanBody.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))) {
                "External links are not permitted in forum posts."
            }
            val cleanUsername = authorUsername.trim().ifBlank { "cadet" }.let {
                if (it.length < 2) "cadet_$it" else it
            }.take(30)

            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to cleanUsername,
                "threadType" to cleanType,
                "examType" to cleanExam,
                "subject" to cleanSubject,
                "title" to cleanTitle,
                "body" to cleanBody,
                "replyCount" to 0L,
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

    suspend fun deleteForumThread(threadId: String): Result<Unit> {
        requireUserId()
        return try {
            val safeThreadId = requireSafeDocId(threadId, "forum thread")
            val path = "forum_threads/$safeThreadId"
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "forum_threads")
            Result.failure(e)
        }
    }

    suspend fun postForumReply(
        threadId: String,
        authorUsername: String,
        body: String
    ): Result<Unit> {
        val uid = requireUserId()
        val replyId = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return try {
            val safeThreadId = requireSafeDocId(threadId, "forum thread")
            val cleanBody = body.trim()
            require(cleanBody.length in 2..1500) { "Reply must be 2 to 1500 characters." }
            require(!cleanBody.contains(Regex("https?://|www\\.", RegexOption.IGNORE_CASE))) {
                "External links are not permitted in forum replies."
            }
            val cleanUsername = authorUsername.trim().ifBlank { "cadet" }.let {
                if (it.length < 2) "cadet_$it" else it
            }.take(30)

            val threadRef = db.collection("forum_threads").document(safeThreadId)
            val replyRef = threadRef.collection("replies").document(replyId)
            val batch = db.batch()
            batch.set(
                replyRef,
                mapOf(
                    "threadId" to safeThreadId,
                    "authorId" to uid,
                    "authorUsername" to cleanUsername,
                    "body" to cleanBody,
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                threadRef,
                mapOf(
                    "replyCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "forum_threads/$threadId/replies")
            Result.failure(e)
        }
    }

    suspend fun deleteForumReply(threadId: String, replyId: String): Result<Unit> {
        requireUserId()
        return try {
            val safeThreadId = requireSafeDocId(threadId, "forum thread")
            val safeReplyId = requireSafeDocId(replyId, "forum reply")
            val threadRef = db.collection("forum_threads").document(safeThreadId)
            val replyRef = threadRef.collection("replies").document(safeReplyId)
            val currentCount = runCatching { threadRef.get().await().getLong("replyCount") ?: 0L }.getOrDefault(0L)
            val batch = db.batch()
            batch.delete(replyRef)
            if (currentCount > 0L) {
                batch.update(
                    threadRef,
                    mapOf(
                        "replyCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "forum_threads/$threadId/replies")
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

    fun observeAllLeaderboardEntries(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        val allowedExams = listOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB")
        emitAll(
            db.collection("leaderboard")
                .whereIn("examType", allowedExams)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeAcademyNotifications(userId: String): Flow<List<AcademyNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AcademyNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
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
        uid: String,
        preserveCreatedAt: com.google.firebase.Timestamp? = null,
        preserveCreatedBy: String? = null
    ): Map<String, Any> {
        val normalizedEnOpts = (q.optionsEn + listOf("", "", "", "")).take(4)
        val normalizedGuOpts = (q.optionsGu.ifEmpty { normalizedEnOpts } + listOf("", "", "", "")).take(4)
        val validCorrect = q.correctIndices.filter { it in 0..3 }.ifEmpty { listOf(0) }.take(4)
        val safeQImg = q.questionImageData.trim().takeIf { MediaAttachmentUtils.isSafeImageData(it) }.orEmpty()
        val safeSolImg = q.solutionImageData.trim().takeIf { MediaAttachmentUtils.isSafeImageData(it) }.orEmpty()
        val safeSolPdf = q.solutionPdfUrl.trim().takeIf { MediaAttachmentUtils.isSafePdfDataOrUrl(it) }.orEmpty()
        val safeSolPdfName = q.solutionPdfName.trim().take(120)
        val safeSolLink = MediaAttachmentUtils.sanitizeHttpsUrl(q.solutionLinkUrl)

        return mapOf(
            "testId" to testId,
            "orderIndex" to orderIndex.coerceIn(0, 500),
            "subject" to q.subject.trim().ifBlank { "General Knowledge" }.take(80),
            "topic" to q.topic.trim().take(80),
            "questionEn" to q.questionEn.trim().ifBlank { "Question ${orderIndex + 1}" }.take(2000),
            "questionGu" to q.questionGu.trim().take(2000),
            "questionImageData" to safeQImg,
            "optionsEn" to normalizedEnOpts,
            "optionsGu" to normalizedGuOpts,
            "correctIndices" to validCorrect,
            "multiSelect" to q.multiSelect,
            "explanationEn" to q.explanationEn.trim().take(2000),
            "explanationGu" to q.explanationGu.trim().take(2000),
            "solutionImageData" to safeSolImg,
            "solutionPdfUrl" to safeSolPdf,
            "solutionPdfName" to safeSolPdfName,
            "solutionLinkUrl" to safeSolLink,
            "published" to true,
            "createdBy" to (preserveCreatedBy?.ifBlank { uid } ?: uid),
            "createdAt" to (preserveCreatedAt ?: FieldValue.serverTimestamp()),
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
                "topic" to test.topic.trim().take(100),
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
            val testRef = db.document(path)
            testRef.set(payload).await()

            questions.chunked(250).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { localIdx, q ->
                    val globalIdx = chunkIdx * 250 + localIdx
                    val qId = q.id.ifBlank { "q_${globalIdx + 1}" }
                    val qRef = testRef.collection("questions").document(qId)
                    batch.set(qRef, toQuestionPayload(testId, globalIdx, q, uid))
                }
                batch.commit().await()
            }
            writeAuditLog(uid, email, "PUBLISH_TEST", testId, "Published test (${questions.size} Qs): ${test.title}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminFetchAllTests(): Result<List<ExamTestRecord>> {
        requireUserId()
        return try {
            val snap = db.collection("tests").get().await()
            val list = snap.toObjects(ExamTestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "tests")
            Result.failure(e)
        }
    }

    suspend fun adminFetchTestQuestions(testId: String): Result<List<ExamQuestion>> {
        requireUserId()
        val safeTestId = requireSafeDocId(testId, "test")
        return try {
            val snap = db.collection("tests").document(safeTestId).collection("questions").get().await()
            val list = snap.toObjects(ExamQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.orderIndex }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "tests/$safeTestId/questions")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateQuestionAndSolution(testId: String, question: ExamQuestion): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: "admin"
        val safeTestId = requireSafeDocId(testId, "test")
        val qId = requireSafeDocId(question.id.ifBlank { "q_${question.orderIndex + 1}" }, "question")
        val testRef = db.collection("tests").document(safeTestId)
        val qRef = testRef.collection("questions").document(qId)
        return try {
            val existingSnap = qRef.get().await()
            val existingCreatedAt = if (existingSnap.exists()) existingSnap.getTimestamp("createdAt") else null
            val existingCreatedBy = if (existingSnap.exists()) existingSnap.getString("createdBy") else null
            val payload = toQuestionPayload(
                testId = safeTestId,
                orderIndex = question.orderIndex,
                q = question,
                uid = uid,
                preserveCreatedAt = existingCreatedAt,
                preserveCreatedBy = existingCreatedBy
            )
            qRef.set(payload).await()
            if (!existingSnap.exists()) {
                val totalQs = testRef.collection("questions").get().await().size().toLong().coerceIn(1L, 300L)
                runCatching {
                    testRef.update(
                        mapOf(
                            "questionCount" to totalQs,
                            "totalMarks" to totalQs.toDouble(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            writeAuditLog(uid, email, "UPDATE_SOLUTION", "${safeTestId}_$qId", "Updated Q${question.orderIndex + 1} question & solution media")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, qRef.path)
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

    suspend fun adminFetchNotifications(): Result<List<AcademyNotification>> {
        requireUserId()
        return try {
            val snap = db.collection("notifications").get().await()
            val list = snap.toObjects(AcademyNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "notifications")
            Result.failure(e)
        }
    }

    suspend fun adminSendCustomNotification(
        title: String,
        body: String,
        category: String,
        targetRoute: String,
        targetAudience: String = "all",
        priority: String = "normal",
        senderUsername: String = "Academy Admin"
    ): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: "admin"
        val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "notifications/$notifId"
        return try {
            val cleanTitle = title.trim()
            require(cleanTitle.length in 3..120) { "Notification title must be 3 to 120 characters." }
            val cleanBody = body.trim()
            require(cleanBody.length in 5..600) { "Notification message must be 5 to 600 characters." }
            val cleanCategory = if (category in setOf("announcement", "mock_test", "exam_result", "recruitment", "subscription")) {
                category
            } else {
                "announcement"
            }
            val cleanRoute = if (targetRoute in setOf("dashboard", "tests", "recruitments", "forum", "saved", "subscription", "profile")) {
                targetRoute
            } else {
                "dashboard"
            }
            val cleanAudience = if (targetAudience in setOf("all", "free", "pro", "psi", "lrd")) {
                targetAudience
            } else {
                "all"
            }
            val cleanPriority = if (priority in setOf("normal", "high")) priority else "normal"
            val cleanSender = senderUsername.trim().ifBlank { "Academy Admin" }.let {
                if (it.length < 2) "Academy Admin" else it
            }.take(40)

            val payload = mapOf(
                "title" to cleanTitle,
                "body" to cleanBody,
                "category" to cleanCategory,
                "targetRoute" to cleanRoute,
                "targetAudience" to cleanAudience,
                "priority" to cleanPriority,
                "published" to true,
                "createdBy" to uid,
                "createdByUsername" to cleanSender,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            writeAuditLog(uid, email, "SEND_NOTIFICATION", notifId, "Broadcast [$cleanCategory/$cleanAudience]: $cleanTitle")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteNotification(notificationId: String): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email ?: "admin"
        return try {
            val safeId = requireSafeDocId(notificationId, "notification")
            val path = "notifications/$safeId"
            db.document(path).delete().await()
            writeAuditLog(uid, email, "DELETE_NOTIFICATION", safeId, "Deleted broadcast notification $safeId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "notifications/$notificationId")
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
        return try {
            val safeOrderId = requireSafeDocId(orderId, "payment order")
            val path = "users/$uid/payment_orders/$safeOrderId"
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
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/payment_orders")
            Result.failure(e)
        }
    }

    suspend fun markOrderFailed(orderId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val safeOrderId = requireSafeDocId(orderId, "payment order")
            val path = "users/$uid/payment_orders/$safeOrderId"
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
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/payment_orders")
            Result.failure(e)
        }
    }

    suspend fun registerFcmToken(
        token: String,
        notificationsEnabled: Boolean,
        examAlertsEnabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanToken = token.trim()
        if (cleanToken.length !in 10..512) {
            return Result.failure(IllegalArgumentException("Invalid FCM token length"))
        }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(cleanToken.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(24)
        val docId = "fcm_$hash"
        val docRef = db.collection("users").document(uid).collection("fcm_tokens").document(docId)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "token" to cleanToken,
                        "platform" to "android",
                        "notificationsEnabled" to notificationsEnabled,
                        "examAlertsEnabled" to examAlertsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "token" to cleanToken,
                        "platform" to "android",
                        "notificationsEnabled" to notificationsEnabled,
                        "examAlertsEnabled" to examAlertsEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncFcmSubscriptions(
        notificationsEnabled: Boolean,
        examAlertsEnabled: Boolean
    ) {
        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            val token = messaging.token.await()
            registerFcmToken(
                token = token,
                notificationsEnabled = notificationsEnabled,
                examAlertsEnabled = examAlertsEnabled
            )
            if (notificationsEnabled && examAlertsEnabled) {
                messaging.subscribeToTopic("mock_tests").await()
            } else {
                messaging.unsubscribeFromTopic("mock_tests").await()
            }
            if (notificationsEnabled) {
                messaging.subscribeToTopic("academy_announcements").await()
            } else {
                messaging.unsubscribeFromTopic("academy_announcements").await()
            }
        }
    }

    // --- ADMIN USER MANAGEMENT, MESSAGING & SUBSCRIPTION PACKS ---

    suspend fun adminFetchAllUsers(): Result<List<UserProfile>> {
        requireUserId()
        return try {
            val snap = db.collection("users").get().await()
            val list = snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun adminFetchUserDetail(user: UserProfile): Result<AdminUserDetail> {
        requireUserId()
        val safeUid = requireSafeDocId(user.userId.ifBlank { user.id }, "user")
        return try {
            val privateSnap = runCatching {
                db.collection("users").document(safeUid).collection("private").document("info").get().await()
            }.getOrNull()
            val privateInfo = privateSnap?.takeIf { it.exists() }
                ?.toObject(UserPrivateInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val attemptsSnap = db.collection("users").document(safeUid).collection("test_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            val attempts = attemptsSnap.toObjects(TestAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val fitnessSnap = db.collection("users").document(safeUid).collection("fitness_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            val fitnessLogs = fitnessSnap.toObjects(FitnessLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val growth = UserGrowthStats.compute(attempts, fitnessLogs)
            Result.success(
                AdminUserDetail(
                    user = user,
                    privateInfo = privateInfo,
                    attempts = attempts,
                    fitnessLogs = fitnessLogs,
                    growth = growth,
                    isLoading = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$safeUid")
            Result.failure(e)
        }
    }

    suspend fun adminCreateManagedUser(
        username: String,
        fullName: String,
        email: String,
        mobile: String,
        targetExam: String,
        district: String,
        makePaid: Boolean,
        tierId: String = "monthly"
    ): Result<UserProfile> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email ?: "admin"
        val cleanUsername = username.trim().replace(Regex("[^a-zA-Z0-9_ ]"), "").take(30)
        require(cleanUsername.length >= 2) { "Username must be at least 2 characters." }
        val newUid = "usr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val resolvedTier = if (makePaid) tierId.trim().lowercase().ifBlank { "monthly" } else "free"
        val resolvedRole = if (makePaid) "premium_user" else "free_user"
        val safeExam = if (targetExam in setOf("PSI", "LRD", "JAIL_SEPOY", "GPSC", "GSSSB")) targetExam else "PSI"
        val safeDistrict = district.trim().takeIf { it.length in 2..60 } ?: "Gandhinagar"

        return try {
            val publicRef = db.collection("users").document(newUid)
            val payload = mapOf(
                "userId" to newUid,
                "username" to cleanUsername,
                "photoUrl" to "",
                "targetExam" to safeExam,
                "applyJob" to if (safeExam == "LRD") "LRD" else "PSI",
                "district" to safeDistrict,
                "language" to "en",
                "role" to resolvedRole,
                "subscriptionTier" to resolvedTier,
                "totalTests" to 0L,
                "avgScore" to 0.0,
                "highestScore" to 0.0,
                "accuracyPercent" to 0.0,
                "dailyGoalMinutes" to 60L,
                "todayStudyMinutes" to 0L,
                "aiQueriesToday" to 0L,
                "accountStatus" to "active",
                "blockedUntilMs" to 0L,
                "blockReason" to "",
                "manualPaidAccess" to makePaid,
                "grantedTestIds" to emptyList<String>(),
                "adminCreated" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            publicRef.set(payload).await()

            val cleanName = fullName.trim().ifBlank { cleanUsername }.take(80)
            publicRef.collection("private").document("info").set(
                mapOf(
                    "userId" to newUid,
                    "fullName" to cleanName,
                    "email" to email.trim().take(120),
                    "mobileNumber" to mobile.trim().take(20),
                    "dob" to "",
                    "gender" to "Unspecified",
                    "reservationCategory" to "GENERAL",
                    "otpVerified" to false,
                    "otpChannel" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            writeAuditLog(adminUid, adminEmail, "CREATE_USER", newUid, "Added user $cleanUsername ($resolvedTier)")
            Result.success(
                UserProfile(
                    id = newUid,
                    userId = newUid,
                    username = cleanUsername,
                    targetExam = safeExam,
                    district = safeDistrict,
                    role = resolvedRole,
                    subscriptionTier = resolvedTier,
                    manualPaidAccess = makePaid,
                    adminCreated = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$newUid")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserAccessAndStatus(
        targetUser: UserProfile,
        subscriptionTier: String,
        manualPaidAccess: Boolean,
        grantedTestIds: List<String>,
        accountStatus: String,
        blockedUntilMs: Long,
        blockReason: String
    ): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email ?: "admin"
        val safeUid = requireSafeDocId(targetUser.userId.ifBlank { targetUser.id }, "user")
        val cleanTier = subscriptionTier.trim().lowercase().ifBlank { "free" }
        val safeStatus = if (accountStatus in setOf("active", "temp_blocked", "blocked")) accountStatus else "active"
        val preservePrivilegedRole = targetUser.role in setOf("admin", "super_admin", "moderator")
        val nextRole = when {
            preservePrivilegedRole -> targetUser.role
            manualPaidAccess || cleanTier != "free" -> "premium_user"
            else -> "free_user"
        }
        val cleanGrants = grantedTestIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(100)
        return try {
            db.collection("users").document(safeUid).update(
                mapOf(
                    "role" to nextRole,
                    "subscriptionTier" to cleanTier,
                    "manualPaidAccess" to manualPaidAccess,
                    "grantedTestIds" to cleanGrants,
                    "accountStatus" to safeStatus,
                    "blockedUntilMs" to blockedUntilMs.coerceAtLeast(0L),
                    "blockReason" to blockReason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                adminUid,
                adminEmail,
                "UPDATE_USER_ACCESS",
                safeUid,
                "tier=$cleanTier, paid=$manualPaidAccess, status=$safeStatus, granted=${cleanGrants.size}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$safeUid")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteUser(targetUserId: String, username: String): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email ?: "admin"
        val safeUid = requireSafeDocId(targetUserId, "user")
        require(safeUid != adminUid) { "You cannot delete your own active Admin account." }
        return try {
            runCatching {
                db.collection("users").document(safeUid).collection("private").document("info").delete().await()
            }
            db.collection("users").document(safeUid).delete().await()
            writeAuditLog(adminUid, adminEmail, "DELETE_USER", safeUid, "Deleted user $username")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$safeUid")
            Result.failure(e)
        }
    }

    fun observeAdminDirectMessages(targetUserId: String, observerUid: String): Flow<List<AdminDirectMessage>> = flow {
        val safeUid = requireSafeDocId(targetUserId, "user")
        val path = "users/$safeUid/admin_messages"
        emitAll(
            db.collection("users").document(safeUid).collection("admin_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminDirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, observerUid)
        )
    }

    suspend fun sendAdminDirectMessage(
        targetUserId: String,
        senderRole: String,
        senderName: String,
        text: String
    ): Result<Unit> {
        val senderUid = requireUserId()
        val safeUid = requireSafeDocId(targetUserId, "user")
        val cleanText = text.trim()
        require(cleanText.length in 1..1500) { "Message must be 1 to 1500 characters." }
        val cleanRole = if (senderRole == "admin") "admin" else "student"
        val cleanName = senderName.trim().ifBlank { if (cleanRole == "admin") "Super Admin" else "Cadet" }.take(60)
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$safeUid/admin_messages/$msgId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to safeUid,
                    "senderId" to senderUid,
                    "senderRole" to cleanRole,
                    "senderName" to cleanName,
                    "text" to cleanText,
                    "readByUser" to (cleanRole == "student"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (cleanRole == "admin") {
                val adminEmail = auth.currentUser?.email ?: "admin"
                writeAuditLog(senderUid, adminEmail, "MESSAGE_USER", safeUid, "Sent direct message to $safeUid")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markDirectMessagesReadByUser(userId: String, messages: List<AdminDirectMessage>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (uid != userId) return Result.success(Unit)
        val unread = messages.filter { it.senderRole == "admin" && !it.readByUser && it.id.isNotBlank() }
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            unread.take(50).forEach { msg ->
                val ref = db.collection("users").document(uid).collection("admin_messages").document(msg.id)
                batch.update(ref, mapOf("readByUser" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    fun observeSubscriptionPacks(userId: String): Flow<List<FirestoreSubscriptionPack>> = flow {
        val path = "subscription_plans"
        emitAll(
            db.collection("subscription_plans")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreSubscriptionPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.priceInr }
                }
                .logFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun adminUpsertSubscriptionPack(pack: FirestoreSubscriptionPack): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email ?: "admin"
        val cleanId = pack.id.trim().lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .ifBlank { "pack_${UUID.randomUUID().toString().replace("-", "").take(8)}" }
            .take(40)
        val finalId = if (cleanId.length < 2) "pack_$cleanId" else cleanId
        val docRef = db.collection("subscription_plans").document(finalId)
        return try {
            val cleanName = pack.nameEn.trim()
            require(cleanName.length in 2..80) { "Pack name must be 2 to 80 characters." }
            val existing = docRef.get().await()
            val existingCreated = if (existing.exists()) existing.getTimestamp("createdAt") else null
            val payload = mapOf(
                "nameEn" to cleanName,
                "nameGu" to pack.nameGu.trim().ifBlank { cleanName }.take(100),
                "priceInr" to pack.priceInr.coerceIn(0, 50000),
                "originalPriceInr" to pack.originalPriceInr.coerceIn(pack.priceInr, 100000),
                "durationDays" to pack.durationDays.coerceIn(1, 3650),
                "durationLabel" to pack.durationLabel.trim().ifBlank { "${pack.durationDays.coerceIn(1, 3650)} Days" }.take(40),
                "badge" to pack.badge.trim().take(30),
                "featureKeys" to pack.featureKeys.distinct().take(20),
                "customFeatures" to pack.customFeatures.map { it.trim() }.filter { it.isNotBlank() }.take(20),
                "active" to pack.active,
                "playProductId" to pack.playProductId.trim().take(80),
                "createdAt" to (existingCreated ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            writeAuditLog(adminUid, adminEmail, "SAVE_SUBSCRIPTION_PACK", finalId, "Saved pack $cleanName (₹${pack.priceInr}, ${pack.featureKeys.size} features)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteSubscriptionPack(packId: String): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email ?: "admin"
        val safeId = requireSafeDocId(packId, "subscription pack")
        return try {
            db.collection("subscription_plans").document(safeId).delete().await()
            writeAuditLog(adminUid, adminEmail, "DELETE_SUBSCRIPTION_PACK", safeId, "Deleted pack $safeId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "subscription_plans/$safeId")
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
