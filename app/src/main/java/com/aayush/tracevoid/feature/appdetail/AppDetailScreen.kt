package com.aayush.tracevoid.feature.appdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.feature.components.ConnectionRowCard
import com.aayush.tracevoid.feature.components.EmptyTelemetryState
import com.aayush.tracevoid.feature.components.ObsidianCard
import com.aayush.tracevoid.feature.components.PrivacyGradeBadge
import com.aayush.tracevoid.feature.components.SectionHeader
import com.aayush.tracevoid.feature.components.StatusPill
import com.aayush.tracevoid.ui.theme.SurfaceContainerLow
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import com.aayush.tracevoid.ui.theme.VoidBackground

@Composable
fun AppDetailScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AppDetailScreenContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onBlockedOnlyToggle = viewModel::onBlockedOnlyToggle,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreenContent(
    uiState: AppDetailUiState,
    onNavigateBack: () -> Unit,
    onBlockedOnlyToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
            .testTag("app_detail_screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.appName.ifBlank { uiState.packageName },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = uiState.packageName,
                    style = mono.endpoint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            uiState.profile?.let { profile ->
                item {
                    ObsidianCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PrivacyGradeBadge(grade = profile.privacyGrade)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PRIVACY SCORE",
                                    style = mono.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${profile.privacyScore} / 100",
                                    style = mono.metricHero,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${profile.blockedConnections} blocked",
                                    style = mono.domain,
                                    color = if (profile.blockedConnections > 0) tokens.blocked else tokens.safe,
                                )
                                Text(
                                    text = "${profile.totalConnections} total",
                                    style = mono.endpoint,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.categories.isNotEmpty()) {
                item {
                    ObsidianCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            SectionHeader(title = "Category Breakdown")
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                uiState.categories.forEach { stat ->
                                    val (fg, bg) = when (stat.threatLevel) {
                                        ThreatLevel.BLOCKED -> tokens.blocked to tokens.blockedTint
                                        ThreatLevel.SUSPICIOUS -> tokens.warn to tokens.warnTint
                                        ThreatLevel.SAFE -> tokens.safe to tokens.safeTint
                                    }
                                    StatusPill(
                                        text = "${stat.category} (${stat.count})",
                                        foreground = fg,
                                        background = bg,
                                    )
                                }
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
                        title = "Connections",
                        trailing = "${uiState.connections.size}",
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = uiState.blockedOnly,
                        onClick = { onBlockedOnlyToggle(!uiState.blockedOnly) },
                        label = { Text("Blocked only", style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tokens.blockedTint,
                            selectedLabelColor = tokens.blocked,
                            containerColor = SurfaceContainerLow,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uiState.blockedOnly,
                            borderColor = tokens.cardBorder,
                            selectedBorderColor = tokens.blocked.copy(alpha = 0.5f),
                        ),
                    )
                }
            }

            if (uiState.connections.isEmpty()) {
                item {
                    EmptyTelemetryState(
                        title = "No matching connections",
                        subtitle = "Adjust the filter or wait for new traffic from ${uiState.appName}.",
                    )
                }
            } else {
                items(
                    items = uiState.connections,
                    key = { it.id },
                ) { record ->
                    ConnectionRowCard(record = record)
                }
            }
        }
    }
}
