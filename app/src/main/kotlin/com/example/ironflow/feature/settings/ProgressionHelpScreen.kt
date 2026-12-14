package com.example.ironflow.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.SetGroup
import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.ui.formatWeight
import com.example.ironflow.core.util.Weight
import com.example.ironflow.core.util.WeightUnit
import com.example.ironflow.domain.progression.LoadProgression

@Composable
fun ProgressionHelpScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  ProgressionHelpScreen(
    weightUnit = (uiState as? SettingsUiState.Success)?.weightUnit ?: WeightUnit.KG,
    onBack = onBack,
    modifier = modifier,
  )
}

/**
 * Explica a progressão de carga: o ciclo, a carga +10% ajustada pelo usuário, os modos Normal,
 * Intensa e Customizada, um exemplo em números de cada ritmo fixo e a orientação de fazer cada dia
 * 2× por semana.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressionHelpScreen(weightUnit: WeightUnit, onBack: () -> Unit, modifier: Modifier = Modifier) {
  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.progression_help_title)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.action_back))
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      Modifier.fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(stringResource(R.string.progression_help_intro), style = MaterialTheme.typography.bodyLarge)
      HelpCard(R.string.progression_help_cycle_title) { BodyText(R.string.progression_help_cycle_body) }
      HelpCard(R.string.progression_help_weight_title) { BodyText(R.string.progression_help_weight_body) }
      HelpCard(R.string.progression_help_modes_title) {
        ModeText(R.string.settings_progression_normal, R.string.progression_help_normal_body)
        ModeText(R.string.settings_progression_intense, R.string.progression_help_intense_body)
        ModeText(R.string.settings_progression_custom, R.string.progression_help_custom_body)
      }
      ExampleCard(ProgressionMode.NORMAL, weightUnit)
      ExampleCard(ProgressionMode.INTENSE, weightUnit)
      HelpCard(R.string.progression_help_split_title) {
        BodyText(R.string.progression_help_split_body)
        BodyText(R.string.progression_help_split_examples)
      }
      HelpCard(R.string.progression_help_control_title) { BodyText(R.string.progression_help_control_body) }
    }
  }
}

@Composable
private fun HelpCard(titleRes: Int, content: @Composable ColumnScope.() -> Unit) {
  IronFlowCard(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        stringResource(titleRes),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
      )
      content()
    }
  }
}

@Composable
private fun BodyText(textRes: Int) {
  Text(
    stringResource(textRes),
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
  )
}

@Composable
private fun ModeText(nameRes: Int, bodyRes: Int) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(stringResource(nameRes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    BodyText(bodyRes)
  }
}

/**
 * Um ciclo de [mode] na tabela do dono do app (Treinos · Reps · Carga), calculado pela mesma regra
 * que o app usa: 3 séries de 6 reps com 10 kg (ou 10 lb). A carga nova fica em âmbar.
 */
@Composable
private fun ExampleCard(mode: ProgressionMode, weightUnit: WeightUnit) {
  val plan = mode.planOrNull() ?: return
  val start = Weight.toGrams(EXAMPLE_WEIGHT, weightUnit)
  val rows = exampleCycle(plan, SetGroup(sets = 3, repsMin = EXAMPLE_REPS, repsMax = EXAMPLE_REPS, weightGrams = start))
  val modeName = stringResource(if (mode == ProgressionMode.INTENSE) R.string.settings_progression_intense else R.string.settings_progression_normal)

  IronFlowCard(Modifier.fillMaxWidth()) {
    Text(
      stringResource(R.string.progression_help_example_title, modeName),
      modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp).semantics { heading() },
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      pluralStringResource(R.plurals.progression_help_example_body, EXAMPLE_REPS, EXAMPLE_REPS, formatWeight(start, weightUnit)),
      modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ExampleRow(
      workouts = stringResource(R.string.progression_help_col_workouts),
      reps = stringResource(R.string.progression_help_col_reps),
      weight = stringResource(R.string.progression_help_col_weight),
      isHeader = true,
    )
    rows.forEachIndexed { index, group ->
      HorizontalDivider(Modifier.padding(start = 20.dp), color = IronFlowTheme.surfaces.cardBorder)
      val first = index * plan.workoutsPerStep + 1
      val last = first + plan.workoutsPerStep - 1
      val weight = group.weightGrams ?: start
      ExampleRow(
        workouts = if (first == last) "$first" else "$first–$last",
        reps = group.repsMin.toString(),
        weight = formatWeight(weight, weightUnit),
        weightColor = if (weight != start) MaterialTheme.colorScheme.tertiary else Color.Unspecified,
      )
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun ExampleRow(
  workouts: String,
  reps: String,
  weight: String,
  isHeader: Boolean = false,
  weightColor: Color = Color.Unspecified,
) {
  val style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleMedium
  val color = if (isHeader) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
  Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
    Text(workouts, Modifier.weight(1f), style = style, color = color)
    Text(reps, Modifier.weight(1f), style = style, color = color)
    Text(
      weight,
      Modifier.weight(1f),
      style = style,
      color = if (weightColor != Color.Unspecified) weightColor else color,
    )
  }
}

private const val EXAMPLE_REPS = 6
private const val EXAMPLE_WEIGHT = 10.0

/**
 * As linhas de um ciclo: o alvo inicial, um por aumento de +2 reps e o primeiro do ciclo seguinte,
 * com as reps de volta ao início e a carga +10%.
 */
private fun exampleCycle(plan: ProgressionPlan, start: SetGroup): List<SetGroup> {
  val withReps = generateSequence(start) { LoadProgression.increaseReps(it) }.take(1 + plan.repStepsPerCycle).toList()
  val top = withReps.last()
  val weightStep =
    LoadProgression.lowerRepsWithWeight(
      top,
      repDecrease = plan.repStepsPerCycle * LoadProgression.REP_INCREASE,
      weightGrams = top.weightGrams?.let(LoadProgression::suggestedWeight),
    )
  return withReps + weightStep
}

@Preview(name = "Claro")
@Composable
private fun ProgressionHelpPreview() {
  IronFlowTheme(darkTheme = false) { ProgressionHelpScreen(weightUnit = WeightUnit.KG, onBack = {}) }
}

@Preview(name = "Escuro")
@Composable
private fun ProgressionHelpDarkPreview() {
  IronFlowTheme(darkTheme = true) { ProgressionHelpScreen(weightUnit = WeightUnit.LB, onBack = {}) }
}
