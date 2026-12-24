package com.example.ironflow

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ironflow.core.designsystem.theme.IronFlowTheme
import com.example.ironflow.core.model.ThemeMode
import com.example.ironflow.feature.share.SharedTextInbox
import com.example.ironflow.navigation.IronFlowApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  private val viewModel: MainActivityViewModel by viewModels()

  @Inject lateinit var sharedTextInbox: SharedTextInbox

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Recriada (rotação, processo encerrado): a pilha e o texto da importação já foram restaurados.
    if (savedInstanceState == null) receiveSharedText(intent)
    enableEdgeToEdge()
    setContent {
      val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
      val sharedText by sharedTextInbox.pending.collectAsStateWithLifecycle()
      val darkTheme =
        when (themeMode) {
          ThemeMode.SYSTEM -> isSystemInDarkTheme()
          ThemeMode.LIGHT -> false
          ThemeMode.DARK -> true
        }
      // Ícones da barra de status acompanham o tema do app, mesmo quando ele força claro/escuro.
      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
          navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { darkTheme },
        )
        onDispose {}
      }
      IronFlowTheme(darkTheme = darkTheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          IronFlowApp(hasSharedText = sharedText != null)
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    receiveSharedText(intent)
  }

  /** "Compartilhar → IronFlow" com texto (a mensagem com o código): vai para a tela de importação. */
  private fun receiveSharedText(intent: Intent?) {
    if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("text/plain") != true) return
    intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.let(sharedTextInbox::put)
  }

  private companion object {
    // Mesmos scrims padrão do enableEdgeToEdge para a barra de navegação de 3 botões.
    val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
    val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
  }
}
