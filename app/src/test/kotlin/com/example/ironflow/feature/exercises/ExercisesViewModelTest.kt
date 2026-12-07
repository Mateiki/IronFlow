package com.example.ironflow.feature.exercises

import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.testing.FakeExerciseRepository
import com.example.ironflow.testing.FakeNameResolver
import com.example.ironflow.testing.FakeRoutineRepository
import com.example.ironflow.testing.MainDispatcherRule
import com.example.ironflow.testing.customExercise
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExercisesViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val exerciseRepository =
    FakeExerciseRepository(
      listOf(
        customExercise(1, "Supino reto", MuscleGroup.CHEST),
        customExercise(2, "Agachamento búlgaro", MuscleGroup.QUADRICEPS),
        customExercise(3, "Tríceps francês", MuscleGroup.TRICEPS),
        customExercise(4, "Crucifixo", MuscleGroup.CHEST),
      )
    )
  private val routineRepository = FakeRoutineRepository()
  // lazy: o viewModelScope precisa ser criado depois do MainDispatcherRule.
  private val viewModel by lazy { ExercisesViewModel(exerciseRepository, routineRepository, FakeNameResolver) }

  private fun TestScope.collectState() {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
  }

  private val names: List<String>
    get() = (viewModel.uiState.value as ExercisesUiState.Success).exercises.map { it.name }

  @Test
  fun listsAllSortedByName() = runTest {
    collectState()
    assertEquals(listOf("Agachamento búlgaro", "Crucifixo", "Supino reto", "Tríceps francês"), names)
  }

  @Test
  fun search_ignoresAccentsAndCase() = runTest {
    collectState()
    viewModel.onQueryChange("TRICEPS FRANCES")
    assertEquals(listOf("Tríceps francês"), names)
    viewModel.onQueryChange("bulgaro")
    assertEquals(listOf("Agachamento búlgaro"), names)
  }

  @Test
  fun muscleFilter_combinesWithSearch() = runTest {
    collectState()
    viewModel.onMuscleFilterChange(MuscleGroup.CHEST)
    assertEquals(listOf("Crucifixo", "Supino reto"), names)
    viewModel.onQueryChange("supino")
    assertEquals(listOf("Supino reto"), names)
    val state = viewModel.uiState.value as ExercisesUiState.Success
    assertEquals(
      listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS, MuscleGroup.QUADRICEPS).sorted(),
      state.muscleGroups,
    )
  }

  @Test
  fun archive_removesFromList() = runTest {
    collectState()
    viewModel.archiveExercise(4)
    assertTrue("Crucifixo" !in names)
  }

  @Test
  fun createExercise_thenAddToDay() = runTest {
    collectState()
    val routineId = routineRepository.createRoutine("Treino", "A")
    val dayId = routineRepository.routines.value.single { it.id == routineId }.days.single().id
    var picked = false

    viewModel.createExercise("Rosca 21", MuscleGroup.BICEPS, Equipment.BARBELL) { id ->
      viewModel.addToDay(dayId, id) { picked = true }
    }

    assertTrue(picked)
    assertTrue("Rosca 21" in names)
    assertEquals(1, routineRepository.routines.value.single().days.single().exercises.size)
  }
}
