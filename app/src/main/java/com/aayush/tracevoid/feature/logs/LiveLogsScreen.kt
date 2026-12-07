package com.aayush.tracevoid.feature.logs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.feature.components.ConnectionRowCard
import com.aayush.tracevoid.feature.components.EmptyTelemetryState
import com.aayush.tracevoid.ui.theme.SurfaceContainer
import com.aayush.tracevoid.ui.theme.SurfaceContainerHigh
import com.aayush.tracevoid.ui.theme.SurfaceContainerLow
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import com.aayush.tracevoid.ui.theme.VoidBackground
import kotlinx.coroutines.launch

@Composable
fun LiveLogsScreen(
    modifier: Modifier = Modifier,
    viewModel: LiveLogsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LiveLogsScreenContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onThreatFilterSelected = viewModel::onThreatFilterSelected,
        onClearLogs = viewModel::onClearLogs,
        modifier = modifier,
    )
}

@Composable
fun LiveLogsScreenContent(
    uiState: LiveLogsUiState,
    onSearchQueryChange: (String) -> Unit,
    onThreatFilterSelected: (ThreatLevel?) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    var highestSeenId by remember { mutableLongStateOf(0L) }
    var previousTopId by remember { mutableLongStateOf(0L) }
    var pendingNewCount by remember { mutableIntStateOf(0) }

    val topId = uiState.logs.firstOrNull()?.id ?: 0L
    LaunchedEffect(topId, isScrolled) {
        if (topId == 0L) {
            highestSeenId = 0L
            previousTopId = 0L
            pendingNewCount = 0
        } else if (previousTopId == 0L) {
            highestSeenId = topId
            previousTopId = topId
        } else if (topId > previousTopId) {
            val newlyArrived = uiState.logs.count { it.id > previousTopId }
            if (isScrolled) {
                pendingNewCount += newlyArrived
            } else {
                pendingNewCount = 0
            }
            highestSeenId = previousTopId
            previousTopId = topId
        }
    }

    LaunchedEffect(isScrolled) {
        if (!isScrolled) {
            pendingNewCount = 0
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
            .testTag("live_logs_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Live Packet Stream",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${uiState.totalShown} EVENTS VISIBLE",
                            style = mono.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("clear_logs_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear logs",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logs_search_field"),
                    placeholder = {
                        Text(
                            text = "Filter by domain, app, package, or IP...",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = tokens.quietOutline,
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceContainer,
                        unfocusedContainerColor = SurfaceContainer,
                        focusedBorderColor = tokens.cyanAccent,
                        unfocusedBorderColor = tokens.cardBorder,
                    ),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThreatFilterChip(
                        label = "All",
                        selected = uiState.selectedThreat == null,
                        onClick = { onThreatFilterSelected(null) },
                    )
                    ThreatFilterChip(
                        label = "Blocked",
                        selected = uiState.selectedThreat == ThreatLevel.BLOCKED,
                        onClick = { onThreatFilterSelected(ThreatLevel.BLOCKED) },
                    )
                    ThreatFilterChip(
                        label = "Suspicious",
                        selected = uiState.selectedThreat == ThreatLevel.SUSPICIOUS,
                        onClick = { onThreatFilterSelected(ThreatLevel.SUSPICIOUS) },
                    )
                    ThreatFilterChip(
                        label = "Safe",
                        selected = uiState.selectedThreat == ThreatLevel.SAFE,
                        onClick = { onThreatFilterSelected(ThreatLevel.SAFE) },
                    )
                }
            }

            if (uiState.logs.isEmpty()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    EmptyTelemetryState(
                        title = "No captured events",
                        subtitle = "Matched DNS queries and outbound connections will stream here in real time.",
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = uiState.logs,
                        key = { it.id },
                    ) { record ->
                        val isFreshBlocked = record.isBlocked && highestSeenId > 0L && record.id > highestSeenId
                        ConnectionRowCard(
                            record = record,
                            isFreshBlocked = isFreshBlocked,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isScrolled && pendingNewCount > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp),
        ) {
            Surface(
                onClick = {
                    pendingNewCount = 0
                    coroutineScope.launch { listState.animateScrollToItem(0) }
                },
                shape = RoundedCornerShape(20.dp),
                color = SurfaceContainerHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, tokens.cyanAccent.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = tokens.cyanAccent,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Paused · $pendingNewCount new",
                        style = mono.badge,
                        color = tokens.cyanAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThreatFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = TraceVoidThemeTokens.colors
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = tokens.cyanContainer,
            selectedLabelColor = tokens.cyanAccent,
            containerColor = SurfaceContainerLow,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = tokens.cardBorder,
            selectedBorderColor = tokens.cyanAccent.copy(alpha = 0.5f),
        ),
    )
}
