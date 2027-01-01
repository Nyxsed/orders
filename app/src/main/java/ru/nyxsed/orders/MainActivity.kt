package ru.nyxsed.orders

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ru.nyxsed.orders.ui.AppLocale
import ru.nyxsed.orders.ui.AppSettings
import ru.nyxsed.orders.ui.MainScreen
import ru.nyxsed.orders.ui.ThemeMode
import ru.nyxsed.orders.ui.theme.OrdersTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialThemeMode = AppSettings.getThemeMode(this)
        val initialKeepScreenOn = AppSettings.isKeepScreenOn(this)
        applyKeepScreenOn(initialKeepScreenOn)
        enableEdgeToEdge()
        setContent {
            var themeMode by remember { mutableStateOf(initialThemeMode) }
            var keepScreenOn by remember { mutableStateOf(initialKeepScreenOn) }
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            DisposableEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            OrdersTheme(darkTheme = darkTheme) {
                MainScreen(
                    themeMode = themeMode,
                    onSelectThemeMode = { mode ->
                        themeMode = mode
                        AppSettings.setThemeMode(this, mode)
                    },
                    keepScreenOn = keepScreenOn,
                    onToggleKeepScreenOn = { enabled ->
                        keepScreenOn = enabled
                        AppSettings.setKeepScreenOn(this, enabled)
                        applyKeepScreenOn(enabled)
                    }
                )
            }
        }
    }

    private fun applyKeepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
