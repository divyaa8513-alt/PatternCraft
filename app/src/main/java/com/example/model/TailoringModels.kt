package com.example.model

import kotlin.math.roundToInt

enum class MeasurementUnit(val symbol: String, val label: String) {
    CM("cm", "Centimeters (cm)"),
    INCHES("in", "Inches (in)");

    fun fromCm(cm: Double): Double = when (this) {
        CM -> cm
        INCHES -> cm / 2.54
    }

    fun toCm(value: Double): Double = when (this) {
        CM -> value
        INCHES -> value * 2.54
    }

    fun stepCm(): Double = when (this) {
        CM -> 0.5
        INCHES -> 0.25 * 2.54
    }

    fun format(cm: Double, decimals: Int = 1): String {
        val converted = fromCm(cm)
        val factor = if (decimals == 2) 100.0 else 10.0
        val rounded = (converted * factor).roundToInt() / factor
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toInt()} $symbol"
        } else {
            "$rounded $symbol"
        }
    }

    fun formatNumber(cm: Double): String {
        val converted = fromCm(cm)
        val rounded = (converted * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }
}

enum class MeasurementField(
    val label: String,
    val shortHint: String,
    val minCm: Double,
    val maxCm: Double
) {
    CHEST("Chest / Bust", "Around fullest part", 65.0, 145.0),
    WAIST("Waist", "Natural narrowest waist", 50.0, 135.0),
    HIP("Hip", "Around fullest seat", 70.0, 155.0),
    SHOULDER("Shoulder", "Bone to bone across back", 30.0, 56.0),
    FULL_LENGTH("Full Length", "Top shoulder or waist down", 32.0, 160.0),
    BOTTOM_FLARE("Bottom Flare", "Half hem / ankle opening", 15.0, 110.0),
    SLEEVE_LENGTH("Sleeve Length", "Shoulder cap to cuff", 10.0, 68.0)
}

