package com.example.ui.canvas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BackOpeningStyle
import com.example.model.BodyMeasurements
import com.example.model.DraftedPattern
import com.example.model.GarmentCategory
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle
import com.example.model.PatternNode
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun Interactive2DPatternBlueprint(
    pattern: DraftedPattern,
    measurements: BodyMeasurements,
    neckline: NecklineStyle,
    backOpening: BackOpeningStyle,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()
    var lastPatternRect by remember { mutableStateOf(Rect.Zero) }

    val selectedNode = remember(pattern, selectedNodeId) {
        pattern.nodes.firstOrNull { it.id == selectedNodeId } ?: pattern.nodes.firstOrNull()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colorScheme.surface)
                .border(1.dp, colorScheme.outline, RoundedCornerShape(16.dp))
                .testTag("pattern_2d_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pattern.nodes, lastPatternRect) {
                        detectTapGestures { tapOffset ->
                            val rect = lastPatternRect
                            if (rect.width <= 0f || rect.height <= 0f) return@detectTapGestures
                            val touchRadiusPx = 36.dp.toPx()
                            var bestNode: PatternNode? = null
                            var bestDist = Float.MAX_VALUE
                            for (node in pattern.nodes) {
                                val nx = rect.left + node.anchorX * rect.width
                                val ny = rect.top + node.anchorY * rect.height
                                val dist = hypot(tapOffset.x - nx, tapOffset.y - ny)
                                if (dist < touchRadiusPx && dist < bestDist) {
                                    bestDist = dist
                                    bestNode = node
                                }
                            }
                            bestNode?.let { onSelectNode(it.id) }
                        }
                    }
            ) {
                drawArchitecturalGrid(
                    minorColor = colorScheme.outlineVariant.copy(alpha = 0.55f),
                    majorColor = colorScheme.outline.copy(alpha = 0.7f)
                )

                val paddingLeft = 34.dp.toPx()
                val paddingRight = 24.dp.toPx()
                val paddingTop = 32.dp.toPx()
                val paddingBottom = 28.dp.toPx()

                val availW = (size.width - paddingLeft - paddingRight).coerceAtLeast(100f)
                val availH = (size.height - paddingTop - paddingBottom).coerceAtLeast(100f)

                // Reserve right 24% for sleeve block or waistband strip
                val mainAreaW = availW * 0.74f
                val aspect = (pattern.patternWidthCm / pattern.patternLengthCm).toFloat()
                    .coerceIn(0.28f, 0.95f)
                val drawH = availH
                val drawW = (drawH * aspect).coerceAtMost(mainAreaW)

                val pLeft = paddingLeft
                val pTop = paddingTop
                val pRect = Rect(pLeft, pTop, pLeft + drawW, pTop + drawH)
                lastPatternRect = pRect

                if (pattern.category.isLowerBodyOnly) {
                    drawLowerGarmentBlueprint(
                        rect = pRect,
                        pattern = pattern,
                        measurements = measurements,
                        backOpening = backOpening,
                        primaryColor = colorScheme.primary,
                        foldColor = colorScheme.secondary,
                        inkColor = colorScheme.onSurface,
                        mutedColor = colorScheme.onSurfaceVariant,
                        textMeasurer = textMeasurer
                    )
                } else {
                    drawUpperGarmentBlueprint(
                        rect = pRect,
                        fullSheetRight = size.width - paddingRight,
                        pattern = pattern,
                        measurements = measurements,
                        neckline = neckline,
                        backOpening = backOpening,
                        primaryColor = colorScheme.primary,
                        foldColor = colorScheme.secondary,
                        inkColor = colorScheme.onSurface,
                        mutedColor = colorScheme.onSurfaceVariant,
                        textMeasurer = textMeasurer
                    )
                }

                // Highlight selected node dimension line and draw interactive pins
                drawDimensionNodes(
                    rect = pRect,
                    sheetRight = size.width - paddingRight,
                    nodes = pattern.nodes,
                    selectedId = selectedNode?.id,
                    primaryColor = colorScheme.primary,
                    highlightColor = colorScheme.tertiary,
                    surfaceColor = colorScheme.surface,
                    inkColor = colorScheme.onSurface,
                    textMeasurer = textMeasurer
                )
            }

            // Blueprint corner stamp
            Surface(
                color = colorScheme.surfaceVariant.copy(alpha = 0.92f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Tap any node for formula",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick-select node chips (guarantees 48dp accessible touch targets for every node)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            pattern.nodes.forEach { node ->
                val isSelected = node.id == selectedNode?.id
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectNode(node.id) },
                    label = {
                        Text(
                            text = node.shortLabel,
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colorScheme.primaryContainer,
                        selectedLabelColor = colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("node_chip_${node.id}")
                )
            }
        }

        // Formula & step-by-step math inspector card
        AnimatedVisibility(visible = selectedNode != null) {
            selectedNode?.let { node ->
                Surface(
                    color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .border(
                            1.dp,
                            colorScheme.primary.copy(alpha = 0.35f),
                            RoundedCornerShape(14.dp)
                        )
                        .testTag("formula_inspector_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Calculate,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = node.segmentTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                            Surface(
                                color = colorScheme.primary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = pattern.unit.format(node.valueCm),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Formula: ${node.formula}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Math: ${node.mathBreakdown}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tip: ${node.beginnerTip}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawArchitecturalGrid(
    minorColor: Color,
    majorColor: Color
) {
    val minorStep = 14.dp.toPx()
    val majorStep = minorStep * 4f

    var x = 0f
    var idx = 0
    while (x <= size.width) {
        val isMajor = idx % 4 == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = if (isMajor) 1.dp.toPx() else 0.5.dp.toPx()
        )
        if (isMajor && x > 0f) {
            drawLine(
                color = majorColor,
                start = Offset(x, 0f),
                end = Offset(x, 6.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
        x += minorStep
        idx++
    }

    var y = 0f
    var row = 0
    while (y <= size.height) {
        val isMajor = row % 4 == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (isMajor) 1.dp.toPx() else 0.5.dp.toPx()
        )
        if (isMajor && y > 0f) {
            drawLine(
                color = majorColor,
                start = Offset(0f, y),
                end = Offset(6.dp.toPx(), y),
                strokeWidth = 1.dp.toPx()
            )
        }
        y += minorStep
        row++
    }
}

private fun DrawScope.drawUpperGarmentBlueprint(
    rect: Rect,
    fullSheetRight: Float,
    pattern: DraftedPattern,
    measurements: BodyMeasurements,
    neckline: NecklineStyle,
    backOpening: BackOpeningStyle,
    primaryColor: Color,
    foldColor: Color,
    inkColor: Color,
    mutedColor: Color,
    textMeasurer: TextMeasurer
) {
    val seam = pattern.category.seamAllowanceCm
    val easeChest = if (pattern.category == GarmentCategory.BLOUSE) 1.25 else 2.5
    val qChest = (measurements.chestCm / 4.0) + easeChest + seam
    val qWaist = (measurements.waistCm / 4.0) + (if (pattern.category == GarmentCategory.BLOUSE) 3.5 else 2.5) + seam
    val qHip = (measurements.hipCm / 4.0) + 2.5 + seam
    val hemW = when (pattern.category) {
        GarmentCategory.BLOUSE -> qWaist
        GarmentCategory.TOP -> max(qChest, measurements.bottomFlareCm)
        else -> max(qHip, measurements.bottomFlareCm)
    }
    val maxW = pattern.patternWidthCm
    val cutLen = pattern.patternLengthCm

    val xNeck = rect.left + ((measurements.chestCm * neckline.widthFactor).coerceIn(6.5, 11.5) / maxW).toFloat() * rect.width
    val xShoulder = rect.left + ((measurements.shoulderCm / 2.0) / maxW).toFloat() * rect.width
    val xChest = rect.left + (qChest / maxW).toFloat() * rect.width
    val xWaist = rect.left + (qWaist / maxW).toFloat() * rect.width
    val xHip = rect.left + (qHip / maxW).toFloat() * rect.width
    val xHem = rect.left + (hemW / maxW).toFloat() * rect.width

    val yTop = rect.top
    val yShoulderDrop = rect.top + (1.8 / cutLen).toFloat() * rect.height
    val yFrontNeck = rect.top + (neckline.dropCm / cutLen).toFloat().coerceIn(0.06f, 0.42f) * rect.height
    val yBackNeck = rect.top + (backOpening.backDropCm / cutLen).toFloat().coerceIn(0.04f, 0.48f) * rect.height
    val yArmhole = rect.top + (((measurements.chestCm / 6.0) + 3.5) / cutLen).toFloat().coerceIn(0.16f, 0.56f) * rect.height
    val waistFromTop = if (pattern.category == GarmentCategory.BLOUSE) measurements.fullLengthCm else 37.5
    val yWaist = rect.top + (waistFromTop / cutLen).toFloat().coerceIn(0.32f, 0.96f) * rect.height
    val yHip = rect.top + (56.0 / cutLen).toFloat().coerceIn(0.45f, 0.88f) * rect.height
    val yBottom = rect.bottom

    // Main Cut Outline Path
    val cutPath = Path().apply {
        moveTo(rect.left, yFrontNeck)
        when (neckline) {
            NecklineStyle.V_NECK -> lineTo(xNeck, yTop)
            NecklineStyle.SQUARE -> {
                lineTo(xNeck, yFrontNeck)
                lineTo(xNeck, yTop)
            }
            NecklineStyle.SWEETHEART -> {
                cubicTo(
                    rect.left + (xNeck - rect.left) * 0.45f,
                    yFrontNeck - 10.dp.toPx(),
                    xNeck - 4.dp.toPx(),
                    yFrontNeck * 0.35f + yTop * 0.65f,
                    xNeck,
                    yTop
                )
            }
            else -> {
                quadraticTo(xNeck * 0.92f + rect.left * 0.08f, yFrontNeck, xNeck, yTop)
            }
        }
        // Shoulder slope
        lineTo(xShoulder, yShoulderDrop)
        // Armhole curve
        cubicTo(
            xShoulder - 4.dp.toPx(),
            (yShoulderDrop + yArmhole) * 0.52f,
            xShoulder + (xChest - xShoulder) * 0.25f,
            yArmhole,
            xChest,
            yArmhole
        )
        // Side seam through waist & hip to hem
        if (pattern.category == GarmentCategory.BLOUSE) {
            lineTo(xWaist, yBottom)
        } else if (pattern.category == GarmentCategory.TOP) {
            quadraticTo(xWaist, yWaist, xHem, yBottom - 4.dp.toPx())
        } else {
            lineTo(xWaist, yWaist)
            lineTo(xHip, yHip)
            lineTo(xHem, yBottom - 5.dp.toPx())
        }
        // Slight corner lift on hem
        quadraticTo((rect.left + xHem) * 0.5f, yBottom, rect.left, yBottom)
        close()
    }

    // Translucent pattern fill
    drawPath(
        path = cutPath,
        color = primaryColor.copy(alpha = 0.07f)
    )
    // Crisp solid cut outline
    drawPath(
        path = cutPath,
        color = inkColor,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Back neckline dashed contour
    val backPath = Path().apply {
        moveTo(rect.left, yBackNeck)
        when (backOpening) {
            BackOpeningStyle.KEYHOLE_TIE -> {
                quadraticTo(rect.left + (xNeck - rect.left) * 0.65f, yBackNeck * 0.45f + yTop * 0.55f, xNeck, yTop)
            }
            BackOpeningStyle.DEEP_U_DORI -> {
                quadraticTo(xNeck * 0.9f + rect.left * 0.1f, yBackNeck, xNeck, yTop)
            }
            else -> {
                quadraticTo(xNeck * 0.85f + rect.left * 0.15f, yBackNeck, xNeck, yTop)
            }
        }
    }
    drawPath(
        path = backPath,
        color = foldColor.copy(alpha = 0.8f),
        style = Stroke(
            width = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        )
    )

    // Inner seam allowance stitching line
    val inset = 8.dp.toPx()
    val stitchPath = Path().apply {
        moveTo(rect.left + 2.dp.toPx(), yFrontNeck + inset * 0.6f)
        lineTo(xShoulder - inset * 0.5f, yShoulderDrop + inset * 0.5f)
        quadraticTo(xShoulder, yArmhole - inset * 0.4f, xChest - inset, yArmhole + inset * 0.4f)
        if (pattern.category == GarmentCategory.BLOUSE) {
            lineTo(xWaist - inset, yBottom - inset)
        } else {
            lineTo(xWaist - inset, yWaist)
            lineTo(xHem - inset, yBottom - inset)
        }
        lineTo(rect.left + 2.dp.toPx(), yBottom - inset)
    }
    drawPath(
        path = stitchPath,
        color = primaryColor.copy(alpha = 0.55f),
        style = Stroke(
            width = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
    )

    // Blouse waist dart
    if (pattern.category == GarmentCategory.BLOUSE) {
        val dartX = rect.left + (xWaist - rect.left) * 0.42f
        val dartTopY = (yArmhole + yBottom) * 0.52f
        val dartHalf = 7.dp.toPx()
        val dartPath = Path().apply {
            moveTo(dartX - dartHalf, yBottom)
            lineTo(dartX, dartTopY)
            lineTo(dartX + dartHalf, yBottom)
        }
        drawPath(
            path = dartPath,
            color = foldColor,
            style = Stroke(width = 1.4.dp.toPx())
        )
    }

    // Center Fold Crimson Line
    drawLine(
        color = foldColor,
        start = Offset(rect.left, rect.top - 8.dp.toPx()),
        end = Offset(rect.left, rect.bottom + 8.dp.toPx()),
        strokeWidth = 2.4.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f, 4f, 6f), 0f)
    )

    drawText(
        textMeasurer = textMeasurer,
        text = "CUT ON FOLD",
        topLeft = Offset(rect.left + 4.dp.toPx(), rect.top - 22.dp.toPx()),
        style = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = foldColor
        )
    )

    // Secondary Sleeve Block on the right
    val sleeveLeft = (rect.right + 18.dp.toPx()).coerceAtMost(fullSheetRight - 64.dp.toPx())
    val sleeveRight = fullSheetRight
    val sleeveW = (sleeveRight - sleeveLeft).coerceAtLeast(48.dp.toPx())
    val maxSleeveH = (rect.height * 0.65f).coerceAtLeast(40.dp.toPx())
    val minSleeveH = 60.dp.toPx().coerceAtMost(maxSleeveH)
    val sleeveH = (rect.height * (measurements.sleeveLengthCm / measurements.fullLengthCm).toFloat())
        .coerceIn(minSleeveH, maxSleeveH)
    val sleeveTop = rect.top + 12.dp.toPx()
    val sleeveBottom = sleeveTop + sleeveH
    val capH = (sleeveH * 0.28f).coerceIn(18.dp.toPx(), 38.dp.toPx())

    val sleevePath = Path().apply {
        moveTo(sleeveLeft, sleeveTop)
        cubicTo(
            sleeveLeft + sleeveW * 0.45f,
            sleeveTop,
            sleeveLeft + sleeveW * 0.65f,
            sleeveTop + capH,
            sleeveRight,
            sleeveTop + capH
        )
        lineTo(sleeveLeft + sleeveW * 0.72f, sleeveBottom)
        lineTo(sleeveLeft, sleeveBottom)
        close()
    }
    drawPath(sleevePath, color = primaryColor.copy(alpha = 0.06f))
    drawPath(
        sleevePath,
        color = inkColor.copy(alpha = 0.85f),
        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
    )
    drawLine(
        color = foldColor,
        start = Offset(sleeveLeft, sleeveTop - 4.dp.toPx()),
        end = Offset(sleeveLeft, sleeveBottom + 4.dp.toPx()),
        strokeWidth = 1.6.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "SLEEVE",
        topLeft = Offset(sleeveLeft, sleeveBottom + 6.dp.toPx()),
        style = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = mutedColor
        )
    )
}

private fun DrawScope.drawLowerGarmentBlueprint(
    rect: Rect,
    pattern: DraftedPattern,
    measurements: BodyMeasurements,
    backOpening: BackOpeningStyle,
    primaryColor: Color,
    foldColor: Color,
    inkColor: Color,
    mutedColor: Color,
    textMeasurer: TextMeasurer
) {
    val seam = pattern.category.seamAllowanceCm
    val waistEase = when (pattern.category) {
        GarmentCategory.PALAZZO -> 6.0
        GarmentCategory.SALWAR -> 12.0
        else -> 2.0
    }
    val hipEase = when (pattern.category) {
        GarmentCategory.PALAZZO -> 5.0
        GarmentCategory.SALWAR -> 9.0
        else -> 2.5
    }
    val qWaist = (measurements.waistCm / 4.0) + waistEase + seam
    val qHip = (measurements.hipCm / 4.0) + hipEase + seam
    val crotchDepth = (measurements.hipCm / 4.0) + 5.5
    val crotchExt = (measurements.hipCm / 12.0) + 1.0
    val thigh = qHip + crotchExt
    val hemW = max(14.0, measurements.bottomFlareCm + seam)
    val maxW = pattern.patternWidthCm
    val cutLen = pattern.patternLengthCm

    val xWaist = rect.left + (qWaist / maxW).toFloat() * rect.width
    val xHip = rect.left + (qHip / maxW).toFloat() * rect.width
    val xThigh = rect.left + (thigh / maxW).toFloat() * rect.width
    val xHem = rect.left + (hemW / maxW).toFloat() * rect.width
    val yCrotch = rect.top + (crotchDepth / cutLen).toFloat().coerceIn(0.22f, 0.42f) * rect.height

    val legPath = Path().apply {
        moveTo(rect.left, rect.top)
        lineTo(xWaist, rect.top)
        lineTo(xHip, yCrotch * 0.55f + rect.top * 0.45f)
        quadraticTo(xHip, yCrotch, xThigh, yCrotch)
        quadraticTo(
            (xThigh + xHem) * 0.46f,
            (yCrotch + rect.bottom) * 0.5f,
            xHem,
            rect.bottom
        )
        lineTo(rect.left, rect.bottom)
        close()
    }

    drawPath(legPath, color = primaryColor.copy(alpha = 0.07f))
    drawPath(
        legPath,
        color = inkColor,
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Grainline arrow down center of leg
    val grainX = (rect.left + xHip) * 0.5f
    drawLine(
        color = primaryColor.copy(alpha = 0.6f),
        start = Offset(grainX, rect.top + 28.dp.toPx()),
        end = Offset(grainX, rect.bottom - 28.dp.toPx()),
        strokeWidth = 1.4.dp.toPx()
    )

    // Outseam fold / grain label
    drawLine(
        color = foldColor,
        start = Offset(rect.left, rect.top - 8.dp.toPx()),
        end = Offset(rect.left, rect.bottom + 8.dp.toPx()),
        strokeWidth = 2.2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
    )
    drawText(
        textMeasurer = textMeasurer,
        text = "GRAINLINE / OUTSEAM",
        topLeft = Offset(rect.left + 4.dp.toPx(), rect.top - 22.dp.toPx()),
        style = TextStyle(
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = foldColor
        )
    )

    if (backOpening == BackOpeningStyle.CENTER_ZIP && pattern.category == GarmentCategory.TROUSERS) {
        drawText(
            textMeasurer = textMeasurer,
            text = "ZIP",
            topLeft = Offset(xWaist + 4.dp.toPx(), rect.top + 4.dp.toPx()),
            style = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = foldColor
            )
        )
    }

    // Waistband strip indicator on right
    val bandLeft = rect.right + 18.dp.toPx()
    if (bandLeft + 30.dp.toPx() < size.width) {
        val bandW = 28.dp.toPx()
        val bandH = 110.dp.toPx()
        drawRect(
            color = primaryColor.copy(alpha = 0.08f),
            topLeft = Offset(bandLeft, rect.top + 12.dp.toPx()),
            size = Size(bandW, bandH)
        )
        drawRect(
            color = inkColor.copy(alpha = 0.8f),
            topLeft = Offset(bandLeft, rect.top + 12.dp.toPx()),
            size = Size(bandW, bandH),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "BELT",
            topLeft = Offset(bandLeft, rect.top + bandH + 18.dp.toPx()),
            style = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = mutedColor
            )
        )
    }
}

private fun DrawScope.drawDimensionNodes(
    rect: Rect,
    sheetRight: Float,
    nodes: List<PatternNode>,
    selectedId: String?,
    primaryColor: Color,
    highlightColor: Color,
    surfaceColor: Color,
    inkColor: Color,
    textMeasurer: TextMeasurer
) {
    nodes.forEach { node ->
        val isSelected = node.id == selectedId
        val activeColor = if (isSelected) highlightColor else primaryColor

        // Map normalized line endpoints (note: sleeve node sits on right side)
        val sx = if (node.id == "sleeve") {
            (rect.right + 18.dp.toPx()).coerceAtMost(sheetRight - 48.dp.toPx())
        } else {
            rect.left + node.lineStartX * rect.width
        }
        val sy = rect.top + node.lineStartY * rect.height
        val ex = if (node.id == "sleeve") {
            sheetRight
        } else {
            rect.left + node.lineEndX * rect.width
        }
        val ey = rect.top + node.lineEndY * rect.height

        if (isSelected) {
            drawLine(
                color = activeColor,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            // End ticks
            drawCircle(color = activeColor, radius = 3.5.dp.toPx(), center = Offset(sx, sy))
            drawCircle(color = activeColor, radius = 3.5.dp.toPx(), center = Offset(ex, ey))
        }

        val ax = if (node.id == "sleeve") {
            ((rect.right + 18.dp.toPx() + sheetRight) * 0.5f).coerceAtMost(sheetRight - 14.dp.toPx())
        } else {
            rect.left + node.anchorX * rect.width
        }
        val ay = rect.top + node.anchorY * rect.height

        if (isSelected) {
            drawCircle(
                color = activeColor.copy(alpha = 0.24f),
                radius = 15.dp.toPx(),
                center = Offset(ax, ay)
            )
        }
        drawCircle(
            color = surfaceColor,
            radius = if (isSelected) 9.dp.toPx() else 6.5.dp.toPx(),
            center = Offset(ax, ay)
        )
        drawCircle(
            color = activeColor,
            radius = if (isSelected) 9.dp.toPx() else 6.5.dp.toPx(),
            center = Offset(ax, ay),
            style = Stroke(width = if (isSelected) 3.dp.toPx() else 2.dp.toPx())
        )
        if (isSelected) {
            drawCircle(
                color = activeColor,
                radius = 3.5.dp.toPx(),
                center = Offset(ax, ay)
            )
        }
    }
}
