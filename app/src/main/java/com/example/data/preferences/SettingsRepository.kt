package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class SettingsRepository(private val context: Context) {

    companion object {
        val CURRENCY_KEY = stringPreferencesKey("selected_currency")
        val THEME_KEY = stringPreferencesKey("theme_mode") // "SYSTEM", "LIGHT", "DARK"
        val FIRST_RUN_KEY = stringPreferencesKey("is_first_run")
    }

    val currencyFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[CURRENCY_KEY] ?: "Rs."
    }

    val themeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[THEME_KEY] ?: "SYSTEM"
    }

    val isFirstRunFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[FIRST_RUN_KEY] == null
    }

    suspend fun setCurrency(currencySymbol: String) {
        context.dataStore.edit { preferences ->
            preferences[CURRENCY_KEY] = currencySymbol
        }
    }

    suspend fun setThemeMode(themeMode: String) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = themeMode
        }
    }

    suspend fun setFirstRunCompleted() {
        context.dataStore.edit { preferences ->
            preferences[FIRST_RUN_KEY] = "completed"
        }
    }
}
