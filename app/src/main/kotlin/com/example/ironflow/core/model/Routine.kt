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

/**
 * Um dia da divisão.
 *
 * @property completedWorkouts quantas vezes este dia foi registrado como treino realizado.
 * @property progression onde o dia está no ciclo da progressão de carga.
 */
data class RoutineDay(
  val id: Long,
  val name: String,
  val exercises: List<RoutineExercise>,
  val completedWorkouts: Int = 0,
  val progression: DayProgression = DayProgression(),
)

/**
 * Estado da progressão de carga de um dia (CLAUDE.md §6).
 *
 * @property repSteps aumentos de repetições já aplicados no ciclo atual (0 a 3); no 3 o próximo
 *   passo é o de carga.
 * @property baseline treinos realizados do dia quando o último passo foi aplicado ou pulado. A
 *   contagem para o próximo passo é `completedWorkouts - baseline`.
 */
data class DayProgression(val repSteps: Int = 0, val baseline: Int = 0)

/** Divisão com os nomes dos dias, para escolher o que foi treinado. */
data class RoutineDayOptions(val routineId: Long, val routineName: String, val days: List<DayOption>)

data class DayOption(val id: Long, val name: String)

/** Exercício dentro de um dia da rotina, com o alvo definido pelo usuário. */
data class RoutineExercise(
  val id: Long,
  val exercise: Exercise,
  val target: ExerciseTarget,
)

/**
 * Alvo de um exercício na rotina: um ou mais grupos de séries, em ordem. Ex.: 1 × 12 com 30 kg de
 * aquecimento e depois 3 × 8 com 60 kg.
 *
 * @property restSeconds descanso entre séries; nulo usa o padrão do app.
 */
data class ExerciseTarget(
  val groups: List<SetGroup> = listOf(SetGroup()),
  val restSeconds: Int? = null,
) {
  init {
    require(groups.size in 1..MAX_GROUPS) { "grupos fora do intervalo: ${groups.size}" }
    require(restSeconds == null || restSeconds in REST_RANGE) { "descanso fora do intervalo" }
  }

  /** Alvo com um único grupo: o formato de antes dos grupos de séries (schema 2). */
  constructor(
    sets: Int,
    repsMin: Int = SetGroup.DEFAULT_REPS_MIN,
    repsMax: Int = SetGroup.DEFAULT_REPS_MAX,
    weightGrams: Int? = null,
    restSeconds: Int? = null,
  ) : this(listOf(SetGroup(sets, repsMin, repsMax, weightGrams)), restSeconds)

  /** Grupos que contam na progressão: o aquecimento fica de fora. */
  val workingGroups: List<SetGroup>
    get() = groups.filterNot { it.isWarmup }

  companion object {
    const val MAX_GROUPS = 10
    val REST_RANGE = 0..900
  }
}

/**
 * Grupo de séries iguais dentro de um exercício: [sets] séries de [repsMin]–[repsMax] repetições com
 * [weightGrams]. Com "Repetições mínimas e máximas" desligado nos Ajustes, a tela mostra e edita só
 * [repsMin] (e ao editar grava mínimo = máximo).
 *
 * @property weightGrams carga em gramas; nulo quando o usuário não definiu.
 * @property isWarmup série de aquecimento: não entra na progressão de carga.
 */
data class SetGroup(
  val sets: Int = DEFAULT_SETS,
  val repsMin: Int = DEFAULT_REPS_MIN,
  val repsMax: Int = DEFAULT_REPS_MAX,
  val weightGrams: Int? = null,
  val isWarmup: Boolean = false,
) {
  init {
    require(sets in SETS_RANGE) { "sets fora do intervalo: $sets" }
    require(repsMin in REPS_RANGE && repsMax in REPS_RANGE) { "reps fora do intervalo" }
    require(repsMin <= repsMax) { "repsMin > repsMax" }
    require(weightGrams == null || weightGrams >= 0) { "carga negativa" }
  }

  companion object {
    const val DEFAULT_SETS = 3
    const val DEFAULT_REPS_MIN = 8
    const val DEFAULT_REPS_MAX = 12
    val SETS_RANGE = 1..20
    val REPS_RANGE = 1..100
  }
}
