package com.example.ironflow.core.database.seed

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.example.ironflow.core.database.dao.ExerciseDao
import com.example.ironflow.core.database.entity.ExerciseEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Grava o catálogo de exercícios pré-carregados no banco. Roda na abertura do app e só faz
 * trabalho quando [BuiltinExercises.VERSION] muda.
 */
@Singleton
class BuiltinExerciseSeeder
@Inject
constructor(
  private val exerciseDao: ExerciseDao,
  private val dataStore: DataStore<Preferences>,
) {
  suspend fun seedIfNeeded() {
    val seededVersion = dataStore.data.first()[SeededVersionKey] ?: 0
    if (seededVersion >= BuiltinExercises.VERSION) return

    exerciseDao.upsertBuiltins(
      BuiltinExercises.all.map {
        ExerciseEntity(
          builtinKey = it.key,
          name = null,
          muscleGroup = it.muscleGroup.name,
          equipment = it.equipment.name,
        )
      }
    )
    dataStore.edit { it[SeededVersionKey] = BuiltinExercises.VERSION }
  }

  private companion object {
    val SeededVersionKey = intPreferencesKey("builtin_catalog_version")
  }
}
