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
  @ColumnInfo(name = "target_sets") val targetSets: Int,
  @ColumnInfo(name = "target_reps_min") val targetRepsMin: Int,
  @ColumnInfo(name = "target_reps_max") val targetRepsMax: Int,
  @ColumnInfo(name = "target_weight_g") val targetWeightGrams: Int?,
  @ColumnInfo(name = "rest_seconds") val restSeconds: Int?,
)
