package com.example.ironflow.feature.routines

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.domain.progression.ProgressionStep
import com.example.ironflow.domain.progression.SetGroupKey
import com.example.ironflow.domain.sharecode.ShareCodeCodec
import com.example.ironflow.domain.sharecode.ShareCodeResult
import com.example.ironflow.domain.sharecode.ShareCodeSamples
import com.example.ironflow.testing.FakeNameResolver
import com.example.ironflow.testing.FakeRoutineRepository
import com.example.ironflow.testing.FakeRoutineShareRepository
import com.example.ironflow.testing.FakeUserPreferencesRepository
import com.example.ironflow.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineEditorViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeRoutineRepository()

  private val preferences = FakeUserPreferencesRepository()

  private val shareRepository = FakeRoutineShareRepository()

  private suspend fun TestScope.createEditor(): RoutineEditorViewModel {
    val id = repository.createRoutine("Push Pull Legs", "A")
    val viewModel =
      RoutineEditorViewModel(id, repository, FakeNameResolver, shareRepository, preferences)
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    return viewModel
  }

  private val RoutineEditorViewModel.success
    get() = uiState.value as RoutineEditorUiState.Success

  private val RoutineEditorViewModel.expandedNames
    get() = success.days.filter { it.isExpanded }.map { it.name }

  @Test
  fun share_opensWithTheCodeOfThisSplit_andClosesOnDismiss() = runTest {
    val viewModel = createEditor()
    shareRepository.plans[1L] = ShareCodeSamples.plan
    assertNull(viewModel.shareCode.value)

    viewModel.share()
    val code = viewModel.shareCode.value
    assertEquals(ShareCodeResult.Success(ShareCodeSamples.plan), code?.let(ShareCodeCodec::decode))

    viewModel.dismissShare()
    assertNull(viewModel.shareCode.value)
  }

  @Test
  fun firstDayIsExpandedByDefault() = runTest {
    val viewModel = createEditor()
    assertEquals("Push Pull Legs", viewModel.success.routineName)
    assertEquals(listOf("A"), viewModel.expandedNames)
    assertEquals("B", viewModel.nextDayName)
  }

  @Test
  fun toggleDay_collapsesAndExpandsOnlyThatDay() = runTest {
    val viewModel = createEditor()
    viewModel.addDay("B")
    val (dayA, dayB) = viewModel.success.days

    viewModel.toggleDay(dayA.id)
    assertEquals(listOf("B"), viewModel.expandedNames)

    viewModel.toggleDay(dayB.id)
    assertEquals(emptyList<String>(), viewModel.expandedNames)

    viewModel.toggleDay(dayA.id)
    assertEquals(listOf("A"), viewModel.expandedNames)
  }

  @Test
  fun addDay_opensTheNewDayAndKeepsTheOthers() = runTest {
    val viewModel = createEditor()
    viewModel.addDay("B")
    assertEquals(listOf("A", "B"), viewModel.success.days.map { it.name })
    assertEquals(listOf("A", "B"), viewModel.expandedNames)
    assertEquals("C", viewModel.nextDayName)
  }

  @Test
  fun deleteDay_keepsTheStateOfTheOtherDays() = runTest {
    val viewModel = createEditor()
    viewModel.addDay("B")
    viewModel.addDay("C")
    val (dayA, dayB, dayC) = viewModel.success.days
    viewModel.toggleDay(dayB.id)

    viewModel.deleteDay(dayA.id)

    assertEquals(listOf("B", "C"), viewModel.success.days.map { it.name })
    assertEquals(listOf("C"), viewModel.expandedNames)
    assertEquals(dayC.id, viewModel.success.days.last().id)
  }

  @Test
  fun exercisesShowResolvedNameAndUpdatedTarget() = runTest {
    val viewModel = createEditor()
    val dayId = viewModel.success.days.single().id
    val routineExerciseId = requireNotNull(repository.addExercise(dayId, exerciseId = 7))
    val target = ExerciseTarget(sets = 4, repsMin = 6, repsMax = 8, weightGrams = 80_000, restSeconds = 120)

    viewModel.updateTarget(routineExerciseId, target)

    val exercise = viewModel.success.days.single().exercises.single()
    assertEquals("Ex 7", exercise.name)
    assertEquals(target, exercise.target)
  }

  @Test
  fun moveExercise_reordersWithinDay() = runTest {
    val viewModel = createEditor()
    val dayId = viewModel.success.days.single().id
    val first = requireNotNull(repository.addExercise(dayId, 1))
    repository.addExercise(dayId, 2)
    repository.addExercise(dayId, 3)

    viewModel.moveExercise(first, 2)

    assertEquals(listOf("Ex 2", "Ex 3", "Ex 1"), viewModel.success.days.single().exercises.map { it.name })
  }

  @Test
  fun moveDay_reordersDaysAndKeepsExpansion() = runTest {
    val viewModel = createEditor()
    viewModel.addDay("B")
    viewModel.addDay("C")
    val dayC = viewModel.success.days.last().id

    viewModel.moveDay(dayC, 0)

    val days = viewModel.success.days
    assertEquals(listOf("C", "A", "B"), days.map { it.name })
    // C acabou de ser criado (aberto) e A é o primeiro dia (aberto): mover não muda isso.
    assertEquals(listOf(true, true, true), days.map { it.isExpanded })
  }

  @Test
  fun deleteRoutine_switchesToNotFound() = runTest {
    val viewModel = createEditor()
    viewModel.deleteRoutine()
    assertEquals(RoutineEditorUiState.NotFound, viewModel.uiState.value)
  }

  /**
   * Divisão com o dia A e um exercício com 1 × 12 de aquecimento (30 kg) e 3 × 8–12 com 60 kg;
   * progressão Normal ligada (3 treinos por passo, 2 aumentos por ciclo).
   */
  private suspend fun TestScope.createEditorWithProgression(): Pair<RoutineEditorViewModel, Long> {
    preferences.setProgressionEnabled(true)
    preferences.setProgressionMode(ProgressionMode.NORMAL)
    val viewModel = createEditor()
    val day = viewModel.success.days.single()
    val exerciseId = repository.addExercise(day.id, 1)!!
    repository.updateTarget(exerciseId, ExerciseTarget(listOf(Warmup, SetGroup(3, 8, 12, 60_000))))
    return viewModel to day.id
  }

  private val Warmup = SetGroup(sets = 1, repsMin = 12, repsMax = 12, weightGrams = 30_000, isWarmup = true)

  private val RoutineEditorViewModel.firstTarget
    get() = success.days.single().exercises.single().target

  /** O grupo de trabalho do exercício (o segundo; o primeiro é o aquecimento). */
  private val RoutineEditorViewModel.working
    get() = firstTarget.groups[1]

  @Test
  fun progressionOff_showsNoProgress() = runTest {
    val viewModel = createEditor()
    assertNull(viewModel.success.days.single().progress)
  }

  @Test
  fun progression_isDueAfter3WorkoutsInNormal() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()

    repository.setCompletedWorkouts(dayId, 2)
    assertFalse(viewModel.success.days.single().isProgressionDue)
    assertEquals(2, viewModel.success.days.single().progress?.workoutsDone)

    repository.setCompletedWorkouts(dayId, 3)
    assertTrue(viewModel.success.days.single().isProgressionDue)
  }

  @Test
  fun intenseMode_isDueAfter2Workouts() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()
    preferences.setProgressionMode(ProgressionMode.INTENSE)
    repository.setCompletedWorkouts(dayId, 2)
    assertTrue(viewModel.success.days.single().isProgressionDue)
  }

  @Test
  fun customMode_usesTheUsersPlan() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()
    preferences.setProgressionMode(ProgressionMode.CUSTOM)
    preferences.setCustomProgression(ProgressionPlan(workoutsPerStep = 5, repStepsPerCycle = 1))

    repository.setCompletedWorkouts(dayId, 4)
    assertFalse(viewModel.success.days.single().isProgressionDue)
    repository.setCompletedWorkouts(dayId, 5)
    viewModel.applyProgression(dayId)

    // Um aumento por ciclo: o próximo passo já é o de carga.
    repository.setCompletedWorkouts(dayId, 10)
    assertEquals(ProgressionStep.WEIGHT, viewModel.success.days.single().progress?.nextStep)
  }

  @Test
  fun repRangeSetting_reachesTheUiState() = runTest {
    val viewModel = createEditor()
    assertFalse(viewModel.success.repRangeEnabled)
    preferences.setRepRangeEnabled(true)
    assertTrue(viewModel.success.repRangeEnabled)
  }

  @Test
  fun applyRepStep_raisesWorkingSetsOnlyAndRestartsTheCount() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()
    repository.setCompletedWorkouts(dayId, 3)

    viewModel.applyProgression(dayId)

    assertEquals(Warmup, viewModel.firstTarget.groups[0])
    assertEquals(10 to 14, viewModel.working.repsMin to viewModel.working.repsMax)
    assertEquals(60_000, viewModel.working.weightGrams)
    val progress = viewModel.success.days.single().progress!!
    assertEquals(0, progress.workoutsDone)
    assertEquals(1, progress.repSteps)
  }

  @Test
  fun weightStep_suggestsTenPercentAndUsesTheConfirmedWeight() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()
    var workouts = 0
    repeat(2) {
      workouts += 3
      repository.setCompletedWorkouts(dayId, workouts)
      viewModel.applyProgression(dayId)
    }
    assertEquals(12 to 16, viewModel.working.repsMin to viewModel.working.repsMax)

    repository.setCompletedWorkouts(dayId, workouts + 3)
    val day = viewModel.success.days.single()
    assertEquals(ProgressionStep.WEIGHT, day.progress?.nextStep)
    assertEquals(4, day.progress?.repDecrease)
    // Sem sugestão para o aquecimento: ele não muda.
    assertEquals(listOf(null, 66_000), day.exercises.single().suggestedWeights)

    // O usuário troca os 66 kg sugeridos pelos 65 kg que tem.
    val exerciseId = day.exercises.single().id
    viewModel.applyProgression(dayId, mapOf(SetGroupKey(exerciseId, 1) to 65_000))

    assertEquals(Warmup, viewModel.firstTarget.groups[0])
    assertEquals(8 to 12, viewModel.working.repsMin to viewModel.working.repsMax)
    assertEquals(65_000, viewModel.working.weightGrams)
    assertEquals(ProgressionStep.REPS, viewModel.success.days.single().progress?.nextStep)
  }

  @Test
  fun skip_keepsTargetsAndRestartsTheCount() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()
    repository.setCompletedWorkouts(dayId, 3)

    viewModel.skipProgression(dayId)

    assertEquals(8 to 12, viewModel.working.repsMin to viewModel.working.repsMax)
    assertFalse(viewModel.success.days.single().isProgressionDue)
    assertEquals(ProgressionStep.REPS, viewModel.success.days.single().progress?.nextStep)
  }

  @Test
  fun applyIsIgnoredWhenNotDue() = runTest {
    val (viewModel, dayId) = createEditorWithProgression()
    repository.setCompletedWorkouts(dayId, 2)
    viewModel.applyProgression(dayId)
    assertEquals(8 to 12, viewModel.working.repsMin to viewModel.working.repsMax)
  }
}
