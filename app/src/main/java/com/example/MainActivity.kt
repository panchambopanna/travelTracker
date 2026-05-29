package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.TripRepository
import com.example.ui.DashboardScreen
import com.example.ui.TripViewModel
import com.example.ui.TripViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = AppDatabase.getDatabase(applicationContext, lifecycleScope)
    val repository = TripRepository(database)
    val viewModelFactory = TripViewModelFactory(repository)

    setContent {
      var forceDarkTheme by rememberSaveable { mutableStateOf<Boolean?>(null) }
      val systemDark = isSystemInDarkTheme()
      val darkTheme = forceDarkTheme ?: systemDark

      MyApplicationTheme(darkTheme = darkTheme) {
        DashboardScreen(
          viewModel = viewModel(factory = viewModelFactory),
          isDarkTheme = darkTheme,
          onToggleDark = { forceDarkTheme = it }
        )
      }
    }
  }
}
