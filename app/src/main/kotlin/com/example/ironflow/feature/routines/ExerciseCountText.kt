package com.example.ironflow.feature.routines

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.ironflow.R

/**
 * "5 exercícios" ou "Nenhum exercício". O zero tem texto próprio porque a regra de plural do
 * português trata 0 como singular ("0 exercício").
 */
@Composable
internal fun exerciseCountText(count: Int): String =
  if (count == 0) {
    stringResource(R.string.routine_exercises_none)
  } else {
    pluralStringResource(R.plurals.routine_exercises, count, count)
  }
