package ru.nyxsed.orders

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.nyxsed.orders.ui.AppLocale
import ru.nyxsed.orders.ui.MainScreen
import ru.nyxsed.orders.ui.theme.OrdersTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Во время партии экран не должен гаснуть.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            OrdersTheme {
                MainScreen()
            }
        }
    }
}
