package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.model.SubscriptionPlan
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject

private const val PAYMENT_SERVICE_TAG = "PaymentService"

/**
 * Validated Razorpay payment success token produced by the SDK callback and sent
 * over authenticated HTTPS to the backend for HMAC-SHA256 verification.
 */
data class PaymentSuccessToken(
    val orderId: String,
    val paymentId: String,
    val signature: String
)

/**
 * Pure validator for Razorpay checkout callback fields.
 * Rejects missing fields, malformed IDs/signatures, and mismatched order IDs
 * before any token leaves the device or hits the verification backend.
 */
object RazorpayTokenValidator {
    private val SAFE_RAZORPAY_ID_REGEX = Regex("^[a-zA-Z0-9_-]{4,64}$")
    private val HEX_64_SIGNATURE_REGEX = Regex("^[0-9a-fA-F]{64}$")

    fun validateSuccessToken(
        orderId: String?,
        paymentId: String?,
        signature: String?,
        expectedOrderId: String? = null
    ): Result<PaymentSuccessToken> {
        val cleanOrderId = orderId.orEmpty().trim()
        val cleanPaymentId = paymentId.orEmpty().trim()
        val cleanSignature = signature.orEmpty().trim()
        val cleanExpectedOrderId = expectedOrderId?.trim()?.takeIf { it.isNotBlank() }

        if (!SAFE_RAZORPAY_ID_REGEX.matches(cleanOrderId)) {
            return Result.failure(
                IllegalArgumentException("Invalid or missing Razorpay order ID in payment callback.")
            )
        }
        if (cleanExpectedOrderId != null && cleanOrderId != cleanExpectedOrderId) {
            return Result.failure(
                SecurityException("Payment callback order ID does not match active checkout session.")
            )
        }
        if (!SAFE_RAZORPAY_ID_REGEX.matches(cleanPaymentId)) {
            return Result.failure(
                IllegalArgumentException("Invalid or missing Razorpay payment ID in payment callback.")
            )
        }
        if (!HEX_64_SIGNATURE_REGEX.matches(cleanSignature)) {
            return Result.failure(
                SecurityException("Invalid Razorpay verification signature format.")
            )
        }

        return Result.success(
            PaymentSuccessToken(
                orderId = cleanOrderId,
                paymentId = cleanPaymentId,
                signature = cleanSignature.lowercase()
            )
        )
    }

    fun sanitizeErrorDescription(rawDescription: String?, code: Int): String {
        val trimmed = rawDescription.orEmpty().trim()
        if (trimmed.isBlank()) {
            return "Payment cancelled or failed (code $code)."
        }
        return trimmed.take(200)
    }
}

/**
 * Secure Razorpay Android SDK callback handler.
 *
 * Implements [PaymentResultWithDataListener], validates incoming payment tokens and
 * binds the callback `orderId` to the active server-issued order ID before emitting
 * or forwarding the success token to the verification backend.
 */
class SecurePaymentCallbackHandler(
    private val paymentService: PaymentService? = null,
    private val verificationScope: CoroutineScope? = null,
    private val onVerificationResult: ((Result<VerifiedRazorpayResult>) -> Unit)? = null
) : PaymentResultWithDataListener {

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val rawOrderId = paymentData?.orderId
        val rawPaymentId = paymentData?.paymentId?.takeIf { it.isNotBlank() } ?: razorpayPaymentId
        val rawSignature = paymentData?.signature
        val expectedOrderId = PaymentCallbackBridge.consumePendingOrderId()

        val tokenResult = RazorpayTokenValidator.validateSuccessToken(
            orderId = rawOrderId,
            paymentId = rawPaymentId,
            signature = rawSignature,
            expectedOrderId = expectedOrderId
        )

        tokenResult.onFailure { err ->
            Log.w(PAYMENT_SERVICE_TAG, "Rejected Razorpay success callback: ${err.message}")
            PaymentCallbackBridge.emitFailure(
                code = -1,
                description = err.message ?: "Unable to validate Razorpay payment callback.",
                orderId = expectedOrderId ?: rawOrderId
            )
            onVerificationResult?.invoke(Result.failure(err))
        }.onSuccess { token ->
            PaymentCallbackBridge.emitSuccess(
                paymentId = token.paymentId,
                orderId = token.orderId,
                signature = token.signature
            )
            if (paymentService != null && verificationScope != null) {
                verificationScope.launch {
                    val backendResult = paymentService.verifyPaymentSuccessToken(token)
                    onVerificationResult?.invoke(backendResult)
                }
            }
        }
    }

    override fun onPaymentError(code: Int, description: String?, paymentData: PaymentData?) {
        val orderId = paymentData?.orderId?.trim()?.takeIf { it.isNotBlank() }
            ?: PaymentCallbackBridge.consumePendingOrderId()
        if (!orderId.isNullOrBlank()) {
            PaymentCallbackBridge.clearPendingOrderId()
        }
        val safeDescription = RazorpayTokenValidator.sanitizeErrorDescription(description, code)
        Log.w(PAYMENT_SERVICE_TAG, "Razorpay checkout did not complete (code=$code).")
        PaymentCallbackBridge.emitFailure(
            code = code,
            description = safeDescription,
            orderId = orderId
        )
    }
}

/**
 * Coordinates Razorpay Android SDK checkout requests and server-side token verification.
 *
 * Security boundaries:
 * 1. Canonical pricing (`amountPaise`, `currency`, `order_id`) is created exclusively on the server.
 * 2. Only the publishable `RAZORPAY_KEY_ID` (`rzp_*`) is ever supplied to the Android SDK.
 * 3. Payment success tokens (`orderId`, `paymentId`, `signature`) are validated locally and then
 *    verified over authenticated HTTPS (`Authorization: Bearer <Firebase ID Token>`) before
 *    activating any entitlement.
 */
