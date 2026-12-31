package ru.nyxsed.orders.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.nyxsed.orders.model.DeploymentLayoutType
import ru.nyxsed.orders.model.MapMarker
import ru.nyxsed.orders.model.MapMarkerType
import ru.nyxsed.orders.model.MarkerXAnchor
import ru.nyxsed.orders.model.MarkerYAnchor
import ru.nyxsed.orders.model.MissionMapSpec
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TablePointsTier(
    val label: String,
    val widthInches: Float,
    val heightInches: Float
) {
    P150("150 P", 24f, 32f),
    P200_250("200 / 250 P", 32f, 48f),
    P300_PLUS("300+ P", 48f, 48f);

    val sizeCaption: String
        get() = "${widthInches.toInt()}\" × ${heightInches.toInt()}\""

    fun scaledDzDepth(spec: MissionMapSpec): Float = when (spec.layout) {
        DeploymentLayoutType.CORNER_RADIUS -> when (this) {
            P150 -> 12f
            P200_250 -> 20f
            P300_PLUS -> spec.dzDepthInches.toFloat()
        }
        DeploymentLayoutType.EDGES, DeploymentLayoutType.CROSSING_LINES -> when (this) {
            P150 -> (spec.dzDepth150Inches ?: if (spec.dzDepthInches >= 16) 10 else 8).toFloat()
            P200_250 -> spec.dzDepthInches.toFloat()
            P300_PLUS -> spec.dzDepthInches.toFloat()
        }
    }

    fun scaledExclusionHalfWidth(spec: MissionMapSpec): Float =
        if (this == P150) spec.exclusionZone150Inches else 4f

    fun resolveMarkerX(marker: MapMarker): Float = when (marker.xAnchor) {
        MarkerXAnchor.PROPORTIONAL -> marker.x * (widthInches / 48f)
        MarkerXAnchor.FROM_LEFT -> marker.x
        MarkerXAnchor.FROM_RIGHT -> widthInches - marker.x
        MarkerXAnchor.FROM_CENTER -> (widthInches / 2f) + marker.x
    }

    fun resolveMarkerY(marker: MapMarker, dzDepth: Float): Float = when (marker.yAnchor) {
        MarkerYAnchor.PROPORTIONAL -> marker.y * (heightInches / 48f)
        MarkerYAnchor.TOP_DZ_EDGE -> dzDepth
        MarkerYAnchor.BOTTOM_DZ_EDGE -> heightInches - dzDepth
        MarkerYAnchor.CENTERLINE -> heightInches / 2f
    }

    companion object {
        fun defaultForPoints(maxPoints: Int?): TablePointsTier = when {
            maxPoints == null || maxPoints <= 0 -> P300_PLUS
            maxPoints <= 150 -> P150
            maxPoints <= 250 -> P200_250
            else -> P300_PLUS
        }
    }
}

private val DzPlayerAFill = Color(0xFFEF7D1A)
private val DzPlayerBFill = Color(0xFF1B5E20)
private val TableBaseFill = Color(0xFFE5E1D3)
private val ExclusionHatch = Color(0xAAE53935)
private val ExclusionFill = Color(0x28E53935)
private val CenterBoxFill = Color(0x44455A64)
private val CenterBoxStroke = Color(0xFF37474F)
private val SectorFill = Color(0x227B1FA2)
private val SectorStroke = Color(0xFF7B1FA2)
private val GridLineColor = Color(0x26546E7A)
private val CenterLineColor = Color(0xAA8D1B1B)

