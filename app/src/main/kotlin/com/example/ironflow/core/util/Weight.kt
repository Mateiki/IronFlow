package com.example.ironflow.core.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/** Unidade de carga exibida ao usuário. O banco sempre guarda gramas (CLAUDE.md §5). */
enum class WeightUnit {
  KG,
  LB;

  companion object {
    /** Padrão pela região do aparelho: EUA usa libras, as demais regiões usam quilos. */
    fun defaultFor(locale: Locale): WeightUnit = if (locale.country == "US") LB else KG
  }
}

/** Conversão e formatação de cargas. Kotlin puro, testável na JVM. */
object Weight {
  const val GRAMS_PER_KG = 1000.0
  const val GRAMS_PER_LB = 453.59237

  /** Maior carga aceita na entrada de dados, em gramas (1000 kg). */
  const val MAX_GRAMS = 1_000_000

  fun toGrams(value: Double, unit: WeightUnit): Int =
    when (unit) {
      WeightUnit.KG -> value * GRAMS_PER_KG
      WeightUnit.LB -> value * GRAMS_PER_LB
    }.roundToInt()

  fun fromGrams(grams: Int, unit: WeightUnit): Double =
    when (unit) {
      WeightUnit.KG -> grams / GRAMS_PER_KG
      WeightUnit.LB -> grams / GRAMS_PER_LB
    }

  /**
   * Formata a carga no locale informado, sem a unidade: "62,5" em pt-BR, "62.5" em inglês.
   * Quilos usam até 2 casas (61,25); libras usam até 1 casa (135 ou 132,5).
   */
  fun format(grams: Int, unit: WeightUnit, locale: Locale): String {
    val format =
      NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        minimumFractionDigits = 0
        maximumFractionDigits = if (unit == WeightUnit.KG) 2 else 1
      }
    return format.format(fromGrams(grams, unit))
  }

  /**
   * Lê o texto digitado pelo usuário (aceita vírgula ou ponto como separador decimal) e devolve
   * gramas, ou nulo se o texto não for uma carga válida.
   */
  fun parse(text: String, unit: WeightUnit): Int? {
    val normalized = text.trim().replace(',', '.')
    if (normalized.isEmpty() || normalized.count { it == '.' } > 1) return null
    val value = normalized.toDoubleOrNull() ?: return null
    if (value.isNaN() || value < 0) return null
    val grams = toGrams(value, unit)
    return grams.takeIf { it <= MAX_GRAMS }
  }
}
