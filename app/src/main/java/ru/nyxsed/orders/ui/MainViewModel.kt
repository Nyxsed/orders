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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.nyxsed.orders.model.AppState
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.model.Order
import ru.nyxsed.orders.model.OrderType

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "orders_state_prefs")

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val dataStore = application.applicationContext.dataStore
    private val stateKey = stringPreferencesKey("app_state_json")

    private val _uiState: MutableStateFlow<AppState> = MutableStateFlow(AppState.createInitialState())
    val uiState: StateFlow<AppState> = _uiState.asStateFlow()

    // Пока сохранённое состояние не загружено, действия пользователя игнорируются,
    // иначе загрузка перезапишет их.
    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    // Состояние до последнего полного сброса — для кнопки «Отменить».
    private var stateBeforeFullReset: AppState? = null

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
            } catch (_: Exception) {
                // Fallback to initial state
            } finally {
                _isLoaded.value = true
            }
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
                    if (order.id == orderId) {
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
                order.copy(isSpent = false)
            }
            group.copy(orders = resetOrdersList)
        }
        // Speedball tokens are reset only by a long press (full reset).
        updateState(currentState.copy(groups = updatedGroups))
    }

    fun fullReset() {
        val currentState = _uiState.value
        if (!_isLoaded.value) return
        stateBeforeFullReset = currentState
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
                lostLieutenantOrders = emptyList()
            )
        )
    }

    fun undoFullReset() {
        val previousState = stateBeforeFullReset ?: return
        stateBeforeFullReset = null
        // Раскладку оставляем текущей — она не часть партии.
        updateState(previousState.copy(layout = _uiState.value.layout))
    }

    fun clearFullResetUndo() {
        stateBeforeFullReset = null
    }

    fun setLayout(layout: GroupLayout) {
        val currentState = _uiState.value
        if (currentState.layout != layout) {
            updateState(currentState.copy(layout = layout))
        }
    }
}
