package com.example.ironflow.core.util

import java.text.Normalizer
import java.util.Locale

private val CombiningMarks = Regex("""\p{Mn}+""")

/** Normaliza texto para busca: sem acentos, minúsculo e sem espaços nas pontas. */
fun String.normalizedForSearch(): String =
  Normalizer.normalize(trim(), Normalizer.Form.NFD).replace(CombiningMarks, "").lowercase(Locale.ROOT)
