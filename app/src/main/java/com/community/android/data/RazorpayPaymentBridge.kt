package com.community.android.data

import android.app.Activity
import com.community.android.BuildConfig
import com.razorpay.Checkout
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject
import kotlin.math.roundToLong

/** Bridges Razorpay Activity callbacks back into Jetpack Compose screens cleanly. */
object RazorpayPaymentBridge {

    sealed interface PaymentOutcome {
        data class Success(val paymentId: String) : PaymentOutcome
        data class Failure(val code: Int, val message: String) : PaymentOutcome
    }

    private val _outcomes = MutableSharedFlow<PaymentOutcome>(extraBufferCapacity = 1)
    val outcomes = _outcomes.asSharedFlow()

    fun isConfigured(): Boolean = BuildConfig.RAZORPAY_KEY_ID.isNotBlank()

    fun startCheckout(
        activity: Activity,
        experienceTitle: String,
        amountInr: Double,
        userEmail: String?
    ) {
        val keyId = BuildConfig.RAZORPAY_KEY_ID.trim()
        require(keyId.isNotBlank()) {
            "Razorpay Test Key missing. Add RAZORPAY_KEY_ID=rzp_test_... to local.properties and rebuild."
        }

        val amountPaise = (amountInr * 100.0).roundToLong().coerceAtLeast(100L)
        val checkout = Checkout()
        checkout.setKeyID(keyId)

        val options = JSONObject().apply {
            put("name", "Community")
            put("description", experienceTitle.take(120))
            put("theme.color", "#2ECC71")
            put("currency", "INR")
            put("amount", amountPaise)
            put("prefill", JSONObject().apply {
                put("email", userEmail?.takeIf { it.isNotBlank() } ?: "explorer@community.app")
                put("contact", "9876543210")
            })
        }

        checkout.open(activity, options)
    }

    fun dispatchSuccess(razorpayPaymentId: String?) {
        val cleanId = razorpayPaymentId?.trim().orEmpty().ifBlank { "pay_test_verified" }
        _outcomes.tryEmit(PaymentOutcome.Success(cleanId))
    }

    fun dispatchError(code: Int, response: String?) {
        val cleanMessage = response?.trim().orEmpty().ifBlank {
            "Payment cancelled or failed (code $code)."
        }
        _outcomes.tryEmit(PaymentOutcome.Failure(code, cleanMessage))
    }
}
