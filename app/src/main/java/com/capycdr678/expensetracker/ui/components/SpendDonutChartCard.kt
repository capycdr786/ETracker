package com.capycdr678.expensetracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.capycdr678.expensetracker.ui.screens.formatCurrency
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private val DonutCardShape = RoundedCornerShape(18.dp)
private val LegendRowShape = RoundedCornerShape(10.dp)

private val DistinctSlicePaletteLight = listOf(
    Color(0xFFE65100),
    Color(0xFF1565C0),
    Color(0xFF2E7D32),
    Color(0xFF7B1FA2),
    Color(0xFFC2185B),
    Color(0xFF00838F),
    Color(0xFFF57F17),
    Color(0xFF455A64),
)

private val DistinctSlicePaletteDark = listOf(
    Color(0xFFFFB74D),
    Color(0xFF90CAF9),
    Color(0xFFA5D6A7),
    Color(0xFFCE93D8),
    Color(0xFFF48FB1),
    Color(0xFF80DEEA),
    Color(0xFFFFE082),
    Color(0xFFB0BEC5),
)

data class DonutSlice(
    val id: Int,
    val label: String,
    val amount: Double,
    val percentage: Float,
    val expenseCount: Int,
    val color: Color,
    val isSelected: Boolean = false,
    val icon: ImageVector? = null,
)

internal data class DonutSliceArc(
    val id: Int,
    val startFromTopDeg: Float,
    val sweepDeg: Float,
)

internal sealed interface DonutTapResult {
    data object Center : DonutTapResult
    data class Slice(val id: Int) : DonutTapResult
    data object Outside : DonutTapResult
}

internal fun computeDonutSliceArcs(
    slices: List<DonutSlice>,
    gapDeg: Float = 2.5f,
    minSweepDeg: Float = 5f,
): List<DonutSliceArc> {
    if (slices.isEmpty()) return emptyList()
    if (slices.size == 1) {
        return listOf(DonutSliceArc(id = slices[0].id, startFromTopDeg = 0f, sweepDeg = 360f))
    }

    val effectiveGap = gapDeg.coerceAtMost(36f / slices.size)
    val availableSweep = (360f - effectiveGap * slices.size).coerceAtLeast(180f)
    val effectiveMinSweep = minSweepDeg.coerceAtMost((availableSweep / slices.size) * 0.5f)

    val rawWeights = FloatArray(slices.size) { index ->
        slices[index].amount.coerceAtLeast(0.0).toFloat()
    }
    val totalWeight = rawWeights.sum()
    if (totalWeight <= 0f) {
        val equalSweep = availableSweep / slices.size
        var cursor = 0f
        return slices.map { slice ->
            val arc = DonutSliceArc(id = slice.id, startFromTopDeg = cursor, sweepDeg = equalSweep)
            cursor += equalSweep + effectiveGap
            arc
        }
    }

    val sweeps = FloatArray(slices.size)
    var fixedSweep = 0f
    var flexibleWeight = 0f
    for (i in slices.indices) {
        val proportional = (rawWeights[i] / totalWeight) * availableSweep
        if (proportional < effectiveMinSweep) {
            sweeps[i] = effectiveMinSweep
            fixedSweep += effectiveMinSweep
        } else {
            flexibleWeight += rawWeights[i]
        }
    }

    val remainingSweep = (availableSweep - fixedSweep).coerceAtLeast(0f)
    for (i in slices.indices) {
        if (sweeps[i] == 0f) {
            sweeps[i] = if (flexibleWeight > 0f) {
                (rawWeights[i] / flexibleWeight) * remainingSweep
            } else {
                remainingSweep / slices.size
            }
        }
    }

    var cursor = 0f
    return List(slices.size) { i ->
        val arc = DonutSliceArc(
            id = slices[i].id,
            startFromTopDeg = cursor,
            sweepDeg = sweeps[i],
        )
        cursor += sweeps[i] + effectiveGap
        arc
    }
}

internal fun hitTestDonutTap(
    dx: Float,
    dy: Float,
    innerTapRadius: Float,
    outerTapRadius: Float,
    arcs: List<DonutSliceArc>,
): DonutTapResult {
    val distance = hypot(dx, dy)
    if (distance < innerTapRadius) return DonutTapResult.Center
    if (distance > outerTapRadius || arcs.isEmpty()) return DonutTapResult.Outside

    val rawDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    val angleFromTop = ((rawDeg + 90f) % 360f + 360f) % 360f

    for (arc in arcs) {
        val end = arc.startFromTopDeg + arc.sweepDeg
        if (angleFromTop >= arc.startFromTopDeg && angleFromTop <= end) {
            return DonutTapResult.Slice(arc.id)
        }
    }

    val nearest = arcs.minByOrNull { arc ->
        val mid = arc.startFromTopDeg + arc.sweepDeg * 0.5f
        val diff = abs(angleFromTop - mid)
        min(diff, 360f - diff)
    }
    return if (nearest != null) DonutTapResult.Slice(nearest.id) else DonutTapResult.Outside
}

