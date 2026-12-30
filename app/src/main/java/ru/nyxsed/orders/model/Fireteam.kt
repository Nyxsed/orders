package ru.nyxsed.orders.model

enum class FireteamType {
    CORE,
    HARIS,
    DUO;

    val minMembers: Int
        get() = when (this) {
            DUO -> 2
            HARIS -> 3
            CORE -> 3
        }
}

enum class FireteamMoveOutcome {
    DISBAND_LEADER,
    DISBAND_TOO_SMALL,
    LEAVE_TEAM
}

fun RosterFireteam.moveOutcomeWhenRemoving(unitId: Int): FireteamMoveOutcome {
    if (leaderUnitId == unitId) return FireteamMoveOutcome.DISBAND_LEADER
    val remaining = (memberUnitIds.size - 1).coerceAtLeast(0)
    return if (remaining < type.minMembers) {
        FireteamMoveOutcome.DISBAND_TOO_SMALL
    } else {
        FireteamMoveOutcome.LEAVE_TEAM
    }
}

data class FireteamUnitRow(
    val slug: String,
    val name: String,
    val min: Int,
    val max: Int,
    val required: Boolean,
    val isFto: Boolean,
    /** Raw chart comment, e.g. "(Fennec)" or "FTO (Undertow)"; bracket terms define shared fireteam units. */
    val comment: String = ""
)

data class FireteamTable(
    val name: String,
    val types: Set<FireteamType>,
    val rows: List<FireteamUnitRow>
) {
    val isWildcard: Boolean
        get() = name.contains("wildcard", ignoreCase = true) || types.isEmpty()
}

data class FireteamChart(
    val limits: Map<FireteamType, Int>,
    val tables: List<FireteamTable>
) {
    fun limit(type: FireteamType): Int = limits[type] ?: 0

    fun regularTables(): List<FireteamTable> = tables.filter { it.types.isNotEmpty() }

    private fun wildcardTables(): List<FireteamTable> =
        tables.filter { it.isWildcard }

    fun wildcardRowsFor(tableName: String): List<FireteamUnitRow> {
        val wildcards = wildcardTables()
        if (wildcards.isEmpty()) return emptyList()
        if (wildcards.size == 1) return wildcards.single().rows
        val matched = wildcards.flatMap { wc ->
            val suffix = wc.name.replace(Regex("(?i).*wildcard[s]?\\s*"), "").trim()
            if (suffix.isNotBlank() && tableName.contains(suffix, ignoreCase = true)) wc.rows else emptyList()
        }
        val global = wildcards.flatMap { wc ->
            val suffix = wc.name.replace(Regex("(?i).*wildcard[s]?\\s*"), "").trim()
            if (suffix.isBlank()) wc.rows else emptyList()
        }
        return (matched + global).distinctBy { "${it.slug}|${it.name}|${it.isFto}" }
    }

    fun wildcardTableNames(): List<String> = wildcardTables().map { it.name }
}

data class RosterFireteam(
    val id: Int,
    val type: FireteamType,
    val tableName: String,
    val groupIndex: Int,
    val leaderUnitId: Int,
    val memberUnitIds: List<Int>
)

sealed interface FireteamIssue {
    data object NoMembers : FireteamIssue
    data object GroupMismatch : FireteamIssue
    data object TypeNotAllowed : FireteamIssue
    data object SizeInvalid : FireteamIssue
    data class LimitReached(val type: FireteamType) : FireteamIssue
    data object DuplicateMember : FireteamIssue
    data class UnitAlreadyInFireteam(val unitName: String) : FireteamIssue
    data class UnitIneligible(val unitName: String) : FireteamIssue
    data class UnitNotAllowed(val unitName: String) : FireteamIssue
    data class RowOutOfRange(val rowName: String, val count: Int, val min: Int, val max: Int) : FireteamIssue
    data class MissingRequired(val names: List<String>) : FireteamIssue
}

