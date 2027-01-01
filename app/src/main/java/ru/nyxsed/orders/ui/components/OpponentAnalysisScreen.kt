package ru.nyxsed.orders.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.ai.AnalysisParseError
import ru.nyxsed.orders.ai.AnalysisParseResult
import ru.nyxsed.orders.ai.AnalysisProblem
import ru.nyxsed.orders.ai.AnalysisRosterOption
import ru.nyxsed.orders.ai.AnalysisViolation
import ru.nyxsed.orders.ai.MatchAnalysis
import ru.nyxsed.orders.ai.MatchAnalysisParser
import ru.nyxsed.orders.ai.OpponentAnalysisInput
import ru.nyxsed.orders.ai.OpponentAnalysisPromptBuilder
import ru.nyxsed.orders.ai.PromptRoster
import ru.nyxsed.orders.model.ArmyImportPlan
import ru.nyxsed.orders.model.MissionCatalog
import ru.nyxsed.orders.ui.AppLocale

@Composable
fun OpponentAnalysisScreen(
    initialMissionId: String?,
    initialLockedChoiceId: String?,
    rosterOptions: List<AnalysisRosterOption>,
    initialSelectedRosterKeys: Set<String>,
    rosterTextFor: (String) -> String,
    opponentTextFor: (String) -> String,
    decodeOpponent: (String) -> ArmyImportPlan?,
    onSaveAdvice: (MatchAnalysis, List<String>, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = AppLocale.current(context)
    val opponentTextLabel = stringResource(R.string.ai_meta_opponent_text)
    val noOpponentLabel = stringResource(R.string.ai_meta_no_opponent)

    var selectedMissionId by rememberSaveable { mutableStateOf(initialMissionId) }
    var showMissionPicker by remember { mutableStateOf(false) }
    val selectedMission = remember(selectedMissionId) { MissionCatalog.byId(selectedMissionId) }
    val lockedChoiceId = if (selectedMissionId == initialMissionId) initialLockedChoiceId else null

    var selectedRosterKeys by remember { mutableStateOf(initialSelectedRosterKeys) }
    var opponentInput by rememberSaveable { mutableStateOf("") }
    var wishes by rememberSaveable { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var answerInput by rememberSaveable { mutableStateOf("") }
    var parseError by remember { mutableStateOf<AnalysisParseError?>(null) }
    var importedAnalysis by remember { mutableStateOf<MatchAnalysis?>(null) }

    val opponentPlan = remember(opponentInput) {
        if (opponentInput.isBlank()) null else decodeOpponent(opponentInput)
    }
    val canCopy = selectedMission != null && selectedRosterKeys.isNotEmpty()

    fun buildMeta(): String {
        val mission = selectedMission ?: return ""
        val opponentLabel = when {
            opponentPlan != null -> opponentPlan.armyName ?: opponentPlan.sectorialName
            opponentInput.isNotBlank() -> opponentTextLabel
            else -> noOpponentLabel
        }
        return "${mission.name} · $opponentLabel"
    }

    fun copyRequest() {
        val mission = selectedMission ?: return
        val chosen = rosterOptions.filter { it.key in selectedRosterKeys }
        if (chosen.isEmpty()) return
        val prompt = OpponentAnalysisPromptBuilder.build(
            OpponentAnalysisInput(
                language = language,
                mission = mission,
                lockedChoiceId = lockedChoiceId,
                myRosters = chosen.map { option ->
                    PromptRoster(option.key, option.name, rosterTextFor(option.key))
                },
                opponentText = if (opponentInput.isBlank()) "" else opponentTextFor(opponentInput),
                opponentIsDecodedRoster = opponentPlan != null,
                wishes = wishes
            )
        )
        copyToClipboard(context, "Orders AI request", prompt.manualText)
        copied = true
        parseError = null
    }

    fun importAnswer() {
        when (val result = MatchAnalysisParser.parse(answerInput)) {
            is AnalysisParseResult.Success -> {
                parseError = null
                importedAnalysis = result.value
                onSaveAdvice(result.value, selectedRosterKeys.toList(), buildMeta())
            }
            is AnalysisParseResult.Failure -> {
                parseError = result.error
                importedAnalysis = null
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
                .imePadding()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = SparklesIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.ai_analysis_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mission
                SectionTitle(stringResource(R.string.ai_section_mission))
                if (selectedMission == null) {
                    OutlinedButton(onClick = { showMissionPicker = true }) {
                        Text(stringResource(R.string.ai_pick_mission), fontSize = 12.sp)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showMissionPicker = true }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedMission.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = stringResource(R.string.ai_change),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val summary = selectedMission.summary(language)
                            if (summary.isNotBlank()) {
                                Text(
                                    text = summary,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // My rosters
                SectionTitle(
                    stringResource(R.string.ai_section_my_rosters) +
                        " (${selectedRosterKeys.size}/${rosterOptions.size})"
                )
                if (rosterOptions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.ai_no_rosters),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        rosterOptions.forEach { option ->
                            val checked = option.key in selectedRosterKeys
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (checked) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        selectedRosterKeys = if (checked) {
                                            selectedRosterKeys - option.key
                                        } else {
                                            selectedRosterKeys + option.key
                                        }
                                        copied = false
                                        importedAnalysis = null
                                        parseError = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { newValue ->
                                            selectedRosterKeys = if (newValue) {
                                                selectedRosterKeys + option.key
                                            } else {
                                                selectedRosterKeys - option.key
                                            }
                                            copied = false
                                            importedAnalysis = null
                                            parseError = null
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = option.name,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp
                                            )
                                            if (option.isCurrent) {
                                                Text(
                                                    text = stringResource(R.string.ai_roster_current),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        val meta = buildString {
                                            if (option.sectorialName.isNotBlank()) append(option.sectorialName)
                                            if (option.maxPoints > 0) {
                                                if (isNotEmpty()) append(" · ")
                                                append("${option.maxPoints} pts")
                                            }
                                        }
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (selectedRosterKeys.isEmpty() && rosterOptions.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.ai_need_roster),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Opponent: army code or free text
                SectionTitle(stringResource(R.string.ai_section_opponent))
                OutlinedTextField(
                    value = opponentInput,
                    onValueChange = {
                        opponentInput = it
                        copied = false
                        importedAnalysis = null
                        parseError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ai_opponent_input_label), fontSize = 11.sp) },
                    minLines = 2,
                    maxLines = 6,
                    textStyle = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.ai_opponent_hint),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (opponentInput.isNotBlank()) {
                    if (opponentPlan != null) {
                        val planName = opponentPlan.armyName ?: opponentPlan.sectorialName
                        Text(
                            text = stringResource(
                                R.string.ai_opponent_decoded,
                                planName,
                                opponentPlan.sectorialName,
                                opponentPlan.maxPoints,
                                opponentPlan.totalOrders
                            ),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.ai_opponent_free_text),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.ai_opponent_photo_hint),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                // Wishes
                SectionTitle(stringResource(R.string.ai_section_wishes))
                OutlinedTextField(
                    value = wishes,
                    onValueChange = {
                        wishes = it
                        copied = false
                        importedAnalysis = null
                        parseError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ai_wishes_label), fontSize = 11.sp) },
                    minLines = 2,
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodySmall
                )

                if (selectedMission == null) {
                    Text(
                        text = stringResource(R.string.ai_need_mission),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = { copyRequest() },
                    enabled = canCopy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = SparklesIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.ai_copy_request),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (copied) {
                    Text(
                        text = stringResource(R.string.ai_request_copied),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Answer import
                SectionTitle(stringResource(R.string.ai_section_answer))
                Text(
                    text = stringResource(R.string.ai_answer_hint),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = answerInput,
                    onValueChange = {
                        answerInput = it
                        parseError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ai_answer_label), fontSize = 11.sp) },
                    minLines = 4,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            readClipboardText(context)?.takeIf { it.isNotBlank() }?.let {
                                answerInput = it
                                parseError = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.ai_paste), fontSize = 11.sp)
                    }
                    Button(
                        onClick = { importAnswer() },
                        enabled = answerInput.isNotBlank() && canCopy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.ai_import_answer), fontSize = 11.sp)
                    }
                }
                parseError?.let { error ->
                    AnalysisErrorNotice(error)
                }
                importedAnalysis?.let { analysis ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    text = stringResource(R.string.ai_result_title),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            MatchAnalysisContent(analysis = analysis)
                            Text(
                                text = stringResource(R.string.ai_advice_saved),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showMissionPicker) {
        MissionCatalogPickerDialog(
            selectedMissionId = selectedMissionId,
            language = language,
            onSelect = { id ->
                selectedMissionId = id
                showMissionPicker = false
                copied = false
                importedAnalysis = null
                parseError = null
            },
            onDismiss = { showMissionPicker = false }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun AnalysisErrorNotice(error: AnalysisParseError) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            when (error) {
                AnalysisParseError.EmptyResponse -> Text(
                    text = stringResource(R.string.analysis_error_empty),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
                AnalysisParseError.NoJson -> Text(
                    text = stringResource(R.string.analysis_error_no_json),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
                is AnalysisParseError.InvalidJson -> Text(
                    text = stringResource(R.string.analysis_error_invalid_json, error.details),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.error
                )
                is AnalysisParseError.ContractViolation -> {
                    Text(
                        text = stringResource(R.string.analysis_error_contract),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    error.violations.take(12).forEach { violation ->
                        Text(
                            text = violationText(violation),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (error.violations.size > 12) {
                        Text(
                            text = "…",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun violationText(violation: AnalysisViolation): String {
    val problem = when (violation.problem) {
        AnalysisProblem.MISSING -> stringResource(R.string.analysis_problem_missing)
        AnalysisProblem.EMPTY -> stringResource(R.string.analysis_problem_empty)
        AnalysisProblem.WRONG_TYPE -> stringResource(R.string.analysis_problem_wrong_type)
        AnalysisProblem.TOO_SHORT -> stringResource(R.string.analysis_problem_too_short)
        AnalysisProblem.BAD_VALUE -> stringResource(R.string.analysis_problem_bad_value)
    }
    val path = violation.path.removePrefix("$.")
    return stringResource(R.string.analysis_violation_line, path.ifEmpty { "$" }, problem)
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun readClipboardText(context: Context): String? {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = manager.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}
