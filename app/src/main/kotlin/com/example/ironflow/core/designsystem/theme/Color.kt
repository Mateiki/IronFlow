package com.example.ironflow.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// Paleta da marca (CLAUDE.md §8): base grafite, teal "Flow" para o que está ativo e âmbar "Carga"
// para destaques de dados. O fundo do app é um tom "chassi" (névoa no claro, grafite no escuro) e
// os painéis de conteúdo (cartões, diálogos) ficam por cima, mais claros: por isso os containers
// do tema claro não escurecem como no Material padrão.

// Tons da marca, usados também no ícone do app (res/drawable/ic_launcher_*.xml).
internal val Graphite950 = Color(0xFF0B0F11)
internal val Graphite900 = Color(0xFF0E1214)
internal val Graphite800 = Color(0xFF151C1F)
internal val Mist100 = Color(0xFFECF0F1)
internal val TealFlow = Color(0xFF0E7C86)
internal val TealFlowBright = Color(0xFF5FD4DC)
internal val AmberLoad = Color(0xFF9A5B00)
internal val AmberLoadBright = Color(0xFFFFB95C)

// Tema claro
internal val primaryLight = TealFlow
internal val onPrimaryLight = Color(0xFFFFFFFF)
internal val primaryContainerLight = Color(0xFFB3EBF0)
internal val onPrimaryContainerLight = Color(0xFF00474E)
internal val secondaryLight = Color(0xFF4A6366)
internal val onSecondaryLight = Color(0xFFFFFFFF)
internal val secondaryContainerLight = Color(0xFFD3E9EB)
internal val onSecondaryContainerLight = Color(0xFF243A3D)
internal val tertiaryLight = AmberLoad
internal val onTertiaryLight = Color(0xFFFFFFFF)
internal val tertiaryContainerLight = Color(0xFFFFDDB8)
internal val onTertiaryContainerLight = Color(0xFF653E00)
internal val errorLight = Color(0xFFBA1A1A)
internal val onErrorLight = Color(0xFFFFFFFF)
internal val errorContainerLight = Color(0xFFFFDAD6)
internal val onErrorContainerLight = Color(0xFF93000A)
internal val backgroundLight = Mist100
internal val onBackgroundLight = Color(0xFF151A1C)
internal val surfaceLight = Mist100
internal val onSurfaceLight = Color(0xFF151A1C)
internal val surfaceVariantLight = Color(0xFFDDE4E6)
internal val onSurfaceVariantLight = Color(0xFF3F4A4D)
internal val outlineLight = Color(0xFF6F7A7D)
internal val outlineVariantLight = Color(0xFFD3DBDE)
internal val inverseSurfaceLight = Color(0xFF2A3033)
internal val inverseOnSurfaceLight = Color(0xFFEEF2F3)
internal val inversePrimaryLight = TealFlowBright
internal val surfaceDimLight = Color(0xFFD9DFE1)
internal val surfaceBrightLight = Color(0xFFF7F9FA)
internal val surfaceContainerLowestLight = Color(0xFFFFFFFF)
internal val surfaceContainerLowLight = Color(0xFFFAFBFC)
internal val surfaceContainerLight = Color(0xFFF6F8F9)
internal val surfaceContainerHighLight = Color(0xFFF3F6F7)
internal val surfaceContainerHighestLight = Color(0xFFE3E9EB)

// Tema escuro
internal val primaryDark = TealFlowBright
internal val onPrimaryDark = Color(0xFF00363B)
internal val primaryContainerDark = Color(0xFF004F56)
internal val onPrimaryContainerDark = Color(0xFFA6EEF4)
internal val secondaryDark = Color(0xFFB1CBCE)
internal val onSecondaryDark = Color(0xFF1C3437)
internal val secondaryContainerDark = Color(0xFF2A3D40)
internal val onSecondaryContainerDark = Color(0xFFCCE8EB)
internal val tertiaryDark = AmberLoadBright
internal val onTertiaryDark = Color(0xFF482900)
internal val tertiaryContainerDark = Color(0xFF673D00)
internal val onTertiaryContainerDark = Color(0xFFFFDDB8)
internal val errorDark = Color(0xFFFFB4AB)
internal val onErrorDark = Color(0xFF690005)
internal val errorContainerDark = Color(0xFF93000A)
internal val onErrorContainerDark = Color(0xFFFFDAD6)
internal val backgroundDark = Graphite900
internal val onBackgroundDark = Color(0xFFE1E6E8)
internal val surfaceDark = Graphite900
internal val onSurfaceDark = Color(0xFFE1E6E8)
internal val surfaceVariantDark = Color(0xFF3B474B)
internal val onSurfaceVariantDark = Color(0xFFB9C4C7)
internal val outlineDark = Color(0xFF849094)
internal val outlineVariantDark = Color(0xFF2A3539)
internal val inverseSurfaceDark = Color(0xFFE1E6E8)
internal val inverseOnSurfaceDark = Color(0xFF2A3033)
internal val inversePrimaryDark = TealFlow
internal val surfaceDimDark = Graphite900
internal val surfaceBrightDark = Color(0xFF323B3F)
internal val surfaceContainerLowestDark = Graphite950
internal val surfaceContainerLowDark = Color(0xFF131A1D)
internal val surfaceContainerDark = Color(0xFF172024)
internal val surfaceContainerHighDark = Color(0xFF1E282C)
internal val surfaceContainerHighestDark = Color(0xFF283337)

// Painéis de conteúdo (cartões). Ficam fora do ColorScheme do Material: ver IronFlowSurfaces.
internal val cardLight = Color(0xFFFFFFFF)
internal val cardBorderLight = Color(0xFFD9E1E4)
internal val cardDark = Graphite800
internal val cardBorderDark = Color(0xFF243034)
