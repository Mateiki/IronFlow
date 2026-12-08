package com.example.ironflow.core.designsystem.component

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import com.example.ironflow.R

/** Diálogo com um campo de texto (nome de rotina, de dia etc.). Não aceita nome vazio. */
@Composable
fun TextInputDialog(
  title: String,
  label: String,
  confirmLabel: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  initialValue: String = "",
) {
  var value by
    rememberSaveable(stateSaver = TextFieldValue.Saver) {
      mutableStateOf(TextFieldValue(initialValue, TextRange(0, initialValue.length)))
    }
  var showError by rememberSaveable { mutableStateOf(false) }
  val focusRequester = remember { FocusRequester() }
  val submit = { if (value.text.isBlank()) showError = true else onConfirm(value.text.trim()) }

  AlertDialog(
    modifier = modifier,
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      OutlinedTextField(
        value = value,
        onValueChange = {
          value = it
          showError = false
        },
        modifier = Modifier.focusRequester(focusRequester),
        label = { Text(label) },
        singleLine = true,
        isError = showError,
        supportingText =
          if (showError) {
            { Text(stringResource(R.string.error_name_required)) }
          } else {
            null
          },
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
          ),
        keyboardActions = KeyboardActions(onDone = { submit() }),
      )
    },
    confirmButton = { TextButton(onClick = submit) { Text(confirmLabel) } },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )

  LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
}

/** Confirmação de ação destrutiva: o botão de confirmar usa a cor de erro. */
@Composable
fun ConfirmDialog(
  title: String,
  text: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AlertDialog(
    modifier = modifier,
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = {
      TextButton(onClick = onConfirm) { Text(confirmLabel, color = MaterialTheme.colorScheme.error) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
