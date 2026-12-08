package com.example.ironflow.feature.routines

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.WeightUnit

sealed interface RoutineEditorUiState {
  data object Loading : RoutineEditorUiState

  /** A divisão não existe (foi apagada): a tela volta para a lista. */
  data object NotFound : RoutineEditorUiState

  data class Success(
    val routineName: String,
    val days: List<DayUi>,
    val weightUnit: WeightUnit,
  ) : RoutineEditorUiState
}

/** Um dia da divisão; [isExpanded] diz se a lista de exercícios dele está aberta na tela. */
data class DayUi(
  val id: Long,
  val name: String,
  val exercises: List<RoutineExerciseUi>,
  val isExpanded: Boolean,
)

data class RoutineExerciseUi(val id: Long, val name: String, val target: ExerciseTarget)
