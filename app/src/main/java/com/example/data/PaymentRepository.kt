package com.example.data

import android.app.Activity
import android.util.Log
import com.example.BuildConfig
import com.example.model.SubscriptionPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.razorpay.Checkout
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

    fun isGatewayConfigured(): Boolean =
        razorpayKeyId.startsWith("rzp_") && backendBaseUrl.startsWith("https://")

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

    fun launchRazorpaySheet(
        activity: Activity,
        order: CreatedRazorpayOrder,
        userEmail: String,
        userPhone: String,
        userName: String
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
                put("theme", JSONObject().apply {
                    put("color", "#FF7A00")
                })
                put("prefill", JSONObject().apply {
                    if (userEmail.isNotBlank()) put("email", userEmail.take(120))
                    if (userPhone.isNotBlank()) put("contact", userPhone.take(20))
                    if (userName.isNotBlank()) put("name", userName.take(80))
                })
                put("notes", JSONObject().apply {
                    put("planId", order.plan.id)
                    auth.currentUser?.uid?.let { put("uid", it) }
                })
            }
            checkout.open(activity, options)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(PAYMENT_TAG, "Failed to open Razorpay checkout sheet", e)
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
}
