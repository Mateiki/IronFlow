package com.example.ironflow.core.model

import com.example.ironflow.core.util.WeightUnit

data class UserPreferences(
  val weightUnit: WeightUnit,
  val themeMode: ThemeMode,
)

/** Tema do app: segue o sistema por padrão, com opção de forçar claro ou escuro. */
enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}
