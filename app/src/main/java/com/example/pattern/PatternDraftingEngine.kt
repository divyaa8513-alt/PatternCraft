package com.example.pattern

import com.example.model.BackOpeningStyle
import com.example.model.BodyMeasurements
import com.example.model.DraftedPattern
import com.example.model.GarmentCategory
import com.example.model.InstructionStage
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle
import com.example.model.PatternNode
import com.example.model.StageSection
import com.example.model.TailoringGuide
import kotlin.math.max
import kotlin.math.roundToInt

object PatternDraftingEngine {

    fun draftPattern(
        category: GarmentCategory,
        m: BodyMeasurements,
        unit: MeasurementUnit,
        neckline: NecklineStyle,
        backOpening: BackOpeningStyle
    ): DraftedPattern {
        return if (category.isLowerBodyOnly) {
            draftLowerGarment(category, m, unit, backOpening)
        } else {
            draftUpperGarment(category, m, unit, neckline, backOpening)
        }
    }

    private fun draftUpperGarment(
        category: GarmentCategory,
        m: BodyMeasurements,
        unit: MeasurementUnit,
        neckline: NecklineStyle,
        backOpening: BackOpeningStyle
    ): DraftedPattern {
        val easeChest = when (category) {
            GarmentCategory.BLOUSE -> 1.25
            GarmentCategory.TOP -> 3.0
            else -> 2.5
        }
        val easeWaist = when (category) {
            GarmentCategory.BLOUSE -> 1.0
            GarmentCategory.TOP -> 3.5
            else -> 2.5
        }
        val easeHip = 2.5
        val seam = category.seamAllowanceCm

        val halfShoulder = m.shoulderCm / 2.0
        val neckWidth = (m.chestCm * neckline.widthFactor).coerceIn(6.5, 11.5)
        val armholeDepth = (m.chestCm / 6.0) + 3.5
        val quarterChestNet = (m.chestCm / 4.0) + easeChest
        val quarterChestCut = quarterChestNet + seam
        val dartAllowance = if (category == GarmentCategory.BLOUSE) 2.5 else 0.0
        val quarterWaistNet = (m.waistCm / 4.0) + easeWaist + dartAllowance
        val quarterWaistCut = quarterWaistNet + seam
        val quarterHipNet = (m.hipCm / 4.0) + easeHip
        val quarterHipCut = quarterHipNet + seam

        val hemWidth = when (category) {
            GarmentCategory.BLOUSE -> quarterWaistCut
            GarmentCategory.TOP -> max(quarterChestCut, m.bottomFlareCm)
            GarmentCategory.KURTI -> max(quarterHipCut, m.bottomFlareCm)
            GarmentCategory.GOWN -> max(quarterHipCut, m.bottomFlareCm)
            else -> quarterHipCut
        }

        val cutLength = m.fullLengthCm + 3.5
        val maxPatternWidth = max(quarterChestCut, hemWidth)

        // Normalized X positions in [0f, 1f] relative to maxPatternWidth
        val nxShoulder = (halfShoulder / maxPatternWidth).toFloat().coerceIn(0.28f, 0.85f)
        val nxNeckMax = (nxShoulder * 0.72f).coerceAtLeast(0.16f)
        val nxNeck = (neckWidth / maxPatternWidth).toFloat().coerceIn(0.14f, nxNeckMax)
        val nxChest = (quarterChestCut / maxPatternWidth).toFloat().coerceIn(0.35f, 1.0f)
        val nxWaist = (quarterWaistCut / maxPatternWidth).toFloat().coerceIn(0.3f, 1.0f)
        val nxHip = (quarterHipCut / maxPatternWidth).toFloat().coerceIn(0.35f, 1.0f)
        val nxHem = (hemWidth / maxPatternWidth).toFloat().coerceIn(0.35f, 1.0f)

        // Normalized Y positions in [0f, 1f] relative to cutLength
        val nyNeck = (neckline.dropCm / cutLength).toFloat().coerceIn(0.06f, 0.38f)
        val nyArmhole = (armholeDepth / cutLength).toFloat().coerceIn(0.16f, 0.56f)
        val waistDistFromTop = if (category == GarmentCategory.BLOUSE) m.fullLengthCm else 37.5
        val nyWaistMin = (nyArmhole + 0.06f).coerceAtMost(0.90f)
        val nyWaist = (waistDistFromTop / cutLength).toFloat().coerceIn(nyWaistMin, 0.96f)
        val nyHipMin = (nyWaist + 0.06f).coerceAtMost(0.84f)
        val nyHip = (56.0 / cutLength).toFloat().coerceIn(nyHipMin, 0.90f)

        val nodes = mutableListOf(
            PatternNode(
                id = "shoulder",
                shortLabel = "Shoulder ${unit.formatNumber(halfShoulder)}",
                segmentTitle = "Half Shoulder Width",
                valueCm = halfShoulder,
                formula = "(Shoulder ÷ 2) + 0.7 cm shoulder seam",
                mathBreakdown = "${unit.format(m.shoulderCm)} ÷ 2 = ${unit.format(halfShoulder)} (add ${unit.format(0.7)} at cap)",
                beginnerTip = "Measure straight across the back from the left shoulder bone tip to the right.",
                anchorX = nxShoulder * 0.55f,
                anchorY = 0.02f,
                lineStartX = 0f,
                lineStartY = 0.02f,
                lineEndX = nxShoulder,
                lineEndY = 0.03f
            ),
            PatternNode(
                id = "neck",
                shortLabel = "Neck ${unit.formatNumber(neckline.dropCm)}",
                segmentTitle = "${neckline.label} Depth & Width",
                valueCm = neckline.dropCm,
                formula = "Width = Chest × ${(neckline.widthFactor * 100).roundToInt()}% | Depth = ${unit.format(neckline.dropCm)}",
                mathBreakdown = "Width: ${unit.format(neckWidth)} across fold · Drop: ${unit.format(neckline.dropCm)} (${backOpening.label} back: ${unit.format(backOpening.backDropCm)})",
                beginnerTip = neckline.finishingMethod,
                anchorX = nxNeck,
                anchorY = nyNeck * 0.7f,
                lineStartX = 0f,
                lineStartY = nyNeck,
                lineEndX = nxNeck,
                lineEndY = 0f
            ),
            PatternNode(
                id = "armhole",
                shortLabel = "Armhole ${unit.formatNumber(armholeDepth)}",
                segmentTitle = "Armhole Depth Drop",
                valueCm = armholeDepth,
                formula = "(Chest ÷ 6) + 3.5 cm",
                mathBreakdown = "${unit.format(m.chestCm)} ÷ 6 + ${unit.format(3.5)} = ${unit.format(armholeDepth)}",
                beginnerTip = "Drop straight down from the shoulder slope before curving smoothly to the chest line.",
                anchorX = nxShoulder,
                anchorY = nyArmhole * 0.55f,
                lineStartX = nxShoulder,
                lineStartY = 0.03f,
                lineEndX = nxShoulder,
                lineEndY = nyArmhole
            ),
            PatternNode(
                id = "chest",
                shortLabel = "Chest ${unit.formatNumber(quarterChestCut)}",
                segmentTitle = "Quarter Chest + Ease + Seam",
                valueCm = quarterChestCut,
                formula = "(Chest ÷ 4) + ${unit.format(easeChest)} ease + ${unit.format(seam)} seam",
                mathBreakdown = "${unit.format(m.chestCm)} ÷ 4 = ${unit.format(m.chestCm / 4.0)} + ${unit.format(easeChest)} ease = ${unit.format(quarterChestNet)} net (+ ${unit.format(seam)} = ${unit.format(quarterChestCut)})",
                beginnerTip = "Mark the net line in chalk and cut along the outer ${unit.format(seam)} seam line.",
                anchorX = nxChest * 0.5f,
                anchorY = nyArmhole,
                lineStartX = 0f,
                lineStartY = nyArmhole,
                lineEndX = nxChest,
                lineEndY = nyArmhole
            ),
            PatternNode(
                id = "waist",
                shortLabel = "Waist ${unit.formatNumber(quarterWaistCut)}",
                segmentTitle = "Quarter Waist + Ease + Seam",
                valueCm = quarterWaistCut,
                formula = "(Waist ÷ 4) + ${unit.format(easeWaist)} ease" +
                    (if (dartAllowance > 0) " + ${unit.format(dartAllowance)} dart" else "") +
                    " + ${unit.format(seam)} seam",
                mathBreakdown = "${unit.format(m.waistCm)} ÷ 4 = ${unit.format(m.waistCm / 4.0)} + ease/dart = ${unit.format(quarterWaistNet)} net (+ ${unit.format(seam)} = ${unit.format(quarterWaistCut)})",
                beginnerTip = if (category == GarmentCategory.BLOUSE) {
                    "Includes ${unit.format(dartAllowance)} intake for a vertical waist dart placed 9 cm from fold."
                } else {
                    "Curves gently inward for flattering shape without pulling."
                },
                anchorX = nxWaist * 0.52f,
                anchorY = nyWaist,
                lineStartX = 0f,
                lineStartY = nyWaist,
                lineEndX = nxWaist,
                lineEndY = nyWaist
            )
        )

        if (category == GarmentCategory.KURTI || category == GarmentCategory.GOWN) {
            nodes += PatternNode(
                id = "hip",
                shortLabel = "Hip ${unit.formatNumber(quarterHipCut)}",
                segmentTitle = "Quarter Hip + Ease + Seam",
                valueCm = quarterHipCut,
                formula = "(Hip ÷ 4) + ${unit.format(easeHip)} ease + ${unit.format(seam)} seam",
                mathBreakdown = "${unit.format(m.hipCm)} ÷ 4 = ${unit.format(m.hipCm / 4.0)} + ${unit.format(easeHip)} = ${unit.format(quarterHipNet)} net (+ ${unit.format(seam)} = ${unit.format(quarterHipCut)})",
                beginnerTip = if (category == GarmentCategory.KURTI) {
                    "Side slits (chaak) begin right at this hip mark!"
                } else {
                    "Gown flare opens out smoothly below the waist/hip line."
                },
                anchorX = nxHip * 0.52f,
                anchorY = nyHip,
                lineStartX = 0f,
                lineStartY = nyHip,
                lineEndX = nxHip,
                lineEndY = nyHip
            )
        }

        if (category != GarmentCategory.BLOUSE) {
            nodes += PatternNode(
                id = "flare",
                shortLabel = "Hem ${unit.formatNumber(hemWidth)}",
                segmentTitle = "Half-Front Hem / Bottom Flare",
                valueCm = hemWidth,
                formula = "max(Hip/4 + ease + seam, Bottom Flare)",
                mathBreakdown = "Drafted hem width from center fold = ${unit.format(hemWidth)} (total sweep ${unit.format(hemWidth * 4.0)})",
                beginnerTip = "Lift the outer hem corner up by 1.5 cm so the side corners never droop.",
                anchorX = nxHem * 0.55f,
                anchorY = 0.96f,
                lineStartX = 0f,
                lineStartY = 0.96f,
                lineEndX = nxHem,
                lineEndY = 0.95f
            )
        }

        nodes += PatternNode(
            id = "length",
            shortLabel = "Len ${unit.formatNumber(cutLength)}",
            segmentTitle = "Full Cut Length (incl. Hem)",
            valueCm = cutLength,
            formula = "Full Length + 1.0 cm shoulder + 2.5 cm bottom hem",
            mathBreakdown = "${unit.format(m.fullLengthCm)} + ${unit.format(3.5)} allowances = ${unit.format(cutLength)}",
            beginnerTip = "Measure vertically down the Center Fold line before cutting.",
            anchorX = 0.04f,
            anchorY = 0.52f,
            lineStartX = 0.02f,
            lineStartY = 0f,
            lineEndX = 0.02f,
            lineEndY = 1f
        )

        val sleeveCapHeight = (m.chestCm / 12.0) + 3.0
        val sleeveHalfWidth = (m.chestCm / 6.0) + 3.5
        nodes += PatternNode(
            id = "sleeve",
            shortLabel = "Sleeve ${unit.formatNumber(m.sleeveLengthCm)}",
            segmentTitle = "Sleeve Block (Cut 2 on Fold)",
            valueCm = m.sleeveLengthCm + 2.5,
            formula = "Cap Height = Chest ÷ 12 + 3 cm · Length + 2.5 cm cuff",
            mathBreakdown = "Cap: ${unit.format(sleeveCapHeight)} · Half-Armhole Width: ${unit.format(sleeveHalfWidth)} · Cut Length: ${unit.format(m.sleeveLengthCm + 2.5)}",
            beginnerTip = "Match the top center notch of the sleeve cap directly to the shoulder seam.",
            anchorX = 0.88f,
            anchorY = 0.25f,
            lineStartX = 0.82f,
            lineStartY = 0.08f,
            lineEndX = 0.96f,
            lineEndY = 0.36f
        )

        return DraftedPattern(
            category = category,
            unit = unit,
            foldLabel = "CUT ON FOLD (CENTER FRONT / BACK)",
            pieceTitle = "${category.displayName} Bodice & Skirt Block (1/4 Pattern)",
            secondaryPieceTitle = "Sleeve Block (${unit.format(m.sleeveLengthCm)})",
            patternWidthCm = maxPatternWidth,
            patternLengthCm = cutLength,
            nodes = nodes,
            keyMetrics = listOf(
                "Quarter Chest" to unit.format(quarterChestCut),
                "Quarter Waist" to unit.format(quarterWaistCut),
                "Neck Drop" to unit.format(neckline.dropCm),
                "Cut Length" to unit.format(cutLength)
            )
        )
    }

