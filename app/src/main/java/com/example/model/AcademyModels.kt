package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TargetExam(val code: String, val displayName: String, val displayNameGu: String) {
    PSI("PSI", "PSI (Police Sub Inspector)", "PSI (પોલીસ સબ ઇન્સ્પેક્ટર)"),
    LRD("LRD", "LRD / Police Constable", "LRD / પોલીસ કોન્સ્ટેબલ"),
    JAIL_SEPOY("JAIL_SEPOY", "Jail Sepoy", "જેલ સિપાહી"),
    GPSC("GPSC", "GPSC Class 1-2", "GPSC વર્ગ ૧-૨"),
    GSSSB("GSSSB", "GSSSB CCE / Clerk", "GSSSB CCE / ક્લાર્ક");

    companion object {
        fun fromCode(raw: String?): TargetExam =
            entries.firstOrNull { it.code == raw } ?: PSI
    }
}

enum class TestCategory(val code: String, val title: String, val titleGu: String) {
    DEMO("DEMO", "Free Demo Tests", "ફ્રી ડેમો ટેસ્ટ"),
    TOPIC("TOPIC", "Topic-wise Tests", "ટોપિક મુજબ ટેસ્ટ"),
    SUBJECT("SUBJECT", "Subject-wise Tests", "વિષય મુજબ ટેસ્ટ"),
    FULL_MOCK("FULL_MOCK", "Full Mock Tests", "ફુલ મોક ટેસ્ટ"),
    PYQ("PYQ", "Previous Year Papers", "અગાઉના વર્ષના પેપર");

    companion object {
        fun fromCode(raw: String?): TestCategory =
            entries.firstOrNull { it.code == raw } ?: DEMO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "cadet",
    val photoUrl: String = "",
    val targetExam: String = "PSI",
    val applyJob: String = "PSI",
    val district: String = "Gandhinagar",
    val language: String = "en",
    val role: String = "free_user",
    val subscriptionTier: String = "free",
    val totalTests: Long = 0L,
    val avgScore: Double = 0.0,
    val highestScore: Double = 0.0,
    val accuracyPercent: Double = 0.0,
    val dailyGoalMinutes: Long = 60L,
    val todayStudyMinutes: Long = 25L,
    val aiQueriesToday: Long = 0L,
    val accountStatus: String = "active",
    val blockedUntilMs: Long = 0L,
    val blockReason: String = "",
    val manualPaidAccess: Boolean = false,
    val grantedTestIds: List<String> = emptyList(),
    val adminCreated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Exclude
    fun isCurrentlyBlocked(nowMs: Long = System.currentTimeMillis()): Boolean =
        when (accountStatus) {
            "blocked" -> true
            "temp_blocked" -> blockedUntilMs == 0L || blockedUntilMs > nowMs
            else -> false
        }

    @Exclude
    fun isPaidSubscriber(): Boolean =
        manualPaidAccess || subscriptionTier.lowercase() != "free"
}

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val mobileNumber: String = "",
    val dob: String = "",
    val gender: String = "Unspecified",
    val reservationCategory: String = "GENERAL",
    val otpVerified: Boolean = false,
    val otpChannel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamTestRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val titleGu: String = "",
    val category: String = "DEMO",
    val examType: String = "PSI",
    val subject: String = "General Knowledge",
    val topic: String = "",
    val difficulty: String = "Medium",
    val durationMinutes: Long = 15L,
    val totalMarks: Double = 20.0,
    val negativeMarking: Double = 0.25,
    val premium: Boolean = false,
    val published: Boolean = true,
    val questionCount: Long = 10L,
    val createdBy: String = "academy",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamQuestion(
    @DocumentId val id: String = "",
    val testId: String = "",
    val orderIndex: Int = 0,
    val subject: String = "General Knowledge",
    val topic: String = "",
    val questionEn: String = "",
    val questionGu: String = "",
    val questionImageData: String = "",
    val optionsEn: List<String> = emptyList(),
    val optionsGu: List<String> = emptyList(),
    val correctIndices: List<Int> = emptyList(),
    val multiSelect: Boolean = false,
    val explanationEn: String = "",
    val explanationGu: String = "",
    val solutionImageData: String = "",
    val solutionPdfUrl: String = "",
    val solutionPdfName: String = "",
    val solutionLinkUrl: String = "",
    val published: Boolean = true,
    val createdBy: String = "academy",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val correctIndexSet: Set<Int>
        get() = correctIndices.toSet()
}

data class ExamTestBundle(
    val meta: ExamTestRecord,
    val questions: List<ExamQuestion>
)

@Keep
@IgnoreExtraProperties
data class TestAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val testId: String = "",
    val testTitle: String = "",
    val category: String = "DEMO",
    val subject: String = "",
    val totalMarks: Double = 0.0,
    val obtainedMarks: Double = 0.0,
    val correctCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val unattemptedCount: Long = 0L,
    val accuracyPercent: Double = 0.0,
    val timeConsumedSec: Long = 0L,
    val status: String = "completed",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FitnessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val activityType: String = "running",
    val distanceMeters: Long = 0L,
    val distanceCentimeters: Long = 0L,
    val durationSeconds: Long = 0L,
    val paceSecPerKm: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val effectiveDistanceCm: Long
        get() = if (distanceCentimeters > 0L) distanceCentimeters else distanceMeters * 100L

