package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.nyxsed.orders.R

@Composable
fun SectorialIcon(
    sectorialId: Int?,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = remember(sectorialId, context) {
        if (sectorialId == null) {
            0
        } else {
            context.resources.getIdentifier(
                "sectorial_$sectorialId",
                "drawable",
                context.packageName
            )
        }
    }
    Image(
        painter = painterResource(if (resId != 0) resId else R.drawable.ic_sectorial_placeholder),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}
