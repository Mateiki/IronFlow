package com.example.ironflow.feature.routines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.ConfirmDialog
import com.example.ironflow.core.designsystem.component.TextInputDialog
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.ui.formatTarget
import com.example.ironflow.core.util.WeightUnit

@Composable
fun RoutineEditorScreen(
  routineId: Long,
  onBack: () -> Unit,
  onAddExercise: (dayId: Long) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: RoutineEditorViewModel =
    hiltViewModel<RoutineEditorViewModel, RoutineEditorViewModel.Factory>(
      creationCallback = { factory -> factory.create(routineId) }
    ),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  RoutineEditorScreen(
    uiState = uiState,
    nextDayName = { viewModel.nextDayName },
    onBack = onBack,
    onSelectDay = viewModel::selectDay,
    onRenameRoutine = viewModel::renameRoutine,
    onDeleteRoutine = viewModel::deleteRoutine,
    onAddDay = viewModel::addDay,
    onRenameDay = viewModel::renameDay,
    onDeleteDay = viewModel::deleteDay,
    onAddExercise = onAddExercise,
    onUpdateTarget = viewModel::updateTarget,
    onRemoveExercise = viewModel::removeExercise,
    onMoveExercise = viewModel::moveExercise,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
  uiState: RoutineEditorUiState,
  nextDayName: () -> String,
  onBack: () -> Unit,
  onSelectDay: (Long) -> Unit,
  onRenameRoutine: (String) -> Unit,
  onDeleteRoutine: () -> Unit,
  onAddDay: (String) -> Unit,
  onRenameDay: (Long, String) -> Unit,
  onDeleteDay: (Long) -> Unit,
  onAddExercise: (Long) -> Unit,
  onUpdateTarget: (Long, ExerciseTarget) -> Unit,
  onRemoveExercise: (Long) -> Unit,
  onMoveExercise: (Long, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  // Diálogos abertos sobrevivem à rotação da tela.
  var showRenameRoutine by rememberSaveable { mutableStateOf(false) }
  var showDeleteRoutine by rememberSaveable { mutableStateOf(false) }
  var showAddDay by rememberSaveable { mutableStateOf(false) }
  var renamingDayId by rememberSaveable { mutableStateOf<Long?>(null) }
  var deletingDayId by rememberSaveable { mutableStateOf<Long?>(null) }
  var editingExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }

  val success = uiState as? RoutineEditorUiState.Success
  val selectedDay = success?.selectedDay

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {
          Text(success?.routineName.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              painterResource(R.drawable.ic_arrow_back),
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        actions = {
          if (success != null) {
            IconButton(onClick = { showRenameRoutine = true }) {
              Icon(
                painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.routine_rename_title),
              )
            }
            OverflowMenu(
              itemLabel = stringResource(R.string.routine_delete),
              onItemClick = { showDeleteRoutine = true },
            )
          }
        },
      )
    },
    floatingActionButton = {
      if (selectedDay != null) {
        ExtendedFloatingActionButton(
          text = { Text(stringResource(R.string.routine_exercise_add)) },
          icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
          onClick = { onAddExercise(selectedDay.id) },
        )
      }
    },
  ) { innerPadding ->
    when (uiState) {
      RoutineEditorUiState.Loading ->
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      RoutineEditorUiState.NotFound -> {
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          Text(stringResource(R.string.routine_not_found))
        }
        LaunchedEffect(Unit) { onBack() }
      }
      is RoutineEditorUiState.Success ->
        Column(Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (uiState.days.isNotEmpty()) {
              PrimaryScrollableTabRow(
                selectedTabIndex = uiState.selectedDayIndex,
                modifier = Modifier.weight(1f),
                edgePadding = 16.dp,
              ) {
                uiState.days.forEachIndexed { index, day ->
                  Tab(
                    selected = index == uiState.selectedDayIndex,
                    onClick = { onSelectDay(day.id) },
                    text = { Text(day.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  )
                }
              }
            } else {
              Box(Modifier.weight(1f))
            }
            IconButton(onClick = { showAddDay = true }) {
              Icon(
                painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.day_add),
              )
            }
          }
          if (selectedDay != null) {
            DayHeader(
              day = selectedDay,
              canDelete = uiState.days.size > 1,
              onRename = { renamingDayId = selectedDay.id },
              onDelete = { deletingDayId = selectedDay.id },
            )
            DayExercises(
              day = selectedDay,
              weightUnit = uiState.weightUnit,
              bottomPadding = innerPadding.calculateBottomPadding(),
              onEdit = { editingExerciseId = it },
              onMove = onMoveExercise,
            )
          }
        }
    }
  }

  if (success == null) return

  if (showRenameRoutine) {
    TextInputDialog(
      title = stringResource(R.string.routine_rename_title),
      label = stringResource(R.string.routine_name_label),
      confirmLabel = stringResource(R.string.action_save),
      initialValue = success.routineName,
      onConfirm = {
        showRenameRoutine = false
        onRenameRoutine(it)
      },
      onDismiss = { showRenameRoutine = false },
    )
  }
  if (showDeleteRoutine) {
    ConfirmDialog(
      title = stringResource(R.string.routine_delete_confirm_title),
      text = stringResource(R.string.routine_delete_confirm_body, success.routineName),
      confirmLabel = stringResource(R.string.action_delete),
      onConfirm = {
        showDeleteRoutine = false
        onDeleteRoutine()
      },
      onDismiss = { showDeleteRoutine = false },
    )
  }
  if (showAddDay) {
    TextInputDialog(
      title = stringResource(R.string.day_add),
      label = stringResource(R.string.day_name_label),
      confirmLabel = stringResource(R.string.action_create),
      initialValue = remember { nextDayName() },
      onConfirm = {
        showAddDay = false
        onAddDay(it)
      },
      onDismiss = { showAddDay = false },
    )
  }
  success.days.firstOrNull { it.id == renamingDayId }?.let { day ->
    TextInputDialog(
      title = stringResource(R.string.day_rename_title),
      label = stringResource(R.string.day_name_label),
      confirmLabel = stringResource(R.string.action_save),
      initialValue = day.name,
      onConfirm = {
        renamingDayId = null
        onRenameDay(day.id, it)
      },
      onDismiss = { renamingDayId = null },
    )
  }
  success.days.firstOrNull { it.id == deletingDayId }?.let { day ->
    ConfirmDialog(
      title = stringResource(R.string.day_delete_confirm_title, day.name),
      text = stringResource(R.string.day_delete_confirm_body),
      confirmLabel = stringResource(R.string.action_delete),
      onConfirm = {
        deletingDayId = null
        onDeleteDay(day.id)
      },
      onDismiss = { deletingDayId = null },
    )
  }
  success.days
    .firstNotNullOfOrNull { day -> day.exercises.firstOrNull { it.id == editingExerciseId } }
    ?.let { exercise ->
      TargetEditorDialog(
        exerciseName = exercise.name,
        initial = exercise.target,
        weightUnit = success.weightUnit,
        onSave = {
          editingExerciseId = null
          onUpdateTarget(exercise.id, it)
        },
        onRemove = {
          editingExerciseId = null
          onRemoveExercise(exercise.id)
        },
        onDismiss = { editingExerciseId = null },
      )
    }
}

