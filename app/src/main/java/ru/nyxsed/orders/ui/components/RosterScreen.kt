package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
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
import ru.nyxsed.orders.ai.RosterAdvice
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.FireteamChart
import ru.nyxsed.orders.model.FireteamMoveOutcome
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.KeywordEntry
import ru.nyxsed.orders.model.OrderType
import ru.nyxsed.orders.model.RangeBand
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.RosterMechanicKind
import ru.nyxsed.orders.model.RosterStateAction
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.UnitCatalogEntry
import ru.nyxsed.orders.model.WeaponProfile
import ru.nyxsed.orders.model.bootyEffectFor
import ru.nyxsed.orders.model.fireteamBonuses
import ru.nyxsed.orders.model.fireteamLevel
import ru.nyxsed.orders.model.isCcWeapon
import ru.nyxsed.orders.model.moveOutcomeWhenRemoving
import ru.nyxsed.orders.model.rangeColumnGroups
import ru.nyxsed.orders.model.weaponDisplayName
import ru.nyxsed.orders.model.weaponDisplayStats
import ru.nyxsed.orders.model.weaponTraitNames
import ru.nyxsed.orders.ui.AppLocale
import ru.nyxsed.orders.ui.theme.OrderColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WoundRed = Color(0xFFD32F2F)
private val NwiPink = Color(0xFFE91E63)
private val LieutenantBlue = Color(0xFF1E88E5)
private val IsolatedPurple = Color(0xFF8E24AA)
private val FireteamOutlineGreen = Color(0xFF2E7D32)
private val FireteamBonusGreen = Color(0xFF43A047)
private val BootyGold = Color(0xFFD4A017)

private val WEAPON_RANGE_HEADERS = listOf("≤8\"", "≤16\"", "≤24\"", "≤32\"", "≤40\"", "≤48\"", "≤96\"")

private data class WeaponDialogTarget(
    val entry: UnitCatalogEntry?,
    val profiles: List<WeaponProfile>,
    val goldWeaponNames: Set<String>
)

