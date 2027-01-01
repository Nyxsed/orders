package ru.nyxsed.orders.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.nyxsed.orders.R
import ru.nyxsed.orders.ai.analysisRosterKey
import ru.nyxsed.orders.ai.buildAnalysisRosterOptions
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.ArmyImportPlan
import ru.nyxsed.orders.model.ArmyImportPlanner
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.model.MissionCatalog
import ru.nyxsed.orders.model.OrderGroup
import ru.nyxsed.orders.ui.components.CardsScreen
import ru.nyxsed.orders.ui.components.GroupSection
import ru.nyxsed.orders.ui.components.GroupSectionDefaults
import ru.nyxsed.orders.ui.components.HelpDialog
import ru.nyxsed.orders.ui.components.ImportArmyDialog
import ru.nyxsed.orders.ui.components.MainTabBar
import ru.nyxsed.orders.ui.components.MissionRosterPickerScreen
import ru.nyxsed.orders.ui.components.MissionScreen
import ru.nyxsed.orders.ui.components.OpponentAnalysisScreen
import ru.nyxsed.orders.ui.components.OptionsScreen
import ru.nyxsed.orders.ui.components.ResetConfirmDialog
import ru.nyxsed.orders.ui.components.RosterScreen
import ru.nyxsed.orders.ui.components.SavedListsScreen
import ru.nyxsed.orders.ui.components.TopHeaderBar

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    keepScreenOn: Boolean = true,
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    viewModel: MainViewModel = viewModel(),
    analysisViewModel: AnalysisViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoaded by viewModel.isLoaded.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    val savedArmies by viewModel.savedArmies.collectAsState()
    val dataUpdateState by viewModel.dataUpdateState.collectAsState()
    val adviceByCode by analysisViewModel.adviceByCode.collectAsState()
    var showHelpDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showListsScreen by remember { mutableStateOf(false) }
    var showMissionRosterPicker by remember { mutableStateOf(false) }
    var showOptionsScreen by remember { mutableStateOf(false) }
    var showOpponentAnalysis by remember { mutableStateOf(false) }
    var analysisFromLists by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    val currentLanguage = AppLocale.current(context)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val fullResetMessage = stringResource(R.string.full_reset_done)
    val importDoneMessage = stringResource(R.string.import_done)
    val undoLabel = stringResource(R.string.undo)

    fun showUndoSnackbar(message: String, token: Long) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoReset(token)
            } else {
                viewModel.clearResetUndo(token)
            }
        }
    }

    fun applyImportPlan(plan: ArmyImportPlan, targetTab: Int = 1) {
        val token = viewModel.importArmy(plan)
        if (token != null) {
            selectedTab = targetTab
            showUndoSnackbar(importDoneMessage, token)
        }
    }

    // Не показываем экран, пока не загружено сохранённое состояние.
    if (!isLoaded) return

    if (showOpponentAnalysis) {
        val rosterOptions = remember(uiState.roster, savedArmies) {
            buildAnalysisRosterOptions(uiState.roster, savedArmies)
        }
        val initialSelected = remember(rosterOptions, analysisFromLists) {
            val allKeys = rosterOptions.map { it.key }.toSet()
            if (analysisFromLists) {
                allKeys
            } else {
                val currentKey = uiState.roster?.let { analysisRosterKey(it) }
                if (currentKey != null) setOf(currentKey) else allKeys
            }
        }
        BackHandler { showOpponentAnalysis = false }
        OpponentAnalysisScreen(
            initialMissionId = uiState.mission.selectedMissionId,
            initialLockedChoiceId = uiState.mission.selectedMissionId?.let {
                uiState.mission.lockedChoiceFor(it)
            },
            rosterOptions = rosterOptions,
            initialSelectedRosterKeys = initialSelected,
            rosterTextFor = { key -> viewModel.formatRosterForAnalysis(key) },
            opponentTextFor = { input -> viewModel.formatOpponentForAnalysis(input) },
            decodeOpponent = { input -> viewModel.decodeArmyCode(input) },
            onSaveAdvice = { analysis, codes, meta ->
                analysisViewModel.saveAdvice(codes, meta, analysis)
            },
            onBack = { showOpponentAnalysis = false }
        )
        return
    }

    if (showMissionRosterPicker) {
        val activeMission = MissionCatalog.byId(uiState.mission.selectedMissionId)
        if (activeMission == null) {
            showMissionRosterPicker = false
        } else {
            BackHandler { showMissionRosterPicker = false }
            MissionRosterPickerScreen(
                mission = activeMission,
                lockedChoiceId = uiState.mission.lockedChoiceFor(activeMission.id),
                armies = savedArmies,
                currentRosterCode = uiState.roster?.sourceCode.orEmpty(),
                catalog = catalog,
                rosterLookup = { army ->
                    val plan = viewModel.decodeArmyCode(army.code)
                    plan?.let { ArmyImportPlanner.buildState(it, AppState.createInitialState()).roster }
                },
                onSelect = { army ->
                    val plan = viewModel.decodeArmyCode(army.code)
                    if (plan != null) {
                        showMissionRosterPicker = false
                        applyImportPlan(plan, targetTab = 2)
                    }
                },
                onImportClick = {
                    showMissionRosterPicker = false
                    showImportDialog = true
                },
                onBack = { showMissionRosterPicker = false }
            )
            return
        }
    }

    if (showListsScreen) {
        BackHandler { showListsScreen = false }
        SavedListsScreen(
            armies = savedArmies,
            onSelect = { army ->
                val plan = viewModel.decodeArmyCode(army.code)
                if (plan != null) {
                    showListsScreen = false
                    applyImportPlan(plan)
                }
            },
            onDelete = { viewModel.deleteSavedArmy(it) },
            onImportClick = {
                showListsScreen = false
                showImportDialog = true
            },
            onOpponentAnalysisClick = {
                analysisFromLists = true
                showOpponentAnalysis = true
            },
            onBack = { showListsScreen = false }
        )
        return
    }

    if (showOptionsScreen) {
        BackHandler { showOptionsScreen = false }
        OptionsScreen(
            currentLanguage = currentLanguage,
            onSelectLanguage = { language -> AppLocale.setLanguage(context, language) },
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            currentLayout = uiState.layout,
            onSelectLayout = { viewModel.setLayout(it) },
            keepScreenOn = keepScreenOn,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            dataUpdateState = dataUpdateState,
            onCheckDataUpdates = { viewModel.checkDataUpdates() },
            onUpdateArmyData = { viewModel.updateArmyData() },
            savedAdviceCount = adviceByCode.size,
            onClearAllAdvice = { analysisViewModel.clearAllAdvice() },
            onBack = { showOptionsScreen = false }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            MainTabBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        },
        topBar = {
            if (selectedTab == 0) {
                TopHeaderBar(
                    commandTokens = uiState.commandTokens,
                    speedballTokens = uiState.speedballTokens,
                    isLossOfLt = uiState.isLossOfLt,
                    victoryPoints = uiState.victoryPoints,
                    onResetOrders = { viewModel.resetOrders() },
                    onFullReset = { showResetConfirmDialog = true },
                    onToggleCommandToken = { viewModel.toggleCommandToken(it) },
                    onToggleSpeedballToken = { viewModel.toggleSpeedballToken(it) },
                    onToggleLossOfLt = { viewModel.toggleLossOfLt() },
                    onChangeVictoryPoints = { viewModel.changeVictoryPoints(it) },
                    onOpenHelp = { showHelpDialog = true }
                )
            }
        }
    ) { innerPadding ->
        if (selectedTab == 0) {
            // Высота шапки каждой группы (px), чтобы приказы заняли всё оставшееся место.
            val headerHeights = remember { mutableStateMapOf<Int, Int>() }
            val density = LocalDensity.current
            val orderOwnerLabels = remember(uiState.roster, catalog) {
                val catalogSnapshot = catalog
                uiState.roster?.units?.associate { unit ->
                    val profile = catalogSnapshot?.unit(unit.member)
                    val label = profile?.optionName?.takeIf { it.isNotBlank() }
                        ?: profile?.unitName
                        ?: "#${unit.unitId}"
                    unit.id to label
                }.orEmpty()
            }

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
                            manualEditingEnabled = uiState.roster == null,
                            orderOwnerLabel = { unitId -> orderOwnerLabels[unitId] },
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
        } else if (selectedTab == 1) {
            RosterScreen(
                roster = uiState.roster,
                catalog = catalog,
                groupOrderCounts = uiState.groups.map { group ->
                    group.orders.groupingBy { it.type }.eachCount()
                },
                canSpendCommandToken = uiState.commandTokens.any { !it.isSpent },
                onUnitAction = { unitId, action -> viewModel.changeRosterUnitState(unitId, action) },
                onWoundsChange = { unitId, delta -> viewModel.changeRosterWounds(unitId, delta) },
                onMoveUnit = { unitId, targetGroup -> viewModel.moveRosterUnitToGroup(unitId, targetGroup) },
                onFireteamCreate = { type, table, group, leader, members ->
                    viewModel.addRosterFireteam(type, table, group, leader, members)
                },
                onFireteamRemove = { viewModel.removeRosterFireteam(it) },
                onMechanicSelect = { unitId, kind, value ->
                    viewModel.setRosterMechanicRoll(unitId, kind, value)
                },
                onSavedListsClick = { showListsScreen = true },
                onOptionsClick = { showOptionsScreen = true },
                onOpponentAnalysisClick = {
                    analysisFromLists = false
                    showOpponentAnalysis = true
                },
                matchAdvice = uiState.roster?.let { roster ->
                    adviceByCode[analysisRosterKey(roster)]
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else if (selectedTab == 2) {
            MissionScreen(
                missionState = uiState.mission,
                roster = uiState.roster,
                catalog = catalog,
                onSelectMission = { viewModel.selectMission(it) },
                onRandomMission = { viewModel.selectRandomMission() },
                onLockChoice = { missionId, choiceId -> viewModel.lockMissionChoice(missionId, choiceId) },
                onClearChoice = { missionId -> viewModel.clearMissionChoice(missionId) },
                onOpenCardsTab = { selectedTab = 3 },
                onPickRosterClick = { showMissionRosterPicker = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            CardsScreen(
                classifiedState = uiState.classifieds,
                roster = uiState.roster,
                catalog = catalog,
                onSelectMission = { viewModel.selectClassifiedMission(it) },
                onOpenMissionTab = { selectedTab = 2 },
                onDrawPair = { viewModel.drawClassifiedPair() },
                onPickOffer = { viewModel.pickFromClassifiedOffer(it) },
                onCancelOffer = { viewModel.cancelClassifiedOffer() },
                onDrawRandom = { viewModel.drawRandomClassifieds(it) },
                onToggleManualCard = { viewModel.toggleManualClassifiedCard(it) },
                onToggleCompleted = { viewModel.toggleClassifiedCompleted(it) },
                onReplaceWithSecureHvt = { viewModel.replaceClassifiedWithSecureHvt(it) },
                onClearSession = { viewModel.clearClassifiedSession() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }

        if (showHelpDialog) {
            HelpDialog(
                onDismiss = { showHelpDialog = false }
            )
        }

        if (showImportDialog) {
            ImportArmyDialog(
                onDecode = { viewModel.decodeArmyCode(it) },
                onApply = { plan ->
                    showImportDialog = false
                    applyImportPlan(plan)
                },
                onDismiss = { showImportDialog = false }
            )
        }

        if (showResetConfirmDialog) {
            ResetConfirmDialog(
                onConfirm = {
                    showResetConfirmDialog = false
                    val token = viewModel.fullReset()
                    if (token != null) showUndoSnackbar(fullResetMessage, token)
                },
                onDismiss = { showResetConfirmDialog = false }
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
