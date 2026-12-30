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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.FireteamChart
import ru.nyxsed.orders.model.FireteamIssue
import ru.nyxsed.orders.model.FireteamTable
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.FireteamUnitRow
import ru.nyxsed.orders.model.RosterUnit
import ru.nyxsed.orders.model.assignmentFor
import ru.nyxsed.orders.model.validateFireteam

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FireteamBuilderDialog(
    roster: ArmyRoster,
    catalog: ArmyCatalog,
    onCreate: (FireteamType, String, Int, Int, List<Int>) -> Boolean,
    onDismiss: () -> Unit
) {
    val chart = catalog.fireteamCharts[roster.sectorialId]
    val tables = chart?.regularTables().orEmpty()

    var selectedTableName by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf<FireteamType?>(null) }
    var selectedGroup by remember { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var leaderId by remember { mutableStateOf<Int?>(null) }
    var showAutoHelper by remember { mutableStateOf(false) }

    val selectedTable = tables.firstOrNull { it.name == selectedTableName }
    val eligibleUnits = remember(roster, catalog, selectedTable, selectedGroup) {
        if (chart == null || selectedTable == null) {
            emptyList()
        } else {
            val alreadyInTeams = roster.fireteams.flatMap { it.memberUnitIds }.toSet()
            roster.units
                .filter {
                    it.groupIndex == selectedGroup &&
                        it.id !in alreadyInTeams &&
                        it.isFireteamEligible
                }
                .mapNotNull { unit ->
                    val profile = catalog.unit(unit.member) ?: return@mapNotNull null
                    val assignment = chart.assignmentFor(profile, selectedTable)
                        ?: return@mapNotNull null
                    Pair(unit, assignment)
                }
        }
    }

    val validation = remember(roster, chart, selectedTable, selectedType, selectedIds, catalog) {
        val type = selectedType
        if (chart == null || selectedTable == null || type == null) {
            null
        } else {
            validateFireteam(
                roster = roster,
                chart = chart,
                table = selectedTable,
                type = type,
                memberIds = selectedIds,
                catalog = catalog
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(16.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.fireteam_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showAutoHelper = true }) {
                        Text(
                            text = stringResource(R.string.fireteam_auto_button),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.keyword_close))
                    }
                }

                if (chart == null || tables.isEmpty()) {
                    Text(
                        text = stringResource(R.string.fireteam_no_chart),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    return@Column
                }

                FireteamLimitsText(roster = roster, chart = chart)

                Text(
                    text = stringResource(R.string.fireteam_choose_table),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tables.forEach { table ->
                        val selected = table.name == selectedTableName
                        FireteamSelectChip(
                            text = table.name,
                            selected = selected,
                            onClick = {
                                selectedTableName = table.name
                                selectedType = table.types.firstOrNull { chart.limit(it) > 0 }
                                    ?: table.types.firstOrNull()
                                selectedIds = emptyList()
                                leaderId = null
                            }
                        )
                    }
                }

                if (selectedTable != null) {
                    FireteamSelectionChips(
                        label = stringResource(R.string.fireteam_choose_type),
                        options = selectedTable.types.toList().sortedBy { it.ordinal },
                        selected = selectedType,
                        labelOf = { it.name },
                        onSelect = { type ->
                            selectedType = type
                            selectedIds = emptyList()
                            leaderId = null
                        }
                    )

                    FireteamSelectionChips(
                        label = stringResource(R.string.fireteam_choose_group),
                        options = listOf(0, 1),
                        selected = selectedGroup,
                        labelOf = { stringResource(R.string.fireteam_group_label, it + 1) },
                        onSelect = { group ->
                            selectedGroup = group
                            selectedIds = emptyList()
                            leaderId = null
                        }
                    )

                    AllowedRowsInfo(table = selectedTable, chart = chart)

                    Text(
                        text = stringResource(R.string.fireteam_eligible),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (eligibleUnits.isEmpty()) {
                        Text(
                            text = stringResource(R.string.fireteam_no_eligible),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        eligibleUnits.forEach { (unit, assignment) ->
                            val selected = unit.id in selectedIds
                            val row = assignment.first
                            val profile = catalog.unit(unit.member)
                            val name = profile?.optionName?.takeIf { it.isNotBlank() }
                                ?: profile?.unitName
                                ?: "#${unit.unitId}"
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val newIds = if (selected) selectedIds - unit.id else selectedIds + unit.id
                                        selectedIds = newIds
                                        if (leaderId == null || leaderId !in newIds) {
                                            leaderId = newIds.firstOrNull()
                                        }
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (selected) "☑" else "☐",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = buildString {
                                                append(row.name)
                                                if (assignment.second) append(" (Wildcard)")
                                                if (row.isFto) append(" · FTO")
                                                profile?.let { append(" · ${it.points} pts") }
                                            },
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected && leaderId == unit.id) {
                                        Text(
                                            text = "★",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedIds.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.fireteam_selected_count, selectedIds.size),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.fireteam_choose_leader),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            selectedIds.forEach { id ->
                                val unit = roster.units.firstOrNull { it.id == id } ?: return@forEach
                                val profile = catalog.unit(unit.member)
                                val displayName = profile?.optionName?.takeIf { it.isNotBlank() }
                                    ?: profile?.unitName
                                    ?: "#${unit.unitId}"
                                val name = shortFireteamUnitName(displayName)
                                FireteamSelectChip(
                                    text = if (leaderId == id) "★ $name" else name,
                                    selected = leaderId == id,
                                    onClick = { leaderId = id }
                                )
                            }
                        }
                    }

                    validation?.issues?.takeIf { it.isNotEmpty() }?.forEach { issue ->
                        Text(
                            text = fireteamIssueText(issue),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val canCreate = validation?.valid == true &&
                            selectedType != null &&
                            leaderId != null &&
                            selectedTable != null
                        Button(
                            onClick = {
                                val type = selectedType ?: return@Button
                                val leader = leaderId ?: return@Button
                                val table = selectedTable ?: return@Button
                                if (onCreate(type, table.name, selectedGroup, leader, selectedIds)) {
                                    onDismiss()
                                }
                            },
                            enabled = canCreate
                        ) {
                            Text(stringResource(R.string.fireteam_create))
                        }
                    }
                }
            }
        }
    }

    if (showAutoHelper) {
        FireteamAutoDialog(
            roster = roster,
            catalog = catalog,
            onCreate = onCreate,
            onFinished = {
                showAutoHelper = false
                onDismiss()
            },
            onDismiss = { showAutoHelper = false }
        )
    }
}

