package com.aayush.tracevoid.feature.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.domain.usecase.ClearLogsUseCase
import com.aayush.tracevoid.domain.usecase.SearchLogsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Immutable UI state for [LiveLogsScreen].
 */
data class LiveLogsUiState(
    val logs: List<ConnectionRecord> = emptyList(),
    val searchQuery: String = "",
    val selectedThreat: ThreatLevel? = null,
    val totalShown: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LiveLogsViewModel @Inject constructor(
    private val searchLogsUseCase: SearchLogsUseCase,
    private val clearLogsUseCase: ClearLogsUseCase,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedThreat = MutableStateFlow<ThreatLevel?>(null)

    private val filteredLogs = combine(searchQuery, selectedThreat) { query, threat ->
        query to threat
    }.flatMapLatest { (query, threat) ->
        searchLogsUseCase(
            query = query,
            blockedOnly = threat == ThreatLevel.BLOCKED,
            threatFilter = threat,
        )
    }

    val uiState: StateFlow<LiveLogsUiState> = combine(
        filteredLogs,
        searchQuery,
        selectedThreat,
    ) { logs, query, threat ->
        LiveLogsUiState(
            logs = logs,
            searchQuery = query,
            selectedThreat = threat,
            totalShown = logs.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LiveLogsUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onThreatFilterSelected(threat: ThreatLevel?) {
        selectedThreat.value = if (selectedThreat.value == threat) null else threat
    }

    fun onClearLogs() {
        viewModelScope.launch {
            clearLogsUseCase()
        }
    }
}
