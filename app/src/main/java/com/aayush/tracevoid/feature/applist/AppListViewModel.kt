package com.aayush.tracevoid.feature.applist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aayush.tracevoid.domain.model.AppPrivacyProfile
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.usecase.CalculateAppPrivacyScoreUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Immutable UI state for [AppListScreen].
 */
data class AppListUiState(
    val apps: List<AppPrivacyProfile> = emptyList(),
    val searchQuery: String = "",
    val selectedGrade: PrivacyGrade? = null,
    val totalAppsTracked: Int = 0,
    val riskyAppsCount: Int = 0,
)

@HiltViewModel
class AppListViewModel @Inject constructor(
    calculateAppPrivacyScoreUseCase: CalculateAppPrivacyScoreUseCase,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedGrade = MutableStateFlow<PrivacyGrade?>(null)

    val uiState: StateFlow<AppListUiState> = combine(
        calculateAppPrivacyScoreUseCase(),
        searchQuery,
        selectedGrade,
    ) { allApps, query, gradeFilter ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = allApps.filter { app ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                app.appName.lowercase().contains(normalizedQuery) ||
                app.packageName.lowercase().contains(normalizedQuery)
            val matchesGrade = gradeFilter == null || app.privacyGrade == gradeFilter
            matchesQuery && matchesGrade
        }
        AppListUiState(
            apps = filtered,
            searchQuery = query,
            selectedGrade = gradeFilter,
            totalAppsTracked = allApps.size,
            riskyAppsCount = allApps.count {
                it.privacyGrade == PrivacyGrade.D || it.privacyGrade == PrivacyGrade.F
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppListUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onGradeSelected(grade: PrivacyGrade?) {
        selectedGrade.value = if (selectedGrade.value == grade) null else grade
    }
}
