package com.aayush.tracevoid.core.database.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local user preferences persisted via Jetpack DataStore.
 */
data class UserPreferences(
    val autoStartVpn: Boolean = false,
    val isDarkTheme: Boolean = true,
    val blockedWarnCategories: Set<String> = emptySet(),
    val rulesVersion: String? = null,
)

/**
 * Repository wrapping Jetpack Preferences [DataStore] for local-only user configuration.
 */
@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                autoStartVpn = prefs[KEY_AUTO_START_VPN] ?: false,
                isDarkTheme = prefs[KEY_IS_DARK_THEME] ?: true,
                blockedWarnCategories = prefs[KEY_BLOCKED_WARN_CATEGORIES] ?: emptySet(),
                rulesVersion = prefs[KEY_RULES_VERSION],
            )
        }

    suspend fun setAutoStartVpn(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_START_VPN] = enabled
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_IS_DARK_THEME] = enabled
        }
    }

    suspend fun setWarnCategoryBlocked(category: String, blocked: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_BLOCKED_WARN_CATEGORIES] ?: emptySet()
            prefs[KEY_BLOCKED_WARN_CATEGORIES] = if (blocked) {
                current + category
            } else {
                current - category
            }
        }
    }

    suspend fun setBlockedWarnCategories(categories: Set<String>) {
        dataStore.edit { prefs ->
            prefs[KEY_BLOCKED_WARN_CATEGORIES] = categories
        }
    }

    suspend fun setRulesVersion(version: String) {
        dataStore.edit { prefs ->
            prefs[KEY_RULES_VERSION] = version
        }
    }

    companion object {
        const val DATASTORE_NAME = "tracevoid_preferences"

        private val KEY_AUTO_START_VPN = booleanPreferencesKey("auto_start_vpn")
        private val KEY_IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        private val KEY_BLOCKED_WARN_CATEGORIES = stringSetPreferencesKey("blocked_warn_categories")
        private val KEY_RULES_VERSION = stringPreferencesKey("rules_version")
    }
}
