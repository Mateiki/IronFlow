package com.example.ironflow.core.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ironflow.R

/** Campo numérico com botões −/+ grandes, para ajustar valores sem digitar (CLAUDE.md §8). */
@Composable
fun NumberStepper(
  label: String,
  valueText: String,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
  modifier: Modifier = Modifier,
  canDecrease: Boolean = true,
  canIncrease: Boolean = true,
) {
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    FilledTonalIconButton(onClick = onDecrease, enabled = canDecrease) {
      Icon(
        painter = painterResource(R.drawable.ic_remove),
        contentDescription = stringResource(R.string.action_decrease, label),
      )
    }
    Text(
      text = valueText,
      modifier = Modifier.widthIn(min = 64.dp),
      style = MaterialTheme.typography.titleLarge,
      textAlign = TextAlign.Center,
    )
    FilledTonalIconButton(onClick = onIncrease, enabled = canIncrease) {
      Icon(
        painter = painterResource(R.drawable.ic_add),
        contentDescription = stringResource(R.string.action_increase, label),
      )
    }
  }
}
