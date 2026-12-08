package com.example.ironflow.feature.routines

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
    onToggleDay = viewModel::toggleDay,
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
  onToggleDay: (Long) -> Unit,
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
      if (success != null) {
        ExtendedFloatingActionButton(
          text = { Text(stringResource(R.string.day_add)) },
          icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
          onClick = { showAddDay = true },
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
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          // Espaço no fim para o FAB não cobrir o último dia.
          contentPadding =
            PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = innerPadding.calculateTopPadding() + 8.dp,
              bottom = innerPadding.calculateBottomPadding() + 88.dp,
            ),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(uiState.days, key = { it.id }) { day ->
            DaySection(
              day = day,
              weightUnit = uiState.weightUnit,
              canDelete = uiState.days.size > 1,
              onToggle = { onToggleDay(day.id) },
              onRename = { renamingDayId = day.id },
              onDelete = { deletingDayId = day.id },
              onAddExercise = { onAddExercise(day.id) },
              onEditExercise = { editingExerciseId = it },
              onMoveExercise = onMoveExercise,
              modifier = Modifier.animateItem(),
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

/** Um dia da divisão: o cabeçalho abre e fecha a lista de exercícios. */
@Composable
private fun DaySection(
  day: DayUi,
  weightUnit: WeightUnit,
  canDelete: Boolean,
  onToggle: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onAddExercise: () -> Unit,
  onEditExercise: (Long) -> Unit,
  onMoveExercise: (Long, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(modifier = modifier.fillMaxWidth()) {
    DayHeader(
      day = day,
      canDelete = canDelete,
      onToggle = onToggle,
      onRename = onRename,
      onDelete = onDelete,
    )
    AnimatedVisibility(
      visible = day.isExpanded,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Column {
        HorizontalDivider()
        if (day.exercises.isEmpty()) {
          Text(
            text = stringResource(R.string.day_empty),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        day.exercises.forEachIndexed { index, item ->
          if (index > 0) HorizontalDivider(Modifier.padding(start = 16.dp))
          ExerciseRow(
            item = item,
            weightUnit = weightUnit,
            canMoveUp = index > 0,
            canMoveDown = index < day.exercises.lastIndex,
            onEdit = { onEditExercise(item.id) },
            onMove = { offset -> onMoveExercise(item.id, offset) },
          )
        }
        TextButton(
          onClick = onAddExercise,
          modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
          contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
        ) {
          Icon(
            painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
          )
          Spacer(Modifier.width(ButtonDefaults.IconSpacing))
          Text(stringResource(R.string.routine_exercise_add))
        }
      }
    }
  }
}

/**
 * Cabeçalho do dia. Tocar em qualquer parte dele abre ou fecha o dia; só os botões de renomear e
 * excluir têm ação própria. A seta indica o estado.
 */
@Composable
private fun DayHeader(
  day: DayUi,
  canDelete: Boolean,
  onToggle: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val chevronRotation by animateFloatAsState(if (day.isExpanded) 180f else 0f, label = "chevron")
  val toggleLabel =
    stringResource(if (day.isExpanded) R.string.action_collapse else R.string.action_expand)
  val stateText =
    stringResource(if (day.isExpanded) R.string.state_expanded else R.string.state_collapsed)
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .clickable(onClickLabel = toggleLabel, role = Role.Button, onClick = onToggle)
        .semantics { stateDescription = stateText }
        .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = day.name,
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = exerciseCountText(day.exercises.size),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    IconButton(onClick = onRename) {
      Icon(
        painterResource(R.drawable.ic_edit),
        contentDescription = stringResource(R.string.day_rename_action, day.name),
      )
    }
    if (canDelete) {
      IconButton(onClick = onDelete) {
        Icon(
          painterResource(R.drawable.ic_delete),
          contentDescription = stringResource(R.string.day_delete_action, day.name),
        )
      }
    }
    Icon(
      painterResource(R.drawable.ic_expand_more),
      contentDescription = null,
      modifier = Modifier.padding(start = 4.dp).rotate(chevronRotation),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun ExerciseRow(
  item: RoutineExerciseUi,
  weightUnit: WeightUnit,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onEdit: () -> Unit,
  onMove: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onEdit)
        .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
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
    IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
      Icon(
        painterResource(R.drawable.ic_arrow_upward),
        contentDescription = stringResource(R.string.routine_exercise_move_up),
      )
    }
    IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
      Icon(
        painterResource(R.drawable.ic_arrow_downward),
        contentDescription = stringResource(R.string.routine_exercise_move_down),
      )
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
          name = "Treino A",
          exercises =
            listOf(
              RoutineExerciseUi(1, "Supino reto com barra", ExerciseTarget(4, 6, 8, 60_000, 120)),
              RoutineExerciseUi(2, "Crucifixo com halteres", ExerciseTarget(3, 10, 12, null, null)),
            ),
          isExpanded = true,
        ),
        DayUi(id = 2, name = "Treino B", exercises = emptyList(), isExpanded = true),
        DayUi(
          id = 3,
          name = "Treino C",
          exercises =
            listOf(RoutineExerciseUi(3, "Agachamento livre", ExerciseTarget(4, 6, 8, 100_000, 180))),
          isExpanded = false,
        ),
      ),
    weightUnit = WeightUnit.KG,
  )

@Composable
private fun PreviewContent() {
  RoutineEditorScreen(
    uiState = PreviewState,
    nextDayName = { "D" },
    onBack = {},
    onToggleDay = {},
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
