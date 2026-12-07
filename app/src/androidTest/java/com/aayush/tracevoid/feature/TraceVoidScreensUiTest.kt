package com.aayush.tracevoid.feature

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aayush.tracevoid.domain.model.AppPrivacyProfile
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.feature.appdetail.AppDetailScreenContent
import com.aayush.tracevoid.feature.appdetail.AppDetailUiState
import com.aayush.tracevoid.feature.appdetail.CategoryBreakdown
import com.aayush.tracevoid.feature.applist.AppListScreenContent
import com.aayush.tracevoid.feature.applist.AppListUiState
import com.aayush.tracevoid.feature.dashboard.DashboardScreenContent
import com.aayush.tracevoid.feature.dashboard.DashboardUiState
import com.aayush.tracevoid.feature.logs.LiveLogsScreenContent
import com.aayush.tracevoid.feature.logs.LiveLogsUiState
import com.aayush.tracevoid.feature.splash.VoidConvergenceSplash
import com.aayush.tracevoid.ui.theme.TraceVoidTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TraceVoidScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleRecord = ConnectionRecord(
        id = 1L,
        timestampMs = 1_700_000_000_000L,
        packageName = "com.example.shop",
        appName = "ShopApp",
        destinationIp = "198.51.100.2",
        destinationPort = 53,
        domain = "ads.doubleclick.net",
        protocol = "UDP",
        trackerCategory = "Advertising",
        isBlocked = true,
        threatLevel = ThreatLevel.BLOCKED,
        bytesTransferred = 84,
    )

    @Test
    fun dashboardScreen_displaysMetricsAndHandlesToggle() {
        var toggled = false
        composeRule.setContent {
            TraceVoidTheme {
                DashboardScreenContent(
                    uiState = DashboardUiState(
                        vpnActive = false,
                        totalConnections = 42,
                        blockedTrackers = 12,
                        blockRatePercent = 28,
                        activeRuleCount = 432,
                        rulesVersion = "2026.12",
                        recentConnections = listOf(sampleRecord),
                    ),
                    onShieldToggle = { toggled = true },
                    onToggleWarnCategory = { _, _ -> },
                    onNavigateToLogs = {},
                )
            }
        }

        composeRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Shield Disarmed").assertIsDisplayed()
        composeRule.onNodeWithText("42").assertIsDisplayed()
        composeRule.onNodeWithText("12").assertIsDisplayed()
        composeRule.onNodeWithTag("shield_toggle_button").performClick()
        assertTrue(toggled)
    }

    @Test
    fun appListScreen_displaysRankedAppsAndInvokesClick() {
        var clickedPkg = ""
        composeRule.setContent {
            TraceVoidTheme {
                AppListScreenContent(
                    uiState = AppListUiState(
                        apps = listOf(
                            AppPrivacyProfile(
                                packageName = "com.example.shop",
                                appName = "ShopApp",
                                totalConnections = 40,
                                blockedConnections = 18,
                                privacyScore = 38,
                                privacyGrade = PrivacyGrade.F,
                                lastSeenTimestampMs = 1_000L,
                            ),
                        ),
                        totalAppsTracked = 1,
                        riskyAppsCount = 1,
                    ),
                    onSearchQueryChange = {},
                    onGradeSelected = {},
                    onAppClick = { pkg, _ -> clickedPkg = pkg },
                )
            }
        }

        composeRule.onNodeWithTag("app_list_screen").assertIsDisplayed()
        composeRule.onNodeWithText("ShopApp").assertIsDisplayed()
        composeRule.onNodeWithText("F").assertIsDisplayed()
        composeRule.onNodeWithText("ShopApp").performClick()
        assertEquals("com.example.shop", clickedPkg)
    }

    @Test
    fun appDetailScreen_displaysBreakdownAndConnections() {
        composeRule.setContent {
            TraceVoidTheme {
                AppDetailScreenContent(
                    uiState = AppDetailUiState(
                        packageName = "com.example.shop",
                        appName = "ShopApp",
                        profile = AppPrivacyProfile(
                            packageName = "com.example.shop",
                            appName = "ShopApp",
                            totalConnections = 40,
                            blockedConnections = 18,
                            privacyScore = 38,
                            privacyGrade = PrivacyGrade.F,
                            lastSeenTimestampMs = 1_000L,
                        ),
                        connections = listOf(sampleRecord),
                        categories = listOf(
                            CategoryBreakdown("Advertising", 18, ThreatLevel.BLOCKED),
                        ),
                    ),
                    onNavigateBack = {},
                    onBlockedOnlyToggle = {},
                )
            }
        }

        composeRule.onNodeWithTag("app_detail_screen").assertIsDisplayed()
        composeRule.onNodeWithText("38 / 100").assertIsDisplayed()
        composeRule.onNodeWithText("Advertising (18)").assertIsDisplayed()
        composeRule.onNodeWithText("ads.doubleclick.net").assertIsDisplayed()
    }

    @Test
    fun liveLogsScreen_displaysLogsAndExpandsDetailsOnTap() {
        composeRule.setContent {
            TraceVoidTheme {
                LiveLogsScreenContent(
                    uiState = LiveLogsUiState(
                        logs = listOf(sampleRecord),
                        totalShown = 1,
                    ),
                    onSearchQueryChange = {},
                    onThreatFilterSelected = {},
                    onClearLogs = {},
                )
            }
        }

        composeRule.onNodeWithTag("live_logs_screen").assertIsDisplayed()
        composeRule.onNodeWithText("ads.doubleclick.net").assertIsDisplayed()
        composeRule.onNodeWithText("ads.doubleclick.net").performClick()
        composeRule.onNodeWithText("198.51.100.2:53").assertIsDisplayed()
    }

    @Test
    fun voidConvergenceSplash_rendersWordmarkAndCompletes() {
        var finished = false
        composeRule.setContent {
            TraceVoidTheme {
                VoidConvergenceSplash(
                    onSplashFinished = { finished = true },
                )
            }
        }

        composeRule.onNodeWithTag("void_convergence_splash").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(1_500L)
        composeRule.waitForIdle()
        assertTrue(finished)
    }
}
