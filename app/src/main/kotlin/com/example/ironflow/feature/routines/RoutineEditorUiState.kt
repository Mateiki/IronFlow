package com.example.ironflow.feature.routines

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.WeightUnit

sealed interface RoutineEditorUiState {
  data object Loading : RoutineEditorUiState

  /** A rotina não existe (foi apagada): a tela volta para a lista. */
  data object NotFound : RoutineEditorUiState

  data class Success(
    val routineName: String,
    val days: List<DayUi>,
    val selectedDayIndex: Int,
    val weightUnit: WeightUnit,
  ) : RoutineEditorUiState {
    val selectedDay: DayUi?
      get() = days.getOrNull(selectedDayIndex)
  }
}

data class DayUi(val id: Long, val name: String, val exercises: List<RoutineExerciseUi>)

data class RoutineExerciseUi(val id: Long, val name: String, val target: ExerciseTarget)
