package ru.nyxsed.orders.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.GroupLayout
import ru.nyxsed.orders.ui.DataUpdateState
import ru.nyxsed.orders.ui.ThemeMode

@Composable
fun OptionsScreen(
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    currentLayout: GroupLayout,
    onSelectLayout: (GroupLayout) -> Unit,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    dataUpdateState: DataUpdateState,
    onCheckDataUpdates: () -> Unit,
    onUpdateArmyData: () -> Unit,
    savedAdviceCount: Int,
    onClearAllAdvice: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearAdviceConfirm by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Text(
                        text = "← ${stringResource(R.string.saved_lists_back)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = stringResource(R.string.options_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Language
                OptionSection(title = stringResource(R.string.options_language)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OptionChip(
                            text = stringResource(R.string.language_russian),
                            selected = currentLanguage == "ru",
                            onClick = { onSelectLanguage("ru") }
                        )
                        OptionChip(
                            text = stringResource(R.string.language_english),
                            selected = currentLanguage == "en",
                            onClick = { onSelectLanguage("en") }
                        )
                    }
                }

                // Theme
                OptionSection(title = stringResource(R.string.options_theme)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OptionChip(
                            text = stringResource(R.string.options_theme_system),
                            selected = themeMode == ThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(ThemeMode.SYSTEM) }
                        )
                        OptionChip(
                            text = stringResource(R.string.options_theme_light),
                            selected = themeMode == ThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(ThemeMode.LIGHT) }
                        )
                        OptionChip(
                            text = stringResource(R.string.options_theme_dark),
                            selected = themeMode == ThemeMode.DARK,
                            onClick = { onSelectThemeMode(ThemeMode.DARK) }
                        )
                    }
                }

                // Group layout
                OptionSection(title = stringResource(R.string.options_layout)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OptionChip(
                            text = stringResource(R.string.options_layout_vertical),
                            iconRes = R.drawable.ic_layout_vertical,
                            selected = currentLayout == GroupLayout.VERTICAL,
                            onClick = { onSelectLayout(GroupLayout.VERTICAL) }
                        )
                        OptionChip(
                            text = stringResource(R.string.options_layout_horizontal),
                            iconRes = R.drawable.ic_layout_horizontal,
                            selected = currentLayout == GroupLayout.HORIZONTAL,
                            onClick = { onSelectLayout(GroupLayout.HORIZONTAL) }
                        )
                    }
                }

                // Keep screen on
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleKeepScreenOn(!keepScreenOn) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.options_keep_screen_on),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.options_keep_screen_on_desc),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onToggleKeepScreenOn
                        )
                    }
                }

                // Unit data inline card
                UnitDataCard(
                    state = dataUpdateState,
                    onCheck = onCheckDataUpdates,
                    onUpdate = onUpdateArmyData
                )

                // Saved AI advice card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.options_ai_advice_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (savedAdviceCount > 0) {
                                    stringResource(R.string.options_ai_advice_count, savedAdviceCount)
                                } else {
                                    stringResource(R.string.options_ai_advice_empty)
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showClearAdviceConfirm = true },
                            enabled = savedAdviceCount > 0
                        ) {
                            Text(
                                text = stringResource(R.string.options_ai_advice_clear),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                CoffeeButton()
            }
        }
    }

    if (showClearAdviceConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAdviceConfirm = false },
            title = { Text(stringResource(R.string.options_ai_advice_clear_confirm_title)) },
            text = { Text(stringResource(R.string.options_ai_advice_clear_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAdviceConfirm = false
                        onClearAllAdvice()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.options_ai_advice_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAdviceConfirm = false }) {
                    Text(stringResource(R.string.import_cancel))
                }
            }
        )
    }
}

@Composable
private fun OptionSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun UnitDataCard(
    state: DataUpdateState,
    onCheck: () -> Unit,
    onUpdate: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.data_update_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(
                    R.string.data_update_current,
                    state.currentVersion.ifBlank { "—" }
                ),
                fontSize = 12.sp
            )
            state.latestVersion?.let { latest ->
                Text(
                    text = stringResource(R.string.data_update_latest, latest),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when {
                state.isChecking -> Text(
                    text = stringResource(R.string.data_update_checking),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                state.isUpdating -> Text(
                    text = if (state.progressTotal > 0) {
                        stringResource(
                            R.string.data_update_progress,
                            state.progressLoaded,
                            state.progressTotal
                        )
                    } else {
                        stringResource(R.string.data_update_updating)
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                state.error -> Text(
                    text = stringResource(R.string.data_update_error),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.error
                )
                state.updateAvailable -> Text(
                    text = stringResource(R.string.data_update_available),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                state.latestVersion != null -> Text(
                    text = stringResource(R.string.data_update_actual),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = stringResource(R.string.data_update_note),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (state.updateAvailable) {
                    Button(
                        onClick = onUpdate,
                        enabled = !state.isUpdating && !state.isChecking
                    ) {
                        Text(stringResource(R.string.data_update_install))
                    }
                } else {
                    OutlinedButton(
                        onClick = onCheck,
                        enabled = !state.isChecking && !state.isUpdating
                    ) {
                        Text(stringResource(R.string.data_update_check))
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    @DrawableRes iconRes: Int? = null
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = contentColor
            )
        }
    }
}
