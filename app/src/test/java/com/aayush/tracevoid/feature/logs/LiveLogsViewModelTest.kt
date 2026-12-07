package com.aayush.tracevoid.feature.logs

import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.usecase.ClearLogsUseCase
import com.aayush.tracevoid.domain.usecase.SearchLogsUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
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
class LiveLogsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val blockedRecord = ConnectionRecord(
        id = 10L,
        timestampMs = 5_000L,
        packageName = "com.example",
        appName = "Example",
        destinationIp = "8.8.8.8",
        destinationPort = 53,
        domain = "analytics.tracker.net",
        protocol = "UDP",
        trackerCategory = "Analytics",
        isBlocked = true,
        threatLevel = ThreatLevel.BLOCKED,
        bytesTransferred = 70,
    )

    private lateinit var searchLogsUseCase: SearchLogsUseCase
    private lateinit var clearLogsUseCase: ClearLogsUseCase
    private lateinit var viewModel: LiveLogsViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        searchLogsUseCase = mockk {
            every { this@mockk.invoke(any(), any(), any(), any()) } returns flowOf(listOf(blockedRecord))
        }
        clearLogsUseCase = mockk {
            coEvery { this@mockk.invoke() } just runs
        }
        viewModel = LiveLogsViewModel(
            searchLogsUseCase = searchLogsUseCase,
            clearLogsUseCase = clearLogsUseCase,
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `LiveLogsViewModel - query threat filter and clear - update state and invoke clear use case`() = runTest {
        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(1, initial.totalShown)

            viewModel.onSearchQueryChange("tracker")
            val searched = awaitItem()
            assertEquals("tracker", searched.searchQuery)

            viewModel.onThreatFilterSelected(ThreatLevel.BLOCKED)
            val filtered = awaitItem()
            assertEquals(ThreatLevel.BLOCKED, filtered.selectedThreat)

            viewModel.onClearLogs()
            coVerify(exactly = 1) { clearLogsUseCase() }

            cancelAndIgnoreRemainingEvents()
        }
    }
}
