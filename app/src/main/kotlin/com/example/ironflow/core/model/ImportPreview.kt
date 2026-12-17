package com.example.ironflow.core.model

import com.example.ironflow.core.util.normalizedForSearch

/**
 * Divisão lida de um código, com cada exercício já associado a um deste aparelho: é a prévia que
 * aparece antes de importar.
 */
data class ImportPreview(val name: String, val days: List<ImportPreviewDay>) {
  /** Personalizados que ainda não existem aqui e entram na biblioteca ao importar, um por nome. */
  val newExercises: List<Exercise>
    get() =
      days
        .flatMap { it.exercises }
        .filter { it.isNew }
        .map { it.exercise }
        .distinctBy { it.customName.orEmpty().normalizedForSearch() }
}

data class ImportPreviewDay(val name: String, val exercises: List<ImportPreviewExercise>)

/**
 * @property isNew personalizado sem um de mesmo nome aqui: será criado (o [exercise] ainda tem ID 0).
 */
data class ImportPreviewExercise(val exercise: Exercise, val groups: List<SetGroup>, val isNew: Boolean)
