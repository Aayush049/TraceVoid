package com.aayush.tracevoid.core.database.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.aayush.tracevoid.core.database.entity.TrackerRuleEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data access object for pre-seeded tracker domain rules stored in `tracker_rules`.
 */
@Dao
interface TrackerRuleDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<TrackerRuleEntity>)

    @Query("SELECT * FROM tracker_rules")
    suspend fun getAllRules(): List<TrackerRuleEntity>

    @Query("SELECT COUNT(*) FROM tracker_rules")
    suspend fun getRuleCount(): Int

    @Query("SELECT COUNT(*) FROM tracker_rules")
    fun observeRuleCount(): Flow<Int>

    @Query("SELECT category FROM tracker_rules WHERE domain = :domain LIMIT 1")
    suspend fun findCategory(domain: String): String?

    @Query("DELETE FROM tracker_rules")
    suspend fun clearAll()
}
