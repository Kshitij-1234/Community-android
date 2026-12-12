package com.community.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.community.android.data.CommunityRepository
import com.community.android.data.SupabaseClientProvider
import com.community.android.data.ThemePreferences
import com.community.android.ui.CommunityApp
import com.community.android.ui.theme.CommunityTheme
import com.community.android.ui.theme.ThemeMode
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SupabaseClientProvider.client.handleDeeplinks(intent)

        val themePrefs = ThemePreferences(applicationContext)

        setContent {
            val repository = remember { CommunityRepository() }
            val themeMode by themePrefs.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val scope = rememberCoroutineScope()

            CommunityTheme(themeMode = themeMode) {
                CommunityApp(
                    repository = repository,
                    themeMode = themeMode,
                    onChangeThemeMode = { mode ->
                        scope.launch { themePrefs.setThemeMode(mode) }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        SupabaseClientProvider.client.handleDeeplinks(intent)
    }
}
