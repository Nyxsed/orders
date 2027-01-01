package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.R
import ru.nyxsed.orders.ai.AnalysisBlock
import ru.nyxsed.orders.ai.AnalysisSource
import ru.nyxsed.orders.ai.MatchAnalysis
import ru.nyxsed.orders.ai.RosterChoice

@Composable
fun MatchAnalysisContent(
    analysis: MatchAnalysis,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (analysis.summary.isNotBlank()) {
            AnalysisSectionText(
                title = stringResource(R.string.analysis_block_summary),
                text = analysis.summary
            )
        }
        val choice = analysis.rosterChoice
        if (choice.hasContent()) {
            RosterChoiceSection(choice)
        }
        if (analysis.missionStrategy.isNotEmpty()) {
            BlockSection(
                title = stringResource(R.string.analysis_section_mission_strategy),
                blocks = analysis.missionStrategy
            )
        }
        if (analysis.opponentPlan.isNotEmpty()) {
            BlockSection(
                title = stringResource(R.string.analysis_section_opponent_plan),
                blocks = analysis.opponentPlan
            )
        }
        if (analysis.attention.isNotEmpty()) {
            BulletSection(
                title = stringResource(R.string.analysis_section_attention),
                items = analysis.attention
            )
        }
        if (analysis.assumptions.isNotEmpty()) {
            BulletSection(
                title = stringResource(R.string.analysis_section_assumptions),
                items = analysis.assumptions
            )
        }
        if (analysis.warnings.isNotEmpty()) {
            BulletSection(
                title = stringResource(R.string.analysis_section_warnings),
                items = analysis.warnings,
                isWarning = true
            )
        }
        if (analysis.sources.isNotEmpty()) {
            SourcesSection(analysis.sources)
        }
    }
}

private fun RosterChoice.hasContent(): Boolean =
    recommendedRoster.isNotBlank() || reason.isNotBlank() || candidates.isNotEmpty()

@Composable
private fun AnalysisHeading(text: String, isWarning: Boolean = false) {
    Text(
        text = text,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun AnalysisSectionText(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        AnalysisHeading(title)
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RosterChoiceSection(choice: RosterChoice) {
    val single = choice.candidates.size <= 1
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        AnalysisHeading(
            stringResource(
                if (single) R.string.analysis_section_roster_assessment
                else R.string.analysis_section_roster_choice
            )
        )
        if (choice.recommendedRoster.isNotBlank()) {
            Text(
                text = stringResource(
                    if (single) R.string.analysis_roster_selected else R.string.analysis_recommended_roster,
                    choice.recommendedRoster
                ),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        if (choice.reason.isNotBlank()) {
            Text(
                text = choice.reason,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        choice.candidates.forEach { candidate ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val showName = candidate.rosterName.isNotBlank() &&
                        (!single || candidate.rosterName != choice.recommendedRoster)
                    if (showName) {
                        Text(
                            text = candidate.rosterName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    if (candidate.verdict.isNotBlank()) {
                        Text(
                            text = candidate.verdict,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (candidate.pros.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.analysis_pros_label),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        candidate.pros.forEach { item ->
                            BulletLine(text = item, marker = "+", markerColor = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (candidate.cons.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.analysis_cons_label),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        candidate.cons.forEach { item ->
                            BulletLine(text = item, marker = "−", markerColor = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockSection(title: String, blocks: List<AnalysisBlock>) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        AnalysisHeading(title)
        blocks.forEach { block ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (block.title.isNotBlank()) {
                        Text(
                            text = block.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (block.text.isNotBlank()) {
                        Text(
                            text = block.text,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BulletSection(
    title: String,
    items: List<String>,
    isWarning: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        AnalysisHeading(title, isWarning = isWarning)
        items.forEach { item ->
            BulletLine(
                text = item,
                marker = "•",
                markerColor = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BulletLine(text: String, marker: String, markerColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = marker,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = markerColor
        )
        Text(
            text = text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SourcesSection(sources: List<AnalysisSource>) {
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AnalysisHeading(stringResource(R.string.analysis_section_sources))
        sources.forEach { source ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { runCatching { uriHandler.openUri(source.url) } }
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = source.title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = source.url,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
