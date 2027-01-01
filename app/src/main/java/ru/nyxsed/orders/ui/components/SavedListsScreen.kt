package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.SavedArmy

enum class SavedListSort {
    DATE,
    NAME,
    POINTS,
    SECTORIAL
}

@Composable
fun SavedListsScreen(
    armies: List<SavedArmy>,
    onSelect: (SavedArmy) -> Unit,
    onDelete: (Long) -> Unit,
    onImportClick: () -> Unit,
    onOpponentAnalysisClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var sortOrdinal by rememberSaveable { mutableIntStateOf(0) }
    var sortAscending by rememberSaveable { mutableStateOf(false) }
    val sort = SavedListSort.entries.getOrElse(sortOrdinal) { SavedListSort.DATE }

    val filtered = remember(armies, query, sort, sortAscending) {
        val q = query.trim()
        val matched = if (q.isEmpty()) {
            armies
        } else {
            armies.filter { army ->
                army.name.contains(q, ignoreCase = true) ||
                    army.sectorialName.contains(q, ignoreCase = true) ||
                    army.unitNames.any { it.contains(q, ignoreCase = true) }
            }
        }
        when (sort) {
            SavedListSort.DATE -> if (sortAscending) {
                matched.sortedBy { it.savedAt }
            } else {
                matched.sortedByDescending { it.savedAt }
            }
            SavedListSort.NAME -> matched.sortedBy { it.name.lowercase() }
            SavedListSort.POINTS -> matched.sortedByDescending { it.maxPoints }
            SavedListSort.SECTORIAL -> matched.sortedBy {
                it.sectorialName.ifBlank { it.name }.lowercase()
            }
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
                Text(
                    text = stringResource(R.string.saved_lists_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                TextButton(
                    onClick = onOpponentAnalysisClick,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 4.dp)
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SavedListSort.entries.forEach { option ->
                    val arrow = if (option == SavedListSort.DATE) {
                        if (sortAscending) " ↑" else " ↓"
                    } else {
                        ""
                    }
                    val label = when (option) {
                        SavedListSort.DATE -> stringResource(R.string.saved_sort_date) + arrow
                        SavedListSort.NAME -> stringResource(R.string.saved_sort_name)
                        SavedListSort.POINTS -> stringResource(R.string.saved_sort_points)
                        SavedListSort.SECTORIAL -> stringResource(R.string.saved_sort_sectorial)
                    }
                    SortChip(
                        text = label,
                        selected = option == sort,
                        onClick = {
                            if (option == SavedListSort.DATE && sort == SavedListSort.DATE) {
                                sortAscending = !sortAscending
                            } else {
                                sortOrdinal = option.ordinal
                                if (option == SavedListSort.DATE) sortAscending = false
                            }
                        }
                    )
                }
            }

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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filtered.forEach { army ->
                            SavedArmyCard(
                                army = army,
                                onSelect = { onSelect(army) },
                                onDelete = { onDelete(army.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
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
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SavedArmyCard(
    army: SavedArmy,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectorialIcon(sectorialId = army.sectorialId.takeIf { it != 0 }, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = army.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                val meta = buildString {
                    if (army.sectorialName.isNotBlank()) append(army.sectorialName)
                    if (army.maxPoints > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${army.maxPoints} pts")
                    }
                }
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (army.unitNames.isNotEmpty()) {
                    Text(
                        text = army.unitNames.take(3).joinToString(", ") +
                            if (army.unitNames.size > 3) "…" else "",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            TextButton(onClick = onDelete) {
                Text(
                    text = stringResource(R.string.saved_lists_delete),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
