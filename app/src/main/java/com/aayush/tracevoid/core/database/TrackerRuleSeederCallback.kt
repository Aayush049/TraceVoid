package com.aayush.tracevoid.core.database

import android.content.Context
import android.util.Log
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Seeds `tracker_rules` from the bundled DuckDuckGo Tracker Radar JSON asset when [TraceVoidDatabase]
 * is created on first launch.
 */
@Singleton
class TrackerRuleSeederCallback @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val seedParser: TrackerRuleSeedParser,
) : RoomDatabase.Callback() {

    override suspend fun onCreate(connection: SQLiteConnection) {
        val rules = try {
            context.assets.open(TrackerRuleSeedParser.RULES_ASSET_PATH).use { stream ->
                seedParser.parseDomainRules(stream)
            }
        } catch (_: FileNotFoundException) {
            Log.w(TAG, "Tracker rule asset not found at ${TrackerRuleSeedParser.RULES_ASSET_PATH}")
            return
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse bundled tracker rules", e)
            return
        }

        if (rules.isEmpty()) return

        connection.execSQL("BEGIN TRANSACTION")
        try {
            connection.prepare(INSERT_SQL).use { statement ->
                for ((domain, category) in rules) {
                    statement.bindText(1, domain)
                    statement.bindText(2, category)
                    statement.step()
                    statement.reset()
                }
            }
            connection.execSQL("COMMIT")
        } catch (e: Exception) {
            runCatching { connection.execSQL("ROLLBACK") }
            Log.e(TAG, "Failed to seed tracker_rules table on database creation", e)
        }
    }

    companion object {
        private const val TAG = "TrackerRuleSeeder"
        private const val INSERT_SQL =
            "INSERT OR REPLACE INTO tracker_rules (domain, category) VALUES (?, ?)"
    }
}
