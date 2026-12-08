package com.example.ironflow.core.model

/**
 * Exercício da biblioteca. Os pré-carregados têm [builtinKey] e o nome vem do catálogo
 * (string resource); os personalizados têm [customName].
 */
data class Exercise(
  val id: Long,
  val builtinKey: String?,
  val customName: String?,
  val muscleGroup: MuscleGroup,
  val equipment: Equipment,
  val isArchived: Boolean = false,
) {
  val isCustom: Boolean
    get() = builtinKey == null
}

/**
 * Grupo muscular principal. O nome da constante é gravado no banco: nunca renomeie nem remova
 * uma constante existente.
 */
enum class MuscleGroup {
  CHEST,
  BACK,
  SHOULDERS,
  BICEPS,
  TRICEPS,
  FOREARMS,
  QUADRICEPS,
  HAMSTRINGS,
  GLUTES,
  CALVES,
  CORE,
  FULL_BODY,
  OTHER;

  companion object {
    fun fromStorage(value: String): MuscleGroup = entries.firstOrNull { it.name == value } ?: OTHER
  }
}

/**
 * Equipamento usado. O nome da constante é gravado no banco: nunca renomeie nem remova uma
 * constante existente.
 */
enum class Equipment {
  BARBELL,
  DUMBBELL,
  MACHINE,
  CABLE,
  BODYWEIGHT,
  KETTLEBELL,
  BAND,
  OTHER;

  companion object {
    fun fromStorage(value: String): Equipment = entries.firstOrNull { it.name == value } ?: OTHER
  }
}
