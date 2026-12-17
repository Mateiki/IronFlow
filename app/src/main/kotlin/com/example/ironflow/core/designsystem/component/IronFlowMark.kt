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
private const val MARK_WIDTH = 64f
private const val MARK_HEIGHT = 38f

/**
 * Peças da marca numa caixa de 64 × 38: a barra e, de cada lado, uma anilha grande, uma menor e a
 * trava. É o mesmo desenho do ícone do app (res/drawable/ic_launcher_foreground.xml), deslocado
 * para a origem.
 */
private object IronFlowMarkShapes {
  /** left, top, width, height, corner. */
  val bar = floatArrayOf(0f, 16.5f, 64f, 5f, 2.5f)
  val outerPlates = listOf(floatArrayOf(5f, 0f, 7f, 38f, 2.5f), floatArrayOf(52f, 0f, 7f, 38f, 2.5f))
  val innerPlates = listOf(floatArrayOf(14f, 6f, 5f, 26f, 2f), floatArrayOf(45f, 6f, 5f, 26f, 2f))
  val collars = listOf(floatArrayOf(21f, 12f, 3f, 14f, 1f), floatArrayOf(40f, 12f, 3f, 14f, 1f))
}

/**
 * Marca do IronFlow: uma barra clássica vista de frente, simétrica. As anilhas grandes usam a cor
 * principal e as menores o âmbar de "carga" (CLAUDE.md §8). Decorativa: não tem descrição de
 * acessibilidade.
 */
@Composable
fun IronFlowMark(
  modifier: Modifier = Modifier,
  plateColor: Color = MaterialTheme.colorScheme.primary,
  innerPlateColor: Color = MaterialTheme.colorScheme.tertiary,
  barColor: Color = MaterialTheme.colorScheme.outline,
) {
  Canvas(modifier) {
    val scale = minOf(size.width / MARK_WIDTH, size.height / MARK_HEIGHT)
    val origin =
      Offset((size.width - MARK_WIDTH * scale) / 2f, (size.height - MARK_HEIGHT * scale) / 2f)
    fun piece(shape: FloatArray, color: Color) = drawPiece(shape, color, scale, origin)

    piece(IronFlowMarkShapes.bar, barColor)
    IronFlowMarkShapes.outerPlates.forEach { piece(it, plateColor) }
    IronFlowMarkShapes.innerPlates.forEach { piece(it, innerPlateColor) }
    IronFlowMarkShapes.collars.forEach { piece(it, barColor) }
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
  IronFlowTheme(darkTheme = false) { IronFlowMark(Modifier.size(128.dp, 76.dp)) }
}

@Preview(name = "Escuro", backgroundColor = 0xFF0E1214, showBackground = true)
@Composable
private fun IronFlowMarkDarkPreview() {
  IronFlowTheme(darkTheme = true) { IronFlowMark(Modifier.size(128.dp, 76.dp)) }
}