private fun markerColor(type: MapMarkerType): Color = when (type) {
    MapMarkerType.ANTENNA -> Color(0xFFF9A825)
    MapMarkerType.CONSOLE -> Color(0xFF1E88E5)
    MapMarkerType.BEACON -> Color(0xFFE65100)
    MapMarkerType.PROTOTYPE -> Color(0xFF8E24AA)
    MapMarkerType.PANOPLY -> Color(0xFF6D4C41)
    MapMarkerType.TECH_COFFIN -> Color(0xFF455A64)
    MapMarkerType.CIVILIAN -> Color(0xFF2E7D32)
    MapMarkerType.ALPHA_INFECTED -> Color(0xFFD32F2F)
    MapMarkerType.TURRET -> Color(0xFFC62828)
    MapMarkerType.ZONE -> Color(0xFF7B1FA2)
}

private fun formatInches(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    return if (abs(rounded - rounded.roundToInt()) < 0.05f) {
        "${rounded.roundToInt()}\""
    } else {
        "${rounded}\""
    }
}

/**
 * Tactical deployment diagram with a 150 P / 200-250 P / 300+ P switcher
 * and inch callout bars on the left and bottom edges, matching official ITS layouts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MissionDeploymentMap(
    spec: MissionMapSpec,
    language: String,
    rosterMaxPoints: Int? = null,
    modifier: Modifier = Modifier
) {
    val defaultTier = TablePointsTier.defaultForPoints(rosterMaxPoints)
    var selectedTierOrdinal by rememberSaveable(rosterMaxPoints) {
        mutableIntStateOf(defaultTier.ordinal)
    }
    val tier = TablePointsTier.entries.getOrElse(selectedTierOrdinal) { TablePointsTier.P300_PLUS }

    val borderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
    val calloutColor = MaterialTheme.colorScheme.onSurface
    val dzLabelA = if (language == "ru") "ЗОНА ДЕПЛОЯ A" else "DEPLOYMENT ZONE A"
    val dzLabelB = if (language == "ru") "ЗОНА ДЕПЛОЯ B" else "DEPLOYMENT ZONE B"
    val ezLabel = if (language == "ru") "Зона искл. (4\")" else "Exclusion Zone (4\")"
    val deadZoneLabel = "Dead Zone"

    val tableAspect = tier.widthInches / tier.heightInches
    // Extra space for left & bottom inch callouts.
    val canvasAspect = (tableAspect * 1.05f).coerceIn(0.75f, 1.15f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Points-tier switcher: 150 P | 200 / 250 P | 300+ P
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TablePointsTier.entries.forEach { option ->
                val selected = option == tier
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .clickable { selectedTierOrdinal = option.ordinal }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = option.label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = option.sizeCaption,
                            fontSize = 9.sp,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Table + external inch dimension callouts
        Box(
            modifier = Modifier
                .fillMaxWidth(if (tier == TablePointsTier.P300_PLUS) 0.96f else 0.82f)
                .align(Alignment.CenterHorizontally)
                .aspectRatio(canvasAspect)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val leftMargin = 34.dp.toPx()
                val bottomMargin = 28.dp.toPx()
                val topPad = 4.dp.toPx()
                val rightPad = 6.dp.toPx()

                val availW = (size.width - leftMargin - rightPad).coerceAtLeast(1f)
                val availH = (size.height - topPad - bottomMargin).coerceAtLeast(1f)

                val pxPerInch = minOf(availW / tier.widthInches, availH / tier.heightInches)
                val tableW = tier.widthInches * pxPerInch
                val tableH = tier.heightInches * pxPerInch
                val tableLeft = leftMargin + (availW - tableW) / 2f
                val tableTop = topPad + (availH - tableH) / 2f
                val tableRight = tableLeft + tableW
                val tableBottom = tableTop + tableH

                fun xPx(inch: Float): Float = tableLeft + inch * pxPerInch
                fun yPx(inch: Float): Float = tableTop + inch * pxPerInch

                val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                val dzDepth = tier.scaledDzDepth(spec)
                val ezHalf = tier.scaledExclusionHalfWidth(spec)
                val halfH = tier.heightInches / 2f
                val halfW = tier.widthInches / 2f

                // Clip all table-interior drawing to the board rectangle
                clipRect(tableLeft, tableTop, tableRight, tableBottom) {
                    // Base table surface
                    drawRect(TableBaseFill, Offset(tableLeft, tableTop), Size(tableW, tableH))

                    // Subtle grid lines every 12" (or 8" on 150P)
                    val step = if (tier == TablePointsTier.P150) 8f else 12f
                    var gx = step
                    while (gx < tier.widthInches) {
                        drawLine(GridLineColor, Offset(xPx(gx), tableTop), Offset(xPx(gx), tableBottom), strokeWidth = 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < tier.heightInches) {
                        drawLine(GridLineColor, Offset(tableLeft, yPx(gy)), Offset(tableRight, yPx(gy)), strokeWidth = 1f)
                        gy += step
                    }

                    // Deployment Zones
                    when (spec.layout) {
                        DeploymentLayoutType.EDGES -> {
                            // Top = Zone A (Orange), Bottom = Zone B (Green), matching official ITS diagrams
                            drawRect(DzPlayerAFill, Offset(tableLeft, tableTop), Size(tableW, dzDepth * pxPerInch))
                            drawLine(borderColor, Offset(tableLeft, yPx(dzDepth)), Offset(tableRight, yPx(dzDepth)), strokeWidth = 2f)

                            drawRect(DzPlayerBFill, Offset(tableLeft, yPx(tier.heightInches - dzDepth)), Size(tableW, dzDepth * pxPerInch))
                            drawLine(borderColor, Offset(tableLeft, yPx(tier.heightInches - dzDepth)), Offset(tableRight, yPx(tier.heightInches - dzDepth)), strokeWidth = 2f)
                        }
                        DeploymentLayoutType.CORNER_RADIUS -> {
                            val rPx = dzDepth * pxPerInch
                            // Top-left corner (Zone A)
                            drawArc(
                                color = DzPlayerAFill,
                                startAngle = 0f,
                                sweepAngle = 90f,
                                useCenter = true,
                                topLeft = Offset(tableLeft - rPx, tableTop - rPx),
                                size = Size(rPx * 2f, rPx * 2f)
                            )
                            drawArc(
                                color = borderColor,
                                startAngle = 0f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(tableLeft - rPx, tableTop - rPx),
                                size = Size(rPx * 2f, rPx * 2f),
                                style = Stroke(width = 2f)
                            )
                            // Bottom-right corner (Zone B)
                            drawArc(
                                color = DzPlayerBFill,
                                startAngle = 180f,
                                sweepAngle = 90f,
                                useCenter = true,
                                topLeft = Offset(tableRight - rPx, tableBottom - rPx),
                                size = Size(rPx * 2f, rPx * 2f)
                            )
                            drawArc(
                                color = borderColor,
                                startAngle = 180f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(tableRight - rPx, tableBottom - rPx),
                                size = Size(rPx * 2f, rPx * 2f),
                                style = Stroke(width = 2f)
                            )
                        }
                        DeploymentLayoutType.CROSSING_LINES -> {
                            val stripDepth = if (tier == TablePointsTier.P150) 3f else 4f
                            val deadTopStart = dzDepth
                            val deadTopEnd = halfH - stripDepth
                            val deadBotStart = halfH + stripDepth
                            val deadBotEnd = tier.heightInches - dzDepth

                            drawRect(DzPlayerAFill, Offset(tableLeft, tableTop), Size(tableW, dzDepth * pxPerInch))
                            drawRect(ExclusionFill, Offset(tableLeft, yPx(deadTopStart)), Size(tableW, (deadTopEnd - deadTopStart) * pxPerInch))
                            drawRect(DzPlayerBFill.copy(alpha = 0.75f), Offset(tableLeft, yPx(deadTopEnd)), Size(tableW, stripDepth * pxPerInch))
                            drawRect(DzPlayerAFill.copy(alpha = 0.75f), Offset(tableLeft, yPx(halfH)), Size(tableW, stripDepth * pxPerInch))
                            drawRect(ExclusionFill, Offset(tableLeft, yPx(deadBotStart)), Size(tableW, (deadBotEnd - deadBotStart) * pxPerInch))
                            drawRect(DzPlayerBFill, Offset(tableLeft, yPx(deadBotEnd)), Size(tableW, dzDepth * pxPerInch))
                        }
                    }

                    // Sectors (Battleground: three equal bands between DZs)
                    if (spec.showSectors) {
                        val playH = tier.heightInches - dzDepth * 2f
                        val bandH = playH / 3f
                        for (i in 0 until 3) {
                            val yStart = dzDepth + i * bandH
                            drawRect(SectorFill, Offset(tableLeft, yPx(yStart)), Size(tableW, bandH * pxPerInch))
                            drawLine(SectorStroke, Offset(tableLeft, yPx(yStart)), Offset(tableRight, yPx(yStart)), strokeWidth = 1.5f, pathEffect = dashed)
                        }
                    }

                    // Quadrants (Superiority)
                    if (spec.showQuadrants) {
                        drawLine(SectorStroke, Offset(xPx(halfW), tableTop), Offset(xPx(halfW), tableBottom), strokeWidth = 2f, pathEffect = dashed)
                        drawLine(SectorStroke, Offset(tableLeft, yPx(halfH)), Offset(tableRight, yPx(halfH)), strokeWidth = 2f, pathEffect = dashed)
                    }

                    // Exclusion Zone band with diagonal hatch lines
                    if (spec.exclusionZone) {
                        val ezTop = yPx(halfH - ezHalf)
                        val ezBot = yPx(halfH + ezHalf)
                        val ezH = ezBot - ezTop
                        drawRect(ExclusionFill, Offset(tableLeft, ezTop), Size(tableW, ezH))
                        clipRect(tableLeft, ezTop, tableRight, ezBot) {
                            val hatchStep = 7.dp.toPx()
                            var hx = tableLeft - ezH
                            while (hx < tableRight + ezH) {
                                drawLine(
                                    color = ExclusionHatch,
                                    start = Offset(hx, ezBot),
                                    end = Offset(hx + ezH, ezTop),
                                    strokeWidth = 1.2f
                                )
                                hx += hatchStep
                            }
                        }
                    }

                    // Centerline
                    if (spec.diagonalCenterline || spec.layout == DeploymentLayoutType.CORNER_RADIUS) {
                        drawLine(CenterLineColor, Offset(tableRight, tableTop), Offset(tableLeft, tableBottom), strokeWidth = 1.5f, pathEffect = dashed)
                    } else {
                        drawLine(CenterLineColor, Offset(tableLeft, yPx(halfH)), Offset(tableRight, yPx(halfH)), strokeWidth = 1.8f)
                    }

                    // Central Server Room / Launching Tower
                    if (spec.centerBoxSizeInches > 0) {
                        val boxSize = if (tier == TablePointsTier.P150) spec.centerBoxSizeInches * 0.75f else spec.centerBoxSizeInches.toFloat()
                        val half = boxSize / 2f
                        drawRect(
                            CenterBoxFill,
                            Offset(xPx(halfW - half), yPx(halfH - half)),
                            Size(boxSize * pxPerInch, boxSize * pxPerInch)
                        )
                        drawRect(
                            CenterBoxStroke,
                            Offset(xPx(halfW - half), yPx(halfH - half)),
                            Size(boxSize * pxPerInch, boxSize * pxPerInch),
                            style = Stroke(width = 2f)
                        )
                    }

                    // Markers: ZONE circles first, then point icons
                    val zoneMarkers = spec.markers.filter { it.type == MapMarkerType.ZONE }
                    val pointMarkers = spec.markers.filter { it.type != MapMarkerType.ZONE }

                    zoneMarkers.forEach { m ->
                        val cx = xPx(tier.resolveMarkerX(m))
                        val cy = yPx(tier.resolveMarkerY(m, dzDepth))
                        val radius = 3.5f * pxPerInch
                        drawCircle(color = SectorFill, radius = radius, center = Offset(cx, cy))
                        drawCircle(color = SectorStroke, radius = radius, center = Offset(cx, cy), style = Stroke(width = 1.6f))
                    }

                    val markerTextPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = 8.5f * density
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        color = android.graphics.Color.WHITE
                    }

                    pointMarkers.forEach { m ->
                        val cx = xPx(tier.resolveMarkerX(m))
                        val cy = yPx(tier.resolveMarkerY(m, dzDepth))
                        val r = 7.5f * density
                        drawCircle(color = markerColor(m.type), radius = r, center = Offset(cx, cy))
                        drawCircle(color = Color.White, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.4f))
                        val textOffset = (markerTextPaint.descent() + markerTextPaint.ascent()) / 2f
                        drawContext.canvas.nativeCanvas.drawText(m.type.shortCode, cx, cy - textOffset, markerTextPaint)
                    }

                    // DZ text labels inside zones
                    val dzTextPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = (if (tier == TablePointsTier.P150) 8.5f else 10f) * density
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                        color = android.graphics.Color.WHITE
                    }
                    val dzTextOffset = (dzTextPaint.descent() + dzTextPaint.ascent()) / 2f

                    when (spec.layout) {
                        DeploymentLayoutType.EDGES -> {
                            drawContext.canvas.nativeCanvas.drawText(dzLabelA, xPx(halfW), yPx(dzDepth / 2f) - dzTextOffset, dzTextPaint)
                            drawContext.canvas.nativeCanvas.drawText(dzLabelB, xPx(halfW), yPx(tier.heightInches - dzDepth / 2f) - dzTextOffset, dzTextPaint)
                        }
                        DeploymentLayoutType.CORNER_RADIUS -> {
                            val labelA = "DZ A (${formatInches(dzDepth)})"
                            val labelB = "DZ B (${formatInches(dzDepth)})"
                            drawContext.canvas.nativeCanvas.drawText(labelA, xPx(dzDepth * 0.42f), yPx(dzDepth * 0.35f) - dzTextOffset, dzTextPaint)
                            drawContext.canvas.nativeCanvas.drawText(labelB, xPx(tier.widthInches - dzDepth * 0.42f), yPx(tier.heightInches - dzDepth * 0.35f) - dzTextOffset, dzTextPaint)
                        }
                        DeploymentLayoutType.CROSSING_LINES -> {
                            drawContext.canvas.nativeCanvas.drawText(dzLabelA, xPx(halfW), yPx(dzDepth / 2f) - dzTextOffset, dzTextPaint)
                            drawContext.canvas.nativeCanvas.drawText(dzLabelB, xPx(halfW), yPx(tier.heightInches - dzDepth / 2f) - dzTextOffset, dzTextPaint)
                            val dzDarkPaint = android.graphics.Paint(dzTextPaint).apply {
                                color = android.graphics.Color.argb(200, 120, 40, 10)
                                textSize = 8.5f * density
                            }
                            drawContext.canvas.nativeCanvas.drawText(deadZoneLabel, xPx(halfW), yPx(dzDepth + (halfH - dzDepth - 4f) / 2f), dzDarkPaint)
                            drawContext.canvas.nativeCanvas.drawText(deadZoneLabel, xPx(halfW), yPx(halfH + 4f + (halfH - dzDepth - 4f) / 2f), dzDarkPaint)
                        }
                    }
                }

                // Crisp outer table border
                drawRect(borderColor, Offset(tableLeft, tableTop), Size(tableW, tableH), style = Stroke(width = 2.2f))

                // --- External Inch Dimension Callouts (Left & Bottom edges) ---
                val calloutPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textSize = 9.5f * density
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    color = android.graphics.Color.argb(
                        (calloutColor.alpha * 255).toInt(),
                        (calloutColor.red * 255).toInt(),
                        (calloutColor.green * 255).toInt(),
                        (calloutColor.blue * 255).toInt()
                    )
                }
                val barStroke = 2f * density
                val gap = 6.dp.toPx()

                fun drawVerticalCallout(yStartPx: Float, yEndPx: Float, text: String) {
                    val x = tableLeft - gap
                    drawLine(calloutColor, Offset(x, yStartPx), Offset(x, yEndPx), strokeWidth = barStroke)
                    calloutPaint.textAlign = android.graphics.Paint.Align.RIGHT
                    val midY = (yStartPx + yEndPx) / 2f
                    val offset = (calloutPaint.descent() + calloutPaint.ascent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(text, x - 4.dp.toPx(), midY - offset, calloutPaint)
                }

                fun drawHorizontalCallout(xStartPx: Float, xEndPx: Float, text: String) {
                    val y = tableBottom + gap
                    drawLine(calloutColor, Offset(xStartPx, y), Offset(xEndPx, y), strokeWidth = barStroke)
                    calloutPaint.textAlign = android.graphics.Paint.Align.CENTER
                    drawContext.canvas.nativeCanvas.drawText(text, (xStartPx + xEndPx) / 2f, y + 12.dp.toPx(), calloutPaint)
                }

                // Left callouts:
                // 1) Exclusion Zone (above centerline)
                if (spec.exclusionZone) {
                    drawVerticalCallout(yPx(halfH - ezHalf), yPx(halfH), formatInches(ezHalf))
                } else if (spec.showSectors) {
                    val playH = tier.heightInches - dzDepth * 2f
                    val bandH = playH / 3f
                    drawVerticalCallout(yPx(dzDepth + bandH), yPx(dzDepth + bandH * 2f), formatInches(bandH))
                } else if (spec.layout == DeploymentLayoutType.CROSSING_LINES) {
                    val stripDepth = if (tier == TablePointsTier.P150) 3f else 4f
                    drawVerticalCallout(yPx(halfH - stripDepth), yPx(halfH), formatInches(stripDepth))
                }

                // 2) Bottom DZ depth (or Corner DZ radius on top-left)
                if (spec.layout == DeploymentLayoutType.CORNER_RADIUS) {
                    drawVerticalCallout(tableTop, yPx(dzDepth), formatInches(dzDepth))
                } else {
                    drawVerticalCallout(yPx(tier.heightInches - dzDepth), tableBottom, formatInches(dzDepth))
                }

                // Bottom callouts:
                // 1) Left distance to center (or leftmost inner center-anchored marker like Neutralization 20"/12"/8")
                val leftInnerCenterX = spec.markers
                    .filter { it.xAnchor == MarkerXAnchor.FROM_CENTER && it.x < 0f }
                    .map { tier.resolveMarkerX(it) }
                    .minOrNull()
                val leftCalloutX = leftInnerCenterX ?: halfW
                drawHorizontalCallout(tableLeft, xPx(leftCalloutX), formatInches(leftCalloutX))

                // 2) Right-side objective offset from right edge (e.g. 4" for Data-Harvest/Neutralization, 6"/8"/12" for Double Bind/B-Pong)
                val sideX = spec.markers
                    .map { tier.resolveMarkerX(it) }
                    .filter { it > halfW + 1f && it < tier.widthInches - 0.5f }
                    .maxOrNull()
                if (sideX != null) {
                    val distFromRight = tier.widthInches - sideX
                    drawHorizontalCallout(xPx(sideX), tableRight, formatInches(distFromRight))
                } else if (spec.layout == DeploymentLayoutType.CORNER_RADIUS) {
                    drawHorizontalCallout(xPx(tier.widthInches - dzDepth), tableRight, formatInches(dzDepth))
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
                    LegendDot(color = ExclusionHatch, text = ezLabel)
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
