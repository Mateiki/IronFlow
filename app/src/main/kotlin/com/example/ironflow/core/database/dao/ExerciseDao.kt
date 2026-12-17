package com.example.ironflow.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.ironflow.core.database.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
  @Query("SELECT * FROM exercise WHERE is_archived = 0")
  fun observeActive(): Flow<List<ExerciseEntity>>

  @Query("SELECT * FROM exercise WHERE id = :id")
  suspend fun getById(id: Long): ExerciseEntity?

  @Insert suspend fun insert(exercise: ExerciseEntity): Long

  @Query(
    """
    UPDATE exercise SET name = :name, muscle_group = :muscleGroup, equipment = :equipment
    WHERE id = :id AND builtin_key IS NULL
    """
  )
  suspend fun updateCustom(id: Long, name: String, muscleGroup: String, equipment: String)

  @Query("UPDATE exercise SET is_archived = :archived WHERE id = :id")
  suspend fun setArchived(id: Long, archived: Boolean)

  @Query("SELECT * FROM exercise WHERE builtin_key IS NOT NULL")
  suspend fun getBuiltins(): List<ExerciseEntity>

  @Query("SELECT * FROM exercise WHERE builtin_key IS NULL AND is_archived = 0")
  suspend fun getActiveCustom(): List<ExerciseEntity>

  @Insert suspend fun insertAll(exercises: List<ExerciseEntity>)

  @Query("UPDATE exercise SET muscle_group = :muscleGroup, equipment = :equipment WHERE builtin_key = :key")
  suspend fun updateBuiltin(key: String, muscleGroup: String, equipment: String)

  /**
   * Upsert do catálogo por `builtin_key`: insere os novos e atualiza grupo muscular e
   * equipamento dos existentes. Nunca apaga nem mexe em exercícios personalizados ou no
   * arquivamento.
   */
  @Transaction
  suspend fun upsertBuiltins(catalog: List<ExerciseEntity>) {
    val existing = getBuiltins().associateBy { it.builtinKey }
    val (known, new) = catalog.partition { it.builtinKey in existing }
    insertAll(new)
    known.forEach { entry ->
      val current = existing.getValue(entry.builtinKey)
      if (current.muscleGroup != entry.muscleGroup || current.equipment != entry.equipment) {
        updateBuiltin(requireNotNull(entry.builtinKey), entry.muscleGroup, entry.equipment)
      }
    }
  }
}
