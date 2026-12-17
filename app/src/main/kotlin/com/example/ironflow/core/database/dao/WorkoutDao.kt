package com.example.ironflow.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.ironflow.core.database.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

/** Treino realizado com os nomes da divisão e do dia; nulos se o dia foi apagado. */
data class CompletedWorkoutRow(
  val id: Long,
  val startedAt: Long,
  val routineId: Long?,
  val routineName: String?,
  val dayId: Long?,
  val dayName: String?,
)

/** Treinos realizados registrados no calendário (tabela `workout_session`). */
@Dao
interface WorkoutDao {
  @Insert suspend fun insertSession(session: WorkoutSessionEntity): Long

  @Query("DELETE FROM workout_session WHERE id = :id")
  suspend fun deleteSessionRow(id: Long)

  @Query("SELECT routine_day_id FROM workout_session WHERE id = :id")
  suspend fun dayOfSession(id: Long): Long?

  /**
   * A contagem da progressão é "treinos do dia − baseline". Se a remoção deixa o dia com menos treinos que o
   * baseline, ele desce junto; senão os próximos treinos ficariam presos em 0 até cobrir a diferença.
   */
  @Query(
    """
    UPDATE routine_day SET progression_baseline = MIN(progression_baseline,
      (SELECT COUNT(*) FROM workout_session s WHERE s.routine_day_id = routine_day.id))
    WHERE id = :dayId
    """
  )
  suspend fun capProgressionBaseline(dayId: Long)

  @Transaction
  suspend fun deleteSession(id: Long) {
    val dayId = dayOfSession(id)
    deleteSessionRow(id)
    if (dayId != null) capProgressionBaseline(dayId)
  }

  @Query(
    """
    SELECT s.id, s.started_at AS startedAt, r.id AS routineId, r.name AS routineName,
      d.id AS dayId, d.name AS dayName
    FROM workout_session s
    LEFT JOIN routine_day d ON s.routine_day_id = d.id
    LEFT JOIN routine r ON d.routine_id = r.id
    WHERE s.started_at >= :fromMillis AND s.started_at < :toMillis
    ORDER BY s.started_at, s.id
    """
  )
  fun observeSessionsBetween(fromMillis: Long, toMillis: Long): Flow<List<CompletedWorkoutRow>>

  /** O treino de data mais recente (o último registrado, se houver empate). */
  @Query(
    """
    SELECT s.id, s.started_at AS startedAt, r.id AS routineId, r.name AS routineName,
      d.id AS dayId, d.name AS dayName
    FROM workout_session s
    INNER JOIN routine_day d ON s.routine_day_id = d.id
    INNER JOIN routine r ON d.routine_id = r.id
    ORDER BY s.started_at DESC, s.id DESC
    LIMIT 1
    """
  )
  fun observeLatestSession(): Flow<CompletedWorkoutRow?>
}
