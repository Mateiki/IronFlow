package com.example.ironflow.feature.routines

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.NumberStepper
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.ui.currentLocale
import com.example.ironflow.core.ui.symbolRes
import com.example.ironflow.core.util.Weight
import com.example.ironflow.core.util.WeightUnit

private const val REST_STEP_SECONDS = 15
private const val REST_MAX_SECONDS = 600

/** Edita séries, faixa de repetições, carga alvo e descanso de um exercício da rotina. */
@Composable
internal fun TargetEditorDialog(
  exerciseName: String,
  initial: ExerciseTarget,
  weightUnit: WeightUnit,
  onSave: (ExerciseTarget) -> Unit,
  onRemove: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val locale = currentLocale()
  var sets by rememberSaveable { mutableIntStateOf(initial.sets) }
  var repsMin by rememberSaveable { mutableIntStateOf(initial.repsMin) }
  var repsMax by rememberSaveable { mutableIntStateOf(initial.repsMax) }
  // 0 = usar o descanso padrão do app (nulo no banco).
  var restSeconds by rememberSaveable { mutableIntStateOf(initial.restSeconds ?: 0) }
  var weightText by rememberSaveable {
    mutableStateOf(initial.weightGrams?.let { Weight.format(it, weightUnit, locale) }.orEmpty())
  }
  var weightError by rememberSaveable { mutableStateOf(false) }
  val unitSymbol = stringResource(weightUnit.symbolRes())

  val save = {
    val weightGrams = if (weightText.isBlank()) null else Weight.parse(weightText, weightUnit)
    if (weightText.isNotBlank() && weightGrams == null) {
      weightError = true
    } else {
      onSave(
        ExerciseTarget(
          sets = sets,
          repsMin = repsMin,
          repsMax = repsMax,
          weightGrams = weightGrams,
          restSeconds = restSeconds.takeIf { it > 0 },
        )
      )
    }
  }

  AlertDialog(
    modifier = modifier,
    onDismissRequest = onDismiss,
    title = { Text(exerciseName) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val setsRange = ExerciseTarget.SETS_RANGE
        val repsRange = ExerciseTarget.REPS_RANGE
        NumberStepper(
          label = stringResource(R.string.target_sets),
          valueText = sets.toString(),
          onDecrease = { sets-- },
          onIncrease = { sets++ },
          canDecrease = sets > setsRange.first,
          canIncrease = sets < setsRange.last,
        )
        NumberStepper(
          label = stringResource(R.string.target_reps_min),
          valueText = repsMin.toString(),
          onDecrease = { repsMin-- },
          onIncrease = {
            repsMin++
            if (repsMax < repsMin) repsMax = repsMin
          },
          canDecrease = repsMin > repsRange.first,
          canIncrease = repsMin < repsRange.last,
        )
        NumberStepper(
          label = stringResource(R.string.target_reps_max),
          valueText = repsMax.toString(),
          onDecrease = {
            repsMax--
            if (repsMin > repsMax) repsMin = repsMax
          },
          onIncrease = { repsMax++ },
          canDecrease = repsMax > repsRange.first,
          canIncrease = repsMax < repsRange.last,
        )
        NumberStepper(
          label = stringResource(R.string.target_rest_label),
          valueText =
            if (restSeconds == 0) {
              stringResource(R.string.target_rest_default)
            } else {
              stringResource(R.string.target_rest_value, restSeconds)
            },
          onDecrease = { restSeconds = (restSeconds - REST_STEP_SECONDS).coerceAtLeast(0) },
          onIncrease = { restSeconds = (restSeconds + REST_STEP_SECONDS).coerceAtMost(REST_MAX_SECONDS) },
          canDecrease = restSeconds > 0,
          canIncrease = restSeconds < REST_MAX_SECONDS,
        )
        OutlinedTextField(
          value = weightText,
          onValueChange = {
            weightText = it
            weightError = false
          },
          modifier = Modifier.fillMaxWidth(),
          label = { Text(stringResource(R.string.target_weight_label, unitSymbol)) },
          placeholder = { Text(stringResource(R.string.target_weight_hint)) },
          suffix = { Text(unitSymbol) },
          singleLine = true,
          isError = weightError,
          supportingText =
            if (weightError) {
              { Text(stringResource(R.string.error_weight_invalid)) }
            } else {
              null
            },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        TextButton(onClick = onRemove) {
          Text(
            stringResource(R.string.routine_exercise_remove),
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = { TextButton(onClick = save) { Text(stringResource(R.string.action_save)) } },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
