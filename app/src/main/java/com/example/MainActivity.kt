package com.example

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.remote.configureAppCheck
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.navigation.KaloAppRoot
import com.example.ui.theme.KaloTrackerTheme
import com.example.ui.theme.resolveDarkTheme
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.KaloViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val initialSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ) { initialSystemDark },
            navigationBarStyle = SystemBarStyle.auto(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ) { initialSystemDark }
        )

        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before creating ViewModels.
        configureAppCheck(this, intent)

        setContent {
            val kaloViewModel: KaloViewModel = viewModel()
            val authViewModel: AuthViewModel = viewModel()
            val livePreferences by kaloViewModel.userPreferences.collectAsStateWithLifecycle()
            val activePreferences = livePreferences ?: UserPreferences(themeMode = ThemeMode.SYSTEM)
            val isDarkTheme = resolveDarkTheme(activePreferences.themeMode)
            val view = LocalView.current

            LaunchedEffect(isDarkTheme, view) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }

            KaloTrackerTheme(
                themeMode = activePreferences.themeMode,
                darkTheme = isDarkTheme
            ) {
                KaloAppRoot(
                    viewModel = kaloViewModel,
                    authViewModel = authViewModel,
                    preferences = livePreferences
                )
            }
        }
    }
}
