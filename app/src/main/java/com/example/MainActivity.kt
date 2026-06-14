package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LedgerViewModel
import com.example.ui.screens.MainLedgerApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: LedgerViewModel = viewModel()
      val themeMode by viewModel.appTheme.collectAsState()
      MyApplicationTheme(themeMode = themeMode) {
        MainLedgerApp(viewModel)
      }
    }
  }
}
