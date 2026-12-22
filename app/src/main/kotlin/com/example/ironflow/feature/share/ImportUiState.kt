package com.example.ironflow.feature.share

import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.WeightUnit

/**
 * Tela de importação: o texto colado e o que foi lido dele.
 *
 * @property repRangeEnabled "Repetições mínimas e máximas" nos Ajustes, para mostrar os alvos como no editor.
 */
data class ImportUiState(
  val text: String = "",
  val status: ImportStatus = ImportStatus.Empty,
  val weightUnit: WeightUnit = WeightUnit.KG,
  val repRangeEnabled: Boolean = false,
  val isImporting: Boolean = false,
) {
  val canImport: Boolean
    get() = status is ImportStatus.Ready && !isImporting
}

sealed interface ImportStatus {
  /** Nada colado ainda. */
  data object Empty : ImportStatus

  data class Error(val error: ImportError) : ImportStatus

  /**
   * Código válido, pronto para importar.
   *
   * @property newExercises nomes dos personalizados que entram na biblioteca.
   */
  data class Ready(val name: String, val days: List<ImportDayUi>, val newExercises: List<String>) : ImportStatus
}

enum class ImportError {
  /** O texto não tem um código do IronFlow. */
  NO_CODE,

  /** Código cortado ou alterado. */
  INVALID,

  /** Código de uma versão mais nova do formato. */
  NEWER_VERSION,

  /** O código usa um exercício pré-carregado que este app ainda não tem. */
  UNKNOWN_EXERCISE,
}

data class ImportDayUi(val name: String, val exercises: List<ImportExerciseUi>)

data class ImportExerciseUi(val name: String, val target: ExerciseTarget)