    @get:Exclude
    val effectiveDistanceMetersDecimal: Double
        get() = effectiveDistanceCm / 100.0
}

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "General Knowledge",
    val questionText: String = "",
    val answerText: String = "",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyllabusProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topicId: String = "",
    val examId: String = "",
    val subjectId: String = "",
    val completed: Boolean = false,
    val bookmarked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityMessage(
    @DocumentId val id: String = "",
    val roomId: String = "general",
    val authorId: String = "",
    val authorUsername: String = "",
    val text: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val roomId: String = "",
    val messageId: String = "",
    val reason: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val district: String = "",
    val examType: String = "PSI",
    val testId: String = "",
    val testTitle: String = "",
    val score: Double = 0.0,
    val accuracyPercent: Double = 0.0,
    val timeConsumedSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TopperStanding(
    val userId: String = "",
    val username: String = "",
    val district: String = "",
    val primaryExamType: String = "PSI",
    val cumulativeScore: Double = 0.0,
    val testsCompleted: Int = 0,
    val bestScore: Double = 0.0,
    val avgAccuracyPercent: Double = 0.0,
    val totalTimeConsumedSec: Long = 0L,
    val latestTestTitle: String = ""
)

fun aggregateToppersStandings(
    entries: List<LeaderboardEntry>,
    examFilter: String = "ALL"
): List<TopperStanding> {
    val normalizedFilter = examFilter.trim().uppercase()
    val filtered = if (normalizedFilter == "ALL" || normalizedFilter.isBlank()) {
        entries
    } else {
        entries.filter { it.examType.equals(normalizedFilter, ignoreCase = true) }
    }
    if (filtered.isEmpty()) return emptyList()

    return filtered
        .groupBy { entry -> entry.userId.ifBlank { entry.username.lowercase() } }
        .map { (key, group) ->
            val orderedByRecent = group.sortedByDescending { it.createdAt?.seconds ?: 0L }
            val latest = orderedByRecent.first()
            val primaryExam = if (normalizedFilter != "ALL" && normalizedFilter.isNotBlank()) {
                normalizedFilter
            } else {
                group.groupingBy { it.examType }.eachCount().maxByOrNull { it.value }?.key ?: latest.examType
            }
            val cleanName = latest.username.removeSuffix(" (You)").ifBlank { "cadet" }
            TopperStanding(
                userId = latest.userId.ifBlank { key },
                username = cleanName,
                district = latest.district.ifBlank { "Gandhinagar" },
                primaryExamType = primaryExam,
                cumulativeScore = group.sumOf { it.score },
                testsCompleted = group.size,
                bestScore = group.maxOfOrNull { it.score } ?: 0.0,
                avgAccuracyPercent = group.map { it.accuracyPercent }.average().coerceIn(0.0, 100.0),
                totalTimeConsumedSec = group.sumOf { it.timeConsumedSec.coerceAtLeast(0L) },
                latestTestTitle = latest.testTitle
            )
        }
        .sortedWith(
            compareByDescending<TopperStanding> { it.cumulativeScore }
                .thenByDescending { it.avgAccuracyPercent }
                .thenByDescending { it.testsCompleted }
                .thenBy { it.totalTimeConsumedSec }
        )
}

@Keep
@IgnoreExtraProperties
data class RecruitmentNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val department: String = "",
    val advtNo: String = "",
    val examType: String = "PSI",
    val lastDate: String = "",
    val vacancies: String = "",
    val eligibility: String = "",
    val officialUrl: String = "",
    val officialSource: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SyllabusTopicItem(
    val id: String,
    val examType: String,
    val subject: String,
    val topicEn: String,
    val topicGu: String,
    val subtopics: List<String>,
    val weightageMarks: Int,
    val studyTip: String
)

data class PhysicalStandardRule(
    val examType: String,
    val gender: String,
    val runDistanceMeters: Int,
    val maxTimeDisplay: String,
    val longJumpTarget: String,
    val highJumpTarget: String,
    val note: String,
    val maxRunTimeSeconds: Long = 1500L,
    val longJumpTargetMeters: Double = 4.27,
    val highJumpTargetMeters: Double = 1.22
)

data class SubscriptionPlan(
    val id: String,
    val nameEn: String,
    val nameGu: String,
    val priceInr: Int,
    val originalPriceInr: Int,
    val durationLabel: String,
    val badge: String?,
    val features: List<String>,
    val playProductId: String = ""
)

data class CommunityRoom(
    val id: String,
    val titleEn: String,
    val titleGu: String,
    val description: String
)

data class AdminPrivilegeCheck(
    val isSignedIn: Boolean = false,
    val uid: String = "",
    val email: String = "",
    val isEmailVerified: Boolean = false,
    val hasAdminCustomClaim: Boolean = false,
    val hasAdminsCollectionDoc: Boolean = false,
    val firestoreUserRole: String = "",
    val isVerifiedBootstrapAdmin: Boolean = false
) {
    val isAuthorized: Boolean
        get() = isSignedIn && (
            hasAdminCustomClaim ||
            hasAdminsCollectionDoc ||
            firestoreUserRole in setOf("admin", "super_admin") ||
            isVerifiedBootstrapAdmin
        )
}

sealed interface AdminAuthState {
    data object Unverified : AdminAuthState
    data object Verifying : AdminAuthState
    data class Authorized(val check: AdminPrivilegeCheck) : AdminAuthState
    data class Denied(val check: AdminPrivilegeCheck, val reason: String) : AdminAuthState
}

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "monthly",
    val planTitle: String = "",
    val amountInr: Long = 0L,
    val currency: String = "INR",
    val provider: String = "razorpay",
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val status: String = "created",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ForumThread(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val threadType: String = "question",
    val examType: String = "PSI",
    val subject: String = "General",
    val title: String = "",
    val body: String = "",
    val replyCount: Long = 0L,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ForumReply(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val body: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedQuestion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val testId: String = "",
    val testTitle: String = "",
    val subject: String = "",
    val topic: String = "",
    val questionEn: String = "",
    val questionGu: String = "",
    val optionsEn: List<String> = emptyList(),
    val optionsGu: List<String> = emptyList(),
    val correctIndices: List<Int> = emptyList(),
    val explanationEn: String = "",
    val explanationGu: String = "",
    val revisionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val correctIndexSet: Set<Int>
        get() = correctIndices.toSet()
}

@Keep
@IgnoreExtraProperties
data class AcademyNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    val targetRoute: String = "dashboard",
    val targetAudience: String = "all",
    val priority: String = "normal",
    val published: Boolean = true,
    val createdBy: String = "",
    val createdByUsername: String = "Academy Admin",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AppFeatureDefinition(
    val key: String,
    val label: String,
    val shortSummary: String
)

object AppFeatureCatalog {
    const val FEATURE_ALL_MOCK_TESTS = "all_mock_tests"
    const val FEATURE_TOPIC_DRILLS = "topic_drills"
    const val FEATURE_UNLIMITED_AI = "unlimited_ai_solver"
    const val FEATURE_PHOTO_OCR = "photo_ocr_solver"
    const val FEATURE_SOLUTION_MEDIA = "solution_media_pdfs"
    const val FEATURE_FULL_LEADERBOARD = "full_leaderboard"

    val allFeatures: List<AppFeatureDefinition> = listOf(
        AppFeatureDefinition(
            key = FEATURE_ALL_MOCK_TESTS,
            label = "All Paid Test Series & Full Mocks",
            shortSummary = "Unlocks PSI, LRD, Jail Sepoy & GPSC paid test series"
        ),
        AppFeatureDefinition(
            key = FEATURE_TOPIC_DRILLS,
            label = "Topic-Wise Syllabus Drills",
            shortSummary = "Unlocks topic-wise paid tests and drills"
        ),
        AppFeatureDefinition(
            key = FEATURE_UNLIMITED_AI,
            label = "Unlimited AI Doubt Solver",
            shortSummary = "Removes the 5/day AI Doubt Solver cap"
        ),
        AppFeatureDefinition(
            key = FEATURE_PHOTO_OCR,
            label = "AI Photo OCR Question Solver",
            shortSummary = "Enables camera/gallery OCR question solving"
        ),
        AppFeatureDefinition(
            key = FEATURE_SOLUTION_MEDIA,
            label = "Solution Photos, PDFs & Links",
            shortSummary = "Unlocks attached solution PDFs, diagrams & study links"
        ),
        AppFeatureDefinition(
            key = FEATURE_FULL_LEADERBOARD,
            label = "Full District & Toppers Analytics",
            shortSummary = "Full district ranking insights & toppers breakdown"
        )
    )

    val allFeatureKeys: Set<String> = allFeatures.map { it.key }.toSet()

    fun labelForKey(key: String): String =
        allFeatures.firstOrNull { it.key == key }?.label ?: key

    fun resolveActiveFeatures(
        profile: UserProfile?,
        packs: List<FirestoreSubscriptionPack>,
        isAdmin: Boolean
    ): Set<String> {
        if (isAdmin) return allFeatureKeys
        if (profile == null) return emptySet()

        val tier = profile.subscriptionTier.trim().lowercase()
        val matchedPack = if (tier.isNotBlank() && tier != "free") {
            packs.firstOrNull { it.active && it.id.equals(tier, ignoreCase = true) }
        } else {
            null
        }
        return when {
            matchedPack != null -> matchedPack.featureKeys.toSet()
            profile.manualPaidAccess -> allFeatureKeys
            tier.isNotBlank() && tier != "free" -> allFeatureKeys
            else -> emptySet()
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSubscriptionPack(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameGu: String = "",
    val priceInr: Int = 199,
    val originalPriceInr: Int = 399,
    val durationDays: Int = 30,
    val durationLabel: String = "30 Days",
    val badge: String = "",
    val featureKeys: List<String> = emptyList(),
    val customFeatures: List<String> = emptyList(),
    val active: Boolean = true,
    val playProductId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Exclude
    fun toSubscriptionPlan(): SubscriptionPlan {
        val mappedFeatures = buildList {
            featureKeys.forEach { key -> add(AppFeatureCatalog.labelForKey(key)) }
            customFeatures.forEach { if (it.isNotBlank()) add(it) }
        }
        return SubscriptionPlan(
            id = id,
            nameEn = nameEn,
            nameGu = nameGu.ifBlank { nameEn },
            priceInr = priceInr,
            originalPriceInr = originalPriceInr.coerceAtLeast(priceInr),
            durationLabel = durationLabel.ifBlank { "$durationDays Days" },
            badge = badge.takeIf { it.isNotBlank() },
            features = mappedFeatures.ifEmpty { listOf("Full Academy Access") },
            playProductId = playProductId
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AdminDirectMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderId: String = "",
    val senderRole: String = "admin",
    val senderName: String = "Academy Admin",
    val text: String = "",
    val readByUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class UserGrowthStats(
    val totalTests: Int = 0,
    val avgScore: Double = 0.0,
    val bestScore: Double = 0.0,
    val avgAccuracy: Double = 0.0,
    val growthDeltaScore: Double = 0.0,
    val growthTrendLabel: String = "Stable",
    val fitnessSessionsCount: Int = 0
) {
    companion object {
        fun compute(attempts: List<TestAttempt>, fitnessLogs: List<FitnessLog>): UserGrowthStats {
            if (attempts.isEmpty()) {
                return UserGrowthStats(
                    totalTests = 0,
                    avgScore = 0.0,
                    bestScore = 0.0,
                    avgAccuracy = 0.0,
                    growthDeltaScore = 0.0,
                    growthTrendLabel = if (fitnessLogs.isNotEmpty()) "Active on Ground" else "No Tests Yet",
                    fitnessSessionsCount = fitnessLogs.size
                )
            }
            val chronological = attempts.sortedBy { it.createdAt?.seconds ?: 0L }
            val avg = chronological.map { it.obtainedMarks }.average()
            val best = chronological.maxOfOrNull { it.obtainedMarks } ?: 0.0
            val avgAcc = chronological.map { it.accuracyPercent }.average().coerceIn(0.0, 100.0)
            val delta = if (chronological.size >= 2) {
                val mid = chronological.size / 2
                val earlierAvg = chronological.take(mid).map { it.obtainedMarks }.average()
                val recentAvg = chronological.drop(mid).map { it.obtainedMarks }.average()
                recentAvg - earlierAvg
            } else {
                0.0
            }
            val label = when {
                chronological.size < 2 -> "Baseline"
                delta >= 0.5 -> "+${String.format("%.1f", delta)} Improving"
                delta <= -0.5 -> "${String.format("%.1f", delta)} Needs Review"
                else -> "Steady"
            }
            return UserGrowthStats(
                totalTests = chronological.size,
                avgScore = avg,
                bestScore = best,
                avgAccuracy = avgAcc,
                growthDeltaScore = delta,
                growthTrendLabel = label,
                fitnessSessionsCount = fitnessLogs.size
            )
        }
    }
}

data class AdminUserDetail(
    val user: UserProfile,
    val privateInfo: UserPrivateInfo? = null,
    val attempts: List<TestAttempt> = emptyList(),
    val fitnessLogs: List<FitnessLog> = emptyList(),
    val growth: UserGrowthStats = UserGrowthStats(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
