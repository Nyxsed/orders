package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.FireteamChart
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.KeywordEntry
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterStateAction
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.UnitCatalogEntry
import ru.nyxsed.orders.model.WeaponProfile
import ru.nyxsed.orders.ui.theme.OrderColors

@Composable
fun RosterScreen(
    roster: ArmyRoster?,
    catalog: ArmyCatalog?,
    onUnitAction: (Int, RosterStateAction) -> Unit,
    onWoundsChange: (Int, Int) -> Unit,
    onMoveUnit: (Int, Int) -> Unit,
    onFireteamCreate: (FireteamType, String, Int, Int, List<Int>) -> Boolean,
    onFireteamRemove: (Int) -> Unit,
    onImportClick: () -> Unit,
    onSavedListsClick: () -> Unit,
    onDataClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedKeyword by remember { mutableStateOf<KeywordEntry?>(null) }
    var selectedWeapon by remember { mutableStateOf<WeaponProfile?>(null) }
    var showFireteamBuilder by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (roster != null) {
                SectorialIcon(sectorialId = roster.sectorialId, size = 26.dp)
            }
            Text(
                text = stringResource(R.string.roster_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            RosterTopButton(stringResource(R.string.roster_saved_lists), onSavedListsClick)
            RosterTopButton(stringResource(R.string.roster_data), onDataClick)
            RosterTopButton(stringResource(R.string.import_army), onImportClick)
        }

        when {
            roster == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.roster_empty_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onImportClick) {
                            Text(stringResource(R.string.import_army))
                        }
                    }
                }
            }
            catalog == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.roster_loading_catalog),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            else -> {
                val chart = catalog.fireteamCharts[roster.sectorialId]
                val lostPoints = roster.units
                    .filter { !it.isActive }
                    .sumOf { catalog.unit(it.member)?.points ?: 0 }
                val lostPercent = if (roster.maxPoints > 0) {
                    kotlin.math.round((lostPoints * 100f) / roster.maxPoints).toInt()
                } else {
                    0
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildString {
                            append(roster.armyName ?: roster.sectorialName)
                            append(" · ")
                            append(roster.sectorialName)
                            append(" · ")
                            append(roster.maxPoints)
                            append(" pts · ")
                            append(roster.units.size)
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.roster_casualties,
                            lostPoints,
                            roster.maxPoints,
                            lostPercent
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (lostPoints > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )

                    if (chart != null && chart.regularTables().isNotEmpty()) {
                        FireteamSection(
                            roster = roster,
                            chart = chart,
                            catalog = catalog,
                            onAddClick = { showFireteamBuilder = true },
                            onRemove = onFireteamRemove
                        )
                    }

                    (0 until 2).forEach { groupIndex ->
                        val units = roster.units.filter { it.groupIndex == groupIndex }
                        if (units.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.roster_group_title,
                                        groupIndex + 1,
                                        units.size
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                            units.forEach { unit ->
                                RosterUnitCard(
                                    unit = unit,
                                    catalog = catalog,
                                    fireteam = roster.fireteams.firstOrNull { unit.id in it.memberUnitIds },
                                    onAction = { action -> onUnitAction(unit.id, action) },
                                    onWoundsDelta = { delta -> onWoundsChange(unit.id, delta) },
                                    onMoveGroup = { onMoveUnit(unit.id, 1 - unit.groupIndex) },
                                    onKeywordClick = { selectedKeyword = it },
                                    onWeaponClick = { selectedWeapon = it }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    selectedWeapon?.let { weapon ->
        WeaponDetailDialog(
            weapon = weapon,
            catalog = catalog,
            onKeywordClick = { keyword ->
                selectedWeapon = null
                selectedKeyword = keyword
            },
            onDismiss = { selectedWeapon = null }
        )
    }

    selectedKeyword?.let { keyword ->
        KeywordDescriptionDialog(
            keyword = keyword,
            onDismiss = { selectedKeyword = null }
        )
    }

    if (showFireteamBuilder) {
        val currentRoster = roster
        val currentCatalog = catalog
        if (currentRoster != null && currentCatalog != null) {
            FireteamBuilderDialog(
                roster = currentRoster,
                catalog = currentCatalog,
                onCreate = onFireteamCreate,
                onDismiss = { showFireteamBuilder = false }
            )
        }
    }
}

@Composable
private fun RosterTopButton(text: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RosterUnitCard(
    unit: RosterUnit,
    catalog: ArmyCatalog,
    fireteam: RosterFireteam?,
    onAction: (RosterStateAction) -> Unit,
    onWoundsDelta: (Int) -> Unit,
    onMoveGroup: () -> Unit,
    onKeywordClick: (KeywordEntry) -> Unit,
    onWeaponClick: (WeaponProfile) -> Unit
) {
    val profile = catalog.unit(unit.member)
    val pointsLabel = stringResource(R.string.roster_points_short)
    val inactive = !unit.isActive
    val borderColor = when {
        unit.isUnconscious -> MaterialTheme.colorScheme.error
        unit.isIsolated -> OrderColors.IrregularThumb
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = if (inactive) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = profile?.unitName ?: stringResource(R.string.roster_unknown_unit, unit.unitId),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        if (unit.isLieutenant) {
                            StatusBadge(
                                stringResource(R.string.roster_lt_badge),
                                MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (profile != null) {
                        val loadout = buildString {
                            if (profile.optionName.isNotBlank()) append(profile.optionName)
                            if (profile.typeName.isNotBlank() || profile.categoryName.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(profile.typeName)
                                if (profile.typeName.isNotBlank() && profile.categoryName.isNotBlank()) append(" · ")
                                append(profile.categoryName)
                            }
                        }
                        if (loadout.isNotBlank()) {
                            Text(
                                text = loadout,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (profile != null) {
                    Text(
                        text = buildString {
                            append(profile.points)
                            append(' ')
                            append(pointsLabel)
                            if (profile.swc.isNotBlank() && profile.swc != "0") {
                                append(" · SWC ")
                                append(profile.swc)
                            }
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (unit.isOffTableDeployment) {
                StatusBadge(
                    stringResource(
                        if (unit.isDeployed) R.string.roster_state_deployed else R.string.roster_state_offtable
                    ),
                    if (unit.isDeployed) MaterialTheme.colorScheme.primary else OrderColors.IrregularThumb
                )
            }
            if (fireteam != null) {
                StatusBadge(
                    text = fireteam.type.name + if (fireteam.leaderUnitId == unit.id) " ★" else "",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (unit.isUnconscious) StatusBadge(stringResource(R.string.roster_state_unconscious), MaterialTheme.colorScheme.error)
            if (unit.isIsolated) StatusBadge(stringResource(R.string.roster_state_isolated), OrderColors.IrregularThumb)
            if (unit.isNwi) StatusBadge(stringResource(R.string.roster_state_nwi), MaterialTheme.colorScheme.primary)

            if (profile != null) {
                if (profile.stats.isNotBlank()) {
                    Text(
                        text = profile.stats,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.roster_wounds_label,
                            unit.currentWounds,
                            unit.maxWounds
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (unit.currentWounds == 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    StateButton(
                        text = "−",
                        active = false,
                        onClick = { onWoundsDelta(-1) }
                    )
                    StateButton(
                        text = "+",
                        active = false,
                        onClick = { onWoundsDelta(1) }
                    )
                }

                val keywords = remember(profile, catalog) {
                    buildKeywords(profile, catalog)
                }
                if (keywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        keywords.forEach { keyword ->
                            KeywordChip(keyword.name, onClick = { onKeywordClick(keyword) })
                        }
                    }
                }

                val weapons = profile.weaponIds.mapNotNull { catalog.weapons[it] }.distinctBy { it.id }
                if (weapons.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        weapons.forEach { weapon ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onWeaponClick(weapon) },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 4.dp)
                                        ) {
                                            Text(
                                                text = "⚔ ${weapon.name}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = buildString {
                                                    append("B${weapon.burst} · DMG ${weapon.damage}")
                                                    if (weapon.saving.isNotBlank()) {
                                                        append(" · ${weapon.saving}")
                                                        if (weapon.savingNum.isNotBlank()) append(" (${weapon.savingNum})")
                                                    }
                                                    if (weapon.ammo.isNotBlank()) append(" · ${weapon.ammo}")
                                                },
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "›",
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.roster_unknown_unit_hint),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StateButton(
                    text = stringResource(R.string.roster_state_isolated),
                    active = unit.isIsolated,
                    onClick = { onAction(RosterStateAction.TOGGLE_ISOLATED) }
                )
                StateButton(
                    text = stringResource(R.string.roster_state_nwi),
                    active = unit.isNwi,
                    onClick = { onAction(RosterStateAction.TOGGLE_NWI) }
                )
                StateButton(
                    text = stringResource(R.string.roster_state_unconscious),
                    active = unit.isUnconscious,
                    accent = MaterialTheme.colorScheme.error,
                    onClick = { onAction(RosterStateAction.TOGGLE_UNCONSCIOUS) }
                )
                StateButton(
                    text = stringResource(R.string.roster_action_clear),
                    active = false,
                    onClick = { onAction(RosterStateAction.CLEAR) }
                )
                if (unit.isOffTableDeployment) {
                    StateButton(
                        text = stringResource(
                            if (unit.isDeployed) R.string.roster_action_undeploy else R.string.roster_action_deploy
                        ),
                        active = unit.isDeployed,
                        onClick = { onAction(RosterStateAction.TOGGLE_DEPLOYED) }
                    )
                }
                if (!unit.isLieutenant && unit.isActive && !unit.isIsolated && canBeLieutenant(profile, catalog)) {
                    StateButton(
                        text = stringResource(R.string.roster_action_appoint_lt),
                        active = false,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onAction(RosterStateAction.APPOINT_LIEUTENANT) }
                    )
                }
                StateButton(
                    text = stringResource(R.string.roster_move_to_group, 2 - unit.groupIndex),
                    active = false,
                    onClick = onMoveGroup
                )
            }
        }
    }
}

@Composable
private fun FireteamSection(
    roster: ArmyRoster,
    chart: FireteamChart,
    catalog: ArmyCatalog,
    onAddClick: () -> Unit,
    onRemove: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.fireteam_section_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onAddClick,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 8.dp,
                        vertical = 2.dp
                    )
                ) {
                    Text(
                        text = stringResource(R.string.fireteam_create),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            val limits = FireteamType.entries.mapNotNull { type ->
                val limit = chart.limit(type)
                if (limit <= 0) return@mapNotNull null
                val used = roster.fireteams.count { it.type == type }
                "${type.name} $used/${if (limit >= 256) "∞" else limit}"
            }
            if (limits.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.fireteam_limits, limits.joinToString(" · ")),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (roster.fireteams.isEmpty()) {
                Text(
                    text = stringResource(R.string.fireteam_none),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                roster.fireteams.forEach { team ->
                    val memberText = team.memberUnitIds.mapNotNull { id ->
                        val unit = roster.units.firstOrNull { it.id == id } ?: return@mapNotNull null
                        val name = catalog.unit(unit.member)?.unitName ?: "#${unit.unitId}"
                        shortRosterUnitName(name) + if (team.leaderUnitId == unit.id) " ★" else ""
                    }.joinToString(", ")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                StatusBadge(team.type.name, MaterialTheme.colorScheme.primary)
                                Text(
                                    text = team.tableName,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = memberText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = { onRemove(team.id) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 6.dp,
                                vertical = 2.dp
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.fireteam_dissolve),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun shortRosterUnitName(fullName: String): String {
    val base = fullName.substringBefore(',').trim().ifEmpty { fullName.trim() }
    val words = base.split(Regex("\\s+")).filter { it.isNotBlank() }
    var short = if (words.size > 2) words.take(2).joinToString(" ") else base
    if (short.length > 20) short = short.take(19).trimEnd() + "…"
    return short
}

@Composable
private fun StatusBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun KeywordChip(name: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = name,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun StateButton(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val background = if (active) accent else MaterialTheme.colorScheme.surfaceVariant
    val foreground = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = foreground)
    }
}

private fun canBeLieutenant(profile: UnitCatalogEntry?, catalog: ArmyCatalog): Boolean {
    if (profile == null) return true
    if (profile.typeName.equals("REM", ignoreCase = true)) return false
    return profile.charIds.none { id ->
        catalog.chars[id]?.name.equals("Irregular", ignoreCase = true)
    }
}

private fun buildKeywords(profile: UnitCatalogEntry, catalog: ArmyCatalog): List<KeywordEntry> {
    val result = mutableListOf<KeywordEntry>()
    val seen = mutableSetOf<String>()
    fun add(entry: KeywordEntry?) {
        if (entry == null || entry.name.isBlank()) return
        val key = entry.name.lowercase()
        if (seen.add(key)) result.add(entry)
    }
    if (profile.typeName.isNotBlank()) add(KeywordEntry(profile.typeName, ""))
    if (profile.categoryName.isNotBlank()) add(KeywordEntry(profile.categoryName, ""))
    profile.charIds.forEach { add(catalog.chars[it]) }
    profile.skillIds.forEach { add(catalog.skills[it]) }
    profile.equipIds.forEach { add(catalog.equips[it]) }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeaponDetailDialog(
    weapon: WeaponProfile,
    catalog: ArmyCatalog?,
    onKeywordClick: (KeywordEntry) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
                .clip(RoundedCornerShape(16.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = weapon.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (weapon.mode.isNotBlank()) {
                        Text(weapon.mode, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = buildString {
                        if (weapon.type.isNotBlank()) append(weapon.type)
                        if (weapon.burst.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append("Burst ${weapon.burst}")
                        }
                        if (weapon.damage.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append("Damage ${weapon.damage}")
                        }
                        if (weapon.saving.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append("Save ${weapon.saving}")
                            if (weapon.savingNum.isNotBlank()) append(" (${weapon.savingNum})")
                        }
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (weapon.ammo.isNotBlank()) {
                    val ammoEntry = catalog?.ammo?.values?.firstOrNull {
                        it.name.equals(weapon.ammo, ignoreCase = true)
                    } ?: KeywordEntry(weapon.ammo, "")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.weapon_ammo_label),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        KeywordChip(ammoEntry.name) { onKeywordClick(ammoEntry) }
                    }
                }

                if (weapon.range.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.weapon_range_label),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        weapon.range.forEach { band ->
                            Text(
                                text = stringResource(
                                    R.string.weapon_range_row,
                                    band.maxCm,
                                    band.modifier
                                ),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (weapon.properties.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.weapon_keywords_label),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weapon.properties.forEach { prop ->
                                val entry = catalog?.weaponProp(prop) ?: KeywordEntry(prop, "")
                                KeywordChip(entry.name) { onKeywordClick(entry) }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.keyword_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun KeywordDescriptionDialog(
    keyword: KeywordEntry,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = keyword.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = keyword.description.ifBlank {
                        stringResource(R.string.keyword_no_description)
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (keyword.wiki.isNotBlank()) {
                        TextButton(onClick = {
                            runCatching { uriHandler.openUri(keyword.wiki) }
                        }) {
                            Text(stringResource(R.string.keyword_open_wiki), fontSize = 12.sp)
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.keyword_close))
                    }
                }
            }
        }
    }
}
