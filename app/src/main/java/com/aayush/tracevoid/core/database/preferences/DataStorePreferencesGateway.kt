package com.aayush.tracevoid.core.database.preferences

import com.aayush.tracevoid.domain.repository.DomainUserPreferences
import com.aayush.tracevoid.domain.repository.UserPreferencesGateway
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges [UserPreferencesRepository] to the pure domain [UserPreferencesGateway].
 */
@Singleton
class DataStorePreferencesGateway @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
) : UserPreferencesGateway {

    override val preferences: Flow<DomainUserPreferences> =
        userPreferencesRepository.preferences.map { prefs ->
            DomainUserPreferences(
                autoStartVpn = prefs.autoStartVpn,
                isDarkTheme = prefs.isDarkTheme,
                blockedWarnCategories = prefs.blockedWarnCategories,
                rulesVersion = prefs.rulesVersion,
            )
        }

    override suspend fun setWarnCategoryBlocked(category: String, blocked: Boolean) {
        userPreferencesRepository.setWarnCategoryBlocked(category, blocked)
    }

    override suspend fun setAutoStartVpn(enabled: Boolean) {
        userPreferencesRepository.setAutoStartVpn(enabled)
    }
}
