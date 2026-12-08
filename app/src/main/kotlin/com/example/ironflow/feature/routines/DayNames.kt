package com.example.ironflow.feature.routines

/** Nome sugerido para o dia na posição [index]: A, B, C… Z; depois disso, 27, 28… */
internal fun suggestedDayName(index: Int): String {
  require(index >= 0) { "index negativo: $index" }
  return if (index < 26) ('A' + index).toString() else (index + 1).toString()
}
