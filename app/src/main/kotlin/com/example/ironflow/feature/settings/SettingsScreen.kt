package com.example.ironflow.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.BuildConfig
import com.example.ironflow.R
import com.example.ironflow.core.designsystem.component.IronFlowCard
import com.example.ironflow.core.designsystem.component.IronFlowMark
import com.example.ironflow.core.designsystem.component.NumberStepper
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ProgressionMode
import com.example.ironflow.core.model.ProgressionPlan
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.core.util.WeightUnit
import com.example.ironflow.domain.progression.LoadProgression

@Composable
fun SettingsScreen(
  onOpenProgressionHelp: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  SettingsScreen(
    uiState = uiState,
    versionName = BuildConfig.VERSION_NAME,
    onWeightUnitChange = viewModel::setWeightUnit,
    onThemeModeChange = viewModel::setThemeMode,
    onProgressionEnabledChange = viewModel::setProgressionEnabled,
    onProgressionModeChange = viewModel::setProgressionMode,
    onCustomProgressionChange = { viewModel.setCustomProgression(it.workoutsPerStep, it.repStepsPerCycle) },
    onRepRangeEnabledChange = viewModel::setRepRangeEnabled,
    onOpenProgressionHelp = onOpenProgressionHelp,
    // Seletor de idioma por app do sistema (Android 13+), alimentado pelo generateLocaleConfig.
    onOpenLanguageSettings =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        {
          val intent =
            Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
          try {
            context.startActivity(intent)
          } catch (_: ActivityNotFoundException) {
            // Alguns fabricantes não expõem essa tela; nada a fazer.
          }
        }
      } else {
        null
      },
    donation = DonationOptions.of(DonationConfig.PIX_KEY, DonationConfig.URL),
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: SettingsUiState,
  versionName: String,
  onWeightUnitChange: (WeightUnit) -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onProgressionEnabledChange: (Boolean) -> Unit,
  onProgressionModeChange: (ProgressionMode) -> Unit,
  onCustomProgressionChange: (ProgressionPlan) -> Unit,
  onRepRangeEnabledChange: (Boolean) -> Unit,
  onOpenProgressionHelp: () -> Unit,
  onOpenLanguageSettings: (() -> Unit)?,
  donation: DonationOptions?,
  modifier: Modifier = Modifier,
) {
  var showDonation by rememberSaveable { mutableStateOf(false) }
  Scaffold(
    modifier = modifier,
    topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
  ) { innerPadding ->
    val state = uiState as? SettingsUiState.Success ?: return@Scaffold
    Column(
      Modifier.fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      ChoiceSection(
        title = stringResource(R.string.settings_weight_unit),
        options =
          listOf(
            stringResource(R.string.settings_unit_kg) to (state.weightUnit == WeightUnit.KG),
            stringResource(R.string.settings_unit_lb) to (state.weightUnit == WeightUnit.LB),
          ),
        onSelect = { index -> onWeightUnitChange(listOf(WeightUnit.KG, WeightUnit.LB)[index]) },
      )
      ProgressionSection(
        enabled = state.progressionEnabled,
        mode = state.progressionMode,
        plan = state.progressionPlan,
        onEnabledChange = onProgressionEnabledChange,
        onModeChange = onProgressionModeChange,
        onCustomChange = onCustomProgressionChange,
        onOpenHelp = onOpenProgressionHelp,
      )
      SwitchCard(
        title = stringResource(R.string.settings_rep_range),
        body =
          stringResource(
            if (state.repRangeEnabled) R.string.settings_rep_range_on_body else R.string.settings_rep_range_off_body
          ),
        checked = state.repRangeEnabled,
        onCheckedChange = onRepRangeEnabledChange,
      )
      ChoiceSection(
        title = stringResource(R.string.settings_theme),
        options =
          listOf(
            stringResource(R.string.settings_theme_system) to (state.themeMode == ThemeMode.SYSTEM),
            stringResource(R.string.settings_theme_light) to (state.themeMode == ThemeMode.LIGHT),
            stringResource(R.string.settings_theme_dark) to (state.themeMode == ThemeMode.DARK),
          ),
        onSelect = { index ->
          onThemeModeChange(listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)[index])
        },
      )
      if (onOpenLanguageSettings != null) {
        IronFlowCard(onClick = onOpenLanguageSettings, modifier = Modifier.fillMaxWidth()) {
          ListItem(
            headlineContent = { Text(stringResource(R.string.settings_language)) },
            supportingContent = { Text(stringResource(R.string.settings_language_body)) },
            colors = ListItemDefaults.colors(containerColor = IronFlowTheme.surfaces.card),
          )
        }
      }
      if (donation != null) {
        IronFlowCard(onClick = { showDonation = true }, modifier = Modifier.fillMaxWidth()) {
          ListItem(
            headlineContent = { Text(stringResource(R.string.donation_action)) },
            supportingContent = { Text(stringResource(R.string.donation_action_body)) },
            colors = ListItemDefaults.colors(containerColor = IronFlowTheme.surfaces.card),
          )
        }
      }
      AboutFooter(versionName = versionName, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
    }
  }
  if (showDonation && donation != null) {
    DonationDialog(donation, onDismiss = { showDonation = false })
  }
}

