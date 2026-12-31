package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.model.DeploymentLayoutType
import ru.nyxsed.orders.model.MapMarkerType
import ru.nyxsed.orders.model.MissionMapSpec

private val DzPlayerAFill = Color(0x381E88E5)
private val DzPlayerAStroke = Color(0xFF1E88E5)
private val DzPlayerBFill = Color(0x38E53935)
private val DzPlayerBStroke = Color(0xFFE53935)
private val ExclusionFill = Color(0x28FF9800)
private val ExclusionStroke = Color(0xFFE65100)
private val CenterBoxFill = Color(0x33455A64)
private val CenterBoxStroke = Color(0xFF455A64)
private val SectorFill = Color(0x186A1B9A)
private val SectorStroke = Color(0xFF8E24AA)
private val GridLineColor = Color(0x2278909C)
private val CenterLineColor = Color(0x8878909C)

private fun markerColor(type: MapMarkerType): Color = when (type) {
    MapMarkerType.ANTENNA -> Color(0xFF00897B)
    MapMarkerType.CONSOLE -> Color(0xFF1E88E5)
    MapMarkerType.BEACON -> Color(0xFFF57C00)
    MapMarkerType.PROTOTYPE -> Color(0xFF8E24AA)
    MapMarkerType.PANOPLY -> Color(0xFF6D4C41)
    MapMarkerType.TECH_COFFIN -> Color(0xFF546E7A)
    MapMarkerType.CIVILIAN -> Color(0xFF43A047)
    MapMarkerType.ALPHA_INFECTED -> Color(0xFFD32F2F)
    MapMarkerType.TURRET -> Color(0xFFC62828)
    MapMarkerType.ZONE -> Color(0xFF7B1FA2)
}

