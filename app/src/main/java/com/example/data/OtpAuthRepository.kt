package com.example.data

import android.app.Activity
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

private const val OTP_TAG = "OtpAuthRepo"

sealed interface MobileOtpDispatchResult {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken?,
        val formattedPhone: String
    ) : MobileOtpDispatchResult

    data object AutoVerifiedSignedIn : MobileOtpDispatchResult
}

class OtpAuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val backendBaseUrl: String
        get() = BuildConfig.PAYMENT_BACKEND_URL.trim().trimEnd('/')

    fun isEmailOtpBackendConfigured(): Boolean = backendBaseUrl.startsWith("https://")

    fun normalizePhoneNumber(rawInput: String): String {
        val trimmed = rawInput.trim()
        val digits = trimmed.filter { it.isDigit() }
        return when {
            trimmed.startsWith("+") && digits.length >= 10 -> "+$digits"
            digits.length == 10 -> "+91$digits"
            digits.length == 12 && digits.startsWith("91") -> "+$digits"
            else -> "+$digits"
        }
    }

    suspend fun sendMobileOtp(
        activity: Activity,
        rawPhone: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null
    ): Result<MobileOtpDispatchResult> {
        val formattedPhone = normalizePhoneNumber(rawPhone)
        if (!Regex("^\\+[1-9]\\d{9,14}$").matches(formattedPhone)) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number."))
        }

        return suspendCancellableCoroutine { cont ->
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // Instant or SMS-auto-retrieval verification
                    auth.signInWithCredential(credential)
                        .addOnSuccessListener {
                            if (cont.isActive) {
                                cont.resume(Result.success(MobileOtpDispatchResult.AutoVerifiedSignedIn))
                            }
                        }
                        .addOnFailureListener { err ->
                            if (cont.isActive) {
                                cont.resume(Result.failure(err))
                            }
                        }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    Log.w(OTP_TAG, "Firebase Phone Auth failed", e)
                    if (cont.isActive) {
                        cont.resume(Result.failure(e))
                    }
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    if (cont.isActive) {
                        cont.resume(
                            Result.success(
                                MobileOtpDispatchResult.CodeSent(
                                    verificationId = verificationId,
                                    resendToken = token,
                                    formattedPhone = formattedPhone
                                )
                            )
                        )
                    }
                }
            }

            val builder = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(formattedPhone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)

            if (resendToken != null) {
                builder.setForceResendingToken(resendToken)
            }

            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        }
    }

    suspend fun verifyMobileOtp(
        verificationId: String,
        otpCode: String
    ): Result<Unit> {
        val cleanOtp = otpCode.filter { it.isDigit() }
        if (verificationId.isBlank()) {
            return Result.failure(IllegalStateException("OTP session expired. Please request a new OTP."))
        }
        if (cleanOtp.length != 6) {
            return Result.failure(IllegalArgumentException("Please enter the 6-digit OTP code."))
        }
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanOtp)
            auth.signInWithCredential(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(OTP_TAG, "Mobile OTP verification failed", e)
            Result.failure(e)
        }
    }

    suspend fun sendEmailOtp(email: String): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (!isEmailOtpBackendConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Email OTP backend is not configured yet. Configure HTTPS PAYMENT_BACKEND_URL in AI Studio Secrets (and deploy Cloud Functions), or switch to Mobile SMS OTP."
                )
            )
        }
        return try {
            val payload = JSONObject().apply { put("email", cleanEmail) }
            val request = Request.Builder()
                .url("$backendBaseUrl/sendEmailOtp")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val err = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        throw IllegalStateException(
                            err?.takeIf { it.isNotBlank() }
                                ?: "Email OTP request failed (HTTP ${resp.code})."
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(OTP_TAG, "Failed to send Email OTP", e)
            Result.failure(e)
        }
    }

    suspend fun verifyEmailOtpAndSignIn(
        email: String,
        otpCode: String,
        displayName: String
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = otpCode.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            return Result.failure(IllegalArgumentException("Please enter the 6-digit Email OTP code."))
        }
        if (!isEmailOtpBackendConfigured()) {
            return Result.failure(
                IllegalStateException("Email OTP backend URL is not configured.")
            )
        }
        return try {
            val payload = JSONObject().apply {
                put("email", cleanEmail)
                put("otp", cleanOtp)
                put("displayName", displayName.trim().take(80))
            }
            val request = Request.Builder()
                .url("$backendBaseUrl/verifyEmailOtp")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            val responseBody = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val err = runCatching { JSONObject(raw).optString("error") }.getOrNull()
                        throw IllegalStateException(
                            err?.takeIf { it.isNotBlank() }
                                ?: "Email OTP verification failed (HTTP ${resp.code})."
                        )
                    }
                    raw
                }
            }

            val parsed = JSONObject(responseBody)
            val customToken = parsed.optString("customToken")
            if (!parsed.optBoolean("verified", false) || customToken.isBlank()) {
                return Result.failure(IllegalStateException("Email OTP verification token missing."))
            }
            auth.signInWithCustomToken(customToken).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(OTP_TAG, "Email OTP verification failed", e)
            Result.failure(e)
        }
    }
}
