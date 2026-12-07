package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.repository.UserPreferencesGateway
import javax.inject.Inject

/**
 * Updates whether a user-choice `WARN` tracker category should be actively blocked.
 */
class UpdateWarnCategoryPolicyUseCase @Inject constructor(
    private val preferencesGateway: UserPreferencesGateway,
) {
    suspend operator fun invoke(category: String, blocked: Boolean) {
        preferencesGateway.setWarnCategoryBlocked(category, blocked)
    }
}
