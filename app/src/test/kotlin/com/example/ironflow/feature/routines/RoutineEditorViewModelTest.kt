package com.example.ironflow.feature.routines

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.testing.FakeNameResolver
import com.example.ironflow.testing.FakeRoutineRepository
import com.example.ironflow.testing.FakeUserPreferencesRepository
import com.example.ironflow.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutineEditorViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val repository = FakeRoutineRepository()

  private suspend fun TestScope.createEditor(): RoutineEditorViewModel {
    val id = repository.createRoutine("Push Pull Legs", "A")
    val viewModel =
      RoutineEditorViewModel(id, repository, FakeNameResolver, FakeUserPreferencesRepository())
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    return viewModel
  }

  private val RoutineEditorViewModel.success
    get() = uiState.value as RoutineEditorUiState.Success

  private val RoutineEditorViewModel.expandedNames
    get() = success.days.filter { it.isExpanded }.map { it.name }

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
}
