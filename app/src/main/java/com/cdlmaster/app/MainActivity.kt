package com.cdlmaster.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdlmaster.app.data.model.UserProgress
import com.cdlmaster.app.ui.navigation.CdlAppShell
import com.cdlmaster.app.ui.theme.CdlTheme
import com.cdlmaster.app.ui.theme.shouldUseDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as CdlApplication).repository

        setContent {
            val progress by repository.progressFlow.collectAsStateWithLifecycle(
                initialValue = UserProgress()
            )
            val darkTheme = shouldUseDarkTheme(progress.themePreference)

            LaunchedEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            CdlTheme(darkTheme = darkTheme) {
                CdlAppShell(repository = repository)
            }
        }
    }
}
