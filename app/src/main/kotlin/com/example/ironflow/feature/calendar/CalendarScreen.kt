package com.example.ironflow.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.ConfirmDialog
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.component.MetricsText
import com.example.ironflow.core.designsystem.component.SelectField
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.CompletedWorkout
import com.example.ironflow.core.model.DayOption
import com.example.ironflow.core.model.RoutineDayOptions
import com.example.ironflow.core.ui.currentLocale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.WeekFields

@Composable
fun CalendarScreen(modifier: Modifier = Modifier, viewModel: CalendarViewModel = hiltViewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  CalendarScreen(
    uiState = uiState,
    onPreviousMonth = viewModel::showPreviousMonth,
    onNextMonth = viewModel::showNextMonth,
    onToday = viewModel::showToday,
    onSelectDate = viewModel::selectDate,
    onLogWorkout = viewModel::logWorkout,
    onRemoveWorkout = viewModel::removeWorkout,
    modifier = modifier,
  )
}

/**
 * Calendário dos treinos realizados. Dias treinados ficam em teal sólido; tocar num dia mostra o que
 * foi feito nele, e "Registrar treino" marca uma divisão e um dia naquela data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
  uiState: CalendarUiState,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onToday: () -> Unit,
  onSelectDate: (LocalDate) -> Unit,
  onLogWorkout: (dayId: Long) -> Unit,
  onRemoveWorkout: (id: Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showLogDialog by rememberSaveable { mutableStateOf(false) }
  var removingWorkoutId by rememberSaveable { mutableStateOf<Long?>(null) }
  // Tocar num dia traz o cartão dele (com "Registrar treino") para a tela, mesmo em celulares baixos.
  val dayCardRequester = remember { BringIntoViewRequester() }
  var dayTaps by remember { mutableIntStateOf(0) }
  LaunchedEffect(dayTaps) { if (dayTaps > 0) dayCardRequester.bringIntoView() }
  val success = uiState as? CalendarUiState.Success

  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.calendar_title)) },
        actions = {
          if (success != null && success.selectedDate != success.today) {
            TextButton(onClick = onToday) { Text(stringResource(R.string.calendar_today)) }
          }
        },
      )
    },
  ) { innerPadding ->
    when (uiState) {
      CalendarUiState.Loading ->
        Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      is CalendarUiState.Success ->
        Column(
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MonthCard(
            state = uiState,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onSelectDate = { date ->
              onSelectDate(date)
              dayTaps++
            },
          )
          SelectedDayCard(
            state = uiState,
            onLog = { showLogDialog = true },
            onRemove = { removingWorkoutId = it },
            modifier = Modifier.bringIntoViewRequester(dayCardRequester),
          )
        }
    }
  }

  if (success == null) return

  if (showLogDialog && success.canLogSelectedDate) {
    LogWorkoutDialog(
      date = success.selectedDate,
      routines = success.routines,
      suggestedDayId = success.suggestedDayId,
      onConfirm = { dayId ->
        showLogDialog = false
        onLogWorkout(dayId)
      },
      onDismiss = { showLogDialog = false },
    )
  }
  success.selectedWorkouts
    .firstOrNull { it.id == removingWorkoutId }
    ?.let { workout ->
      ConfirmDialog(
        title = stringResource(R.string.calendar_remove_confirm_title),
        text =
          stringResource(R.string.calendar_remove_confirm_body, workoutLabel(workout), formatFullDate(workout.date)),
        confirmLabel = stringResource(R.string.action_remove),
        onConfirm = {
          removingWorkoutId = null
          onRemoveWorkout(workout.id)
        },
        onDismiss = { removingWorkoutId = null },
      )
    }
}

/** Mês com as setas, o total de treinos em destaque e a grade de dias. */
@Composable
private fun MonthCard(
  state: CalendarUiState.Success,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onSelectDate: (LocalDate) -> Unit,
  modifier: Modifier = Modifier,
) {
  IronFlowCard(modifier = modifier.fillMaxWidth()) {
    Row(
      Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onPreviousMonth) {
        Icon(
          painterResource(R.drawable.ic_chevron_left),
          contentDescription = stringResource(R.string.calendar_previous_month),
        )
      }
      Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(formatMonth(state.month), style = MaterialTheme.typography.titleLarge)
        MetricsText(
          listOf(
            if (state.monthWorkoutCount == 0) {
              stringResource(R.string.calendar_month_none)
            } else {
              pluralStringResource(R.plurals.calendar_workouts, state.monthWorkoutCount, state.monthWorkoutCount)
            }
          )
        )
      }
      IconButton(onClick = onNextMonth) {
        Icon(
          painterResource(R.drawable.ic_chevron_right),
          contentDescription = stringResource(R.string.calendar_next_month),
        )
      }
    }
    MonthGrid(state = state, onSelectDate = onSelectDate, modifier = Modifier.padding(horizontal = 4.dp))
    Spacer(Modifier.size(8.dp))
  }
}

