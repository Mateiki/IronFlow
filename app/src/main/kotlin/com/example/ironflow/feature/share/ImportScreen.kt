package com.example.ironflow.feature.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.component.MetricsText
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.ui.formatTarget
import com.example.ironflow.core.util.WeightUnit
import com.example.ironflow.feature.routines.exerciseCountText
import kotlinx.coroutines.launch

@Composable
fun ImportScreen(
  onBack: () -> Unit,
  onImported: (routineId: Long) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ImportViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  ImportScreen(
    uiState = uiState,
    onBack = onBack,
    onTextChange = viewModel::onTextChange,
    onImport = { viewModel.import(onImported) },
    modifier = modifier,
  )
}

/**
 * Importar uma divisão: colar o código (ou a mensagem inteira que o contém), conferir a prévia e
 * importar. Colar e Importar ficam embaixo, ao alcance do polegar (CLAUDE.md §8).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
  uiState: ImportUiState,
  onBack: () -> Unit,
  onTextChange: (String) -> Unit,
  onImport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboard.current
  val scope = rememberCoroutineScope()

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.import_title)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
          }
        },
      )
    },
    bottomBar = {
      Row(
        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = {
            scope.launch {
              val clip = clipboard.getClipEntry()?.clipData ?: return@launch
              if (clip.itemCount > 0) onTextChange(clip.getItemAt(0).coerceToText(context).toString())
            }
          },
          modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) {
          Text(stringResource(R.string.import_paste))
        }
        Button(onClick = onImport, enabled = uiState.canImport, modifier = Modifier.weight(2f).heightIn(min = 56.dp)) {
          Text(stringResource(R.string.import_action))
        }
      }
    },
  ) { innerPadding ->
    Column(
      Modifier.fillMaxSize()
        .padding(innerPadding)
        .consumeWindowInsets(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      OutlinedTextField(
        value = uiState.text,
        onValueChange = onTextChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.import_code_label)) },
        placeholder = { Text(stringResource(R.string.import_code_placeholder)) },
        trailingIcon =
          if (uiState.text.isNotEmpty()) {
            {
              IconButton(onClick = { onTextChange("") }) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.import_clear))
              }
            }
          } else {
            null
          },
        isError = uiState.status is ImportStatus.Error,
        minLines = 3,
        maxLines = 5,
      )
      when (val status = uiState.status) {
        ImportStatus.Empty ->
          Text(
            stringResource(R.string.import_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        is ImportStatus.Error ->
          Text(
            stringResource(status.error.messageRes()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
          )
        is ImportStatus.Ready -> ImportPreviewCard(status, uiState.weightUnit, uiState.repRangeEnabled)
      }
    }
  }
}

/** Prévia do que será criado: nome, números, cada dia com os exercícios e alvos, e o que não vem junto. */
@Composable
private fun ImportPreviewCard(status: ImportStatus.Ready, weightUnit: WeightUnit, repRange: Boolean) {
  IronFlowCard(Modifier.fillMaxWidth()) {
    Column(
      Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(status.name, style = MaterialTheme.typography.titleLarge)
        MetricsText(
          listOf(
            pluralStringResource(R.plurals.routine_days, status.days.size, status.days.size),
            exerciseCountText(status.days.sumOf { it.exercises.size }),
          )
        )
      }
      status.days.forEach { day ->
        HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
        Text(day.name, style = MaterialTheme.typography.titleMedium)
        day.exercises.forEach { exercise ->
          Column {
            Text(exercise.name, style = MaterialTheme.typography.bodyLarge)
            Text(
              formatTarget(exercise.target, weightUnit, repRange),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
      if (status.newExercises.isNotEmpty()) {
        Text(
          stringResource(R.string.import_new_exercises, status.newExercises.joinToString(", ")),
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      Text(
        stringResource(R.string.import_not_included),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

private fun ImportError.messageRes(): Int =
  when (this) {
    ImportError.NO_CODE -> R.string.import_error_no_code
    ImportError.INVALID -> R.string.import_error_invalid
    ImportError.NEWER_VERSION -> R.string.import_error_newer_version
    ImportError.UNKNOWN_EXERCISE -> R.string.import_error_unknown_exercise
  }

private val PreviewReady =
  ImportUiState(
    text = "IF1-4-ILKC3OUAgozclR8ElNLxYy4eIIKUrNzMtXcBSS4WCU4uFgFOCR4FHY8IpRg1GKi4NZgEOCQ",
    status =
      ImportStatus.Ready(
        name = "Push Pull Legs",
        days =
          listOf(
            ImportDayUi(
              "Treino A",
              listOf(
                ImportExerciseUi(
                  "Supino reto com barra",
                  ExerciseTarget(listOf(SetGroup(1, 12, 12, 30_000, isWarmup = true), SetGroup(3, 8, 8, 60_000))),
                ),
                ImportExerciseUi("Crucifixo na polia alta", ExerciseTarget(3, 10, 12)),
              ),
            ),
            ImportDayUi("Treino B", listOf(ImportExerciseUi("Elevação pélvica", ExerciseTarget(4, 6, 8, 102_500)))),
          ),
        newExercises = listOf("Crucifixo na polia alta"),
      ),
  )

@Preview(name = "Claro")
@Composable
private fun ImportScreenPreview() {
  IronFlowTheme(darkTheme = false) { ImportScreen(PreviewReady, onBack = {}, onTextChange = {}, onImport = {}) }
}

@Preview(name = "Escuro")
@Composable
private fun ImportScreenErrorPreview() {
  IronFlowTheme(darkTheme = true) {
    ImportScreen(
      ImportUiState(text = "IF1-4-ILKC3OUA", status = ImportStatus.Error(ImportError.INVALID)),
      onBack = {},
      onTextChange = {},
      onImport = {},
    )
  }
}
