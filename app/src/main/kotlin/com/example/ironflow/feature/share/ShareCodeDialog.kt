package com.example.ironflow.feature.share

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import kotlinx.coroutines.launch

/**
 * Compartilhar a divisão como código de texto (CLAUDE.md §7). "Enviar" abre o compartilhamento do
 * Android com uma mensagem que explica como importar; "Copiar código" copia só o código. Nada passa
 * pela internet: quem recebe cola o código no IronFlow.
 */
@Composable
fun ShareCodeDialog(routineName: String, code: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val clipboard = LocalClipboard.current
  val scope = rememberCoroutineScope()
  var copied by rememberSaveable(code) { mutableStateOf(false) }
  val clipLabel = stringResource(R.string.share_clip_label)
  val message = stringResource(R.string.share_message, routineName, code)
  val chooserTitle = stringResource(R.string.share_chooser_title)

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = modifier,
    title = { Text(stringResource(R.string.share_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.share_body))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.small,
          color = IronFlowTheme.surfaces.card,
          border = BorderStroke(1.dp, IronFlowTheme.surfaces.cardBorder),
        ) {
          Text(
            code,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
        OutlinedButton(
          onClick = {
            scope.launch {
              clipboard.setClipEntry(ClipData.newPlainText(clipLabel, code).toClipEntry())
              copied = true
            }
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(stringResource(if (copied) R.string.share_copied else R.string.share_copy))
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val send =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, message)
            }
          context.startActivity(Intent.createChooser(send, chooserTitle))
        }
      ) {
        Text(stringResource(R.string.share_send))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
  )
}

private const val PreviewCode =
  "IF1-4-ILKC3OUAgozclR8ElNLxYy4eIIKUrNzMtXcBSS4WCU4uFgFOCR4FHY8IpRg1GKi4NZgEOCQ-HBFWYhLgFGKTYgn0uCR0gTrst"

@Preview(name = "Claro")
@Composable
private fun ShareCodeDialogPreview() {
  IronFlowTheme(darkTheme = false) { ShareCodeDialog("Push Pull Legs", PreviewCode, onDismiss = {}) }
}

@Preview(name = "Escuro")
@Composable
private fun ShareCodeDialogDarkPreview() {
  IronFlowTheme(darkTheme = true) { ShareCodeDialog("Push Pull Legs", PreviewCode, onDismiss = {}) }
}
