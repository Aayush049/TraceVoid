package com.aayush.tracevoid.feature.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aayush.tracevoid.feature.components.ConnectionRowCard
import com.aayush.tracevoid.feature.components.EmptyTelemetryState
import com.aayush.tracevoid.feature.components.ObsidianCard
import com.aayush.tracevoid.feature.components.SectionHeader
import com.aayush.tracevoid.feature.components.StatusPill
import com.aayush.tracevoid.ui.theme.SurfaceContainerHigh
import com.aayush.tracevoid.ui.theme.SurfaceContainerLow
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import com.aayush.tracevoid.ui.theme.VoidBackground

@Composable
fun DashboardScreen(
    onRequestVpnPermission: () -> Unit,
    onNavigateToLogs: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DashboardEvent.RequestVpnPermission -> onRequestVpnPermission()
            }
        }
    }

    DashboardScreenContent(
        uiState = uiState,
        onShieldToggle = viewModel::onShieldToggle,
        onToggleWarnCategory = viewModel::onToggleWarnCategory,
        onNavigateToLogs = onNavigateToLogs,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreenContent(
    uiState: DashboardUiState,
    onShieldToggle: () -> Unit,
    onToggleWarnCategory: (String, Boolean) -> Unit,
    onNavigateToLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    val animatedTotal by animateIntAsState(
        targetValue = uiState.totalConnections,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "total_connections",
    )
    val animatedBlocked by animateIntAsState(
        targetValue = uiState.blockedTrackers,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "blocked_trackers",
    )
    val animatedRules by animateIntAsState(
        targetValue = uiState.activeRuleCount,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "active_rules",
    )
    val animatedRateFraction by animateFloatAsState(
        targetValue = uiState.blockRatePercent / 100f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "block_rate_bar",
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "TraceVoid",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "ON-DEVICE NETWORK SENTRY",
                        style = mono.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusPill(
                    text = if (uiState.vpnActive) "TUN ACTIVE" else "STANDBY",
                    foreground = if (uiState.vpnActive) tokens.cyanAccent else tokens.neutral,
                    background = if (uiState.vpnActive) tokens.cyanContainer else tokens.neutralTint,
                )
            }
        }

        item {
            QuietHeartbeatShieldCard(
                vpnActive = uiState.vpnActive,
                onToggle = onShieldToggle,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TelemetryMetricCard(
                    label = "PACKETS",
                    value = animatedTotal.toString(),
                    accentColor = tokens.slateIce,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricCard(
                    label = "BLOCKED",
                    value = animatedBlocked.toString(),
                    accentColor = if (animatedBlocked > 0) tokens.blocked else tokens.safe,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            ObsidianCard(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "THREAT INTERCEPTION RATE",
                                style = mono.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${uiState.blockRatePercent}%",
                                style = mono.metricMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "TRIE RULES",
                                style = mono.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$animatedRules${uiState.rulesVersion?.let { " · v$it" } ?: ""}",
                                style = mono.endpoint,
                                color = tokens.cyanAccent,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(SurfaceContainerHigh),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedRateFraction.coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (uiState.blockRatePercent > 0) tokens.blocked else tokens.cyanAccent),
                        )
                    }
                }
            }
        }

        item {
            ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SectionHeader(
                        title = "Warn Category Policy",
                        trailing = "${uiState.blockedWarnCategories.size} blocked",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Toggle optional blocking for tracker categories that may affect embedded widgets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DashboardViewModel.CONFIGURABLE_WARN_CATEGORIES.forEach { category ->
                            val isBlocked = category in uiState.blockedWarnCategories
                            FilterChip(
                                selected = isBlocked,
                                onClick = { onToggleWarnCategory(category, !isBlocked) },
                                label = {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.warnTint,
                                    selectedLabelColor = tokens.warn,
                                    containerColor = SurfaceContainerLow,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isBlocked,
                                    borderColor = tokens.cardBorder,
                                    selectedBorderColor = tokens.warn.copy(alpha = 0.5f),
                                ),
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionHeader(
                    title = "Recent Telemetry",
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "View all",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.cyanAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onNavigateToLogs)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }

        if (uiState.recentConnections.isEmpty()) {
            item {
                EmptyTelemetryState(
                    title = "No packets logged yet",
                    subtitle = "Enable the local shield to begin inspecting outbound DNS and socket traffic on-device.",
                )
            }
        } else {
            items(
                items = uiState.recentConnections,
                key = { it.id },
            ) { record ->
                ConnectionRowCard(record = record)
            }
        }
    }
}

@Composable
private fun QuietHeartbeatShieldCard(
    vpnActive: Boolean,
    onToggle: () -> Unit,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val animateHeartbeat = vpnActive && isStarted
    val pulseFraction = if (animateHeartbeat) {
        val infiniteTransition = rememberInfiniteTransition(label = "quiet_heartbeat")
        val value by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "heartbeat_alpha",
        )
        value
    } else {
        0f
    }

    val borderColor by animateColorAsState(
        targetValue = if (vpnActive) tokens.cyanAccent.copy(alpha = 0.65f) else tokens.cardBorder,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "shield_border_morph",
    )

    val iconTint by animateColorAsState(
        targetValue = if (vpnActive) tokens.cyanAccent else tokens.quietOutline,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "shield_icon_morph",
    )

    ObsidianCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        borderColor = borderColor,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(52.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (vpnActive) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .scale(0.92f + (0.14f * pulseFraction))
                                    .border(
                                        width = 1.dp,
                                        color = tokens.cyanAccent.copy(alpha = 0.35f * (1f - pulseFraction * 0.5f)),
                                        shape = CircleShape,
                                    ),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (vpnActive) tokens.cyanContainer else SurfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (vpnActive) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (vpnActive) {
                                            tokens.safe.copy(alpha = 0.55f + (0.45f * pulseFraction))
                                        } else {
                                            tokens.quietOutline
                                        },
                                    ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (vpnActive) "Shield Active" else "Shield Disarmed",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (vpnActive) {
                                "Local tun0 loopback inspecting DNS & sockets"
                            } else {
                                "Tap below to activate local packet sentry"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onToggle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("shield_toggle_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (vpnActive) SurfaceContainerHigh else tokens.cyanAccent,
                    contentColor = if (vpnActive) MaterialTheme.colorScheme.onSurface else VoidBackground,
                ),
            ) {
                Text(
                    text = if (vpnActive) "STOP LOCAL SENTRY" else "ENABLE LOCAL SENTRY",
                    style = mono.badge.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun TelemetryMetricCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val mono = TraceVoidThemeTokens.mono
    ObsidianCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = mono.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = mono.metricHero,
                color = accentColor,
            )
        }
    }
}
