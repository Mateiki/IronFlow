package com.example.ironflow.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Tabelas do registro de treino (CLAUDE.md §5). Já fazem parte do schema 1 para que o registro
// de sessões não exija migração; os DAOs chegam junto com a funcionalidade.

/** Sessão de treino. `routine_day_id` é nulo em treino livre ou se o dia foi apagado. */
@Entity(
  tableName = "workout_session",
  foreignKeys =
    [
      ForeignKey(
        entity = RoutineDayEntity::class,
        parentColumns = ["id"],
        childColumns = ["routine_day_id"],
        onDelete = ForeignKey.SET_NULL,
      )
    ],
  indices = [Index("routine_day_id"), Index("started_at")],
)
data class WorkoutSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "routine_day_id") val routineDayId: Long?,
  @ColumnInfo(name = "started_at") val startedAt: Long,
  @ColumnInfo(name = "finished_at") val finishedAt: Long?,
)

@Entity(
  tableName = "session_exercise",
  foreignKeys =
    [
      ForeignKey(
        entity = WorkoutSessionEntity::class,
        parentColumns = ["id"],
        childColumns = ["session_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = ExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["exercise_id"],
        onDelete = ForeignKey.RESTRICT,
      ),
      ForeignKey(
        entity = RoutineExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["routine_exercise_id"],
        onDelete = ForeignKey.SET_NULL,
      ),
    ],
  indices = [Index("session_id"), Index("exercise_id"), Index("routine_exercise_id")],
)
data class SessionExerciseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "session_id") val sessionId: Long,
  @ColumnInfo(name = "exercise_id") val exerciseId: Long,
  @ColumnInfo(name = "routine_exercise_id") val routineExerciseId: Long?,
  val position: Int,
)

/** Série registrada. `type` guarda o nome de [com.example.ironflow.core.model.SetType]; `rpe` é opcional (recurso avançado). */
@Entity(
  tableName = "set_entry",
  foreignKeys =
    [
      ForeignKey(
        entity = SessionExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["session_exercise_id"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("session_exercise_id")],
)
data class SetEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "session_exercise_id") val sessionExerciseId: Long,
  val position: Int,
  val reps: Int,
  @ColumnInfo(name = "weight_g") val weightGrams: Int,
  @ColumnInfo(name = "is_completed") val isCompleted: Boolean,
  val type: String,
  val rpe: Float?,
)
