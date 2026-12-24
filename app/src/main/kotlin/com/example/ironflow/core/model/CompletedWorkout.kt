package com.example.ironflow.core.model

import java.time.LocalDate

/**
 * Treino realizado: um dia de uma divisão, numa data. Divisão e dia ficam nulos se o dia foi
 * apagado depois; o registro continua no calendário.
 */
data class CompletedWorkout(
  val id: Long,
  val date: LocalDate,
  val routineId: Long?,
  val routineName: String?,
  val dayId: Long?,
  val dayName: String?,
)
