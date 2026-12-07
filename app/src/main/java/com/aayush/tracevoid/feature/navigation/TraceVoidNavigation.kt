package com.aayush.tracevoid.feature.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aayush.tracevoid.feature.appdetail.AppDetailScreen
import com.aayush.tracevoid.feature.applist.AppListScreen
import com.aayush.tracevoid.feature.dashboard.DashboardScreen
import com.aayush.tracevoid.feature.dashboard.DashboardViewModel
import com.aayush.tracevoid.feature.logs.LiveLogsScreen
import com.aayush.tracevoid.ui.theme.SurfaceContainerLow
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import com.aayush.tracevoid.ui.theme.VoidBackground
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object AppListRoute

@Serializable
data object LiveLogsRoute

@Serializable
data class AppDetailRoute(
    val packageName: String,
    val appName: String,
)

private data class TopLevelDestination(
    val label: String,
    val icon: ImageVector,
    val route: Any,
    val isSelected: (androidx.navigation.NavDestination) -> Boolean,
)

@Composable
fun TraceVoidNavHost(
    vpnPermissionGrantedEvents: SharedFlow<Unit>,
    onRequestVpnPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val tokens = TraceVoidThemeTokens.colors
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val topLevelDestinations = listOf(
        TopLevelDestination(
            label = "Shield",
            icon = Icons.Rounded.Shield,
            route = DashboardRoute,
            isSelected = { dest -> dest.hierarchy.any { it.hasRoute<DashboardRoute>() } },
        ),
        TopLevelDestination(
            label = "Apps",
            icon = Icons.Rounded.Apps,
            route = AppListRoute,
            isSelected = { dest ->
                dest.hierarchy.any { it.hasRoute<AppListRoute>() || it.hasRoute<AppDetailRoute>() }
            },
        ),
        TopLevelDestination(
            label = "Logs",
            icon = Icons.AutoMirrored.Rounded.ListAlt,
            route = LiveLogsRoute,
            isSelected = { dest -> dest.hierarchy.any { it.hasRoute<LiveLogsRoute>() } },
        ),
    )

    val showBottomBar = currentDestination?.hasRoute<AppDetailRoute>() != true

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = VoidBackground,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = tokens.cardBorder, thickness = 1.dp)
                    NavigationBar(
                        containerColor = SurfaceContainerLow,
                        tonalElevation = 0.dp,
                    ) {
                        topLevelDestinations.forEach { item ->
                            val selected = currentDestination?.let(item.isSelected) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = tokens.cyanAccent,
                                    selectedTextColor = tokens.cyanAccent,
                                    indicatorColor = tokens.cyanContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
            },
            exitTransition = {
                fadeOut(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing))
            },
        ) {
            composable<DashboardRoute> {
                val dashboardViewModel: DashboardViewModel = hiltViewModel()
                LaunchedEffect(vpnPermissionGrantedEvents) {
                    vpnPermissionGrantedEvents.collect {
                        dashboardViewModel.onVpnPermissionGranted()
                    }
                }
                DashboardScreen(
                    viewModel = dashboardViewModel,
                    onRequestVpnPermission = onRequestVpnPermission,
                    onNavigateToLogs = {
                        navController.navigate(LiveLogsRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            composable<AppListRoute> {
                AppListScreen(
                    onAppClick = { packageName, appName ->
                        navController.navigate(AppDetailRoute(packageName = packageName, appName = appName))
                    },
                )
            }

            composable<AppDetailRoute>(
                enterTransition = {
                    fadeIn(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)) +
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                            initialOffset = { (it * 0.08f).toInt() },
                        )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)) +
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                            targetOffset = { (it * 0.08f).toInt() },
                        )
                },
            ) {
                AppDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }

            composable<LiveLogsRoute> {
                LiveLogsScreen()
            }
        }
    }
}
