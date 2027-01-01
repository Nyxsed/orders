package ru.nyxsed.orders.ui

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.nyxsed.orders.ai.RosterPromptFormatter
import ru.nyxsed.orders.ai.analysisRosterKey
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyCodeParser
import ru.nyxsed.orders.model.ArmyDataUpdater
import ru.nyxsed.orders.model.ArmyImportPlan
import ru.nyxsed.orders.model.ArmyImportPlanner
import ru.nyxsed.orders.model.ArmyOrdersTable
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.ClassifiedDeck
import ru.nyxsed.orders.model.ClassifiedSessionState
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.model.MissionCatalog
import ru.nyxsed.orders.model.MissionSelectionMode
import ru.nyxsed.orders.model.MissionSessionState
import ru.nyxsed.orders.model.Order
import ru.nyxsed.orders.model.OrderType
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterMechanicKind
import ru.nyxsed.orders.model.RosterStateAction
import ru.nyxsed.orders.model.SavedArmy
import ru.nyxsed.orders.model.changeRosterUnitState
import ru.nyxsed.orders.model.changeRosterWounds
import ru.nyxsed.orders.model.moveRosterUnitToGroup
import ru.nyxsed.orders.model.sanitizeFireteams
import ru.nyxsed.orders.model.setRosterMechanicRoll
import ru.nyxsed.orders.model.syncRosterOrders
import ru.nyxsed.orders.model.validateFireteam
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "orders_state_prefs")

