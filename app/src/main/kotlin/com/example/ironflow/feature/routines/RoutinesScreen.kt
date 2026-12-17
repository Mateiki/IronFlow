package com.example.ironflow.feature.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.component.IronFlowMark
import com.example.ironflow.core.designsystem.component.MetricsText
import com.example.ironflow.core.designsystem.component.PrimaryActionButton
import com.example.ironflow.core.designsystem.component.TextInputDialog
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.RoutineSummary

@Composable
fun RoutinesScreen(
  onOpenRoutine: (Long) -> Unit,
  onImportCode: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: RoutinesViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  RoutinesScreen(
    uiState = uiState,
    onOpenRoutine = onOpenRoutine,
    onCreateRoutine = { name -> viewModel.createRoutine(name, onCreated = onOpenRoutine) },
    onImportCode = onImportCode,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
  uiState: RoutinesUiState,
  onOpenRoutine: (Long) -> Unit,
  onCreateRoutine: (String) -> Unit,
  onImportCode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.routines_title)) },
        actions = { RoutinesMenu(onImportCode = onImportCode) },
      )
    },
    floatingActionButton = {
      PrimaryActionButton(
        text = stringResource(R.string.routines_new),
        iconRes = R.drawable.ic_add,
        onClick = { showCreateDialog = true },
      )
    },
  ) { innerPadding ->
    when (uiState) {
      RoutinesUiState.Loading ->
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      is RoutinesUiState.Success ->
        if (uiState.routines.isEmpty()) {
          EmptyRoutines(onImportCode = onImportCode, modifier = Modifier.fillMaxSize().padding(innerPadding))
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
              PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                // Espaço para o FAB não cobrir o último item.
                bottom = innerPadding.calculateBottomPadding() + 88.dp,
              ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(uiState.routines, key = { it.id }) { routine ->
              RoutineCard(routine = routine, onClick = { onOpenRoutine(routine.id) })
            }
          }
        }
    }
  }

  if (showCreateDialog) {
    TextInputDialog(
      title = stringResource(R.string.routines_new),
      label = stringResource(R.string.routine_name_label),
      confirmLabel = stringResource(R.string.action_create),
      onConfirm = { name ->
        showCreateDialog = false
        onCreateRoutine(name)
      },
      onDismiss = { showCreateDialog = false },
    )
  }
}

/** Menu ⋮ da lista: importar uma divisão a partir de um código de compartilhamento. */
@Composable
private fun RoutinesMenu(onImportCode: () -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    IconButton(onClick = { expanded = true }) {
      Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.action_more))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      DropdownMenuItem(
        text = { Text(stringResource(R.string.import_code)) },
        onClick = {
          expanded = false
          onImportCode()
        },
      )
    }
  }
}

/** Cartão da divisão: o nome e, abaixo, os números (dias e exercícios) em destaque. */
@Composable
private fun RoutineCard(routine: RoutineSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
  IronFlowCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
    Column(
      Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        routine.name,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      MetricsText(
        listOf(
          pluralStringResource(R.plurals.routine_days, routine.dayCount, routine.dayCount),
          exerciseCountText(routine.exerciseCount),
        )
      )
    }
  }
}

@Composable
private fun EmptyRoutines(onImportCode: () -> Unit, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier.padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    IronFlowMark(Modifier.padding(bottom = 24.dp).size(width = 104.dp, height = 62.dp))
    Text(
      stringResource(R.string.routines_empty_title),
      style = MaterialTheme.typography.titleLarge,
      textAlign = TextAlign.Center,
    )
    Text(
      stringResource(R.string.routines_empty_body),
      modifier = Modifier.padding(top = 8.dp),
      // Quebra equilibrada: evita uma linha final com uma palavra só ("A/B/ C.").
      style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Paragraph),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    // Quem recebeu um código de outra pessoa começa por aqui.
    TextButton(onClick = onImportCode, modifier = Modifier.padding(top = 16.dp)) {
      Text(stringResource(R.string.import_code))
    }
  }
}

private val PreviewRoutines =
  listOf(
    RoutineSummary(id = 1, name = "ABC Hipertrofia", dayCount = 3, exerciseCount = 15),
    RoutineSummary(id = 2, name = "Full body", dayCount = 1, exerciseCount = 6),
  )

@Preview(name = "Claro")
@Composable
private fun RoutinesScreenPreview() {
  IronFlowTheme(darkTheme = false) {
    RoutinesScreen(RoutinesUiState.Success(PreviewRoutines), onOpenRoutine = {}, onCreateRoutine = {}, onImportCode = {})
  }
}

@Preview(name = "Escuro")
@Composable
private fun RoutinesScreenDarkPreview() {
  IronFlowTheme(darkTheme = true) {
    RoutinesScreen(RoutinesUiState.Success(emptyList()), onOpenRoutine = {}, onCreateRoutine = {}, onImportCode = {})
  }
}
