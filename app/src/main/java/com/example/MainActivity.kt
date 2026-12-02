package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.DrawMateApp
import com.example.ui.state.StudioViewModel
import com.example.ui.theme.DrawMateTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      val viewModel: StudioViewModel =
        viewModel(factory = StudioViewModel.factory(application))
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      DrawMateTheme(themeMode = uiState.themeMode) {
        DrawMateApp(uiState = uiState, viewModel = viewModel)
      }
    }
  }
}
