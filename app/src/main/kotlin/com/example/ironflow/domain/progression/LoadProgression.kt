package com.example.ironflow.domain.progression

import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.util.Weight

/** O que o próximo passo da progressão muda nos exercícios do dia. */
enum class ProgressionStep {
  /** +2 repetições em todos os grupos de séries (menos o aquecimento). */
  REPS,

  /** Repetições voltam ao início do ciclo e a carga sobe 10% (o usuário ajusta para os pesos que tem). */
  WEIGHT,
}

/**
 * Situação de um dia na progressão.
 *
 * @property workoutsDone treinos realizados desde o último passo aplicado ou pulado.
 * @property workoutsNeeded treinos que o plano pede para cada passo.
 * @property repSteps aumentos de repetições já aplicados no ciclo atual.
 */
data class ProgressionStatus(
  val workoutsDone: Int,
  val workoutsNeeded: Int,
  val nextStep: ProgressionStep,
  val repSteps: Int = 0,
) {
  val isDue: Boolean
    get() = workoutsDone >= workoutsNeeded

  /** Quanto as repetições descem no passo de carga: o que o ciclo subiu (10 reps voltam a 6). */
  val repDecrease: Int
    get() = repSteps * LoadProgression.REP_INCREASE
}

/** Um grupo de séries de um exercício da rotina, para a carga confirmada no passo de carga. */
data class SetGroupKey(val routineExerciseId: Long, val groupIndex: Int)

/**
 * Progressão de carga definida pelo dono do app (CLAUDE.md §6). Cada dia da divisão conta os
 * próprios treinos realizados; a cada [ProgressionPlan.workoutsPerStep] treinos sugere um passo:
 * [ProgressionPlan.repStepsPerCycle] passos de +2 repetições e então um de carga +10%, com as
 * repetições de volta ao início do ciclo. Aí o ciclo recomeça.
 *
 * Normal (3 treinos por passo, 2 aumentos): 6 reps nos treinos 1–3, 8 nos 4–6, 10 nos 7–9 e 6 com
 * mais carga nos 10–12. Séries de aquecimento ficam de fora. Kotlin puro; nada aqui é gravado sem o
 * usuário tocar em "Aplicar".
 */
object LoadProgression {
  const val REP_INCREASE = 2
  const val WEIGHT_INCREASE_PERCENT = 10

  fun status(plan: ProgressionPlan, completedWorkouts: Int, state: DayProgression): ProgressionStatus =
    ProgressionStatus(
      workoutsDone = (completedWorkouts - state.baseline).coerceAtLeast(0),
      workoutsNeeded = plan.workoutsPerStep,
      nextStep = if (state.repSteps >= plan.repStepsPerCycle) ProgressionStep.WEIGHT else ProgressionStep.REPS,
      repSteps = state.repSteps,
    )

  /**
   * Novos alvos do dia ao aplicar o passo de [status]. No passo de carga, [weights] traz a carga que
   * o usuário confirmou para cada grupo; um grupo fora de [weights] recebe [suggestedWeight].
   */
  fun applyToTargets(
    status: ProgressionStatus,
    targets: Map<Long, ExerciseTarget>,
    weights: Map<SetGroupKey, Int?> = emptyMap(),
  ): Map<Long, ExerciseTarget> =
    targets.mapValues { (id, target) ->
      target.copy(
        groups =
          target.groups.mapIndexed { index, group ->
            when {
              group.isWarmup -> group
              status.nextStep == ProgressionStep.REPS -> increaseReps(group)
              else -> {
                val key = SetGroupKey(id, index)
                val weight = if (key in weights) weights[key] else group.weightGrams?.let(::suggestedWeight)
                lowerRepsWithWeight(group, status.repDecrease, weight)
              }
            }
          }
      )
    }

  /** +2 repetições: 6 vira 8, e uma faixa 8–12 vira 10–14. */
  fun increaseReps(group: SetGroup): SetGroup {
    val max = SetGroup.REPS_RANGE.last
    return group.copy(
      repsMin = (group.repsMin + REP_INCREASE).coerceAtMost(max),
      repsMax = (group.repsMax + REP_INCREASE).coerceAtMost(max),
    )
  }

  /**
   * Passo de carga: as repetições descem [repDecrease] (10 volta a 6) e a carga passa a ser
   * [weightGrams], que o usuário confirmou ou ajustou a partir de [suggestedWeight].
   */
  fun lowerRepsWithWeight(group: SetGroup, repDecrease: Int, weightGrams: Int?): SetGroup {
    val min = SetGroup.REPS_RANGE.first
    val repsMin = (group.repsMin - repDecrease).coerceAtLeast(min)
    return group.copy(
      repsMin = repsMin,
      repsMax = (group.repsMax - repDecrease).coerceAtLeast(repsMin),
      weightGrams = weightGrams,
    )
  }

  /** Carga +10%, sem arredondar para anilhas: 22 kg vira 24,2 kg e o usuário decide (24 kg). */
  fun suggestedWeight(grams: Int): Int =
    ((grams.toLong() * (100 + WEIGHT_INCREASE_PERCENT) + 50) / 100).toInt().coerceAtMost(Weight.MAX_GRAMS)

  /** Estado depois de aplicar [step] com [completedWorkouts] treinos realizados no dia. */
  fun stateAfterApplying(step: ProgressionStep, state: DayProgression, completedWorkouts: Int): DayProgression =
    DayProgression(
      repSteps = if (step == ProgressionStep.WEIGHT) 0 else state.repSteps + 1,
      baseline = completedWorkouts,
    )

  /** Pular o passo zera a contagem e mantém o ponto do ciclo: o mesmo passo volta depois. */
  fun stateAfterSkipping(state: DayProgression, completedWorkouts: Int): DayProgression =
    state.copy(baseline = completedWorkouts)
}
