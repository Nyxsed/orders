package ru.nyxsed.orders.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.model.Order
import ru.nyxsed.orders.model.OrderType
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
    height: Dp = 48.dp,
    ownerLabel: String? = null
) {
    val tapHaptics = rememberTapHaptics()
    val typeColor = OrderColors.getThumbColor(order.type)
    val spentTrack = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val spentThumb = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
    val blocked = order.isBlocked
    val greyed = order.isSpent || blocked
    val frameColor = when {
        order.isSpecialFrame -> OrderColors.IrregularThumb
        blocked -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.primary
    }

    val trackColor by animateColorAsState(
        targetValue = if (greyed) spentTrack else typeColor.copy(alpha = 0.35f),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "track_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (greyed) spentThumb else typeColor,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "thumb_color"
    )
    val progress by animateFloatAsState(
        targetValue = if (greyed) 1f else 0f,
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
            .then(
                if (order.isSpecialFrame) {
                    Modifier.border(
                        width = 2.dp,
                        color = frameColor,
                        shape = RoundedCornerShape(height / 2)
                    )
                } else if (blocked) {
                    Modifier.border(
                        width = 1.dp,
                        color = frameColor,
                        shape = RoundedCornerShape(height / 2)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(enabled = !blocked) {
                tapHaptics()
                onToggle()
            }
            .padding(inset)
    ) {
        val maxOffset = (maxWidth - thumbSize).coerceAtLeast(0.dp)

        if (order.type != OrderType.REGULAR && !ownerLabel.isNullOrBlank()) {
            val labelSpacing = inset + 2.dp
            val spacer = thumbSize + inset + 4.dp
            Text(
                text = ownerLabel,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (greyed) labelSpacing else spacer,
                        end = if (greyed) spacer else labelSpacing
                    )
                    .align(Alignment.Center),
                fontSize = (height.value * 0.25f).coerceIn(9f, 13f).sp,
                fontWeight = FontWeight.Bold,
                color = if (order.isSpecialFrame) {
                    OrderColors.IrregularThumb.copy(alpha = if (greyed) 0.65f else 1f)
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = if (greyed) 0.5f else 0.8f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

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
