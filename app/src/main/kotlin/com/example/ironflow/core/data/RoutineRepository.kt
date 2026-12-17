package com.example.ironflow.core.data

import androidx.room.withTransaction
import com.example.ironflow.core.database.IronFlowDatabase
import com.example.ironflow.core.database.dao.RoutineDao
import com.example.ironflow.core.database.dao.RoutineWithDays
import com.example.ironflow.core.database.entity.RoutineDayEntity
import com.example.ironflow.core.database.entity.RoutineEntity
import com.example.ironflow.core.database.entity.RoutineExerciseEntity
import com.example.ironflow.core.database.entity.RoutineSetGroupEntity
import com.example.ironflow.core.model.DayOption
import com.example.ironflow.core.model.DayProgression
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.Routine
import com.example.ironflow.core.model.RoutineDay
import com.example.ironflow.core.model.RoutineDayOptions
import com.example.ironflow.core.model.RoutineExercise
import com.example.ironflow.core.model.RoutineSummary
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.util.TimeProvider
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

interface RoutineRepository {
  fun observeRoutineSummaries(): Flow<List<RoutineSummary>>

  /** Emite nulo se a rotina não existe (ou foi apagada). */
  fun observeRoutine(id: Long): Flow<Routine?>

  /** Cria a rotina já com um primeiro dia e devolve o ID. */
  suspend fun createRoutine(name: String, firstDayName: String): Long

  suspend fun renameRoutine(id: Long, name: String)

  suspend fun deleteRoutine(id: Long)

  suspend fun addDay(routineId: Long, name: String): Long

  suspend fun renameDay(dayId: Long, name: String)

  suspend fun deleteDay(dayId: Long)

  /** Adiciona o exercício no fim do dia, com o alvo padrão. Devolve nulo se o dia não existe. */
  suspend fun addExercise(dayId: Long, exerciseId: Long): Long?

  suspend fun updateTarget(routineExerciseId: Long, target: ExerciseTarget)

  suspend fun removeExercise(routineExerciseId: Long)

  /** Leva o exercício para a posição [toIndex] do dia (0 = primeiro); os demais se ajustam. */
  suspend fun moveExercise(routineExerciseId: Long, toIndex: Int)

  /** Leva o dia para a posição [toIndex] da divisão (0 = primeiro); os demais se ajustam. */
  suspend fun moveDay(dayId: Long, toIndex: Int)

  /** Divisões com os dias, para escolher no calendário o treino realizado. */
  fun observeDayOptions(): Flow<List<RoutineDayOptions>>

  /**
   * Aplica um passo da progressão de carga no dia: grava os alvos novos ([targets], por ID do
   * exercício na rotina) e [repSteps], e a contagem do próximo passo recomeça dos treinos já feitos.
   */
  suspend fun applyProgressionStep(dayId: Long, targets: Map<Long, ExerciseTarget>, repSteps: Int)

  /** Pula o passo: a contagem recomeça; os alvos e o ponto do ciclo ficam como estão. */
  suspend fun skipProgressionStep(dayId: Long)

  /** A contagem de todos os dias recomeça dos treinos já registrados (ao ligar a progressão). */
  suspend fun restartProgressionCounts()
}

