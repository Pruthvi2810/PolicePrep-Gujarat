package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.model.SubscriptionPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val PAYMENT_TAG = "PaymentRepository"

data class CreatedRazorpayOrder(
    val orderId: String,
    val amountPaise: Long,
    val currency: String,
    val keyId: String,
    val plan: SubscriptionPlan
)

data class VerifiedRazorpayResult(
    val verified: Boolean,
    val planId: String,
    val orderId: String,
    val paymentId: String
)

data class VerifiedPlayResult(
    val verified: Boolean,
    val planId: String,
    val orderId: String
)

class PaymentRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    val razorpayKeyId: String
        get() = BuildConfig.RAZORPAY_KEY_ID.trim()

    val backendBaseUrl: String
        get() = BuildConfig.PAYMENT_BACKEND_URL.trim().trimEnd('/')

    fun isBackendConfigured(): Boolean =
        backendBaseUrl.startsWith("https://")

    fun isGatewayConfigured(): Boolean =
        razorpayKeyId.startsWith("rzp_") && isBackendConfigured()

    private suspend fun requireFirebaseIdToken(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google before upgrading.")
        return user.getIdToken(false).await().token
            ?: throw IllegalStateException("Unable to fetch Firebase authentication token.")
    }

    suspend fun createServerOrder(plan: SubscriptionPlan): Result<CreatedRazorpayOrder> {
        if (!isGatewayConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Payment gateway is not yet configured. Set RAZORPAY_KEY_ID and HTTPS PAYMENT_BACKEND_URL in AI Studio Secrets."
                )
            )
        }
        return try {
            val idToken = requireFirebaseIdToken()
            val bodyJson = JSONObject().apply {
                put("planId", plan.id)
            }
            val request = Request.Builder()
                .url("$backendBaseUrl/createRazorpayOrder")
                .addHeader("Authorization", "Bearer $idToken")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()

            val responseBody = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val serverErr = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        throw IllegalStateException(
                            serverErr?.takeIf { it.isNotBlank() }
                                ?: "Order server returned HTTP ${resp.code}"
                        )
                    }
                    raw
                }
            }

            val parsed = JSONObject(responseBody)
            val orderId = parsed.getString("orderId")
            val amountPaise = parsed.optLong("amountPaise", plan.priceInr.toLong() * 100L)
            val currency = parsed.optString("currency", "INR")
            val serverKeyId = parsed.optString("keyId").ifBlank { razorpayKeyId }

            Result.success(
                CreatedRazorpayOrder(
                    orderId = orderId,
                    amountPaise = amountPaise,
                    currency = currency,
                    keyId = serverKeyId,
                    plan = plan
                )
            )
        } catch (e: Exception) {
            Log.e(PAYMENT_TAG, "Failed to create Razorpay order", e)
            Result.failure(e)
        }
    }

    suspend fun verifyPaymentWithServer(
        orderId: String,
        paymentId: String,
        signature: String
    ): Result<VerifiedRazorpayResult> {
        if (!isGatewayConfigured()) {
            return Result.failure(IllegalStateException("Payment backend URL is not configured."))
        }
        return try {
            val idToken = requireFirebaseIdToken()
            val payload = JSONObject().apply {
                put("razorpay_order_id", orderId)
                put("razorpay_payment_id", paymentId)
                put("razorpay_signature", signature)
            }
            val request = Request.Builder()
                .url("$backendBaseUrl/verifyRazorpayPayment")
                .addHeader("Authorization", "Bearer $idToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val responseBody = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val serverErr = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        throw IllegalStateException(
                            serverErr?.takeIf { it.isNotBlank() }
                                ?: "Payment verification failed (HTTP ${resp.code})"
                        )
                    }
                    raw
                }
            }

            val parsed = JSONObject(responseBody)
            Result.success(
                VerifiedRazorpayResult(
                    verified = parsed.optBoolean("verified", false),
                    planId = parsed.optString("planId", ""),
                    orderId = parsed.optString("razorpayOrderId", orderId),
                    paymentId = parsed.optString("razorpayPaymentId", paymentId)
                )
            )
        } catch (e: Exception) {
            Log.e(PAYMENT_TAG, "Failed to verify Razorpay payment on server", e)
            Result.failure(e)
        }
    }

    suspend fun verifyPlaySubscription(
        planId: String,
        productId: String,
        purchaseToken: String,
        orderId: String
    ): Result<VerifiedPlayResult> {
        if (!isBackendConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Set HTTPS PAYMENT_BACKEND_URL in AI Studio Secrets and deploy Cloud Functions to verify Google Play purchases."
                )
            )
        }
        return try {
            val idToken = requireFirebaseIdToken()
            val payload = JSONObject().apply {
                put("planId", planId)
                put("productId", productId)
                put("purchaseToken", purchaseToken)
                put("orderId", orderId)
            }
            val request = Request.Builder()
                .url("$backendBaseUrl/verifyPlaySubscription")
                .addHeader("Authorization", "Bearer $idToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val responseBody = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val serverErr = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        throw IllegalStateException(
                            serverErr?.takeIf { it.isNotBlank() }
                                ?: "Play purchase verification failed (HTTP ${resp.code})"
                        )
                    }
                    raw
                }
            }

            val parsed = JSONObject(responseBody)
            Result.success(
                VerifiedPlayResult(
                    verified = parsed.optBoolean("verified", false),
                    planId = parsed.optString("planId", planId),
                    orderId = parsed.optString("orderId", orderId)
                )
            )
        } catch (e: Exception) {
            Log.e(PAYMENT_TAG, "Failed to verify Google Play subscription on server", e)
            Result.failure(e)
        }
    }
}
