package com.example.ironflow.feature.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.PrimaryActionButton
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.Equipment
import com.example.ironflow.core.model.MuscleGroup
import com.example.ironflow.core.ui.labelRes

/**
 * Biblioteca de exercícios. Em [ExercisesMode.Picker], tocar num exercício o adiciona ao dia
 * da rotina e chama [onPicked].
 */
@Composable
fun ExercisesScreen(
  mode: ExercisesMode,
  modifier: Modifier = Modifier,
  onBack: () -> Unit = {},
  onPicked: () -> Unit = {},
  viewModel: ExercisesViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  // O texto da busca fica na UI (atualização síncrona do campo); o ViewModel recebe cada mudança.
  var query by rememberSaveable { mutableStateOf("") }
  LaunchedEffect(query) { viewModel.onQueryChange(query) }

  ExercisesScreen(
    uiState = uiState,
    mode = mode,
    query = query,
    onQueryChange = { query = it },
    onMuscleFilterChange = viewModel::onMuscleFilterChange,
    onExerciseClick = { exercise ->
      if (mode is ExercisesMode.Picker) viewModel.addToDay(mode.dayId, exercise.id, onPicked)
    },
    onCreateExercise = { name, group, equipment ->
      viewModel.createExercise(name, group, equipment) { id ->
        if (mode is ExercisesMode.Picker) viewModel.addToDay(mode.dayId, id, onPicked)
      }
    },
    onUpdateExercise = viewModel::updateExercise,
    onArchiveExercise = viewModel::archiveExercise,
    onBack = onBack,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
  uiState: ExercisesUiState,
  mode: ExercisesMode,
  query: String,
  onQueryChange: (String) -> Unit,
  onMuscleFilterChange: (MuscleGroup?) -> Unit,
  onExerciseClick: (ExerciseItem) -> Unit,
  onCreateExercise: (String, MuscleGroup, Equipment) -> Unit,
  onUpdateExercise: (Long, String, MuscleGroup, Equipment) -> Unit,
  onArchiveExercise: (Long) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCreateDialog by rememberSaveable { mutableStateOf(false) }
  var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
  val isPicker = mode is ExercisesMode.Picker

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {
          Text(stringResource(if (isPicker) R.string.exercises_pick_title else R.string.exercises_title))
        },
        navigationIcon = {
          if (isPicker) {
            IconButton(onClick = onBack) {
              Icon(
                painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.action_back),
              )
            }
          }
        },
      )
    },
    floatingActionButton = {
      PrimaryActionButton(
        text = stringResource(R.string.exercises_new),
        iconRes = R.drawable.ic_add,
        onClick = { showCreateDialog = true },
      )
    },
  ) { innerPadding ->
    Column(Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
      SearchField(
        query = query,
        onQueryChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      )
      when (uiState) {
        ExercisesUiState.Loading ->
          Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is ExercisesUiState.Success -> {
          MuscleFilters(
            groups = uiState.muscleGroups,
            selected = uiState.muscleFilter,
            onSelect = onMuscleFilterChange,
          )
          if (uiState.exercises.isEmpty()) {
            Text(
              text =
                if (uiState.query.isNotBlank()) {
                  stringResource(R.string.exercises_empty_search, uiState.query.trim())
                } else {
                  stringResource(R.string.exercises_empty_filter)
                },
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              // Espaço para o FAB não cobrir o último item.
              contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 88.dp),
            ) {
              items(uiState.exercises, key = { it.id }) { exercise ->
                val clickable = isPicker || exercise.isCustom
                ExerciseRow(
                  exercise = exercise,
                  modifier =
                    if (clickable) {
                      Modifier.clickable {
                        if (isPicker) onExerciseClick(exercise) else editingId = exercise.id
                      }
                    } else {
                      Modifier
                    },
                )
                HorizontalDivider(color = IronFlowTheme.surfaces.cardBorder)
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    ExerciseDialog(
      title = stringResource(R.string.exercise_dialog_new_title),
      confirmLabel = stringResource(R.string.action_create),
      initialName = query.trim(),
      initialMuscleGroup = (uiState as? ExercisesUiState.Success)?.muscleFilter ?: MuscleGroup.CHEST,
      onConfirm = { name, group, equipment ->
        showCreateDialog = false
        onCreateExercise(name, group, equipment)
      },
      onDismiss = { showCreateDialog = false },
    )
  }
  (uiState as? ExercisesUiState.Success)
    ?.exercises
    ?.firstOrNull { it.id == editingId && it.isCustom }
    ?.let { exercise ->
      ExerciseDialog(
        title = stringResource(R.string.exercise_dialog_edit_title),
        confirmLabel = stringResource(R.string.action_save),
        initialName = exercise.name,
        initialMuscleGroup = exercise.muscleGroup,
        initialEquipment = exercise.equipment,
        onConfirm = { name, group, equipment ->
          editingId = null
          onUpdateExercise(exercise.id, name, group, equipment)
        },
        onArchive = {
          editingId = null
          onArchiveExercise(exercise.id)
        },
        onDismiss = { editingId = null },
      )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = modifier,
    placeholder = { Text(stringResource(R.string.exercises_search)) },
    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(
            painterResource(R.drawable.ic_close),
            contentDescription = stringResource(R.string.action_clear_search),
          )
        }
      }
    },
    singleLine = true,
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = IronFlowTheme.surfaces.card,
        unfocusedContainerColor = IronFlowTheme.surfaces.card,
      ),
  )
}

