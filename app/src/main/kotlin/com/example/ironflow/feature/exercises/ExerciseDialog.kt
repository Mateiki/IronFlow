package com.example.ironflow.feature.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.SelectField
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.ui.labelRes

/**
 * Cria ou edita um exercício personalizado. Com [onArchive] não nulo, mostra a opção de
 * arquivar (só na edição).
 */
@Composable
internal fun ExerciseDialog(
  title: String,
  confirmLabel: String,
  onConfirm: (name: String, muscleGroup: MuscleGroup, equipment: Equipment) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  initialName: String = "",
  initialMuscleGroup: MuscleGroup = MuscleGroup.CHEST,
  initialEquipment: Equipment = Equipment.BARBELL,
  onArchive: (() -> Unit)? = null,
) {
  var name by rememberSaveable { mutableStateOf(initialName) }
  var muscleGroup by rememberSaveable { mutableStateOf(initialMuscleGroup) }
  var equipment by rememberSaveable { mutableStateOf(initialEquipment) }
  var showError by rememberSaveable { mutableStateOf(false) }

  AlertDialog(
    modifier = modifier,
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            showError = false
          },
          modifier = Modifier.fillMaxWidth(),
          label = { Text(stringResource(R.string.exercise_name_label)) },
          singleLine = true,
          isError = showError,
          supportingText =
            if (showError) {
              { Text(stringResource(R.string.error_name_required)) }
            } else {
              null
            },
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        SelectField(
          label = stringResource(R.string.exercise_muscle_label),
          selected = muscleGroup,
          options = MuscleGroup.entries,
          optionLabel = { stringResource(it.labelRes()) },
          onSelect = { muscleGroup = it },
          modifier = Modifier.fillMaxWidth(),
        )
        SelectField(
          label = stringResource(R.string.exercise_equipment_label),
          selected = equipment,
          options = Equipment.entries,
          optionLabel = { stringResource(it.labelRes()) },
          onSelect = { equipment = it },
          modifier = Modifier.fillMaxWidth(),
        )
        if (onArchive != null) {
          Text(
            text = stringResource(R.string.exercise_archive_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TextButton(onClick = onArchive) {
            Text(stringResource(R.string.action_archive), color = MaterialTheme.colorScheme.error)
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          if (name.isBlank()) showError = true else onConfirm(name.trim(), muscleGroup, equipment)
        }
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
