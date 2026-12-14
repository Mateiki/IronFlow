package com.example.ironflow.feature.calendar

import com.example.ironflow.testing.FakeRoutineRepository
import com.example.ironflow.testing.FakeTimeProvider
import com.example.ironflow.testing.FakeWorkoutRepository
import com.example.ironflow.testing.MainDispatcherRule
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
  @get:Rule val mainDispatcherRule = MainDispatcherRule()

  private val today = LocalDate.of(2026, 12, 12)
  private val routines = FakeRoutineRepository()
  private val workouts = FakeWorkoutRepository(routines)

  private fun TestScope.createViewModel(): CalendarViewModel {
    val viewModel = CalendarViewModel(workouts, routines, FakeTimeProvider(today))
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
    return viewModel
  }

  private val CalendarViewModel.success
    get() = uiState.value as CalendarUiState.Success

  /** Cria "Push Pull Legs" com os dias A, B e C e devolve os IDs dos dias. */
  private suspend fun createSplit(): List<Long> {
    val id = routines.createRoutine("Push Pull Legs", "A")
    routines.addDay(id, "B")
    routines.addDay(id, "C")
    return routines.routines.value.single().days.map { it.id }
  }

  @Test
  fun startsOnTodayInTheCurrentMonth() = runTest {
    val viewModel = createViewModel()
    assertEquals(YearMonth.of(2026, 12), viewModel.success.month)
    assertEquals(today, viewModel.success.selectedDate)
    assertEquals(0, viewModel.success.monthWorkoutCount)
    // Sem divisões, não há o que registrar.
    assertFalse(viewModel.success.canLogSelectedDate)
  }

  @Test
  fun logWorkout_marksTheSelectedDate() = runTest {
    val (dayA) = createSplit()
    val viewModel = createViewModel()
    viewModel.selectDate(today.minusDays(2))

    viewModel.logWorkout(dayA)

    val logged = viewModel.success.workoutsByDate.getValue(today.minusDays(2)).single()
    assertEquals("A", logged.dayName)
    assertEquals("Push Pull Legs", logged.routineName)
    assertEquals(1, viewModel.success.monthWorkoutCount)
  }

  @Test
  fun futureDates_cannotBeLogged() = runTest {
    val (dayA) = createSplit()
    val viewModel = createViewModel()
    viewModel.selectDate(today.plusDays(1))

    assertFalse(viewModel.success.canLogSelectedDate)
    viewModel.logWorkout(dayA)
    assertEquals(0, viewModel.success.monthWorkoutCount)
  }

  @Test
  fun suggestedDay_isTheOneAfterTheLatestWorkout() = runTest {
    val (dayA, dayB, dayC) = createSplit()
    val viewModel = createViewModel()
    assertEquals(dayA, viewModel.success.suggestedDayId)

    viewModel.logWorkout(dayA)
    assertEquals(dayB, viewModel.success.suggestedDayId)

    viewModel.logWorkout(dayC)
    // Depois do último dia, volta para o primeiro.
    assertEquals(dayA, viewModel.success.suggestedDayId)
  }

  @Test
  fun changingMonth_showsOnlyThatMonthAndSelectsDayOne() = runTest {
    val (dayA) = createSplit()
    val viewModel = createViewModel()
    viewModel.logWorkout(dayA)

    viewModel.showPreviousMonth()
    assertEquals(YearMonth.of(2026, 11), viewModel.success.month)
    assertEquals(LocalDate.of(2026, 11, 1), viewModel.success.selectedDate)
    assertEquals(0, viewModel.success.monthWorkoutCount)

    viewModel.showToday()
    assertEquals(today, viewModel.success.selectedDate)
    assertEquals(1, viewModel.success.monthWorkoutCount)
  }

  @Test
  fun removeWorkout_takesItOffTheCalendar() = runTest {
    val (dayA) = createSplit()
    val viewModel = createViewModel()
    viewModel.logWorkout(dayA)
    val id = viewModel.success.selectedWorkouts.single().id

    viewModel.removeWorkout(id)

    assertTrue(viewModel.success.selectedWorkouts.isEmpty())
  }
}
