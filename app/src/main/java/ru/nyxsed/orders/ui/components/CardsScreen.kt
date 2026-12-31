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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyCatalog
import ru.nyxsed.orders.model.ArmyRoster
import ru.nyxsed.orders.model.ClassifiedCard
import ru.nyxsed.orders.model.ClassifiedDeck
import ru.nyxsed.orders.model.ClassifiedSessionState
import ru.nyxsed.orders.model.ItsMission
import ru.nyxsed.orders.model.MatchingRosterUnit
import ru.nyxsed.orders.model.MissionSelectionMode
import ru.nyxsed.orders.model.matchingUnitsForCard
import ru.nyxsed.orders.ui.AppLocale

private val MatchGreen = Color(0xFF2E7D32)
private val MatchGreenSoft = Color(0x2243A047)
private val NoMatchRed = Color(0xFFC62828)
private val NoMatchRedSoft = Color(0x1FD32F2F)
private val PrivateGold = Color(0xFFB8860B)
private val PrivateGoldSoft = Color(0x22D4A017)
private val OfferBlue = Color(0xFF1565C0)
private val OfferBlueSoft = Color(0x181E88E5)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsScreen(
    classifiedState: ClassifiedSessionState,
    roster: ArmyRoster?,
    catalog: ArmyCatalog?,
    onSelectMission: (String?) -> Unit,
    onOpenMissionTab: () -> Unit,
    onDrawPair: () -> Unit,
    onPickOffer: (String) -> Unit,
    onCancelOffer: () -> Unit,
    onDrawRandom: (Int) -> Unit,
    onToggleManualCard: (String) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onReplaceWithSecureHvt: (String) -> Unit,
    onClearSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = AppLocale.current(context)
    val selectedMission = ClassifiedDeck.missionById(classifiedState.selectedMissionId)
    val isMissionMode = selectedMission != null

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var onlyAchievable by rememberSaveable { mutableStateOf(false) }
    val expandedDeckIds = remember { mutableStateMapOf<String, Boolean>() }

    // Precompute matching roster models for all 20 cards + Secure HVT.
    val matchesByCardId = remember(roster, catalog) {
        (ClassifiedDeck.cards + ClassifiedDeck.secureHvt).associate { card ->
            card.id to matchingUnitsForCard(card, roster, catalog)
        }
    }

    val achievableDeckCount = remember(matchesByCardId, roster) {
        if (roster == null) 0
        else ClassifiedDeck.cards.count { card ->
            matchesByCardId[card.id].orEmpty().any { it.isActive }
        }
    }

    val selectedCards = remember(classifiedState.selectedCardIds) {
        classifiedState.selectedCardIds.mapNotNull { ClassifiedDeck.byId(it) }
    }
    val offerCards = remember(classifiedState.pendingOfferIds) {
        classifiedState.pendingOfferIds.mapNotNull { ClassifiedDeck.byId(it) }
    }

    val filteredDeck = remember(searchQuery, onlyAchievable, matchesByCardId, roster, language) {
        val query = searchQuery.trim().lowercase()
        ClassifiedDeck.cards.filter { card ->
            val matchesQuery = query.isEmpty() ||
                card.name.lowercase().contains(query) ||
                card.requirementLabel(language).lowercase().contains(query) ||
                card.text(language).lowercase().contains(query) ||
                card.number.toString() == query
            val matchesFilter = !onlyAchievable || roster == null ||
                matchesByCardId[card.id].orEmpty().any { it.isActive }
            matchesQuery && matchesFilter
        }
    }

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
                text = stringResource(R.string.cards_title),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (classifiedState.selectedCardIds.isNotEmpty() ||
                classifiedState.discardedCardIds.isNotEmpty() ||
                classifiedState.pendingOfferIds.isNotEmpty()
            ) {
                TextButton(onClick = onClearSession) {
                    Text(
                        text = stringResource(R.string.cards_clear),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Mode switcher: N5 Mission vs Manual
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeChip(
                text = stringResource(R.string.cards_mode_mission),
                selected = isMissionMode,
                onClick = {
                    if (!isMissionMode) {
                        onSelectMission(ClassifiedDeck.missions.first().id)
                    }
                },
                modifier = Modifier.weight(1f)
            )
            ModeChip(
                text = stringResource(R.string.cards_mode_manual),
                selected = !isMissionMode,
                onClick = {
                    if (isMissionMode) {
                        onSelectMission(null)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Controls card (Mission rules OR Manual controls)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedMission != null) {
                    // Mission selector button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onOpenMissionTab() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.cards_open_mission_tab),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = selectedMission.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        MissionCountBadge(mission = selectedMission)
                    }

                    Text(
                        text = selectedMission.summary(language),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (selectedMission.selectionMode != MissionSelectionMode.NO_CLASSIFIEDS) {
                        val targetCount = selectedMission.classifiedCount
                        val currentCount = selectedCards.size
                        val remaining = (targetCount - currentCount).coerceAtLeast(0)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.cards_progress, currentCount, targetCount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (classifiedState.discardedCardIds.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.cards_discarded_note,
                                        classifiedState.discardedCardIds.size
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        val isAkial = selectedMission.selectionMode == MissionSelectionMode.AKIAL_INTERFERENCE
                        val akialRound1Pending = isAkial && classifiedState.privateCardIds.isEmpty()

                        if (offerCards.isEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val drawLabel = when {
                                    akialRound1Pending -> stringResource(R.string.cards_draw_akial_r1)
                                    isAkial -> stringResource(R.string.cards_draw_akial_next)
                                    else -> stringResource(R.string.cards_draw_pair)
                                }
                                Button(
                                    onClick = onDrawPair,
                                    enabled = isAkial || remaining > 0
                                ) {
                                    Text(text = drawLabel, fontSize = 12.sp)
                                }

                                if (!isAkial && remaining > 0) {
                                    OutlinedButton(onClick = { onDrawRandom(remaining) }) {
                                        Text(
                                            text = stringResource(R.string.cards_draw_random_remaining, remaining),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Manual / Free mode controls
                    if (classifiedState.discardedCardIds.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.cards_discarded_note,
                                classifiedState.discardedCardIds.size
                            ),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (offerCards.isEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(onClick = onDrawPair) {
                                Text(text = stringResource(R.string.cards_draw_pair), fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { onDrawRandom(1) }) {
                                Text(text = stringResource(R.string.cards_draw_random_one), fontSize = 12.sp)
                            }
                            if (ClassifiedDeck.SECURE_HVT_ID !in classifiedState.selectedCardIds) {
                                OutlinedButton(
                                    onClick = { onToggleManualCard(ClassifiedDeck.SECURE_HVT_ID) }
                                ) {
                                    Text(text = stringResource(R.string.cards_add_secure_hvt), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                if (roster == null) {
                    Text(
                        text = stringResource(R.string.cards_no_roster_hint),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Pending 2-card offer panel
        if (offerCards.isNotEmpty()) {
            val isAkialR1 = selectedMission?.selectionMode == MissionSelectionMode.AKIAL_INTERFERENCE &&
                classifiedState.privateCardIds.isEmpty()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, OfferBlue, RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                color = OfferBlueSoft
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                if (isAkialR1) R.string.cards_offer_akial_r1_title
                                else R.string.cards_offer_title
                            ),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = OfferBlue,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onCancelOffer) {
                            Text(text = stringResource(R.string.cards_offer_cancel), fontSize = 11.sp)
                        }
                    }

                    offerCards.forEach { card ->
                        val matches = matchesByCardId[card.id].orEmpty()
                        OfferCardItem(
                            card = card,
                            language = language,
                            rosterLoaded = roster != null,
                            matches = matches,
                            keepButtonLabel = stringResource(
                                if (isAkialR1) R.string.cards_offer_keep_private
                                else R.string.cards_offer_keep
                            ),
                            onPick = { onPickOffer(card.id) }
                        )
                    }
                }
            }
        }

        // Active / selected cards section
        Text(
            text = stringResource(R.string.cards_my_cards_title, selectedCards.size),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        if (selectedCards.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Text(
                    text = stringResource(R.string.cards_my_cards_empty),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            val allowSecureHvtSwap = (selectedMission?.allowSecureHvt ?: true) &&
                ClassifiedDeck.SECURE_HVT_ID !in classifiedState.selectedCardIds
            val isAkial = selectedMission?.selectionMode == MissionSelectionMode.AKIAL_INTERFERENCE

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                selectedCards.forEach { card ->
                    val matches = matchesByCardId[card.id].orEmpty()
                    val isDone = card.id in classifiedState.completedCardIds
                    val isPrivate = card.id in classifiedState.privateCardIds
                    ActiveClassifiedCardItem(
                        card = card,
                        language = language,
                        rosterLoaded = roster != null,
                        matches = matches,
                        isDone = isDone,
                        akialTag = when {
                            !isAkial -> null
                            isPrivate -> stringResource(R.string.cards_badge_private)
                            else -> stringResource(R.string.cards_badge_common)
                        },
                        canReplaceWithSecureHvt = allowSecureHvtSwap && !card.isSecureHvt,
                        onToggleDone = { onToggleCompleted(card.id) },
                        onReplaceWithSecureHvt = { onReplaceWithSecureHvt(card.id) },
                        onRemove = { onToggleManualCard(card.id) }
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // Full 20-card Classified Deck browser
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.cards_deck_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (roster != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MatchGreenSoft
                ) {
                    Text(
                        text = stringResource(R.string.cards_deck_coverage, achievableDeckCount),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MatchGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text(stringResource(R.string.cards_search_label), fontSize = 12.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (roster != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChipButton(
                    text = stringResource(R.string.cards_filter_achievable),
                    selected = onlyAchievable,
                    onClick = { onlyAchievable = !onlyAchievable }
                )
            }
        }

        if (filteredDeck.isEmpty()) {
            Text(
                text = stringResource(R.string.cards_no_results),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredDeck.forEach { card ->
                    val matches = matchesByCardId[card.id].orEmpty()
                    val isSelected = card.id in classifiedState.selectedCardIds
                    val isExpanded = expandedDeckIds[card.id] == true
                    DeckCardRow(
                        card = card,
                        language = language,
                        rosterLoaded = roster != null,
                        matches = matches,
                        isSelected = isSelected,
                        isExpanded = isExpanded,
                        onToggleExpand = { expandedDeckIds[card.id] = !isExpanded },
                        onToggleSelect = { onToggleManualCard(card.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ModeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FilterChipButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MissionCountBadge(mission: ItsMission) {
    val label = when {
        mission.selectionMode == MissionSelectionMode.AKIAL_INTERFERENCE ->
            stringResource(R.string.cards_mission_akial_badge)
        mission.classifiedCount == 0 ->
            stringResource(R.string.cards_mission_no_cards)
        else ->
            stringResource(R.string.cards_mission_cards_count, mission.classifiedCount)
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun OfferCardItem(
    card: ClassifiedCard,
    language: String,
    rosterLoaded: Boolean,
    matches: List<MatchingRosterUnit>,
    keepButtonLabel: String,
    onPick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CardHeaderRow(
                card = card,
                rosterLoaded = rosterLoaded,
                matches = matches,
                isDone = false
            )
            ClassifiedCardBlocks(card = card, language = language)
            if (rosterLoaded) {
                MatchingUnitsBlock(card = card, matches = matches)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = onPick) {
                    Text(text = keepButtonLabel, fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveClassifiedCardItem(
    card: ClassifiedCard,
    language: String,
    rosterLoaded: Boolean,
    matches: List<MatchingRosterUnit>,
    isDone: Boolean,
    akialTag: String?,
    canReplaceWithSecureHvt: Boolean,
    onToggleDone: () -> Unit,
    onReplaceWithSecureHvt: () -> Unit,
    onRemove: () -> Unit
) {
    val borderColor = if (isDone) MatchGreen else MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = if (isDone) MatchGreenSoft else MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CardHeaderRow(
                card = card,
                rosterLoaded = rosterLoaded,
                matches = matches,
                isDone = isDone
            )

            if (akialTag != null) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = PrivateGoldSoft
                ) {
                    Text(
                        text = akialTag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrivateGold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            ClassifiedCardBlocks(card = card, language = language)

            if (rosterLoaded) {
                MatchingUnitsBlock(card = card, matches = matches)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SmallActionChip(
                    text = if (isDone) "✓ ${stringResource(R.string.cards_badge_done)}"
                    else stringResource(R.string.cards_action_done),
                    highlighted = isDone,
                    onClick = onToggleDone
                )
                if (canReplaceWithSecureHvt) {
                    SmallActionChip(
                        text = stringResource(R.string.cards_action_secure_hvt),
                        highlighted = false,
                        onClick = onReplaceWithSecureHvt
                    )
                }
                SmallActionChip(
                    text = stringResource(R.string.cards_action_remove),
                    highlighted = false,
                    onClick = onRemove
                )
            }
        }
    }
}

@Composable
private fun DeckCardRow(
    card: ClassifiedCard,
    language: String,
    rosterLoaded: Boolean,
    matches: List<MatchingRosterUnit>,
    isSelected: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleSelect: () -> Unit
) {
    val activeCount = matches.count { it.isActive }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "#${card.number}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                card.symbol?.let { sym ->
                    Text(text = sym.glyph, fontSize = 12.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = card.requirementLabel(language),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (rosterLoaded) {
                    MatchCountBadge(activeCount = activeCount)
                }
                SmallActionChip(
                    text = if (isSelected) "✓" else "+",
                    highlighted = isSelected,
                    onClick = onToggleSelect
                )
            }

            if (isExpanded) {
                HorizontalDivider()
                ClassifiedCardBlocks(card = card, language = language)
                if (rosterLoaded) {
                    MatchingUnitsBlock(card = card, matches = matches)
                }
            }
        }
    }
}

@Composable
private fun ClassifiedCardBlocks(
    card: ClassifiedCard,
    language: String
) {
    val blockBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Block 1: Who can perform it
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = blockBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "👤", fontSize = 16.sp)
                Text(
                    text = card.requirementLabel(language),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Block 2: Target | Condition
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = blockBg
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = "🎯", fontSize = 16.sp)
                Text(
                    text = card.target(language),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(dividerColor)
                )
                Text(
                    text = card.condition(language),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Block 3: Objective description
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = blockBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.cards_block_objective),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = card.text(language),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun CardHeaderRow(
    card: ClassifiedCard,
    rosterLoaded: Boolean,
    matches: List<MatchingRosterUnit>,
    isDone: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = card.name.uppercase(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    modifier = Modifier.weight(1f)
                )
                if (rosterLoaded) {
                    Spacer(modifier = Modifier.width(6.dp))
                    MatchCountBadge(activeCount = matches.count { it.isActive })
                }
            }
        }

        if (!card.isSecureHvt) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "INTELCOM - %02d".format(card.number),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                card.symbol?.let { sym ->
                    Text(text = sym.glyph, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun MatchCountBadge(activeCount: Int) {
    val bg = if (activeCount > 0) MatchGreenSoft else NoMatchRedSoft
    val fg = if (activeCount > 0) MatchGreen else NoMatchRed
    val label = if (activeCount > 0) "✓ $activeCount" else "✗ 0"
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchingUnitsBlock(
    card: ClassifiedCard,
    matches: List<MatchingRosterUnit>
) {
    val activeCount = matches.count { it.isActive }
    if (card.requirement.anyTrooper) {
        Text(
            text = stringResource(R.string.cards_matching_any_trooper, activeCount),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (activeCount > 0) MatchGreen else NoMatchRed
        )
        return
    }

    if (matches.isEmpty()) {
        Text(
            text = stringResource(R.string.cards_matching_none),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = NoMatchRed
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.cards_matching_units_title, activeCount),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (activeCount > 0) MatchGreen else NoMatchRed
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            matches.forEach { m ->
                val groupTag = stringResource(R.string.cards_unit_group_prefix, m.groupIndex + 1)
                val traits = m.matchedBy.joinToString(", ")
                val outLabel = if (!m.isActive) " (${stringResource(R.string.cards_unit_out_of_action)})" else ""
                val text = buildString {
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
                    color = if (m.isActive) MatchGreenSoft
                    else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = text,
                        fontSize = 10.sp,
                        color = if (m.isActive) MatchGreen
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

@Composable
private fun SmallActionChip(
    text: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