data class DataUpdateState(
    val currentVersion: String = "",
    val latestVersion: String? = null,
    val isChecking: Boolean = false,
    val isUpdating: Boolean = false,
    val progressLoaded: Int = 0,
    val progressTotal: Int = 0,
    val error: Boolean = false
) {
    val updateAvailable: Boolean
        get() = latestVersion?.let { latest ->
            currentVersion.isBlank() || ArmyDataUpdater.compareVersions(latest, currentVersion) > 0
        } ?: false
}

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val dataStore = application.applicationContext.dataStore
    private val stateKey = stringPreferencesKey("app_state_json")
    private val savedArmiesKey = stringPreferencesKey("saved_armies_json")

    private val _uiState: MutableStateFlow<AppState> = MutableStateFlow(AppState.createInitialState())
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()

    // Пока сохранённое состояние не загружено, действия пользователя игнорируются,
    // иначе загрузка перезапишет их.
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _catalog = MutableStateFlow<ArmyCatalog?>(null)
    val catalog: StateFlow<ArmyCatalog?> = _catalog.asStateFlow()

    private val _savedArmies = MutableStateFlow<List<SavedArmy>>(emptyList())
    val savedArmies: StateFlow<List<SavedArmy>> = _savedArmies.asStateFlow()

    private val _dataUpdateState = MutableStateFlow(DataUpdateState())
    val dataUpdateState: StateFlow<DataUpdateState> = _dataUpdateState.asStateFlow()

    // Состояние до последнего сброса/импорта — для кнопки «Отменить».
    private var stateBeforeReset: AppState? = null
    private var resetSnapshotToken = 0L

    @Volatile
    private var ordersTable: ArmyOrdersTable? = null

    @Volatile
    private var cachedCatalog: ArmyCatalog? = null

    private val app: Application get() = getApplication<Application>()

    init {
        viewModelScope.launch {
            try {
                val preferences = dataStore.data.first()
                val jsonStr = preferences[stateKey]
                if (jsonStr != null) {
                    val loadedState = AppState.fromJson(jsonStr)
                    if (loadedState != null) {
                        _uiState.value = loadedState
                    }
                }
                _savedArmies.value = SavedArmy.listFromJson(preferences[savedArmiesKey])
            } catch (_: Exception) {
                // Fallback to initial state
            } finally {
                _isLoaded.value = true
            }
            enrichRosterFlags()
        }
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = getCatalog()
            if (loaded != null) {
                _catalog.value = loaded
                _dataUpdateState.value = _dataUpdateState.value.copy(currentVersion = loaded.version)
                enrichSavedArmyNames()
                enrichRosterFlags()
            }
        }
    }

    /** Adds catalog-derived flags to rosters saved by older app versions. */
    private fun enrichRosterFlags() {
        if (!_isLoaded.value) return
        val catalog = cachedCatalog ?: return
        val current = _uiState.value
        val roster = current.roster ?: return
        var changed = false
        val updatedUnits = roster.units.map { unit ->
            val profile = catalog.unit(unit.member) ?: return@map unit
            val hasNwi = unit.hasNwiOrDogged || catalog.hasNwiOrDogged(profile)
            val hasFtMaster = unit.hasFtMaster || catalog.hasFtMaster(profile)
            val targets = if (unit.ftMasterTargets.isNotEmpty()) {
                unit.ftMasterTargets
            } else {
                catalog.ftMasterTargets(profile)
            }
            if (hasNwi != unit.hasNwiOrDogged || hasFtMaster != unit.hasFtMaster ||
                targets != unit.ftMasterTargets
            ) {
                changed = true
                unit.copy(
                    hasNwiOrDogged = hasNwi,
                    hasFtMaster = hasFtMaster,
                    ftMasterTargets = targets
                )
            } else {
                unit
            }
        }
        if (changed) {
            updateState(
                current.copy(roster = roster.copy(units = updatedUnits)).syncRosterOrders()
            )
        }
    }

    private fun dataDir(): File =
        File(app.filesDir, ArmyDataUpdater.DATA_DIR).also { it.mkdirs() }

    private fun readDataFile(fileName: String): String {
        val local = File(dataDir(), fileName)
        return if (local.isFile) {
            local.readText(Charsets.UTF_8)
        } else {
            app.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    private fun getCatalog(): ArmyCatalog? {
        cachedCatalog?.let { return it }
        synchronized(this) {
            cachedCatalog?.let { return it }
            val loaded = runCatching {
                ArmyCatalog.fromLines(readDataFile(ArmyDataUpdater.CATALOG_FILE).lineSequence())
            }.getOrNull()
            if (loaded != null) cachedCatalog = loaded
            return loaded
        }
    }

    private fun getOrdersTable(): ArmyOrdersTable {
        ordersTable?.let { return it }
        synchronized(this) {
            ordersTable?.let { return it }
            val loaded = ArmyOrdersTable.fromLines(
                readDataFile(ArmyDataUpdater.ORDERS_FILE).lineSequence()
            )
            ordersTable = loaded
            return loaded
        }
    }

    private fun updateState(newState: AppState) {
        if (!_isLoaded.value) return
        val sanitizedState = if (newState.commandTokens.size > AppState.MAX_COMMAND_TOKENS) {
            newState.copy(commandTokens = newState.commandTokens.take(AppState.MAX_COMMAND_TOKENS))
        } else {
            newState
        }
        _uiState.value = sanitizedState
        viewModelScope.launch {
            try {
                dataStore.edit { preferences ->
                    preferences[stateKey] = sanitizedState.toJson()
                }
            } catch (_: Exception) {
                // Handle persistence error if needed
            }
        }
    }

    fun addOrder(groupId: Int, type: OrderType) {
        val currentState = _uiState.value
        if (currentState.roster != null) return
        if ((type == OrderType.REGULAR || type == OrderType.LIEUTENANT) && currentState.isLossOfLt) {
            return
        }

        var currentNextId = currentState.nextOrderId

        if (type == OrderType.LIEUTENANT) {
            // Лейтенантских приказов может быть 1 или 2, и все они живут только в одной группе.
            val targetGroup = currentState.groups.firstOrNull { it.id == groupId } ?: return
            val ownLieutenants = targetGroup.orders.filter { it.type == OrderType.LIEUTENANT }
            val otherLieutenants = currentState.groups
                .filter { it.id != groupId }
                .flatMap { group -> group.orders.filter { it.type == OrderType.LIEUTENANT } }

            val movedLieutenants = (ownLieutenants + otherLieutenants)
                .take(OrderType.LIEUTENANT.maxPerGroup)
            val lieutenantOrders = if (
                otherLieutenants.isEmpty() &&
                movedLieutenants.size < OrderType.LIEUTENANT.maxPerGroup
            ) {
                // В этой группе уже есть один лейтенант — добавляем второго (или первого).
                movedLieutenants + Order(
                    id = currentNextId++,
                    type = OrderType.LIEUTENANT,
                    isSpent = false
                )
            } else {
                // Приказы уже есть в другой группе — переносим их без изменения количества.
                movedLieutenants
            }

            val updatedGroups = currentState.groups.map { group ->
                group.copy(
                    orders = if (group.id == groupId) {
                        group.orders.filter { it.type != OrderType.LIEUTENANT } + lieutenantOrders
                    } else {
                        group.orders.filter { it.type != OrderType.LIEUTENANT }
                    }
                )
            }

            updateState(
                currentState.copy(
                    groups = updatedGroups,
                    nextOrderId = currentNextId
                )
            )
            return
        }

        if (!currentState.canAddOrder(groupId, type)) return

        val newOrder = Order(id = currentNextId++, type = type, isSpent = false)
        val updatedGroups = currentState.groups.map { group ->
            if (group.id == groupId) group.copy(orders = group.orders + newOrder) else group
        }

        updateState(
            currentState.copy(
                groups = updatedGroups,
                nextOrderId = currentNextId
            )
        )
    }

    fun toggleLossOfLt() {
        val currentState = _uiState.value
        setLossOfLtState(!currentState.isLossOfLt)
    }

    private fun setLossOfLtState(enable: Boolean) {
        val currentState = _uiState.value
        if (currentState.isLossOfLt == enable) return
        if (currentState.roster != null) {
            updateState(currentState.copy(isLossOfLt = enable).syncRosterOrders())
            return
        }

        if (enable) {
            val regularIds = currentState.groups
                .flatMap { g -> g.orders.filter { it.type == OrderType.REGULAR }.map { it.id } }
                .toSet()
            val lieutenantGroup = currentState.groups.firstOrNull { g ->
                g.orders.any { it.type == OrderType.LIEUTENANT }
            }
            val updatedGroups = currentState.groups.map { group ->
                val newOrders = group.orders
                    .filter { it.type != OrderType.LIEUTENANT }
                    .map { order ->
                        if (order.type == OrderType.REGULAR) {
                            order.copy(type = OrderType.IRREGULAR)
                        } else {
                            order
                        }
                    }
                group.copy(orders = newOrders)
            }
            updateState(
                currentState.copy(
                    groups = updatedGroups,
                    isLossOfLt = true,
                    convertedFromRegularIds = currentState.convertedFromRegularIds + regularIds,
                    lostLieutenantGroupId = lieutenantGroup?.id,
                    lostLieutenantOrders = lieutenantGroup?.orders
                        ?.filter { it.type == OrderType.LIEUTENANT }
                        .orEmpty()
                )
            )
        } else {
            val idsToRestore = currentState.convertedFromRegularIds
            val updatedGroups = currentState.groups.map { group ->
                val restoredOrders = group.orders.map { order ->
                    if (order.id in idsToRestore && order.type == OrderType.IRREGULAR) {
                        order.copy(type = OrderType.REGULAR)
                    } else {
                        order
                    }
                }
                val restoredLieutenants = if (
                    group.id == currentState.lostLieutenantGroupId &&
                    restoredOrders.none { it.type == OrderType.LIEUTENANT }
                ) {
                    currentState.lostLieutenantOrders
                } else {
                    emptyList()
                }
                group.copy(orders = restoredOrders + restoredLieutenants)
            }
            updateState(
                currentState.copy(
                    groups = updatedGroups,
                    isLossOfLt = false,
                    convertedFromRegularIds = emptySet(),
                    lostLieutenantGroupId = null,
                    lostLieutenantOrders = emptyList()
                )
            )
        }
    }

    fun changeVictoryPoints(delta: Int) {
        val currentState = _uiState.value
        val newPoints = (currentState.victoryPoints + delta).coerceIn(0, 20)
        updateState(currentState.copy(victoryPoints = newPoints))
    }

    fun toggleSpeedballToken(tokenId: Int) {
        val currentState = _uiState.value
        val updatedSpeedballs = currentState.speedballTokens.map { token ->
            if (token.id == tokenId) {
                token.copy(isSpent = !token.isSpent)
            } else {
                token
            }
        }.ifEmpty { AppState.initialSpeedballTokens() }
        updateState(currentState.copy(speedballTokens = updatedSpeedballs))
    }

    fun removeOrder(groupId: Int, type: OrderType) {
        val currentState = _uiState.value
        if (currentState.roster != null) return

        val updatedGroups = currentState.groups.map { group ->
            if (group.id == groupId) {
                val lastIndex = group.orders.indexOfLast { it.type == type }
                if (lastIndex != -1) {
                    val mutableOrders = group.orders.toMutableList()
                    mutableOrders.removeAt(lastIndex)
                    group.copy(orders = mutableOrders)
                } else {
                    group
                }
            } else {
                group
            }
        }

        updateState(currentState.copy(groups = updatedGroups))
    }

    fun toggleOrder(groupId: Int, orderId: Int) {
        val currentState = _uiState.value
        val updatedGroups = currentState.groups.map { group ->
            if (group.id == groupId) {
                val updatedOrders = group.orders.map { order ->
                    if (order.id == orderId && !order.isBlocked) {
                        order.copy(isSpent = !order.isSpent)
                    } else {
                        order
                    }
                }
                group.copy(orders = updatedOrders)
            } else {
                group
            }
        }
        updateState(currentState.copy(groups = updatedGroups))
    }

    fun toggleCommandToken(tokenId: Int) {
        val currentState = _uiState.value
        val updatedTokens = currentState.commandTokens.map { token ->
            if (token.id == tokenId) {
                token.copy(isSpent = !token.isSpent)
            } else {
                token
            }
        }
        updateState(currentState.copy(commandTokens = updatedTokens))
    }

    fun resetOrders() {
        val currentState = _uiState.value
        val updatedGroups = currentState.groups.map { group ->
            val resetOrdersList = group.orders.map { order ->
                if (order.isBlocked) order.copy(isSpent = true) else order.copy(isSpent = false)
            }
            group.copy(orders = resetOrdersList)
        }
        // Speedball tokens are reset only by a long press (full reset).
        updateState(currentState.copy(groups = updatedGroups))
    }

    private fun saveResetSnapshot(state: AppState): Long {
        val token = ++resetSnapshotToken
        stateBeforeReset = state
        return token
    }

    fun fullReset(): Long? {
        if (!_isLoaded.value) return null
        val currentState = _uiState.value
        val token = saveResetSnapshot(currentState)
        val resetGroups = currentState.groups.map { group ->
            group.copy(orders = emptyList())
        }
        updateState(
            currentState.copy(
                groups = resetGroups,
                commandTokens = AppState.initialCommandTokens(),
                nextOrderId = 1,
                isLossOfLt = false,
                victoryPoints = 0,
                speedballTokens = AppState.initialSpeedballTokens(),
                convertedFromRegularIds = emptySet(),
                lostLieutenantGroupId = null,
                lostLieutenantOrders = emptyList(),
                roster = null,
                classifieds = ClassifiedSessionState(),
                mission = MissionSessionState()
            )
        )
        return token
    }

    /** Декодирует код армии и строит план импорта; null — если код не распознан. */
    fun decodeArmyCode(code: String): ArmyImportPlan? {
        return try {
            val data = ArmyCodeParser.parse(code)
            val table = getOrdersTable()
            val catalog = getCatalog()
            ArmyImportPlanner.plan(
                data = data,
                sourceCode = code,
                lookup = { member -> table.ordersFor(data.sectorialId, member) },
                woundsLookup = { member -> catalog?.unit(member)?.wounds ?: 1 },
                offTableLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile != null && catalog.hasOffTableDeployment(profile)
                },
                ncoLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile != null && catalog.hasNco(profile)
                },
                chainOfCommandLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile != null && catalog.hasChainOfCommand(profile)
                },
                fireteamRestrictionLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile != null && catalog.hasFireteamRestriction(profile)
                },
                nwiDoggedLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile != null && catalog.hasNwiOrDogged(profile)
                },
                ftMasterLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile != null && catalog.hasFtMaster(profile)
                },
                ftMasterTargetsLookup = { member ->
                    val profile = catalog?.unit(member)
                    profile?.let { catalog.ftMasterTargets(it) }.orEmpty()
                }
            )
        } catch (_: Exception) {
            null
        }
    }

    /** Заменяет приказы импортированной армией. Возвращает токен снимка для «Отменить». */
    /** Readable roster text for the opponent analysis prompt. */
    fun formatRosterForAnalysis(key: String): String {
        val language = AppLocale.current(app)
        val catalog = cachedCatalog ?: _catalog.value
        val currentRoster = _uiState.value.roster
        val currentKey = if (currentRoster != null) analysisRosterKey(currentRoster) else null
        if (currentRoster != null && key == currentKey) {
            return RosterPromptFormatter.formatRoster(currentRoster, catalog, language)
        }
        val savedArmy = _savedArmies.value.firstOrNull { analysisRosterKey(it.code) == key }
        val code = savedArmy?.code?.trim()?.takeIf { it.isNotEmpty() } ?: key
        val plan = decodeArmyCode(code)
        if (plan != null) {
            return RosterPromptFormatter.formatPlan(
                plan = plan,
                catalog = catalog,
                language = language,
                fireteams = savedArmy?.fireteams.orEmpty()
            )
        }
        return savedArmy?.let { army -> "${army.name}\n${army.code}" } ?: code
    }

    /** Readable opponent roster text: decoded from an army code when possible, otherwise as pasted. */
    fun formatOpponentForAnalysis(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        val catalog = cachedCatalog ?: _catalog.value
        val plan = decodeArmyCode(trimmed)
        return if (plan != null) {
            RosterPromptFormatter.formatPlan(plan, catalog, AppLocale.current(app))
        } else {
            trimmed
        }
    }

    fun importArmy(plan: ArmyImportPlan): Long? {
        if (!_isLoaded.value) return null
        val currentState = _uiState.value
        val token = saveResetSnapshot(currentState)
        val imported = ArmyImportPlanner.buildState(plan, currentState)
        val code = plan.sourceCode.trim()
        val savedFireteams = _savedArmies.value.firstOrNull { it.code == code }?.fireteams.orEmpty()
        val roster = imported.roster
        val finalState = if (roster != null && savedFireteams.isNotEmpty()) {
            imported.copy(
                roster = sanitizeFireteams(roster.copy(fireteams = savedFireteams))
            ).syncRosterOrders()
        } else {
            imported
        }
        updateState(finalState)
        rememberSavedArmy(plan, finalState.roster?.fireteams.orEmpty())
        return token
    }

    private fun rememberSavedArmy(
        plan: ArmyImportPlan,
        fireteams: List<RosterFireteam> = emptyList()
    ) {
        val code = plan.sourceCode.trim()
        if (code.isEmpty()) return
        val now = System.currentTimeMillis()
        val names = planUnitNames(plan)
        val saved = SavedArmy(
            id = now,
            name = plan.armyName ?: plan.sectorialName.ifBlank { "Army" },
            code = code,
            sectorialId = plan.sectorialId,
            sectorialName = plan.sectorialName,
            maxPoints = plan.maxPoints,
            savedAt = now,
            unitNames = names,
            fireteams = fireteams
        )
        val updated = listOf(saved) + _savedArmies.value.filterNot { it.code == code }
        _savedArmies.value = updated
        persistSavedArmies(updated)
    }

    private fun updateSavedFireteams(roster: ArmyRoster) {
        val code = roster.sourceCode.trim()
        if (code.isEmpty()) return
        val current = _savedArmies.value
        val index = current.indexOfFirst { it.code == code }
        if (index < 0) return
        val updated = current.toMutableList()
        updated[index] = updated[index].copy(fireteams = roster.fireteams)
        _savedArmies.value = updated
        persistSavedArmies(updated)
    }

    fun deleteSavedArmy(id: Long) {
        val updated = _savedArmies.value.filterNot { it.id == id }
        _savedArmies.value = updated
        persistSavedArmies(updated)
    }

    private fun enrichSavedArmyNames() {
        val current = _savedArmies.value
        if (current.isEmpty()) return
        var changed = false
        val enriched = current.map { army ->
            if (army.unitNames.isNotEmpty() && army.sectorialId != 0) {
                army
            } else {
                val plan = decodeArmyCode(army.code)
                if (plan == null) {
                    army
                } else {
                    changed = true
                    army.copy(
                        sectorialId = if (army.sectorialId != 0) army.sectorialId else plan.sectorialId,
                        unitNames = if (army.unitNames.isNotEmpty()) army.unitNames else planUnitNames(plan)
                    )
                }
            }
        }
        if (changed) {
            _savedArmies.value = enriched
            persistSavedArmies(enriched)
        }
    }

    private fun planUnitNames(plan: ArmyImportPlan): List<String> {
        val catalog = getCatalog()
        return plan.groups
            .flatMap { it.units }
            .flatMap { unit ->
                val profile = catalog?.unit(unit.member)
                listOfNotNull(
                    profile?.unitName?.takeIf { it.isNotBlank() },
                    profile?.optionName?.takeIf {
                        it.isNotBlank() && !it.equals(profile.unitName, ignoreCase = true)
                    }
                )
            }
            .distinct()
    }

    private fun persistSavedArmies(armies: List<SavedArmy>) {
        viewModelScope.launch {
            try {
                dataStore.edit { preferences ->
                    preferences[savedArmiesKey] = SavedArmy.listToJson(armies)
                }
            } catch (_: Exception) {
                // ignore persistence errors
            }
        }
    }

    fun changeRosterUnitState(unitId: Int, action: RosterStateAction) {
        val currentState = _uiState.value
        val newState = currentState.changeRosterUnitState(unitId, action)
        if (newState != currentState) updateState(newState)
    }

    fun changeRosterWounds(unitId: Int, delta: Int) {
        val currentState = _uiState.value
        val newState = currentState.changeRosterWounds(unitId, delta, cachedCatalog)
        if (newState != currentState) updateState(newState)
    }

    fun moveRosterUnitToGroup(unitId: Int, targetGroupIndex: Int) {
        val currentState = _uiState.value
        val newState = currentState.moveRosterUnitToGroup(unitId, targetGroupIndex)
        if (newState != currentState) updateState(newState)
    }

    fun setRosterMechanicRoll(unitId: Int, kind: RosterMechanicKind, value: Int?) {
        val currentState = _uiState.value
        val newState = currentState.setRosterMechanicRoll(unitId, kind, value)
        if (newState != currentState) updateState(newState)
    }

    fun addRosterFireteam(
        type: FireteamType,
        tableName: String,
        groupIndex: Int,
        leaderUnitId: Int,
        memberUnitIds: List<Int>
    ): Boolean {
        val state = _uiState.value
        val roster = state.roster ?: return false
        val catalog = getCatalog() ?: return false
        val chart = catalog.fireteamCharts[roster.sectorialId] ?: return false
        val table = chart.regularTables().firstOrNull { it.name == tableName } ?: return false
        val validation = validateFireteam(
            roster = roster,
            chart = chart,
            table = table,
            type = type,
            memberIds = memberUnitIds,
            catalog = catalog
        )
        if (!validation.valid) return false
        val newId = (roster.fireteams.maxOfOrNull { it.id } ?: 0) + 1
        val team = RosterFireteam(
            id = newId,
            type = type,
            tableName = tableName,
            groupIndex = groupIndex,
            leaderUnitId = leaderUnitId,
            memberUnitIds = memberUnitIds
        )
        val newRoster = roster.copy(fireteams = roster.fireteams + team)
        updateState(state.copy(roster = newRoster).syncRosterOrders())
        updateSavedFireteams(newRoster)
        return true
    }

    fun removeRosterFireteam(fireteamId: Int) {
        val state = _uiState.value
        val roster = state.roster ?: return
        if (roster.fireteams.none { it.id == fireteamId }) return
        val newRoster = roster.copy(fireteams = roster.fireteams.filterNot { it.id == fireteamId })
        updateState(state.copy(roster = newRoster).syncRosterOrders())
        updateSavedFireteams(newRoster)
    }

    fun checkDataUpdates() {
        val current = _dataUpdateState.value
        if (current.isChecking || current.isUpdating) return
        _dataUpdateState.value = current.copy(isChecking = true, error = false)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { ArmyDataUpdater().fetchLatestVersion() }
            }
            val latest = result.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            _dataUpdateState.value = _dataUpdateState.value.copy(
                isChecking = false,
                error = latest == null,
                latestVersion = latest ?: _dataUpdateState.value.latestVersion
            )
        }
    }

    fun updateArmyData() {
        val current = _dataUpdateState.value
        if (current.isChecking || current.isUpdating) return
        _dataUpdateState.value = current.copy(
            isUpdating = true,
            error = false,
            progressLoaded = 0,
            progressTotal = 0
        )
        viewModelScope.launch {
            val prepared = withContext(Dispatchers.IO) {
                runCatching {
                    val bundle = ArmyDataUpdater().downloadBundle(_catalog.value) { loaded, total ->
                        _dataUpdateState.value = _dataUpdateState.value.copy(
                            progressLoaded = loaded,
                            progressTotal = total
                        )
                    }
                    val newCatalog = ArmyCatalog.fromLines(bundle.catalogText.lineSequence())
                    val newOrders = ArmyOrdersTable.fromLines(bundle.ordersText.lineSequence())
                    Triple(bundle, newCatalog, newOrders)
                }.getOrNull()
            }
            if (prepared == null) {
                _dataUpdateState.value = _dataUpdateState.value.copy(isUpdating = false, error = true)
                return@launch
            }
            val (bundle, newCatalog, newOrders) = prepared
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = dataDir()
                    File(dir, ArmyDataUpdater.VERSION_FILE).writeText(bundle.version + "\n")
                    File(dir, ArmyDataUpdater.CATALOG_FILE).writeText(bundle.catalogText, Charsets.UTF_8)
                    File(dir, ArmyDataUpdater.ORDERS_FILE).writeText(bundle.ordersText, Charsets.UTF_8)
                }.isSuccess
            }
            if (!written) {
                _dataUpdateState.value = _dataUpdateState.value.copy(isUpdating = false, error = true)
                return@launch
            }
            ordersTable = newOrders
            cachedCatalog = newCatalog
            _catalog.value = newCatalog
            _dataUpdateState.value = _dataUpdateState.value.copy(
                isUpdating = false,
                error = false,
                currentVersion = newCatalog.version.ifBlank { bundle.version },
                latestVersion = bundle.version
            )
        }
    }

    fun undoReset(token: Long) {
        if (token != resetSnapshotToken) return
        val previousState = stateBeforeReset ?: return
        resetSnapshotToken = 0L
        stateBeforeReset = null
        // Раскладку оставляем текущей — она не часть партии.
        updateState(previousState.copy(layout = _uiState.value.layout))
    }

    fun clearResetUndo(token: Long) {
        if (token == resetSnapshotToken) {
            resetSnapshotToken = 0L
            stateBeforeReset = null
        }
    }

    fun setLayout(layout: GroupLayout) {
        val currentState = _uiState.value
        if (currentState.layout != layout) {
            updateState(currentState.copy(layout = layout))
        }
    }

    // --- Mission tab (ITS Season 17) ---

    fun selectMission(missionId: String?) {
        val current = _uiState.value
        val validId = missionId?.takeIf { MissionCatalog.byId(it) != null }
        val missionChanged = current.mission.selectedMissionId != validId
        val updatedMission = current.mission.copy(selectedMissionId = validId)
        val updatedClassifieds = if (missionChanged) {
            ClassifiedSessionState(selectedMissionId = validId)
        } else {
            current.classifieds.copy(selectedMissionId = validId)
        }
        updateState(
            current.copy(
                mission = updatedMission,
                classifieds = updatedClassifieds
            )
        )
    }

    fun selectRandomMission() {
        val current = _uiState.value
        val pool = MissionCatalog.missions
        if (pool.isEmpty()) return
        val currentId = current.mission.selectedMissionId
        val candidates = pool.filterNot { it.id == currentId }.ifEmpty { pool }
        val picked = candidates.random()
        selectMission(picked.id)
    }

    fun lockMissionChoice(missionId: String, choiceId: String) {
        val missionDef = MissionCatalog.byId(missionId) ?: return
        if (missionDef.choices.none { it.id == choiceId }) return
        val current = _uiState.value
        updateState(
            current.copy(
                mission = current.mission.copy(
                    selectedMissionId = missionId,
                    lockedChoices = current.mission.lockedChoices + (missionId to choiceId)
                )
            )
        )
    }

    fun clearMissionChoice(missionId: String) {
        val current = _uiState.value
        if (missionId !in current.mission.lockedChoices) return
        updateState(
            current.copy(
                mission = current.mission.copy(
                    lockedChoices = current.mission.lockedChoices - missionId
                )
            )
        )
    }

    // --- Classified Objectives (Cards tab) ---

    fun selectClassifiedMission(missionId: String?) {
        val current = _uiState.value
        if (current.classifieds.selectedMissionId == missionId) return
        updateState(
            current.copy(
                classifieds = ClassifiedSessionState(selectedMissionId = missionId),
                mission = if (missionId != null) {
                    current.mission.copy(selectedMissionId = missionId)
                } else {
                    current.mission
                }
            )
        )
    }

    /**
     * Draws 2 random cards from the remaining 20-card Classified Deck for a "draw 2, keep 1" choice
     * (or Akial Interference Round 1: pick 1 Private + 1 Common).
     */
    fun drawClassifiedPair() {
        val current = _uiState.value
        val state = current.classifieds
        if (state.pendingOfferIds.isNotEmpty()) return
        val used = (state.selectedCardIds + state.discardedCardIds).toSet()
        var pool = ClassifiedDeck.cards.map { it.id }.filterNot { it in used }
        var discarded = state.discardedCardIds
        if (pool.size < 2) {
            // Reshuffle discarded cards back into the deck if fewer than 2 remain.
            pool = ClassifiedDeck.cards.map { it.id }.filterNot { it in state.selectedCardIds }
            discarded = emptyList()
        }
        val offer = pool.shuffled().take(2)
        if (offer.isEmpty()) return
        updateState(
            current.copy(
                classifieds = state.copy(
                    discardedCardIds = discarded,
                    pendingOfferIds = offer
                )
            )
        )
    }

    /**
     * Confirms a choice from [ClassifiedSessionState.pendingOfferIds].
     * In Akial Interference Round 1 (when no Private card has been chosen yet), the picked card
     * becomes Private (2 OP) and the second offered card becomes the Round 1 Common card (1 OP).
     */
    fun pickFromClassifiedOffer(cardId: String) {
        val current = _uiState.value
        val state = current.classifieds
        if (cardId !in state.pendingOfferIds) return
        val others = state.pendingOfferIds.filterNot { it == cardId }
        val mission = ClassifiedDeck.missionById(state.selectedMissionId)
        val isAkialRound1 = mission?.selectionMode == MissionSelectionMode.AKIAL_INTERFERENCE &&
            state.privateCardIds.isEmpty()

        val updated = if (isAkialRound1) {
            state.copy(
                selectedCardIds = (state.selectedCardIds + cardId + others).distinct(),
                privateCardIds = state.privateCardIds + cardId,
                pendingOfferIds = emptyList()
            )
        } else {
            state.copy(
                selectedCardIds = (state.selectedCardIds + cardId).distinct(),
                discardedCardIds = (state.discardedCardIds + others).distinct(),
                pendingOfferIds = emptyList()
            )
        }
        updateState(current.copy(classifieds = updated))
    }

    fun cancelClassifiedOffer() {
        val current = _uiState.value
        if (current.classifieds.pendingOfferIds.isEmpty()) return
        updateState(
            current.copy(
                classifieds = current.classifieds.copy(pendingOfferIds = emptyList())
            )
        )
    }

    /** Instantly draws [count] random cards not currently selected or discarded. */
    fun drawRandomClassifieds(count: Int) {
        if (count <= 0) return
        val current = _uiState.value
        val state = current.classifieds
        val used = (state.selectedCardIds + state.discardedCardIds).toSet()
        var pool = ClassifiedDeck.cards.map { it.id }.filterNot { it in used }
        var discarded = state.discardedCardIds
        if (pool.size < count) {
            pool = ClassifiedDeck.cards.map { it.id }.filterNot { it in state.selectedCardIds }
            discarded = emptyList()
        }
        val drawn = pool.shuffled().take(count)
        if (drawn.isEmpty()) return
        val mission = ClassifiedDeck.missionById(state.selectedMissionId)
        val newPrivates = if (
            mission?.selectionMode == MissionSelectionMode.AKIAL_INTERFERENCE &&
            state.privateCardIds.isEmpty()
        ) {
            state.privateCardIds + drawn.first()
        } else {
            state.privateCardIds
        }
        updateState(
            current.copy(
                classifieds = state.copy(
                    selectedCardIds = (state.selectedCardIds + drawn).distinct(),
                    discardedCardIds = discarded,
                    pendingOfferIds = emptyList(),
                    privateCardIds = newPrivates
                )
            )
        )
    }

    fun toggleManualClassifiedCard(cardId: String) {
        if (ClassifiedDeck.byId(cardId) == null) return
        val current = _uiState.value
        val state = current.classifieds
        val updated = if (cardId in state.selectedCardIds) {
            state.copy(
                selectedCardIds = state.selectedCardIds.filterNot { it == cardId },
                completedCardIds = state.completedCardIds - cardId,
                privateCardIds = state.privateCardIds - cardId
            )
        } else {
            state.copy(
                selectedCardIds = state.selectedCardIds + cardId,
                discardedCardIds = state.discardedCardIds.filterNot { it == cardId }
            )
        }
        updateState(current.copy(classifieds = updated))
    }

    fun toggleClassifiedCompleted(cardId: String) {
        val current = _uiState.value
        val state = current.classifieds
        if (cardId !in state.selectedCardIds) return
        val completed = if (cardId in state.completedCardIds) {
            state.completedCardIds - cardId
        } else {
            state.completedCardIds + cardId
        }
        updateState(current.copy(classifieds = state.copy(completedCardIds = completed)))
    }

    fun replaceClassifiedWithSecureHvt(cardId: String) {
        val current = _uiState.value
        val state = current.classifieds
        if (cardId !in state.selectedCardIds) return
        if (ClassifiedDeck.SECURE_HVT_ID in state.selectedCardIds) return
        val newSelected = state.selectedCardIds.map {
            if (it == cardId) ClassifiedDeck.SECURE_HVT_ID else it
        }
        updateState(
            current.copy(
                classifieds = state.copy(
                    selectedCardIds = newSelected,
                    completedCardIds = state.completedCardIds - cardId,
                    discardedCardIds = (state.discardedCardIds + cardId).distinct(),
                    privateCardIds = state.privateCardIds - cardId
                )
            )
        )
    }

    fun clearClassifiedSession() {
        val current = _uiState.value
        val state = current.classifieds
        updateState(
            current.copy(
                classifieds = ClassifiedSessionState(selectedMissionId = state.selectedMissionId)
            )
        )
    }
}
