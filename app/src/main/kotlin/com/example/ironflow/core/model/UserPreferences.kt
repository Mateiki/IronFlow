package com.example.ironflow.core.model

import com.example.ironflow.core.util.WeightUnit

/**
 * @property customProgression ritmo usado quando [progressionMode] é [ProgressionMode.CUSTOM].
 * @property repRangeEnabled "Repetições mínimas e máximas": ligado, cada grupo de séries mostra e
 *   edita uma faixa (8–12); desligado, um número fixo de repetições (8).
 */
data class UserPreferences(
  val weightUnit: WeightUnit,
  val themeMode: ThemeMode,
  val progressionEnabled: Boolean = false,
  val progressionMode: ProgressionMode = ProgressionMode.NORMAL,
  val customProgression: ProgressionPlan = ProgressionPlan.CUSTOM_DEFAULT,
  val repRangeEnabled: Boolean = false,
) {
  /** Ritmo da progressão para o modo escolhido. */
  val progressionPlan: ProgressionPlan
    get() = progressionMode.planOrNull() ?: customProgression
}

/** Tema do app: segue o sistema por padrão, com opção de forçar claro ou escuro. */
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

/**
 * Modo da progressão de carga (CLAUDE.md §6). O nome da constante é gravado nas preferências: nunca
 * renomeie nem remova uma constante.
 */
enum class ProgressionMode {
  NORMAL,
  INTENSE,

  /** O usuário escolhe os dois números do [ProgressionPlan]. */
  CUSTOM;

  /** Ritmo fixo do modo; nulo em [CUSTOM], que usa o das preferências. */
  fun planOrNull(): ProgressionPlan? =
    when (this) {
      NORMAL -> ProgressionPlan.NORMAL
      INTENSE -> ProgressionPlan.INTENSE
      CUSTOM -> null
    }
}

/**
 * Ritmo de um ciclo de progressão.
 *
 * @property workoutsPerStep treinos do mesmo dia para cada passo (o "intervalo de treinos para
 *   progredir repetição").
 * @property repStepsPerCycle aumentos de +2 repetições antes do passo de carga (o "intervalo de
 *   progressão de repetições para aumento de peso").
 */
data class ProgressionPlan(val workoutsPerStep: Int, val repStepsPerCycle: Int) {
  init {
    require(workoutsPerStep in WORKOUTS_RANGE) { "workoutsPerStep fora do intervalo: $workoutsPerStep" }
    require(repStepsPerCycle in REP_STEPS_RANGE) { "repStepsPerCycle fora do intervalo: $repStepsPerCycle" }
  }

  /** Treinos de um ciclo inteiro, até a carga subir. */
  val workoutsPerCycle: Int
    get() = workoutsPerStep * (repStepsPerCycle + 1)

  companion object {
    val WORKOUTS_RANGE = 1..12
    val REP_STEPS_RANGE = 1..6
    val NORMAL = ProgressionPlan(workoutsPerStep = 3, repStepsPerCycle = 2)
    val INTENSE = ProgressionPlan(workoutsPerStep = 2, repStepsPerCycle = 2)
    val CUSTOM_DEFAULT = NORMAL
  }
}
