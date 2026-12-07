package com.aayush.tracevoid.feature.applist

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aayush.tracevoid.domain.model.AppPrivacyProfile
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.feature.components.EmptyTelemetryState
import com.aayush.tracevoid.feature.components.ObsidianCard
import com.aayush.tracevoid.feature.components.PrivacyGradeBadge
import com.aayush.tracevoid.feature.components.StatusPill
import com.aayush.tracevoid.ui.theme.SurfaceContainer
import com.aayush.tracevoid.ui.theme.SurfaceContainerHigh
import com.aayush.tracevoid.ui.theme.SurfaceContainerLow
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import com.aayush.tracevoid.ui.theme.VoidBackground

@Composable
fun AppListScreen(
    onAppClick: (packageName: String, appName: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    AppListScreenContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onGradeSelected = viewModel::onGradeSelected,
        onAppClick = onAppClick,
        modifier = modifier,
    )
}

@Composable
fun AppListScreenContent(
    uiState: AppListUiState,
    onSearchQueryChange: (String) -> Unit,
    onGradeSelected: (PrivacyGrade?) -> Unit,
    onAppClick: (packageName: String, appName: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
            .testTag("app_list_screen"),
    ) {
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
                        text = "App Privacy Audit",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${uiState.totalAppsTracked} APPS · ${uiState.riskyAppsCount} GRADE D/F",
                        style = mono.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_list_search"),
                placeholder = {
                    Text(
                        text = "Search app or package...",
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
                FilterChip(
                    selected = uiState.selectedGrade == null,
                    onClick = { onGradeSelected(null) },
                    label = { Text("All", style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.cyanContainer,
                        selectedLabelColor = tokens.cyanAccent,
                        containerColor = SurfaceContainerLow,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = uiState.selectedGrade == null,
                        borderColor = tokens.cardBorder,
                        selectedBorderColor = tokens.cyanAccent.copy(alpha = 0.5f),
                    ),
                )
                PrivacyGrade.entries.forEach { grade ->
                    val selected = uiState.selectedGrade == grade
                    FilterChip(
                        selected = selected,
                        onClick = { onGradeSelected(grade) },
                        label = { Text("Grade ${grade.name}", style = mono.badge) },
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
            }
        }

        if (uiState.apps.isEmpty()) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                EmptyTelemetryState(
                    title = "No matching applications",
                    subtitle = "Captured app traffic will be ranked here by blocked tracker volume and privacy grade.",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = uiState.apps,
                    key = { it.packageName },
                ) { app ->
                    AppPrivacyRow(
                        profile = app,
                        onClick = { onAppClick(app.packageName, app.appName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppPrivacyRow(
    profile: AppPrivacyProfile,
    onClick: () -> Unit,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    val trackerRatio = if (profile.totalConnections > 0) {
        (profile.blockedConnections.toFloat() / profile.totalConnections.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedRatio by animateFloatAsState(
        targetValue = trackerRatio,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "app_tracker_ratio",
    )

    ObsidianCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrivacyGradeBadge(grade = profile.privacyGrade)
                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile.appName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (profile.isSystemApp) {
                            Spacer(modifier = Modifier.width(6.dp))
                            StatusPill(
                                text = "SYS",
                                foreground = tokens.neutral,
                                background = tokens.neutralTint,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = profile.packageName,
                        style = mono.endpoint,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${profile.privacyScore}",
                        style = mono.metricMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "SCORE",
                        style = mono.caption,
                        color = tokens.quietOutline,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(SurfaceContainerHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedRatio)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            when (profile.privacyGrade) {
                                PrivacyGrade.A, PrivacyGrade.B -> tokens.safe
                                PrivacyGrade.C -> tokens.warn
                                PrivacyGrade.D, PrivacyGrade.F -> tokens.blocked
                            },
                        ),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${profile.blockedConnections} blocked",
                    style = mono.endpoint,
                    color = if (profile.blockedConnections > 0) tokens.blocked else tokens.safe,
                )
                Text(
                    text = "${profile.totalConnections} total connections",
                    style = mono.endpoint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