class DefaultRoutineRepository
@Inject
constructor(
  private val database: IronFlowDatabase,
  private val timeProvider: TimeProvider,
) : RoutineRepository {
  private val dao: RoutineDao = database.routineDao()

  override fun observeRoutineSummaries(): Flow<List<RoutineSummary>> =
    dao.observeSummaries().map { rows ->
      rows.map { RoutineSummary(it.id, it.name, it.dayCount, it.exerciseCount) }
    }

  override fun observeRoutine(id: Long): Flow<Routine?> =
    combine(dao.observeRoutine(id), dao.observeDayWorkoutCounts(id)) { routine, counts ->
      routine?.toModel(counts.associate { it.dayId to it.count })
    }

  override suspend fun createRoutine(name: String, firstDayName: String): Long =
    database.withTransaction {
      val now = timeProvider.nowMillis()
      val id = dao.insertRoutine(RoutineEntity(name = name.trim(), createdAt = now, updatedAt = now))
      dao.insertDay(RoutineDayEntity(routineId = id, name = firstDayName.trim(), position = 0))
      id
    }

  override suspend fun renameRoutine(id: Long, name: String) =
    dao.renameRoutine(id, name.trim(), timeProvider.nowMillis())

  override suspend fun deleteRoutine(id: Long) = dao.deleteRoutine(id)

  override suspend fun addDay(routineId: Long, name: String): Long =
    database.withTransaction {
      val position = dao.nextDayPosition(routineId)
      val id = dao.insertDay(RoutineDayEntity(routineId = routineId, name = name.trim(), position = position))
      dao.touchRoutine(routineId, timeProvider.nowMillis())
      id
    }

  override suspend fun renameDay(dayId: Long, name: String) =
    database.withTransaction {
      val day = dao.getDay(dayId) ?: return@withTransaction
      dao.renameDay(dayId, name.trim())
      dao.touchRoutine(day.routineId, timeProvider.nowMillis())
    }

  override suspend fun deleteDay(dayId: Long) =
    database.withTransaction {
      val day = dao.getDay(dayId) ?: return@withTransaction
      dao.deleteDay(dayId)
      dao.touchRoutine(day.routineId, timeProvider.nowMillis())
    }

  override suspend fun addExercise(dayId: Long, exerciseId: Long): Long? =
    database.withTransaction {
      val day = dao.getDay(dayId) ?: return@withTransaction null
      val target = ExerciseTarget()
      val id =
        dao.insertRoutineExercise(
          RoutineExerciseEntity(
            dayId = dayId,
            exerciseId = exerciseId,
            position = dao.nextExercisePosition(dayId),
            restSeconds = target.restSeconds,
          )
        )
      dao.insertSetGroups(target.toGroupEntities(id))
      dao.touchRoutine(day.routineId, timeProvider.nowMillis())
      id
    }

  override suspend fun updateTarget(routineExerciseId: Long, target: ExerciseTarget) =
    database.withTransaction {
      val entry = dao.getRoutineExercise(routineExerciseId) ?: return@withTransaction
      dao.replaceTarget(routineExerciseId, target.restSeconds, target.toGroupEntities(routineExerciseId))
      touchRoutineOfDay(entry.dayId)
    }

  override suspend fun removeExercise(routineExerciseId: Long) =
    database.withTransaction {
      val entry = dao.getRoutineExercise(routineExerciseId) ?: return@withTransaction
      dao.deleteRoutineExercise(routineExerciseId)
      touchRoutineOfDay(entry.dayId)
    }

  override suspend fun moveExercise(routineExerciseId: Long, toIndex: Int) =
    database.withTransaction {
      val entry = dao.getRoutineExercise(routineExerciseId) ?: return@withTransaction
      val ordered = dao.getDayExercises(entry.dayId)
      val moved = ordered.moveItem({ it.id == routineExerciseId }, toIndex) ?: return@withTransaction
      // Renumera o dia inteiro: corrige também posições repetidas ou com buracos.
      moved.forEachIndexed { index, item ->
        if (item.position != index) dao.setExercisePosition(item.id, index)
      }
      touchRoutineOfDay(entry.dayId)
    }

  override suspend fun moveDay(dayId: Long, toIndex: Int) =
    database.withTransaction {
      val day = dao.getDay(dayId) ?: return@withTransaction
      val moved = dao.getRoutineDays(day.routineId).moveItem({ it.id == dayId }, toIndex) ?: return@withTransaction
      moved.forEachIndexed { index, item ->
        if (item.position != index) dao.setDayPosition(item.id, index)
      }
      dao.touchRoutine(day.routineId, timeProvider.nowMillis())
    }

  override fun observeDayOptions(): Flow<List<RoutineDayOptions>> =
    dao.observeDayOptions().map { rows ->
      rows
        .groupBy { it.routineId }
        .map { (routineId, days) ->
          RoutineDayOptions(
            routineId = routineId,
            routineName = days.first().routineName,
            days = days.map { DayOption(it.dayId, it.dayName) },
          )
        }
    }

  override suspend fun applyProgressionStep(dayId: Long, targets: Map<Long, ExerciseTarget>, repSteps: Int) =
    database.withTransaction {
      val day = dao.getDay(dayId) ?: return@withTransaction
      val dayExerciseIds = dao.getDayExercises(dayId).mapTo(mutableSetOf()) { it.id }
      targets
        .filterKeys { it in dayExerciseIds }
        .forEach { (id, target) -> dao.replaceTarget(id, target.restSeconds, target.toGroupEntities(id)) }
      dao.setDayProgression(dayId, repSteps, baseline = dao.countDayWorkouts(dayId))
      dao.touchRoutine(day.routineId, timeProvider.nowMillis())
    }

  override suspend fun skipProgressionStep(dayId: Long) =
    database.withTransaction {
      val day = dao.getDay(dayId) ?: return@withTransaction
      dao.setDayProgression(dayId, day.progressionRepSteps, baseline = dao.countDayWorkouts(dayId))
    }

  override suspend fun restartProgressionCounts() = dao.restartAllProgressionCounts()

  /**
   * A lista com o item que atende [predicate] levado para [toIndex] (limitado ao tamanho da lista).
   * Nulo se o item não existe ou já está lá.
   */
  private fun <T> List<T>.moveItem(predicate: (T) -> Boolean, toIndex: Int): List<T>? {
    val from = indexOfFirst(predicate)
    if (from < 0) return null
    val to = toIndex.coerceIn(indices)
    if (from == to) return null
    return toMutableList().apply { add(to, removeAt(from)) }
  }

  private suspend fun touchRoutineOfDay(dayId: Long) {
    val day = dao.getDay(dayId) ?: return
    dao.touchRoutine(day.routineId, timeProvider.nowMillis())
  }
}

