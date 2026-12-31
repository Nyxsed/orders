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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.MatchingRosterUnit
import ru.nyxsed.orders.model.MissionCatalog
import ru.nyxsed.orders.model.MissionChoiceOption
import ru.nyxsed.orders.model.MissionDefinition
import ru.nyxsed.orders.model.MissionGroup
import ru.nyxsed.orders.model.MissionSelectionMode
import ru.nyxsed.orders.model.MissionSessionState
import ru.nyxsed.orders.model.MissionUnitRole
import ru.nyxsed.orders.model.matchingUnitsForMissionRole
import ru.nyxsed.orders.ui.AppLocale

private val MissionMatchGreen = Color(0xFF2E7D32)
private val MissionMatchGreenSoft = Color(0x2243A047)
private val MissionWarnRed = Color(0xFFC62828)
private val MissionChoiceBlue = Color(0xFF1565C0)
private val MissionChoiceBlueSoft = Color(0x181E88E5)
private val MissionLockedGold = Color(0xFFB8860B)
private val MissionLockedGoldSoft = Color(0x22D4A017)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionScreen(
    missionState: MissionSessionState,
    roster: ArmyRoster?,
    catalog: ArmyCatalog?,
    onSelectMission: (String?) -> Unit,
    onRandomMission: (Boolean) -> Unit,
    onLockChoice: (String, String) -> Unit,
    onClearChoice: (String) -> Unit,
    onOpenCardsTab: () -> Unit,
    onPickRosterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = AppLocale.current(context)
    val selectedMission = MissionCatalog.byId(missionState.selectedMissionId)
    var showPickerDialog by remember { mutableStateOf(false) }
    var includeDirectActionInRandom by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.mission_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (selectedMission != null) {
                TextButton(onClick = { onSelectMission(null) }) {
                    Text(text = stringResource(R.string.mission_clear), fontSize = 12.sp)
                }
            }
        }

        // Top action bar: manual picker + random roll
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showPickerDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(
                                if (selectedMission == null) R.string.mission_pick_manual
                                else R.string.mission_change
                            ),
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = { onRandomMission(includeDirectActionInRandom) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "🎲 ${stringResource(R.string.mission_pick_random)}",
                            fontSize = 12.sp
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { includeDirectActionInRandom = !includeDirectActionInRandom },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeDirectActionInRandom,
                        onCheckedChange = { includeDirectActionInRandom = it }
                    )
                    Text(
                        text = stringResource(R.string.mission_include_direct_action),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (selectedMission == null) {
            // Empty state + inline list of all ITS 17 scenarios for fast 1-tap selection
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mission_empty_title),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.mission_empty_hint),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            MissionInlineList(
                title = stringResource(R.string.mission_group_its, MissionCatalog.itsScenarios.size),
                missions = MissionCatalog.itsScenarios,
                language = language,
                onSelect = { onSelectMission(it) }
            )
            MissionInlineList(
                title = stringResource(
                    R.string.mission_group_direct_action,
                    MissionCatalog.directActionScenarios.size
                ),
                missions = MissionCatalog.directActionScenarios,
                language = language,
                onSelect = { onSelectMission(it) }
            )
        } else {
            MissionDetailsContent(
                mission = selectedMission,
                lockedChoiceId = missionState.lockedChoiceFor(selectedMission.id),
                language = language,
                roster = roster,
                catalog = catalog,
                onLockChoice = { choiceId -> onLockChoice(selectedMission.id, choiceId) },
                onClearChoice = { onClearChoice(selectedMission.id) },
                onOpenCardsTab = onOpenCardsTab,
                onPickRosterClick = onPickRosterClick
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showPickerDialog) {
        MissionCatalogPickerDialog(
            selectedMissionId = missionState.selectedMissionId,
            language = language,
            onSelect = { id ->
                showPickerDialog = false
                onSelectMission(id)
            },
            onDismiss = { showPickerDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissionDetailsContent(
    mission: MissionDefinition,
    lockedChoiceId: String?,
    language: String,
    roster: ArmyRoster?,
    catalog: ArmyCatalog?,
    onLockChoice: (String) -> Unit,
    onClearChoice: () -> Unit,
    onOpenCardsTab: () -> Unit,
    onPickRosterClick: () -> Unit
) {
    val lockedChoice = mission.choices.firstOrNull { it.id == lockedChoiceId }

    // Effective unit roles = mission base roles + locked choice extra roles (or all choice roles if not yet locked)
    val effectiveRoles = remember(mission, lockedChoice) {
        val choiceRoles = if (lockedChoice != null) {
            lockedChoice.extraRoles
        } else {
            mission.choices.flatMap { it.extraRoles }
        }
        (mission.roles + choiceRoles).distinct()
    }

    // Mission header summary card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = mission.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InfoBadge(
                    text = stringResource(
                        if (mission.group == MissionGroup.ITS_SCENARIO) R.string.mission_badge_its
                        else R.string.mission_badge_direct_action
                    )
                )
                InfoBadge(text = classifiedBadgeText(mission))
                InfoBadge(text = "HVT: ${mission.hvts(language)}")
            }
            Text(
                text = mission.summary(language),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(onClick = onPickRosterClick) {
                    Text(
                        text = stringResource(R.string.mission_pick_roster),
                        fontSize = 12.sp
                    )
                }
                if (mission.classifiedSelectionMode != MissionSelectionMode.NO_CLASSIFIEDS) {
                    OutlinedButton(onClick = onOpenCardsTab) {
                        Text(
                            text = stringResource(R.string.mission_open_cards, mission.classifiedCount),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    // Scenario Choice section (e.g. Double Bind: Encryption / Sabotage / Secure Vector; Critical Intervention: Attacker / Defender)
    if (mission.choices.isNotEmpty()) {
        MissionChoiceBlock(
            mission = mission,
            lockedChoice = lockedChoice,
            language = language,
            onLockChoice = onLockChoice,
            onClearChoice = onClearChoice
        )
    }

    // Scoring / Objectives section
    SectionCard(title = stringResource(R.string.mission_section_scoring)) {
        val combinedObjectives = buildList {
            if (lockedChoice != null) {
                addAll(lockedChoice.objectives(language))
            }
            addAll(mission.objectives(language))
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (mission.choices.isNotEmpty() && lockedChoice == null) {
                mission.choices.forEach { opt ->
                    Text(
                        text = opt.title(language),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MissionChoiceBlue
                    )
                    opt.objectives(language).forEach { line ->
                        BulletLine(text = line)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }
                if (mission.objectives(language).isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            combinedObjectives.forEach { line ->
                BulletLine(text = line)
            }
        }
    }

    // Eligible models from current roster
    if (effectiveRoles.isNotEmpty()) {
        SectionCard(title = stringResource(R.string.mission_section_roster)) {
            if (roster == null) {
                Text(
                    text = stringResource(R.string.cards_no_roster_hint),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    effectiveRoles.forEach { role ->
                        val matches = remember(role, roster, catalog) {
                            matchingUnitsForMissionRole(role, roster, catalog)
                        }
                        MissionRoleMatchesBlock(
                            role = role,
                            matches = matches,
                            language = language
                        )
                    }
                }
            }
        }
    }

    // Deployment
    SectionCard(title = stringResource(R.string.mission_section_deployment)) {
        MissionDeploymentMap(
            spec = mission.mapSpec,
            language = language,
            rosterMaxPoints = roster?.maxPoints
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = mission.deployment(language),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    // Special rules
    if (mission.specialRules(language).isNotEmpty()) {
        SectionCard(title = stringResource(R.string.mission_section_rules)) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                mission.specialRules(language).forEach { rule ->
                    BulletLine(text = rule)
                }
            }
        }
    }

    // Scenario unique skills (with per-skill eligible roster models)
    if (mission.uniqueSkills.isNotEmpty()) {
        SectionCard(title = stringResource(R.string.mission_section_skills)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mission.uniqueSkills.forEach { skill ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = skill.name.uppercase(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                InfoBadge(text = skill.skillType)
                            }
                            Text(
                                text = "${stringResource(R.string.mission_skill_req)} ${skill.requirements(language)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${stringResource(R.string.mission_skill_eff)} ${skill.effects(language)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val role = skill.requiredRole
                            if (role != null && roster != null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                val skillMatches = remember(role, roster, catalog) {
                                    matchingUnitsForMissionRole(role, roster, catalog)
                                }
                                MissionRoleMatchesBlock(
                                    role = role,
                                    matches = skillMatches,
                                    language = language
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
private fun MissionChoiceBlock(
    mission: MissionDefinition,
    lockedChoice: MissionChoiceOption?,
    language: String,
    onLockChoice: (String) -> Unit,
    onClearChoice: () -> Unit
) {
    if (lockedChoice != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, MissionLockedGold, RoundedCornerShape(10.dp)),
            shape = RoundedCornerShape(10.dp),
            color = MissionLockedGoldSoft
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "✓ ${stringResource(R.string.mission_choice_locked, lockedChoice.title(language))}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MissionLockedGold,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onClearChoice) {
                        Text(
                            text = stringResource(R.string.mission_choice_change),
                            fontSize = 11.sp
                        )
                    }
                }
                Text(
                    text = lockedChoice.subtitle(language),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        return
    }

    var draftChoiceId by remember(mission.id) { mutableStateOf(mission.choices.first().id) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, MissionChoiceBlue, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = MissionChoiceBlueSoft
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = mission.choicePrompt(language) ?: stringResource(R.string.mission_section_choice),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MissionChoiceBlue
            )
            Text(
                text = stringResource(R.string.mission_choice_hint),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            mission.choices.forEach { option ->
                val isSelected = option.id == draftChoiceId
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MissionChoiceBlue
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { draftChoiceId = option.id },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = (if (isSelected) "● " else "○ ") + option.title(language),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MissionChoiceBlue
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = option.subtitle(language),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        option.objectives(language).forEach { obj ->
                            BulletLine(text = obj, fontSize = 11)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = { onLockChoice(draftChoiceId) }) {
                    Text(
                        text = stringResource(R.string.mission_choice_lock),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissionRoleMatchesBlock(
    role: MissionUnitRole,
    matches: List<MatchingRosterUnit>,
    language: String
) {
    val activeCount = matches.count { it.isActive }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = role.label(language),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.mission_roster_active_count, activeCount),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (activeCount > 0) MissionMatchGreen else MissionWarnRed
            )
        }

        if (matches.isEmpty()) {
            Text(
                text = stringResource(R.string.mission_roster_none_for_role),
                fontSize = 11.sp,
                color = MissionWarnRed
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                matches.forEach { m ->
                    val groupTag = stringResource(R.string.cards_unit_group_prefix, m.groupIndex + 1)
                    val traits = m.matchedBy.joinToString(", ")
                    val outLabel = if (!m.isActive) " (${stringResource(R.string.cards_unit_out_of_action)})" else ""
                    val label = buildString {
                        append(groupTag)
                        append(" · ")
                        append(m.displayName)
                        if (traits.isNotEmpty()) {
                            append(" [")
                            append(traits)
                            append("]")
                        }
                        append(outLabel)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (m.isActive) MissionMatchGreenSoft
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = label,
                            fontSize = 10.sp,
                            color = if (m.isActive) MissionMatchGreen
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = if (m.isActive) TextDecoration.None
                            else TextDecoration.LineThrough,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionInlineList(
    title: String,
    missions: List<MissionDefinition>,
    language: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        missions.forEach { mission ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .clickable { onSelect(mission.id) },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = mission.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        InfoBadge(text = classifiedBadgeText(mission))
                    }
                    Text(
                        text = mission.summary(language),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun BulletLine(text: String, fontSize: Int = 12) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "•",
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            fontSize = fontSize.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InfoBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun classifiedBadgeText(mission: MissionDefinition): String = when {
    mission.classifiedSelectionMode == MissionSelectionMode.AKIAL_INTERFERENCE ->
        stringResource(R.string.mission_classifieds_akial)
    mission.classifiedCount == 0 ->
        stringResource(R.string.mission_classifieds_none)
    else ->
        stringResource(R.string.mission_classifieds_badge, mission.classifiedCount)
}

@Composable
private fun MissionCatalogPickerDialog(
    selectedMissionId: String?,
    language: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredIts = remember(query, language) {
        val q = query.trim().lowercase()
        MissionCatalog.itsScenarios.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.summary(language).lowercase().contains(q)
        }
    }
    val filteredDirect = remember(query, language) {
        val q = query.trim().lowercase()
        MissionCatalog.directActionScenarios.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.summary(language).lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.cards_mission_picker_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.mission_search_label), fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filteredIts.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.mission_group_its, filteredIts.size),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    filteredIts.forEach { mission ->
                        PickerMissionRow(
                            mission = mission,
                            isSelected = mission.id == selectedMissionId,
                            language = language,
                            onSelect = { onSelect(mission.id) }
                        )
                    }
                }
                if (filteredDirect.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.mission_group_direct_action, filteredDirect.size),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    filteredDirect.forEach { mission ->
                        PickerMissionRow(
                            mission = mission,
                            isSelected = mission.id == selectedMissionId,
                            language = language,
                            onSelect = { onSelect(mission.id) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.help_close))
            }
        }
    )
}

@Composable
private fun PickerMissionRow(
    mission: MissionDefinition,
    isSelected: Boolean,
    language: String,
    onSelect: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = mission.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                InfoBadge(text = classifiedBadgeText(mission))
            }
            Text(
                text = mission.summary(language),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
