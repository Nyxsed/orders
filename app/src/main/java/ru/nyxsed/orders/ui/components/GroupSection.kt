package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.OrderGroup
import ru.nyxsed.orders.model.OrderType

@Composable
fun GroupSection(
    group: OrderGroup,
    canAddOrder: (OrderType) -> Boolean,
    onAddOrder: (OrderType) -> Unit,
    onRemoveOrder: (OrderType) -> Unit,
    onToggleOrder: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 48.dp,
    manualEditingEnabled: Boolean = true,
    orderOwnerLabel: (Int) -> String? = { null },
    onHeaderHeightChanged: (Int) -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(GroupSectionDefaults.Padding),
            verticalArrangement = Arrangement.spacedBy(GroupSectionDefaults.ItemSpacing)
        ) {
            // Шапка группы (счётчики и подсказка); её высоту меряем для подбора размера приказов.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onHeaderHeightChanged(it.height) }
            ) {
                CompactCountersRow(
                    orders = group.orders,
                    canAddOrder = canAddOrder,
                    onAddOrder = onAddOrder,
                    onRemoveOrder = onRemoveOrder,
                    manualEditingEnabled = manualEditingEnabled
                )
                if (group.orders.isEmpty()) {
                    Text(
                        text = stringResource(R.string.group_empty_hint),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 6.dp)
                    )
                }
            }

            // Приказы, сгруппированные по типу.
            OrderType.entries
                .flatMap { type -> group.orders.filter { it.type == type } }
                .forEach { order ->
                    key(order.id) {
                        OrderItem(
                            order = order,
                            onToggle = { onToggleOrder(order.id) },
                            height = itemHeight,
                            ownerLabel = order.sourceUnitId?.let(orderOwnerLabel)
                        )
                    }
                }
        }
    }
}

object GroupSectionDefaults {
    val Padding = 6.dp
    val ItemSpacing = 4.dp
}
