package com.shoetrack.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shoetrack.domain.model.DashboardSummary
import com.shoetrack.domain.usecase.ObserveDashboardUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    data class Loaded(val summary: DashboardSummary) : DashboardUiState

    data object Error : DashboardUiState
}

class DashboardViewModel(observeDashboard: ObserveDashboardUseCase) : ViewModel() {
    val uiState: StateFlow<DashboardUiState> =
        observeDashboard()
            .map<DashboardSummary, DashboardUiState> { DashboardUiState.Loaded(it) }
            .catch { emit(DashboardUiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardUiState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