/** Título da seção e as opções como botões segmentados: a escolhida fica em teal sólido. */
@Composable
private fun ChoiceSection(
  title: String,
  options: List<Pair<String, Boolean>>,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    ChoiceButtons(options = options, onSelect = onSelect)
  }
}

/**
 * Linha com título, explicação e interruptor; o toque vale para a linha inteira. [trailing] fica
 * antes do interruptor (o "?" da progressão).
 */
@Composable
private fun SwitchRow(
  title: String,
  body: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  trailing: @Composable () -> Unit = {},
) {
  Row(
    modifier
      .fillMaxWidth()
      .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    trailing()
    // O interruptor só mostra o estado: quem responde ao toque é a linha (toggleable).
    Switch(checked = checked, onCheckedChange = null)
  }
}

@Composable
private fun SwitchCard(
  title: String,
  body: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  IronFlowCard(modifier = modifier.fillMaxWidth()) {
    SwitchRow(title = title, body = body, checked = checked, onCheckedChange = onCheckedChange)
  }
}

/**
 * Progressão de carga: o interruptor liga e desliga, o "?" abre a explicação e, ligada, aparece a
 * escolha entre Normal, Intensa e Customizada com o ritmo em números. Na Customizada, dois
 * contadores definem o ritmo.
 */
