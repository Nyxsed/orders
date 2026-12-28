package ru.nyxsed.orders.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.CommandToken
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.model.SpeedballToken
import ru.nyxsed.orders.ui.rememberTapHaptics
import ru.nyxsed.orders.ui.theme.OrderColors

@Composable
fun TopHeaderBar(
    commandTokens: List<CommandToken>,
    speedballTokens: List<SpeedballToken>,
    currentLayout: GroupLayout,
    isLossOfLt: Boolean,
    victoryPoints: Int,
    onResetOrders: () -> Unit,
    onFullReset: () -> Unit,
    onToggleCommandToken: (Int) -> Unit,
    onToggleSpeedballToken: (Int) -> Unit,
    onSelectLayout: (GroupLayout) -> Unit,
    onToggleLossOfLt: () -> Unit,
    onChangeVictoryPoints: (Int) -> Unit,
    onOpenHelp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val tapHaptics = rememberTapHaptics()
    val coroutineScope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val helpDescription = stringResource(R.string.help)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Строка 1: сброс, очки, Loss of LT, справка, раскладка
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Сброс: тап — новый ход, долгое нажатие — новая партия
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(HeaderRowHeight)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    tapHaptics()
                                    coroutineScope.launch {
                                        rotation.animateTo(
                                            targetValue = rotation.value - 180f,
                                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    onResetOrders()
                                },
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    coroutineScope.launch {
                                        launch {
                                            scale.animateTo(1.2f, animationSpec = tween(120))
                                            scale.animateTo(
                                                1.0f,
                                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                            )
                                        }
                                        launch {
                                            rotation.animateTo(
                                                targetValue = rotation.value + 720f,
                                                animationSpec = tween(600, easing = FastOutSlowInEasing)
                                            )
                                        }
                                    }
                                    onFullReset()
                                }
                            )
                        },
                    color = MaterialTheme.colorScheme.error,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_reset),
                            contentDescription = stringResource(R.string.reset_orders_description),
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { rotationZ = rotation.value }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.reset_orders),
                            color = MaterialTheme.colorScheme.onError,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }

                // Победные очки
                HeaderBlock(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.victory_points_label),
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        VpButton(
                            text = "−",
                            enabled = victoryPoints > 0,
                            onClick = { onChangeVictoryPoints(-1) }
                        )
                        Text(
                            text = "$victoryPoints",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.widthIn(min = 14.dp)
                        )
                        VpButton(
                            text = "+",
                            enabled = victoryPoints < 20,
                            onClick = { onChangeVictoryPoints(1) }
                        )
                    }
                }

                // Loss of LT
                HeaderBlock(
                    modifier = Modifier.weight(1f),
                    containerColor = if (isLossOfLt) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
                    borderColor = if (isLossOfLt) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    onClick = {
                        tapHaptics()
                        onToggleLossOfLt()
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Checkbox(
                            checked = isLossOfLt,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.error,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isLossOfLt) R.string.loss_of_lt_active else R.string.loss_of_lt
                            ),
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            maxLines = 1,
                            color = if (isLossOfLt) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Справка
                HeaderBlock(
                    modifier = Modifier.width(HeaderRowHeight),
                    containerColor = OrderColors.CommandTokenThumb,
                    borderColor = Color.Transparent,
                    onClick = onOpenHelp
                ) {
                    Text(
                        text = "?",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color.White,
                        modifier = Modifier.semantics { contentDescription = helpDescription }
                    )
                }

                // Раскладка: одна кнопка, показывает режим, на который переключит
                val nextLayout = if (currentLayout == GroupLayout.VERTICAL) GroupLayout.HORIZONTAL else GroupLayout.VERTICAL
                HeaderBlock(
                    modifier = Modifier.width(HeaderRowHeight),
                    containerColor = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                    onClick = { onSelectLayout(nextLayout) }
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (nextLayout == GroupLayout.HORIZONTAL) R.drawable.ic_layout_horizontal else R.drawable.ic_layout_vertical
                        ),
                        contentDescription = stringResource(
                            if (nextLayout == GroupLayout.HORIZONTAL) R.string.layout_horizontal_description else R.string.layout_vertical_description
                        ),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Строка 2: командные жетоны и Speedball
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                commandTokens.forEach { token ->
                    val tokenColor by animateColorAsState(
                        targetValue = if (token.isSpent) {
                            OrderColors.CommandTokenSpent
                        } else {
                            OrderColors.CommandTokenThumb
                        },
                        animationSpec = tween(durationMillis = 300),
                        label = "token_color"
                    )

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokenColor)
                            .clickable {
                                tapHaptics()
                                onToggleCommandToken(token.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_command_token),
                            contentDescription = stringResource(
                                R.string.command_token_description,
                                token.id
                            ),
                            tint = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                speedballTokens.forEach { speedball ->
                    val speedballColor by animateColorAsState(
                        targetValue = if (speedball.isSpent) {
                            OrderColors.CommandTokenSpent
                        } else {
                            OrderColors.SpeedballThumb
                        },
                        animationSpec = tween(durationMillis = 300),
                        label = "speedball_color"
                    )

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(speedballColor)
                            .clickable {
                                tapHaptics()
                                onToggleSpeedballToken(speedball.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📦",
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}

private val HeaderRowHeight = 32.dp

@Composable
private fun HeaderBlock(
    modifier: Modifier = Modifier,
    containerColor: Color,
    borderColor: Color,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        shape = shape,
        color = containerColor,
        modifier = modifier
            .height(HeaderRowHeight)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
private fun VpButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tapHaptics = rememberTapHaptics()
    val symbolColor = if (enabled) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val description = stringResource(
        if (text == "+") R.string.victory_points_increase else R.string.victory_points_decrease
    )
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(
                if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            )
            .clickable(enabled = enabled) {
                tapHaptics()
                onClick()
            }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(8.dp)) {
            val stroke = 1.5.dp.toPx()
            val half = size.minDimension / 2f - stroke / 2f
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Horizontal bar (minus)
            drawLine(
                color = symbolColor,
                start = Offset(cx - half, cy),
                end = Offset(cx + half, cy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            // Vertical bar (plus only)
            if (text == "+") {
                drawLine(
                    color = symbolColor,
                    start = Offset(cx, cy - half),
                    end = Offset(cx, cy + half),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
