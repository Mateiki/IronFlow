package com.example.ironflow.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Algarismos tabulares: cargas e repetições alinham em colunas e o timer não "treme". */
private const val TABULAR_NUMBERS = "tnum"

/**
 * Roboto Condensed, que já vem no Android (`sans-serif-condensed`): nada é baixado nem embutido.
 * Dá aos títulos e números a cara de painel de instrumento e cabe nomes longos de exercício.
 * Se um fabricante não tiver a família, o sistema cai na fonte padrão.
 */
private val RobotoCondensed =
  FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Medium),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.SemiBold),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold),
  )

private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TABULAR_NUMBERS)

/** Estilo de título da marca: condensada, pesada e um pouco mais justa. */
private fun TextStyle.condensed(weight: FontWeight, size: Int, lineHeight: Int): TextStyle =
  copy(
    fontFamily = RobotoCondensed,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = 0.sp,
  )

private val Base = Typography()

/**
 * Títulos e números grandes em Roboto Condensed; texto corrido e rótulos em Roboto. Números
 * tabulares em todos os estilos (CLAUDE.md §8).
 */
val IronFlowTypography =
  Typography(
    displayLarge = Base.displayLarge.condensed(FontWeight.Bold, 60, 64).tabular(),
    displayMedium = Base.displayMedium.condensed(FontWeight.Bold, 48, 52).tabular(),
    displaySmall = Base.displaySmall.condensed(FontWeight.Bold, 38, 44).tabular(),
    headlineLarge = Base.headlineLarge.condensed(FontWeight.Bold, 34, 40).tabular(),
    headlineMedium = Base.headlineMedium.condensed(FontWeight.Bold, 30, 36).tabular(),
    headlineSmall = Base.headlineSmall.condensed(FontWeight.Bold, 26, 32).tabular(),
    titleLarge = Base.titleLarge.condensed(FontWeight.Bold, 24, 30).tabular(),
    titleMedium = Base.titleMedium.condensed(FontWeight.SemiBold, 18, 24).tabular(),
    titleSmall = Base.titleSmall.tabular(),
    bodyLarge = Base.bodyLarge.tabular(),
    bodyMedium = Base.bodyMedium.tabular(),
    bodySmall = Base.bodySmall.tabular(),
    labelLarge = Base.labelLarge.tabular(),
    labelMedium = Base.labelMedium.tabular(),
    labelSmall = Base.labelSmall.tabular(),
  )
