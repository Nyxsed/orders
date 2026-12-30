package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.FireteamProposal
import ru.nyxsed.orders.model.FireteamType
import ru.nyxsed.orders.model.RosterFireteam
import ru.nyxsed.orders.model.proposeFireteamVariants

private val AutoBuilderSteps = listOf(
    FireteamType.CORE,
    FireteamType.HARIS,
    FireteamType.DUO
)

@Composable
fun FireteamAutoDialog(
    roster: ArmyRoster,
    catalog: ArmyCatalog,
    onCreate: (FireteamType, String, Int, Int, List<Int>) -> Boolean,
    onFinished: () -> Unit,
    onDismiss: () -> Unit
) {
    val chart = catalog.fireteamCharts[roster.sectorialId]
    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedProposals by remember { mutableStateOf<List<FireteamProposal>>(emptyList()) }
    val stepType = AutoBuilderSteps[stepIndex]

    val previousSelections = selectedProposals.filter { it.type != stepType }
    val variants = remember(roster, catalog, chart, stepType, previousSelections) {
        if (chart == null) {
            emptyList()
        } else {
            proposeFireteamVariants(
                roster = roster,
                chart = chart,
                catalog = catalog,
                type = stepType,
                additionalFireteams = previousSelections.mapIndexed { index, proposal ->
                    RosterFireteam(
                        id = -(index + 1),
                        type = proposal.type,
                        tableName = proposal.tableName,
                        groupIndex = proposal.groupIndex,
                        leaderUnitId = proposal.leaderUnitId,
                        memberUnitIds = proposal.memberUnitIds
                    )
                }
            )
        }
    }

    val selectedForType = selectedProposals.filter { it.type == stepType }
    val limit = chart?.limit(stepType) ?: 0
    val maxAllowed = if (limit >= 256) Int.MAX_VALUE else limit
    val existingCount = roster.fireteams.count { it.type == stepType }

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
                        text = stringResource(R.string.fireteam_auto_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.keyword_close))
                    }
                }
                Text(
                    text = stringResource(
                        R.string.fireteam_auto_step,
                        stepIndex + 1,
                        AutoBuilderSteps.size,
                        stepType.name
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.fireteam_auto_hint),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (variants.isEmpty()) {
                    Text(
                        text = stringResource(R.string.fireteam_auto_none),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    variants.forEach { proposal ->
                        val isSelected = selectedForType.any { it == proposal }
                        val conflicts = !isSelected && selectedForType.any { selected ->
                            selected.memberUnitIds.any { it in proposal.memberUnitIds }
                        }
                        val limitReached = !isSelected && selectedForType.size >= maxAllowed - existingCount
                        val enabled = isSelected || (!conflicts && !limitReached)
                        val memberNames = proposal.memberUnitIds.mapNotNull { id ->
                            val unit = roster.units.firstOrNull { it.id == id } ?: return@mapNotNull null
                            val profile = catalog.unit(unit.member)
                            val name = profile?.optionName?.takeIf { it.isNotBlank() }
                                ?: profile?.unitName
                                ?: "#${unit.unitId}"
                            val short = shortAutoName(name)
                            if (id == proposal.leaderUnitId) "$short ★" else short
                        }.joinToString(", ")
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (enabled) 1f else 0.4f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = enabled) {
                                    selectedProposals = if (isSelected) {
                                        selectedProposals - proposal
                                    } else {
                                        selectedProposals + proposal
                                    }
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) {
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
                                    text = if (isSelected) "☑" else "☐",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.fireteam_group_label,
                                                proposal.groupIndex + 1
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                        Text(
                                            text = proposal.tableName,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = memberNames,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (stepIndex > 0) {
                        TextButton(onClick = { stepIndex-- }) {
                            Text(stringResource(R.string.fireteam_auto_back))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.fireteam_auto_selected, selectedProposals.size),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (stepIndex < AutoBuilderSteps.lastIndex) {
                        TextButton(onClick = { stepIndex++ }) {
                            Text(stringResource(R.string.fireteam_auto_next))
                        }
                    }
                    Button(
                        onClick = {
                            val ordered = selectedProposals.sortedBy { it.type.ordinal }
                            var created = 0
                            ordered.forEach { proposal ->
                                if (
                                    onCreate(
                                        proposal.type,
                                        proposal.tableName,
                                        proposal.groupIndex,
                                        proposal.leaderUnitId,
                                        proposal.memberUnitIds
                                    )
                                ) {
                                    created++
                                }
                            }
                            if (created > 0) onFinished()
                        },
                        enabled = selectedProposals.isNotEmpty()
                    ) {
                        Text(stringResource(R.string.fireteam_auto_save))
                    }
                }
            }
        }
    }
}

private fun shortAutoName(fullName: String): String {
    val base = fullName.substringBefore(',').trim().ifEmpty { fullName.trim() }
    val first = base.split(Regex("\\s+")).firstOrNull { it.isNotBlank() } ?: base
    return if (first.length > 14) first.take(13) + "…" else first
}