@Composable
private fun OverflowMenu(itemLabel: String, onItemClick: () -> Unit) {
  var expanded by remember { mutableStateOf(false) }
  Box {
    IconButton(onClick = { expanded = true }) {
      Icon(
        painterResource(R.drawable.ic_more_vert),
        contentDescription = stringResource(R.string.action_more),
      )
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      DropdownMenuItem(
        text = { Text(itemLabel) },
        onClick = {
          expanded = false
          onItemClick()
        },
      )
    }
  }
}

@Composable
private fun DayHeader(
  day: DayUi,
  canDelete: Boolean,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = exerciseCountText(day.exercises.size),
      modifier = Modifier.weight(1f),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    IconButton(onClick = onRename) {
      Icon(
        painterResource(R.drawable.ic_edit),
        contentDescription = stringResource(R.string.day_rename_title),
      )
    }
    if (canDelete) {
      IconButton(onClick = onDelete) {
        Icon(
          painterResource(R.drawable.ic_delete),
          contentDescription = stringResource(R.string.day_delete),
        )
      }
    }
  }
}

@Composable
private fun DayExercises(
  day: DayUi,
  weightUnit: WeightUnit,
  bottomPadding: Dp,
  onEdit: (Long) -> Unit,
  onMove: (Long, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (day.exercises.isEmpty()) {
    Text(
      text = stringResource(R.string.day_empty),
      modifier = modifier.fillMaxWidth().padding(32.dp),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    return
  }
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    // Espaço para o FAB não cobrir o último exercício.
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 88.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    itemsIndexed(day.exercises, key = { _, item -> item.id }) { index, item ->
      Card(onClick = { onEdit(item.id) }, modifier = Modifier.fillMaxWidth().animateItem()) {
        Row(
          modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(item.name, style = MaterialTheme.typography.titleMedium)
            Text(
              text = formatTarget(item.target, weightUnit),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = { onMove(item.id, -1) }, enabled = index > 0) {
            Icon(
              painterResource(R.drawable.ic_arrow_upward),
              contentDescription = stringResource(R.string.routine_exercise_move_up),
            )
          }
          IconButton(onClick = { onMove(item.id, 1) }, enabled = index < day.exercises.lastIndex) {
            Icon(
              painterResource(R.drawable.ic_arrow_downward),
              contentDescription = stringResource(R.string.routine_exercise_move_down),
            )
          }
        }
      }
    }
  }
}

private val PreviewState =
  RoutineEditorUiState.Success(
    routineName = "ABC Hipertrofia",
    days =
      listOf(
        DayUi(
          id = 1,
          name = "A",
          exercises =
            listOf(
              RoutineExerciseUi(1, "Supino reto com barra", ExerciseTarget(4, 6, 8, 60_000, 120)),
              RoutineExerciseUi(2, "Crucifixo com halteres", ExerciseTarget(3, 10, 12, null, null)),
            ),
        ),
        DayUi(id = 2, name = "B", exercises = emptyList()),
      ),
    selectedDayIndex = 0,
    weightUnit = WeightUnit.KG,
  )

@Composable
private fun PreviewContent() {
  RoutineEditorScreen(
    uiState = PreviewState,
    nextDayName = { "C" },
    onBack = {},
    onSelectDay = {},
    onRenameRoutine = {},
    onDeleteRoutine = {},
    onAddDay = {},
    onRenameDay = { _, _ -> },
    onDeleteDay = {},
    onAddExercise = {},
    onUpdateTarget = { _, _ -> },
    onRemoveExercise = {},
    onMoveExercise = { _, _ -> },
  )
}

@Preview(name = "Claro")
@Composable
private fun RoutineEditorPreview() {
  IronFlowTheme(darkTheme = false) { PreviewContent() }
}

@Preview(name = "Escuro")
@Composable
private fun RoutineEditorDarkPreview() {
  IronFlowTheme(darkTheme = true) { PreviewContent() }
}