private fun RoutineWithDays.toModel(workoutCounts: Map<Long, Int>): Routine =
  Routine(
    id = routine.id,
    name = routine.name,
    days =
      days
        .sortedWith(compareBy({ it.day.position }, { it.day.id }))
        .map { dayWithExercises ->
          val day = dayWithExercises.day
          RoutineDay(
            id = day.id,
            name = day.name,
            completedWorkouts = workoutCounts[day.id] ?: 0,
            progression = DayProgression(day.progressionRepSteps, day.progressionBaseline),
            exercises =
              dayWithExercises.exercises
                .sortedWith(compareBy({ it.routineExercise.position }, { it.routineExercise.id }))
                .map { item ->
                  val entity = item.routineExercise
                  RoutineExercise(
                    id = entity.id,
                    exercise = item.exercise.toModel(),
                    target = targetOf(entity, item.groups),
                  )
                },
          )
        },
  )

/** Um exercício sem grupos não deveria existir; se aparecer, mostra o alvo padrão em vez de quebrar. */
private fun targetOf(entity: RoutineExerciseEntity, groups: List<RoutineSetGroupEntity>): ExerciseTarget {
  val ordered =
    groups
      .sortedWith(compareBy({ it.position }, { it.id }))
      .take(ExerciseTarget.MAX_GROUPS)
      .map { SetGroup(it.sets, it.repsMin, it.repsMax, it.weightGrams, it.isWarmup) }
  return if (ordered.isEmpty()) {
    ExerciseTarget(restSeconds = entity.restSeconds)
  } else {
    ExerciseTarget(groups = ordered, restSeconds = entity.restSeconds)
  }
}

internal fun ExerciseTarget.toGroupEntities(routineExerciseId: Long): List<RoutineSetGroupEntity> =
  groups.mapIndexed { index, group ->
    RoutineSetGroupEntity(
      routineExerciseId = routineExerciseId,
      position = index,
      sets = group.sets,
      repsMin = group.repsMin,
      repsMax = group.repsMax,
      weightGrams = group.weightGrams,
      isWarmup = group.isWarmup,
    )
  }
