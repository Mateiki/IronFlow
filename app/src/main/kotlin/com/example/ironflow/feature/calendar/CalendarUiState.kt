package com.example.ironflow.feature.calendar

import com.example.ironflow.core.model.CompletedWorkout
import com.example.ironflow.core.model.RoutineDayOptions
import java.time.LocalDate
import java.time.YearMonth

sealed interface CalendarUiState {
  data object Loading : CalendarUiState

  /**
   * @property workoutsByDate treinos do mês visível, por data.
   * @property suggestedDayId dia que o registro já traz marcado: o seguinte ao último treino
   *   feito na mesma divisão (depois de A vem B), ou o primeiro dia se ainda não há treinos.
   */
  data class Success(
    val month: YearMonth,
    val today: LocalDate,
    val selectedDate: LocalDate,
    val workoutsByDate: Map<LocalDate, List<CompletedWorkout>>,
    val routines: List<RoutineDayOptions>,
    val suggestedDayId: Long?,
  ) : CalendarUiState {
    val monthWorkoutCount: Int
      get() = workoutsByDate.values.sumOf { it.size }

    val selectedWorkouts: List<CompletedWorkout>
      get() = workoutsByDate[selectedDate].orEmpty()

    val isSelectedDateInFuture: Boolean
      get() = selectedDate.isAfter(today)

    val canLogSelectedDate: Boolean
      get() = !isSelectedDateInFuture && routines.isNotEmpty()
  }
}