fun pickDistinctSliceColor(
    preferredColor: Color,
    usedColors: MutableSet<Color>,
    index: Int,
    isDark: Boolean,
): Color {
    if (usedColors.add(preferredColor)) {
        return preferredColor
    }
    val palette = if (isDark) DistinctSlicePaletteDark else DistinctSlicePaletteLight
    for (offset in palette.indices) {
        val candidate = palette[(index + offset) % palette.size]
        if (usedColors.add(candidate)) {
            return candidate
        }
    }
    return palette[index % palette.size]
}

@Composable
fun SpendDonutChartCard(
    title: String,
    centerLabel: String,
    centerAmount: Double,
    centerSubtitle: String,
    slices: List<DonutSlice>,
    currencySymbol: String,
    showBackAction: Boolean,
    backActionLabel: String,
    onBackAction: () -> Unit,
    onSliceClick: (Int) -> Unit,
    onCenterClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedSliceId: Int? = null,
) {
    if (slices.isEmpty() || centerAmount <= 0.0) return

    val colorScheme = MaterialTheme.colorScheme
    val arcs = remember(slices) { computeDonutSliceArcs(slices) }
    val latestOnSliceClick by rememberUpdatedState(onSliceClick)
    val latestOnCenterClick by rememberUpdatedState(onCenterClick)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(DonutCardShape)
            .background(colorScheme.surfaceContainerLow, DonutCardShape)
            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f), DonutCardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (showBackAction) {
                TextButton(onClick = onBackAction) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = backActionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                val trackColor = colorScheme.surfaceContainerHigh
                Canvas(
                    modifier = Modifier
                        .size(196.dp)
                        .pointerInput(arcs) {
                            detectTapGestures { tapOffset ->
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                val ringStroke = 26.dp.toPx()
                                val minDim = min(size.width, size.height).toFloat()
                                val radius = (minDim - ringStroke) / 2f
                                val innerTapRadius = (radius - ringStroke * 0.5f - 6.dp.toPx()).coerceAtLeast(0f)
                                val outerTapRadius = radius + ringStroke * 0.5f + 10.dp.toPx()

                                when (val result = hitTestDonutTap(
                                    dx = tapOffset.x - centerX,
                                    dy = tapOffset.y - centerY,
                                    innerTapRadius = innerTapRadius,
                                    outerTapRadius = outerTapRadius,
                                    arcs = arcs,
                                )) {
                                    is DonutTapResult.Slice -> latestOnSliceClick(result.id)
                                    DonutTapResult.Center -> latestOnCenterClick()
                                    DonutTapResult.Outside -> Unit
                                }
                            }
                        },
                ) {
                    val baseStroke = 26.dp.toPx()
                    val selectedStroke = 31.dp.toPx()
                    val inset = selectedStroke / 2f + 2.dp.toPx()
                    val diameter = size.minDimension - inset * 2f
                    val arcTopLeft = Offset(inset, inset)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = baseStroke),
                    )

                    for (i in arcs.indices) {
                        val arc = arcs[i]
                        val slice = slices[i]
                        val isSelected = selectedSliceId == slice.id || slice.isSelected
                        val strokeWidth = if (isSelected) selectedStroke else baseStroke
                        drawArc(
                            color = slice.color,
                            startAngle = -90f + arc.startFromTopDeg,
                            sweepAngle = arc.sweepDeg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(
                                width = strokeWidth,
                                cap = StrokeCap.Butt,
                            ),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .clickable { onCenterClick() }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = centerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = formatCurrency(centerAmount, currencySymbol),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    if (centerSubtitle.isNotBlank()) {
                        Text(
                            text = centerSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slices.forEach { slice ->
                val isSelected = selectedSliceId == slice.id || slice.isSelected
                val pct = (slice.percentage * 100f).roundToInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(LegendRowShape)
                        .background(
                            if (isSelected) slice.color.copy(alpha = 0.14f)
                            else Color.Transparent,
                        )
                        .clickable { onSliceClick(slice.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (slice.icon != null) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(slice.color.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = slice.icon,
                                    contentDescription = null,
                                    tint = slice.color,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(slice.color, CircleShape),
                            )
                        }
                        Text(
                            text = "${slice.label} (${slice.expenseCount})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${formatCurrency(slice.amount, currencySymbol)} • $pct%",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = slice.color,
                    )
                }
            }
        }
    }
}
