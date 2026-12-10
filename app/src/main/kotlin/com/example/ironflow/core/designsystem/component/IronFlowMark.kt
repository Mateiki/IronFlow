package com.example.ironflow.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ironflow.core.designsystem.theme.IronFlowTheme

/** Largura e altura do desenho da marca, nas mesmas unidades de [IronFlowMarkShapes]. */
private const val MARK_WIDTH = 58f
private const val MARK_HEIGHT = 42f

/**
 * Peças da marca numa caixa de 58 × 42: a barra, três anilhas crescentes e a trava. É o mesmo
 * desenho do ícone do app (res/drawable/ic_launcher_foreground.xml).
 */
private object IronFlowMarkShapes {
  /** left, top, width, height, corner. */
  val bar = floatArrayOf(0f, 18.5f, 58f, 5f, 2.5f)
  val smallPlates = listOf(floatArrayOf(10f, 12f, 8f, 18f, 2f), floatArrayOf(22f, 6f, 8f, 30f, 2f))
  val topPlate = floatArrayOf(34f, 0f, 8f, 42f, 2f)
  val collar = floatArrayOf(45f, 15f, 3f, 12f, 1f)
}

/**
 * Marca do IronFlow: uma barra com anilhas que crescem da esquerda para a direita. Ferro e
 * progressão no mesmo desenho; a maior anilha usa o âmbar de "carga" (CLAUDE.md §8).
 * Decorativa: não tem descrição de acessibilidade.
 */
@Composable
fun IronFlowMark(
  modifier: Modifier = Modifier,
  plateColor: Color = MaterialTheme.colorScheme.primary,
  topPlateColor: Color = MaterialTheme.colorScheme.tertiary,
  barColor: Color = MaterialTheme.colorScheme.outline,
) {
  Canvas(modifier) {
    val scale = minOf(size.width / MARK_WIDTH, size.height / MARK_HEIGHT)
    val origin =
      Offset((size.width - MARK_WIDTH * scale) / 2f, (size.height - MARK_HEIGHT * scale) / 2f)
    fun piece(shape: FloatArray, color: Color) = drawPiece(shape, color, scale, origin)

    piece(IronFlowMarkShapes.bar, barColor)
    IronFlowMarkShapes.smallPlates.forEach { piece(it, plateColor) }
    piece(IronFlowMarkShapes.topPlate, topPlateColor)
    piece(IronFlowMarkShapes.collar, barColor)
  }
}

private fun DrawScope.drawPiece(shape: FloatArray, color: Color, scale: Float, origin: Offset) {
  val (left, top, width, height) = shape
  val corner = shape[4] * scale
  drawRoundRect(
    color = color,
    topLeft = Offset(origin.x + left * scale, origin.y + top * scale),
    size = Size(width * scale, height * scale),
    cornerRadius = CornerRadius(corner, corner),
  )
}

@Preview(name = "Claro")
@Composable
private fun IronFlowMarkPreview() {
  IronFlowTheme(darkTheme = false) { IronFlowMark(Modifier.size(116.dp, 84.dp)) }
}

@Preview(name = "Escuro", backgroundColor = 0xFF0E1214, showBackground = true)
@Composable
private fun IronFlowMarkDarkPreview() {
  IronFlowTheme(darkTheme = true) { IronFlowMark(Modifier.size(116.dp, 84.dp)) }
}
