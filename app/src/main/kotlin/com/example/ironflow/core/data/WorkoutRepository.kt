package com.example.ironflow.core.data

import com.example.ironflow.core.database.dao.CompletedWorkoutRow
import com.example.ironflow.core.database.dao.WorkoutDao
import com.example.ironflow.core.database.entity.WorkoutSessionEntity
import com.example.ironflow.core.model.CompletedWorkout
import com.example.ironflow.core.util.TimeProvider
import com.example.ironflow.core.util.WorkoutDates
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Treinos realizados, marcados no calendário. O histórico fica só no aparelho (CLAUDE.md §5). */
interface WorkoutRepository {
  /** Treinos de [from] até [toInclusive], em ordem de data. */
  fun observeWorkouts(from: LocalDate, toInclusive: LocalDate): Flow<List<CompletedWorkout>>

  /** O treino mais recente de um dia que ainda existe; nulo se não há nenhum. */
  fun observeLatestWorkout(): Flow<CompletedWorkout?>

  /** Registra o dia [dayId] como treinado em [date] e devolve o ID do registro. */
  suspend fun logWorkout(dayId: Long, date: LocalDate): Long

  suspend fun deleteWorkout(id: Long)
}

class DefaultWorkoutRepository
@Inject
constructor(
  private val dao: WorkoutDao,
  private val timeProvider: TimeProvider,
) : WorkoutRepository {
  override fun observeWorkouts(from: LocalDate, toInclusive: LocalDate): Flow<List<CompletedWorkout>> {
    val zone = timeProvider.zone()
    return dao
      .observeSessionsBetween(
        fromMillis = WorkoutDates.startOfDayMillis(from, zone),
        toMillis = WorkoutDates.startOfDayMillis(toInclusive.plusDays(1), zone),
      )
      .map { rows -> rows.map { it.toModel() } }
  }

  override fun observeLatestWorkout(): Flow<CompletedWorkout?> = dao.observeLatestSession().map { it?.toModel() }

  override suspend fun logWorkout(dayId: Long, date: LocalDate): Long {
    val millis = WorkoutDates.toMillis(date, timeProvider.zone())
    return dao.insertSession(WorkoutSessionEntity(routineDayId = dayId, startedAt = millis, finishedAt = millis))
  }

  override suspend fun deleteWorkout(id: Long) = dao.deleteSession(id)

  private fun CompletedWorkoutRow.toModel() =
    CompletedWorkout(
      id = id,
      date = WorkoutDates.toDate(startedAt, timeProvider.zone()),
      routineId = routineId,
      routineName = routineName,
      dayId = dayId,
      dayName = dayName,
    )
}
