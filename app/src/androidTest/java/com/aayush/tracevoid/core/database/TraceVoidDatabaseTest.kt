package com.aayush.tracevoid.core.database

import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.database.dao.TrackerRuleDao
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import com.aayush.tracevoid.core.database.entity.TrackerRuleEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TraceVoidDatabaseTest {

    private lateinit var database: TraceVoidDatabase
    private lateinit var connectionLogDao: ConnectionLogDao
    private lateinit var trackerRuleDao: TrackerRuleDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder<TraceVoidDatabase>(context)
            .build()
        connectionLogDao = database.connectionLogDao()
        trackerRuleDao = database.trackerRuleDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun connectionLogDao_batchInsertAndQueries_returnAccurateTelemetry() = runBlocking {
        val logs = listOf(
            ConnectionLogEntity(
                timestamp = 100L,
                packageName = "com.example.alpha",
                appName = "Alpha",
                destinationIp = "8.8.8.8",
                destinationPort = 53,
                domain = "analytics.alpha.com",
                protocol = "UDP",
                trackerCategory = "Analytics",
                isBlocked = true,
                bytesTransferred = 72,
            ),
            ConnectionLogEntity(
                timestamp = 200L,
                packageName = "com.example.alpha",
                appName = "Alpha",
                destinationIp = "1.1.1.1",
                destinationPort = 443,
                domain = null,
                protocol = "TCP",
                trackerCategory = null,
                isBlocked = false,
                bytesTransferred = 140,
            ),
            ConnectionLogEntity(
                timestamp = 300L,
                packageName = "com.example.beta",
                appName = "Beta",
                destinationIp = "8.8.4.4",
                destinationPort = 53,
                domain = "ads.beta.com",
                protocol = "UDP",
                trackerCategory = "Advertising",
                isBlocked = true,
                bytesTransferred = 80,
            ),
        )

        connectionLogDao.insertAll(logs)

        assertEquals(3, connectionLogDao.observeTotalCount().first())
        assertEquals(2, connectionLogDao.observeBlockedCount().first())
        assertEquals(2, connectionLogDao.observeLogsForApp("com.example.alpha").first().size)
        assertEquals(1, connectionLogDao.searchLogs(query = "beta", blockedOnly = true).first().size)

        val summaries = connectionLogDao.observeAppTrafficSummaries().first()
        assertEquals(2, summaries.size)
        assertEquals("com.example.alpha", summaries[0].packageName)
        assertEquals(2, summaries[0].totalCount)
        assertEquals(1, summaries[0].blockedCount)

        connectionLogDao.clearAll()
        assertEquals(0, connectionLogDao.observeTotalCount().first())
    }

    @Test
    fun trackerRuleDao_insertAndLookup_returnsStoredCategories() = runBlocking {
        val rules = listOf(
            TrackerRuleEntity(domain = "doubleclick.net", category = "Advertising"),
            TrackerRuleEntity(domain = "app-measurement.com", category = "Analytics"),
        )

        trackerRuleDao.insertAll(rules)

        assertEquals(2, trackerRuleDao.getRuleCount())
        assertEquals(2, trackerRuleDao.observeRuleCount().first())
        assertEquals("Advertising", trackerRuleDao.findCategory("doubleclick.net"))
        assertNull(trackerRuleDao.findCategory("unknown.example.org"))
        assertEquals(2, trackerRuleDao.getAllRules().size)
    }
}
