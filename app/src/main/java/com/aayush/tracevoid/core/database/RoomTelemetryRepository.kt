package com.aayush.tracevoid.core.database

import com.aayush.tracevoid.core.database.dao.AppTrafficSummaryTuple
import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.database.dao.TrackerRuleDao
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import com.aayush.tracevoid.core.network.rules.RuleAction
import com.aayush.tracevoid.core.network.rules.TrackerMatcher
import com.aayush.tracevoid.domain.model.AppTrafficSummary
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed implementation of [TelemetryRepository] bridging [ConnectionLogDao] and [TrackerRuleDao]
 * to pure domain models.
 */
@Singleton
class RoomTelemetryRepository @Inject constructor(
    private val connectionLogDao: ConnectionLogDao,
    private val trackerRuleDao: TrackerRuleDao,
) : TelemetryRepository {

    override fun observeRecentConnections(limit: Int): Flow<List<ConnectionRecord>> {
        return connectionLogDao.observeRecentLogs(limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeAppConnections(packageName: String, limit: Int): Flow<List<ConnectionRecord>> {
        return connectionLogDao.observeLogsForApp(packageName, limit).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun searchConnections(
        query: String,
        blockedOnly: Boolean,
        limit: Int,
    ): Flow<List<ConnectionRecord>> {
        return connectionLogDao.searchLogs(
            query = query,
            blockedOnly = blockedOnly,
            limit = limit,
        ).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeTotalConnectionCount(): Flow<Int> = connectionLogDao.observeTotalCount()

    override fun observeBlockedConnectionCount(): Flow<Int> = connectionLogDao.observeBlockedCount()

    override fun observeActiveRuleCount(): Flow<Int> = trackerRuleDao.observeRuleCount()

    override fun observeAppTrafficSummaries(): Flow<List<AppTrafficSummary>> {
        return connectionLogDao.observeAppTrafficSummaries().map { tuples ->
            tuples.map { it.toDomain() }
        }
    }

    override suspend fun clearLogs() {
        connectionLogDao.clearAll()
    }
}

internal fun ConnectionLogEntity.toDomain(): ConnectionRecord {
    val threatLevel = when {
        isBlocked -> ThreatLevel.BLOCKED
        trackerCategory != null &&
            TrackerMatcher.actionForCategory(trackerCategory) == RuleAction.WARN -> ThreatLevel.SUSPICIOUS
        else -> ThreatLevel.SAFE
    }
    return ConnectionRecord(
        id = id,
        timestampMs = timestamp,
        packageName = packageName,
        appName = appName,
        destinationIp = destinationIp,
        destinationPort = destinationPort,
        domain = domain,
        protocol = protocol,
        trackerCategory = trackerCategory,
        isBlocked = isBlocked,
        threatLevel = threatLevel,
        bytesTransferred = bytesTransferred,
    )
}

internal fun AppTrafficSummaryTuple.toDomain(): AppTrafficSummary {
    return AppTrafficSummary(
        packageName = packageName,
        appName = appName,
        totalConnections = totalCount,
        blockedConnections = blockedCount,
        lastSeenTimestampMs = lastSeenTimestamp,
    )
}
