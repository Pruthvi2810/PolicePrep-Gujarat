package com.example.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface RazorpayCheckoutOutcome {
    data class Success(
        val paymentId: String,
        val orderId: String,
        val signature: String
    ) : RazorpayCheckoutOutcome

    data class Failure(
        val code: Int,
        val description: String,
        val orderId: String? = null
    ) : RazorpayCheckoutOutcome
}

object PaymentCallbackBridge {
    private val lock = Any()

    @Volatile
    private var pendingOrderId: String? = null

    private val _outcomes = MutableSharedFlow<RazorpayCheckoutOutcome>(extraBufferCapacity = 4)
    val outcomes: SharedFlow<RazorpayCheckoutOutcome> = _outcomes.asSharedFlow()

    fun setPendingOrderId(orderId: String?) {
        synchronized(lock) {
            pendingOrderId = orderId?.trim()?.takeIf { it.isNotBlank() }
        }
    }

    fun peekPendingOrderId(): String? = synchronized(lock) { pendingOrderId }

    fun consumePendingOrderId(): String? = synchronized(lock) {
        val current = pendingOrderId
        pendingOrderId = null
        current
    }

    fun clearPendingOrderId() {
        synchronized(lock) {
            pendingOrderId = null
        }
    }

    fun emitSuccess(paymentId: String, orderId: String, signature: String) {
        _outcomes.tryEmit(
            RazorpayCheckoutOutcome.Success(
                paymentId = paymentId,
                orderId = orderId,
                signature = signature
            )
        )
    }

    fun emitFailure(code: Int, description: String, orderId: String? = null) {
        _outcomes.tryEmit(
            RazorpayCheckoutOutcome.Failure(
                code = code,
                description = description,
                orderId = orderId
            )
        )
    }
}
