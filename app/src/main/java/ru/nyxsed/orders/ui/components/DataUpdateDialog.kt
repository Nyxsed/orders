package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.nyxsed.orders.R
import ru.nyxsed.orders.ui.DataUpdateState

@Composable
fun DataUpdateDialog(
    state: DataUpdateState,
    onCheck: () -> Unit,
    onUpdate: () -> Unit,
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.data_update_title),
                    style = MaterialTheme.typography.titleMedium,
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
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.keyword_close))
                    }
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
}
