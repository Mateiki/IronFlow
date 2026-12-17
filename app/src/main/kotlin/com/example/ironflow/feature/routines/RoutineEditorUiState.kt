package com.example.ironflow.feature.routines

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.WeightUnit
import com.example.ironflow.domain.progression.ProgressionStatus

sealed interface RoutineEditorUiState {
  data object Loading : RoutineEditorUiState

  /** A divisão não existe (foi apagada): a tela volta para a lista. */
  data object NotFound : RoutineEditorUiState

  /**
   * @property repRangeEnabled "Repetições mínimas e máximas" nos Ajustes: faixa (8–12) ou número fixo (8).
   */
  data class Success(
    val routineName: String,
    val days: List<DayUi>,
    val weightUnit: WeightUnit,
    val repRangeEnabled: Boolean = false,
  ) : RoutineEditorUiState
}

/**
 * Um dia da divisão; [isExpanded] diz se a lista de exercícios dele está aberta na tela.
 * [progress] é nulo com a progressão de carga desligada nos Ajustes.
 */
data class DayUi(
  val id: Long,
  val name: String,
  val exercises: List<RoutineExerciseUi>,
  val isExpanded: Boolean,
  val progress: ProgressionStatus? = null,
) {
  /** Hora de aplicar ou pular um passo; um dia sem exercícios não tem o que progredir. */
  val isProgressionDue: Boolean
    get() = progress?.isDue == true && exercises.isNotEmpty()
}

/**
 * @property suggestedWeights carga +10% sugerida para cada grupo de [target], na mesma ordem, quando o
 *   próximo passo do dia é o de carga; nulo no aquecimento e em grupo sem carga. Vazia nos demais casos.
 */
data class RoutineExerciseUi(
  val id: Long,
  val name: String,
  val target: ExerciseTarget,
  val suggestedWeights: List<Int?> = emptyList(),
)
