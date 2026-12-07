package com.aayush.tracevoid.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * Domain view of locally persisted user preferences.
 */
data class DomainUserPreferences(
    val autoStartVpn: Boolean = false,
    val isDarkTheme: Boolean = true,
    val blockedWarnCategories: Set<String> = emptySet(),
    val rulesVersion: String? = null,
)

/**
 * Pure domain abstraction over local user preferences.
 */
interface UserPreferencesGateway {

    val preferences: Flow<DomainUserPreferences>

    suspend fun setWarnCategoryBlocked(category: String, blocked: Boolean)

    suspend fun setAutoStartVpn(enabled: Boolean)
}
