package com.example.ironflow.core.model

/** Resumo de uma rotina para listagens. */
data class RoutineSummary(
  val id: Long,
  val name: String,
  val dayCount: Int,
  val exerciseCount: Int,
)

/** Plano de treino completo, com os dias (A/B/C…) em ordem. */
data class Routine(
  val id: Long,
  val name: String,
  val days: List<RoutineDay>,
)

data class RoutineDay(
  val id: Long,
  val name: String,
  val exercises: List<RoutineExercise>,
)

/** Exercício dentro de um dia da rotina, com o alvo definido pelo usuário. */
data class RoutineExercise(
  val id: Long,
  val exercise: Exercise,
  val target: ExerciseTarget,
)

/**
 * Alvo de um exercício na rotina.
 *
 * @property weightGrams carga alvo em gramas; nulo quando o usuário não definiu.
 * @property restSeconds descanso entre séries; nulo usa o padrão do app.
 */
data class ExerciseTarget(
  val sets: Int = DEFAULT_SETS,
  val repsMin: Int = DEFAULT_REPS_MIN,
  val repsMax: Int = DEFAULT_REPS_MAX,
  val weightGrams: Int? = null,
  val restSeconds: Int? = null,
) {
  init {
    require(sets in SETS_RANGE) { "sets fora do intervalo: $sets" }
    require(repsMin in REPS_RANGE && repsMax in REPS_RANGE) { "reps fora do intervalo" }
    require(repsMin <= repsMax) { "repsMin > repsMax" }
    require(weightGrams == null || weightGrams >= 0) { "carga negativa" }
    require(restSeconds == null || restSeconds in REST_RANGE) { "descanso fora do intervalo" }
  }

  companion object {
    const val DEFAULT_SETS = 3
    const val DEFAULT_REPS_MIN = 8
    const val DEFAULT_REPS_MAX = 12
    val SETS_RANGE = 1..20
    val REPS_RANGE = 1..100
    val REST_RANGE = 0..900
  }
}
