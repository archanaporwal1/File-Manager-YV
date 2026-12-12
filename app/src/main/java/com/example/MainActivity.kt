package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.FileManagerTheme
import `in`.filemanager.yourview.navigation.AppNavigation
import `in`.filemanager.yourview.viewmodel.FileManagerViewModel

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val fileManagerViewModel: FileManagerViewModel = viewModel()
            val darkThemeOverride by fileManagerViewModel.isDarkTheme.collectAsStateWithLifecycle()
            val darkTheme = darkThemeOverride ?: isSystemInDarkTheme()

            SideEffect {
                val statusStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                val navStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = statusStyle,
                    navigationBarStyle = navStyle
                )
            }

            FileManagerTheme(darkTheme = darkTheme) {
                AppNavigation(viewModel = fileManagerViewModel)
            }
        }
    }
}