data class FireteamValidation(
    val issues: List<FireteamIssue>,
    val assignments: Map<Int, FireteamUnitRow>
) {
    val valid: Boolean get() = issues.isEmpty()
}

private val FTO_REGEX = Regex("\\bFTO\\b", RegexOption.IGNORE_CASE)

fun UnitCatalogEntry.matchesFireteamRow(row: FireteamUnitRow): Boolean {
    if (row.slug.isBlank()) return false
    if (!unitSlug.equals(row.slug, ignoreCase = true)) return false
    if (row.isFto) {
        val ftoText = "$optionName $unitName"
        if (!FTO_REGEX.containsMatchIn(ftoText)) return false
    }
    return true
}

fun FireteamChart.assignmentFor(
    entry: UnitCatalogEntry,
    table: FireteamTable
): Pair<FireteamUnitRow, Boolean>? {
    table.rows.firstOrNull { entry.matchesFireteamRow(it) }?.let { return it to false }
    wildcardRowsFor(table.name).firstOrNull { entry.matchesFireteamRow(it) }?.let { return it to true }
    return null
}

fun validateFireteam(
    roster: ArmyRoster,
    chart: FireteamChart,
    table: FireteamTable,
    type: FireteamType,
    memberIds: List<Int>,
    catalog: ArmyCatalog,
    ignoreFireteamId: Int? = null
): FireteamValidation {
    val issues = mutableListOf<FireteamIssue>()
    val assignments = LinkedHashMap<Int, FireteamUnitRow>()

    if (memberIds.isEmpty()) {
        return FireteamValidation(listOf(FireteamIssue.NoMembers), emptyMap())
    }
    if (memberIds.size != memberIds.distinct().size) {
        issues += FireteamIssue.DuplicateMember
    }
    if (type !in table.types) {
        issues += FireteamIssue.TypeNotAllowed
    }
    val sizeValid = when (type) {
        FireteamType.DUO -> memberIds.size == 2
        FireteamType.HARIS -> memberIds.size == 3
        FireteamType.CORE -> memberIds.size in 3..5
    }
    if (!sizeValid) issues += FireteamIssue.SizeInvalid

    val existingTeams = roster.fireteams.filter { it.id != ignoreFireteamId }
    val currentCount = existingTeams.count { it.type == type }
    if (currentCount >= chart.limit(type)) {
        issues += FireteamIssue.LimitReached(type)
    }

    val units = memberIds.mapNotNull { id -> roster.units.firstOrNull { it.id == id } }
    val firstGroup = units.firstOrNull()?.groupIndex
    if (units.size != memberIds.size) {
        issues += FireteamIssue.NoMembers
    }
    if (units.any { it.groupIndex != firstGroup }) {
        issues += FireteamIssue.GroupMismatch
    }

    val alreadyInTeam = existingTeams
        .flatMap { it.memberUnitIds }
        .toSet()

    units.forEach { unit ->
        val entry = catalog.unit(unit.member)
        val unitName = entry?.unitName ?: "#${unit.unitId}"
        if (!unit.isFireteamEligible) {
            issues += FireteamIssue.UnitIneligible(unitName)
            return@forEach
        }
        if (unit.id in alreadyInTeam) {
            issues += FireteamIssue.UnitAlreadyInFireteam(unitName)
        }
        if (entry == null) {
            issues += FireteamIssue.UnitNotAllowed(unitName)
            return@forEach
        }
        val assignment = chart.assignmentFor(entry, table)
        if (assignment == null) {
            issues += FireteamIssue.UnitNotAllowed(unitName)
        } else {
            assignments[unit.id] = assignment.first
        }
    }

    val wildcardRows = chart.wildcardRowsFor(table.name)
    val allRows = (table.rows + wildcardRows).distinctBy { "${it.slug}|${it.name}|${it.min}|${it.max}|${it.required}|${it.isFto}" }
    allRows.forEach { row ->
        val count = assignments.values.count { it == row }
        if (count < row.min || count > row.max) {
            issues += FireteamIssue.RowOutOfRange(row.name, count, row.min, row.max)
        }
    }
    val requiredRows = table.rows.filter { it.required }
    if (requiredRows.isNotEmpty() && requiredRows.none { row -> assignments.values.any { it == row } }) {
        issues += FireteamIssue.MissingRequired(requiredRows.map { it.name }.distinct())
    }

    return FireteamValidation(issues.distinct(), assignments)
}

