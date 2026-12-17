package com.example.ironflow.feature.routines

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.ConfirmDialog
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.component.LiftedElevation
import com.example.ironflow.core.designsystem.component.PrimaryActionButton
import com.example.ironflow.core.designsystem.component.liftedBorder
import com.example.ironflow.core.designsystem.component.TextInputDialog
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.ui.currentLocale
import com.example.ironflow.core.ui.formatSetGroup
import com.example.ironflow.core.ui.formatTarget
import com.example.ironflow.core.ui.formatWeight
import com.example.ironflow.core.ui.symbolRes
import com.example.ironflow.core.util.Weight
import com.example.ironflow.core.util.WeightUnit
import com.example.ironflow.domain.progression.ProgressionStatus
import com.example.ironflow.domain.progression.ProgressionStep
import com.example.ironflow.domain.progression.SetGroupKey
import com.example.ironflow.feature.share.ShareCodeDialog
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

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
  val shareCode by viewModel.shareCode.collectAsStateWithLifecycle()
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
    onMoveDay = viewModel::moveDay,
    onApplyProgression = viewModel::applyProgression,
    onSkipProgression = viewModel::skipProgression,
    shareCode = shareCode,
    onShare = viewModel::share,
    onDismissShare = viewModel::dismissShare,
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
  onMoveExercise: (exerciseId: Long, toIndex: Int) -> Unit,
  onMoveDay: (dayId: Long, toIndex: Int) -> Unit,
  onApplyProgression: (dayId: Long, weights: Map<SetGroupKey, Int?>) -> Unit,
  onSkipProgression: (dayId: Long) -> Unit,
  shareCode: String?,
  onShare: () -> Unit,
  onDismissShare: () -> Unit,
  modifier: Modifier = Modifier,
) {
  // Diálogos abertos sobrevivem à rotação da tela.
  var applyingWeightDayId by rememberSaveable { mutableStateOf<Long?>(null) }
  var showRenameRoutine by rememberSaveable { mutableStateOf(false) }
  var showDeleteRoutine by rememberSaveable { mutableStateOf(false) }
  var showAddDay by rememberSaveable { mutableStateOf(false) }
  var renamingDayId by rememberSaveable { mutableStateOf<Long?>(null) }
  var deletingDayId by rememberSaveable { mutableStateOf<Long?>(null) }
  var editingExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
  var removingExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
  // Modo de edição: só nele os dias mostram renomear e excluir, e os exercícios, a lixeira. Fora
  // dele, os cartões mostram o treino e nada mais.
  var isEditing by rememberSaveable { mutableStateOf(false) }

  val success = uiState as? RoutineEditorUiState.Success

  // Na edição, voltar (pelo gesto do sistema ou pela seta) primeiro sai da edição.
  BackHandler(enabled = isEditing) { isEditing = false }

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {
          Text(success?.routineName.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
          IconButton(onClick = { if (isEditing) isEditing = false else onBack() }) {
            Icon(
              painterResource(R.drawable.ic_arrow_back),
              contentDescription = stringResource(R.string.action_back),
            )
          }
        },
        actions = {
          if (success != null) {
            if (isEditing) {
              TextButton(onClick = { isEditing = false }) {
                Text(stringResource(R.string.action_done))
              }
            } else {
              RoutineMenu(
                onRename = { showRenameRoutine = true },
                onEditDays = { isEditing = true },
                onShare = onShare,
                onDelete = { showDeleteRoutine = true },
              )
            }
          }
        },
      )
    },
    floatingActionButton = {
      if (success != null) {
        PrimaryActionButton(
          text = stringResource(R.string.day_add),
          iconRes = R.drawable.ic_add,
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
        DayList(
          days = uiState.days,
          weightUnit = uiState.weightUnit,
          repRange = uiState.repRangeEnabled,
          isEditing = isEditing,
          innerPadding = innerPadding,
          onToggleDay = onToggleDay,
          onRenameDay = { renamingDayId = it },
          onDeleteDay = { deletingDayId = it },
          onMoveDay = onMoveDay,
          onAddExercise = onAddExercise,
          onEditExercise = { editingExerciseId = it },
          onRemoveExercise = { removingExerciseId = it },
          onMoveExercise = onMoveExercise,
          // Passo de reps vai direto; o de carga abre a revisão dos pesos.
          onApplyProgression = { day ->
            if (day.progress?.nextStep == ProgressionStep.WEIGHT) {
              applyingWeightDayId = day.id
            } else {
              onApplyProgression(day.id, emptyMap())
            }
          },
          onSkipProgression = onSkipProgression,
        )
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
    .firstNotNullOfOrNull { day ->
      day.exercises.firstOrNull { it.id == removingExerciseId }?.let { day to it }
    }
    ?.let { (day, exercise) ->
      ConfirmDialog(
        title = stringResource(R.string.routine_exercise_delete_confirm_title, exercise.name),
        text = stringResource(R.string.routine_exercise_delete_confirm_body, day.name),
        confirmLabel = stringResource(R.string.action_remove),
        onConfirm = {
          removingExerciseId = null
          onRemoveExercise(exercise.id)
        },
        onDismiss = { removingExerciseId = null },
      )
    }
  shareCode?.let { code -> ShareCodeDialog(routineName = success.routineName, code = code, onDismiss = onDismissShare) }
  success.days
    .firstOrNull { it.id == applyingWeightDayId && it.isProgressionDue }
    ?.let { day ->
      WeightProgressionDialog(
        dayName = day.name,
        exercises = day.exercises,
        repDecrease = day.progress?.repDecrease ?: 0,
        weightUnit = success.weightUnit,
        repRange = success.repRangeEnabled,
        onApply = { weights ->
          applyingWeightDayId = null
          onApplyProgression(day.id, weights)
        },
        onDismiss = { applyingWeightDayId = null },
      )
    }
  success.days
    .firstNotNullOfOrNull { day -> day.exercises.firstOrNull { it.id == editingExerciseId } }
    ?.let { exercise ->
      TargetEditorDialog(
        exerciseName = exercise.name,
        initial = exercise.target,
        weightUnit = success.weightUnit,
        repRange = success.repRangeEnabled,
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

/**
 * Menu ⋮ da divisão. Tudo o que altera ou compartilha a divisão fica aqui, fora da lista, para os cartões dos dias
 * mostrarem só o treino. Excluir vem por último, separado e em vermelho.
 */
@Composable
private fun RoutineMenu(onRename: () -> Unit, onEditDays: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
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
        text = { Text(stringResource(R.string.routine_rename_title)) },
        onClick = {
          expanded = false
          onRename()
        },
      )
      DropdownMenuItem(
        text = { Text(stringResource(R.string.routine_edit_days)) },
        onClick = {
          expanded = false
          onEditDays()
        },
      )
      DropdownMenuItem(
        text = { Text(stringResource(R.string.routine_share)) },
        onClick = {
          expanded = false
          onShare()
        },
      )
      HorizontalDivider()
      DropdownMenuItem(
        text = { Text(stringResource(R.string.routine_delete), color = MaterialTheme.colorScheme.error) },
        onClick = {
          expanded = false
          onDelete()
        },
      )
    }
  }
}

/**
 * Lista de dias da divisão. Segurar o cabeçalho de um dia e arrastar muda a ordem dos dias; a nova
 * ordem vai para o banco quando o dedo solta.
 */
@Composable
private fun DayList(
  days: List<DayUi>,
  weightUnit: WeightUnit,
  repRange: Boolean,
  isEditing: Boolean,
  innerPadding: PaddingValues,
  onToggleDay: (Long) -> Unit,
  onRenameDay: (Long) -> Unit,
  onDeleteDay: (Long) -> Unit,
  onMoveDay: (dayId: Long, toIndex: Int) -> Unit,
  onAddExercise: (Long) -> Unit,
  onEditExercise: (Long) -> Unit,
  onRemoveExercise: (Long) -> Unit,
  onMoveExercise: (exerciseId: Long, toIndex: Int) -> Unit,
  onApplyProgression: (DayUi) -> Unit,
  onSkipProgression: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  // Ordem local: muda na hora enquanto o dedo arrasta. Quando o banco devolve a ordem salva, a
  // lista que chega substitui esta.
  val orderState = remember(days) { mutableStateOf(days) }
  var orderedDays by orderState
  // O detector de gesto da biblioteca guarda o callback de "soltar" da hora em que começou a ouvir
  // o toque, e a lista pode ter mudado desde então (abrir ou fechar um dia cria uma nova). Por
  // isso, ao soltar, a ordem é lida por estas referências, que apontam sempre para o atual.
  val currentOrderState by rememberUpdatedState(orderState)
  val currentOnMoveDay by rememberUpdatedState(onMoveDay)
  val listState = rememberLazyListState()
  val reorderState =
    rememberReorderableLazyListState(
      lazyListState = listState,
      // Arrastar até a barra do topo ou até o fim da tela rola a lista.
      scrollThresholdPadding =
        PaddingValues(
          top = innerPadding.calculateTopPadding(),
          bottom = innerPadding.calculateBottomPadding(),
        ),
    ) { from, to ->
      orderedDays = orderedDays.toMutableList().apply { add(to.index, removeAt(from.index)) }
      haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    state = listState,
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
    itemsIndexed(orderedDays, key = { _, day -> day.id }) { index, day ->
      ReorderableItem(reorderState, key = day.id) { isDragging ->
        val onDragStarted: (Offset) -> Unit = {
          haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        }
        val onDragStopped = {
          haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
          currentOnMoveDay(day.id, currentOrderState.value.indexOfFirst { it.id == day.id })
        }
        DaySection(
          day = day,
          weightUnit = weightUnit,
          repRange = repRange,
          isEditing = isEditing,
          canDelete = orderedDays.size > 1,
          isDragging = isDragging,
          // Segurar o nome do dia ou arrastar a alça dele: os dois levam ao mesmo gesto.
          headerDragModifier =
            Modifier.longPressDraggableHandle(
              onDragStarted = onDragStarted,
              onDragStopped = onDragStopped,
            ),
          headerHandleModifier =
            Modifier.draggableHandle(onDragStarted = onDragStarted, onDragStopped = onDragStopped),
          onMoveUp = if (index > 0) ({ onMoveDay(day.id, index - 1) }) else null,
          onMoveDown = if (index < orderedDays.lastIndex) ({ onMoveDay(day.id, index + 1) }) else null,
          onToggle = { onToggleDay(day.id) },
          onRename = { onRenameDay(day.id) },
          onDelete = { onDeleteDay(day.id) },
          onAddExercise = { onAddExercise(day.id) },
          onEditExercise = onEditExercise,
          onRemoveExercise = onRemoveExercise,
          onMoveExercise = onMoveExercise,
          onApplyProgression = { onApplyProgression(day) },
          onSkipProgression = { onSkipProgression(day.id) },
        )
      }
    }
  }
}

/**
 * Um dia da divisão: o cabeçalho abre e fecha a lista de exercícios. Segurar um exercício (ou
 * arrastar a alça de duas linhas) muda a ordem dele dentro do dia. Enquanto o dia inteiro é
 * arrastado, os exercícios dele se recolhem: só o cabeçalho viaja, e trocar A com B fica curto.
 */
@Composable
@Suppress("ModifierParameter") // O modificador de arrastar vai na alça, não na raiz.
private fun DaySection(
  day: DayUi,
  weightUnit: WeightUnit,
  repRange: Boolean,
  isEditing: Boolean,
  canDelete: Boolean,
  isDragging: Boolean,
  headerDragModifier: Modifier,
  headerHandleModifier: Modifier,
  onMoveUp: (() -> Unit)?,
  onMoveDown: (() -> Unit)?,
  onToggle: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onAddExercise: () -> Unit,
  onEditExercise: (Long) -> Unit,
  onRemoveExercise: (Long) -> Unit,
  onMoveExercise: (exerciseId: Long, toIndex: Int) -> Unit,
  onApplyProgression: () -> Unit,
  onSkipProgression: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  var orderedExercises by remember(day.exercises) { mutableStateOf(day.exercises) }

  IronFlowCard(modifier = modifier.fillMaxWidth(), lifted = isDragging) {
    DayHeader(
      day = day,
      isEditing = isEditing,
      canDelete = canDelete,
      onToggle = onToggle,
      onRename = onRename,
      onDelete = onDelete,
      onMoveUp = onMoveUp,
      onMoveDown = onMoveDown,
      dragModifier = headerDragModifier,
      handleModifier = headerHandleModifier,
    )
    // A sugestão aparece mesmo com o dia fechado: é o que muda o próximo treino.
    AnimatedVisibility(
      visible = day.isProgressionDue && !isDragging && !isEditing,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      day.progress?.let { progress ->
        ProgressionBanner(
          dayName = day.name,
          status = progress,
          onApply = onApplyProgression,
          onSkip = onSkipProgression,
        )
      }
    }
    AnimatedVisibility(
      visible = day.isExpanded && !isDragging,
      enter = expandVertically() + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Column {
        HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
        if (orderedExercises.isEmpty()) {
          Text(
            text = stringResource(R.string.day_empty),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        ReorderableColumn(
          list = orderedExercises,
          onSettle = { from, to ->
            if (from != to) {
              val moved = orderedExercises[from]
              orderedExercises = orderedExercises.toMutableList().apply { add(to, removeAt(from)) }
              onMoveExercise(moved.id, to)
            }
          },
          onMove = { haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) },
        ) { index, item, isExerciseDragging ->
          key(item.id) {
            ReorderableItem {
              ExerciseRow(
                item = item,
                dayName = day.name,
                weightUnit = weightUnit,
                repRange = repRange,
                isEditing = isEditing,
                showDivider = index > 0,
                isDragging = isExerciseDragging,
                rowDragModifier =
                  Modifier.longPressDraggableHandle(
                    onDragStarted = {
                      haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    },
                    onDragStopped = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) },
                  ),
                handleDragModifier =
                  Modifier.draggableHandle(
                    onDragStarted = {
                      haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    },
                    onDragStopped = { haptic.performHapticFeedback(HapticFeedbackType.GestureEnd) },
                  ),
                onEdit = { onEditExercise(item.id) },
                onRemove = { onRemoveExercise(item.id) },
                onMoveUp = if (index > 0) ({ onMoveExercise(item.id, index - 1) }) else null,
                onMoveDown =
                  if (index < orderedExercises.lastIndex) ({ onMoveExercise(item.id, index + 1) }) else null,
              )
            }
          }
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
 * Cabeçalho do dia. Tocar em qualquer parte dele abre ou fecha o dia; segurar o nome, ou arrastar a
 * alça de duas linhas, muda a ordem dos dias. A seta indica o estado. Renomear e excluir só
 * aparecem no modo de edição (menu ⋮ → "Editar dias"), e são os únicos com ação própria.
 */
@Composable
@Suppress("ModifierParameter") // O modificador de arrastar vai na alça, não na raiz.
private fun DayHeader(
  day: DayUi,
  isEditing: Boolean,
  canDelete: Boolean,
  onToggle: () -> Unit,
  onRename: () -> Unit,
  onDelete: () -> Unit,
  onMoveUp: (() -> Unit)?,
  onMoveDown: (() -> Unit)?,
  dragModifier: Modifier,
  handleModifier: Modifier,
  modifier: Modifier = Modifier,
) {
  val chevronRotation by animateFloatAsState(if (day.isExpanded) 180f else 0f, label = "chevron")
  val toggleLabel =
    stringResource(if (day.isExpanded) R.string.action_collapse else R.string.action_expand)
  val stateText =
    stringResource(if (day.isExpanded) R.string.state_expanded else R.string.state_collapsed)
  val moveActions =
    moveActions(
      upLabel = stringResource(R.string.day_move_up, day.name),
      downLabel = stringResource(R.string.day_move_down, day.name),
      onMoveUp = onMoveUp,
      onMoveDown = onMoveDown,
    )
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 64.dp)
        .clickable(onClickLabel = toggleLabel, role = Role.Button, onClick = onToggle)
        .semantics {
          stateDescription = stateText
          // Quem usa leitor de tela não arrasta: a ordem muda pelo menu de ações.
          customActions = moveActions
        }
        // A alça fica a 4 dp da borda, na mesma coluna das alças dos exercícios.
        .padding(end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Como no exercício, o "segurar" fica só no nome, fora da alça, para os dois não disputarem
    // o mesmo toque.
    Column(
      modifier =
        Modifier.weight(1f).then(dragModifier).padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = day.name,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      DaySubtitle(day)
    }
    // Entram deslizando da direita ao abrir a edição e saem ao concluir.
    AnimatedVisibility(visible = isEditing) {
      Row {
        IconButton(onClick = onRename, colors = secondaryActionColors()) {
          Icon(
            painterResource(R.drawable.ic_edit),
            contentDescription = stringResource(R.string.day_rename_action, day.name),
          )
        }
        if (canDelete) {
          IconButton(
            onClick = onDelete,
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error),
          ) {
            Icon(
              painterResource(R.drawable.ic_delete),
              contentDescription = stringResource(R.string.day_delete_action, day.name),
            )
          }
        }
      }
    }
    Icon(
      painterResource(R.drawable.ic_expand_more),
      contentDescription = null,
      modifier = Modifier.padding(start = 4.dp).rotate(chevronRotation),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    DragHandle(handleModifier)
  }
}

/**
 * "4 exercícios" e, com a progressão ligada, os treinos do passo atual: "· 3/4 treinos", em âmbar
 * quando o passo está pronto.
 */
@Composable
private fun DaySubtitle(day: DayUi) {
  val progress = day.progress
  val separator = stringResource(R.string.target_separator)
  val progressText =
    progress?.let {
      pluralStringResource(R.plurals.day_progress, it.workoutsNeeded, it.workoutsDone.coerceAtMost(it.workoutsNeeded), it.workoutsNeeded)
    }
  val amber = MaterialTheme.colorScheme.tertiary
  val text = buildAnnotatedString {
    append(exerciseCountText(day.exercises.size))
    if (progressText != null) {
      append(separator)
      if (day.isProgressionDue) withStyle(SpanStyle(color = amber)) { append(progressText) } else append(progressText)
    }
  }
  Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Sugestão de progressão do dia, em âmbar (a cor de sugestões, CLAUDE.md §8). "Aplicar" muda os
 * alvos (no passo de carga, depois de revisar os pesos); "Pular" só recomeça a contagem.
 */
@Composable
private fun ProgressionBanner(
  dayName: String,
  status: ProgressionStatus,
  onApply: () -> Unit,
  onSkip: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val amber = MaterialTheme.colorScheme.tertiary
  val isWeightStep = status.nextStep == ProgressionStep.WEIGHT
  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        .background(amber.copy(alpha = 0.10f), MaterialTheme.shapes.medium)
        .border(1.dp, amber.copy(alpha = 0.55f), MaterialTheme.shapes.medium)
        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(painterResource(R.drawable.ic_trending_up), contentDescription = null, tint = amber)
      Spacer(Modifier.width(8.dp))
      Text(
        text =
          stringResource(if (isWeightStep) R.string.progression_due_weight_title else R.string.progression_due_reps_title),
        style = MaterialTheme.typography.titleMedium,
        color = amber,
      )
    }
    Text(
      text =
        if (isWeightStep) {
          pluralStringResource(R.plurals.progression_due_weight_body, status.repSteps, status.repSteps, status.repDecrease)
        } else {
          pluralStringResource(R.plurals.progression_due_reps_body, status.workoutsDone, status.workoutsDone, dayName)
        },
      modifier = Modifier.padding(end = 8.dp),
      style = MaterialTheme.typography.bodyMedium,
    )
    Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(stringResource(R.string.progression_skip), color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(
        onClick = onApply,
        modifier = Modifier.heightIn(min = 48.dp),
        colors =
          ButtonDefaults.buttonColors(containerColor = amber, contentColor = MaterialTheme.colorScheme.onTertiary),
      ) {
        Text(stringResource(R.string.progression_apply))
      }
    }
  }
}

/**
 * Revisão do passo de carga: cada grupo de séries de trabalho vem com a carga +10% sugerida, que o
 * usuário troca pelo peso que existe (24,2 kg → 24 kg). Campo vazio deixa o grupo sem carga. O
 * aquecimento não aparece: ele não muda.
 */
@Composable
private fun WeightProgressionDialog(
  dayName: String,
  exercises: List<RoutineExerciseUi>,
  repDecrease: Int,
  weightUnit: WeightUnit,
  repRange: Boolean,
  onApply: (Map<SetGroupKey, Int?>) -> Unit,
  onDismiss: () -> Unit,
) {
  val locale = currentLocale()
  // Um campo por grupo de trabalho, na ordem da tela.
  val fields = remember(exercises) {
    exercises.flatMap { exercise ->
      exercise.target.groups.withIndex().filterNot { it.value.isWarmup }.map { (index, group) ->
        WeightField(exercise, SetGroupKey(exercise.id, index), group, exercise.suggestedWeights.getOrNull(index))
      }
    }
  }
  var texts by rememberSaveable {
    mutableStateOf(fields.map { field -> field.suggested?.let { Weight.format(it, weightUnit, locale) }.orEmpty() })
  }
  var invalid by rememberSaveable { mutableStateOf(emptyList<Int>()) }
  val unitSymbol = stringResource(weightUnit.symbolRes())
  val submit = {
    val parsed = texts.map { text -> if (text.isBlank()) null else Weight.parse(text, weightUnit) }
    invalid = texts.indices.filter { texts[it].isNotBlank() && parsed[it] == null }
    if (invalid.isEmpty()) onApply(fields.indices.associate { fields[it].key to parsed[it] })
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.progression_weight_dialog_title, dayName)) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          stringResource(R.string.progression_weight_dialog_body, repDecrease),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        fields.forEachIndexed { index, field ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // O nome do exercício só no primeiro grupo dele.
            if (index == 0 || fields[index - 1].exercise.id != field.exercise.id) {
              Text(field.exercise.name, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
            }
            val sets = formatSetGroup(field.group.copy(weightGrams = null), weightUnit, repRange)
            Text(
              text =
                field.group.weightGrams?.let {
                  stringResource(R.string.progression_weight_group_before, sets, formatWeight(it, weightUnit))
                } ?: stringResource(R.string.progression_weight_group_before_none, sets),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = texts[index],
              onValueChange = { value ->
                texts = texts.toMutableList().also { it[index] = value }
                invalid = invalid - index
              },
              modifier = Modifier.fillMaxWidth(),
              label = { Text(stringResource(R.string.progression_weight_field, unitSymbol)) },
              singleLine = true,
              isError = index in invalid,
              supportingText =
                if (index in invalid) {
                  { Text(stringResource(R.string.error_weight_invalid)) }
                } else {
                  null
                },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
          }
        }
      }
    },
    confirmButton = { TextButton(onClick = submit) { Text(stringResource(R.string.progression_apply)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
  )
}

/** Um campo da revisão de carga: o grupo [key] de [exercise] e a carga +10% sugerida. */
private data class WeightField(
  val exercise: RoutineExerciseUi,
  val key: SetGroupKey,
  val group: SetGroup,
  val suggested: Int?,
)

/**
 * Alça de duas linhas: arrasta na hora, sem precisar segurar. Decorativa para o leitor de tela, que
 * usa as ações de mover.
 */
@Composable
private fun DragHandle(modifier: Modifier = Modifier) {
  Box(modifier = modifier.size(48.dp), contentAlignment = Alignment.Center) {
    Icon(
      painterResource(R.drawable.ic_drag_handle),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/**
 * Exercício do dia. Tocar abre o alvo; segurar em qualquer parte, ou arrastar a alça de duas linhas,
 * muda a ordem. Enquanto é arrastado, a linha sobe com sombra e borda teal. No modo de edição, a
 * lixeira vermelha entra antes da alça; tocar nela pede confirmação, sem abrir o alvo.
 */
@Composable
@Suppress("ModifierParameter") // O modificador de arrastar vai na alça, não na raiz.
private fun ExerciseRow(
  item: RoutineExerciseUi,
  dayName: String,
  weightUnit: WeightUnit,
  repRange: Boolean,
  isEditing: Boolean,
  showDivider: Boolean,
  isDragging: Boolean,
  rowDragModifier: Modifier,
  handleDragModifier: Modifier,
  onEdit: () -> Unit,
  onRemove: () -> Unit,
  onMoveUp: (() -> Unit)?,
  onMoveDown: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val elevation by animateDpAsState(if (isDragging) LiftedElevation else 0.dp, label = "rowElevation")
  val moveActions =
    moveActions(
      upLabel = stringResource(R.string.routine_exercise_move_up),
      downLabel = stringResource(R.string.routine_exercise_move_down),
      onMoveUp = onMoveUp,
      onMoveDown = onMoveDown,
    )
  Surface(
    modifier = modifier,
    color = IronFlowTheme.surfaces.card,
    shadowElevation = elevation,
    border = if (isDragging) liftedBorder() else null,
  ) {
    Column {
      if (showDivider) {
        // Some enquanto a linha é arrastada, sem mudar a altura dela.
        HorizontalDivider(
          Modifier.padding(start = 16.dp).alpha(if (isDragging) 0f else 1f),
          color = IronFlowTheme.surfaces.cardBorder,
        )
      }
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clickable(onClick = onEdit)
            .semantics { customActions = moveActions }
            .padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // O "segurar para arrastar" fica só no texto, fora da alça: com os dois no mesmo lugar, o
        // dedo parado na alça disparava os dois gestos, um cancelava o outro e nada se movia.
        Column(
          modifier =
            Modifier.weight(1f)
              .then(rowDragModifier)
              .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(item.name, style = MaterialTheme.typography.titleMedium)
          Text(
            text = formatTarget(item.target, weightUnit, repRange),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AnimatedVisibility(visible = isEditing) {
          IconButton(
            onClick = onRemove,
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.error),
          ) {
            Icon(
              painterResource(R.drawable.ic_delete),
              contentDescription = stringResource(R.string.routine_exercise_delete_action, item.name, dayName),
            )
          }
        }
        DragHandle(handleDragModifier)
      }
    }
  }
}

/** Ações "mover para cima/baixo" do menu do leitor de tela; só as que fazem sentido na posição. */
private fun moveActions(
  upLabel: String,
  downLabel: String,
  onMoveUp: (() -> Unit)?,
  onMoveDown: (() -> Unit)?,
): List<CustomAccessibilityAction> = buildList {
  onMoveUp?.let { move -> add(CustomAccessibilityAction(upLabel) { move(); true }) }
  onMoveDown?.let { move -> add(CustomAccessibilityAction(downLabel) { move(); true }) }
}

/** Ações secundárias dentro dos cartões ficam em cinza para o nome e os números se destacarem. */
@Composable
private fun secondaryActionColors() =
  IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)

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
              RoutineExerciseUi(
                1,
                "Supino reto com barra",
                ExerciseTarget(
                  groups =
                    listOf(
                      SetGroup(sets = 1, repsMin = 12, repsMax = 12, weightGrams = 30_000, isWarmup = true),
                      SetGroup(sets = 3, repsMin = 8, repsMax = 8, weightGrams = 60_000),
                    ),
                  restSeconds = 120,
                ),
              ),
              RoutineExerciseUi(2, "Crucifixo com halteres", ExerciseTarget(3, 10, 12, null, null)),
            ),
          isExpanded = true,
          progress = ProgressionStatus(workoutsDone = 3, workoutsNeeded = 3, nextStep = ProgressionStep.REPS),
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
    onMoveDay = { _, _ -> },
    onApplyProgression = { _, _ -> },
    onSkipProgression = {},
    shareCode = null,
    onShare = {},
    onDismissShare = {},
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