/** Grade do mês, começando no primeiro dia da semana do idioma (domingo no Brasil). */
@Composable
private fun MonthGrid(
  state: CalendarUiState.Success,
  onSelectDate: (LocalDate) -> Unit,
  modifier: Modifier = Modifier,
) {
  val locale = currentLocale()
  val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
  val weekdays = remember(locale) { List(7) { firstDayOfWeek.plus(it.toLong()) } }
  val month = state.month
  val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
  val rows = (leadingBlanks + month.lengthOfMonth() + 6) / 7

  Column(modifier) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
      weekdays.forEach { day ->
        Text(
          text = weekdayLabel(day),
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
    repeat(rows) { row ->
      Row(Modifier.fillMaxWidth()) {
        repeat(7) { column ->
          val dayNumber = row * 7 + column - leadingBlanks + 1
          if (dayNumber in 1..month.lengthOfMonth()) {
            val date = month.atDay(dayNumber)
            DayCell(
              date = date,
              workoutCount = state.workoutsByDate[date]?.size ?: 0,
              isToday = date == state.today,
              isSelected = date == state.selectedDate,
              isFuture = date.isAfter(state.today),
              onClick = { onSelectDate(date) },
              modifier = Modifier.weight(1f),
            )
          } else {
            Spacer(Modifier.weight(1f))
          }
        }
      }
    }
  }
}

/**
 * Um dia da grade. Treinado: círculo teal sólido. Hoje: número em teal e negrito. Selecionado: anel
 * na cor do texto em volta.
 */
@Composable
private fun DayCell(
  date: LocalDate,
  workoutCount: Int,
  isToday: Boolean,
  isSelected: Boolean,
  isFuture: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val done = workoutCount > 0
  val description =
    if (done) {
      formatFullDate(date) + ", " + pluralStringResource(R.plurals.calendar_workouts, workoutCount, workoutCount)
    } else {
      formatFullDate(date)
    }
  val ringColor = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
  Box(
    modifier =
      modifier
        .aspectRatio(1f)
        .padding(2.dp)
        .clip(CircleShape)
        .border(2.dp, ringColor, CircleShape)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics {
          contentDescription = description
          selected = isSelected
        }
        .padding(4.dp)
        .background(if (done) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = date.dayOfMonth.toString(),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
      color =
        when {
          done -> MaterialTheme.colorScheme.onPrimary
          isToday -> MaterialTheme.colorScheme.primary
          isFuture -> MaterialTheme.colorScheme.onSurfaceVariant
          else -> MaterialTheme.colorScheme.onSurface
        },
    )
  }
}

/**
 * O dia selecionado: a data, os treinos feitos nela (cada um com "Remover") e "Registrar treino".
 * O botão fica no cartão, e não num FAB, para não cobrir o dia em telas pequenas.
 */
@Composable
private fun SelectedDayCard(
  state: CalendarUiState.Success,
  onLog: () -> Unit,
  onRemove: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  IronFlowCard(modifier = modifier.fillMaxWidth()) {
    Column(
      Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(formatFullDate(state.selectedDate), style = MaterialTheme.typography.titleMedium)
      val hint =
        when {
          state.selectedWorkouts.isNotEmpty() -> null
          state.isSelectedDateInFuture -> R.string.calendar_future_day
          state.routines.isEmpty() -> R.string.calendar_no_routines
          else -> R.string.calendar_day_empty
        }
      hint?.let {
        Text(
          stringResource(it),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    state.selectedWorkouts.forEach { workout ->
      HorizontalDivider(Modifier.padding(start = 20.dp), color = IronFlowTheme.surfaces.cardBorder)
      WorkoutRow(workout = workout, onRemove = { onRemove(workout.id) })
    }
    if (state.canLogSelectedDate) {
      Button(
        onClick = onLog,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp).heightIn(min = 56.dp),
      ) {
        Icon(painterResource(R.drawable.ic_add), contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.calendar_log_workout), style = MaterialTheme.typography.titleMedium)
      }
    }
  }
}

@Composable
private fun WorkoutRow(workout: CompletedWorkout, onRemove: () -> Unit, modifier: Modifier = Modifier) {
  Row(
    modifier = modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 20.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Mesmo teal do dia treinado na grade.
    Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
    Spacer(Modifier.width(16.dp))
    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
      Text(
        text = workout.dayName ?: stringResource(R.string.calendar_deleted_day),
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      workout.routineName?.let {
        Text(
          it,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    IconButton(
      onClick = onRemove,
      colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
    ) {
      Icon(
        painterResource(R.drawable.ic_delete),
        contentDescription = stringResource(R.string.calendar_workout_remove, workoutLabel(workout)),
      )
    }
  }
}

/**
 * Escolha da divisão e do dia treinados na [date]. Já vem marcado o dia seguinte ao último treino
 * (depois de A, B), para o caso comum ser um toque em "Registrar".
 */
@Composable
private fun LogWorkoutDialog(
  date: LocalDate,
  routines: List<RoutineDayOptions>,
  suggestedDayId: Long?,
  onConfirm: (dayId: Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialRoutine = routines.firstOrNull { r -> r.days.any { it.id == suggestedDayId } } ?: routines.first()
  var routineId by rememberSaveable { mutableLongStateOf(initialRoutine.routineId) }
  var dayId by rememberSaveable {
    mutableStateOf(suggestedDayId?.takeIf { id -> initialRoutine.days.any { it.id == id } } ?: initialRoutine.days.firstOrNull()?.id)
  }
  val routine = routines.firstOrNull { it.routineId == routineId } ?: initialRoutine

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.calendar_log_workout)) },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          formatFullDate(date),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (routines.size > 1) {
          SelectField(
            label = stringResource(R.string.calendar_log_routine),
            selected = routine,
            options = routines,
            optionLabel = { it.routineName },
            onSelect = {
              routineId = it.routineId
              dayId = it.days.firstOrNull()?.id
            },
          )
        } else {
          Text(routine.routineName, style = MaterialTheme.typography.titleMedium)
        }
        Text(
          stringResource(R.string.calendar_log_day),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(Modifier.selectableGroup()) {
          routine.days.forEach { day -> DayChoice(day = day, selected = day.id == dayId, onSelect = { dayId = day.id }) }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { dayId?.let(onConfirm) }, enabled = dayId != null) {
        Text(stringResource(R.string.calendar_log_confirm))
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
  )
}

@Composable
private fun DayChoice(day: DayOption, selected: Boolean, onSelect: () -> Unit) {
  Row(
    Modifier.fillMaxWidth()
      .heightIn(min = 48.dp)
      .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RadioButton(selected = selected, onClick = null)
    Spacer(Modifier.width(12.dp))
    Text(day.name, style = MaterialTheme.typography.bodyLarge)
  }
}

@Composable
private fun workoutLabel(workout: CompletedWorkout): String =
  listOfNotNull(workout.dayName ?: stringResource(R.string.calendar_deleted_day), workout.routineName)
    .joinToString(stringResource(R.string.target_separator))

/** "Sábado, 12 de dezembro de 2026" no idioma do app. */
@Composable
private fun formatFullDate(date: LocalDate): String {
  val locale = currentLocale()
  return remember(date, locale) {
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
      .withLocale(locale)
      .format(date)
      .replaceFirstChar { it.titlecase(locale) }
  }
}

/** "Dezembro 2026". */
@Composable
private fun formatMonth(month: YearMonth): String {
  val locale = currentLocale()
  return remember(month, locale) {
    DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(month).replaceFirstChar { it.titlecase(locale) }
  }
}

/** "Dom", "Seg"… sem o ponto da abreviação. */
@Composable
private fun weekdayLabel(day: DayOfWeek): String {
  val locale = currentLocale()
  return remember(day, locale) {
    day.getDisplayName(DateTextStyle.SHORT, locale).removeSuffix(".").replaceFirstChar { it.titlecase(locale) }
  }
}

private val PreviewToday: LocalDate = LocalDate.of(2026, 12, 12)

private val PreviewRoutines =
  listOf(
    RoutineDayOptions(
      routineId = 1,
      routineName = "Push Pull Legs",
      days = listOf(DayOption(1, "Treino A"), DayOption(2, "Treino B"), DayOption(3, "Treino C")),
    )
  )

private val PreviewState =
  CalendarUiState.Success(
    month = YearMonth.from(PreviewToday),
    today = PreviewToday,
    selectedDate = PreviewToday.minusDays(2),
    workoutsByDate =
      listOf(1L to 1, 2L to 3, 3L to 5, 4L to 8, 5L to 10)
        .associate { (id, day) ->
          val date = PreviewToday.withDayOfMonth(day)
          val dayOption = PreviewRoutines[0].days[(id.toInt() - 1) % 3]
          date to listOf(CompletedWorkout(id, date, 1, "Push Pull Legs", dayOption.id, dayOption.name))
        },
    routines = PreviewRoutines,
    suggestedDayId = 3,
  )

@Composable
private fun PreviewContent() {
  CalendarScreen(
    uiState = PreviewState,
    onPreviousMonth = {},
    onNextMonth = {},
    onToday = {},
    onSelectDate = {},
    onLogWorkout = {},
    onRemoveWorkout = {},
  )
}

@Preview(name = "Claro")
@Composable
private fun CalendarScreenPreview() {
  IronFlowTheme(darkTheme = false) { PreviewContent() }
}

@Preview(name = "Escuro")
@Composable
private fun CalendarScreenDarkPreview() {
  IronFlowTheme(darkTheme = true) { PreviewContent() }
}
