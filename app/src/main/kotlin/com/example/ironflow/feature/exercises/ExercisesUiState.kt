package com.example.ironflow.feature.exercises

import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup

sealed interface ExercisesUiState {
  data object Loading : ExercisesUiState

  data class Success(
    val exercises: List<ExerciseItem>,
    /** Grupos que têm ao menos um exercício, para os filtros. */
    val muscleGroups: List<MuscleGroup>,
    val muscleFilter: MuscleGroup?,
    val query: String,
  ) : ExercisesUiState
}

data class ExerciseItem(
  val id: Long,
  val name: String,
  val muscleGroup: MuscleGroup,
  val equipment: Equipment,
  val isCustom: Boolean,
)

/** A mesma lista serve à biblioteca e à escolha de exercício para um dia da rotina. */
sealed interface ExercisesMode {
  data object Library : ExercisesMode

  data class Picker(val dayId: Long) : ExercisesMode
}