    private fun draftLowerGarment(
        category: GarmentCategory,
        m: BodyMeasurements,
        unit: MeasurementUnit,
        backOpening: BackOpeningStyle
    ): DraftedPattern {
        val seam = category.seamAllowanceCm
        val waistEase = when (category) {
            GarmentCategory.PALAZZO -> 6.0
            GarmentCategory.SALWAR -> 12.0
            else -> 2.0
        }
        val hipEase = when (category) {
            GarmentCategory.PALAZZO -> 5.0
            GarmentCategory.SALWAR -> 9.0
            else -> 2.5
        }
        val quarterWaist = (m.waistCm / 4.0) + waistEase + seam
        val quarterHip = (m.hipCm / 4.0) + hipEase + seam
        val crotchDepth = (m.hipCm / 4.0) + when (category) {
            GarmentCategory.SALWAR -> 7.0
            GarmentCategory.PALAZZO -> 5.5
            else -> 4.0
        }
        val crotchExtension = (m.hipCm / 12.0) + 1.0
        val thighWidth = quarterHip + crotchExtension
        val hemOpening = max(14.0, m.bottomFlareCm + seam)
        val beltHeight = if (category == GarmentCategory.TROUSERS) 4.0 else 5.0
        val legCutLength = (m.fullLengthCm - beltHeight) + 3.5

        val maxW = max(thighWidth, hemOpening)
        val nxHip = (quarterHip / maxW).toFloat().coerceIn(0.45f, 0.88f)
        val nxWaist = (quarterWaist / maxW).toFloat().coerceIn(0.4f, nxHip)
        val nxThigh = (thighWidth / maxW).toFloat().coerceIn(nxHip, 1.0f)
        val nxHem = (hemOpening / maxW).toFloat().coerceIn(0.32f, 1.0f)
        val nyCrotch = (crotchDepth / legCutLength).toFloat().coerceIn(0.22f, 0.42f)

        val nodes = listOf(
            PatternNode(
                id = "waist_band",
                shortLabel = "Waist ${unit.formatNumber(quarterWaist)}",
                segmentTitle = "Quarter Waist + Gather / Ease",
                valueCm = quarterWaist,
                formula = "(Waist ÷ 4) + ${unit.format(waistEase)} ease + ${unit.format(seam)} seam",
                mathBreakdown = "${unit.format(m.waistCm)} ÷ 4 = ${unit.format(m.waistCm / 4.0)} + ${unit.format(waistEase)} = ${unit.format(quarterWaist)}",
                beginnerTip = if (category == GarmentCategory.TROUSERS) {
                    "Includes ${backOpening.label} closure allowance and contoured waistband."
                } else {
                    "Extra ease allows comfortable elastic casing or drawstring pleats."
                },
                anchorX = nxWaist * 0.5f,
                anchorY = 0.03f,
                lineStartX = 0f,
                lineStartY = 0.03f,
                lineEndX = nxWaist,
                lineEndY = 0.03f
            ),
            PatternNode(
                id = "hip_seat",
                shortLabel = "Hip ${unit.formatNumber(quarterHip)}",
                segmentTitle = "Quarter Hip Seat Width",
                valueCm = quarterHip,
                formula = "(Hip ÷ 4) + ${unit.format(hipEase)} ease + ${unit.format(seam)} seam",
                mathBreakdown = "${unit.format(m.hipCm)} ÷ 4 = ${unit.format(m.hipCm / 4.0)} + ${unit.format(hipEase)} + ${unit.format(seam)} = ${unit.format(quarterHip)}",
                beginnerTip = "Check that hip width comfortably clears the widest seat measurement.",
                anchorX = nxHip * 0.5f,
                anchorY = nyCrotch * 0.6f,
                lineStartX = 0f,
                lineStartY = nyCrotch * 0.6f,
                lineEndX = nxHip,
                lineEndY = nyCrotch * 0.6f
            ),
            PatternNode(
                id = "crotch_depth",
                shortLabel = "Crotch ${unit.formatNumber(crotchDepth)}",
                segmentTitle = "Crotch Depth & Curve Extension",
                valueCm = crotchDepth,
                formula = "Depth = (Hip ÷ 4) + ease · Extension = (Hip ÷ 12) + 1 cm",
                mathBreakdown = "Depth: ${unit.format(crotchDepth)} down from waist · Fork extension: ${unit.format(crotchExtension)} (Total thigh ${unit.format(thighWidth)})",
                beginnerTip = "Round the crotch corner smoothly using a French curve or dinner plate edge.",
                anchorX = nxThigh * 0.88f,
                anchorY = nyCrotch,
                lineStartX = 0f,
                lineStartY = nyCrotch,
                lineEndX = nxThigh,
                lineEndY = nyCrotch
            ),
            PatternNode(
                id = "bottom_flare",
                shortLabel = "Hem ${unit.formatNumber(hemOpening)}",
                segmentTitle = "Leg Hem Opening + Seam",
                valueCm = hemOpening,
                formula = "Bottom Flare + ${unit.format(seam)} seam allowance",
                mathBreakdown = "${unit.format(m.bottomFlareCm)} + ${unit.format(seam)} = ${unit.format(hemOpening)} (full ankle circumference ${unit.format(m.bottomFlareCm * 2)})",
                beginnerTip = if (category == GarmentCategory.SALWAR) {
                    "Reinforce the salwar mohri (ankle cuff) with stiff buckram/canvas before topstitching."
                } else {
                    "Double-fold 2.5 cm bottom hem for crisp drape."
                },
                anchorX = nxHem * 0.5f,
                anchorY = 0.96f,
                lineStartX = 0f,
                lineStartY = 0.96f,
                lineEndX = nxHem,
                lineEndY = 0.96f
            ),
            PatternNode(
                id = "full_length",
                shortLabel = "Len ${unit.formatNumber(legCutLength)}",
                segmentTitle = "Outseam Leg Cut Length",
                valueCm = legCutLength,
                formula = "(Full Length − Waistband ${unit.format(beltHeight)}) + 3.5 cm hem/seam",
                mathBreakdown = "${unit.format(m.fullLengthCm)} − ${unit.format(beltHeight)} + ${unit.format(3.5)} = ${unit.format(legCutLength)}",
                beginnerTip = "Cut 2 mirrored front panels and 2 mirrored back panels (or 2 folded legs for Palazzo).",
                anchorX = 0.04f,
                anchorY = 0.55f,
                lineStartX = 0.02f,
                lineStartY = 0f,
                lineEndX = 0.02f,
                lineEndY = 1f
            )
        )

        return DraftedPattern(
            category = category,
            unit = unit,
            foldLabel = "OUTSEAM GRAINLINE (CUT 2 PAIRS)",
            pieceTitle = "${category.displayName} Leg Panel Block",
            secondaryPieceTitle = "Waistband / Elastic Casing (${unit.format(beltHeight)} tall)",
            patternWidthCm = maxW,
            patternLengthCm = legCutLength,
            nodes = nodes,
            keyMetrics = listOf(
                "Quarter Waist" to unit.format(quarterWaist),
                "Crotch Depth" to unit.format(crotchDepth),
                "Thigh Width" to unit.format(thighWidth),
                "Leg Length" to unit.format(legCutLength)
            )
        )
    }

