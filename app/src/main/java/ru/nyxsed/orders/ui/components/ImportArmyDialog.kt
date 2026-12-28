package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.nyxsed.orders.R
import ru.nyxsed.orders.model.ArmyImportPlan

@Composable
fun ImportArmyDialog(
    onDecode: (String) -> ArmyImportPlan?,
    onApply: (ArmyImportPlan) -> Unit,
    onDismiss: () -> Unit
) {
    var code by rememberSaveable { mutableStateOf("") }
    var plan by remember { mutableStateOf<ArmyImportPlan?>(null) }
    var hasError by remember { mutableStateOf(false) }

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
                    text = stringResource(R.string.import_army),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.import_hint),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        plan = null
                        hasError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.import_code_label)) },
                    minLines = 3,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall
                )

                if (hasError) {
                    Text(
                        text = stringResource(R.string.import_error),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }

                plan?.let { ImportPlanPreview(it) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.import_cancel))
                    }
                    val currentPlan = plan
                    if (currentPlan == null) {
                        Button(
                            onClick = {
                                val decoded = onDecode(code)
                                if (decoded == null) {
                                    hasError = true
                                } else {
                                    hasError = false
                                    plan = decoded
                                }
                            },
                            enabled = code.isNotBlank()
                        ) {
                            Text(stringResource(R.string.import_decode))
                        }
                    } else {
                        Button(onClick = { onApply(currentPlan) }) {
                            Text(stringResource(R.string.import_apply))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportPlanPreview(plan: ArmyImportPlan) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = plan.armyName ?: plan.sectorialName,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Text(
            text = stringResource(
                R.string.import_army_meta,
                plan.sectorialName,
                plan.maxPoints,
                plan.totalOrders
            ),
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        plan.groups.forEachIndexed { index, group ->
            Text(
                text = stringResource(
                    R.string.import_group_title,
                    index + 1,
                    group.orderTypes.size
                ),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
            Text(
                text = stringResource(
                    R.string.import_group_breakdown,
                    group.counts.regular,
                    group.counts.irregular,
                    group.counts.impetuous,
                    group.counts.tactical,
                    group.counts.lieutenant
                ),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (plan.unknownMembers > 0) {
            Text(
                text = stringResource(R.string.import_unknown_warning, plan.unknownMembers),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
