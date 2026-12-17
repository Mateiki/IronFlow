package com.example.ironflow.domain.progression

import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.SetGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadProgressionTest {
  @Test
  fun plans_matchTheOwnersRules() {
    assertEquals(ProgressionPlan(workoutsPerStep = 3, repStepsPerCycle = 2), ProgressionPlan.NORMAL)
    assertEquals(ProgressionPlan(workoutsPerStep = 2, repStepsPerCycle = 2), ProgressionPlan.INTENSE)
    assertEquals(9, ProgressionPlan.NORMAL.workoutsPerCycle)
    assertEquals(6, ProgressionPlan.INTENSE.workoutsPerCycle)
  }

  @Test
  fun status_isDueAfterThePlansWorkoutsSinceTheBaseline() {
    val state = DayProgression(repSteps = 0, baseline = 10)
    val normal = LoadProgression.status(ProgressionPlan.NORMAL, completedWorkouts = 12, state)
    assertEquals(2, normal.workoutsDone)
    assertEquals(3, normal.workoutsNeeded)
    assertFalse(normal.isDue)
    assertTrue(LoadProgression.status(ProgressionPlan.NORMAL, 13, state).isDue)

    assertFalse(LoadProgression.status(ProgressionPlan.INTENSE, 11, state).isDue)
    assertTrue(LoadProgression.status(ProgressionPlan.INTENSE, 12, state).isDue)
  }

  @Test
  fun status_neverCountsBelowZero() {
    val status = LoadProgression.status(ProgressionPlan.NORMAL, completedWorkouts = 2, DayProgression(0, baseline = 5))
    assertEquals(0, status.workoutsDone)
  }

  @Test
  fun nextStep_isWeightAfterThePlansRepIncreases() {
    assertEquals(ProgressionStep.REPS, nextStepFor(ProgressionPlan.NORMAL, repSteps = 0))
    assertEquals(ProgressionStep.REPS, nextStepFor(ProgressionPlan.NORMAL, repSteps = 1))
    assertEquals(ProgressionStep.WEIGHT, nextStepFor(ProgressionPlan.NORMAL, repSteps = 2))

    val custom = ProgressionPlan(workoutsPerStep = 4, repStepsPerCycle = 3)
    assertEquals(ProgressionStep.REPS, nextStepFor(custom, repSteps = 2))
    assertEquals(ProgressionStep.WEIGHT, nextStepFor(custom, repSteps = 3))
  }

  /** A tabela Normal do dono do app: 1–3: 6 × 10, 4–6: 8 × 10, 7–9: 10 × 10, 10–12: 6 × 11. */
  @Test
  fun normal_followsTheOwnersTable() {
    assertEquals(
      listOf(Row(1, 6, 10_000), Row(4, 8, 10_000), Row(7, 10, 10_000), Row(10, 6, 11_000), Row(13, 8, 11_000)),
      simulate(ProgressionPlan.NORMAL, rows = 5),
    )
  }

  /** A tabela Intensa: 1–2: 6 × 10, 3–4: 8 × 10, 5–6: 10 × 10, 7–8: 6 × 11. */
  @Test
  fun intense_followsTheOwnersTable() {
    assertEquals(
      listOf(Row(1, 6, 10_000), Row(3, 8, 10_000), Row(5, 10, 10_000), Row(7, 6, 11_000)),
      simulate(ProgressionPlan.INTENSE, rows = 4),
    )
  }

  @Test
  fun custom_usesBothNumbers() {
    // 4 treinos por passo, 3 aumentos: 6, 8, 10, 12 e então 6 com mais carga no treino 17.
    val plan = ProgressionPlan(workoutsPerStep = 4, repStepsPerCycle = 3)
    assertEquals(
      listOf(Row(1, 6, 10_000), Row(5, 8, 10_000), Row(9, 10, 10_000), Row(13, 12, 10_000), Row(17, 6, 11_000)),
      simulate(plan, rows = 5),
    )
  }

  @Test
  fun weightStep_dropsWhatTheCycleAdded() {
    // A faixa também volta ao início: 12–16 depois de 2 aumentos vira 8–12.
    val group = SetGroup(sets = 3, repsMin = 12, repsMax = 16, weightGrams = 60_000)
    val status = ProgressionStatus(workoutsDone = 3, workoutsNeeded = 3, nextStep = ProgressionStep.WEIGHT, repSteps = 2)
    val lowered = LoadProgression.applyToTargets(status, mapOf(1L to ExerciseTarget(listOf(group))))
    assertEquals(SetGroup(sets = 3, repsMin = 8, repsMax = 12, weightGrams = 66_000), lowered.getValue(1L).groups.single())
  }

  @Test
  fun warmupGroups_neverChange() {
    val warmup = SetGroup(sets = 1, repsMin = 12, repsMax = 12, weightGrams = 30_000, isWarmup = true)
    val working = SetGroup(sets = 3, repsMin = 8, repsMax = 8, weightGrams = 60_000)
    val target = ExerciseTarget(listOf(warmup, working))

    val reps = ProgressionStatus(3, 3, ProgressionStep.REPS)
    val afterReps = LoadProgression.applyToTargets(reps, mapOf(7L to target)).getValue(7L)
    assertEquals(listOf(warmup, working.copy(repsMin = 10, repsMax = 10)), afterReps.groups)

    val weight = ProgressionStatus(3, 3, ProgressionStep.WEIGHT, repSteps = 2)
    val afterWeight = LoadProgression.applyToTargets(weight, mapOf(7L to afterReps.copy())).getValue(7L)
    assertEquals(warmup, afterWeight.groups[0])
    assertEquals(SetGroup(sets = 3, repsMin = 6, repsMax = 6, weightGrams = 66_000), afterWeight.groups[1])
  }

  @Test
  fun weightStep_usesTheWeightTheUserConfirmedForEachGroup() {
    val target =
      ExerciseTarget(
        listOf(
          SetGroup(sets = 1, repsMin = 10, repsMax = 10, weightGrams = 70_000),
          SetGroup(sets = 3, repsMin = 10, repsMax = 10, weightGrams = 60_000),
        )
      )
    val status = ProgressionStatus(2, 2, ProgressionStep.WEIGHT, repSteps = 2)
    val result =
      LoadProgression.applyToTargets(
        status,
        mapOf(5L to target),
        weights = mapOf(SetGroupKey(5L, 0) to 77_500, SetGroupKey(5L, 1) to null),
      )
    assertEquals(listOf(77_500, null), result.getValue(5L).groups.map { it.weightGrams })
  }

  @Test
  fun suggestedWeight_isTenPercentMore_withoutRoundingToPlates() {
    assertEquals(24_200, LoadProgression.suggestedWeight(22_000))
    assertEquals(68_750, LoadProgression.suggestedWeight(62_500))
    assertEquals(0, LoadProgression.suggestedWeight(0))
  }

  @Test
  fun repsStayInsideTheAllowedRange() {
    val low = LoadProgression.lowerRepsWithWeight(SetGroup(repsMin = 3, repsMax = 5), repDecrease = 6, weightGrams = null)
    assertEquals(1, low.repsMin)
    assertEquals(1, low.repsMax)

    val high = LoadProgression.increaseReps(SetGroup(repsMin = 99, repsMax = 100))
    assertEquals(100, high.repsMin)
    assertEquals(100, high.repsMax)
  }

  @Test
  fun skipping_resetsTheCountButKeepsTheCycle() {
    val state = DayProgression(repSteps = 2, baseline = 4)
    val skipped = LoadProgression.stateAfterSkipping(state, completedWorkouts = 9)
    assertEquals(DayProgression(repSteps = 2, baseline = 9), skipped)
    assertEquals(ProgressionStep.WEIGHT, LoadProgression.status(ProgressionPlan.NORMAL, 12, skipped).nextStep)
  }

  @Test
  fun applying_movesTheCycleAndTheBaseline() {
    val state = DayProgression(repSteps = 1, baseline = 3)
    assertEquals(DayProgression(2, 6), LoadProgression.stateAfterApplying(ProgressionStep.REPS, state, 6))
    assertEquals(DayProgression(0, 9), LoadProgression.stateAfterApplying(ProgressionStep.WEIGHT, state, 9))
  }

  /** Primeiro treino com cada alvo, as reps e a carga dele. */
  private data class Row(val firstWorkout: Int, val reps: Int, val weightGrams: Int)

  /**
   * Registra treinos um a um e aplica cada passo assim que ele fica pendente, como o usuário que
   * toca em "Aplicar" e aceita a carga sugerida. Começa em 3 × 6 com 10 kg.
   */
  private fun simulate(plan: ProgressionPlan, rows: Int): List<Row> {
    var target = ExerciseTarget(sets = 3, repsMin = 6, repsMax = 6, weightGrams = 10_000)
    var state = DayProgression()
    var workouts = 0
    val result = mutableListOf(Row(1, 6, 10_000))
    while (result.size < rows) {
      workouts++
      val status = LoadProgression.status(plan, workouts, state)
      if (status.isDue) {
        target = LoadProgression.applyToTargets(status, mapOf(0L to target)).getValue(0L)
        state = LoadProgression.stateAfterApplying(status.nextStep, state, workouts)
        val group = target.groups.single()
        result += Row(workouts + 1, group.repsMin, group.weightGrams ?: 0)
      }
    }
    return result
  }

  private fun nextStepFor(plan: ProgressionPlan, repSteps: Int) =
    LoadProgression.status(plan, 0, DayProgression(repSteps = repSteps)).nextStep
}
