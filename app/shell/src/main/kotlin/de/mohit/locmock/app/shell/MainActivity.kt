package de.mohit.locmock.app.shell

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import dagger.hilt.android.AndroidEntryPoint

/** The app's single activity, shared by every provider app. Hosts the Compose UI. */
@ExcludeFromJacocoGeneratedReport
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Logger.i { "MainActivity started" }

        // Disable dark theme
        val systemBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(
            statusBarStyle = systemBarStyle,
            navigationBarStyle = systemBarStyle
        )
        setContent {
            LocMockTheme(darkTheme = false) {
            }
        }
    }
}