    fun buildTailoringGuide(
        category: GarmentCategory,
        m: BodyMeasurements,
        unit: MeasurementUnit,
        neckline: NecklineStyle,
        backOpening: BackOpeningStyle
    ): TailoringGuide {
        val pattern = draftPattern(category, m, unit, neckline, backOpening)

        val stdMeters = when (category) {
            GarmentCategory.KURTI -> ((m.fullLengthCm * 2 + m.sleeveLengthCm + 25.0) / 100.0)
            GarmentCategory.BLOUSE -> ((m.fullLengthCm * 2 + m.sleeveLengthCm + 20.0) / 100.0).coerceAtLeast(0.9)
            GarmentCategory.PALAZZO -> ((m.fullLengthCm * 2 + 25.0) / 100.0)
            GarmentCategory.GOWN -> ((m.fullLengthCm * 2 + m.sleeveLengthCm + 60.0) / 100.0)
            GarmentCategory.TOP -> ((m.fullLengthCm * 2 + m.sleeveLengthCm + 20.0) / 100.0)
            GarmentCategory.SALWAR -> ((m.fullLengthCm * 2 + 40.0) / 100.0)
            GarmentCategory.TROUSERS -> ((m.fullLengthCm * 2 + 25.0) / 100.0)
        }
        val roundStd = ((stdMeters * 10.0).roundToInt() / 10.0).coerceAtLeast(0.9)
        val roundWide = (((stdMeters * 0.78) * 10.0).roundToInt() / 10.0).coerceAtLeast(0.8)

        val tools = buildList {
            add("Tailor's measuring tape & L-square ruler")
            add("Brown kraft / pattern drafting paper & French curve")
            add("Tailor's chalk, fabric shears & glass-head pins")
            add("Matching thread & universal needle (size 80/12)")
            if (!category.isLowerBodyOnly) add("Lightweight fusible interfacing for ${neckline.label}")
            if (backOpening == BackOpeningStyle.CENTER_ZIP) add("Concealed invisible zipper (35–45 cm)")
            if (backOpening == BackOpeningStyle.BUTTON_PLACKET || backOpening == BackOpeningStyle.KEYHOLE_TIE) {
                add("1 decorative button & bias cord loop")
            }
            if (category == GarmentCategory.PALAZZO || category == GarmentCategory.SALWAR) {
                add("3.8 cm wide woven waist elastic")
            }
        }

        val prepSteps = listOf(
            "Pre-wash and steam-press your fabric so shrinkage happens before cutting—not after sewing.",
            "Estimated fabric needed: $roundStd m on standard 44\" (112 cm) fabric, or $roundWide m on wide 60\" (150 cm) fabric.",
            "Lay fabric flat on a table and align the selvedge edges evenly so the grainline stays straight.",
            if (category.isLowerBodyOnly) {
                "Double-check your Waist (${unit.format(m.waistCm)}), Hip (${unit.format(m.hipCm)}), and Full Length (${unit.format(m.fullLengthCm)}) before drafting."
            } else {
                "Double-check your Chest (${unit.format(m.chestCm)}), Shoulder (${unit.format(m.shoulderCm)}), and Neckline (${neckline.label}) measurements."
            }
        )

        val draftSteps = pattern.nodes.mapIndexed { idx, node ->
            "${node.segmentTitle}: ${node.mathBreakdown}."
        } + if (!category.isLowerBodyOnly) {
            "Trace the front ${neckline.label} (${unit.format(neckline.dropCm)} drop) and separate back ${backOpening.label} (${unit.format(backOpening.backDropCm)} drop) on separate paper sheets or folded tissue."
        } else {
            "Draft the waistband/elastic strip separately using Waist + ease and ${unit.format(5.0)} height."
        }

        val cuttingSteps = if (category.isLowerBodyOnly) {
            listOf(
                "Fold your pressed fabric lengthwise with right sides facing together.",
                "Pin the drafted leg block parallel to the selvedge grainline—check top and bottom distances from the edge are identical.",
                "Cut 2 front panels and 2 back panels (adding 2.5 cm extra rise at the center-back waist for comfortable sitting).",
                "Clip tiny 0.5 cm notches at the waist center, hip line, and hem fold marks so panels align effortlessly."
            )
        } else {
            listOf(
                "Fold fabric in half lengthwise (right sides together) so the center fold sits squarely on your left.",
                "Align the 'CUT ON FOLD' edge of your pattern directly onto the fabric fold—never cut along the fold edge!",
                "Cut the Front panel with ${neckline.label} cutout and the Back panel with ${backOpening.label} depth.",
                "Fold remaining fabric into 4 layers to cut 2 mirrored Sleeve blocks (${unit.format(m.sleeveLengthCm)} length) and mark front armhole scoop.",
                "Cut matching bias strips or interfaced neck facings for clean interior edges."
            )
        }

        val stitchSteps = if (category.isLowerBodyOnly) {
            listOf(
                "With right sides together, sew the front crotch seam and back crotch seam separately using a ${unit.format(category.seamAllowanceCm)} allowance.",
                "Pin and stitch both outer side seams from waist to hem; press seams flat open with a warm iron.",
                if (backOpening == BackOpeningStyle.CENTER_ZIP && category == GarmentCategory.TROUSERS) {
                    "Insert the concealed zipper along the left/center-back seam before closing the contoured waistband."
                } else {
                    "Fold the top waistband casing, stitch leaving a 4 cm opening, thread elastic through, overlap ends by 2.5 cm, and close the gap."
                },
                "Pin and sew the continuous inseam from left ankle, across the crotch intersection, down to the right ankle.",
                "Double-fold bottom hem (${unit.format(m.bottomFlareCm)} half opening) and topstitch neatly."
            )
        } else {
            listOf(
                "Stay-stitch the neckline curves 0.5 cm inside the seam line so bias edges never stretch out.",
                "Front Neckline (${neckline.label}): ${neckline.finishingMethod}. Understitch the facing so it rolls cleanly inward.",
                "Back Opening (${backOpening.label}): ${backOpening.constructionNote}.",
                "Join Front and Back shoulder seams right sides together, pressing seam allowances toward the back.",
                "Ease and pin the Sleeve caps into the open armholes matching center notch to shoulder seam; stitch with ${unit.format(1.2)} allowance.",
                "Sew continuous side seams from sleeve cuff, past underarm, down to " +
                    (if (category == GarmentCategory.KURTI) "your Hip mark (leave lower side slits open and double-fold neatly)." else "the bottom hem."),
                "Finish bottom hem with a crisp double fold and give the completed ${category.displayName} a final steam press."
            )
        }

        return TailoringGuide(
            fabricMetersStandardWidth = roundStd,
            fabricMetersWideWidth = roundWide,
            toolsNeeded = tools,
            stages = listOf(
                StageSection(
                    stage = InstructionStage.FABRIC_PREP,
                    summary = "Need $roundStd m (44\" wide) or $roundWide m (60\" wide)",
                    steps = prepSteps
                ),
                StageSection(
                    stage = InstructionStage.PAPER_DRAFTING,
                    summary = "${draftSteps.size} measured grid steps in ${unit.symbol}",
                    steps = draftSteps
                ),
                StageSection(
                    stage = InstructionStage.CUTTING_GUIDE,
                    summary = "Grainline & seam allowance (${unit.format(category.seamAllowanceCm)})",
                    steps = cuttingSteps
                ),
                StageSection(
                    stage = InstructionStage.STITCHING_PROCEDURE,
                    summary = "${neckline.label} + ${backOpening.label}",
                    steps = stitchSteps
                )
            )
        )
    }
}
