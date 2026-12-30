package ru.nyxsed.orders.model

/** Fixed range columns of the weapon table, in centimetres (8", 16", 24", 32", 40", 48", 96"). */
val WEAPON_RANGE_COLUMNS_CM = listOf(20, 40, 60, 80, 100, 120, 240)

data class WeaponDisplayStats(
    val burst: String,
    /** Possibility of Survival (PS) value, e.g. "6". */
    val ps: String,
    /** Saving Roll text including the defence attribute, e.g. "1d ≤ 8 + ARM" or "2d ≤ 6 + ARM/2". */
    val sr: String,
    /** One modifier per [WEAPON_RANGE_COLUMNS_CM] column; null means no range band reaches that column. */
    val rangeModifiers: List<String?>
)

private val WEAPON_MARKER_REGEX = Regex("^\\[\\*+\\]$")

fun isCcWeapon(profile: WeaponProfile): Boolean =
    profile.properties.any { it.equals("CC", ignoreCase = true) } ||
        profile.mode.contains("CC", ignoreCase = true)

/** Name shown in the weapon table, e.g. "Feuerbach [Burst]" for a profile with mode "Burst Mode". */
fun weaponDisplayName(profile: WeaponProfile): String {
    val mode = profile.mode.trim()
    if (mode.isEmpty()) return profile.name
    val primary = mode.split(" · ").firstOrNull { it.isNotBlank() } ?: return profile.name
    val suffix = primary.removeSuffix(" Mode").trim()
    return if (suffix.isEmpty()) profile.name else "${profile.name} [$suffix]"
}

/** Weapon traits for the Traits column (CC and profile markers like [***] are not traits). */
fun weaponTraitNames(profile: WeaponProfile): List<String> =
    profile.properties
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .filterNot { it.equals("CC", ignoreCase = true) }
        .filterNot { WEAPON_MARKER_REGEX.matches(it) }
        .distinct()

/** PS value shown in the PS column, e.g. "6" or "-" for weapons without a PS value. */
fun weaponPsValue(profile: WeaponProfile): String {
    val damage = profile.damage.trim()
    return if (damage.isEmpty()) "-" else damage
}

/** SR text shown in the SR column, including the defending attribute, e.g. "2d ≤ 6 + ARM/2". */
fun weaponSavingRoll(profile: WeaponProfile): String {
    val savingNum = profile.savingNum.trim()
    val saving = profile.saving.trim()
    val damage = profile.damage.trim()
    if (savingNum == "*" || damage == "*") return "*"
    if (savingNum.isEmpty() || savingNum == "-" || saving.isEmpty() || saving == "-") {
        return "-"
    }
    val psPart = if (damage.isEmpty() || damage == "-" || damage == "*") "" else "$damage + "
    return "${savingNum}d ≤ $psPart$saving"
}

private fun rangeModifiers(profile: WeaponProfile): List<String?> {
    if (isCcWeapon(profile)) return List(WEAPON_RANGE_COLUMNS_CM.size) { null }
    val bands = profile.range.sortedBy { it.maxCm }
    return WEAPON_RANGE_COLUMNS_CM.map { column ->
        // A band applies from the previous maximum up to its own maximum, so the first band
        // whose maximum reaches the column value is the matching modifier.
        bands.firstOrNull { it.maxCm >= column }?.modifier?.trim()
    }
}

fun weaponDisplayStats(profile: WeaponProfile): WeaponDisplayStats = WeaponDisplayStats(
    burst = profile.burst.trim().ifEmpty { "-" },
    ps = weaponPsValue(profile),
    sr = weaponSavingRoll(profile),
    rangeModifiers = rangeModifiers(profile)
)

data class RangeColumnGroup(
    val startIndex: Int,
    val endIndex: Int
) {
    val isEmpty: Boolean get() = startIndex < 0 || endIndex < 0
}

/**
 * Fixed distance columns that stay visible and can be merged:
 * - a column where every weapon has no range band is dropped (e.g. ≤96");
 * - adjacent columns merge into one when every weapon row has the same value there;
 * - if only CC weapons exist, a single virtual column keeps the merged CC cell.
 */
fun rangeColumnGroups(
    statsList: List<WeaponDisplayStats>,
    hasCcWeapon: Boolean
): List<RangeColumnGroup> {
    val columnCount = WEAPON_RANGE_COLUMNS_CM.size
    val used = (0 until columnCount).filter { column ->
        statsList.any { stats -> stats.rangeModifiers.getOrNull(column) != null }
    }
    if (used.isEmpty()) {
        return if (hasCcWeapon) listOf(RangeColumnGroup(-1, -1)) else emptyList()
    }
    val groups = mutableListOf<RangeColumnGroup>()
    var groupStart = used.first()
    var groupEnd = used.first()
    fun sameAcrossRows(first: Int, second: Int): Boolean =
        statsList.all { stats ->
            stats.rangeModifiers.getOrNull(first) == stats.rangeModifiers.getOrNull(second)
        }
    for (index in 1 until used.size) {
        val column = used[index]
        if (column == groupEnd + 1 && sameAcrossRows(groupStart, column)) {
            groupEnd = column
        } else {
            groups.add(RangeColumnGroup(groupStart, groupEnd))
            groupStart = column
            groupEnd = column
        }
    }
    groups.add(RangeColumnGroup(groupStart, groupEnd))
    return groups
}
