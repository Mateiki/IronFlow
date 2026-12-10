package com.example.ironflow.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString

/** Primeiro número de uma frase, com decimais: "15" em "15 exercícios", "62,5" em "62,5 kg". */
private val FirstNumber = Regex("""\d+([.,]\d+)?""")

/**
 * Frases curtas lado a lado ("3 dias   15 exercícios") com o número de cada uma em destaque, na
 * fonte condensada dos títulos; o resto fica discreto (CLAUDE.md §8: números são protagonistas).
 * As frases chegam prontas e traduzidas, então plurais e textos como "Nenhum exercício" continuam
 * nos recursos de string.
 */
@Composable
fun MetricsText(metrics: List<String>, modifier: Modifier = Modifier) {
  val numberStyle =
    MaterialTheme.typography.titleMedium.toSpanStyle().copy(color = MaterialTheme.colorScheme.onSurface)
  val text = buildAnnotatedString {
    metrics.forEachIndexed { index, metric ->
      // Espaço largo entre as frases, que não se quebram ao meio.
      if (index > 0) append(" ")
      val start = length
      append(metric.replace(' ', ' '))
      FirstNumber.find(metric)?.let { addStyle(numberStyle, start + it.range.first, start + it.range.last + 1) }
    }
  }
  Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = MaterialTheme.typography.titleMedium.lineHeight),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}