class PaymentService(
    private val paymentRepository: PaymentRepository = PaymentRepository()
) {
    fun isConfigured(): Boolean = paymentRepository.isGatewayConfigured()

    fun isBackendConfigured(): Boolean = paymentRepository.isBackendConfigured()

    /**
     * Requests a canonical server-signed Razorpay order and opens the Razorpay Android SDK sheet.
     */
    suspend fun initiateCheckout(
        activity: Activity,
        plan: SubscriptionPlan,
        userEmail: String = "",
        userPhone: String = "",
        userName: String = ""
    ): Result<CreatedRazorpayOrder> {
        if (plan.priceInr <= 0) {
            return Result.failure(IllegalArgumentException("Free plans do not require payment checkout."))
        }
        if (!isConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Razorpay gateway is not configured. Set RAZORPAY_KEY_ID and HTTPS PAYMENT_BACKEND_URL in Settings -> Secrets."
                )
            )
        }

        val serverOrderResult = paymentRepository.createServerOrder(plan)
        val order = serverOrderResult.getOrElse { err ->
            return Result.failure(err)
        }

        if (order.orderId.isBlank() || order.amountPaise <= 0L || !order.keyId.startsWith("rzp_")) {
            return Result.failure(
                IllegalStateException("Received incomplete payment order configuration from server.")
            )
        }

        PaymentCallbackBridge.setPendingOrderId(order.orderId)
        val launchResult = launchCheckoutSheet(
            activity = activity,
            order = order,
            userEmail = userEmail,
            userPhone = userPhone,
            userName = userName
        )
        if (launchResult.isFailure) {
            PaymentCallbackBridge.clearPendingOrderId()
            return Result.failure(
                launchResult.exceptionOrNull()
                    ?: IllegalStateException("Unable to open Razorpay payment sheet.")
            )
        }
        return Result.success(order)
    }

    /**
     * Opens the Razorpay Android SDK checkout sheet for a server-created [CreatedRazorpayOrder].
     */
    fun launchCheckoutSheet(
        activity: Activity,
        order: CreatedRazorpayOrder,
        userEmail: String = "",
        userPhone: String = "",
        userName: String = ""
    ): Result<Unit> {
        return try {
            val checkout = Checkout()
            checkout.setKeyID(order.keyId)

            val options = JSONObject().apply {
                put("name", "Gujarat Police Academy")
                put("description", "${order.plan.nameEn} (${order.plan.durationLabel})")
                put("order_id", order.orderId)
                put("currency", order.currency)
                put("amount", order.amountPaise)
                put("send_sms_hash", false)
                put("theme", JSONObject().apply {
                    put("color", "#FF7A00")
                })
                put("retry", JSONObject().apply {
                    put("enabled", true)
                    put("max_count", 2)
                })
                put("prefill", JSONObject().apply {
                    if (userEmail.isNotBlank()) put("email", userEmail.trim().take(120))
                    if (userPhone.isNotBlank()) put("contact", userPhone.trim().take(20))
                    if (userName.isNotBlank()) put("name", userName.trim().take(80))
                })
                put("notes", JSONObject().apply {
                    put("planId", order.plan.id)
                })
            }

            checkout.open(activity, options)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(PAYMENT_SERVICE_TAG, "Failed to open Razorpay SDK checkout sheet", e)
            Result.failure(e)
        }
    }

    /**
     * Validates a raw payment success callback payload and forwards the token to the backend
     * verification endpoint (`/verifyRazorpayPayment`).
     */
    suspend fun verifyPaymentSuccess(
        orderId: String,
        paymentId: String,
        signature: String,
        expectedOrderId: String? = null
    ): Result<VerifiedRazorpayResult> {
        val token = RazorpayTokenValidator.validateSuccessToken(
            orderId = orderId,
            paymentId = paymentId,
            signature = signature,
            expectedOrderId = expectedOrderId
        ).getOrElse { err ->
            return Result.failure(err)
        }
        return verifyPaymentSuccessToken(token)
    }

    /**
     * Sends a validated [PaymentSuccessToken] to the backend server with the user's
     * Firebase ID token for cryptographic HMAC-SHA256 verification and subscription activation.
     */
    suspend fun verifyPaymentSuccessToken(token: PaymentSuccessToken): Result<VerifiedRazorpayResult> {
        return paymentRepository.verifyPaymentWithServer(
            orderId = token.orderId,
            paymentId = token.paymentId,
            signature = token.signature
        )
    }

    companion object {
        fun preload(context: Context) {
            if (!com.example.BuildConfig.RAZORPAY_KEY_ID.trim().startsWith("rzp_")) {
                return
            }
            runCatching {
                Checkout.preload(context.applicationContext)
            }.onFailure { err ->
                Log.w(PAYMENT_SERVICE_TAG, "Razorpay SDK preload skipped: ${err.localizedMessage}")
            }
        }

        fun createCallbackHandler(
            paymentService: PaymentService? = null,
            verificationScope: CoroutineScope? = null,
            onVerificationResult: ((Result<VerifiedRazorpayResult>) -> Unit)? = null
        ): SecurePaymentCallbackHandler {
            return SecurePaymentCallbackHandler(
                paymentService = paymentService,
                verificationScope = verificationScope,
                onVerificationResult = onVerificationResult
            )
        }
    }
}
