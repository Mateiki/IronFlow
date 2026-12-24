package com.example.ironflow.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.ironflow.core.database.dao.ExerciseDao
import com.example.ironflow.core.database.dao.RoutineDao
import com.example.ironflow.core.database.dao.WorkoutDao
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.database.entity.RoutineDayEntity
import com.example.ironflow.core.database.entity.RoutineEntity
import com.example.ironflow.core.database.entity.RoutineExerciseEntity
import com.example.ironflow.core.database.entity.RoutineSetGroupEntity
import com.example.ironflow.core.database.entity.SessionExerciseEntity
import com.example.ironflow.core.database.entity.SetEntryEntity
import com.example.ironflow.core.database.entity.WorkoutSessionEntity

/**
 * Banco do app. Toda mudança de schema exige uma Migration explícita e teste com
 * MigrationTestHelper; `fallbackToDestructiveMigration` é proibido (CLAUDE.md §5).
 */
@Database(
  version = 3,
  exportSchema = true,
  entities =
    [
      ExerciseEntity::class,
      RoutineEntity::class,
      RoutineDayEntity::class,
      RoutineExerciseEntity::class,
      RoutineSetGroupEntity::class,
      WorkoutSessionEntity::class,
      SessionExerciseEntity::class,
      SetEntryEntity::class,
    ],
)
abstract class IronFlowDatabase : RoomDatabase() {
  abstract fun exerciseDao(): ExerciseDao

  abstract fun routineDao(): RoutineDao

  abstract fun workoutDao(): WorkoutDao

  companion object {
    const val NAME = "ironflow.db"
  }
}