enum class GarmentCategory(
    val displayName: String,
    val subtitle: String,
    val isLowerBodyOnly: Boolean,
    val requiredFields: List<MeasurementField>,
    val defaultMeasurements: BodyMeasurements,
    val defaultNeckline: NecklineStyle,
    val defaultBackOpening: BackOpeningStyle,
    val seamAllowanceCm: Double = 1.5
) {
    KURTI(
        displayName = "Kurti",
        subtitle = "Straight or flared tunic with side slits",
        isLowerBodyOnly = false,
        requiredFields = listOf(
            MeasurementField.CHEST,
            MeasurementField.WAIST,
            MeasurementField.HIP,
            MeasurementField.SHOULDER,
            MeasurementField.FULL_LENGTH,
            MeasurementField.BOTTOM_FLARE,
            MeasurementField.SLEEVE_LENGTH
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 92.0,
            waistCm = 76.0,
            hipCm = 98.0,
            shoulderCm = 38.0,
            fullLengthCm = 102.0,
            bottomFlareCm = 30.0,
            sleeveLengthCm = 42.0
        ),
        defaultNeckline = NecklineStyle.ROUND,
        defaultBackOpening = BackOpeningStyle.KEYHOLE_TIE
    ),
    BLOUSE(
        displayName = "Blouse",
        subtitle = "Cropped fitted saree or lehenga bodice",
        isLowerBodyOnly = false,
        requiredFields = listOf(
            MeasurementField.CHEST,
            MeasurementField.WAIST,
            MeasurementField.SHOULDER,
            MeasurementField.FULL_LENGTH,
            MeasurementField.SLEEVE_LENGTH
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 90.0,
            waistCm = 74.0,
            hipCm = 94.0,
            shoulderCm = 37.0,
            fullLengthCm = 38.0,
            bottomFlareCm = 21.0,
            sleeveLengthCm = 24.0
        ),
        defaultNeckline = NecklineStyle.SWEETHEART,
        defaultBackOpening = BackOpeningStyle.DEEP_U_DORI
    ),
    PALAZZO(
        displayName = "Palazzo",
        subtitle = "Wide-leg flowy high-waist trousers",
        isLowerBodyOnly = true,
        requiredFields = listOf(
            MeasurementField.WAIST,
            MeasurementField.HIP,
            MeasurementField.FULL_LENGTH,
            MeasurementField.BOTTOM_FLARE
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 90.0,
            waistCm = 76.0,
            hipCm = 98.0,
            shoulderCm = 38.0,
            fullLengthCm = 98.0,
            bottomFlareCm = 36.0,
            sleeveLengthCm = 20.0
        ),
        defaultNeckline = NecklineStyle.ROUND,
        defaultBackOpening = BackOpeningStyle.CLOSED
    ),
    GOWN(
        displayName = "Gown",
        subtitle = "Bodice with full floor-sweeping flare",
        isLowerBodyOnly = false,
        requiredFields = listOf(
            MeasurementField.CHEST,
            MeasurementField.WAIST,
            MeasurementField.HIP,
            MeasurementField.SHOULDER,
            MeasurementField.FULL_LENGTH,
            MeasurementField.BOTTOM_FLARE,
            MeasurementField.SLEEVE_LENGTH
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 92.0,
            waistCm = 74.0,
            hipCm = 98.0,
            shoulderCm = 38.0,
            fullLengthCm = 138.0,
            bottomFlareCm = 64.0,
            sleeveLengthCm = 52.0
        ),
        defaultNeckline = NecklineStyle.V_NECK,
        defaultBackOpening = BackOpeningStyle.CENTER_ZIP
    ),
    TOP(
        displayName = "Top",
        subtitle = "Everyday casual tunic or boxy tee",
        isLowerBodyOnly = false,
        requiredFields = listOf(
            MeasurementField.CHEST,
            MeasurementField.WAIST,
            MeasurementField.SHOULDER,
            MeasurementField.FULL_LENGTH,
            MeasurementField.BOTTOM_FLARE,
            MeasurementField.SLEEVE_LENGTH
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 90.0,
            waistCm = 76.0,
            hipCm = 96.0,
            shoulderCm = 38.0,
            fullLengthCm = 62.0,
            bottomFlareCm = 28.0,
            sleeveLengthCm = 22.0
        ),
        defaultNeckline = NecklineStyle.BOAT,
        defaultBackOpening = BackOpeningStyle.BUTTON_PLACKET
    ),
    SALWAR(
        displayName = "Salwar",
        subtitle = "Pleated relaxed trouser with tapered ankle",
        isLowerBodyOnly = true,
        requiredFields = listOf(
            MeasurementField.WAIST,
            MeasurementField.HIP,
            MeasurementField.FULL_LENGTH,
            MeasurementField.BOTTOM_FLARE
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 92.0,
            waistCm = 78.0,
            hipCm = 100.0,
            shoulderCm = 38.0,
            fullLengthCm = 100.0,
            bottomFlareCm = 18.0,
            sleeveLengthCm = 20.0
        ),
        defaultNeckline = NecklineStyle.ROUND,
        defaultBackOpening = BackOpeningStyle.CLOSED
    ),
    TROUSERS(
        displayName = "Trousers",
        subtitle = "Tailored straight-cut ankle pants",
        isLowerBodyOnly = true,
        requiredFields = listOf(
            MeasurementField.WAIST,
            MeasurementField.HIP,
            MeasurementField.FULL_LENGTH,
            MeasurementField.BOTTOM_FLARE
        ),
        defaultMeasurements = BodyMeasurements(
            chestCm = 92.0,
            waistCm = 76.0,
            hipCm = 98.0,
            shoulderCm = 38.0,
            fullLengthCm = 96.0,
            bottomFlareCm = 20.0,
            sleeveLengthCm = 20.0
        ),
        defaultNeckline = NecklineStyle.ROUND,
        defaultBackOpening = BackOpeningStyle.CENTER_ZIP
    )
}

