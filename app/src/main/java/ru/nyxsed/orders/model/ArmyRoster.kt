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
    val maxWounds: Int = 1,
    val currentWounds: Int = maxWounds,
    val isOffTableDeployment: Boolean = false,
    val isIsolated: Boolean = false,
    val isNwi: Boolean = false,
    val isUnconscious: Boolean = false,
    val isDead: Boolean = false
) {
    val member: ArmyMember get() = ArmyMember(0, unitId, profileGroupId, optionId)

    val isActive: Boolean get() = !isDead && !isUnconscious

    val isLieutenant: Boolean get() = orders.lieutenant > 0

    val isUnavailable: Boolean get() = !isActive || isIsolated

    fun effectiveOrders(lossOfLt: Boolean = false): OrderCounts {
        if (!isActive) return OrderCounts()
        // Isolated and Loss of Lieutenant make Regular Orders Irregular (yellow).
        return if ((isIsolated || lossOfLt) && orders.regular > 0) {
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

/** Applies a roster state change, auto-enables Loss of LT when the Lieutenant is lost and syncs orders. */
fun AppState.changeRosterUnitState(unitId: Int, action: RosterStateAction): AppState {
    val roster = roster ?: return this
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this
    val updated = unit.apply(action)
    if (updated == unit) return this

    val wasLtUnavailable = roster.units.any { it.isLieutenant && it.isUnavailable }
    val updatedRoster = roster.copy(
        units = roster.units.map { if (it.id == unitId) updated else it }
    )
    val isLtUnavailable = updatedRoster.units.any { it.isLieutenant && it.isUnavailable }
    val newLossOfLt = when {
        !wasLtUnavailable && isLtUnavailable -> true
        wasLtUnavailable && !isLtUnavailable -> false
        else -> isLossOfLt
    }
    return copy(roster = updatedRoster, isLossOfLt = newLossOfLt).syncRosterOrders()
}

fun AppState.changeRosterWounds(unitId: Int, delta: Int): AppState {
    val roster = roster ?: return this
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this
    val max = unit.maxWounds.coerceAtLeast(1)
    val newWounds = (unit.currentWounds + delta).coerceIn(0, max)
    if (newWounds == unit.currentWounds) return this
    return copy(
        roster = roster.copy(
            units = roster.units.map {
                if (it.id == unitId) it.copy(currentWounds = newWounds) else it
            }
        )
    )
}

/**
 * Rebuilds order lists from the loaded roster, preserving spent state by (unitId, slotIndex):
 * - dead / unconscious troopers keep their orders as blocked grey spent slots;
 * - Isolated troopers and Loss of Lieutenant turn Regular orders into Irregular (yellow);
 * - Hidden Deployment / Parachutist / Combat Jump orders get a special frame;
 * - manual extra orders are not preserved while a roster is active.
 */
fun AppState.syncRosterOrders(): AppState {
    val roster = roster ?: return this
    val existingByKey = groups
        .flatMap { it.orders }
        .mapNotNull { order ->
            val unitId = order.sourceUnitId ?: return@mapNotNull null
            (unitId to order.slotIndex) to order
        }
        .toMap()

    var nextId = nextOrderId
    val newGroups = List(ArmyImportPlanner.MAX_GROUPS) { groupIndex ->
        val existingGroup = groups.getOrNull(groupIndex)
        val orders = mutableListOf<Order>()
        roster.units.filter { it.groupIndex == groupIndex }.forEach { unit ->
            val baseTypes = unit.orders.toOrderTypes()
            baseTypes.forEachIndexed { slotIndex, baseType ->
                val existing = existingByKey[unit.id to slotIndex]
                val id = existing?.id ?: nextId++
                val blocked = !unit.isActive
                val type = if (!blocked && baseType == OrderType.REGULAR &&
                    (unit.isIsolated || isLossOfLt)
                ) {
                    OrderType.IRREGULAR
                } else {
                    baseType
                }
                val spent = when {
                    blocked -> true
                    existing == null -> false
                    existing.isBlocked -> false
                    else -> existing.isSpent
                }
                orders.add(
                    Order(
                        id = id,
                        type = type,
                        isSpent = spent,
                        sourceUnitId = unit.id,
                        slotIndex = slotIndex,
                        isBlocked = blocked,
                        isSpecialFrame = unit.isOffTableDeployment
                    )
                )
            }
        }
        (existingGroup ?: OrderGroup(id = groupIndex + 1)).copy(orders = orders)
    }

    return copy(groups = newGroups, nextOrderId = nextId)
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
        obj.put("maxWounds", unit.maxWounds)
        obj.put("currentWounds", unit.currentWounds)
        obj.put("isOffTableDeployment", unit.isOffTableDeployment)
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
        val maxWounds = obj.optInt("maxWounds", 1).coerceAtLeast(1)
        RosterUnit(
            id = obj.optInt("id", i + 1),
            groupIndex = obj.optInt("groupIndex", 0),
            unitId = obj.optInt("unitId", 0),
            profileGroupId = obj.optInt("profileGroupId", 0),
            optionId = obj.optInt("optionId", 0),
            orders = countsFromJson(obj.optJSONObject("orders")),
            maxWounds = maxWounds,
            currentWounds = obj.optInt("currentWounds", maxWounds).coerceIn(0, maxWounds),
            isOffTableDeployment = obj.optBoolean("isOffTableDeployment", false),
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
