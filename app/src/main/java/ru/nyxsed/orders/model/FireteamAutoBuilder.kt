package ru.nyxsed.orders.model

data class FireteamProposal(
    val type: FireteamType,
    val tableName: String,
    val groupIndex: Int,
    val leaderUnitId: Int,
    val memberUnitIds: List<Int>
)

/** Greedily proposes legal fireteams from currently free roster units (legacy helper). */
fun proposeFireteams(
    roster: ArmyRoster,
    chart: FireteamChart,
    catalog: ArmyCatalog
): List<FireteamProposal> {
    val proposals = mutableListOf<FireteamProposal>()
    var working = roster
    for (type in listOf(FireteamType.CORE, FireteamType.HARIS, FireteamType.DUO)) {
        val limit = chart.limit(type)
        if (limit <= 0) continue
        val maxAllowed = if (limit >= 256) Int.MAX_VALUE else limit
        var typeCount = working.fireteams.count { it.type == type }
        while (typeCount < maxAllowed) {
            val found = findProposal(working, chart, catalog, type) ?: break
            proposals.add(found.first)
            working = working.copy(fireteams = working.fireteams + found.second)
            typeCount++
        }
    }
    return proposals
}

/**
 * Returns all legal variants for one fireteam type using currently free, eligible roster units.
 * [additionalFireteams] are hypothetical fireteams already chosen in previous wizard steps;
 * their members are excluded from the available pool.
 */
fun proposeFireteamVariants(
    roster: ArmyRoster,
    chart: FireteamChart,
    catalog: ArmyCatalog,
    type: FireteamType,
    additionalFireteams: List<RosterFireteam> = emptyList()
): List<FireteamProposal> {
    val limit = chart.limit(type)
    if (limit <= 0) return emptyList()
    val working = roster.copy(fireteams = roster.fireteams + additionalFireteams)
    val maxAllowed = if (limit >= 256) Int.MAX_VALUE else limit
    if (working.fireteams.count { it.type == type } >= maxAllowed) return emptyList()

    val usedIds = working.fireteams.flatMap { it.memberUnitIds }.toSet()
    val tables = chart.regularTables().filter { type in it.types }
    if (tables.isEmpty()) return emptyList()
    val sizes = when (type) {
        FireteamType.DUO -> listOf(2)
        FireteamType.HARIS -> listOf(3)
        FireteamType.CORE -> listOf(5, 4, 3)
    }
    val groupIndices = roster.units.map { it.groupIndex }.distinct().sorted().ifEmpty { listOf(0) }
    val result = mutableListOf<FireteamProposal>()
    for (groupIndex in groupIndices) {
        val groupUnits = working.units.filter {
            it.groupIndex == groupIndex &&
                it.id !in usedIds &&
                it.isFireteamEligible
        }
        if (groupUnits.isEmpty()) continue
        for (table in tables) {
            val candidates = groupUnits.filter { unit ->
                val profile = catalog.unit(unit.member) ?: return@filter false
                chart.assignmentFor(profile, table) != null
            }
            for (size in sizes) {
                if (candidates.size < size) continue
                forEachCombination(candidates, size) { combo ->
                    val ids = combo.map { it.id }
                    if (validateFireteam(working, chart, table, type, ids, catalog).valid) {
                        result.add(
                            FireteamProposal(
                                type = type,
                                tableName = table.name,
                                groupIndex = groupIndex,
                                leaderUnitId = ids.first(),
                                memberUnitIds = ids
                            )
                        )
                    }
                }
            }
        }
    }
    return result
}

private fun forEachCombination(
    candidates: List<RosterUnit>,
    size: Int,
    action: (List<RosterUnit>) -> Unit
) {
    val combo = ArrayList<RosterUnit>(size)
    fun search(start: Int) {
        if (combo.size == size) {
            action(combo.toList())
            return
        }
        val need = size - combo.size
        for (i in start..candidates.size - need) {
            combo.add(candidates[i])
            search(i + 1)
            combo.removeAt(combo.size - 1)
        }
    }
    search(0)
}

private fun findProposal(
    working: ArmyRoster,
    chart: FireteamChart,
    catalog: ArmyCatalog,
    type: FireteamType
): Pair<FireteamProposal, RosterFireteam>? {
    val usedIds = working.fireteams.flatMap { it.memberUnitIds }.toSet()
    val tables = chart.regularTables().filter { type in it.types }
    if (tables.isEmpty()) return null
    val sizes = when (type) {
        FireteamType.DUO -> listOf(2)
        FireteamType.HARIS -> listOf(3)
        FireteamType.CORE -> listOf(5, 4, 3)
    }
    for (groupIndex in 0 until ArmyImportPlanner.MAX_GROUPS) {
        val groupUnits = working.units.filter {
            it.groupIndex == groupIndex &&
                it.id !in usedIds &&
                it.isFireteamEligible
        }
        if (groupUnits.isEmpty()) continue
        for (table in tables) {
            val candidates = groupUnits.filter { unit ->
                val profile = catalog.unit(unit.member) ?: return@filter false
                chart.assignmentFor(profile, table) != null
            }
            for (size in sizes) {
                if (candidates.size < size) continue
                val combo = firstValidCombination(candidates, size) { units ->
                    validateFireteam(
                        roster = working,
                        chart = chart,
                        table = table,
                        type = type,
                        memberIds = units.map { it.id },
                        catalog = catalog
                    ).valid
                } ?: continue
                val ids = combo.map { it.id }
                val proposal = FireteamProposal(
                    type = type,
                    tableName = table.name,
                    groupIndex = groupIndex,
                    leaderUnitId = ids.first(),
                    memberUnitIds = ids
                )
                val synthetic = RosterFireteam(
                    id = (working.fireteams.maxOfOrNull { it.id } ?: 0) + 1,
                    type = type,
                    tableName = table.name,
                    groupIndex = groupIndex,
                    leaderUnitId = ids.first(),
                    memberUnitIds = ids
                )
                return proposal to synthetic
            }
        }
    }
    return null
}

private fun firstValidCombination(
    candidates: List<RosterUnit>,
    size: Int,
    isValid: (List<RosterUnit>) -> Boolean
): List<RosterUnit>? {
    val combo = ArrayList<RosterUnit>(size)
    fun search(start: Int): List<RosterUnit>? {
        if (combo.size == size) return if (isValid(combo)) combo.toList() else null
        val need = size - combo.size
        for (i in start..candidates.size - need) {
            combo.add(candidates[i])
            val found = search(i + 1)
            if (found != null) return found
            combo.removeAt(combo.size - 1)
        }
        return null
    }
    return search(0)
}
