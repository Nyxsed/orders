package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject

enum class RosterStateAction {
    TOGGLE_ISOLATED,
    TOGGLE_NWI,
    TOGGLE_UNCONSCIOUS,
    CLEAR,
    KILL,
    RESURRECT
}

data class RosterUnit(
    val id: Int,
    val groupIndex: Int,
    val unitId: Int,
    val profileGroupId: Int,
    val optionId: Int,
    val orders: OrderCounts,
    val isIsolated: Boolean = false,
    val isNwi: Boolean = false,
    val isUnconscious: Boolean = false,
    val isDead: Boolean = false
) {
    val member: ArmyMember get() = ArmyMember(0, unitId, profileGroupId, optionId)

    val isActive: Boolean get() = !isDead && !isUnconscious

    fun effectiveOrders(): OrderCounts {
        if (!isActive) return OrderCounts()
        // Isolated: the trooper's Regular Order becomes an Irregular Order (yellow).
        return if (isIsolated && orders.regular > 0) {
            orders.copy(
                regular = 0,
                irregular = orders.irregular + orders.regular
            )
        } else {
            orders
        }
    }

    fun apply(action: RosterStateAction): RosterUnit = when (action) {
        RosterStateAction.TOGGLE_ISOLATED -> copy(isIsolated = !isIsolated)
        RosterStateAction.TOGGLE_NWI -> copy(isNwi = !isNwi)
        RosterStateAction.TOGGLE_UNCONSCIOUS -> copy(isUnconscious = !isUnconscious)
        RosterStateAction.CLEAR -> copy(isIsolated = false, isNwi = false, isUnconscious = false, isDead = false)
        RosterStateAction.KILL -> copy(isDead = true)
        RosterStateAction.RESURRECT -> copy(isDead = false, isUnconscious = false)
    }
}

data class ArmyRoster(
    val armyName: String?,
    val sectorialId: Int,
    val sectorialName: String,
    val maxPoints: Int,
    val units: List<RosterUnit>
)

/** Applies a roster state change and adjusts the orders in that combat group. */
fun AppState.changeRosterUnitState(unitId: Int, action: RosterStateAction): AppState {
    val roster = roster ?: return this
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this
    val updated = unit.apply(action)
    if (updated == unit) return this

    val delta = updated.effectiveOrders() - unit.effectiveOrders()
    val withOrders = applyOrderDelta(this, unit.groupIndex, delta)
    return withOrders.copy(
        roster = roster.copy(
            units = roster.units.map { if (it.id == unitId) updated else it }
        )
    )
}

private fun applyOrderDelta(state: AppState, groupIndex: Int, delta: OrderCounts): AppState {
    if (delta.isZero()) return state
    val group = state.groups.getOrNull(groupIndex) ?: return state
    val orders = group.orders.toMutableList()
    var nextId = state.nextOrderId

    fun applyType(type: OrderType, count: Int) {
        if (count > 0) {
            repeat(count) {
                orders.add(Order(id = nextId++, type = type, isSpent = false))
            }
        } else if (count < 0) {
            repeat(-count) {
                val unspentIndex = orders.indexOfLast { it.type == type && !it.isSpent }
                val index = if (unspentIndex >= 0) unspentIndex else orders.indexOfLast { it.type == type }
                if (index >= 0) orders.removeAt(index)
            }
        }
    }

    applyType(OrderType.REGULAR, delta.regular)
    applyType(OrderType.IRREGULAR, delta.irregular)
    applyType(OrderType.IMPETUOUS, delta.impetuous)
    applyType(OrderType.TACTICAL_AWARENESS, delta.tactical)
    applyType(OrderType.LIEUTENANT, delta.lieutenant)

    val groups = state.groups.mapIndexed { index, g ->
        if (index == groupIndex) g.copy(orders = orders.toList()) else g
    }
    return state.copy(groups = groups, nextOrderId = nextId)
}

internal fun rosterToJson(roster: ArmyRoster): JSONObject {
    val json = JSONObject()
    roster.armyName?.let { json.put("armyName", it) }
    json.put("sectorialId", roster.sectorialId)
    json.put("sectorialName", roster.sectorialName)
    json.put("maxPoints", roster.maxPoints)

    val unitsArray = JSONArray()
    roster.units.forEach { unit ->
        val obj = JSONObject()
        obj.put("id", unit.id)
        obj.put("groupIndex", unit.groupIndex)
        obj.put("unitId", unit.unitId)
        obj.put("profileGroupId", unit.profileGroupId)
        obj.put("optionId", unit.optionId)
        obj.put("orders", countsToJson(unit.orders))
        obj.put("isIsolated", unit.isIsolated)
        obj.put("isNwi", unit.isNwi)
        obj.put("isUnconscious", unit.isUnconscious)
        obj.put("isDead", unit.isDead)
        unitsArray.put(obj)
    }
    json.put("units", unitsArray)
    return json
}

internal fun rosterFromJson(json: JSONObject): ArmyRoster {
    val unitsArray = json.optJSONArray("units") ?: JSONArray()
    val units = (0 until unitsArray.length()).map { i ->
        val obj = unitsArray.getJSONObject(i)
        RosterUnit(
            id = obj.optInt("id", i + 1),
            groupIndex = obj.optInt("groupIndex", 0),
            unitId = obj.optInt("unitId", 0),
            profileGroupId = obj.optInt("profileGroupId", 0),
            optionId = obj.optInt("optionId", 0),
            orders = countsFromJson(obj.optJSONObject("orders")),
            isIsolated = obj.optBoolean("isIsolated", false),
            isNwi = obj.optBoolean("isNwi", false),
            isUnconscious = obj.optBoolean("isUnconscious", false),
            isDead = obj.optBoolean("isDead", false)
        )
    }
    return ArmyRoster(
        armyName = json.optString("armyName").takeIf { it.isNotEmpty() && it != "null" },
        sectorialId = json.optInt("sectorialId", 0),
        sectorialName = json.optString("sectorialName", ""),
        maxPoints = json.optInt("maxPoints", 0),
        units = units
    )
}

internal fun countsToJson(counts: OrderCounts): JSONObject = JSONObject().apply {
    put("regular", counts.regular)
    put("irregular", counts.irregular)
    put("impetuous", counts.impetuous)
    put("tactical", counts.tactical)
    put("lieutenant", counts.lieutenant)
}

internal fun countsFromJson(json: JSONObject?): OrderCounts {
    if (json == null) return OrderCounts()
    return OrderCounts(
        regular = json.optInt("regular", 0),
        irregular = json.optInt("irregular", 0),
        impetuous = json.optInt("impetuous", 0),
        tactical = json.optInt("tactical", 0),
        lieutenant = json.optInt("lieutenant", 0)
    )
}
