package com.example.ironflow.core.data

import com.example.ironflow.core.database.dao.ExerciseDao
import com.example.ironflow.core.database.entity.ExerciseEntity
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.Exercise
import com.example.ironflow.core.model.MuscleGroup
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ExerciseRepository {
  /** Exercícios não arquivados (pré-carregados e personalizados). */
  fun observeExercises(): Flow<List<Exercise>>

  suspend fun createCustomExercise(name: String, muscleGroup: MuscleGroup, equipment: Equipment): Long

  suspend fun updateCustomExercise(id: Long, name: String, muscleGroup: MuscleGroup, equipment: Equipment)

  /** Exercícios não são apagados (podem estar no histórico), só arquivados. */
  suspend fun archiveExercise(id: Long)
}

class DefaultExerciseRepository @Inject constructor(private val exerciseDao: ExerciseDao) :
  ExerciseRepository {
  override fun observeExercises(): Flow<List<Exercise>> =
    exerciseDao.observeActive().map { list -> list.map(ExerciseEntity::toModel) }

  override suspend fun createCustomExercise(
    name: String,
    muscleGroup: MuscleGroup,
    equipment: Equipment,
  ): Long =
    exerciseDao.insert(
      ExerciseEntity(
        builtinKey = null,
        name = name.trim(),
        muscleGroup = muscleGroup.name,
        equipment = equipment.name,
      )
    )

  override suspend fun updateCustomExercise(
    id: Long,
    name: String,
    muscleGroup: MuscleGroup,
    equipment: Equipment,
  ) = exerciseDao.updateCustom(id, name.trim(), muscleGroup.name, equipment.name)

  override suspend fun archiveExercise(id: Long) = exerciseDao.setArchived(id, archived = true)
}

internal fun ExerciseEntity.toModel(): Exercise =
  Exercise(
    id = id,
    builtinKey = builtinKey,
    customName = name,
    muscleGroup = MuscleGroup.fromStorage(muscleGroup),
    equipment = Equipment.fromStorage(equipment),
    isArchived = isArchived,
  )
