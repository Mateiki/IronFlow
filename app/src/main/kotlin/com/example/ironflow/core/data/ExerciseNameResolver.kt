package com.example.ironflow.core.data

import android.content.Context
import com.example.ironflow.R
import com.example.ironflow.core.database.seed.BuiltinExercises
import com.example.ironflow.core.model.Exercise
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Resolve o nome exibido de um exercício: pré-carregados usam o string resource do catálogo,
 * personalizados usam o nome digitado pelo usuário.
 */
fun interface ExerciseNameResolver {
  fun nameOf(exercise: Exercise): String
}

class AndroidExerciseNameResolver
@Inject
constructor(@param:ApplicationContext private val context: Context) : ExerciseNameResolver {
  override fun nameOf(exercise: Exercise): String {
    val builtin = exercise.builtinKey?.let(BuiltinExercises::byKey)
    return when {
      builtin != null -> context.getString(builtin.nameRes)
      exercise.customName != null -> exercise.customName
      else -> context.getString(R.string.exercise_unknown)
    }
  }
}
