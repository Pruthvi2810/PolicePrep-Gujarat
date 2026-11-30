package com.example

import com.example.core.LocalAccountProfile
import com.example.core.MediaAttachmentUtils
import com.example.data.PaymentCallbackBridge
import com.example.data.RazorpayCheckoutOutcome
import com.example.data.RazorpayTokenValidator
import com.example.data.SeedCatalog
import com.example.model.AdminPrivilegeCheck
import com.example.model.AppFeatureCatalog
import com.example.model.FirestoreSubscriptionPack
import com.example.model.FitnessLog
import com.example.model.LeaderboardEntry
import com.example.model.PaymentOrder
import com.example.model.TargetExam
import com.example.model.TestAttempt
import com.example.model.UserGrowthStats
import com.example.model.UserProfile
import com.example.model.aggregateToppersStandings
import com.example.notifications.AcademyNotificationHelper
import com.example.ui.components.TimerUrgency
import com.example.ui.components.computeTimeProgress
import com.example.ui.components.formatExamTimer
import com.example.ui.components.resolveTimerUrgency
import com.example.ui.screens.PERFORMANCE_TREND_WINDOWS
import com.example.ui.screens.evaluateLongJumpReadiness
import com.example.ui.screens.evaluateRunningReadiness
import com.example.ui.screens.filterAttemptsForWindow
import com.example.ui.screens.formatPointsLabel
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ExampleUnitTest {

    @Test
    fun examScoring_appliesNegativeMarkingCorrectly() {
        val marksPerQuestion = 2.0
        val negativeMarking = 0.25
        val correct = 3
        val incorrect = 2
        val obtained = (correct * marksPerQuestion) - (incorrect * negativeMarking)
        assertEquals(5.5, obtained, 0.001)
    }

    @Test
    fun fitnessPaceCalculation_computesSecondsPerKm() {
        val distanceMeters = 5000L
        val durationSeconds = 1200L // 20 minutes
        val paceSecPerKm = ((durationSeconds * 1000.0) / distanceMeters).toLong()
        assertEquals(240L, paceSecPerKm) // 4 min/km
    }

    @Test
    fun seedCatalog_containsValidTestsAndQuestions() {
        assertTrue(SeedCatalog.demoTests.isNotEmpty())
        val megaDemo = SeedCatalog.demoTests.first()
        assertEquals("demo_psi_01", megaDemo.meta.id)
        assertEquals(20, megaDemo.questions.size)
        assertEquals(20.0, megaDemo.meta.totalMarks, 0.001)
        SeedCatalog.demoTests.forEach { bundle ->
            assertTrue(bundle.questions.isNotEmpty())
            bundle.questions.forEach { q ->
                assertTrue(q.optionsEn.size == 4)
                assertTrue(q.optionsGu.size == 4)
                assertTrue(q.correctIndices.isNotEmpty())
                assertEquals(q.correctIndices.toSet(), q.correctIndexSet)
            }
        }
        assertEquals(TargetExam.PSI, TargetExam.fromCode("PSI"))
        assertEquals(TargetExam.PSI, TargetExam.fromCode("UNKNOWN"))
    }

    @Test
    fun localAccountProfile_optionalFieldsDefaultCleanly() {
        val account = LocalAccountProfile(hasAccount = true, isActive = true, username = "cadet_raj")
        assertTrue(account.hasAccount)
        assertTrue(account.isActive)
        assertEquals("cadet_raj", account.username)
        assertEquals("", account.fullName)
        assertEquals("", account.contact)
        assertEquals("PSI", account.targetExam)
        assertFalse(account.otpVerified)
        assertFalse(LocalAccountProfile().isActive)
    }

    @Test
    fun adminPrivilegeCheck_enforcesSignedInClaimsOrFirestoreRole() {
        assertFalse(AdminPrivilegeCheck(isSignedIn = false, hasAdminCustomClaim = true).isAuthorized)
        assertFalse(AdminPrivilegeCheck(isSignedIn = true, firestoreUserRole = "free_user").isAuthorized)
        assertFalse(AdminPrivilegeCheck(isSignedIn = true, firestoreUserRole = "premium_user").isAuthorized)

        assertTrue(AdminPrivilegeCheck(isSignedIn = true, hasAdminCustomClaim = true).isAuthorized)
        assertTrue(AdminPrivilegeCheck(isSignedIn = true, hasAdminsCollectionDoc = true).isAuthorized)
        assertTrue(AdminPrivilegeCheck(isSignedIn = true, firestoreUserRole = "admin").isAuthorized)
        assertTrue(AdminPrivilegeCheck(isSignedIn = true, firestoreUserRole = "super_admin").isAuthorized)
        assertTrue(AdminPrivilegeCheck(isSignedIn = true, isVerifiedBootstrapAdmin = true).isAuthorized)
    }

    @Test
    fun paymentModel_andSubscriptionCatalog_areValid() {
        val paidPlans = SeedCatalog.subscriptionPlans.filter { it.priceInr > 0 }
        assertEquals(listOf("monthly", "quarterly", "yearly"), paidPlans.map { it.id })
        assertEquals(listOf(199, 499, 1299), paidPlans.map { it.priceInr })

        val order = PaymentOrder(
            id = "order_test123",
            userId = "uid_1",
            planId = "monthly",
            planTitle = "Monthly Cadet Pro",
            amountInr = 199L,
            razorpayOrderId = "order_test123"
        )
        assertEquals("INR", order.currency)
        assertEquals("razorpay", order.provider)
        assertEquals("created", order.status)

        val success = RazorpayCheckoutOutcome.Success(
            paymentId = "pay_abc",
            orderId = "order_test123",
            signature = "sig_xyz"
        )
        assertEquals("order_test123", success.orderId)

        val validSig = "A".repeat(64)
        val validToken = RazorpayTokenValidator.validateSuccessToken(
            orderId = "order_test123",
            paymentId = "pay_abc999",
            signature = validSig,
            expectedOrderId = "order_test123"
        )
        assertTrue(validToken.isSuccess)
        assertEquals("a".repeat(64), validToken.getOrThrow().signature)

        val mismatchedOrder = RazorpayTokenValidator.validateSuccessToken(
            orderId = "order_other999",
            paymentId = "pay_abc999",
            signature = validSig,
            expectedOrderId = "order_test123"
        )
        assertTrue(mismatchedOrder.isFailure)

        val badSignature = RazorpayTokenValidator.validateSuccessToken(
            orderId = "order_test123",
            paymentId = "pay_abc999",
            signature = "not_hex_sig",
            expectedOrderId = "order_test123"
        )
        assertTrue(badSignature.isFailure)

        PaymentCallbackBridge.setPendingOrderId("order_pending_01")
        assertEquals("order_pending_01", PaymentCallbackBridge.peekPendingOrderId())
        assertEquals("order_pending_01", PaymentCallbackBridge.consumePendingOrderId())
        assertEquals(null, PaymentCallbackBridge.peekPendingOrderId())
    }

    @Test
    fun performanceTrends_filtersWindowsAndComputesPercentagesAccurately() {
        assertEquals(listOf(2, 7, 15, 30, 60), PERFORMANCE_TREND_WINDOWS)
        val nowMs = 1_750_000_000_000L
        val dayMs = 86_400_000L
        val attempts = listOf(
            TestAttempt(id = "a1", testTitle = "1D", totalMarks = 100.0, obtainedMarks = 80.0, createdAt = Timestamp(Date(nowMs - 1 * dayMs))),
            TestAttempt(id = "a5", testTitle = "5D", totalMarks = 100.0, obtainedMarks = 70.0, createdAt = Timestamp(Date(nowMs - 5 * dayMs))),
            TestAttempt(id = "a12", testTitle = "12D", totalMarks = 20.0, obtainedMarks = 15.0, createdAt = Timestamp(Date(nowMs - 12 * dayMs))),
            TestAttempt(id = "a25", testTitle = "25D", totalMarks = 100.0, obtainedMarks = 60.0, createdAt = Timestamp(Date(nowMs - 25 * dayMs))),
            TestAttempt(id = "a45", testTitle = "45D", totalMarks = 100.0, obtainedMarks = 50.0, createdAt = Timestamp(Date(nowMs - 45 * dayMs))),
            TestAttempt(id = "a75", testTitle = "75D", totalMarks = 100.0, obtainedMarks = 40.0, createdAt = Timestamp(Date(nowMs - 75 * dayMs)))
        )

        assertEquals(listOf("a1"), filterAttemptsForWindow(attempts, 2, nowMs).map { it.attempt.id })
        assertEquals(listOf("a5", "a1"), filterAttemptsForWindow(attempts, 7, nowMs).map { it.attempt.id })
        assertEquals(listOf("a12", "a5", "a1"), filterAttemptsForWindow(attempts, 15, nowMs).map { it.attempt.id })
        assertEquals(listOf("a25", "a12", "a5", "a1"), filterAttemptsForWindow(attempts, 30, nowMs).map { it.attempt.id })
        assertEquals(listOf("a45", "a25", "a12", "a5", "a1"), filterAttemptsForWindow(attempts, 60, nowMs).map { it.attempt.id })

        val a12Point = filterAttemptsForWindow(attempts, 15, nowMs).first()
        assertEquals(75.0, a12Point.percentScore, 0.001)
    }

    @Test
    fun notificationHelper_mapsChannelsAndRoutes() {
        assertEquals(
            AcademyNotificationHelper.CHANNEL_EXAM_RESULTS,
            AcademyNotificationHelper.channelForType(AcademyNotificationHelper.TYPE_EXAM_RESULT)
        )
        assertEquals(
            AcademyNotificationHelper.CHANNEL_SUBSCRIPTIONS,
            AcademyNotificationHelper.channelForType(AcademyNotificationHelper.TYPE_SUBSCRIPTION_STATUS)
        )
        assertEquals(
            AcademyNotificationHelper.CHANNEL_MOCK_TESTS,
            AcademyNotificationHelper.channelForType(AcademyNotificationHelper.TYPE_MOCK_TEST)
        )
        assertEquals(
            "subscription",
            AcademyNotificationHelper.defaultRouteForType(AcademyNotificationHelper.TYPE_SUBSCRIPTION_STATUS)
        )
    }

    @Test
    fun fitnessLog_andRecruitmentReadiness_evaluateRunningAndLongJump() {
        val legacyRun = FitnessLog(activityType = "running", distanceMeters = 5000L, durationSeconds = 1480L)
        assertEquals(500_000L, legacyRun.effectiveDistanceCm)
        assertEquals(5000.0, legacyRun.effectiveDistanceMetersDecimal, 0.001)

        val jumpCm = FitnessLog(activityType = "long_jump", distanceMeters = 4L, distanceCentimeters = 435L)
        assertEquals(435L, jumpCm.effectiveDistanceCm)
        assertEquals(4.35, jumpCm.effectiveDistanceMetersDecimal, 0.001)

        val psiMale = SeedCatalog.defaultPhysicalStandards.first { it.examType == "PSI" && it.gender == "Male" }
        val qualifiedRun = evaluateRunningReadiness(listOf(legacyRun), psiMale)
        assertTrue(qualifiedRun.isQualified)
        assertEquals(1f, qualifiedRun.progress, 0.001f)

        val slowRun = FitnessLog(activityType = "running", distanceMeters = 5000L, durationSeconds = 1650L)
        val pendingRun = evaluateRunningReadiness(listOf(slowRun), psiMale)
        assertFalse(pendingRun.isQualified)
        assertTrue(pendingRun.progress in 0.8f..0.95f)

        val shortJump = FitnessLog(activityType = "long_jump", distanceMeters = 3L, distanceCentimeters = 385L)
        val pendingJump = evaluateLongJumpReadiness(listOf(shortJump), psiMale)
        assertFalse(pendingJump.isQualified)
        assertTrue(pendingJump.progress in 0.85f..0.95f)

        val qualifiedJump = evaluateLongJumpReadiness(listOf(shortJump, jumpCm), psiMale)
        assertTrue(qualifiedJump.isQualified)
        assertEquals(1f, qualifiedJump.progress, 0.001f)
    }

    @Test
    fun mockTestTimer_formatsTimeAndResolvesUrgencyStates() {
        assertEquals("00:00", formatExamTimer(-5L))
        assertEquals("00:00", formatExamTimer(0L))
        assertEquals("00:59", formatExamTimer(59L))
        assertEquals("19:45", formatExamTimer(1185L))
        assertEquals("01:30:05", formatExamTimer(5405L))

        assertEquals(1.0f, computeTimeProgress(1200L, 1200L), 0.001f)
        assertEquals(0.5f, computeTimeProgress(600L, 1200L), 0.001f)
        assertEquals(0.0f, computeTimeProgress(0L, 1200L), 0.001f)

        assertEquals(TimerUrgency.NORMAL, resolveTimerUrgency(900L, 1200L))
        assertEquals(TimerUrgency.WARNING, resolveTimerUrgency(240L, 1200L))
        assertEquals(TimerUrgency.WARNING, resolveTimerUrgency(120L, 1200L))
        assertEquals(TimerUrgency.CRITICAL, resolveTimerUrgency(60L, 1200L))
        assertEquals(TimerUrgency.CRITICAL, resolveTimerUrgency(1L, 1200L))
        assertEquals(TimerUrgency.EXPIRED, resolveTimerUrgency(0L, 1200L))
    }

    @Test
    fun toppersLeaderboard_aggregatesCumulativeScoresAndBreaksTies() {
        val entries = listOf(
            LeaderboardEntry(id = "e1", userId = "u_aarav", username = "aarav", district = "Gandhinagar", examType = "PSI", score = 18.0, accuracyPercent = 90.0, timeConsumedSec = 500L),
            LeaderboardEntry(id = "e2", userId = "u_aarav", username = "aarav", district = "Gandhinagar", examType = "PSI", score = 17.5, accuracyPercent = 86.0, timeConsumedSec = 520L),
            LeaderboardEntry(id = "e3", userId = "u_priya", username = "priya (You)", district = "Surat", examType = "PSI", score = 19.0, accuracyPercent = 95.0, timeConsumedSec = 450L),
            LeaderboardEntry(id = "e4", userId = "u_priya", username = "priya (You)", district = "Surat", examType = "LRD", score = 19.5, accuracyPercent = 97.0, timeConsumedSec = 430L),
            LeaderboardEntry(id = "e5", userId = "u_raj", username = "raj", district = "Vadodara", examType = "LRD", score = 19.5, accuracyPercent = 92.0, timeConsumedSec = 490L)
        )

        val allStandings = aggregateToppersStandings(entries, examFilter = "ALL")
        assertEquals(3, allStandings.size)
        assertEquals("u_priya", allStandings[0].userId)
        assertEquals("priya", allStandings[0].username)
        assertEquals(38.5, allStandings[0].cumulativeScore, 0.001)
        assertEquals(2, allStandings[0].testsCompleted)
        assertEquals(19.5, allStandings[0].bestScore, 0.001)
        assertEquals(96.0, allStandings[0].avgAccuracyPercent, 0.001)

        assertEquals("u_aarav", allStandings[1].userId)
        assertEquals(35.5, allStandings[1].cumulativeScore, 0.001)

        val lrdOnly = aggregateToppersStandings(entries, examFilter = "LRD")
        assertEquals(2, lrdOnly.size)
        // Both Priya and Raj scored 19.5 in LRD; Priya wins tie-break on higher accuracy (97% > 92%)
        assertEquals("u_priya", lrdOnly[0].userId)
        assertEquals("u_raj", lrdOnly[1].userId)

        assertEquals("38", formatPointsLabel(38.0))
        assertEquals("38.5", formatPointsLabel(38.5))
        assertEquals("38.75", formatPointsLabel(38.75))
    }

    @Test
    fun userAccessAndBlocking_evaluatesPaidAndTempBlockStates() {
        val nowMs = 1_750_000_000_000L
        val activeFree = UserProfile(subscriptionTier = "free", manualPaidAccess = false, accountStatus = "active")
        assertFalse(activeFree.isPaidSubscriber())
        assertFalse(activeFree.isCurrentlyBlocked(nowMs))

        val manualPaid = activeFree.copy(manualPaidAccess = true)
        assertTrue(manualPaid.isPaidSubscriber())

        val permBlocked = activeFree.copy(accountStatus = "blocked")
        assertTrue(permBlocked.isCurrentlyBlocked(nowMs))

        val futureTempBlocked = activeFree.copy(accountStatus = "temp_blocked", blockedUntilMs = nowMs + 60_000L)
        assertTrue(futureTempBlocked.isCurrentlyBlocked(nowMs))

        val expiredTempBlocked = activeFree.copy(accountStatus = "temp_blocked", blockedUntilMs = nowMs - 1_000L)
        assertFalse(expiredTempBlocked.isCurrentlyBlocked(nowMs))
    }

    @Test
    fun userGrowthStats_computesImprovingAndNeedsReviewTrends() {
        val emptyStats = UserGrowthStats.compute(emptyList(), emptyList())
        assertEquals(0, emptyStats.totalTests)
        assertEquals("No Tests Yet", emptyStats.growthTrendLabel)

        val improving = UserGrowthStats.compute(
            attempts = listOf(
                TestAttempt(id = "t1", obtainedMarks = 10.0, accuracyPercent = 60.0, createdAt = Timestamp(Date(1_000_000L))),
                TestAttempt(id = "t2", obtainedMarks = 16.0, accuracyPercent = 85.0, createdAt = Timestamp(Date(2_000_000L)))
            ),
            fitnessLogs = listOf(FitnessLog(id = "f1"))
        )
        assertEquals(2, improving.totalTests)
        assertEquals(13.0, improving.avgScore, 0.001)
        assertEquals(16.0, improving.bestScore, 0.001)
        assertEquals(1, improving.fitnessSessionsCount)
        assertTrue(improving.growthTrendLabel.contains("Improving"))

        val declining = UserGrowthStats.compute(
            attempts = listOf(
                TestAttempt(id = "t1", obtainedMarks = 18.0, accuracyPercent = 90.0, createdAt = Timestamp(Date(1_000_000L))),
                TestAttempt(id = "t2", obtainedMarks = 12.0, accuracyPercent = 65.0, createdAt = Timestamp(Date(2_000_000L)))
            ),
            fitnessLogs = emptyList()
        )
        assertTrue(declining.growthTrendLabel.contains("Needs Review"))
    }

    @Test
    fun subscriptionPackCatalog_andMediaHttpsSanitization_behaveSafely() {
        val customPack = FirestoreSubscriptionPack(
            id = "topic_pack",
            nameEn = "Topic Booster",
            priceInr = 99,
            featureKeys = listOf(AppFeatureCatalog.FEATURE_TOPIC_DRILLS, AppFeatureCatalog.FEATURE_SOLUTION_MEDIA),
            active = true
        )
        val subscriberFeatures = AppFeatureCatalog.resolveActiveFeatures(
            profile = UserProfile(subscriptionTier = "topic_pack"),
            packs = listOf(customPack),
            isAdmin = false
        )
        assertEquals(
            setOf(AppFeatureCatalog.FEATURE_TOPIC_DRILLS, AppFeatureCatalog.FEATURE_SOLUTION_MEDIA),
            subscriberFeatures
        )

        val manuallyAssignedCustomPack = AppFeatureCatalog.resolveActiveFeatures(
            profile = UserProfile(subscriptionTier = "topic_pack", manualPaidAccess = true),
            packs = listOf(customPack),
            isAdmin = false
        )
        assertEquals(
            setOf(AppFeatureCatalog.FEATURE_TOPIC_DRILLS, AppFeatureCatalog.FEATURE_SOLUTION_MEDIA),
            manuallyAssignedCustomPack
        )

        val vipWithoutCustomPack = AppFeatureCatalog.resolveActiveFeatures(
            profile = UserProfile(subscriptionTier = "free", manualPaidAccess = true),
            packs = listOf(customPack),
            isAdmin = false
        )
        assertEquals(AppFeatureCatalog.allFeatureKeys, vipWithoutCustomPack)

        val freeFeatures = AppFeatureCatalog.resolveActiveFeatures(
            profile = UserProfile(subscriptionTier = "free"),
            packs = listOf(customPack),
            isAdmin = false
        )
        assertTrue(freeFeatures.isEmpty())

        val adminFeatures = AppFeatureCatalog.resolveActiveFeatures(
            profile = UserProfile(subscriptionTier = "free"),
            packs = listOf(customPack),
            isAdmin = true
        )
        assertEquals(AppFeatureCatalog.allFeatureKeys, adminFeatures)

        assertEquals("https://ojas.gujarat.gov.in/guide.pdf", MediaAttachmentUtils.sanitizeHttpsUrl("  HTTPS://ojas.gujarat.gov.in/guide.pdf "))
        assertEquals("", MediaAttachmentUtils.sanitizeHttpsUrl("http://insecure.example.com"))
        assertEquals("", MediaAttachmentUtils.sanitizeHttpsUrl("javascript:alert(1)"))
        assertEquals("", MediaAttachmentUtils.sanitizeHttpsUrl("https://bad url with spaces.com"))
    }
}
