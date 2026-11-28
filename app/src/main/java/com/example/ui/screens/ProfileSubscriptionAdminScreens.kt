package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.localized
import com.example.data.SeedCatalog
import com.example.model.AcademyNotification
import com.example.model.AuditLog
import com.example.model.ModerationReport
import com.example.model.PaymentOrder
import com.example.model.SubscriptionPlan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.CheckoutUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MoreHubScreen(
    language: AppLanguage,
    isAdmin: Boolean,
    savedResourcesCount: Int = 0,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenSyllabus: () -> Unit,
    onOpenRecruitments: () -> Unit,
    onOpenForum: () -> Unit,
    onOpenSavedResources: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = localized(language, "Academy Hub & Controls", "એકેડેમી હબ અને સેટિંગ્સ"),
                style = MaterialTheme.typography.headlineSmall
            )
        }
        item {
            val subtitle = if (unreadNotificationsCount > 0) {
                "$unreadNotificationsCount unread admin announcements & exam alerts"
            } else {
                "Admin announcements, mock test alerts & academy notices"
            }
            HubMenuTile(
                Icons.Default.NotificationsActive,
                localized(language, "Academy Notifications", "એકેડેમી સૂચનાઓ"),
                subtitle,
                onOpenNotifications,
                modifier = Modifier.testTag("hub_notifications_tile")
            )
        }
        item {
            HubMenuTile(
                Icons.Default.QuestionAnswer,
                localized(language, "Community Forum", "કોમ્યુનિટી ફોરમ"),
                "Post questions & study tips with peer aspirants",
                onOpenForum,
                modifier = Modifier.testTag("hub_forum_tile")
            )
        }
        item {
            HubMenuTile(
                Icons.Default.Bookmarks,
                localized(language, "Saved Resources", "સાચવેલ સંસાધનો"),
                "$savedResourcesCount bookmarked study topics & mock test questions",
                onOpenSavedResources,
                modifier = Modifier.testTag("hub_saved_tile")
            )
        }
        item { HubMenuTile(Icons.Default.MenuBook, localized(language, "Syllabus & Study Material", "અભ્યાસક્રમ અને મટિરિયલ"), "PSI, LRD, Jail Sepoy weightage & progress", onOpenSyllabus) }
        item { HubMenuTile(Icons.Default.Campaign, localized(language, "Recruitment Notifications", "ભરતી જાહેરાતો"), "GPRB, GPSC, GSSSB updates & official portal links", onOpenRecruitments) }
        item { HubMenuTile(Icons.Default.Forum, localized(language, "Community Discussions", "વિદ્યાર્થી ચર્ચા"), "Room-based Q&A with username-only privacy", onOpenCommunity) }
        item {
            HubMenuTile(
                Icons.Default.EmojiEvents,
                localized(language, "Toppers Leaderboard", "ટોપર્સ લીડરબોર્ડ"),
                "Cumulative mock test rankings & district toppers",
                onOpenLeaderboard,
                modifier = Modifier.testTag("hub_toppers_leaderboard_tile")
            )
        }
        item { HubMenuTile(Icons.Default.Star, localized(language, "Subscription Plans", "સબસ્ક્રિપ્શન પ્લાન"), "Free Cadet vs Pro Plans (₹199 - ₹1,299)", onOpenSubscription) }
        item { HubMenuTile(Icons.Default.Person, localized(language, "Profile & Settings", "પ્રોફાઇલ અને સેટિંગ્સ"), "District, target exam, language & theme", onOpenProfile) }
        if (isAdmin) {
            item {
                HubMenuTile(
                    Icons.Default.AdminPanelSettings,
                    "Admin Control Console",
                    "Publish tests, notices, moderate reports & audit logs",
                    onOpenAdmin
                )
            }
        }
    }
}

