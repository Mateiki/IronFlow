package com.example.ironflow.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ironflow.core.data.RoutineRepository
import com.example.ironflow.core.data.WorkoutRepository
import com.example.ironflow.core.model.CompletedWorkout
import com.example.ironflow.core.model.RoutineDayOptions
import com.example.ironflow.core.util.TimeProvider
import com.example.ironflow.core.util.today
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel
@Inject
constructor(
  private val workoutRepository: WorkoutRepository,
  routineRepository: RoutineRepository,
  private val timeProvider: TimeProvider,
) : ViewModel() {
  private val visibleMonth = MutableStateFlow(YearMonth.from(timeProvider.today()))
  private val selectedDate = MutableStateFlow(timeProvider.today())

  private val monthWorkouts =
    visibleMonth.flatMapLatest { month ->
      workoutRepository.observeWorkouts(month.atDay(1), month.atEndOfMonth()).map { month to it }
    }

  val uiState: StateFlow<CalendarUiState> =
    combine(
        monthWorkouts,
        selectedDate,
        routineRepository.observeDayOptions(),
        workoutRepository.observeLatestWorkout(),
      ) { (month, workouts), selected, routines, latest ->
        CalendarUiState.Success(
          month = month,
          today = timeProvider.today(),
          selectedDate = selected,
          workoutsByDate = workouts.groupBy { it.date },
          routines = routines,
          suggestedDayId = suggestedDayId(routines, latest),
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState.Loading)

  fun showPreviousMonth() = showMonth(visibleMonth.value.minusMonths(1))

  fun showNextMonth() = showMonth(visibleMonth.value.plusMonths(1))

  /** Volta para o mês atual com hoje selecionado. */
  fun showToday() {
    val today = timeProvider.today()
    visibleMonth.value = YearMonth.from(today)
    selectedDate.value = today
  }

  fun selectDate(date: LocalDate) {
    visibleMonth.value = YearMonth.from(date)
    selectedDate.value = date
  }

  /** Registra o dia [dayId] como treinado na data selecionada. Datas futuras são ignoradas. */
  fun logWorkout(dayId: Long) {
    val date = selectedDate.value
    if (date.isAfter(timeProvider.today())) return
    viewModelScope.launch { workoutRepository.logWorkout(dayId, date) }
  }

  fun removeWorkout(id: Long) {
    viewModelScope.launch { workoutRepository.deleteWorkout(id) }
  }

  /** Trocar de mês seleciona hoje, se ele estiver no mês, ou o dia 1. */
  private fun showMonth(month: YearMonth) {
    val today = timeProvider.today()
    visibleMonth.value = month
    selectedDate.value = if (YearMonth.from(today) == month) today else month.atDay(1)
  }

  private fun suggestedDayId(routines: List<RoutineDayOptions>, latest: CompletedWorkout?): Long? {
    val routine = routines.firstOrNull { it.routineId == latest?.routineId }
    val index = routine?.days?.indexOfFirst { it.id == latest?.dayId } ?: -1
    if (routine == null || index < 0) return routines.firstOrNull()?.days?.firstOrNull()?.id
    return routine.days[(index + 1) % routine.days.size].id
  }
}
