package ru.nyxsed.orders.model

import org.json.JSONArray
import org.json.JSONObject

enum class RosterStateAction {
    TOGGLE_ISOLATED,
    TOGGLE_NWI,
    /** Единое состояние «выбыл»: без сознания или убит. */
    TOGGLE_UNCONSCIOUS,
    CLEAR,
    /** Hidden Deployment / Parachutist / Combat Jump: боец высадился/раскрыт. */
    TOGGLE_DEPLOYED,
    /** Назначить бойца новым лейтенантом (снимает Loss of Lieutenant). */
    APPOINT_LIEUTENANT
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
    val isDeployed: Boolean = false,
    val hasNco: Boolean = false,
    val hasChainOfCommand: Boolean = false,
    val hasFireteamRestriction: Boolean = false,
    val hasNwiOrDogged: Boolean = false,
    val hasFtMaster: Boolean = false,
    val ftMasterTargets: List<String> = emptyList(),
    val isIsolated: Boolean = false,
    val isNwi: Boolean = false,
    val isUnconscious: Boolean = false,
    /** d20 result chosen for Booty / MetaChemistry (null = not rolled). */
    val bootyRoll: Int? = null,
    val metachemistryRoll: Int? = null
) {
    val member: ArmyMember get() = ArmyMember(0, unitId, profileGroupId, optionId)

    /** Выбыл (без сознания/убит) — приказы заблокированы серым. */
    val isActive: Boolean get() = !isUnconscious

    val isLieutenant: Boolean get() = orders.lieutenant > 0

    val isOnTable: Boolean get() = isActive && !isIsolated && !isOffTable

    val isUnavailable: Boolean get() = !isActive || isIsolated || isOffTable

    val isOffTable: Boolean get() = isOffTableDeployment && !isDeployed

    /** Активный NCO на столе может заменить Lt-приказы на Tactical Orders. */
    val canUseNco: Boolean get() = hasNco && isOnTable

    /** Chain of Command срабатывает только у активного бойца на столе. */
    val canUseChainOfCommand: Boolean get() = hasChainOfCommand && isOnTable

    /** Может ли боец вступить в фаертим (учитывает состояния и запрещающие навыки). */
    val isFireteamEligible: Boolean get() = isOnTable && !hasFireteamRestriction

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
        RosterStateAction.CLEAR -> copy(isIsolated = false, isNwi = false, isUnconscious = false)
        RosterStateAction.TOGGLE_DEPLOYED -> copy(isDeployed = !isDeployed)
        RosterStateAction.APPOINT_LIEUTENANT -> this
    }
}

data class ArmyRoster(
    val armyName: String?,
    val sectorialId: Int,
    val sectorialName: String,
    val maxPoints: Int,
    val units: List<RosterUnit>,
    val fireteams: List<RosterFireteam> = emptyList(),
    /** Army code this roster was imported from (used to link fireteams with saved lists). */
    val sourceCode: String = ""
)

private fun AppState.applyRosterChange(updatedRoster: ArmyRoster): AppState {
    val oldRoster = roster ?: return this
    val wasLtUnavailable = oldRoster.units.any { it.isLieutenant && it.isUnavailable }
    var currentRoster = sanitizeFireteams(updatedRoster)
    var newLossOfLt = isLossOfLt
    var isLtUnavailable = currentRoster.units.any { it.isLieutenant && it.isUnavailable }

    if (!wasLtUnavailable && isLtUnavailable) {
        // Chain of Command automatically appoints a new Lieutenant at the LoL check.
        val chainUnit = currentRoster.units.firstOrNull {
            it.canUseChainOfCommand && !it.isLieutenant
        }
        if (chainUnit != null) {
            currentRoster = currentRoster.copy(
                units = currentRoster.units.map { u ->
                    when {
                        u.id == chainUnit.id -> u.copy(orders = u.orders.copy(lieutenant = 1))
                        u.isLieutenant -> u.copy(orders = u.orders.copy(lieutenant = 0))
                        else -> u
                    }
                }
            )
            newLossOfLt = false
            isLtUnavailable = false
        } else {
            newLossOfLt = true
        }
    } else if (wasLtUnavailable && !isLtUnavailable) {
        newLossOfLt = false
    }

    return copy(roster = currentRoster, isLossOfLt = newLossOfLt).syncRosterOrders()
}

