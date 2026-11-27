package com.example

import com.example.core.LocalAccountProfile
import com.example.data.RazorpayCheckoutOutcome
import com.example.data.SeedCatalog
import com.example.model.AdminPrivilegeCheck
import com.example.model.PaymentOrder
import com.example.model.TargetExam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
    }
}
