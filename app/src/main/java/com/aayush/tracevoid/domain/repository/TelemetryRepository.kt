package com.aayush.tracevoid.domain.repository

import com.aayush.tracevoid.domain.model.AppTrafficSummary
import com.aayush.tracevoid.domain.model.ConnectionRecord
import kotlinx.coroutines.flow.Flow

/**
 * Pure domain abstraction over locally stored network telemetry and tracker rules.
 */
interface TelemetryRepository {

    fun observeRecentConnections(limit: Int = 200): Flow<List<ConnectionRecord>>

    fun observeAppConnections(packageName: String, limit: Int = 200): Flow<List<ConnectionRecord>>

    fun searchConnections(
        query: String,
        blockedOnly: Boolean = false,
        limit: Int = 500,
    ): Flow<List<ConnectionRecord>>

    fun observeTotalConnectionCount(): Flow<Int>

    fun observeBlockedConnectionCount(): Flow<Int>

    fun observeActiveRuleCount(): Flow<Int>

    fun observeAppTrafficSummaries(): Flow<List<AppTrafficSummary>>

    suspend fun clearLogs()
}