/** Applies a roster state change, auto-enables Loss of LT when the Lieutenant is lost and syncs orders. */
fun AppState.changeRosterUnitState(unitId: Int, action: RosterStateAction): AppState {
    val roster = roster ?: return this
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this

    if (action == RosterStateAction.APPOINT_LIEUTENANT) {
        if (unit.isLieutenant || !unit.isActive || unit.isIsolated) return this
        val updatedUnits = roster.units.map { u ->
            when {
                u.id == unitId -> u.copy(orders = u.orders.copy(lieutenant = 1))
                u.isLieutenant -> u.copy(orders = u.orders.copy(lieutenant = 0))
                else -> u
            }
        }
        return copy(
            roster = roster.copy(units = updatedUnits),
            isLossOfLt = false
        ).syncRosterOrders()
    }

    val updated = unit.apply(action)
    if (updated == unit) return this
    var finalUnit = when {
        action == RosterStateAction.TOGGLE_NWI && updated.isNwi && updated.currentWounds == 0 ->
            updated.copy(isUnconscious = false)
        action == RosterStateAction.TOGGLE_NWI && !updated.isNwi && updated.currentWounds == 0 ->
            updated.copy(isUnconscious = true)
        else -> updated
    }
    // Reviving with the "Out of action" button at 0 wounds restores 1 wound.
    if (
        action == RosterStateAction.TOGGLE_UNCONSCIOUS &&
        unit.isUnconscious &&
        unit.currentWounds == 0
    ) {
        finalUnit = finalUnit.copy(isUnconscious = false, currentWounds = 1)
    }
    val updatedRoster = roster.copy(
        units = roster.units.map { if (it.id == unitId) finalUnit else it }
    )
    return applyRosterChange(updatedRoster)
}

fun AppState.changeRosterWounds(
    unitId: Int,
    delta: Int,
    catalog: ArmyCatalog? = null
): AppState {
    val roster = roster ?: return this
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this
    val oldWounds = unit.currentWounds
    val max = unit.maxWounds.coerceAtLeast(1)
    val newWounds = (oldWounds + delta).coerceIn(0, max)
    if (newWounds == oldWounds) return this

    val supportsNwiDogged = unit.hasNwiOrDogged ||
        (catalog?.unit(unit.member)?.let { catalog.hasNwiOrDogged(it) } == true)
    var updated = unit.copy(currentWounds = newWounds)
    // 0 wounds -> out of action; troopers with NWI/Dogged automatically enter that state instead.
    if (newWounds == 0 && !unit.isNwi) {
        updated = if (supportsNwiDogged) {
            updated.copy(isNwi = true, isUnconscious = false)
        } else {
            updated.copy(isUnconscious = true)
        }
    } else if (oldWounds == 0 && newWounds > 0) {
        updated = updated.copy(isUnconscious = false, isNwi = false)
    }
    val updatedRoster = roster.copy(
        units = roster.units.map { if (it.id == unitId) updated else it }
    )
    return applyRosterChange(updatedRoster)
}

enum class RosterMechanicKind {
    BOOTY,
    METACHEMISTRY
}

fun AppState.setRosterMechanicRoll(
    unitId: Int,
    kind: RosterMechanicKind,
    value: Int?
): AppState {
    val roster = roster ?: return this
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this
    val normalized = value?.coerceIn(1, 20)
    val updated = when (kind) {
        RosterMechanicKind.BOOTY -> unit.copy(bootyRoll = normalized)
        RosterMechanicKind.METACHEMISTRY -> unit.copy(metachemistryRoll = normalized)
    }
    if (updated == unit) return this
    val updatedRoster = roster.copy(
        units = roster.units.map { if (it.id == unitId) updated else it }
    )
    return copy(roster = updatedRoster)
}

