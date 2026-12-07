package com.example.ironflow.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

/** Algarismos tabulares: cargas e repetições alinham em colunas e o timer não "treme". */
private const val TABULAR_NUMBERS = "tnum"

private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TABULAR_NUMBERS)

private val Base = Typography()

/** Fonte do sistema (Roboto), com números tabulares em todos os estilos (CLAUDE.md §8). */
val IronFlowTypography =
  Typography(
    displayLarge = Base.displayLarge.tabular(),
    displayMedium = Base.displayMedium.tabular(),
    displaySmall = Base.displaySmall.tabular(),
    headlineLarge = Base.headlineLarge.tabular(),
    headlineMedium = Base.headlineMedium.tabular(),
    headlineSmall = Base.headlineSmall.tabular(),
    titleLarge = Base.titleLarge.tabular(),
    titleMedium = Base.titleMedium.tabular(),
    titleSmall = Base.titleSmall.tabular(),
    bodyLarge = Base.bodyLarge.tabular(),
    bodyMedium = Base.bodyMedium.tabular(),
    bodySmall = Base.bodySmall.tabular(),
    labelLarge = Base.labelLarge.tabular(),
    labelMedium = Base.labelMedium.tabular(),
    labelSmall = Base.labelSmall.tabular(),
  )
