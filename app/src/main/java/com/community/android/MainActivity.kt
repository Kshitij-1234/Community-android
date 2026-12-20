package com.community.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.community.android.data.CommunityRepository
import com.community.android.data.RazorpayPaymentBridge
import com.community.android.data.SupabaseClientProvider
import com.community.android.data.ThemePreferences
import com.community.android.ui.CommunityApp
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.rememberUiFeedbackController
import com.community.android.ui.theme.CommunityTheme
import com.community.android.ui.theme.ThemeMode
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), PaymentResultListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Checkout.preload(applicationContext)
        SupabaseClientProvider.client.handleDeeplinks(intent)

        val themePrefs = ThemePreferences(applicationContext)

        setContent {
            val repository = remember { CommunityRepository() }
            val themeMode by themePrefs.themeMode.collectAsState(initial = ThemeMode.DARK)
            val sfxEnabled by themePrefs.sfxEnabled.collectAsState(initial = true)
            val feedback = rememberUiFeedbackController(sfxEnabled = sfxEnabled)
            val scope = rememberCoroutineScope()

            CommunityTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalUiFeedback provides feedback) {
                    CommunityApp(
                        repository = repository,
                        themeMode = themeMode,
                        sfxEnabled = sfxEnabled,
                        onChangeThemeMode = { mode ->
                            scope.launch { themePrefs.setThemeMode(mode) }
                        },
                        onToggleSfx = { enabled ->
                            scope.launch { themePrefs.setSfxEnabled(enabled) }
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        SupabaseClientProvider.client.handleDeeplinks(intent)
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?) {
        RazorpayPaymentBridge.dispatchSuccess(razorpayPaymentId)
    }

    override fun onPaymentError(code: Int, response: String?) {
        RazorpayPaymentBridge.dispatchError(code, response)
    }
}
