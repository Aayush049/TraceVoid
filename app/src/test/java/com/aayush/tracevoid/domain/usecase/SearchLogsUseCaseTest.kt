package com.aayush.tracevoid.domain.usecase

import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SearchLogsUseCaseTest {

    private val telemetryRepository: TelemetryRepository = mockk()
    private val useCase = SearchLogsUseCase(telemetryRepository)

    @Test
    fun `SearchLogsUseCase - trims query and filters suspicious records`() = runTest {
        val safe = record(id = 1L, threatLevel = ThreatLevel.SAFE, isBlocked = false)
        val suspicious = record(id = 2L, threatLevel = ThreatLevel.SUSPICIOUS, isBlocked = false)
        val blocked = record(id = 3L, threatLevel = ThreatLevel.BLOCKED, isBlocked = true)

        every {
            telemetryRepository.searchConnections("share", false, SearchLogsUseCase.DEFAULT_LIMIT)
        } returns flowOf(listOf(safe, suspicious, blocked))

        useCase(query = "  share  ", threatFilter = ThreatLevel.SUSPICIOUS).test {
            val result = awaitItem()
            assertEquals(listOf(suspicious), result)
            awaitComplete()
        }

        verify(exactly = 1) {
            telemetryRepository.searchConnections("share", false, SearchLogsUseCase.DEFAULT_LIMIT)
        }
    }

    @Test
    fun `SearchLogsUseCase - blocked threat filter - passes blockedOnly true to repository`() = runTest {
        val blocked = record(id = 10L, threatLevel = ThreatLevel.BLOCKED, isBlocked = true)
        every {
            telemetryRepository.searchConnections("", true, 100)
        } returns flowOf(listOf(blocked))

        useCase(query = "", threatFilter = ThreatLevel.BLOCKED, limit = 100).test {
            assertEquals(listOf(blocked), awaitItem())
            awaitComplete()
        }
    }

    private fun record(id: Long, threatLevel: ThreatLevel, isBlocked: Boolean) = ConnectionRecord(
        id = id,
        timestampMs = 1_000L + id,
        packageName = "com.example",
        appName = "Example",
        destinationIp = "93.184.216.34",
        destinationPort = 443,
        domain = "cdn.example.com",
        protocol = "TCP",
        trackerCategory = null,
        isBlocked = isBlocked,
        threatLevel = threatLevel,
        bytesTransferred = 128,
    )
}
