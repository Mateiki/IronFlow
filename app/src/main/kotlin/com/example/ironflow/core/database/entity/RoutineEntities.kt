package com.example.ironflow.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "routine")
data class RoutineEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  @ColumnInfo(name = "created_at") val createdAt: Long,
  @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
  tableName = "routine_day",
  foreignKeys =
    [
      ForeignKey(
        entity = RoutineEntity::class,
        parentColumns = ["id"],
        childColumns = ["routine_id"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("routine_id")],
)
data class RoutineDayEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "routine_id") val routineId: Long,
  val name: String,
  val position: Int,
  /** Aumentos de repetições aplicados no ciclo atual da progressão (schema 2). */
  @ColumnInfo(name = "progression_rep_steps", defaultValue = "0") val progressionRepSteps: Int = 0,
  /** Treinos realizados do dia no último passo aplicado ou pulado (schema 2). */
  @ColumnInfo(name = "progression_baseline", defaultValue = "0") val progressionBaseline: Int = 0,
)

@Entity(
  tableName = "routine_exercise",
  foreignKeys =
    [
      ForeignKey(
        entity = RoutineDayEntity::class,
        parentColumns = ["id"],
        childColumns = ["day_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = ExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["exercise_id"],
        onDelete = ForeignKey.RESTRICT,
      ),
    ],
  indices = [Index("day_id"), Index("exercise_id")],
)
data class RoutineExerciseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "day_id") val dayId: Long,
  @ColumnInfo(name = "exercise_id") val exerciseId: Long,
  val position: Int,
  @ColumnInfo(name = "rest_seconds") val restSeconds: Int?,
)

/**
 * Grupo de séries de um exercício da rotina (schema 3): [sets] séries de [repsMin]–[repsMax] com
 * [weightGrams]. Substitui as colunas `target_*` que ficavam em `routine_exercise`.
 */
@Entity(
  tableName = "routine_set_group",
  foreignKeys =
    [
      ForeignKey(
        entity = RoutineExerciseEntity::class,
        parentColumns = ["id"],
        childColumns = ["routine_exercise_id"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("routine_exercise_id")],
)
data class RoutineSetGroupEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "routine_exercise_id") val routineExerciseId: Long,
  val position: Int,
  val sets: Int,
  @ColumnInfo(name = "reps_min") val repsMin: Int,
  @ColumnInfo(name = "reps_max") val repsMax: Int,
  @ColumnInfo(name = "weight_g") val weightGrams: Int?,
  @ColumnInfo(name = "is_warmup") val isWarmup: Boolean,
)