private val BRACKET_TERMS = Regex("\\(([^)]*)\\)")

private fun normalizeUnitKey(value: String): String =
    value.trim().lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

internal fun bracketTerms(comment: String): List<String> =
    BRACKET_TERMS.findAll(comment)
        .flatMap { match -> match.groupValues[1].split(',').asSequence() }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()

/**
 * N5 Fireteam Level: number of troopers that belong to the same Unit.
 * Troopers belong to the same Unit when they share the Unit name or the Fireteams Chart
 * lists them with the same term between brackets (e.g. GRIFFIN (Fennec)).
 */
fun fireteamLevel(team: RosterFireteam, roster: ArmyRoster, catalog: ArmyCatalog): Int {
    val members = team.memberUnitIds.mapNotNull { id -> roster.units.firstOrNull { it.id == id } }
    if (members.isEmpty()) return 1
    val chart = catalog.fireteamCharts[roster.sectorialId]
    val table = chart?.tables?.firstOrNull { it.name == team.tableName }
    val counts = HashMap<String, Int>()
    members.forEach { unit ->
        val entry = catalog.unit(unit.member)
        val keys = LinkedHashSet<String>()
        if (entry == null) {
            keys.add("#${unit.unitId}")
        } else {
            normalizeUnitKey(entry.unitName).takeIf { it.isNotEmpty() }?.let(keys::add)
            val row = if (chart != null && table != null) {
                chart.assignmentFor(entry, table)?.first
            } else {
                null
            }
            if (row != null) {
                normalizeUnitKey(row.name).takeIf { it.isNotEmpty() }?.let(keys::add)
                bracketTerms(row.comment)
                    .map(::normalizeUnitKey)
                    .filter { it.isNotEmpty() }
                    .forEach(keys::add)
            }
        }
        keys.forEach { key -> counts[key] = (counts[key] ?: 0) + 1 }
    }
    return (counts.values.maxOrNull() ?: 1).coerceIn(1, 5)
}

/** Cumulative Fireteam bonuses for the given level (N5 Fireteams Module). */
fun fireteamBonuses(level: Int): List<String> = buildList {
    if (level >= 1) add("1 order activation")
    if (level >= 2) add("BS Attack (+1 SD)")
    if (level >= 3) add("+3 Discover, +1 Dodge")
    if (level >= 4) add("+1 BS")
    if (level >= 5) add("Sixth Sense")
}

/** Removes invalid members from fireteams and disbands broken fireteams after state/group changes. */
fun sanitizeFireteams(roster: ArmyRoster): ArmyRoster {
    if (roster.fireteams.isEmpty()) return roster
    val unitsById = roster.units.associateBy { it.id }
    val cleaned = roster.fireteams.mapNotNull { team ->
        val leader = unitsById[team.leaderUnitId] ?: return@mapNotNull null
        if (!leader.isFireteamEligible || leader.groupIndex != team.groupIndex) return@mapNotNull null
        val members = team.memberUnitIds.filter { id ->
            if (id == team.leaderUnitId) return@filter true
            val unit = unitsById[id] ?: return@filter false
            unit.groupIndex == team.groupIndex && unit.isFireteamEligible
        }
        if (members.size < team.type.minMembers || team.leaderUnitId !in members) null else team.copy(memberUnitIds = members)
    }
    return if (cleaned == roster.fireteams) roster else roster.copy(fireteams = cleaned)
}