data class BodyMeasurements(
    val chestCm: Double,
    val waistCm: Double,
    val hipCm: Double,
    val shoulderCm: Double,
    val fullLengthCm: Double,
    val bottomFlareCm: Double,
    val sleeveLengthCm: Double
) {
    fun get(field: MeasurementField): Double = when (field) {
        MeasurementField.CHEST -> chestCm
        MeasurementField.WAIST -> waistCm
        MeasurementField.HIP -> hipCm
        MeasurementField.SHOULDER -> shoulderCm
        MeasurementField.FULL_LENGTH -> fullLengthCm
        MeasurementField.BOTTOM_FLARE -> bottomFlareCm
        MeasurementField.SLEEVE_LENGTH -> sleeveLengthCm
    }

    fun withField(field: MeasurementField, cmValue: Double): BodyMeasurements {
        val clamped = cmValue.coerceIn(field.minCm, field.maxCm)
        return when (field) {
            MeasurementField.CHEST -> copy(chestCm = clamped)
            MeasurementField.WAIST -> copy(waistCm = clamped)
            MeasurementField.HIP -> copy(hipCm = clamped)
            MeasurementField.SHOULDER -> copy(shoulderCm = clamped)
            MeasurementField.FULL_LENGTH -> copy(fullLengthCm = clamped)
            MeasurementField.BOTTOM_FLARE -> copy(bottomFlareCm = clamped)
            MeasurementField.SLEEVE_LENGTH -> copy(sleeveLengthCm = clamped)
        }
    }
}

enum class NecklineStyle(
    val label: String,
    val widthFactor: Double,
    val dropCm: Double,
    val finishingMethod: String
) {
    ROUND("Round Neck", 0.16, 15.0, "Bias binding strip or shaped front neck facing"),
    V_NECK("V-Neck", 0.17, 19.0, "Shaped V-facing with pivot stitch & center clip"),
    BOAT("Boat Neck", 0.23, 9.5, "Wide bias facing eased carefully at shoulder seams"),
    SQUARE("Square Neck", 0.17, 16.5, "Fused interfacing facing with clipped inner corners"),
    SWEETHEART("Sweetheart", 0.17, 18.0, "Interfaced shaped facing with notched center curve"),
    MANDARIN("Mandarin Collar", 0.15, 8.5, "2-piece interfaced stand collar with front slit")
}

enum class BackOpeningStyle(
    val label: String,
    val backDropCm: Double,
    val constructionNote: String
) {
    CLOSED("Closed Pull-On", 7.5, "Cut back on fold with shallow 7.5 cm neck curve"),
    KEYHOLE_TIE("Keyhole + Tie", 16.0, "Teardrop back cutout finished with bias loop & button/tie"),
    DEEP_U_DORI("Deep U + Dori", 22.0, "Deep U-back stabilized with shoulder dori tie cords"),
    CENTER_ZIP("Concealed Zip", 11.0, "Add 2 cm center-back zip allowance; insert invisible zipper"),
    BUTTON_PLACKET("Button Placket", 13.0, "6 cm center-back slit bound with bias loop & button")
}

data class PatternPoint(val x: Float, val y: Float)

data class PatternNode(
    val id: String,
    val shortLabel: String,
    val segmentTitle: String,
    val valueCm: Double,
    val formula: String,
    val mathBreakdown: String,
    val beginnerTip: String,
    val anchorX: Float,
    val anchorY: Float,
    val lineStartX: Float,
    val lineStartY: Float,
    val lineEndX: Float,
    val lineEndY: Float
)

data class DraftedPattern(
    val category: GarmentCategory,
    val unit: MeasurementUnit,
    val foldLabel: String,
    val pieceTitle: String,
    val secondaryPieceTitle: String?,
    val patternWidthCm: Double,
    val patternLengthCm: Double,
    val nodes: List<PatternNode>,
    val keyMetrics: List<Pair<String, String>>
)

enum class InstructionStage(val title: String, val badge: String) {
    FABRIC_PREP("1. Fabric Requirement & Prep", "PREP"),
    PAPER_DRAFTING("2. Paper Drafting Steps", "DRAFT"),
    CUTTING_GUIDE("3. Cutting Guide", "CUT"),
    STITCHING_PROCEDURE("4. Stitching Procedure", "STITCH")
}

data class StageSection(
    val stage: InstructionStage,
    val summary: String,
    val steps: List<String>
)

data class TailoringGuide(
    val fabricMetersStandardWidth: Double,
    val fabricMetersWideWidth: Double,
    val toolsNeeded: List<String>,
    val stages: List<StageSection>
)
