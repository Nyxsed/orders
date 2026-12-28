package ru.nyxsed.orders.ui

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Короткий тактильный отклик на нажатие игрового элемента.
 * Учитывает системную настройку тактильной отдачи: если она выключена, вибрации не будет.
 */
@Composable
fun rememberTapHaptics(): () -> Unit {
    val view = LocalView.current
    return remember(view) {
        { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
}
