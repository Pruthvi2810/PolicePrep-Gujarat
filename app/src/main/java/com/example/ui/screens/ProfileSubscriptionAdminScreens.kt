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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.PlayBillingCatalogState
import com.example.data.SeedCatalog
import com.example.model.PaymentOrder
import com.example.model.SubscriptionPlan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.KhakiGold
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaffronPrimary
import com.example.viewmodel.CheckoutUiState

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
    plans: List<SubscriptionPlan> = SeedCatalog.subscriptionPlans,
    isAuthenticated: Boolean,
    isGatewayConfigured: Boolean,
    isBackendConfigured: Boolean,
    playCatalogState: PlayBillingCatalogState,
    checkoutState: CheckoutUiState,
    paymentOrders: List<PaymentOrder>,
    onStartPlayCheckout: (SubscriptionPlan) -> Unit,
    onStartRazorpayCheckout: (SubscriptionPlan) -> Unit,
    onRestorePlayPurchases: () -> Unit,
    onSignInRequired: () -> Unit,
    onDismissCheckoutState: () -> Unit
) {
    val isCheckoutBusy = checkoutState is CheckoutUiState.CreatingOrder ||
        checkoutState is CheckoutUiState.VerifyingPayment
    val isPlayReady = playCatalogState.isServiceConnected &&
        playCatalogState.productsById.isNotEmpty() &&
        isBackendConfigured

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
                        isPlayReady -> EmeraldSuccess.copy(alpha = 0.10f)
                        else -> KhakiGold.copy(alpha = 0.14f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_gateway_status_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = when {
                            !isAuthenticated -> Icons.Default.Person
                            isPlayReady -> Icons.Default.VerifiedUser
                            else -> Icons.Default.Payment
                        },
                        contentDescription = "Payment gateway status",
                        tint = when {
                            !isAuthenticated -> SaffronPrimary
                            isPlayReady -> EmeraldSuccess
                            else -> KhakiGold
                        },
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !isAuthenticated -> "Google Sign-In Required for Subscriptions"
                                isPlayReady -> "Google Play Billing & Server Verification Ready"
                                !isBackendConfigured -> "Play Billing + Backend Setup Needed"
                                else -> "Google Play Console Setup Pending"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                !isAuthenticated ->
                                    "Sign in with Google so your verified Pro subscription syncs securely across devices."
                                else -> buildString {
                                    append("Play Billing: ")
                                    append(playCatalogState.statusMessage)
                                    append("\nServer Verification: ")
                                    append(
                                        if (isBackendConfigured) {
                                            "Connected (Cloud Functions active)."
                                        } else {
                                            "Deploy functions/ (verifyPlaySubscription) and set HTTPS PAYMENT_BACKEND_URL in Secrets."
                                        }
                                    )
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (!isAuthenticated) {
                            OutlinedButton(
                                onClick = onSignInRequired,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("subscription_sign_in_button")
                            ) {
                                Text("Sign In with Google")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRestorePlayPurchases,
                                enabled = !isCheckoutBusy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("restore_play_purchases_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Restore Play purchases",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore Play Purchases")
                            }
                        }
                    }
                }
            }
        }

        items(plans, key = { it.id }) { plan ->
            val isCurrent = currentTier == plan.id
            val displayPrice = if (plan.priceInr == 0) {
                "₹0"
            } else {
                playCatalogState.formattedPricesByPlanId[plan.id] ?: "₹${plan.priceInr}"
            }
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (language == AppLanguage.GU) plan.nameGu else plan.nameEn,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        plan.badge?.let { badge ->
                            Surface(color = SaffronPrimary.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = displayPrice,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("/ ${plan.durationLabel}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (plan.playProductId.isNotBlank()) {
                        Text(
                            text = "Play Store ID: ${plan.playProductId}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                    onStartPlayCheckout(plan)
                                }
                            }
                        },
                        enabled = !isCurrent && plan.priceInr > 0 && !isCheckoutBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("select_plan_${plan.id}_button")
                    ) {
                        Text(
                            when {
                                isCurrent -> "Current Plan"
                                plan.priceInr == 0 -> "Included Free"
                                !isAuthenticated -> "Sign In to Subscribe"
                                else -> "Subscribe via Google Play ($displayPrice)"
                            }
                        )
                    }

                    if (isGatewayConfigured && isAuthenticated && !isCurrent && plan.priceInr > 0) {
                        OutlinedButton(
                            onClick = { onStartRazorpayCheckout(plan) },
                            enabled = !isCheckoutBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("razorpay_plan_${plan.id}_button")
                        ) {
                            Text("Pay ₹${plan.priceInr} with Razorpay (Direct Build)")
                        }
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
                            "No Google Play or Razorpay receipts recorded yet."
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
                val providerLabel = if (order.provider == "google_play") "GOOGLE PLAY" else "RAZORPAY"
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
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    color = SaffronPrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = providerLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SaffronPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = order.status.replace("_", " ").uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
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
                                text = if (order.provider == "google_play") {
                                    "Play Order ID: ${order.razorpayOrderId}"
                                } else {
                                    "Order ID: ${order.razorpayOrderId}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (order.razorpayPaymentId.isNotBlank()) {
                            Text(
                                text = if (order.provider == "google_play") {
                                    "Verification Ref: ${order.razorpayPaymentId}"
                                } else {
                                    "Payment ID: ${order.razorpayPaymentId}"
                                },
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
                title = { Text("Preparing Checkout") },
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
                title = { Text("Verifying Purchase") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Verifying purchase with backend server before activating Pro...")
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
                        "${state.planTitle} is now active on your Cadet profile.\n\nReference ID: ${state.paymentId}"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onDismissCheckoutState,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("checkout_success_done_button")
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("checkout_error_close_button")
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
                title = {
                    Text(
                        if (state.isPlayStoreFlow) {
                            "Backend Verification Setup Needed"
                        } else {
                            "Razorpay Configuration Needed"
                        }
                    )
                },
                text = {
                    Text(
                        if (state.isPlayStoreFlow) {
                            "Selected: ${state.plan.nameEn} (${state.plan.playProductId}).\n\n" +
                                "To verify Google Play purchases securely on your server, deploy the Cloud Functions in functions/ (including verifyPlaySubscription) and set your HTTPS PAYMENT_BACKEND_URL in Settings -> Secrets."
                        } else {
                            "Selected: ${state.plan.nameEn} (₹${state.plan.priceInr}).\n\n" +
                                "Razorpay setup is not completed yet. Configure RAZORPAY_KEY_ID and HTTPS PAYMENT_BACKEND_URL in Settings -> Secrets and deploy your payment backend functions."
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onDismissCheckoutState,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("checkout_config_ok_button")
                    ) {
                        Text("Understood")
                    }
                }
            )
        }

        is CheckoutUiState.PlaySetupRequired -> {
            AlertDialog(
                onDismissRequest = onDismissCheckoutState,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Payment,
                        contentDescription = null,
                        tint = SaffronPrimary
                    )
                },
                title = { Text("Play Console Product Setup Required") },
                text = {
                    Text(
                        "Plan: ${state.plan.nameEn}\n" +
                            "Product ID: ${state.plan.playProductId}\n\n" +
                            "${state.detail}\n\n" +
                            "Play Store Launch Checklist:\n" +
                            "1. Upload a signed .aab to Play Console Internal Testing.\n" +
                            "2. Create active subscriptions with IDs: gpa_pro_monthly, gpa_pro_quarterly, gpa_pro_yearly.\n" +
                            "3. Grant Play Android Publisher API access to your Firebase service account and deploy verifyPlaySubscription in functions/."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onDismissCheckoutState,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("checkout_play_setup_ok_button")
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

