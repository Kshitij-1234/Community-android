package com.community.android.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.community.android.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "community_settings")

/** Persists the user's 3-way theme mode (System / Light / Dark) and UI sound preference locally. */
class ThemePreferences(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val sfxKey = booleanPreferencesKey("sfx_enabled")

    val themeMode: Flow<ThemeMode> = context.themeDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    val sfxEnabled: Flow<Boolean> = context.themeDataStore.data.map { prefs ->
        prefs[sfxKey] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.themeDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[sfxKey] = enabled
        }
    }
}
