package com.aayush.tracevoid.core.database

import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionLogBatcherTest {

    private fun sampleLog(index: Int) = ConnectionLogEntity(
        timestamp = 1_700_000_000_000L + index,
        packageName = "com.example.app",
        appName = "Example",
        destinationIp = "8.8.8.8",
        destinationPort = 53,
        domain = "tracker$index.example.com",
        protocol = "UDP",
        trackerCategory = "Analytics",
        isBlocked = true,
        bytesTransferred = 64,
    )

    @Test
    fun `ConnectionLogBatcher - enqueue and flushNow - persists batch to DAO`() = runTest {
        val dao = mockk<ConnectionLogDao>(relaxed = true)
        val batcher = ConnectionLogBatcher(dao, Dispatchers.IO)

        repeat(5) { idx ->
            assertTrue(batcher.enqueue(sampleLog(idx)))
        }

        batcher.flushNow()

        coVerify(exactly = 1) {
            dao.insertAll(match { it.size == 5 && it.first().domain == "tracker0.example.com" })
        }
    }

    @Test
    fun `ConnectionLogBatcher - stopAndFlush - drains buffered logs when worker stops`() = runTest {
        val dao = mockk<ConnectionLogDao>(relaxed = true)
        val batcher = ConnectionLogBatcher(dao, Dispatchers.IO)
        batcher.start()

        repeat(40) { idx ->
            batcher.enqueue(sampleLog(idx))
        }

        batcher.stopAndFlush()

        coVerify(atLeast = 1) { dao.insertAll(any()) }
    }
}
