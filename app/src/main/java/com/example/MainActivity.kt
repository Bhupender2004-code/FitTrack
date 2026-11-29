package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.ThemePreference
import com.example.ui.navigation.FitTrackApp
import com.example.ui.theme.FitTrackTheme
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.FitTrackContainer
import com.example.ui.viewmodel.FitTrackViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = FitTrackContainer(applicationContext)
        val factory = FitTrackViewModelFactory(container)

        setContent {
            val appViewModel: AppViewModel = viewModel(factory = factory)
            val appState by appViewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (appState.preferences.themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            FitTrackTheme(
                darkTheme = darkTheme,
                dynamicColor = appState.preferences.useDynamicColor
            ) {
                FitTrackApp(
                    factory = factory,
                    appViewModel = appViewModel
                )
            }
        }
    }
}
