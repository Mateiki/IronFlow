package com.example.ironflow.feature.calendar

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.CompletedWorkout
import com.example.ironflow.core.model.DayOption
import com.example.ironflow.core.model.RoutineDayOptions
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CalendarScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  // Sem argumentos, getString(id) não formata: textos com "%" literal (ex.: "+10%") ficam intactos.
  private fun string(id: Int, vararg args: Any): String =
    if (args.isEmpty()) composeTestRule.activity.getString(id) else composeTestRule.activity.getString(id, *args)

  private val today = LocalDate.of(2026, 12, 12)
  private val split = RoutineDayOptions(1, "Push Pull Legs", listOf(DayOption(10, "A"), DayOption(11, "B")))

  private fun state(selected: LocalDate = today, workouts: List<CompletedWorkout> = emptyList()) =
    CalendarUiState.Success(
      month = YearMonth.from(today),
      today = today,
      selectedDate = selected,
      workoutsByDate = workouts.groupBy { it.date },
      routines = listOf(split),
      suggestedDayId = 11,
    )

  private fun setScreen(
    uiState: CalendarUiState,
    onLogWorkout: (Long) -> Unit = {},
    onRemoveWorkout: (Long) -> Unit = {},
  ) {
    composeTestRule.setContent {
      IronFlowTheme {
        CalendarScreen(
          uiState = uiState,
          onPreviousMonth = {},
          onNextMonth = {},
          onToday = {},
          onSelectDate = {},
          onLogWorkout = onLogWorkout,
          onRemoveWorkout = onRemoveWorkout,
        )
      }
    }
  }

  @Test
  fun logWorkout_usesTheSuggestedDay() {
    val logged = mutableListOf<Long>()
    setScreen(state(), onLogWorkout = { logged += it })

    composeTestRule.onNodeWithText(string(R.string.calendar_log_workout)).performClick()
    composeTestRule.onNode(hasText(string(R.string.calendar_log_confirm)) and hasAnyAncestor(isDialog())).performClick()

    // B vem pré-selecionado: é o dia depois do último registrado.
    assertEquals(listOf(11L), logged)
  }

  @Test
  fun logWorkout_canPickAnotherDay() {
    val logged = mutableListOf<Long>()
    setScreen(state(), onLogWorkout = { logged += it })

    composeTestRule.onNodeWithText(string(R.string.calendar_log_workout)).performClick()
    composeTestRule.onNode(hasText("A") and hasAnyAncestor(isDialog())).performClick()
    composeTestRule.onNode(hasText(string(R.string.calendar_log_confirm)) and hasAnyAncestor(isDialog())).performClick()

    assertEquals(listOf(10L), logged)
  }

  @Test
  fun futureDay_cannotBeLogged() {
    setScreen(state(selected = today.plusDays(1)))

    composeTestRule.onNodeWithText(string(R.string.calendar_future_day)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.calendar_log_workout)).assertDoesNotExist()
  }

  @Test
  fun removeWorkout_asksBeforeRemoving() {
    val removed = mutableListOf<Long>()
    val workout = CompletedWorkout(42, today, 1, "Push Pull Legs", 10, "A")
    setScreen(state(workouts = listOf(workout)), onRemoveWorkout = { removed += it })

    val label = "A" + string(R.string.target_separator) + "Push Pull Legs"
    composeTestRule.onNodeWithContentDescription(string(R.string.calendar_workout_remove, label)).performClick()
    assertEquals(emptyList<Long>(), removed)

    composeTestRule.onNodeWithText(string(R.string.action_remove)).performClick()
    assertEquals(listOf(42L), removed)
  }
}
