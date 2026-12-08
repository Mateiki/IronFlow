package com.example.ironflow.feature.routines

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.util.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RoutineEditorScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun string(id: Int, vararg args: Any) = composeTestRule.activity.getString(id, *args)

  private fun state(expanded: Boolean) =
    RoutineEditorUiState.Success(
      routineName = "ABC",
      days =
        listOf(
          DayUi(
            id = 7,
            name = "Treino A",
            exercises = listOf(RoutineExerciseUi(1, "Supino reto", ExerciseTarget())),
            isExpanded = expanded,
          ),
          DayUi(id = 8, name = "Treino B", exercises = emptyList(), isExpanded = false),
        ),
      weightUnit = WeightUnit.KG,
    )

  private fun setScreen(expanded: Boolean, onToggleDay: (Long) -> Unit = {}) {
    composeTestRule.setContent {
      IronFlowTheme {
        RoutineEditorScreen(
          uiState = state(expanded),
          nextDayName = { "C" },
          onBack = {},
          onToggleDay = onToggleDay,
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
    }
  }

  @Test
  fun collapsedDay_hidesItsExercises() {
    setScreen(expanded = false)
    composeTestRule.onNodeWithText("Treino A").assertIsDisplayed()
    composeTestRule.onNodeWithText("Supino reto").assertDoesNotExist()
  }

  @Test
  fun expandedDay_showsExercisesAndAddButton() {
    setScreen(expanded = true)
    composeTestRule.onNodeWithText("Supino reto").assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.routine_exercise_add)).assertIsDisplayed()
  }

  @Test
  fun tappingTheDayLabel_togglesTheDay() {
    val toggled = mutableListOf<Long>()
    setScreen(expanded = false, onToggleDay = { toggled += it })

    composeTestRule.onNodeWithText("Treino A").performClick()

    assertEquals(listOf(7L), toggled)
  }

  @Test
  fun renameAndDeleteButtons_doNotToggleTheDay() {
    val toggled = mutableListOf<Long>()
    setScreen(expanded = false, onToggleDay = { toggled += it })

    composeTestRule
      .onNodeWithContentDescription(string(R.string.day_rename_action, "Treino A"))
      .performClick()
    composeTestRule.onNodeWithText(string(R.string.day_rename_title)).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.action_cancel)).performClick()

    composeTestRule
      .onNodeWithContentDescription(string(R.string.day_delete_action, "Treino A"))
      .performClick()
    composeTestRule
      .onNodeWithText(string(R.string.day_delete_confirm_title, "Treino A"))
      .assertIsDisplayed()

    assertEquals(emptyList<Long>(), toggled)
  }
}
