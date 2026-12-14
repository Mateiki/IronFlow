package com.example.ironflow.feature.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.NumberStepper
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.ui.currentLocale
import com.example.ironflow.core.ui.symbolRes
import com.example.ironflow.core.util.Weight
import com.example.ironflow.core.util.WeightUnit
import java.util.Locale

private const val REST_STEP_SECONDS = 15
private const val REST_MAX_SECONDS = 600

/** Valores de um aquecimento novo: 1 série de 12, sem carga até o usuário digitar. */
private val NewWarmup = SetGroup(sets = 1, repsMin = 12, repsMax = 12, isWarmup = true)

/**
 * Edita os grupos de séries de um exercício da rotina (ex.: 1 × 12 de aquecimento e 3 × 8 com
 * 60 kg) e o descanso. Com [repRange] desligado, cada grupo tem um número fixo de repetições; um
 * grupo com faixa gravada mantém a faixa até o usuário mexer nas repetições dele.
 */
@Composable
internal fun TargetEditorDialog(
  exerciseName: String,
  initial: ExerciseTarget,
  weightUnit: WeightUnit,
  repRange: Boolean,
  onSave: (ExerciseTarget) -> Unit,
  onRemove: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val locale = currentLocale()
  val groups =
    rememberSaveable(saver = GroupDraftListSaver) {
      initial.groups.map { GroupDraft.from(it, weightUnit, locale) }.toMutableStateList()
    }
  // 0 = usar o descanso padrão do app (nulo no banco).
  var restSeconds by rememberSaveable { mutableIntStateOf(initial.restSeconds ?: 0) }
  // Índices dos grupos com carga inválida.
  var weightErrors by rememberSaveable { mutableStateOf(emptyList<Int>()) }

  val save = {
    val weights = groups.map { if (it.weightText.isBlank()) null else Weight.parse(it.weightText, weightUnit) }
    weightErrors = groups.indices.filter { groups[it].weightText.isNotBlank() && weights[it] == null }
    if (weightErrors.isEmpty()) {
      onSave(
        ExerciseTarget(
          groups = groups.mapIndexed { index, draft -> draft.toSetGroup(weights[index]) },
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
        groups.forEachIndexed { index, draft ->
          if (index > 0) HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
          SetGroupEditor(
            index = index,
            draft = draft,
            weightUnit = weightUnit,
            repRange = repRange,
            weightError = index in weightErrors,
            canRemove = groups.size > 1,
            onChange = { changed ->
              if (changed.weightText != draft.weightText) weightErrors = weightErrors - index
              groups[index] = changed
            },
            onRemove = {
              groups.removeAt(index)
              weightErrors = emptyList()
            },
          )
        }
        if (groups.size < ExerciseTarget.MAX_GROUPS) {
          AddGroupButtons(
            onAddWarmup = {
              // O aquecimento entra depois dos que já existem e antes das séries de trabalho.
              val position = groups.indexOfFirst { !it.isWarmup }.takeIf { it >= 0 } ?: groups.size
              groups.add(position, GroupDraft.from(NewWarmup, weightUnit, locale))
              weightErrors = emptyList()
            },
            onAddSets = {
              // Repete o último grupo de trabalho: o caso comum é mudar só a carga ou as reps.
              val last = groups.lastOrNull { !it.isWarmup } ?: GroupDraft.from(SetGroup(), weightUnit, locale)
              groups.add(last.copy(isWarmup = false))
            },
          )
        }
        HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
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

/** Um grupo: cabeçalho com aquecimento e remover, séries, repetições e carga. */
@Composable
private fun SetGroupEditor(
  index: Int,
  draft: GroupDraft,
  weightUnit: WeightUnit,
  repRange: Boolean,
  weightError: Boolean,
  canRemove: Boolean,
  onChange: (GroupDraft) -> Unit,
  onRemove: () -> Unit,
) {
  val setsRange = SetGroup.SETS_RANGE
  val repsRange = SetGroup.REPS_RANGE
  val unitSymbol = stringResource(weightUnit.symbolRes())
  val number = index + 1
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        stringResource(R.string.target_group, number),
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      FilterChip(
        selected = draft.isWarmup,
        onClick = { onChange(draft.copy(isWarmup = !draft.isWarmup)) },
        label = { Text(stringResource(R.string.target_warmup)) },
      )
      if (canRemove) {
        IconButton(onClick = onRemove) {
          Icon(
            painterResource(R.drawable.ic_close),
            contentDescription = stringResource(R.string.target_group_remove, number),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    NumberStepper(
      label = stringResource(R.string.target_sets),
      valueText = draft.sets.toString(),
      onDecrease = { onChange(draft.copy(sets = draft.sets - 1)) },
      onIncrease = { onChange(draft.copy(sets = draft.sets + 1)) },
      canDecrease = draft.sets > setsRange.first,
      canIncrease = draft.sets < setsRange.last,
    )
    if (repRange) {
      NumberStepper(
        label = stringResource(R.string.target_reps_min),
        valueText = draft.repsMin.toString(),
        onDecrease = { onChange(draft.copy(repsMin = draft.repsMin - 1)) },
        onIncrease = {
          val min = draft.repsMin + 1
          onChange(draft.copy(repsMin = min, repsMax = maxOf(draft.repsMax, min)))
        },
        canDecrease = draft.repsMin > repsRange.first,
        canIncrease = draft.repsMin < repsRange.last,
      )
      NumberStepper(
        label = stringResource(R.string.target_reps_max),
        valueText = draft.repsMax.toString(),
        onDecrease = {
          val max = draft.repsMax - 1
          onChange(draft.copy(repsMin = minOf(draft.repsMin, max), repsMax = max))
        },
        onIncrease = { onChange(draft.copy(repsMax = draft.repsMax + 1)) },
        canDecrease = draft.repsMax > repsRange.first,
        canIncrease = draft.repsMax < repsRange.last,
      )
    } else {
      // Número fixo: mexer nas repetições grava mínimo = máximo.
      NumberStepper(
        label = stringResource(R.string.target_reps),
        valueText = draft.repsMin.toString(),
        onDecrease = { onChange(draft.copy(repsMin = draft.repsMin - 1, repsMax = draft.repsMin - 1)) },
        onIncrease = { onChange(draft.copy(repsMin = draft.repsMin + 1, repsMax = draft.repsMin + 1)) },
        canDecrease = draft.repsMin > repsRange.first,
        canIncrease = draft.repsMin < repsRange.last,
      )
    }
    OutlinedTextField(
      value = draft.weightText,
      onValueChange = { onChange(draft.copy(weightText = it)) },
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
  }
}

/** "Adicionar aquecimento" e "Adicionar séries", um embaixo do outro: lado a lado o texto não cabe em 360 dp. */
@Composable
private fun AddGroupButtons(onAddWarmup: () -> Unit, onAddSets: () -> Unit) {
  Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    AddButton(stringResource(R.string.target_add_warmup), onAddWarmup, Modifier.fillMaxWidth())
    AddButton(stringResource(R.string.target_add_sets), onAddSets, Modifier.fillMaxWidth())
  }
}

@Composable
private fun AddButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
  OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
    Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(4.dp))
    Text(label, maxLines = 1)
  }
}

/** Grupo em edição; a carga fica como texto até salvar, para o usuário digitar à vontade. */
private data class GroupDraft(
  val sets: Int,
  val repsMin: Int,
  val repsMax: Int,
  val weightText: String,
  val isWarmup: Boolean,
) {
  fun toSetGroup(weightGrams: Int?): SetGroup = SetGroup(sets, repsMin, repsMax, weightGrams, isWarmup)

  companion object {
    fun from(group: SetGroup, unit: WeightUnit, locale: Locale): GroupDraft =
      GroupDraft(
        sets = group.sets,
        repsMin = group.repsMin,
        repsMax = group.repsMax,
        weightText = group.weightGrams?.let { Weight.format(it, unit, locale) }.orEmpty(),
        isWarmup = group.isWarmup,
      )
  }
}

/** Salva a lista na rotação como valores simples, 5 por grupo. */
private val GroupDraftListSaver =
  listSaver<SnapshotStateList<GroupDraft>, Any>(
    save = { list -> list.flatMap { listOf(it.sets, it.repsMin, it.repsMax, it.weightText, it.isWarmup) } },
    restore = { flat ->
      flat
        .chunked(5)
        .map { GroupDraft(it[0] as Int, it[1] as Int, it[2] as Int, it[3] as String, it[4] as Boolean) }
        .toMutableStateList()
    },
  )
