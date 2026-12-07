package com.aayush.tracevoid.feature.applist

import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.AppPrivacyProfile
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.usecase.CalculateAppPrivacyScoreUseCase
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
class AppListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val sampleApps = listOf(
        AppPrivacyProfile("com.tracker.heavy", "Ad Browser", 50, 40, 14, PrivacyGrade.F, 100L),
        AppPrivacyProfile("com.clean.notes", "Quiet Notes", 20, 0, 100, PrivacyGrade.A, 90L),
    )

    private lateinit var viewModel: AppListViewModel

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val useCase: CalculateAppPrivacyScoreUseCase = mockk {
            every { this@mockk.invoke() } returns flowOf(sampleApps)
        }
        viewModel = AppListViewModel(useCase)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AppListViewModel - search query and grade filter - narrows visible apps`() = runTest {
        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(2, initial.apps.size)
            assertEquals(1, initial.riskyAppsCount)

            viewModel.onSearchQueryChange("notes")
            val searched = awaitItem()
            assertEquals(listOf("com.clean.notes"), searched.apps.map { it.packageName })

            viewModel.onSearchQueryChange("")
            awaitItem()

            viewModel.onGradeSelected(PrivacyGrade.F)
            val gradeFiltered = awaitItem()
            assertEquals(listOf("com.tracker.heavy"), gradeFiltered.apps.map { it.packageName })

            cancelAndIgnoreRemainingEvents()
        }
    }
}