@Composable
private fun HubMenuTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
fun SubscriptionPlansScreen(
    language: AppLanguage,
    currentTier: String,
    isAuthenticated: Boolean,
    isGatewayConfigured: Boolean,
    checkoutState: CheckoutUiState,
    paymentOrders: List<PaymentOrder>,
    onStartCheckout: (SubscriptionPlan) -> Unit,
    onSignInRequired: () -> Unit,
    onDismissCheckoutState: () -> Unit
) {
    val isCheckoutBusy = checkoutState is CheckoutUiState.CreatingOrder ||
        checkoutState is CheckoutUiState.VerifyingPayment

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = localized(language, "Academy Subscription Plans", "એકેડેમી સબસ્ક્રિપ્શન પ્લાન"),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Current Active Plan: ${currentTier.uppercase()}",
                style = MaterialTheme.typography.titleSmall,
                color = EmeraldSuccess
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        !isAuthenticated -> MaterialTheme.colorScheme.surfaceVariant
                        isGatewayConfigured -> EmeraldSuccess.copy(alpha = 0.10f)
                        else -> KhakiGold.copy(alpha = 0.14f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_gateway_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            !isAuthenticated -> Icons.Default.Person
                            isGatewayConfigured -> Icons.Default.VerifiedUser
                            else -> Icons.Default.Payment
                        },
                        contentDescription = "Payment gateway status",
                        tint = when {
                            !isAuthenticated -> SaffronPrimary
                            isGatewayConfigured -> EmeraldSuccess
                            else -> KhakiGold
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !isAuthenticated -> "Google Sign-In Required for Payments"
                                isGatewayConfigured -> "Razorpay Gateway Ready"
                                else -> "Payment Gateway Setup Required"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                !isAuthenticated -> "Sign in with Google so your verified subscription syncs safely across devices."
                                isGatewayConfigured -> "Server-verified UPI, Cards, NetBanking & Wallets via Razorpay."
                                else -> "Add RAZORPAY_KEY_ID and HTTPS PAYMENT_BACKEND_URL in AI Studio Secrets and deploy Cloud Functions to process payments."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isAuthenticated) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onSignInRequired,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("subscription_sign_in_button")
                            ) {
                                Text("Sign In with Google")
                            }
                        }
                    }
                }
            }
        }

        items(SeedCatalog.subscriptionPlans, key = { it.id }) { plan ->
            val isCurrent = currentTier == plan.id
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_card_${plan.id}")
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (language == AppLanguage.GU) plan.nameGu else plan.nameEn,
                            style = MaterialTheme.typography.titleLarge
                        )
                        plan.badge?.let { badge ->
                            Surface(color = SaffronPrimary.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (plan.priceInr == 0) "₹0" else "₹${plan.priceInr}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("/ ${plan.durationLabel}", style = MaterialTheme.typography.bodyMedium)
                    }
                    plan.features.forEach { feat ->
                        Text("✓ $feat", style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(
                        onClick = {
                            if (plan.priceInr > 0) {
                                if (!isAuthenticated) {
                                    onSignInRequired()
                                } else {
                                    onStartCheckout(plan)
                                }
                            }
                        },
                        enabled = !isCurrent && plan.priceInr > 0 && !isCheckoutBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("select_plan_${plan.id}_button")
                    ) {
                        Text(
                            when {
                                isCurrent -> "Current Plan"
                                plan.priceInr == 0 -> "Included Free"
                                !isAuthenticated -> "Sign In to Upgrade"
                                else -> "Pay ₹${plan.priceInr} with Razorpay"
                            }
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = SaffronPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localized(language, "Payment Orders & Receipts", "પેમેન્ટ ઓર્ડર અને રસીદો"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (paymentOrders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAuthenticated) {
                            "No Razorpay orders recorded yet."
                        } else {
                            "Sign in with Google to view your verified payment receipts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(paymentOrders, key = { it.id.ifBlank { it.razorpayOrderId } }) { order ->
                val statusColor = when (order.status) {
                    "verified" -> EmeraldSuccess
                    "failed" -> MaterialTheme.colorScheme.error
                    else -> SaffronPrimary
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_order_card_${order.razorpayOrderId.ifBlank { order.id }}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = order.planTitle.ifBlank { order.planId.uppercase() },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = statusColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = order.status.replace("_", " ").uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "₹${order.amountInr} ${order.currency}",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (order.razorpayOrderId.isNotBlank()) {
                            Text(
                                text = "Order ID: ${order.razorpayOrderId}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (order.razorpayPaymentId.isNotBlank()) {
                            Text(
                                text = "Payment ID: ${order.razorpayPaymentId}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    when (val state = checkoutState) {
        is CheckoutUiState.CreatingOrder -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Preparing Razorpay Checkout") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Creating verified server order for ${state.plan.nameEn} (₹${state.plan.priceInr})...")
                    }
                },
                confirmButton = {}
            )
        }

        CheckoutUiState.VerifyingPayment -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Verifying Payment") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Verifying Razorpay signature with server before activating Pro...")
                    }
                },
                confirmButton = {}
            )
        }

        is CheckoutUiState.Success -> {
            AlertDialog(
                onDismissRequest = onDismissCheckoutState,
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldSuccess
                    )
                },
                title = { Text("Subscription Activated") },
                text = {
                    Text(
                        "${state.planTitle} is now active on your Cadet profile.\n\nPayment ID: ${state.paymentId}"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onDismissCheckoutState,
                        modifier = Modifier.testTag("checkout_success_done_button")
                    ) {
                        Text("Done")
                    }
                }
            )
        }

        is CheckoutUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissCheckoutState,
                icon = {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = { Text("Payment Status") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(
                        onClick = onDismissCheckoutState,
                        modifier = Modifier.testTag("checkout_error_close_button")
                    ) {
                        Text("Close")
                    }
                }
            )
        }

        is CheckoutUiState.ConfigurationRequired -> {
            AlertDialog(
                onDismissRequest = onDismissCheckoutState,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Payment,
                        contentDescription = null,
                        tint = SaffronPrimary
                    )
                },
                title = { Text("Razorpay Configuration Needed") },
                text = {
                    Text(
                        "Selected: ${state.plan.nameEn} (₹${state.plan.priceInr}).\n\n" +
                            "Online payment gateway setup is not completed yet. Configure the publishable checkout key and HTTPS backend URL in Settings -> Secrets and deploy your payment backend functions to accept real payments."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onDismissCheckoutState,
                        modifier = Modifier.testTag("checkout_config_ok_button")
                    ) {
                        Text("Understood")
                    }
                }
            )
        }

        CheckoutUiState.Idle,
        is CheckoutUiState.AwaitingPayment -> Unit
    }
}

