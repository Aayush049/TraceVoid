package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Queries captured connections by domain, app, package, or IP with optional threat-level filtering.
 */
class SearchLogsUseCase @Inject constructor(
    private val telemetryRepository: TelemetryRepository,
) {
    operator fun invoke(
        query: String,
        blockedOnly: Boolean = false,
        threatFilter: ThreatLevel? = null,
        limit: Int = DEFAULT_LIMIT,
    ): Flow<List<ConnectionRecord>> {
        val sanitizedQuery = query.trim()
        val effectiveBlockedOnly = blockedOnly || threatFilter == ThreatLevel.BLOCKED
        return telemetryRepository
            .searchConnections(
                query = sanitizedQuery,
                blockedOnly = effectiveBlockedOnly,
                limit = limit,
            )
            .map { records ->
                if (threatFilter == null) {
                    records
                } else {
                    records.filter { it.threatLevel == threatFilter }
                }
            }
    }

    companion object {
        const val DEFAULT_LIMIT = 500
    }
}