/**
 * Compact 48×48" tactical deployment diagram drawn offline with Compose Canvas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionDeploymentMap(
    spec: MissionMapSpec,
    language: String,
    modifier: Modifier = Modifier
) {
    val surfaceBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val labelTextColor = MaterialTheme.colorScheme.onSurface
    val dzLabelA = if (language == "ru") "DZ A" else "DZ A"
    val dzLabelB = if (language == "ru") "DZ B" else "DZ B"
    val ezLabel = if (language == "ru") "Зона искл. 4\"" else "4\" Excl. Zone"
    val deadZoneLabel = if (language == "ru") "Dead Zone" else "Dead Zone"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .align(Alignment.CenterHorizontally)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(surfaceBg)
                .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val scaleX = w / 48f
                val scaleY = h / 48f
                val dashed = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                // Subtle 12" grid
                for (inch in listOf(12f, 24f, 36f)) {
                    drawLine(GridLineColor, Offset(inch * scaleX, 0f), Offset(inch * scaleX, h), strokeWidth = 1f)
                    drawLine(GridLineColor, Offset(0f, inch * scaleY), Offset(w, inch * scaleY), strokeWidth = 1f)
                }

                // Deployment Zones
                when (spec.layout) {
                    DeploymentLayoutType.EDGES -> {
                        val d = spec.dzDepthInches.toFloat()
                        // Top = Player B, Bottom = Player A
                        drawRect(DzPlayerBFill, Offset(0f, 0f), Size(w, d * scaleY))
                        drawLine(DzPlayerBStroke, Offset(0f, d * scaleY), Offset(w, d * scaleY), strokeWidth = 2.5f)

                        drawRect(DzPlayerAFill, Offset(0f, (48f - d) * scaleY), Size(w, d * scaleY))
                        drawLine(DzPlayerAStroke, Offset(0f, (48f - d) * scaleY), Offset(w, (48f - d) * scaleY), strokeWidth = 2.5f)
                    }
                    DeploymentLayoutType.CORNER_RADIUS -> {
                        val r = spec.dzDepthInches.toFloat()
                        val rx = r * scaleX
                        val ry = r * scaleY
                        // Top-left corner (Player B)
                        drawArc(
                            color = DzPlayerBFill,
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = Offset(-rx, -ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                        drawArc(
                            color = DzPlayerBStroke,
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(-rx, -ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 2.5f)
                        )
                        // Bottom-right corner (Player A)
                        drawArc(
                            color = DzPlayerAFill,
                            startAngle = 180f,
                            sweepAngle = 90f,
                            useCenter = true,
                            topLeft = Offset(w - rx, h - ry),
                            size = Size(rx * 2f, ry * 2f)
                        )
                        drawArc(
                            color = DzPlayerAStroke,
                            startAngle = 180f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(w - rx, h - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 2.5f)
                        )
                    }
                    DeploymentLayoutType.CROSSING_LINES -> {
                        // Top rear DZ (B: 0..12), Dead Zone (12..20), Strip A (20..24), Strip B (24..28), Dead Zone (28..36), Bottom rear DZ (A: 36..48)
                        drawRect(DzPlayerBFill, Offset(0f, 0f), Size(w, 12f * scaleY))
                        drawLine(DzPlayerBStroke, Offset(0f, 12f * scaleY), Offset(w, 12f * scaleY), strokeWidth = 2f)

                        drawRect(ExclusionFill, Offset(0f, 12f * scaleY), Size(w, 8f * scaleY))
                        drawRect(DzPlayerAFill, Offset(0f, 20f * scaleY), Size(w, 4f * scaleY))
                        drawRect(DzPlayerBFill, Offset(0f, 24f * scaleY), Size(w, 4f * scaleY))
                        drawRect(ExclusionFill, Offset(0f, 28f * scaleY), Size(w, 8f * scaleY))

                        drawRect(DzPlayerAFill, Offset(0f, 36f * scaleY), Size(w, 12f * scaleY))
                        drawLine(DzPlayerAStroke, Offset(0f, 36f * scaleY), Offset(w, 36f * scaleY), strokeWidth = 2f)
                    }
                }

                // Sectors (Battleground: three 8" bands from 12..20, 20..28, 28..36)
                if (spec.showSectors) {
                    for (yStart in listOf(12f, 20f, 28f)) {
                        drawRect(
                            color = SectorFill,
                            topLeft = Offset(0f, yStart * scaleY),
                            size = Size(w, 8f * scaleY)
                        )
                        drawLine(
                            color = SectorStroke,
                            start = Offset(0f, yStart * scaleY),
                            end = Offset(w, yStart * scaleY),
                            strokeWidth = 1.5f,
                            pathEffect = dashed
                        )
                    }
                    drawLine(
                        color = SectorStroke,
                        start = Offset(0f, 36f * scaleY),
                        end = Offset(w, 36f * scaleY),
                        strokeWidth = 1.5f,
                        pathEffect = dashed
                    )
                }

                // Quadrants (Superiority)
                if (spec.showQuadrants) {
                    drawLine(SectorStroke, Offset(24f * scaleX, 0f), Offset(24f * scaleX, h), strokeWidth = 2f, pathEffect = dashed)
                    drawLine(SectorStroke, Offset(0f, 24f * scaleY), Offset(w, 24f * scaleY), strokeWidth = 2f, pathEffect = dashed)
                }

                // 4" Exclusion Zone around centerline (20"..28")
                if (spec.exclusionZone) {
                    drawRect(
                        color = ExclusionFill,
                        topLeft = Offset(0f, 20f * scaleY),
                        size = Size(w, 8f * scaleY)
                    )
                    drawLine(ExclusionStroke, Offset(0f, 20f * scaleY), Offset(w, 20f * scaleY), strokeWidth = 1.5f, pathEffect = dashed)
                    drawLine(ExclusionStroke, Offset(0f, 28f * scaleY), Offset(w, 28f * scaleY), strokeWidth = 1.5f, pathEffect = dashed)
                }

                // Centerline
                if (spec.diagonalCenterline || spec.layout == DeploymentLayoutType.CORNER_RADIUS) {
                    drawLine(CenterLineColor, Offset(w, 0f), Offset(0f, h), strokeWidth = 1.5f, pathEffect = dashed)
                } else {
                    drawLine(CenterLineColor, Offset(0f, 24f * scaleY), Offset(w, 24f * scaleY), strokeWidth = 1.5f, pathEffect = dashed)
                }

                // Center Server Room / Launching Tower
                if (spec.centerBoxSizeInches > 0) {
                    val half = spec.centerBoxSizeInches / 2f
                    val left = (24f - half) * scaleX
                    val top = (24f - half) * scaleY
                    val boxW = spec.centerBoxSizeInches * scaleX
                    val boxH = spec.centerBoxSizeInches * scaleY
                    drawRect(CenterBoxFill, Offset(left, top), Size(boxW, boxH))
                    drawRect(CenterBoxStroke, Offset(left, top), Size(boxW, boxH), style = Stroke(width = 2.5f))
                }

                // Markers (draw ZONE circles first so icons sit on top)
                val zoneMarkers = spec.markers.filter { it.type == MapMarkerType.ZONE }
                val pointMarkers = spec.markers.filter { it.type != MapMarkerType.ZONE }

                zoneMarkers.forEach { m ->
                    val cx = m.x * scaleX
                    val cy = m.y * scaleY
                    val radius = 4.5f * scaleX
                    drawCircle(color = SectorFill, radius = radius, center = Offset(cx, cy))
                    drawCircle(color = SectorStroke, radius = radius, center = Offset(cx, cy), style = Stroke(width = 1.8f, pathEffect = dashed))
                }

                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 9.5f * density
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    color = android.graphics.Color.WHITE
                }

                pointMarkers.forEach { m ->
                    val cx = m.x * scaleX
                    val cy = m.y * scaleY
                    val r = 9f * density
                    val col = markerColor(m.type)
                    drawCircle(color = col, radius = r, center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.5f))
                    val textOffset = (textPaint.descent() + textPaint.ascent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(m.type.shortCode, cx, cy - textOffset, textPaint)
                }

                // Dimension & DZ labels
                val labelPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 10f * density
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    color = android.graphics.Color.argb(
                        (labelTextColor.alpha * 255).toInt(),
                        (labelTextColor.red * 255).toInt(),
                        (labelTextColor.green * 255).toInt(),
                        (labelTextColor.blue * 255).toInt()
                    )
                }

                when (spec.layout) {
                    DeploymentLayoutType.EDGES -> {
                        val d = spec.dzDepthInches
                        drawContext.canvas.nativeCanvas.drawText("$dzLabelB ($d\")", w / 2f, (d / 2f) * scaleY, labelPaint)
                        drawContext.canvas.nativeCanvas.drawText("$dzLabelA ($d\")", w / 2f, (48f - d / 2f) * scaleY, labelPaint)
                    }
                    DeploymentLayoutType.CORNER_RADIUS -> {
                        val d = spec.dzDepthInches
                        drawContext.canvas.nativeCanvas.drawText("$dzLabelB ($d\")", 9f * scaleX, 8f * scaleY, labelPaint)
                        drawContext.canvas.nativeCanvas.drawText("$dzLabelA ($d\")", 39f * scaleX, 42f * scaleY, labelPaint)
                    }
                    DeploymentLayoutType.CROSSING_LINES -> {
                        drawContext.canvas.nativeCanvas.drawText("$dzLabelB (12\")", w / 2f, 6f * scaleY, labelPaint)
                        drawContext.canvas.nativeCanvas.drawText(deadZoneLabel, w / 2f, 16.5f * scaleY, labelPaint)
                        drawContext.canvas.nativeCanvas.drawText(deadZoneLabel, w / 2f, 32.5f * scaleY, labelPaint)
                        drawContext.canvas.nativeCanvas.drawText("$dzLabelA (12\")", w / 2f, 43f * scaleY, labelPaint)
                    }
                }
            }
        }

        // Compact legend below the map
        val distinctMarkerTypes = spec.markers.map { it.type }.distinct()
        if (distinctMarkerTypes.isNotEmpty() || spec.exclusionZone) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (spec.exclusionZone) {
                    LegendDot(color = ExclusionStroke, text = ezLabel)
                }
                distinctMarkerTypes.forEach { type ->
                    LegendDot(
                        color = markerColor(type),
                        text = "${type.shortCode} = ${type.label(language)}"
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