@Composable
fun AdminPanelScreen(
    reports: List<ModerationReport>,
    auditLogs: List<AuditLog>,
    sentNotifications: List<AcademyNotification> = emptyList(),
    isSendingNotification: Boolean = false,
    onLoadData: () -> Unit,
    onSeedDemoTest: () -> Unit,
    onPublishTest: (title: String, examType: String, category: String, subject: String, difficulty: String, durationMin: Long, totalMarks: Double, premium: Boolean) -> Unit,
    onPublishRecruitment: (title: String, dept: String, advtNo: String, examType: String, vacancies: String, lastDate: String, officialSource: Boolean) -> Unit,
    onResolveReport: (ModerationReport, Boolean) -> Unit,
    onSendCustomNotification: (title: String, body: String, category: String, targetRoute: String, targetAudience: String, priority: String) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteNotification: (String) -> Unit = {}
) {
    LaunchedEffect(Unit) { onLoadData() }

    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var notifCategory by remember { mutableStateOf("announcement") }
    var notifRoute by remember { mutableStateOf("dashboard") }
    var notifHighPriority by remember { mutableStateOf(false) }

    var testTitle by remember { mutableStateOf("") }
    var testSubject by remember { mutableStateOf("Indian Constitution") }
    var testExam by remember { mutableStateOf("PSI") }
    var testPremium by remember { mutableStateOf(false) }

    var recTitle by remember { mutableStateOf("") }
    var recDept by remember { mutableStateOf("Gujarat Police Recruitment Board") }
    var recAdvt by remember { mutableStateOf("GPRB/2026/02") }

    val notifCategories = listOf(
        "announcement" to "Announcement",
        "mock_test" to "Mock Test",
        "recruitment" to "Recruitment",
        "exam_result" to "Exam Result",
        "subscription" to "Plans"
    )
    val notifRoutes = listOf(
        "dashboard" to "Dashboard",
        "tests" to "Tests",
        "recruitments" to "Recruitments",
        "forum" to "Forum",
        "saved" to "Saved",
        "subscription" to "Pro Plans"
    )
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = KhakiGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Super Admin Control Console", style = MaterialTheme.typography.headlineSmall)
            }
        }

        // Custom Broadcast Notification to All Users
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_custom_notification_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = SaffronPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Broadcast Custom Notification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Sends in-app alert & push notification to all app users",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = EmeraldSuccess.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "ALL USERS",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notifTitle,
                        onValueChange = { if (it.length <= 120) notifTitle = it },
                        label = { Text("Notification Title (min 3 chars)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_notif_title_input")
                    )

                    OutlinedTextField(
                        value = notifBody,
                        onValueChange = { if (it.length <= 600) notifBody = it },
                        label = { Text("Message to All Cadets (min 5 chars)") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_notif_body_input")
                    )

                    Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifCategories) { (code, label) ->
                            FilterChip(
                                selected = notifCategory == code,
                                onClick = { notifCategory = code },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_notif_cat_$code")
                            )
                        }
                    }

                    Text("Open Screen on Tap", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifRoutes) { (code, label) ->
                            FilterChip(
                                selected = notifRoute == code,
                                onClick = { notifRoute = code },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_notif_route_$code")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Important / High Priority Alert", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Highlights with IMPORTANT badge & high-priority delivery",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notifHighPriority,
                            onCheckedChange = { notifHighPriority = it },
                            modifier = Modifier.testTag("admin_notif_priority_switch")
                        )
                    }

                    if (notifTitle.isNotBlank() || notifBody.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "PREVIEW • ${notifCategory.uppercase()}${if (notifHighPriority) " • IMPORTANT" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = notifTitle.ifBlank { "Notification Title" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = notifBody.ifBlank { "Notification message preview..." },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val canSendNotif = notifTitle.trim().length >= 3 && notifBody.trim().length >= 5 && !isSendingNotification
                    Button(
                        onClick = {
                            onSendCustomNotification(
                                notifTitle.trim(),
                                notifBody.trim(),
                                notifCategory,
                                notifRoute,
                                "all",
                                if (notifHighPriority) "high" else "normal"
                            )
                            notifTitle = ""
                            notifBody = ""
                            notifHighPriority = false
                        },
                        enabled = canSendNotif,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_send_notification_button")
                    ) {
                        if (isSendingNotification) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sending Broadcast...")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Notification to All Users")
                        }
                    }
                }
            }
        }

        // Publish Test
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish New Exam Test", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = testTitle, onValueChange = { testTitle = it }, label = { Text("Test Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = testSubject, onValueChange = { testSubject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("PSI", "LRD", "GPSC").forEach { ex ->
                            FilterChip(selected = testExam == ex, onClick = { testExam = ex }, label = { Text(ex) })
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text("Pro")
                        Switch(checked = testPremium, onCheckedChange = { testPremium = it })
                    }
                    Button(
                        onClick = {
                            if (testTitle.trim().length >= 3) {
                                onPublishTest(testTitle.trim(), testExam, "SUBJECT", testSubject.trim(), "Medium", 20L, 20.0, testPremium)
                                testTitle = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Test & Questions to Catalog") }
                    OutlinedButton(
                        onClick = onSeedDemoTest,
                        modifier = Modifier.fillMaxWidth().testTag("admin_seed_demo_test_button")
                    ) { Text("Seed 20-Q Demo Mock Test to Firestore") }
                }
            }
        }

        // Publish Recruitment
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish Recruitment Notification", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = recTitle, onValueChange = { recTitle = it }, label = { Text("Notification Title") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = recDept, onValueChange = { recDept = it }, label = { Text("Department") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = recAdvt, onValueChange = { recAdvt = it }, label = { Text("Advt No.") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (recTitle.trim().length >= 3) {
                                onPublishRecruitment(recTitle.trim(), recDept.trim(), recAdvt.trim(), "PSI", "TBA", "Check OJAS", false)
                                recTitle = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Publish Notice") }
                }
            }
        }

        // Sent Broadcast Notifications History
        if (sentNotifications.isNotEmpty()) {
            item {
                Text("Sent Broadcast Notifications (${sentNotifications.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(sentNotifications.take(15), key = { it.id }) { notif ->
                val timeStr = notif.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Just now"
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_sent_notif_${notif.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${notif.category.uppercase()} • ${notif.targetRoute} • $timeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronPrimary
                            )
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = notif.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        androidx.compose.material3.IconButton(
                            onClick = { onDeleteNotification(notif.id) },
                            modifier = Modifier.testTag("admin_delete_notif_${notif.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete broadcast notification",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Moderation Queue
        item {
            Text("Pending Moderation Reports (${reports.count { it.status == "pending" }})", style = MaterialTheme.typography.titleLarge)
        }
        items(reports.filter { it.status == "pending" }, key = { it.id }) { rep ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Room: ${rep.roomId} • Reason: ${rep.reason}", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onResolveReport(rep, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("Remove Msg") }
                        OutlinedButton(onClick = { onResolveReport(rep, false) }) { Text("Dismiss") }
                    }
                }
            }
        }

        // Immutable Audit Logs
        item {
            Text("Immutable Admin Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(auditLogs, key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${log.action} • ${log.targetId}", style = MaterialTheme.typography.labelLarge, fontFamily = MonoFontFamily)
                    Text("${log.actorEmail}: ${log.details}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
