package com.aayush.tracevoid.core.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Aggregated per-application telemetry summary projected directly from `connection_logs`.
 */
data class AppTrafficSummaryTuple(
    val packageName: String,
    val appName: String,
    val totalCount: Int,
    val blockedCount: Int,
    val lastSeenTimestamp: Long,
)

/**
 * Data access object for batched inserts and reactive telemetry streams over `connection_logs`.
 */
@Dao
interface ConnectionLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ConnectionLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ConnectionLogEntity>)

    @Query("SELECT * FROM connection_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 200): Flow<List<ConnectionLogEntity>>

    @Query(
        "SELECT * FROM connection_logs " +
            "WHERE packageName = :packageName " +
            "ORDER BY timestamp DESC LIMIT :limit",
    )
    fun observeLogsForApp(packageName: String, limit: Int = 200): Flow<List<ConnectionLogEntity>>

    @Query(
        "SELECT * FROM connection_logs " +
            "WHERE (:query = '' OR domain LIKE '%' || :query || '%' " +
            "OR packageName LIKE '%' || :query || '%' " +
            "OR appName LIKE '%' || :query || '%' " +
            "OR destinationIp LIKE '%' || :query || '%') " +
            "AND (:blockedOnly = 0 OR isBlocked = 1) " +
            "ORDER BY timestamp DESC LIMIT :limit",
    )
    fun searchLogs(
        query: String,
        blockedOnly: Boolean = false,
        limit: Int = 500,
    ): Flow<List<ConnectionLogEntity>>

    @Query("SELECT COUNT(*) FROM connection_logs")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM connection_logs WHERE isBlocked = 1")
    fun observeBlockedCount(): Flow<Int>

    @Query(
        "SELECT packageName, MAX(appName) AS appName, COUNT(*) AS totalCount, " +
            "SUM(CASE WHEN isBlocked = 1 THEN 1 ELSE 0 END) AS blockedCount, " +
            "MAX(timestamp) AS lastSeenTimestamp " +
            "FROM connection_logs GROUP BY packageName " +
            "ORDER BY blockedCount DESC, totalCount DESC",
    )
    fun observeAppTrafficSummaries(): Flow<List<AppTrafficSummaryTuple>>

    @Query("DELETE FROM connection_logs")
    suspend fun clearAll()
}
