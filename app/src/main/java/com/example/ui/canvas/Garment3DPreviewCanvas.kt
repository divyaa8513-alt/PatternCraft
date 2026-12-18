package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BackOpeningStyle
import com.example.model.BodyMeasurements
import com.example.model.GarmentCategory
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class QuadFace(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val p3: Vec3,
    val baseColor: Color,
    val edgeColor: Color,
    val isGarment: Boolean
)

@Composable
fun Garment3DPreviewCanvas(
    category: GarmentCategory,
    measurements: BodyMeasurements,
    unit: MeasurementUnit,
    neckline: NecklineStyle,
    backOpening: BackOpeningStyle,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var yawDeg by remember { mutableFloatStateOf(24f) }
    var pitchDeg by remember { mutableFloatStateOf(12f) }
    var autoSpin by remember { mutableStateOf(true) }

    LaunchedEffect(autoSpin) {
        while (autoSpin) {
            delay(32)
            yawDeg = (yawDeg + 1.1f) % 360f
        }
    }

    val garmentFabricColor = when (category) {
        GarmentCategory.KURTI -> colorScheme.primary
        GarmentCategory.BLOUSE -> colorScheme.secondary
        GarmentCategory.PALAZZO -> Color(0xFF2B6A6C)
        GarmentCategory.GOWN -> Color(0xFF6B3E5E)
        GarmentCategory.TOP -> Color(0xFF3E638D)
        GarmentCategory.SALWAR -> colorScheme.tertiary
        GarmentCategory.TROUSERS -> Color(0xFF3A4556)
    }

    val mannequinColor = Color(0xFFE3DAC9)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(370.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colorScheme.surface,
                            colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        )
                    )
                )
                .border(1.dp, colorScheme.outline, RoundedCornerShape(16.dp))
                .testTag("garment_3d_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { autoSpin = false }
                        ) { change, dragAmount ->
                            change.consume()
                            yawDeg = (yawDeg + dragAmount.x * 0.45f + 360f) % 360f
                            pitchDeg = (pitchDeg - dragAmount.y * 0.3f).coerceIn(-25f, 38f)
                        }
                    }
            ) {
                val yawRad = (yawDeg * PI / 180.0).toFloat()
                val pitchRad = (pitchDeg * PI / 180.0).toFloat()

                fun project(v: Vec3): Offset {
                    val cy = cos(yawRad)
                    val sy = sin(yawRad)
                    val cp = cos(pitchRad)
                    val sp = sin(pitchRad)

                    val rx = v.x * cy - v.z * sy
                    val rz1 = v.x * sy + v.z * cy
                    val ry = v.y * cp - rz1 * sp
                    val rz = v.y * sp + rz1 * cp

                    val cameraDist = 4.6f
                    val perspective = cameraDist / (cameraDist + rz).coerceAtLeast(1.4f)
                    val scale = size.minDimension * 0.34f * perspective
                    return Offset(
                        x = size.width * 0.5f + rx * scale,
                        y = size.height * 0.48f - ry * scale
                    )
                }

                fun transformZ(v: Vec3): Float {
                    val cy = cos(yawRad)
                    val sy = sin(yawRad)
                    val cp = cos(pitchRad)
                    val sp = sin(pitchRad)
                    val rz1 = v.x * sy + v.z * cy
                    return v.y * sp + rz1 * cp
                }

                // Draw architectural 3D floor turntable grid
                drawTurntableFloor(
                    gridColor = colorScheme.outline.copy(alpha = 0.5f),
                    accentColor = colorScheme.primary.copy(alpha = 0.35f),
                    project = ::project
                )

                val faces = build3DSceneQuads(
                    category = category,
                    m = measurements,
                    neckline = neckline,
                    backOpening = backOpening,
                    mannequinColor = mannequinColor,
                    garmentColor = garmentFabricColor,
                    seamLineColor = colorScheme.onSurface.copy(alpha = 0.32f)
                )

                // Depth sort back-to-front
                val sorted = faces.sortedByDescending { f ->
                    (transformZ(f.p0) + transformZ(f.p1) + transformZ(f.p2) + transformZ(f.p3)) * 0.25f
                }

                val lightDir = Vec3(0.42f, 0.72f, 0.55f)
                sorted.forEach { face ->
                    val a = Vec3(face.p1.x - face.p0.x, face.p1.y - face.p0.y, face.p1.z - face.p0.z)
                    val b = Vec3(face.p3.x - face.p0.x, face.p3.y - face.p0.y, face.p3.z - face.p0.z)
                    val nx = a.y * b.z - a.z * b.y
                    val ny = a.z * b.x - a.x * b.z
                    val nz = a.x * b.y - a.y * b.x
                    val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)

                    // Rotate normal for view shading
                    val cy = cos(yawRad)
                    val sy = sin(yawRad)
                    val rnx = (nx / nLen) * cy - (nz / nLen) * sy
                    val rnz = (nx / nLen) * sy + (nz / nLen) * cy
                    val rny = ny / nLen

                    val dot = (rnx * lightDir.x + rny * lightDir.y + rnz * lightDir.z)
                        .coerceIn(-0.4f, 1f)
                    val shade = (0.68f + dot * 0.32f).coerceIn(0.48f, 1.08f)

                    val shadedColor = Color(
                        red = (face.baseColor.red * shade).coerceIn(0f, 1f),
                        green = (face.baseColor.green * shade).coerceIn(0f, 1f),
                        blue = (face.baseColor.blue * shade).coerceIn(0f, 1f),
                        alpha = if (face.isGarment) 0.94f else 0.96f
                    )

                    val s0 = project(face.p0)
                    val s1 = project(face.p1)
                    val s2 = project(face.p2)
                    val s3 = project(face.p3)

                    val path = Path().apply {
                        moveTo(s0.x, s0.y)
                        lineTo(s1.x, s1.y)
                        lineTo(s2.x, s2.y)
                        lineTo(s3.x, s3.y)
                        close()
                    }
                    drawPath(path, color = shadedColor)
                    drawPath(
                        path,
                        color = face.edgeColor,
                        style = Stroke(width = if (face.isGarment) 0.9.dp.toPx() else 0.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // HUD Overlay: Angle & Drag hint
            Surface(
                color = colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Autorenew,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Drag to orbit · ${yawDeg.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurface
                    )
                }
            }

            // Live Garment Silhouette Badge
            Surface(
                color = colorScheme.primaryContainer.copy(alpha = 0.9f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                val badgeText = if (category.isLowerBodyOnly) {
                    "${category.displayName} · Flare ${unit.format(measurements.bottomFlareCm)}"
                } else {
                    "${neckline.label} · ${backOpening.label}"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Camera preset chips (Front / Side / Back / Auto-Spin)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !autoSpin && (yawDeg < 30f || yawDeg > 330f),
                onClick = {
                    autoSpin = false
                    yawDeg = 0f
                    pitchDeg = 10f
                },
                label = { Text("Front", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = !autoSpin && yawDeg in 70f..110f,
                onClick = {
                    autoSpin = false
                    yawDeg = 90f
                    pitchDeg = 10f
                },
                label = { Text("Side", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = !autoSpin && yawDeg in 160f..200f,
                onClick = {
                    autoSpin = false
                    yawDeg = 180f
                    pitchDeg = 10f
                },
                label = { Text("Back", style = MaterialTheme.typography.labelSmall) }
            )
            FilterChip(
                selected = autoSpin,
                onClick = { autoSpin = !autoSpin },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.RotateRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Spin", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorScheme.primaryContainer,
                    selectedLabelColor = colorScheme.onPrimaryContainer
                )
            )
        }
    }
}

private fun DrawScope.drawTurntableFloor(
    gridColor: Color,
    accentColor: Color,
    project: (Vec3) -> Offset
) {
    val floorY = -1.18f
    val segments = 24
    val radius = 0.88f
    for (i in 0 until segments) {
        val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
        val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
        val p0 = project(Vec3(cos(a0) * radius, floorY, sin(a0) * radius))
        val p1 = project(Vec3(cos(a1) * radius, floorY, sin(a1) * radius))
        drawLine(accentColor, p0, p1, strokeWidth = 1.4.dp.toPx())
    }
    val innerR = 0.48f
    for (i in 0 until segments) {
        val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
        val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
        val p0 = project(Vec3(cos(a0) * innerR, floorY, sin(a0) * innerR))
        val p1 = project(Vec3(cos(a1) * innerR, floorY, sin(a1) * innerR))
        drawLine(gridColor, p0, p1, strokeWidth = 0.9.dp.toPx())
    }
    // Cross axes
    drawLine(gridColor, project(Vec3(-radius, floorY, 0f)), project(Vec3(radius, floorY, 0f)), 0.9.dp.toPx())
    drawLine(gridColor, project(Vec3(0f, floorY, -radius)), project(Vec3(0f, floorY, radius)), 0.9.dp.toPx())
}

private fun build3DSceneQuads(
    category: GarmentCategory,
    m: BodyMeasurements,
    neckline: NecklineStyle,
    backOpening: BackOpeningStyle,
    mannequinColor: Color,
    garmentColor: Color,
    seamLineColor: Color
): List<QuadFace> {
    val faces = mutableListOf<QuadFace>()

    // Scale human ratios cleanly around ~92 cm chest baseline
    val chestR = (m.chestCm / 92.0).toFloat().coerceIn(0.76f, 1.38f) * 0.27f
    val waistR = (m.waistCm / 92.0).toFloat().coerceIn(0.62f, 1.30f) * 0.24f
    val hipR = (m.hipCm / 92.0).toFloat().coerceIn(0.78f, 1.42f) * 0.29f
    val shoulderRx = (m.shoulderCm / 38.0).toFloat().coerceIn(0.8f, 1.3f) * 0.31f

    // Mannequin torso & stand rings: (y, rx, rz)
    val torsoRings = listOf(
        Triple(1.06f, 0.08f, 0.08f),   // neck top
        Triple(0.95f, 0.11f, 0.10f),   // neck base
        Triple(0.84f, shoulderRx, chestR * 0.62f), // shoulders
        Triple(0.62f, chestR, chestR * 0.72f),     // bust/chest
        Triple(0.30f, waistR, waistR * 0.70f),     // waist
        Triple(0.02f, hipR, hipR * 0.76f),         // hip
        Triple(-0.18f, hipR * 0.88f, hipR * 0.68f) // pelvic base
    )
    addLatheRings(
        faces = faces,
        rings = torsoRings,
        slices = 16,
        color = mannequinColor,
        edgeColor = mannequinColor.copy(alpha = 0.45f),
        isGarment = false
    )

    // Mannequin head sphere-ish finial & stand pole
    val standRings = listOf(
        Triple(-0.18f, 0.03f, 0.03f),
        Triple(-1.18f, 0.03f, 0.03f)
    )
    addLatheRings(
        faces = faces,
        rings = standRings,
        slices = 8,
        color = Color(0xFF8C7456),
        edgeColor = Color(0xFF6B563D),
        isGarment = false
    )

    // Mannequin legs (for lower-body or long garments visibility)
    addCylinderLeg(faces, offsetX = -hipR * 0.44f, topY = -0.14f, botY = -1.12f, topR = 0.11f, botR = 0.065f, color = mannequinColor)
    addCylinderLeg(faces, offsetX = hipR * 0.44f, topY = -0.14f, botY = -1.12f, topR = 0.11f, botR = 0.065f, color = mannequinColor)

    // Garment mesh overlay!
    if (category.isLowerBodyOnly) {
        val legLenNorm = (m.fullLengthCm / 100.0).toFloat().coerceIn(0.75f, 1.15f)
        val botY = (0.30f - legLenNorm * 1.42f).coerceIn(-1.16f, -0.55f)
        val flareR = (m.bottomFlareCm / 36.0).toFloat().coerceIn(0.45f, 1.45f) * 0.19f
        val thighR = when (category) {
            GarmentCategory.PALAZZO -> hipR * 0.68f
            GarmentCategory.SALWAR -> hipR * 0.78f
            else -> hipR * 0.56f
        }
        val waistEase = 0.025f
        val hipGarmentRings = listOf(
            Triple(0.32f, waistR + waistEase, (waistR + waistEase) * 0.74f),
            Triple(0.04f, hipR + 0.03f, (hipR + 0.03f) * 0.78f),
            Triple(-0.16f, hipR + 0.025f, (hipR + 0.025f) * 0.75f)
        )
        addLatheRings(faces, hipGarmentRings, 18, garmentColor, seamLineColor, isGarment = true)

        val midKneeR = when (category) {
            GarmentCategory.SALWAR -> thighR * 0.88f
            GarmentCategory.PALAZZO -> (thighR + flareR) * 0.54f
            else -> (thighR + flareR) * 0.52f
        }
        val midY = (-0.16f + botY) * 0.5f
        listOf(-hipR * 0.45f, hipR * 0.45f).forEach { lx ->
            val legRings = listOf(
                Triple(-0.14f, thighR, thighR * 0.9f),
                Triple(midY, midKneeR, midKneeR * 0.9f),
                Triple(botY, flareR, flareR * 0.9f)
            )
            addLatheRings(
                faces = faces,
                rings = legRings,
                slices = 14,
                color = garmentColor,
                edgeColor = seamLineColor,
                isGarment = true,
                offsetX = lx
            )
        }
    } else {
        // Upper garment (Kurti, Blouse, Gown, Top)
        val lenScale = (m.fullLengthCm / 100.0).toFloat().coerceIn(0.34f, 1.48f)
        val bottomY = (0.86f - lenScale * 1.40f).coerceIn(-1.14f, 0.34f)
        val hemRx = when (category) {
            GarmentCategory.BLOUSE -> waistR + 0.02f
            else -> max(hipR + 0.03f, (m.bottomFlareCm / 32.0).toFloat().coerceIn(0.75f, 2.2f) * 0.29f)
        }
        val hemRz = hemRx * 0.82f

        val rings = mutableListOf<Triple<Float, Float, Float>>()
        rings += Triple(0.86f, shoulderRx + 0.015f, chestR * 0.66f + 0.015f)
        rings += Triple(0.62f, chestR + 0.025f, chestR * 0.76f + 0.025f)
        if (category == GarmentCategory.BLOUSE) {
            rings += Triple(bottomY, waistR + 0.02f, waistR * 0.74f + 0.02f)
        } else {
            rings += Triple(0.30f, waistR + 0.028f, waistR * 0.74f + 0.028f)
            if (bottomY < 0.0f) {
                rings += Triple(0.0f, (hipR + 0.035f).coerceAtLeast(waistR + 0.03f), hipR * 0.80f + 0.03f)
            }
            rings += Triple(bottomY, hemRx, hemRz)
        }

        // Build upper garment with carved Front Neckline and Back Opening!
        val slices = 18
        for (r in 0 until rings.size - 1) {
            val (y0, rx0, rz0) = rings[r]
            val (y1, rx1, rz1) = rings[r + 1]
            for (s in 0 until slices) {
                val a0 = (s.toFloat() / slices) * 2f * PI.toFloat()
                val a1 = ((s + 1).toFloat() / slices) * 2f * PI.toFloat()
                val midA = (a0 + a1) * 0.5f

                // Front faces around +Z (sin(a) > 0, angle ~ PI/2), Back around -Z (angle ~ 3*PI/2)
                val isTopRing = r == 0
                val isFrontCenter = sin(midA) > 0.72f
                val isBackCenter = sin(midA) < -0.72f

                var topYAdjusted = y0
                if (isTopRing && isFrontCenter) {
                    val neckDropFactor = when (neckline) {
                        NecklineStyle.V_NECK -> 0.16f
                        NecklineStyle.SWEETHEART -> 0.14f
                        NecklineStyle.SQUARE -> 0.13f
                        NecklineStyle.ROUND -> 0.11f
                        NecklineStyle.BOAT -> 0.07f
                        NecklineStyle.MANDARIN -> -0.04f
                    }
                    topYAdjusted = y0 - neckDropFactor
                }
                if (isTopRing && isBackCenter) {
                    val backDropFactor = when (backOpening) {
                        BackOpeningStyle.DEEP_U_DORI -> 0.20f
                        BackOpeningStyle.KEYHOLE_TIE -> 0.15f
                        BackOpeningStyle.BUTTON_PLACKET -> 0.11f
                        BackOpeningStyle.CENTER_ZIP -> 0.09f
                        BackOpeningStyle.CLOSED -> 0.06f
                    }
                    topYAdjusted = y0 - backDropFactor
                }

                val p0 = Vec3(cos(a0) * rx0, topYAdjusted, sin(a0) * rz0)
                val p1 = Vec3(cos(a1) * rx1, y1, sin(a1) * rz1)
                val p2 = Vec3(cos(a0) * rx1, y1, sin(a0) * rz1)
                val p3 = Vec3(cos(a1) * rx0, topYAdjusted, sin(a1) * rz0)

                val edge = if (isBackCenter && backOpening == BackOpeningStyle.CENTER_ZIP) {
                    Color(0xFFE7C768)
                } else {
                    seamLineColor
                }
                faces += QuadFace(p0, p3, p1, p2, garmentColor, edge, isGarment = true)
            }
        }

        // 3D Sleeves extending down from shoulder
        val sleeveLenNorm = (m.sleeveLengthCm / 60.0).toFloat().coerceIn(0.14f, 0.72f)
        val sleeveDrop = sleeveLenNorm * 0.75f
        val sleeveOut = sleeveLenNorm * 0.26f
        for (side in listOf(-1f, 1f)) {
            val sx = side * shoulderRx
            val sy = 0.80f
            val ex = side * (shoulderRx + sleeveOut)
            val ey = sy - sleeveDrop
            val sRings = listOf(
                Triple(0f, 0.095f, 0.095f),
                Triple(1f, 0.072f, 0.072f)
            )
            val sSlices = 10
            for (s in 0 until sSlices) {
                val a0 = (s.toFloat() / sSlices) * 2f * PI.toFloat()
                val a1 = ((s + 1).toFloat() / sSlices) * 2f * PI.toFloat()
                val r0 = sRings[0].second
                val r1 = sRings[1].second
                val p0 = Vec3(sx + cos(a0) * r0 * 0.5f, sy + sin(a0) * r0, sin(a0) * r0 * 0.6f + cos(a0) * r0 * 0.4f)
                val p3 = Vec3(sx + cos(a1) * r0 * 0.5f, sy + sin(a1) * r0, sin(a1) * r0 * 0.6f + cos(a1) * r0 * 0.4f)
                val p1 = Vec3(ex + cos(a1) * r1 * 0.5f, ey + sin(a1) * r1, sin(a1) * r1 * 0.6f + cos(a1) * r1 * 0.4f)
                val p2 = Vec3(ex + cos(a0) * r1 * 0.5f, ey + sin(a0) * r1, sin(a0) * r1 * 0.6f + cos(a0) * r1 * 0.4f)
                faces += QuadFace(p0, p3, p1, p2, garmentColor, seamLineColor, isGarment = true)
            }
        }
    }

    return faces
}

private fun addLatheRings(
    faces: MutableList<QuadFace>,
    rings: List<Triple<Float, Float, Float>>,
    slices: Int,
    color: Color,
    edgeColor: Color,
    isGarment: Boolean,
    offsetX: Float = 0f
) {
    for (r in 0 until rings.size - 1) {
        val (y0, rx0, rz0) = rings[r]
        val (y1, rx1, rz1) = rings[r + 1]
        for (s in 0 until slices) {
            val a0 = (s.toFloat() / slices) * 2f * PI.toFloat()
            val a1 = ((s + 1).toFloat() / slices) * 2f * PI.toFloat()
            val p0 = Vec3(offsetX + cos(a0) * rx0, y0, sin(a0) * rz0)
            val p3 = Vec3(offsetX + cos(a1) * rx0, y0, sin(a1) * rz0)
            val p1 = Vec3(offsetX + cos(a1) * rx1, y1, sin(a1) * rz1)
            val p2 = Vec3(offsetX + cos(a0) * rx1, y1, sin(a0) * rz1)
            faces += QuadFace(p0, p3, p1, p2, color, edgeColor, isGarment)
        }
    }
}

private fun addCylinderLeg(
    faces: MutableList<QuadFace>,
    offsetX: Float,
    topY: Float,
    botY: Float,
    topR: Float,
    botR: Float,
    color: Color
) {
    addLatheRings(
        faces = faces,
        rings = listOf(
            Triple(topY, topR, topR),
            Triple(botY, botR, botR)
        ),
        slices = 10,
        color = color,
        edgeColor = color.copy(alpha = 0.4f),
        isGarment = false,
        offsetX = offsetX
    )
}
