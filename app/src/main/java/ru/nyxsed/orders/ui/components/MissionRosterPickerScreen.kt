package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.MissionDefinition
import ru.nyxsed.orders.model.MissionRosterEvaluation
import ru.nyxsed.orders.model.MissionUnitRole
import ru.nyxsed.orders.model.SavedArmy
import ru.nyxsed.orders.model.rankSavedArmiesForMission
import ru.nyxsed.orders.ui.AppLocale

private val RankBestGold = Color(0xFFB8860B)
private val RankBestGoldSoft = Color(0x22D4A017)
private val RoleGoodGreen = Color(0xFF2E7D32)
private val RoleGoodGreenSoft = Color(0x2243A047)
private val RoleZeroRed = Color(0xFFC62828)
private val RoleZeroRedSoft = Color(0x1FD32F2F)

private fun shortRoleLabel(role: MissionUnitRole, language: String): String = when (role) {
    MissionUnitRole.SPECIALIST_TROOPS -> if (language == "ru") "Специалисты" else "Specialists"
    MissionUnitRole.DOCTOR_PARAMEDIC -> "Doctor / Paramedic"
    MissionUnitRole.OUTBREAK_SPECIALIST -> if (language == "ru") "Doc / Para / SpecOp" else "Doc / Para / SpecOp"
    MissionUnitRole.HACKER -> if (language == "ru") "Хакеры" else "Hackers"
    MissionUnitRole.ENGINEER_HACKER_DEACTIVATOR -> "Eng / Hack / Deact"
    MissionUnitRole.ENGINEER_OR_DCHARGES -> "Eng / D-Ch / AM CC"
    MissionUnitRole.BOOTY -> "Booty"
    MissionUnitRole.LIEUTENANT -> "LT"
    MissionUnitRole.KEY_OPS_ELIGIBLE -> "Key Ops"
    MissionUnitRole.BAGGAGE -> "Baggage"
    MissionUnitRole.FORWARD_OBSERVER -> "FO"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionRosterPickerScreen(
    mission: MissionDefinition,
    lockedChoiceId: String?,
    armies: List<SavedArmy>,
    currentRosterCode: String,
    catalog: ArmyCatalog?,
    rosterLookup: (SavedArmy) -> ArmyRoster?,
    onSelect: (SavedArmy) -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = AppLocale.current(context)
    var query by rememberSaveable { mutableStateOf("") }

    val lockedChoice = mission.choices.firstOrNull { it.id == lockedChoiceId }

    val ranked = remember(armies, mission.id, lockedChoiceId, catalog) {
        rankSavedArmiesForMission(
            savedArmies = armies,
            mission = mission,
            lockedChoiceId = lockedChoiceId,
            catalog = catalog,
            rosterLookup = rosterLookup
        )
    }

    val filtered = remember(ranked, query) {
        val q = query.trim()
        if (q.isEmpty()) ranked
        else ranked.filter { eval ->
            val a = eval.savedArmy
            a.name.contains(q, ignoreCase = true) ||
                a.sectorialName.contains(q, ignoreCase = true) ||
                a.unitNames.any { it.contains(q, ignoreCase = true) }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "← ${stringResource(R.string.saved_lists_back)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.mission_roster_picker_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (lockedChoice != null) {
                        "${mission.name} · ${lockedChoice.title(language)}"
                    } else {
                        mission.name
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onImportClick) {
                    Text(
                        text = stringResource(R.string.import_army),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.saved_lists_search_label)) },
                textStyle = MaterialTheme.typography.bodySmall
            )

            Text(
                text = stringResource(R.string.mission_roster_picker_hint),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            when {
                armies.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.saved_lists_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                filtered.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.saved_lists_no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filtered.forEachIndexed { index, eval ->
                            val rank = ranked.indexOf(eval) + 1
                            val isBest = rank == 1 && eval.fitScore > 0
                            val isCurrent = currentRosterCode.isNotBlank() &&
                                eval.savedArmy.code.trim() == currentRosterCode.trim()
                            RankedRosterCard(
                                rank = rank,
                                evaluation = eval,
                                isBest = isBest,
                                isCurrent = isCurrent,
                                language = language,
                                onClick = { onSelect(eval.savedArmy) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankedRosterCard(
    rank: Int,
    evaluation: MissionRosterEvaluation,
    isBest: Boolean,
    isCurrent: Boolean,
    language: String,
    onClick: () -> Unit
) {
    val army = evaluation.savedArmy
    val borderColor = when {
        isBest -> RankBestGold
        isCurrent -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(if (isBest || isCurrent) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isBest) RankBestGoldSoft else MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isBest) RankBestGold else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "#$rank",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isBest) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                SectorialIcon(sectorialId = army.sectorialId, size = 24.dp)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = army.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${army.sectorialName} · ${army.maxPoints} ${stringResource(R.string.roster_points_short)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isBest) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = RankBestGoldSoft
                    ) {
                        Text(
                            text = "★ ${stringResource(R.string.mission_roster_best)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = RankBestGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (isCurrent) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.mission_roster_current),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Suitability chips: role counts + classified coverage
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                evaluation.roleCounts.forEach { (role, count) ->
                    val ok = count > 0
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (ok) RoleGoodGreenSoft else RoleZeroRedSoft
                    ) {
                        Text(
                            text = "${shortRoleLabel(role, language)}: $count",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ok) RoleGoodGreen else RoleZeroRed,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                if (evaluation.usesClassifieds) {
                    val ok = evaluation.classifiedCoverage > 0
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (ok) MaterialTheme.colorScheme.secondaryContainer else RoleZeroRedSoft
                    ) {
                        Text(
                            text = "Classified: ${evaluation.classifiedCoverage}/20",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ok) MaterialTheme.colorScheme.onSecondaryContainer else RoleZeroRed,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
