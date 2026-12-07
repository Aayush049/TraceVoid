package com.aayush.tracevoid.feature.appdetail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import com.aayush.tracevoid.domain.usecase.CalculateAppPrivacyScoreUseCase
import com.aayush.tracevoid.domain.usecase.GetLiveConnectionsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppDetailViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val connections = listOf(
        ConnectionRecord(
            id = 1L,
            timestampMs = 1_000L,
            packageName = "com.example.social",
            appName = "Social",
            destinationIp = "1.1.1.1",
            destinationPort = 53,
            domain = "pixel.tracker.com",
            protocol = "UDP",
            trackerCategory = "Action Pixels",
            isBlocked = true,
            threatLevel = ThreatLevel.BLOCKED,
            bytesTransferred = 64,
        ),
        ConnectionRecord(
            id = 2L,
            timestampMs = 2_000L,
            packageName = "com.example.social",
            appName = "Social",
            destinationIp = "9.9.9.9",
            destinationPort = 443,
            domain = "cdn.social.com",
            protocol = "TCP",
            trackerCategory = "CDN",
            isBlocked = false,
            threatLevel = ThreatLevel.SAFE,
            bytesTransferred = 512,
        ),
    )

    private lateinit var viewModel: AppDetailViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val telemetryRepository: TelemetryRepository = mockk()
        val getLiveConnectionsUseCase: GetLiveConnectionsUseCase = mockk {
            every { forApp("com.example.social", any()) } returns flowOf(connections)
        }
        val scoreUseCase = CalculateAppPrivacyScoreUseCase(telemetryRepository)
        val savedStateHandle = SavedStateHandle(
            mapOf(
                AppDetailViewModel.ARG_PACKAGE_NAME to "com.example.social",
                AppDetailViewModel.ARG_APP_NAME to "Social",
            ),
        )
        viewModel = AppDetailViewModel(
            savedStateHandle = savedStateHandle,
            getLiveConnectionsUseCase = getLiveConnectionsUseCase,
            calculateAppPrivacyScoreUseCase = scoreUseCase,
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AppDetailViewModel - computes breakdown and toggles blockedOnly filter`() = runTest {
        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals("Social", initial.appName)
            assertEquals(2, initial.connections.size)
            assertEquals(2, initial.categories.size)
            assertEquals(PrivacyGrade.C, initial.profile?.privacyGrade)

            viewModel.onBlockedOnlyToggle(true)
            val filtered = awaitItem()
            assertEquals(1, filtered.connections.size)
            assertEquals("pixel.tracker.com", filtered.connections.first().domain)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
