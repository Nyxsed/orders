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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import ru.nyxsed.orders.model.OrderType
import ru.nyxsed.orders.model.RangeBand
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterStateAction
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.UnitCatalogEntry
import ru.nyxsed.orders.model.WeaponProfile
import ru.nyxsed.orders.ui.theme.OrderColors

private val WoundRed = Color(0xFFD32F2F)
private val NwiPink = Color(0xFFE91E63)
private val LieutenantBlue = Color(0xFF1E88E5)
private val IsolatedPurple = Color(0xFF8E24AA)

private val FireteamGreens = listOf(
    Color(0xFF1B5E20),
    Color(0xFF2E7D32),
    Color(0xFF43A047),
    Color(0xFF689F38),
    Color(0xFF00897B),
    Color(0xFF7CB342),
    Color(0xFF558B2F),
    Color(0xFF26A69A)
)

@Composable
fun RosterScreen(
    roster: ArmyRoster?,
    catalog: ArmyCatalog?,
    groupOrderCounts: List<Map<OrderType, Int>>,
    canSpendCommandToken: Boolean,
    onUnitAction: (Int, RosterStateAction) -> Unit,
    onWoundsChange: (Int, Int) -> Unit,
    onMoveUnit: (Int, Int) -> Unit,
    onFireteamCreate: (FireteamType, String, Int, Int, List<Int>) -> Boolean,
    onFireteamRemove: (Int) -> Unit,
    onSavedListsClick: () -> Unit,
    onDataClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedKeyword by remember { mutableStateOf<KeywordEntry?>(null) }
    var selectedWeapon by remember { mutableStateOf<List<WeaponProfile>?>(null) }
    var showFireteamBuilder by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val fireteamColors = remember(roster) {
        buildMap {
            roster?.fireteams?.forEach { team ->
                team.memberUnitIds.forEachIndexed { index, unitId ->
                    put(unitId, FireteamGreens[index % FireteamGreens.size])
                }
            }
        }
    }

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
                        Button(onClick = onSavedListsClick) {
                            Text(stringResource(R.string.roster_saved_lists))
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
                val query = searchQuery.trim()
                val hasFallenLt = roster.units.any { it.isLieutenant && it.isUnavailable }
                val unitSearchTexts = remember(roster, catalog) {
                    roster.units.associate { it.id to buildUnitSearchText(it, catalog) }
                }
                val lostPoints = roster.units
                    .filter { !it.isActive }
                    .sumOf { catalog.unit(it.member)?.points ?: 0 }
                val lostPercent = if (roster.maxPoints > 0) {
                    kotlin.math.round((lostPoints * 100f) / roster.maxPoints).toInt()
                } else {
                    0
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.roster_search_label)) },
                    textStyle = MaterialTheme.typography.bodySmall
                )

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

                    var anyVisible = false
                    (0 until 2).forEach { groupIndex ->
                        val allGroupUnits = orderUnitsWithFireteams(
                            roster.units.filter { it.groupIndex == groupIndex },
                            roster.fireteams
                        )
                        val units = if (query.isEmpty()) {
                            allGroupUnits
                        } else {
                            allGroupUnits.filter { unitSearchTexts[it.id]?.contains(query, ignoreCase = true) == true }
                        }
                        if (units.isNotEmpty()) {
                            anyVisible = true
                            GroupHeader(
                                groupIndex = groupIndex,
                                modelCount = units.size,
                                orders = groupOrderCounts.getOrNull(groupIndex).orEmpty()
                            )
                            units.forEach { unit ->
                                RosterUnitCard(
                                    unit = unit,
                                    catalog = catalog,
                                    groupOrderCounts = groupOrderCounts,
                                    fireteamColor = fireteamColors[unit.id],
                                    hasFallenLt = hasFallenLt,
                                    canSpendCommandToken = canSpendCommandToken,
                                    onAction = { action -> onUnitAction(unit.id, action) },
                                    onWoundsDelta = { delta -> onWoundsChange(unit.id, delta) },
                                    onMoveGroup = { onMoveUnit(unit.id, 1 - unit.groupIndex) },
                                    onKeywordClick = { selectedKeyword = it },
                                    onWeaponClick = { selectedWeapon = it }
                                )
                            }
                        }
                    }
                    if (query.isNotEmpty() && !anyVisible) {
                        Text(
                            text = stringResource(R.string.roster_no_results),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    selectedWeapon?.let { weapons ->
        WeaponDetailDialog(
            weapons = weapons,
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

private fun orderUnitsWithFireteams(
    units: List<RosterUnit>,
    fireteams: List<RosterFireteam>
): List<RosterUnit> {
    if (fireteams.isEmpty()) return units
    val byId = units.associateBy { it.id }
    val result = ArrayList<RosterUnit>(units.size)
    fireteams.forEach { team ->
        team.memberUnitIds.forEach { id ->
            byId[id]?.let { unit -> if (result.none { it.id == unit.id }) result.add(unit) }
        }
    }
    units.forEach { unit ->
        if (result.none { it.id == unit.id }) result.add(unit)
    }
    return result
}

@Composable
private fun GroupHeader(
    groupIndex: Int,
    modelCount: Int,
    orders: Map<OrderType, Int>
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.roster_group_title, groupIndex + 1, modelCount),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            OrderType.entries.forEach { type ->
                val count = orders[type] ?: 0
                if (count > 0) {
                    Icon(
                        painter = painterResource(id = type.iconResId),
                        contentDescription = type.name,
                        tint = OrderColors.getThumbColor(type),
                        modifier = Modifier.size(17.dp)
                    )
                    if (count > 1) {
                        Text(
                            text = "×$count",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RosterUnitCard(
    unit: RosterUnit,
    catalog: ArmyCatalog,
    groupOrderCounts: List<Map<OrderType, Int>>,
    fireteamColor: Color?,
    hasFallenLt: Boolean,
    canSpendCommandToken: Boolean,
    onAction: (RosterStateAction) -> Unit,
    onWoundsDelta: (Int) -> Unit,
    onMoveGroup: () -> Unit,
    onKeywordClick: (KeywordEntry) -> Unit,
    onWeaponClick: (List<WeaponProfile>) -> Unit
) {
    val profile = catalog.unit(unit.member)
    val pointsLabel = stringResource(R.string.roster_points_short)
    val inactive = !unit.isActive
    val wounded = unit.currentWounds < unit.maxWounds || unit.isUnconscious
    val borderColor = when {
        wounded -> WoundRed
        unit.isNwi -> NwiPink
        unit.isIsolated -> IsolatedPurple
        unit.isLieutenant -> LieutenantBlue
        fireteamColor != null -> fireteamColor
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }
    val borderWidth = if (borderColor == MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) 1.dp else 2.dp
    var weaponsExpanded by remember(unit.id) { mutableStateOf(false) }
    var statsFontSize by remember(profile?.stats) { mutableStateOf(10f) }

    val weaponGroups = remember(profile, catalog) {
        profile?.weaponIds
            ?.distinct()
            ?.mapNotNull { id ->
                catalog.weapons[id]?.takeIf { it.isNotEmpty() }?.let { withSuppressiveProfile(it) }
            }
            ?: emptyList()
    }
    val weaponProfileCount = weaponGroups.sumOf { it.size }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = if (inactive) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        tonalElevation = 1.dp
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
                                LieutenantBlue
                            )
                        }
                    }
                    if (profile != null) {
                        val subtitle = buildString {
                            if (profile.optionName.isNotBlank()) append(profile.optionName)
                            fun addPart(value: String) {
                                if (value.isBlank()) return
                                if (isNotEmpty()) append(" · ")
                                append(value)
                            }
                            addPart(profile.typeName)
                            addPart(profile.categoryName)
                            profile.charIds.forEach { id ->
                                addPart(catalog.chars[id]?.name.orEmpty())
                            }
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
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
                    OrderColors.IrregularThumb
                )
            }
            if (unit.isUnconscious) StatusBadge(stringResource(R.string.roster_state_unconscious), WoundRed)
            if (unit.isIsolated) StatusBadge(stringResource(R.string.roster_state_isolated), IsolatedPurple)
            if (unit.isNwi) StatusBadge(stringResource(R.string.roster_state_nwi), NwiPink)

            if (profile != null) {
                if (profile.stats.isNotBlank()) {
                    Text(
                        text = profile.stats,
                        fontSize = statsFontSize.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        onTextLayout = { result ->
                            if (result.hasVisualOverflow && statsFontSize > 6f) {
                                statsFontSize = (statsFontSize - 0.5f).coerceAtLeast(6f)
                            }
                        }
                    )
                }

                val woundTint = when {
                    unit.isNwi -> NwiPink
                    wounded -> WoundRed
                    else -> null
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        color = woundTint ?: MaterialTheme.colorScheme.onSurface
                    )
                    StateButton(
                        text = "−",
                        active = false,
                        tint = woundTint,
                        onClick = { onWoundsDelta(-1) }
                    )
                    StateButton(
                        text = "+",
                        active = false,
                        tint = woundTint,
                        onClick = { onWoundsDelta(1) }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (weaponGroups.isNotEmpty()) {
                        StateButton(
                            text = stringResource(
                                R.string.roster_weapons_toggle,
                                weaponProfileCount
                            ) + if (weaponsExpanded) " ▾" else " ▸",
                            active = false,
                            onClick = { weaponsExpanded = !weaponsExpanded }
                        )
                    }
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

                if (weaponsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        weaponGroups.forEach { profiles ->
                            val weapon = profiles.first()
                            val profilesLabel = if (profiles.size > 1) {
                                stringResource(R.string.weapon_profiles_count, profiles.size)
                            } else {
                                null
                            }
                            val summary = buildString {
                                append("B${weapon.burst} · DMG ${weapon.damage}")
                                if (weapon.saving.isNotBlank()) {
                                    append(" · ${weapon.saving}")
                                    if (weapon.savingNum.isNotBlank()) append(" (${weapon.savingNum})")
                                }
                                if (weapon.ammo.isNotBlank()) append(" · ${weapon.ammo}")
                                if (profilesLabel != null) {
                                    append(" · ")
                                    append(profilesLabel)
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onWeaponClick(profiles) },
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
                                            text = summary,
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
                    accent = IsolatedPurple,
                    onClick = { onAction(RosterStateAction.TOGGLE_ISOLATED) }
                )
                StateButton(
                    text = stringResource(R.string.roster_state_nwi),
                    active = unit.isNwi,
                    accent = NwiPink,
                    onClick = { onAction(RosterStateAction.TOGGLE_NWI) }
                )
                StateButton(
                    text = stringResource(R.string.roster_state_unconscious),
                    active = unit.isUnconscious,
                    accent = WoundRed,
                    onClick = { onAction(RosterStateAction.TOGGLE_UNCONSCIOUS) }
                )
                if (hasFallenLt && !unit.isLieutenant && unit.isActive && !unit.isIsolated &&
                    canBeLieutenant(profile, catalog)
                ) {
                    StateButton(
                        text = stringResource(R.string.roster_action_appoint_lt),
                        active = false,
                        accent = LieutenantBlue,
                        onClick = { onAction(RosterStateAction.APPOINT_LIEUTENANT) }
                    )
                }
                StateButton(
                    text = stringResource(R.string.roster_move_to_group, 2 - unit.groupIndex),
                    active = false,
                    enabled = canSpendCommandToken,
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val limits = FireteamType.entries.mapNotNull { type ->
                val limit = chart.limit(type)
                if (limit <= 0) return@mapNotNull null
                val used = roster.fireteams.count { it.type == type }
                "${type.name} $used/${if (limit >= 256) "∞" else limit}"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.fireteam_section_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                if (limits.isNotEmpty()) {
                    Text(
                        text = limits.joinToString(" · "),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                TextButton(
                    onClick = onAddClick,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 10.dp,
                        vertical = 2.dp
                    )
                ) {
                    Text(
                        text = "+",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                        compactRosterUnitName(name) + if (team.leaderUnitId == unit.id) " ★" else ""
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = memberText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

private fun compactRosterUnitName(fullName: String): String {
    val base = fullName.substringBefore(',').trim().ifEmpty { fullName.trim() }
    val first = base.split(Regex("\\s+")).firstOrNull { it.isNotBlank() } ?: base
    return if (first.length > 12) first.take(11) + "…" else first
}

private fun buildKeywords(profile: UnitCatalogEntry, catalog: ArmyCatalog): List<KeywordEntry> {
    val result = mutableListOf<KeywordEntry>()
    val seen = mutableSetOf<String>()
    fun add(entry: KeywordEntry?) {
        if (entry == null || entry.name.isBlank()) return
        val key = entry.name.lowercase()
        if (seen.add(key)) result.add(entry)
    }
    profile.skillIds.forEach { add(catalog.skills[it]) }
    profile.equipIds.forEach { add(catalog.equips[it]) }
    return result
}

private fun buildUnitSearchText(unit: RosterUnit, catalog: ArmyCatalog): String {
    val profile = catalog.unit(unit.member) ?: return "#${unit.unitId}"
    return buildString {
        append(profile.unitName).append(' ')
        append(profile.optionName).append(' ')
        append(profile.typeName).append(' ')
        append(profile.categoryName)
        profile.charIds.forEach { id -> catalog.chars[id]?.name?.let { append(' ').append(it) } }
        profile.skillIds.forEach { id -> catalog.skills[id]?.name?.let { append(' ').append(it) } }
        profile.equipIds.forEach { id -> catalog.equips[id]?.name?.let { append(' ').append(it) } }
        profile.weaponIds.distinct().forEach { id ->
            catalog.weapons[id]?.firstOrNull()?.name?.let { append(' ').append(it) }
        }
    }
}

private fun canBeLieutenant(profile: UnitCatalogEntry?, catalog: ArmyCatalog): Boolean {
    if (profile == null) return true
    if (profile.typeName.equals("REM", ignoreCase = true)) return false
    return profile.charIds.none { id ->
        catalog.chars[id]?.name.equals("Irregular", ignoreCase = true)
    }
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
    accent: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    tint: Color? = null
) {
    val background = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        active -> accent
        tint != null -> tint.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val foreground = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        active -> Color.White
        tint != null -> tint
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(text = text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = foreground)
    }
}

private fun withSuppressiveProfile(profiles: List<WeaponProfile>): List<WeaponProfile> {
    val extra = profiles
        .filter { profile ->
            profile.properties.any { it.equals("Suppressive Fire", ignoreCase = true) }
        }
        .map { profile ->
            WeaponProfile(
                id = profile.id,
                name = profile.name,
                type = profile.type,
                burst = "3",
                damage = "*",
                saving = "*",
                savingNum = "*",
                ammo = "--",
                mode = listOfNotNull(
                    profile.mode.takeIf { it.isNotBlank() },
                    "Suppressive Fire Mode"
                ).joinToString(" · "),
                range = listOf(
                    RangeBand(20, "0"),
                    RangeBand(40, "0"),
                    RangeBand(60, "-3")
                ),
                properties = listOf("[***]")
            )
        }
    return profiles + extra
}

@Composable
private fun WeaponDetailDialog(
    weapons: List<WeaponProfile>,
    catalog: ArmyCatalog?,
    onKeywordClick: (KeywordEntry) -> Unit,
    onDismiss: () -> Unit
) {
    if (weapons.isEmpty()) return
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
                weapons.forEachIndexed { index, weapon ->
                    if (index > 0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    }
                    Text(
                        text = weapon.mode.ifBlank { weapon.name },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            fun add(value: String) {
                                if (value.isBlank()) return
                                if (isNotEmpty()) append("   ")
                                append(value)
                            }
                            add(weapon.damage)
                            add(weapon.burst)
                            add(weapon.ammo)
                            add(weapon.saving)
                            add(weapon.savingNum)
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (weapon.properties.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.weapon_traits_label) + " " +
                                weapon.properties.joinToString(", "),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (weapon.range.isNotEmpty()) {
                        RangeTrack(weapon)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weapon.properties.forEach { prop ->
                            val entry = catalog?.weaponProp(prop) ?: KeywordEntry(prop, "")
                            KeywordChip(entry.name) { onKeywordClick(entry) }
                        }
                    }
                    if (weapon.ammo.isNotBlank() && weapon.ammo != "--") {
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

private fun rangeBandColor(modifier: String): Color {
    val value = modifier.trim().removePrefix("+").toIntOrNull()
    return when {
        value == null -> Color(0xFF8C9A9A)
        value >= 3 -> Color(0xFF9AD46A)
        value == 0 -> Color(0xFF00B0F0)
        value >= -3 -> Color(0xFFFFC000)
        else -> Color(0xFFF01818)
    }
}

@Composable
private fun RangeTrack(profile: WeaponProfile) {
    val bands = profile.range.sortedBy { it.maxCm }
    if (bands.isEmpty()) return
    val totalCells = maxOf(7, bands.size)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(3.dp))
    ) {
        repeat(totalCells) { index ->
            val band = bands.getOrNull(index)
            val color = if (band != null) rangeBandColor(band.modifier) else Color(0xFF8C9A9A)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .background(color)
                    .padding(horizontal = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                if (band != null) {
                    Text(
                        text = band.modifier,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1E1E),
                        maxLines = 1
                    )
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
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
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
