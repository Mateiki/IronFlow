package com.example.ironflow.feature.share

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ExerciseTarget
import com.example.ironflow.core.model.SetGroup
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ImportScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun string(id: Int, vararg args: Any): String =
    if (args.isEmpty()) composeTestRule.activity.getString(id) else composeTestRule.activity.getString(id, *args)

  private val ready =
    ImportStatus.Ready(
      name = "Push Pull Legs",
      days =
        listOf(
          ImportDayUi(
            "Treino A",
            listOf(ImportExerciseUi("Supino reto", ExerciseTarget(listOf(SetGroup(3, 8, 8, 60_000))))),
          )
        ),
      newExercises = listOf("Crucifixo na polia alta"),
    )

  private val importButton
    get() = composeTestRule.onNode(hasText(string(R.string.import_action)) and hasClickAction())

  private fun setScreen(initial: ImportUiState, onTextChange: (String) -> Unit = {}, onImport: () -> Unit = {}) {
    var uiState by mutableStateOf(initial)
    composeTestRule.setContent {
      IronFlowTheme {
        ImportScreen(
          uiState = uiState,
          onBack = {},
          onTextChange = {
            onTextChange(it)
            uiState = uiState.copy(text = it)
          },
          onImport = onImport,
        )
      }
    }
  }

  @Test
  fun empty_showsTheHint_andImportIsDisabled() {
    setScreen(ImportUiState())
    composeTestRule.onNodeWithText(string(R.string.import_hint)).assertIsDisplayed()
    importButton.assertIsNotEnabled()
  }

  @Test
  fun typing_sendsTheText_andClearEmptiesIt() {
    val texts = mutableListOf<String>()
    setScreen(ImportUiState(), onTextChange = { texts += it })

    composeTestRule.onNodeWithText(string(R.string.import_code_label)).performTextReplacement("IF1-abc")
    composeTestRule.onNodeWithContentDescription(string(R.string.import_clear)).performClick()

    assertEquals(listOf("IF1-abc", ""), texts)
  }

  @Test
  fun error_showsWhatToDo() {
    setScreen(ImportUiState(text = "IF1-abc", status = ImportStatus.Error(ImportError.INVALID)))
    composeTestRule.onNodeWithText(string(R.string.import_error_invalid)).assertIsDisplayed()
    importButton.assertIsNotEnabled()
  }

  @Test
  fun ready_showsThePreview_andImports() {
    var imports = 0
    setScreen(ImportUiState(text = "IF1-abc", status = ready), onImport = { imports++ })

    composeTestRule.onNodeWithText("Push Pull Legs").assertIsDisplayed()
    composeTestRule.onNodeWithText("Treino A").assertIsDisplayed()
    composeTestRule.onNodeWithText("Supino reto").assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.import_new_exercises, "Crucifixo na polia alta")).assertIsDisplayed()
    composeTestRule.onNodeWithText(string(R.string.import_not_included)).assertIsDisplayed()

    importButton.assertIsEnabled().performClick()
    assertEquals(1, imports)
  }

  @Test
  fun importing_disablesTheButton() {
    setScreen(ImportUiState(text = "IF1-abc", status = ready, isImporting = true))
    importButton.assertIsNotEnabled()
  }
}
