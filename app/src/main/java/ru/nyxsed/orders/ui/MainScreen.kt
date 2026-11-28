package ru.nyxsed.orders.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.model.OrderGroup
import ru.nyxsed.orders.ui.components.GroupSection
import ru.nyxsed.orders.ui.components.GroupSectionDefaults
import ru.nyxsed.orders.ui.components.HelpDialog
import ru.nyxsed.orders.ui.components.TopHeaderBar

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoaded by viewModel.isLoaded.collectAsState()
    var showHelpDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val fullResetMessage = stringResource(R.string.full_reset_done)
    val undoLabel = stringResource(R.string.undo)

    // Не показываем экран, пока не загружено сохранённое состояние.
    if (!isLoaded) return

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopHeaderBar(
                commandTokens = uiState.commandTokens,
                speedballTokens = uiState.speedballTokens,
                currentLayout = uiState.layout,
                isLossOfLt = uiState.isLossOfLt,
                victoryPoints = uiState.victoryPoints,
                onResetOrders = { viewModel.resetOrders() },
                onFullReset = {
                    viewModel.fullReset()
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val result = snackbarHostState.showSnackbar(
                            message = fullResetMessage,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoFullReset()
                        } else {
                            viewModel.clearFullResetUndo()
                        }
                    }
                },
                onToggleCommandToken = { viewModel.toggleCommandToken(it) },
                onToggleSpeedballToken = { viewModel.toggleSpeedballToken(it) },
                onSelectLayout = { viewModel.setLayout(it) },
                onToggleLossOfLt = { viewModel.toggleLossOfLt() },
                onChangeVictoryPoints = { viewModel.changeVictoryPoints(it) },
                onOpenHelp = { showHelpDialog = true }
            )
        }
    ) { innerPadding ->
        // Высота шапки каждой группы (px), чтобы приказы заняли всё оставшееся место.
        val headerHeights = remember { mutableStateMapOf<Int, Int>() }
        val density = LocalDensity.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val itemHeight = with(density) {
                val height = calculateOrderHeight(
                    availableHeight = maxHeight,
                    layout = uiState.layout,
                    groups = uiState.groups.map { group ->
                        (headerHeights[group.id] ?: 0).toDp() to group.orders.size
                    }
                )
                // Округляем вниз до целого пикселя: при округлении вверх на 15+ полосах
                // набегает несколько dp и появляется лишняя прокрутка.
                height.toPx().toInt().toDp()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(GroupSpacing)
            ) {
                val groupContent: @Composable (OrderGroup, Modifier) -> Unit = { group, groupModifier ->
                    GroupSection(
                        group = group,
                        canAddOrder = { type -> uiState.canAddOrder(group.id, type) },
                        onAddOrder = { type -> viewModel.addOrder(group.id, type) },
                        onRemoveOrder = { type -> viewModel.removeOrder(group.id, type) },
                        onToggleOrder = { orderId -> viewModel.toggleOrder(group.id, orderId) },
                        itemHeight = itemHeight,
                        onHeaderHeightChanged = { headerHeights[group.id] = it },
                        modifier = groupModifier
                    )
                }

                if (uiState.layout == GroupLayout.VERTICAL) {
                    uiState.groups.forEach { group -> groupContent(group, Modifier) }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(GroupSpacing)
                    ) {
                        uiState.groups.forEach { group -> groupContent(group, Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (showHelpDialog) {
            HelpDialog(
                onDismiss = { showHelpDialog = false }
            )
        }
    }
}

private val ScreenPadding = 8.dp
private val GroupSpacing = 8.dp
// 28dp: на обычном телефоне без прокрутки помещается около 20 приказов.
private val MinOrderHeight = 28.dp
private val MaxOrderHeight = 96.dp

/**
 * Высота одной полосы приказа, при которой все приказы помещаются на экран.
 * Прокрутка включается только если даже при [MinOrderHeight] приказы не помещаются.
 *
 * @param groups для каждой группы: высота её шапки и число приказов.
 */
private fun calculateOrderHeight(
    availableHeight: Dp,
    layout: GroupLayout,
    groups: List<Pair<Dp, Int>>
): Dp {
    val chrome = GroupSectionDefaults.Padding * 2
    val spacing = GroupSectionDefaults.ItemSpacing
    // Небольшой запас на округление отступов до пикселей.
    val free = availableHeight - ScreenPadding * 2 - 4.dp

    val height = if (layout == GroupLayout.VERTICAL) {
        val rows = groups.sumOf { it.second }
        if (rows == 0) return MaxOrderHeight
        val fixed = groups.fold(0.dp) { acc, (header, count) -> acc + header + chrome + spacing * count } +
            GroupSpacing * (groups.size - 1)
        (free - fixed) / rows
    } else {
        // Колонки идут рядом: ограничивает самая длинная.
        groups.filter { it.second > 0 }
            .minOfOrNull { (header, count) -> (free - header - chrome - spacing * count) / count }
            ?: return MaxOrderHeight
    }
    return height.coerceIn(MinOrderHeight, MaxOrderHeight)
}