private data class MechanicDialogTarget(
    val unitId: Int,
    val isBooty: Boolean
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
    onMechanicSelect: (Int, RosterMechanicKind, Int?) -> Unit,
    onSavedListsClick: () -> Unit,
    onOptionsClick: () -> Unit,
    onOpponentAnalysisClick: () -> Unit,
    matchAdvice: RosterAdvice?,
    modifier: Modifier = Modifier
) {
    var selectedKeyword by remember { mutableStateOf<KeywordEntry?>(null) }
    var selectedWeapon by remember { mutableStateOf<WeaponDialogTarget?>(null) }
    var mechanicDialog by remember { mutableStateOf<MechanicDialogTarget?>(null) }
    var showFireteamBuilder by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingMove by remember { mutableStateOf<Pair<RosterUnit, Int>?>(null) }

    val fireteamByUnit = remember(roster) {
        buildMap {
            roster?.fireteams?.forEach { team ->
                team.memberUnitIds.forEach { unitId -> put(unitId, team) }
            }
        }
    }
    val fireteamLevels = remember(roster, catalog) {
        val currentRoster = roster
        val currentCatalog = catalog
        if (currentRoster == null || currentCatalog == null) {
            emptyMap()
        } else {
            currentRoster.fireteams.associate { team ->
                team.id to fireteamLevel(team, currentRoster, currentCatalog)
            }
        }
    }
    val ftMasterTeamMemberIds = remember(roster) {
        val currentRoster = roster ?: return@remember emptySet<Int>()
        buildSet {
            currentRoster.fireteams.forEach { team ->
                val hasMaster = team.memberUnitIds.any { id ->
                    currentRoster.units.firstOrNull { it.id == id }?.hasFtMaster == true
                }
                if (hasMaster) addAll(team.memberUnitIds)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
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
            TextButton(
                onClick = onOpponentAnalysisClick,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = SparklesIcon,
                    contentDescription = stringResource(R.string.ai_analysis_title),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "AI",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            RosterTopButton(stringResource(R.string.roster_saved_lists), onSavedListsClick)
            TextButton(
                onClick = onOptionsClick,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            ) {
                Text(text = "⚙", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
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
                            var unitIndex = 0
                            while (unitIndex < units.size) {
                                val unit = units[unitIndex]
                                val team = fireteamByUnit[unit.id]
                                if (team != null) {
                                    val teamUnits = mutableListOf<RosterUnit>()
                                    var nextIndex = unitIndex
                                    while (nextIndex < units.size) {
                                        val candidate = units[nextIndex]
                                        if (fireteamByUnit[candidate.id]?.id == team.id) {
                                            teamUnits.add(candidate)
                                            nextIndex++
                                        } else {
                                            break
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(
                                                2.dp,
                                                FireteamOutlineGreen,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .padding(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        teamUnits.forEach { member ->
                                            RosterUnitCard(
                                                unit = member,
                                                catalog = catalog,
                                                groupOrderCounts = groupOrderCounts,
                                                hasFallenLt = hasFallenLt,
                                                canSpendCommandToken = canSpendCommandToken,
                                                fireteamBonusLevel = fireteamLevels[team.id],
                                                ftMasterActive = member.id in ftMasterTeamMemberIds,
                                                onAction = { action -> onUnitAction(member.id, action) },
                                                onWoundsDelta = { delta -> onWoundsChange(member.id, delta) },
                                                onMoveGroup = {
                                                    pendingMove = member to (1 - member.groupIndex)
                                                },
                                                onKeywordClick = { selectedKeyword = it },
                                                onMechanicClick = { isBooty ->
                                                    mechanicDialog = MechanicDialogTarget(member.id, isBooty)
                                                },
                                                onWeaponClick = { entry, profiles, goldNames ->
                                                    selectedWeapon = WeaponDialogTarget(entry, profiles, goldNames)
                                                }
                                            )
                                        }
                                    }
                                    unitIndex = nextIndex
                                } else {
                                    RosterUnitCard(
                                        unit = unit,
                                        catalog = catalog,
                                        groupOrderCounts = groupOrderCounts,
                                        hasFallenLt = hasFallenLt,
                                        canSpendCommandToken = canSpendCommandToken,
                                        fireteamBonusLevel = null,
                                        ftMasterActive = unit.id in ftMasterTeamMemberIds,
                                        onAction = { action -> onUnitAction(unit.id, action) },
                                        onWoundsDelta = { delta -> onWoundsChange(unit.id, delta) },
                                        onMoveGroup = {
                                            pendingMove = unit to (1 - unit.groupIndex)
                                        },
                                        onKeywordClick = { selectedKeyword = it },
                                        onMechanicClick = { isBooty ->
                                            mechanicDialog = MechanicDialogTarget(unit.id, isBooty)
                                        },
                                        onWeaponClick = { entry, profiles, goldNames ->
                                            selectedWeapon = WeaponDialogTarget(entry, profiles, goldNames)
                                        }
                                    )
                                    unitIndex++
                                }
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
                    if (matchAdvice != null) {
                        MatchAdviceCard(advice = matchAdvice)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    selectedWeapon?.let { target ->
        WeaponDetailDialog(
            entry = target.entry,
            weapons = target.profiles,
            goldWeaponNames = target.goldWeaponNames,
            catalog = catalog,
            onKeywordClick = { keyword ->
                selectedWeapon = null
                selectedKeyword = keyword
            },
            onDismiss = { selectedWeapon = null }
        )
    }

    mechanicDialog?.let { target ->
        val unit = roster?.units?.firstOrNull { it.id == target.unitId }
        if (unit != null) {
            MechanicRollDialog(
                title = stringResource(
                    if (target.isBooty) R.string.help_booty_title else R.string.help_metachemistry_title
                ),
                isBooty = target.isBooty,
                currentRoll = if (target.isBooty) unit.bootyRoll else unit.metachemistryRoll,
                onSelect = { value ->
                    onMechanicSelect(
                        unit.id,
                        if (target.isBooty) RosterMechanicKind.BOOTY else RosterMechanicKind.METACHEMISTRY,
                        value
                    )
                },
                onDismiss = { mechanicDialog = null }
            )
        }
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

    pendingMove?.let { (unit, targetGroup) ->
        val team = roster?.fireteams?.firstOrNull { unit.id in it.memberUnitIds }
        val profile = catalog?.unit(unit.member)
        MoveUnitConfirmDialog(
            unitId = unit.id,
            unitName = profile?.unitName ?: "#${unit.unitId}",
            targetGroup = targetGroup,
            fireteam = team,
            onConfirm = {
                pendingMove = null
                onMoveUnit(unit.id, targetGroup)
            },
            onDismiss = { pendingMove = null }
        )
    }
}

@Composable
private fun MoveUnitConfirmDialog(
    unitId: Int,
    unitName: String,
    targetGroup: Int,
    fireteam: RosterFireteam?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.move_unit_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        R.string.move_unit_text,
                        unitName,
                        targetGroup + 1
                    )
                )
                Text(
                    text = stringResource(R.string.move_unit_token_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                if (fireteam != null) {
                    val outcome = fireteam.moveOutcomeWhenRemoving(unitId)
                    val message = when (outcome) {
                        FireteamMoveOutcome.DISBAND_LEADER ->
                            stringResource(R.string.move_fireteam_disband_leader)
                        FireteamMoveOutcome.DISBAND_TOO_SMALL ->
                            stringResource(
                                R.string.move_fireteam_disband_too_small,
                                fireteam.memberUnitIds.size - 1,
                                fireteam.type.minMembers
                            )
                        FireteamMoveOutcome.LEAVE_TEAM ->
                            stringResource(
                                R.string.move_fireteam_leave_team,
                                fireteam.memberUnitIds.size - 1
                            )
                    }
                    Text(
                        text = message,
                        color = if (outcome == FireteamMoveOutcome.LEAVE_TEAM) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.move_confirm_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.import_cancel))
            }
        }
    )
}

@Composable
private fun MatchAdviceCard(advice: RosterAdvice) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = SparklesIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.ai_advice_title),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            val metaLine = buildString {
                if (advice.meta.isNotBlank()) append(advice.meta)
                if (advice.createdAt > 0) {
                    if (isNotEmpty()) append(" · ")
                    append(SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(advice.createdAt)))
                }
            }
            if (metaLine.isNotBlank()) {
                Text(
                    text = metaLine,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MatchAnalysisContent(analysis = advice.analysis)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Icon(
                            painter = painterResource(id = type.iconResId),
                            contentDescription = type.name,
                            tint = OrderColors.getThumbColor(type),
                            modifier = Modifier.size(17.dp)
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
    hasFallenLt: Boolean,
    canSpendCommandToken: Boolean,
    fireteamBonusLevel: Int?,
    ftMasterActive: Boolean,
    onAction: (RosterStateAction) -> Unit,
    onWoundsDelta: (Int) -> Unit,
    onMoveGroup: () -> Unit,
    onKeywordClick: (KeywordEntry) -> Unit,
    onMechanicClick: (Boolean) -> Unit,
    onWeaponClick: (UnitCatalogEntry, List<WeaponProfile>, Set<String>) -> Unit
) {
    val profile = catalog.unit(unit.member)
    val isTag = profile?.typeName.equals("TAG", ignoreCase = true)
    val pointsLabel = stringResource(R.string.roster_points_short)
    val inactive = !unit.isActive
    val wounded = unit.currentWounds < unit.maxWounds || unit.isUnconscious
    val borderColor = when {
        unit.isNwi -> NwiPink
        wounded -> WoundRed
        unit.isIsolated -> IsolatedPurple
        unit.isLieutenant -> LieutenantBlue
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }
    val borderWidth = if (borderColor == MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)) 1.dp else 2.dp
    var statsFontSize by remember(profile?.stats) { mutableStateOf(10f) }
    val supportsNwiDogged = unit.hasNwiOrDogged || (profile != null && catalog.hasNwiOrDogged(profile))

    val bootyEffect = remember(unit.bootyRoll, isTag) { bootyEffectFor(unit.bootyRoll, isTag) }
    val weaponGroups = remember(profile, catalog) {
        profile?.weaponIds
            ?.distinct()
            ?.mapNotNull { id ->
                catalog.weapons[id]?.takeIf { it.isNotEmpty() }?.let { withSuppressiveProfile(it) }
            }
            ?: emptyList()
    }
    val bootyWeaponGroups = remember(bootyEffect, catalog) {
        if (bootyEffect == null || !bootyEffect.isWeapon) {
            emptyList()
        } else {
            bootyEffect.weaponNames.mapNotNull { name ->
                catalog.weaponProfilesByName(name)
                    .takeIf { it.isNotEmpty() }
                    ?.let { withSuppressiveProfile(it) }
            }
        }
    }
    val allWeaponProfiles = remember(weaponGroups, bootyWeaponGroups) {
        weaponGroups.flatten() + bootyWeaponGroups.flatten()
    }
    val bootyGoldWeaponNames = remember(bootyEffect) {
        if (bootyEffect?.isWeapon == true) bootyEffect.weaponNames.toSet() else emptySet()
    }
    val weaponProfileCount = weaponGroups.sumOf { it.size } + bootyWeaponGroups.sumOf { it.size }
    val displayCounts = if (ftMasterActive) {
        unit.orders.copy(regular = unit.orders.regular + unit.orders.irregular, irregular = 0)
    } else {
        unit.orders
    }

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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile?.optionName?.takeIf { it.isNotBlank() }
                            ?: profile?.unitName
                            ?: stringResource(R.string.roster_unknown_unit, unit.unitId),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        OrderType.entries.forEach { type ->
                            if (displayCounts.countOf(type) > 0) {
                                Icon(
                                    painter = painterResource(id = type.iconResId),
                                    contentDescription = type.name,
                                    tint = OrderColors.getThumbColor(type),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (profile != null) {
                val characteristics = buildString {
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
                if (characteristics.isNotBlank()) {
                    Text(
                        text = characteristics,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (fireteamBonusLevel != null) {
                Text(
                    text = stringResource(
                        R.string.fireteam_bonus_format,
                        fireteamBonusLevel,
                        fireteamBonuses(fireteamBonusLevel).joinToString(" · ")
                    ),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FireteamBonusGreen,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (unit.isOffTableDeployment) {
                StatusBadge(
                    stringResource(
                        if (unit.isDeployed) R.string.roster_state_deployed else R.string.roster_state_offtable
                    ),
                    OrderColors.IrregularThumb
                )
            }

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
                    if (weaponGroups.isNotEmpty() || bootyWeaponGroups.isNotEmpty()) {
                        StateButton(
                            text = stringResource(
                                R.string.roster_weapons_toggle,
                                weaponProfileCount
                            ) + " ›",
                            active = false,
                            onClick = {
                                onWeaponClick(profile, allWeaponProfiles, bootyGoldWeaponNames)
                            }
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
                            val baseName = keyword.name.substringBefore('(').trim()
                            val isBooty = baseName.equals("Booty", ignoreCase = true)
                            val isMeta = baseName.equals("MetaChemistry", ignoreCase = true) ||
                                baseName.equals("Metachemistry", ignoreCase = true)
                            if (isBooty || isMeta) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    KeywordChip(keyword.name, onClick = { onKeywordClick(keyword) })
                                    DiceButton(onClick = { onMechanicClick(isBooty) })
                                }
                            } else {
                                KeywordChip(keyword.name, onClick = { onKeywordClick(keyword) })
                            }
                        }
                    }
                }
                if (unit.bootyRoll != null || unit.metachemistryRoll != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        unit.bootyRoll?.let { roll ->
                            if (bootyEffect == null) {
                                MechanicTableResultRow(
                                    label = stringResource(R.string.help_booty_title),
                                    roll = roll,
                                    isBooty = true,
                                    color = BootyGold,
                                    onClick = { onMechanicClick(true) }
                                )
                            } else {
                                MechanicResultTextRow(
                                    label = stringResource(R.string.help_booty_title),
                                    value = bootyEffect.text,
                                    color = BootyGold,
                                    onClick = { onMechanicClick(true) }
                                )
                            }
                        }
                        unit.metachemistryRoll?.let { roll ->
                            MechanicTableResultRow(
                                label = stringResource(R.string.help_metachemistry_title),
                                roll = roll,
                                isBooty = false,
                                color = MaterialTheme.colorScheme.primary,
                                onClick = { onMechanicClick(false) }
                            )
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
                if (supportsNwiDogged) {
                    StateButton(
                        text = stringResource(R.string.roster_state_nwi),
                        active = unit.isNwi,
                        accent = NwiPink,
                        onClick = { onAction(RosterStateAction.TOGGLE_NWI) }
                    )
                }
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
                    val level = fireteamLevel(team, roster, catalog)
                    val memberText = team.memberUnitIds.mapNotNull { id ->
                        val unit = roster.units.firstOrNull { it.id == id } ?: return@mapNotNull null
                        val profile = catalog.unit(unit.member)
                        val name = profile?.optionName?.takeIf { it.isNotBlank() }
                            ?: profile?.unitName
                            ?: "#${unit.unitId}"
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
                                StatusBadge(
                                    stringResource(R.string.fireteam_level_format, level),
                                    FireteamBonusGreen
                                )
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

private fun buildKeywords(
    profile: UnitCatalogEntry,
    catalog: ArmyCatalog
): List<KeywordEntry> {
    val result = mutableListOf<KeywordEntry>()
    val seen = mutableSetOf<String>()
    fun add(entry: KeywordEntry?) {
        if (entry == null || entry.name.isBlank()) return
        val key = entry.name.lowercase()
        if (seen.add(key)) result.add(entry)
    }
    profile.skillIds.forEach { id ->
        val base = catalog.skills[id] ?: return@forEach
        val extras = catalog.skillExtras(profile, id)
        val label = ArmyCatalog.formatKeywordWithExtras(base.name, extras)
        add(base.copy(name = label))
    }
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
        profile.skillIds.forEach { id ->
            catalog.skillDisplayName(profile, id).takeIf { it.isNotBlank() }?.let { append(' ').append(it) }
        }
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
private fun DiceButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "🎲", fontSize = 10.sp)
    }
}

@Composable
private fun MechanicResultTextRow(
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit
) {
    Text(
        text = stringResource(R.string.mechanic_result_line, label, value),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 1.dp)
    )
}

@Composable
private fun MechanicTableResultRow(
    label: String,
    roll: Int,
    isBooty: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    val entry = mechanicTableFor(isBooty).firstOrNull { it.matches(roll) } ?: return
    MechanicResultTextRow(
        label = label,
        value = "${entry.icon} ${stringResource(entry.titleRes)}",
        color = color,
        onClick = onClick
    )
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
                mode = "Suppressive Fire Mode",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeaponDetailDialog(
    entry: UnitCatalogEntry?,
    weapons: List<WeaponProfile>,
    goldWeaponNames: Set<String>,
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
                .padding(horizontal = 8.dp, vertical = 16.dp)
                .clip(RoundedCornerShape(16.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.weapon_table_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.keyword_close))
                    }
                }
                WeaponProfileTable(
                    entry = entry,
                    weapons = weapons,
                    goldWeaponNames = goldWeaponNames,
                    catalog = catalog,
                    onKeywordClick = onKeywordClick
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeaponProfileTable(
    entry: UnitCatalogEntry?,
    weapons: List<WeaponProfile>,
    goldWeaponNames: Set<String>,
    catalog: ArmyCatalog?,
    onKeywordClick: (KeywordEntry) -> Unit
) {
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val shape = RoundedCornerShape(6.dp)
    val alternateRow = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
    val statsList = remember(weapons) {
        weapons.map { profile -> weaponDisplayStats(profile) }
    }
    val hasCcWeapon = remember(weapons) { weapons.any(::isCcWeapon) }
    val rangeGroups = remember(statsList, hasCcWeapon) {
        rangeColumnGroups(statsList, hasCcWeapon)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, borderColor, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            WeaponHeaderCell(
                text = stringResource(R.string.weapon_table_name),
                modifier = Modifier.weight(1.6f)
            )
            rangeGroups.forEach { group ->
                WeaponHeaderCell(
                    text = if (group.isEmpty) "" else WEAPON_RANGE_HEADERS.getOrNull(group.endIndex).orEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }
            WeaponHeaderCell(
                text = stringResource(R.string.weapon_table_burst),
                modifier = Modifier.weight(0.65f)
            )
            WeaponHeaderCell(
                text = stringResource(R.string.weapon_table_sr),
                modifier = Modifier.weight(2.0f)
            )
            WeaponHeaderCell(
                text = stringResource(R.string.weapon_table_traits),
                modifier = Modifier.weight(1.5f)
            )
        }
        weapons.forEachIndexed { index, profile ->
            val stats = statsList[index]
            val rowBg = if (index % 2 == 0) Color.Transparent else alternateRow
            val nameColor = if (profile.name in goldWeaponNames) BootyGold else MaterialTheme.colorScheme.onSurface
            HorizontalDivider(color = borderColor, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                WeaponBodyCell(modifier = Modifier.weight(1.6f), background = rowBg) {
                    Text(
                        text = weaponDisplayName(profile),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = nameColor,
                        textAlign = TextAlign.Center,
                        lineHeight = 9.sp
                    )
                }
                if (isCcWeapon(profile)) {
                    if (rangeGroups.isNotEmpty()) {
                        WeaponBodyCell(
                            modifier = Modifier.weight(rangeGroups.size.toFloat()),
                            background = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = stringResource(R.string.weapon_cc_cell),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    rangeGroups.forEach { group ->
                        val modifier = if (group.isEmpty) null else stats.rangeModifiers.getOrNull(group.startIndex)
                        val background = if (modifier == null) rowBg else rangeBandColor(modifier)
                        WeaponBodyCell(modifier = Modifier.weight(1f), background = background) {
                            if (modifier != null) {
                                Text(
                                    text = modifier,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1E1E),
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                WeaponBodyCell(modifier = Modifier.weight(0.65f), background = rowBg) {
                    Text(
                        text = stats.burst,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
                WeaponBodyCell(modifier = Modifier.weight(2.0f), background = rowBg) {
                    Text(
                        text = stats.sr,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        lineHeight = 8.5.sp
                    )
                }
                WeaponBodyCell(modifier = Modifier.weight(1.5f), background = rowBg) {
                    val traits = weaponTraitNames(profile)
                    if (traits.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.Center
                        ) {
                            traits.forEach { trait ->
                                val traitEntry = catalog?.weaponProp(trait) ?: KeywordEntry(trait, "")
                                Text(
                                    text = trait,
                                    fontSize = 7.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clickable { onKeywordClick(traitEntry) }
                                        .padding(horizontal = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponHeaderCell(text: String, modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 1.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 8.5.sp
        )
    }
}

@Composable
private fun WeaponBodyCell(
    modifier: Modifier,
    background: Color,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(background)
            .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            .padding(horizontal = 1.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun rangeBandColor(modifier: String): Color {
    val value = modifier.trim().removeSuffix("*").removePrefix("+").toIntOrNull()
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
            .height(32.dp)
            .clip(RoundedCornerShape(3.dp))
    ) {
        repeat(totalCells) { index ->
            val band = bands.getOrNull(index)
            val color = if (band != null) rangeBandColor(band.modifier) else Color(0xFF8C9A9A)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .background(color)
                    .padding(horizontal = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                if (band != null) {
                    val inches = kotlin.math.round(band.maxCm / 2.5).toInt()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$inches\"",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF1E1E1E),
                            maxLines = 1
                        )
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
}

@Composable
private fun KeywordDescriptionDialog(
    keyword: KeywordEntry,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val language = AppLocale.current(LocalContext.current)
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
                    text = keyword.descriptionFor(language).ifBlank {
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
