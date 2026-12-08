package com.example.ironflow.feature.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.model.RoutineSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RoutinesViewModel @Inject constructor(private val routineRepository: RoutineRepository) :
  ViewModel() {
  val uiState: StateFlow<RoutinesUiState> =
    routineRepository
      .observeRoutineSummaries()
      .map<List<RoutineSummary>, RoutinesUiState>(RoutinesUiState::Success)
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutinesUiState.Loading)

  /** Cria a rotina com o dia "A" e chama [onCreated] com o ID para abrir o editor. */
  fun createRoutine(name: String, onCreated: (Long) -> Unit) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      onCreated(routineRepository.createRoutine(trimmed, firstDayName = suggestedDayName(0)))
    }
  }
}
