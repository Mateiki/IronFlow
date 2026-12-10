package com.example.ironflow.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.ironflow.core.designsystem.theme.IronFlowTheme

/**
 * Painel de conteúdo da marca: claro, com borda fina e sem sombra (CLAUDE.md §8). Com [lifted], o
 * painel "sai do lugar" enquanto é arrastado: ganha sombra e borda teal.
 */
@Composable
fun IronFlowCard(
  modifier: Modifier = Modifier,
  lifted: Boolean = false,
  content: @Composable ColumnScope.() -> Unit,
) {
  val elevation by animateDpAsState(if (lifted) LiftedElevation else 0.dp, label = "cardElevation")
  Card(
    modifier = modifier,
    colors = panelColors(),
    elevation = CardDefaults.cardElevation(defaultElevation = elevation),
    border = if (lifted) liftedBorder() else panelBorder(),
    content = content,
  )
}

/** Sombra de um item levantado para arrastar. */
val LiftedElevation = 8.dp

/** Borda de um item levantado para arrastar: teal, a cor de "ativo". */
@Composable fun liftedBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)

/** Variante clicável do [IronFlowCard]. */
@Composable
fun IronFlowCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = modifier,
    colors = panelColors(),
    border = panelBorder(),
    content = content,
  )
}

@Composable
private fun panelColors() =
  CardDefaults.cardColors(
    containerColor = IronFlowTheme.surfaces.card,
    contentColor = MaterialTheme.colorScheme.onSurface,
  )

@Composable private fun panelBorder() = BorderStroke(1.dp, IronFlowTheme.surfaces.cardBorder)

/**
 * Ação principal da tela, em teal sólido: a cor de "ativo" da marca. O padrão do Material usa um
 * tom pastel que some no fundo.
 */
@Composable
fun PrimaryActionButton(
  text: String,
  @DrawableRes iconRes: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ExtendedFloatingActionButton(
    text = { Text(text) },
    icon = { Icon(painterResource(iconRes), contentDescription = null) },
    onClick = onClick,
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
  )
}
