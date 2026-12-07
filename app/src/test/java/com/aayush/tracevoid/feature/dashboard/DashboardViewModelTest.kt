package com.aayush.tracevoid.feature.dashboard

import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.TelemetrySummary
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.model.VpnStatus
import com.aayush.tracevoid.domain.model.VpnToggleResult
import com.aayush.tracevoid.domain.usecase.GetLiveConnectionsUseCase
import com.aayush.tracevoid.domain.usecase.ToggleVpnStateUseCase
import com.aayush.tracevoid.domain.usecase.UpdateWarnCategoryPolicyUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.coEvery
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val summaryFlow = MutableStateFlow(
        TelemetrySummary(
            totalConnections = 100,
            blockedTrackers = 25,
            activeRuleCount = 432,
            vpnStatus = VpnStatus.OFF,
            rulesVersion = "2026.12",
            blockedWarnCategories = emptySet(),
        ),
    )
    private val recentFlow = MutableStateFlow(
        listOf(
            ConnectionRecord(
                id = 1L,
                timestampMs = 1_000L,
                packageName = "com.example",
                appName = "Example",
                destinationIp = "1.2.3.4",
                destinationPort = 53,
                domain = "ads.example.com",
                protocol = "UDP",
                trackerCategory = "Advertising",
                isBlocked = true,
                threatLevel = ThreatLevel.BLOCKED,
                bytesTransferred = 64,
            ),
        ),
    )

    private lateinit var getLiveConnectionsUseCase: GetLiveConnectionsUseCase
    private lateinit var toggleVpnStateUseCase: ToggleVpnStateUseCase
    private lateinit var updateWarnCategoryPolicyUseCase: UpdateWarnCategoryPolicyUseCase
    private lateinit var viewModel: DashboardViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        getLiveConnectionsUseCase = mockk {
            every { observeDashboardSummary() } returns summaryFlow
            every { this@mockk.invoke(any()) } returns recentFlow
        }
        toggleVpnStateUseCase = mockk()
        updateWarnCategoryPolicyUseCase = mockk {
            coEvery { this@mockk.invoke(any(), any()) } just runs
        }
        viewModel = DashboardViewModel(
            getLiveConnectionsUseCase = getLiveConnectionsUseCase,
            toggleVpnStateUseCase = toggleVpnStateUseCase,
            updateWarnCategoryPolicyUseCase = updateWarnCategoryPolicyUseCase,
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `DashboardViewModel - summary updates - emits updated uiState`() = runTest {
        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(100, initial.totalConnections)
            assertEquals(25, initial.blockedTrackers)
            assertEquals(25, initial.blockRatePercent)
            assertEquals(false, initial.vpnActive)

            summaryFlow.value = summaryFlow.value.copy(
                vpnStatus = VpnStatus.ON,
                blockedTrackers = 50,
            )
            val updated = awaitItem()
            assertTrue(updated.vpnActive)
            assertEquals(50, updated.blockRatePercent)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `DashboardViewModel - onShieldToggle needing permission - emits RequestVpnPermission event`() = runTest {
        every { toggleVpnStateUseCase() } returns VpnToggleResult.PERMISSION_REQUIRED

        viewModel.events.test {
            viewModel.onShieldToggle()
            assertEquals(DashboardEvent.RequestVpnPermission, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `DashboardViewModel - onVpnPermissionGranted and warn toggle - invoke use cases`() = runTest {
        every { toggleVpnStateUseCase.startIfPermitted() } returns VpnToggleResult.STARTED

        viewModel.onVpnPermissionGranted()
        viewModel.onToggleWarnCategory("Social - Share", true)

        verify(exactly = 1) { toggleVpnStateUseCase.startIfPermitted() }
        coVerify(exactly = 1) { updateWarnCategoryPolicyUseCase("Social - Share", true) }
    }
}
