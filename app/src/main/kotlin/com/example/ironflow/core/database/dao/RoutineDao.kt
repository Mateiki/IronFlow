package com.example.ironflow.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.database.entity.RoutineDayEntity
import com.example.ironflow.core.database.entity.RoutineEntity
import com.example.ironflow.core.database.entity.RoutineExerciseEntity
import com.example.ironflow.core.database.entity.RoutineSetGroupEntity
import kotlinx.coroutines.flow.Flow

data class RoutineSummaryRow(
  val id: Long,
  val name: String,
  val dayCount: Int,
  val exerciseCount: Int,
)

/** Treinos realizados de um dia. */
data class DayWorkoutCountRow(val dayId: Long, val count: Int)

/** Uma linha por dia, com o nome da divisão; agrupada no repositório. */
data class DayOptionRow(val routineId: Long, val routineName: String, val dayId: Long, val dayName: String)

data class RoutineExerciseWithExercise(
  @Embedded val routineExercise: RoutineExerciseEntity,
  @Relation(parentColumn = "exercise_id", entityColumn = "id") val exercise: ExerciseEntity,
  @Relation(parentColumn = "id", entityColumn = "routine_exercise_id") val groups: List<RoutineSetGroupEntity>,
)

data class RoutineDayWithExercises(
  @Embedded val day: RoutineDayEntity,
  @Relation(entity = RoutineExerciseEntity::class, parentColumn = "id", entityColumn = "day_id")
  val exercises: List<RoutineExerciseWithExercise>,
)

data class RoutineWithDays(
  @Embedded val routine: RoutineEntity,
  @Relation(entity = RoutineDayEntity::class, parentColumn = "id", entityColumn = "routine_id")
  val days: List<RoutineDayWithExercises>,
)

@Dao
interface RoutineDao {
  @Query(
    """
    SELECT r.id, r.name,
      (SELECT COUNT(*) FROM routine_day d WHERE d.routine_id = r.id) AS dayCount,
      (SELECT COUNT(*) FROM routine_exercise e
        INNER JOIN routine_day d ON e.day_id = d.id
        WHERE d.routine_id = r.id) AS exerciseCount
    FROM routine r
    ORDER BY r.updated_at DESC, r.id DESC
    """
  )
  fun observeSummaries(): Flow<List<RoutineSummaryRow>>

  @Transaction
  @Query("SELECT * FROM routine WHERE id = :id")
  fun observeRoutine(id: Long): Flow<RoutineWithDays?>

  @Insert suspend fun insertRoutine(routine: RoutineEntity): Long

  @Query("UPDATE routine SET name = :name, updated_at = :updatedAt WHERE id = :id")
  suspend fun renameRoutine(id: Long, name: String, updatedAt: Long)

  @Query("UPDATE routine SET updated_at = :updatedAt WHERE id = :id")
  suspend fun touchRoutine(id: Long, updatedAt: Long)

  @Query("DELETE FROM routine WHERE id = :id")
  suspend fun deleteRoutine(id: Long)

  @Insert suspend fun insertDay(day: RoutineDayEntity): Long

  @Query("SELECT * FROM routine_day WHERE id = :dayId")
  suspend fun getDay(dayId: Long): RoutineDayEntity?

  @Query("SELECT * FROM routine_day WHERE routine_id = :routineId ORDER BY position, id")
  suspend fun getRoutineDays(routineId: Long): List<RoutineDayEntity>

  @Query("UPDATE routine_day SET position = :position WHERE id = :id")
  suspend fun setDayPosition(id: Long, position: Int)

  @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM routine_day WHERE routine_id = :routineId")
  suspend fun nextDayPosition(routineId: Long): Int

  @Query("UPDATE routine_day SET name = :name WHERE id = :dayId")
  suspend fun renameDay(dayId: Long, name: String)

  @Query("DELETE FROM routine_day WHERE id = :dayId")
  suspend fun deleteDay(dayId: Long)

  @Insert suspend fun insertRoutineExercise(exercise: RoutineExerciseEntity): Long

  @Query("SELECT * FROM routine_exercise WHERE id = :id")
  suspend fun getRoutineExercise(id: Long): RoutineExerciseEntity?

  @Query("SELECT * FROM routine_exercise WHERE day_id = :dayId ORDER BY position, id")
  suspend fun getDayExercises(dayId: Long): List<RoutineExerciseEntity>

  @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM routine_exercise WHERE day_id = :dayId")
  suspend fun nextExercisePosition(dayId: Long): Int

  @Query("UPDATE routine_exercise SET rest_seconds = :restSeconds WHERE id = :id")
  suspend fun setRestSeconds(id: Long, restSeconds: Int?)

  @Insert suspend fun insertSetGroups(groups: List<RoutineSetGroupEntity>)

  @Query("DELETE FROM routine_set_group WHERE routine_exercise_id = :routineExerciseId")
  suspend fun deleteSetGroups(routineExerciseId: Long)

  /** Troca os grupos de séries e o descanso do exercício. Chamar dentro de uma transação. */
  suspend fun replaceTarget(routineExerciseId: Long, restSeconds: Int?, groups: List<RoutineSetGroupEntity>) {
    setRestSeconds(routineExerciseId, restSeconds)
    deleteSetGroups(routineExerciseId)
    insertSetGroups(groups)
  }

  @Query("UPDATE routine_exercise SET position = :position WHERE id = :id")
  suspend fun setExercisePosition(id: Long, position: Int)

  @Query("DELETE FROM routine_exercise WHERE id = :id")
  suspend fun deleteRoutineExercise(id: Long)

  @Query(
    """
    SELECT s.routine_day_id AS dayId, COUNT(*) AS count FROM workout_session s
    INNER JOIN routine_day d ON s.routine_day_id = d.id
    WHERE d.routine_id = :routineId
    GROUP BY s.routine_day_id
    """
  )
  fun observeDayWorkoutCounts(routineId: Long): Flow<List<DayWorkoutCountRow>>

  @Query("SELECT COUNT(*) FROM workout_session WHERE routine_day_id = :dayId")
  suspend fun countDayWorkouts(dayId: Long): Int

  @Query(
    "UPDATE routine_day SET progression_rep_steps = :repSteps, progression_baseline = :baseline WHERE id = :dayId"
  )
  suspend fun setDayProgression(dayId: Long, repSteps: Int, baseline: Int)

  /** A contagem de todos os dias recomeça a partir dos treinos já registrados. */
  @Query(
    """
    UPDATE routine_day SET progression_baseline =
      (SELECT COUNT(*) FROM workout_session s WHERE s.routine_day_id = routine_day.id)
    """
  )
  suspend fun restartAllProgressionCounts()

  @Query(
    """
    SELECT r.id AS routineId, r.name AS routineName, d.id AS dayId, d.name AS dayName
    FROM routine r INNER JOIN routine_day d ON d.routine_id = r.id
    ORDER BY r.updated_at DESC, r.id DESC, d.position, d.id
    """
  )
  fun observeDayOptions(): Flow<List<DayOptionRow>>
}