@Composable
private fun FireteamLimitsText(roster: ArmyRoster, chart: FireteamChart) {
    val parts = FireteamType.entries.mapNotNull { type ->
        val limit = chart.limit(type)
        if (limit <= 0) return@mapNotNull null
        val used = roster.fireteams.count { it.type == type }
        val maxText = if (limit >= 256) "∞" else limit.toString()
        "${type.name} $used/$maxText"
    }
    if (parts.isNotEmpty()) {
        Text(
            text = stringResource(R.string.fireteam_limits, parts.joinToString(" · ")),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun <T> FireteamSelectionChips(
    label: String,
    options: List<T>,
    selected: T?,
    labelOf: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                FireteamSelectChip(
                    text = labelOf(option),
                    selected = option == selected,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun AllowedRowsInfo(table: FireteamTable, chart: FireteamChart) {
    val wildcards = chart.wildcardRowsFor(table.name)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = stringResource(R.string.fireteam_allowed),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        table.rows.forEach { row ->
            Text(
                text = formatFireteamRow(row),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (wildcards.isNotEmpty()) {
            Text(
                text = stringResource(R.string.fireteam_wildcards),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary
            )
            wildcards.forEach { row ->
                Text(
                    text = formatFireteamRow(row),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun formatFireteamRow(row: FireteamUnitRow): String {
    return buildString {
        append(row.name)
        if (row.required) append(" *")
        if (row.isFto) append(" FTO")
        append(" (")
        append(row.min)
        append("–")
        append(row.max)
        append(")")
    }
}

@Composable
private fun FireteamSelectChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun fireteamIssueText(issue: FireteamIssue): String = when (issue) {
    FireteamIssue.NoMembers -> stringResource(R.string.fireteam_error_no_members)
    FireteamIssue.GroupMismatch -> stringResource(R.string.fireteam_error_group)
    FireteamIssue.TypeNotAllowed -> stringResource(R.string.fireteam_error_type)
    FireteamIssue.SizeInvalid -> stringResource(R.string.fireteam_error_size)
    FireteamIssue.DuplicateMember -> stringResource(R.string.fireteam_error_duplicate)
    is FireteamIssue.LimitReached -> stringResource(R.string.fireteam_error_limit, issue.type.name)
    is FireteamIssue.UnitAlreadyInFireteam -> stringResource(R.string.fireteam_error_already, issue.unitName)
    is FireteamIssue.UnitIneligible -> stringResource(R.string.fireteam_error_ineligible, issue.unitName)
    is FireteamIssue.UnitNotAllowed -> stringResource(R.string.fireteam_error_not_allowed, issue.unitName)
    is FireteamIssue.RowOutOfRange -> stringResource(
        R.string.fireteam_error_row,
        issue.rowName,
        issue.count,
        issue.min,
        issue.max
    )
    is FireteamIssue.MissingRequired -> stringResource(
        R.string.fireteam_error_required,
        issue.names.joinToString(", ")
    )
}

private fun shortFireteamUnitName(fullName: String): String {
    val base = fullName.substringBefore(',').trim().ifEmpty { fullName.trim() }
    val words = base.split(Regex("\\s+")).filter { it.isNotBlank() }
    var short = if (words.size > 2) words.take(2).joinToString(" ") else base
    if (short.length > 20) short = short.take(19).trimEnd() + "…"
    return short
}
