package com.example.ironflow.feature.settings

import android.content.ActivityNotFoundException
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import kotlinx.coroutines.launch

/**
 * Apoiar o IronFlow com uma doação voluntária: copiar a chave PIX e/ou abrir a página de doação no
 * navegador. O app não acessa a rede (quem abre a página é o navegador) e nada é liberado em troca.
 */
@Composable
fun DonationDialog(options: DonationOptions, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val clipboard = LocalClipboard.current
  val scope = rememberCoroutineScope()
  var copied by rememberSaveable { mutableStateOf(false) }
  val clipLabel = stringResource(R.string.donation_pix_label)

  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = modifier,
    title = { Text(stringResource(R.string.donation_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.donation_body))
        options.pixKey?.let { key ->
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.donation_pix_label), style = MaterialTheme.typography.titleSmall)
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.small,
              color = IronFlowTheme.surfaces.card,
              border = BorderStroke(1.dp, IronFlowTheme.surfaces.cardBorder),
            ) {
              Text(key, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedButton(
              onClick = {
                scope.launch {
                  clipboard.setClipEntry(ClipData.newPlainText(clipLabel, key).toClipEntry())
                  copied = true
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(stringResource(if (copied) R.string.donation_pix_copied else R.string.donation_pix_copy))
            }
          }
        }
        // Na largura toda, como "Copiar chave PIX": ao lado de "Fechar" o texto quebrava a linha.
        options.url?.let { url ->
          Button(
            onClick = {
              try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
              } catch (_: ActivityNotFoundException) {
                // Aparelho sem navegador: não há como abrir a página.
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(R.string.donation_open_page))
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
  )
}

private val PreviewOptions = DonationOptions(pixKey = "3f2c9a1e-7b4d-4e8a-9c21-5d6f0b8e4a17", url = "https://example.com/doar")

@Preview(name = "Claro")
@Composable
private fun DonationDialogPreview() {
  IronFlowTheme(darkTheme = false) { DonationDialog(PreviewOptions, onDismiss = {}) }
}

@Preview(name = "Escuro")
@Composable
private fun DonationDialogDarkPreview() {
  IronFlowTheme(darkTheme = true) { DonationDialog(PreviewOptions, onDismiss = {}) }
}
