package com.fedoramusic.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fedora_music_preferences")

enum class ThemeMode { SYSTEM, LIGHT, DARK, OLED }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultSpeed: Float = 1.0f,
    val searchHistory: List<String> = emptyList(),
    val lastScanMs: Long = 0L,
)

@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val speedKey = floatPreferencesKey("default_speed")
    private val historyKey = stringSetPreferencesKey("search_history")
    private val lastScanKey = longPreferencesKey("last_scan_ms")

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            defaultSpeed = prefs[speedKey] ?: 1.0f,
            searchHistory = (prefs[historyKey] ?: emptySet()).toList(),
            lastScanMs = prefs[lastScanKey] ?: 0L,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.dataStore.edit { it[speedKey] = speed }
    }

    suspend fun addSearchHistory(query: String) {
        val q = query.trim()
        if (q.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[historyKey] ?: emptySet()).toMutableList()
            current.remove(q)
            current.add(0, q)
            prefs[historyKey] = current.take(20).toSet()
        }
    }

    suspend fun clearSearchHistory() {
        context.dataStore.edit { it.remove(historyKey) }
    }

    suspend fun setLastScan(now: Long) {
        context.dataStore.edit { it[lastScanKey] = now }
    }
}