@Composable
private fun ProgressionSection(
  enabled: Boolean,
  mode: ProgressionMode,
  plan: ProgressionPlan,
  onEnabledChange: (Boolean) -> Unit,
  onModeChange: (ProgressionMode) -> Unit,
  onCustomChange: (ProgressionPlan) -> Unit,
  onOpenHelp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  IronFlowCard(modifier = modifier.fillMaxWidth()) {
    SwitchRow(
      title = stringResource(R.string.settings_progression),
      body = stringResource(R.string.settings_progression_body),
      checked = enabled,
      onCheckedChange = onEnabledChange,
      trailing = {
        IconButton(onClick = onOpenHelp) {
          Icon(
            painterResource(R.drawable.ic_help),
            contentDescription = stringResource(R.string.settings_progression_help),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      },
    )
    AnimatedVisibility(visible = enabled) {
      Column(
        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val modes = listOf(ProgressionMode.NORMAL, ProgressionMode.INTENSE, ProgressionMode.CUSTOM)
        ChoiceButtons(
          options =
            listOf(
              stringResource(R.string.settings_progression_normal) to (mode == ProgressionMode.NORMAL),
              stringResource(R.string.settings_progression_intense) to (mode == ProgressionMode.INTENSE),
              stringResource(R.string.settings_progression_custom) to (mode == ProgressionMode.CUSTOM),
            ),
          onSelect = { index -> onModeChange(modes[index]) },
        )
        AnimatedVisibility(visible = mode == ProgressionMode.CUSTOM) {
          CustomProgressionSteppers(plan = plan, onChange = onCustomChange)
        }
        Text(
          text = progressionPlanSummary(plan),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

/** Os dois números da progressão customizada. */
@Composable
private fun CustomProgressionSteppers(plan: ProgressionPlan, onChange: (ProgressionPlan) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    val workouts = ProgressionPlan.WORKOUTS_RANGE
    val repSteps = ProgressionPlan.REP_STEPS_RANGE
    NumberStepper(
      label = stringResource(R.string.settings_progression_custom_workouts),
      valueText = plan.workoutsPerStep.toString(),
      onDecrease = { onChange(plan.copy(workoutsPerStep = plan.workoutsPerStep - 1)) },
      onIncrease = { onChange(plan.copy(workoutsPerStep = plan.workoutsPerStep + 1)) },
      canDecrease = plan.workoutsPerStep > workouts.first,
      canIncrease = plan.workoutsPerStep < workouts.last,
    )
    NumberStepper(
      label = stringResource(R.string.settings_progression_custom_rep_steps),
      valueText = plan.repStepsPerCycle.toString(),
      onDecrease = { onChange(plan.copy(repStepsPerCycle = plan.repStepsPerCycle - 1)) },
      onIncrease = { onChange(plan.copy(repStepsPerCycle = plan.repStepsPerCycle + 1)) },
      canDecrease = plan.repStepsPerCycle > repSteps.first,
      canIncrease = plan.repStepsPerCycle < repSteps.last,
    )
  }
}

/** "+2 reps a cada 3 treinos do mesmo dia. Carga +10% a cada 9." */
@Composable
internal fun progressionPlanSummary(plan: ProgressionPlan): String =
  pluralStringResource(
    R.plurals.progression_plan_summary,
    plan.workoutsPerStep,
    LoadProgression.REP_INCREASE,
    plan.workoutsPerStep,
    LoadProgression.WEIGHT_INCREASE_PERCENT,
    plan.workoutsPerCycle,
  )

/** Opções como botões segmentados: a escolhida fica em teal sólido. */
@Composable
private fun ChoiceButtons(
  options: List<Pair<String, Boolean>>,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
      val colors =
        SegmentedButtonDefaults.colors(
          activeContainerColor = MaterialTheme.colorScheme.primary,
          activeContentColor = MaterialTheme.colorScheme.onPrimary,
          activeBorderColor = MaterialTheme.colorScheme.primary,
          inactiveContainerColor = IronFlowTheme.surfaces.card,
          inactiveBorderColor = MaterialTheme.colorScheme.outline,
        )
      options.forEachIndexed { index, (label, selected) ->
        SegmentedButton(
          selected = selected,
          onClick = { onSelect(index) },
          shape = SegmentedButtonDefaults.itemShape(index, options.size, MaterialTheme.shapes.medium),
          modifier = Modifier.heightIn(min = 48.dp),
          colors = colors,
          // Três opções em 360 dp: menos respiro nas laterais e, se ainda faltar espaço (fonte grande),
          // o texto encolhe em vez de cortar ("Customizada").
          contentPadding = PaddingValues(horizontal = 8.dp),
          icon = {},
          label = {
            Text(
              label,
              maxLines = 1,
              softWrap = false,
              autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = LocalTextStyle.current.fontSize),
            )
          },
        )
      }
    }
  }
}

/** Rodapé com a marca, a versão e a promessa de privacidade do app (CLAUDE.md §1). */
@Composable
private fun AboutFooter(versionName: String, modifier: Modifier = Modifier) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    IronFlowMark(Modifier.size(width = 54.dp, height = 32.dp))
    Spacer(Modifier.size(12.dp))
    Text(
      text = stringResource(R.string.settings_about_version, versionName),
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      text = stringResource(R.string.settings_about_offline),
      modifier = Modifier.padding(top = 4.dp),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}

@Preview(name = "Claro")
@Composable
private fun SettingsScreenPreview() {
  IronFlowTheme(darkTheme = false) {
    SettingsScreen(
      uiState = SettingsUiState.Success(WeightUnit.KG, ThemeMode.SYSTEM),
      versionName = "1.0",
      onWeightUnitChange = {},
      onThemeModeChange = {},
      onProgressionEnabledChange = {},
      onProgressionModeChange = {},
      onCustomProgressionChange = {},
      onRepRangeEnabledChange = {},
      onOpenProgressionHelp = {},
      onOpenLanguageSettings = {},
      donation = DonationOptions(pixKey = "3f2c9a1e-7b4d-4e8a-9c21-5d6f0b8e4a17", url = null),
    )
  }
}

@Preview(name = "Escuro")
@Composable
private fun SettingsScreenDarkPreview() {
  IronFlowTheme(darkTheme = true) {
    SettingsScreen(
      uiState =
        SettingsUiState.Success(
          WeightUnit.LB,
          ThemeMode.DARK,
          progressionEnabled = true,
          progressionMode = ProgressionMode.CUSTOM,
          customProgression = ProgressionPlan(workoutsPerStep = 4, repStepsPerCycle = 3),
          repRangeEnabled = true,
        ),
      versionName = "1.0",
      onWeightUnitChange = {},
      onThemeModeChange = {},
      onProgressionEnabledChange = {},
      onProgressionModeChange = {},
      onCustomProgressionChange = {},
      onRepRangeEnabledChange = {},
      onOpenProgressionHelp = {},
      onOpenLanguageSettings = null,
      donation = null,
    )
  }
}