fun AppState.moveRosterUnitToGroup(unitId: Int, targetGroupIndex: Int): AppState {
    val roster = roster ?: return this
    val target = targetGroupIndex.coerceIn(0, ArmyImportPlanner.MAX_GROUPS - 1)
    val unit = roster.units.firstOrNull { it.id == unitId } ?: return this
    if (unit.groupIndex == target) return this
    // Regrouping costs one available Command Token from the Orders tab.
    val tokenIndex = commandTokens.indexOfFirst { !it.isSpent }
    if (tokenIndex < 0) return this
    val updatedTokens = commandTokens.mapIndexed { index, token ->
        if (index == tokenIndex) token.copy(isSpent = true) else token
    }
    val updatedRoster = roster.copy(
        units = roster.units.map {
            if (it.id == unitId) it.copy(groupIndex = target) else it
        }
    )
    return applyRosterChange(updatedRoster).copy(commandTokens = updatedTokens)
}

/**
 * Rebuilds order lists from the loaded roster, preserving spent state by (unitId, slotIndex):
 * - dead / unconscious troopers keep their orders as blocked grey spent slots;
 * - Isolated troopers and Loss of Lieutenant turn Regular orders into Irregular (yellow);
 * - off-table Hidden Deployment / Parachutist / Combat Jump orders get a special frame
 *   until the trooper is marked as deployed/revealed;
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

    // NCO on the table replaces Special Lieutenant Orders with Tactical Orders used by the NCO.
    val ncoUnit = roster.units.firstOrNull { it.canUseNco }
    val transferredLtOrders = if (ncoUnit != null) {
        roster.units.sumOf { it.orders.lieutenant }
    } else {
        0
    }

    // FT Master makes every member of its Fireteam Regular during the Order Count.
    val ftMasterTeamMemberIds = buildSet {
        roster.fireteams.forEach { team ->
            val hasMaster = team.memberUnitIds.any { id ->
                roster.units.firstOrNull { it.id == id }?.hasFtMaster == true
            }
            if (hasMaster) addAll(team.memberUnitIds)
        }
    }

    var nextId = nextOrderId
    val newGroups = List(ArmyImportPlanner.MAX_GROUPS) { groupIndex ->
        val existingGroup = groups.getOrNull(groupIndex)
        val orders = mutableListOf<Order>()
        roster.units.filter { it.groupIndex == groupIndex }.forEach { unit ->
            val rawTypes = unit.orders.toOrderTypes()
            val baseTypes = (if (unit.id in ftMasterTeamMemberIds) {
                rawTypes.map { if (it == OrderType.IRREGULAR) OrderType.REGULAR else it }
            } else {
                rawTypes
            }).toMutableList()
            if (ncoUnit != null) {
                baseTypes.removeAll { it == OrderType.LIEUTENANT }
            }
            if (unit.id == ncoUnit?.id && transferredLtOrders > 0) {
                repeat(transferredLtOrders) { baseTypes.add(OrderType.TACTICAL_AWARENESS) }
            }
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
                    existing == null -> false
                    // Blocked (out of action) orders keep being "not spent" until Reset marks grey orders spent.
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
                        isSpecialFrame = unit.isOffTable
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
        obj.put("isDeployed", unit.isDeployed)
        obj.put("hasNco", unit.hasNco)
        obj.put("hasChainOfCommand", unit.hasChainOfCommand)
        obj.put("hasFireteamRestriction", unit.hasFireteamRestriction)
        obj.put("hasNwiOrDogged", unit.hasNwiOrDogged)
        obj.put("hasFtMaster", unit.hasFtMaster)
        if (unit.ftMasterTargets.isNotEmpty()) {
            val targetsArray = JSONArray()
            unit.ftMasterTargets.forEach { targetsArray.put(it) }
            obj.put("ftMasterTargets", targetsArray)
        }
        obj.put("isIsolated", unit.isIsolated)
        obj.put("isNwi", unit.isNwi)
        obj.put("isUnconscious", unit.isUnconscious)
        unit.bootyRoll?.let { obj.put("bootyRoll", it) }
        unit.metachemistryRoll?.let { obj.put("metachemistryRoll", it) }
        unitsArray.put(obj)
    }
    json.put("units", unitsArray)
    if (roster.sourceCode.isNotBlank()) {
        json.put("sourceCode", roster.sourceCode)
    }

    val teamsArray = JSONArray()
    roster.fireteams.forEach { team ->
        val obj = JSONObject()
        obj.put("id", team.id)
        obj.put("type", team.type.name)
        obj.put("tableName", team.tableName)
        obj.put("groupIndex", team.groupIndex)
        obj.put("leaderUnitId", team.leaderUnitId)
        val membersArray = JSONArray()
        team.memberUnitIds.forEach { membersArray.put(it) }
        obj.put("memberUnitIds", membersArray)
        teamsArray.put(obj)
    }
    json.put("fireteams", teamsArray)
    return json
}

internal fun rosterFromJson(json: JSONObject): ArmyRoster {
    val unitsArray = json.optJSONArray("units") ?: JSONArray()
    val units = (0 until unitsArray.length()).map { i ->
        val obj = unitsArray.getJSONObject(i)
        val maxWounds = obj.optInt("maxWounds", 1).coerceAtLeast(1)
        val targetsArray = obj.optJSONArray("ftMasterTargets")
        val ftMasterTargets = if (targetsArray != null) {
            (0 until targetsArray.length()).map { idx -> targetsArray.optString(idx) }
                .filter { it.isNotBlank() }
        } else {
            emptyList()
        }
        fun nullableInt(name: String): Int? =
            if (obj.has(name) && !obj.isNull(name)) obj.optInt(name) else null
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
            isDeployed = obj.optBoolean("isDeployed", false),
            hasNco = obj.optBoolean("hasNco", false),
            hasChainOfCommand = obj.optBoolean("hasChainOfCommand", false),
            hasFireteamRestriction = obj.optBoolean("hasFireteamRestriction", false),
            hasNwiOrDogged = obj.optBoolean("hasNwiOrDogged", false),
            hasFtMaster = obj.optBoolean("hasFtMaster", false),
            ftMasterTargets = ftMasterTargets,
            isIsolated = obj.optBoolean("isIsolated", false),
            isNwi = obj.optBoolean("isNwi", false),
            // Backward compatibility: older versions stored "isDead" separately.
            isUnconscious = obj.optBoolean("isUnconscious", false) || obj.optBoolean("isDead", false),
            bootyRoll = nullableInt("bootyRoll")?.takeIf { it in 1..20 },
            metachemistryRoll = nullableInt("metachemistryRoll")?.takeIf { it in 1..20 }
        )
    }
    val fireteamsArray = json.optJSONArray("fireteams") ?: JSONArray()
    val fireteams = (0 until fireteamsArray.length()).mapNotNull { i ->
        val obj = fireteamsArray.optJSONObject(i) ?: return@mapNotNull null
        val type = FireteamType.entries.firstOrNull {
            it.name.equals(obj.optString("type"), ignoreCase = true)
        } ?: return@mapNotNull null
        val membersArray = obj.optJSONArray("memberUnitIds") ?: JSONArray()
        val members = (0 until membersArray.length()).map { idx -> membersArray.optInt(idx) }
        RosterFireteam(
            id = obj.optInt("id", i + 1),
            type = type,
            tableName = obj.optString("tableName"),
            groupIndex = obj.optInt("groupIndex", 0),
            leaderUnitId = obj.optInt("leaderUnitId", members.firstOrNull() ?: 0),
            memberUnitIds = members
        )
    }
    return ArmyRoster(
        armyName = json.optString("armyName").takeIf { it.isNotEmpty() && it != "null" },
        sectorialId = json.optInt("sectorialId", 0),
        sectorialName = json.optString("sectorialName", ""),
        maxPoints = json.optInt("maxPoints", 0),
        units = units,
        fireteams = fireteams,
        sourceCode = json.optString("sourceCode", "")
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
