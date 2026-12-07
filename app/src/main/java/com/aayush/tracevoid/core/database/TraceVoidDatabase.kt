package com.aayush.tracevoid.core.database

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.database.dao.TrackerRuleDao
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import com.aayush.tracevoid.core.database.entity.TrackerRuleEntity

/**
 * Local-only Room 3 database storing captured connection logs and pre-seeded tracker rules.
 */
@Database(
    entities = [
        ConnectionLogEntity::class,
        TrackerRuleEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TraceVoidDatabase : RoomDatabase() {
    abstract fun connectionLogDao(): ConnectionLogDao
    abstract fun trackerRuleDao(): TrackerRuleDao

    companion object {
        const val DATABASE_NAME = "tracevoid.db"
    }
}
