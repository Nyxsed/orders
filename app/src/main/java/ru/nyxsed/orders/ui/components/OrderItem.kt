package ru.nyxsed.orders.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.nyxsed.orders.model.Order
import ru.nyxsed.orders.ui.rememberTapHaptics
import ru.nyxsed.orders.ui.theme.OrderColors

/**
 * Полоса приказа. Готовый приказ — полоса цвета типа, кружок слева.
 * Потраченный — серая полоса, кружок уезжает вправо и тускнеет.
 */
@Composable
fun OrderItem(
    order: Order,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    val tapHaptics = rememberTapHaptics()
    val typeColor = OrderColors.getThumbColor(order.type)
    val spentTrack = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val spentThumb = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)

    val trackColor by animateColorAsState(
        targetValue = if (order.isSpent) spentTrack else typeColor.copy(alpha = 0.35f),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "track_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (order.isSpent) spentThumb else typeColor,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "thumb_color"
    )
    val progress by animateFloatAsState(
        targetValue = if (order.isSpent) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "thumb_position"
    )

    val inset = if (height < 40.dp) 3.dp else 4.dp
    val thumbSize = height - inset * 2

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
            .clickable {
                tapHaptics()
                onToggle()
            }
            .padding(inset)
    ) {
        val maxOffset = (maxWidth - thumbSize).coerceAtLeast(0.dp)

        Box(
            modifier = Modifier
                .offset(x = maxOffset * progress)
                .size(thumbSize)
                .clip(CircleShape)
                .background(thumbColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = order.type.iconResId),
                contentDescription = order.type.name,
                tint = Color.White,
                modifier = Modifier.size(thumbSize * 0.6f)
            )
        }
    }
}
