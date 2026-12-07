package com.aayush.tracevoid.domain.usecase

import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.repository.DomainUserPreferences
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import com.aayush.tracevoid.domain.repository.UserPreferencesGateway
import com.aayush.tracevoid.domain.repository.VpnController
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GetLiveConnectionsUseCaseTest {

    private val telemetryRepository: TelemetryRepository = mockk()
    private val vpnStatusFlow = MutableStateFlow(VpnStatus.OFF)
    private val vpnController: VpnController = mockk {
        every { vpnStatus } returns vpnStatusFlow
    }
    private val preferencesGateway: UserPreferencesGateway = mockk {
        every { preferences } returns flowOf(
            DomainUserPreferences(
                blockedWarnCategories = setOf("Social - Share"),
                rulesVersion = "2026.12",
            ),
        )
    }

    private val useCase = GetLiveConnectionsUseCase(
        telemetryRepository = telemetryRepository,
        vpnController = vpnController,
        preferencesGateway = preferencesGateway,
    )

    @Test
    fun `GetLiveConnectionsUseCase - observeDashboardSummary - combines counts rules vpn and prefs`() = runTest {
        every { telemetryRepository.observeTotalConnectionCount() } returns flowOf(120)
        every { telemetryRepository.observeBlockedConnectionCount() } returns flowOf(30)
        every { telemetryRepository.observeActiveRuleCount() } returns flowOf(432)

        useCase.observeDashboardSummary().test {
            val initial = awaitItem()
            assertEquals(120, initial.totalConnections)
            assertEquals(30, initial.blockedTrackers)
            assertEquals(432, initial.activeRuleCount)
            assertEquals(VpnStatus.OFF, initial.vpnStatus)
            assertEquals("2026.12", initial.rulesVersion)
            assertEquals(setOf("Social - Share"), initial.blockedWarnCategories)

            vpnStatusFlow.value = VpnStatus.ON
            val updated = awaitItem()
            assertEquals(VpnStatus.ON, updated.vpnStatus)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `GetLiveConnectionsUseCase - invoke and forApp - delegate to repository flows`() = runTest {
        val sample = ConnectionRecord(
            id = 1L,
            timestampMs = 5_000L,
            packageName = "com.example.app",
            appName = "Example",
            destinationIp = "1.1.1.1",
            destinationPort = 53,
            domain = "metrics.example.com",
            protocol = "UDP",
            trackerCategory = "Analytics",
            isBlocked = true,
            threatLevel = ThreatLevel.BLOCKED,
            bytesTransferred = 72,
        )
        every { telemetryRepository.observeRecentConnections(25) } returns flowOf(listOf(sample))
        every { telemetryRepository.observeAppConnections("com.example.app", 10) } returns flowOf(listOf(sample))

        useCase(25).test {
            assertEquals(listOf(sample), awaitItem())
            awaitComplete()
        }
        useCase.forApp("com.example.app", 10).test {
            assertEquals(listOf(sample), awaitItem())
            awaitComplete()
        }
    }
}
