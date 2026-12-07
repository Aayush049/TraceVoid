package com.aayush.tracevoid.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.model.VpnToggleResult
import com.aayush.tracevoid.domain.usecase.GetLiveConnectionsUseCase
import com.aayush.tracevoid.domain.usecase.ToggleVpnStateUseCase
import com.aayush.tracevoid.domain.usecase.UpdateWarnCategoryPolicyUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Immutable UI state for [DashboardScreen].
 */
data class DashboardUiState(
    val vpnActive: Boolean = false,
    val totalConnections: Int = 0,
    val blockedTrackers: Int = 0,
    val blockRatePercent: Int = 0,
    val activeRuleCount: Int = 0,
    val rulesVersion: String? = null,
    val blockedWarnCategories: Set<String> = emptySet(),
    val recentConnections: List<ConnectionRecord> = emptyList(),
)

/**
 * One-shot UI effects emitted by [DashboardViewModel].
 */
sealed interface DashboardEvent {
    data object RequestVpnPermission : DashboardEvent
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    getLiveConnectionsUseCase: GetLiveConnectionsUseCase,
    private val toggleVpnStateUseCase: ToggleVpnStateUseCase,
    private val updateWarnCategoryPolicyUseCase: UpdateWarnCategoryPolicyUseCase,
) : ViewModel() {

    private val _events = MutableSharedFlow<DashboardEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<DashboardEvent> = _events.asSharedFlow()

    val uiState: StateFlow<DashboardUiState> = combine(
        getLiveConnectionsUseCase.observeDashboardSummary(),
        getLiveConnectionsUseCase(limit = RECENT_PREVIEW_LIMIT),
    ) { summary, recentConnections ->
        val rate = if (summary.totalConnections > 0) {
            ((summary.blockedTrackers * 100f) / summary.totalConnections).toInt().coerceIn(0, 100)
        } else {
            0
        }
        DashboardUiState(
            vpnActive = summary.vpnStatus == VpnStatus.ON,
            totalConnections = summary.totalConnections,
            blockedTrackers = summary.blockedTrackers,
            blockRatePercent = rate,
            activeRuleCount = summary.activeRuleCount,
            rulesVersion = summary.rulesVersion,
            blockedWarnCategories = summary.blockedWarnCategories,
            recentConnections = recentConnections,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(),
    )

    fun onShieldToggle() {
        val result = toggleVpnStateUseCase()
        if (result == VpnToggleResult.PERMISSION_REQUIRED) {
            _events.tryEmit(DashboardEvent.RequestVpnPermission)
        }
    }

    fun onVpnPermissionGranted() {
        toggleVpnStateUseCase.startIfPermitted()
    }

    fun onToggleWarnCategory(category: String, blocked: Boolean) {
        viewModelScope.launch {
            updateWarnCategoryPolicyUseCase(category, blocked)
        }
    }

    companion object {
        private const val RECENT_PREVIEW_LIMIT = 5
        val CONFIGURABLE_WARN_CATEGORIES = listOf(
            "Social - Share",
            "Support Chat Widget",
            "Embedded Content",
        )
    }
}
