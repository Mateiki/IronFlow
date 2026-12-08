package com.example.ironflow.feature.routines

import com.example.ironflow.core.model.RoutineSummary

sealed interface RoutinesUiState {
  data object Loading : RoutinesUiState

  data class Success(val routines: List<RoutineSummary>) : RoutinesUiState
}
