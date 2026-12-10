package com.autometric.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.autometric.app.domain.model.ThemeMode
import com.autometric.app.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "autometric_preferences"
)

@Singleton
class CachePreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val CACHE_TTL_HOURS = intPreferencesKey("cache_ttl_hours")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MAKES_LAST_SYNCED_AT_MS = longPreferencesKey("makes_last_synced_at_ms")
    }

    val userPreferences: Flow<UserPreferences> = context.userPrefsDataStore.data.map { prefs ->
        UserPreferences(
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: DEFAULT_CURRENCY,
            cacheTtlHours = prefs[Keys.CACHE_TTL_HOURS] ?: DEFAULT_TTL_HOURS,
            themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            makesLastSyncedAtMs = prefs[Keys.MAKES_LAST_SYNCED_AT_MS]
        )
    }

    suspend fun getSnapshot(): UserPreferences = userPreferences.first()

    suspend fun updateCurrencySymbol(symbol: String) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_SYMBOL] = symbol
        }
    }

    suspend fun updateCacheTtlHours(hours: Int) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.CACHE_TTL_HOURS] = hours.coerceIn(1, 168)
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun updateMakesLastSyncedAt(timestampMs: Long?) {
        context.userPrefsDataStore.edit { prefs ->
            if (timestampMs == null) {
                prefs.remove(Keys.MAKES_LAST_SYNCED_AT_MS)
            } else {
                prefs[Keys.MAKES_LAST_SYNCED_AT_MS] = timestampMs
            }
        }
    }

    companion object {
        const val DEFAULT_CURRENCY = "₽"
        const val DEFAULT_TTL_HOURS = 24
    }
}