@Composable
private fun MuscleFilters(
  groups: List<MuscleGroup>,
  selected: MuscleGroup?,
  onSelect: (MuscleGroup?) -> Unit,
  modifier: Modifier = Modifier,
) {
  // Filtro ativo em teal sólido, a cor de "ativo" da marca; os inativos ficam no tom dos painéis.
  val chipColors =
    FilterChipDefaults.filterChipColors(
      containerColor = IronFlowTheme.surfaces.card,
      selectedContainerColor = MaterialTheme.colorScheme.primary,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    )
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item {
      FilterChip(
        selected = selected == null,
        onClick = { onSelect(null) },
        label = { Text(stringResource(R.string.exercises_filter_all)) },
        colors = chipColors,
      )
    }
    items(groups) { group ->
      FilterChip(
        selected = selected == group,
        onClick = { onSelect(if (selected == group) null else group) },
        label = { Text(stringResource(group.labelRes())) },
        colors = chipColors,
      )
    }
  }
}

@Composable
private fun ExerciseRow(exercise: ExerciseItem, modifier: Modifier = Modifier) {
  ListItem(
    modifier = modifier,
    headlineContent = { Text(exercise.name, style = MaterialTheme.typography.titleMedium) },
    supportingContent = {
      Text(
        stringResource(
          R.string.exercise_details,
          stringResource(exercise.muscleGroup.labelRes()),
          stringResource(exercise.equipment.labelRes()),
        )
      )
    },
    trailingContent =
      if (exercise.isCustom) {
        {
          Text(
            stringResource(R.string.exercises_custom_badge),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
          )
        }
      } else {
        null
      },
  )
}

private val PreviewState =
  ExercisesUiState.Success(
    exercises =
      listOf(
        ExerciseItem(1, "Agachamento livre com barra", MuscleGroup.QUADRICEPS, Equipment.BARBELL, false),
        ExerciseItem(2, "Rosca 21", MuscleGroup.BICEPS, Equipment.BARBELL, true),
        ExerciseItem(3, "Supino reto com barra", MuscleGroup.CHEST, Equipment.BARBELL, false),
      ),
    muscleGroups = listOf(MuscleGroup.CHEST, MuscleGroup.BICEPS, MuscleGroup.QUADRICEPS),
    muscleFilter = null,
    query = "",
  )

@Composable
private fun PreviewContent(mode: ExercisesMode) {
  ExercisesScreen(
    uiState = PreviewState,
    mode = mode,
    query = "",
    onQueryChange = {},
    onMuscleFilterChange = {},
    onExerciseClick = {},
    onCreateExercise = { _, _, _ -> },
    onUpdateExercise = { _, _, _, _ -> },
    onArchiveExercise = {},
    onBack = {},
  )
}

@Preview(name = "Claro")
@Composable
private fun ExercisesScreenPreview() {
  IronFlowTheme(darkTheme = false) { PreviewContent(ExercisesMode.Library) }
}

@Preview(name = "Escuro")
@Composable
private fun ExercisesScreenDarkPreview() {
  IronFlowTheme(darkTheme = true) { PreviewContent(ExercisesMode.Picker(dayId = 1)) }
}
