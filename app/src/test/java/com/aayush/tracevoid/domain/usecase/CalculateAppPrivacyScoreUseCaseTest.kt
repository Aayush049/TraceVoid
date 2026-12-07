package com.aayush.tracevoid.domain.usecase

import app.cash.turbine.test
import com.aayush.tracevoid.domain.model.AppTrafficSummary
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CalculateAppPrivacyScoreUseCaseTest {

    private val telemetryRepository: TelemetryRepository = mockk()
    private val useCase = CalculateAppPrivacyScoreUseCase(telemetryRepository)

    @Test
    fun `CalculateAppPrivacyScoreUseCase - zero blocked trackers - returns score 100 and Grade A`() {
        val profile = useCase.score(
            AppTrafficSummary(
                packageName = "com.example.clean",
                appName = "Clean App",
                totalConnections = 40,
                blockedConnections = 0,
                lastSeenTimestampMs = 1_000L,
            ),
        )

        assertEquals(100, profile.privacyScore)
        assertEquals(PrivacyGrade.A, profile.privacyGrade)
    }

    @Test
    fun `CalculateAppPrivacyScoreUseCase - zero total connections - returns score 100 and Grade A safely`() {
        val profile = useCase.score(
            AppTrafficSummary(
                packageName = "com.example.idle",
                appName = "",
                totalConnections = 0,
                blockedConnections = 0,
                lastSeenTimestampMs = 0L,
            ),
        )

        assertEquals(100, profile.privacyScore)
        assertEquals(PrivacyGrade.A, profile.privacyGrade)
        assertEquals("com.example.idle", profile.appName)
    }

    @Test
    fun `CalculateAppPrivacyScoreUseCase - heavy tracker ratio - assigns Grade F`() {
        val profile = useCase.score(
            AppTrafficSummary(
                packageName = "com.example.adheavy",
                appName = "Ad Heavy",
                totalConnections = 20,
                blockedConnections = 18,
                lastSeenTimestampMs = 2_000L,
            ),
        )

        assertEquals(PrivacyGrade.F, profile.privacyGrade)
        assertEquals(7, profile.privacyScore)
    }

    @Test
    fun `CalculateAppPrivacyScoreUseCase - observe stream - sorts riskiest apps first`() = runTest {
        every { telemetryRepository.observeAppTrafficSummaries() } returns flowOf(
            listOf(
                AppTrafficSummary("com.safe", "Safe", totalConnections = 10, blockedConnections = 0, 100L),
                AppTrafficSummary("com.risky", "Risky", totalConnections = 10, blockedConnections = 8, 200L),
                AppTrafficSummary("com.medium", "Medium", totalConnections = 10, blockedConnections = 3, 150L),
            ),
        )

        useCase().test {
            val ranked = awaitItem()
            assertEquals(listOf("com.risky", "com.medium", "com.safe"), ranked.map { it.packageName })
            awaitComplete()
        }
    }
}
