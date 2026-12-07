package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.TelemetrySummary
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import com.aayush.tracevoid.domain.repository.UserPreferencesGateway
import com.aayush.tracevoid.domain.repository.VpnController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Observes live captured network connections and aggregated dashboard telemetry.
 */
class GetLiveConnectionsUseCase @Inject constructor(
    private val telemetryRepository: TelemetryRepository,
    private val vpnController: VpnController,
    private val preferencesGateway: UserPreferencesGateway,
) {
    operator fun invoke(limit: Int = DEFAULT_LIMIT): Flow<List<ConnectionRecord>> {
        return telemetryRepository.observeRecentConnections(limit)
    }

    fun forApp(packageName: String, limit: Int = DEFAULT_LIMIT): Flow<List<ConnectionRecord>> {
        return telemetryRepository.observeAppConnections(packageName, limit)
    }

    fun observeDashboardSummary(): Flow<TelemetrySummary> {
        return combine(
            telemetryRepository.observeTotalConnectionCount(),
            telemetryRepository.observeBlockedConnectionCount(),
            telemetryRepository.observeActiveRuleCount(),
            vpnController.vpnStatus,
            preferencesGateway.preferences,
        ) { total, blocked, ruleCount, vpnStatus, prefs ->
            TelemetrySummary(
                totalConnections = total,
                blockedTrackers = blocked,
                activeRuleCount = ruleCount,
                vpnStatus = vpnStatus,
                rulesVersion = prefs.rulesVersion,
                blockedWarnCategories = prefs.blockedWarnCategories,
            )
        }
    }

    companion object {
        const val DEFAULT_LIMIT = 200
    }
}
