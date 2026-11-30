package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.model.SubscriptionPlan
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.MessageDigest
import kotlin.coroutines.resume

private const val PLAY_BILLING_TAG = "PlayBillingManager"

data class PlayBillingCatalogState(
    val isServiceConnected: Boolean = false,
    val isLoadingProducts: Boolean = false,
    val productsById: Map<String, ProductDetails> = emptyMap(),
    val formattedPricesByPlanId: Map<String, String> = emptyMap(),
    val statusMessage: String = "Connecting to Google Play Billing..."
)

sealed interface PlayPurchaseEvent {
    data class Purchased(val purchase: Purchase, val userInitiatedRestore: Boolean = false) : PlayPurchaseEvent
    data class Pending(val purchase: Purchase) : PlayPurchaseEvent
    data object Cancelled : PlayPurchaseEvent
    data class NoActivePurchases(val userInitiated: Boolean) : PlayPurchaseEvent
    data class Error(val code: Int, val message: String) : PlayPurchaseEvent
}

class PlayProductUnavailableException(
    val plan: SubscriptionPlan,
    message: String
) : IllegalStateException(message)

class PlayBillingManager(
    context: Context
) {
    private val appContext = context.applicationContext

    private val _catalogState = MutableStateFlow(PlayBillingCatalogState())
    val catalogState: StateFlow<PlayBillingCatalogState> = _catalogState.asStateFlow()

    private val _purchaseEvents = MutableSharedFlow<PlayPurchaseEvent>(extraBufferCapacity = 8)
    val purchaseEvents: SharedFlow<PlayPurchaseEvent> = _purchaseEvents.asSharedFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (purchases.isNullOrEmpty()) {
                    _purchaseEvents.tryEmit(PlayPurchaseEvent.NoActivePurchases(userInitiated = false))
                } else {
                    dispatchPurchases(purchases, userInitiatedRestore = false)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _purchaseEvents.tryEmit(PlayPurchaseEvent.Cancelled)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                queryActivePurchases(userInitiated = true)
            }
            else -> {
                val msg = billingResult.debugMessage.ifBlank {
                    "Google Play Billing returned error code ${billingResult.responseCode}."
                }
                Log.w(PLAY_BILLING_TAG, "Purchase update error (${billingResult.responseCode}): $msg")
                _purchaseEvents.tryEmit(PlayPurchaseEvent.Error(billingResult.responseCode, msg))
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun connectAndLoadProducts() {
        if (billingClient.isReady) {
            querySubscriptionProducts()
            queryActivePurchases(userInitiated = false)
            return
        }
        _catalogState.value = _catalogState.value.copy(
            isLoadingProducts = true,
            statusMessage = "Connecting to Google Play Billing..."
        )
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _catalogState.value = _catalogState.value.copy(
                            isServiceConnected = true,
                            statusMessage = "Google Play Billing connected."
                        )
                        querySubscriptionProducts()
                        queryActivePurchases(userInitiated = false)
                    } else {
                        val reason = billingResult.debugMessage.ifBlank {
                            "Google Play Store billing unavailable on this device (code ${billingResult.responseCode})."
                        }
                        Log.w(PLAY_BILLING_TAG, "Billing setup failed: $reason")
                        _catalogState.value = _catalogState.value.copy(
                            isServiceConnected = false,
                            isLoadingProducts = false,
                            statusMessage = reason
                        )
                    }
                }

                override fun onBillingServiceDisconnected() {
                    Log.w(PLAY_BILLING_TAG, "Play Billing service disconnected; auto-reconnection enabled.")
                    _catalogState.value = _catalogState.value.copy(
                        isServiceConnected = false,
                        isLoadingProducts = false,
                        statusMessage = "Play Billing service temporarily disconnected."
                    )
                }
            })
        } catch (e: Exception) {
            Log.e(PLAY_BILLING_TAG, "Failed to start Play Billing connection", e)
            _catalogState.value = _catalogState.value.copy(
                isServiceConnected = false,
                isLoadingProducts = false,
                statusMessage = e.localizedMessage ?: "Play Billing unavailable."
            )
        }
    }

    private fun querySubscriptionProducts() {
        val paidPlans = SeedCatalog.subscriptionPlans.filter { it.playProductId.isNotBlank() }
        if (paidPlans.isEmpty()) return

        val productList = paidPlans.map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.playProductId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        _catalogState.value = _catalogState.value.copy(isLoadingProducts = true)
        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val details = queryResult.productDetailsList
                val byId = details.associateBy { it.productId }
                val pricesByPlan = buildMap {
                    paidPlans.forEach { plan ->
                        val pd = byId[plan.playProductId]
                        val formatted = pd?.subscriptionOfferDetails
                            ?.firstOrNull()
                            ?.pricingPhases
                            ?.pricingPhaseList
                            ?.firstOrNull()
                            ?.formattedPrice
                        if (!formatted.isNullOrBlank()) {
                            put(plan.id, formatted)
                        }
                    }
                }
                val msg = if (byId.isEmpty()) {
                    "Play Billing connected. Publish subscription IDs (gpa_pro_monthly, gpa_pro_quarterly, gpa_pro_yearly) in Play Console to enable live checkout."
                } else {
                    "Google Play subscriptions ready (${byId.size}/${paidPlans.size} active)."
                }
                _catalogState.value = _catalogState.value.copy(
                    isServiceConnected = true,
                    isLoadingProducts = false,
                    productsById = byId,
                    formattedPricesByPlanId = pricesByPlan,
                    statusMessage = msg
                )
            } else {
                val msg = billingResult.debugMessage.ifBlank {
                    "Failed to query Play Store products (code ${billingResult.responseCode})."
                }
                Log.w(PLAY_BILLING_TAG, msg)
                _catalogState.value = _catalogState.value.copy(
                    isLoadingProducts = false,
                    statusMessage = msg
                )
            }
        }
    }

    fun queryActivePurchases(userInitiated: Boolean = false) {
        if (!billingClient.isReady) {
            if (userInitiated) {
                connectAndLoadProducts()
            }
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                if (purchases.isEmpty()) {
                    if (userInitiated) {
                        _purchaseEvents.tryEmit(PlayPurchaseEvent.NoActivePurchases(userInitiated = true))
                    }
                } else {
                    dispatchPurchases(purchases, userInitiatedRestore = userInitiated)
                }
            } else if (userInitiated) {
                _purchaseEvents.tryEmit(
                    PlayPurchaseEvent.Error(
                        billingResult.responseCode,
                        billingResult.debugMessage.ifBlank { "Unable to check active Play Store purchases." }
                    )
                )
            }
        }
    }

    private fun dispatchPurchases(purchases: List<Purchase>, userInitiatedRestore: Boolean) {
        var foundPurchased = false
        purchases.forEach { purchase ->
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    foundPurchased = true
                    _purchaseEvents.tryEmit(
                        PlayPurchaseEvent.Purchased(purchase, userInitiatedRestore = userInitiatedRestore)
                    )
                }
                Purchase.PurchaseState.PENDING -> {
                    _purchaseEvents.tryEmit(PlayPurchaseEvent.Pending(purchase))
                }
                else -> Unit
            }
        }
        if (userInitiatedRestore && !foundPurchased && purchases.none { it.purchaseState == Purchase.PurchaseState.PENDING }) {
            _purchaseEvents.tryEmit(PlayPurchaseEvent.NoActivePurchases(userInitiated = true))
        }
    }

    fun launchSubscriptionFlow(
        activity: Activity,
        plan: SubscriptionPlan,
        firebaseUid: String
    ): Result<Unit> {
        if (!billingClient.isReady) {
            connectAndLoadProducts()
            return Result.failure(
                IllegalStateException("Google Play Billing is still connecting. Please try again in a moment.")
            )
        }
        val productDetails = _catalogState.value.productsById[plan.playProductId]
            ?: return Result.failure(
                PlayProductUnavailableException(
                    plan = plan,
                    message = "Subscription product '${plan.playProductId}' is not active on Play Store yet. Install from Google Play Testing track after publishing products in Play Console."
                )
            )
        val offerToken = productDetails.subscriptionOfferDetails
            ?.firstOrNull()
            ?.offerToken
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(
                PlayProductUnavailableException(
                    plan = plan,
                    message = "No active base plan or offer found for '${plan.playProductId}' in Google Play Console."
                )
            )

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .setOfferToken(offerToken)
            .build()

        val flowParamsBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
        if (firebaseUid.isNotBlank()) {
            flowParamsBuilder.setObfuscatedAccountId(sha256Prefix(firebaseUid))
        }

        val result = billingClient.launchBillingFlow(activity, flowParamsBuilder.build())
        return if (result.responseCode == BillingClient.BillingResponseCode.OK) {
            Result.success(Unit)
        } else {
            Result.failure(
                IllegalStateException(
                    result.debugMessage.ifBlank {
                        "Unable to open Google Play Billing sheet (code ${result.responseCode})."
                    }
                )
            )
        }
    }

    suspend fun acknowledgePurchaseIfNeeded(purchase: Purchase): Result<Unit> {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            return Result.failure(IllegalStateException("Cannot acknowledge non-purchased transaction."))
        }
        if (purchase.isAcknowledged) {
            return Result.success(Unit)
        }
        if (!billingClient.isReady) {
            return Result.failure(IllegalStateException("Play Billing client is not connected."))
        }
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        return suspendCancellableCoroutine { cont ->
            billingClient.acknowledgePurchase(params) { billingResult ->
                if (!cont.isActive) return@acknowledgePurchase
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(Result.success(Unit))
                } else {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                billingResult.debugMessage.ifBlank {
                                    "Failed to acknowledge Play purchase (code ${billingResult.responseCode})."
                                }
                            )
                        )
                    )
                }
            }
        }
    }

    fun destroy() {
        runCatching { billingClient.endConnection() }
    }

    private fun sha256Prefix(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(64)
    }
}
