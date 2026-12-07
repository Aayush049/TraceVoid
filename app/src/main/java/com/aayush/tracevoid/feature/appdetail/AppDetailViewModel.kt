package com.aayush.tracevoid.feature.appdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aayush.tracevoid.domain.model.AppPrivacyProfile
import com.aayush.tracevoid.domain.model.AppTrafficSummary
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.usecase.CalculateAppPrivacyScoreUseCase
import com.aayush.tracevoid.domain.usecase.GetLiveConnectionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Aggregated category hit count for an app's detail breakdown.
 */
data class CategoryBreakdown(
    val category: String,
    val count: Int,
    val threatLevel: ThreatLevel,
)

/**
 * Immutable UI state for [AppDetailScreen].
 */
data class AppDetailUiState(
    val packageName: String = "",
    val appName: String = "",
    val profile: AppPrivacyProfile? = null,
    val connections: List<ConnectionRecord> = emptyList(),
    val categories: List<CategoryBreakdown> = emptyList(),
    val blockedOnly: Boolean = false,
)

@HiltViewModel
class AppDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getLiveConnectionsUseCase: GetLiveConnectionsUseCase,
    private val calculateAppPrivacyScoreUseCase: CalculateAppPrivacyScoreUseCase,
) : ViewModel() {

    private val packageName: String = savedStateHandle.get<String>(ARG_PACKAGE_NAME).orEmpty()
    private val initialAppName: String = savedStateHandle.get<String>(ARG_APP_NAME).orEmpty()
    private val blockedOnly = MutableStateFlow(false)

    val uiState: StateFlow<AppDetailUiState> = combine(
        getLiveConnectionsUseCase.forApp(packageName, limit = DETAIL_LIMIT),
        blockedOnly,
    ) { allConnections, filterBlocked ->
        val resolvedAppName = allConnections.firstOrNull()?.appName?.takeIf { it.isNotBlank() }
            ?: initialAppName.ifBlank { packageName }

        val blockedCount = allConnections.count { it.isBlocked }
        val profile = calculateAppPrivacyScoreUseCase.score(
            AppTrafficSummary(
                packageName = packageName,
                appName = resolvedAppName,
                totalConnections = allConnections.size,
                blockedConnections = blockedCount,
                lastSeenTimestampMs = allConnections.maxOfOrNull { it.timestampMs } ?: 0L,
            ),
        )

        val categories = allConnections
            .groupBy { it.trackerCategory ?: "Allowed / Direct" }
            .map { (category, items) ->
                val highestThreat = when {
                    items.any { it.threatLevel == ThreatLevel.BLOCKED } -> ThreatLevel.BLOCKED
                    items.any { it.threatLevel == ThreatLevel.SUSPICIOUS } -> ThreatLevel.SUSPICIOUS
                    else -> ThreatLevel.SAFE
                }
                CategoryBreakdown(
                    category = category,
                    count = items.size,
                    threatLevel = highestThreat,
                )
            }
            .sortedByDescending { it.count }

        val visibleConnections = if (filterBlocked) {
            allConnections.filter { it.isBlocked }
        } else {
            allConnections
        }

        AppDetailUiState(
            packageName = packageName,
            appName = resolvedAppName,
            profile = profile,
            connections = visibleConnections,
            categories = categories,
            blockedOnly = filterBlocked,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppDetailUiState(
            packageName = packageName,
            appName = initialAppName.ifBlank { packageName },
        ),
    )

    fun onBlockedOnlyToggle(enabled: Boolean) {
        blockedOnly.value = enabled
    }

    companion object {
        const val ARG_PACKAGE_NAME = "packageName"
        const val ARG_APP_NAME = "appName"
        private const val DETAIL_LIMIT = 300
    }
}
