package com.example

import com.example.data.SampleDesignAnalysisRepository
import com.example.model.BackOpeningStyle
import com.example.model.GarmentCategory
import com.example.model.InstructionStage
import com.example.model.MeasurementField
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle
import com.example.pattern.PatternDraftingEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternDraftingEngineTest {

    @Test
    fun allSevenGarmentsDraftValidNodesAndFourStages() {
        assertEquals(7, GarmentCategory.entries.size)
        GarmentCategory.entries.forEach { category ->
            val pattern = PatternDraftingEngine.draftPattern(
                category = category,
                m = category.defaultMeasurements,
                unit = MeasurementUnit.CM,
                neckline = category.defaultNeckline,
                backOpening = category.defaultBackOpening
            )
            assertTrue("Expected nodes for ${category.displayName}", pattern.nodes.isNotEmpty())
            val guide = PatternDraftingEngine.buildTailoringGuide(
                category = category,
                m = category.defaultMeasurements,
                unit = MeasurementUnit.CM,
                neckline = category.defaultNeckline,
                backOpening = category.defaultBackOpening
            )
            assertEquals(4, guide.stages.size)
            assertEquals(InstructionStage.entries.toList(), guide.stages.map { it.stage })
            assertTrue(guide.fabricMetersStandardWidth > 0.5)
        }
    }

    @Test
    fun measurementUnitConversionAndFormulaMathUpdateCorrectly() {
        val cmValue = 92.0
        val inches = MeasurementUnit.INCHES.fromCm(cmValue)
        assertEquals(36.22, inches, 0.05)

        val updated = GarmentCategory.KURTI.defaultMeasurements.withField(MeasurementField.CHEST, 100.0)
        val pattern = PatternDraftingEngine.draftPattern(
            category = GarmentCategory.KURTI,
            m = updated,
            unit = MeasurementUnit.CM,
            neckline = NecklineStyle.V_NECK,
            backOpening = BackOpeningStyle.KEYHOLE_TIE
        )
        val chestNode = pattern.nodes.first { it.id == "chest" }
        // 100 / 4 + 2.5 ease + 1.5 seam = 29.0 cm
        assertEquals(29.0, chestNode.valueCm, 0.01)
        assertTrue(chestNode.mathBreakdown.contains("29"))
    }

    @Test
    fun sampleDesignRepositoryReturnsClearlyLabeledPlaceholder() = runTest {
        val repo = SampleDesignAnalysisRepository()
        val result = repo.analyzeDesigns(
            category = GarmentCategory.BLOUSE,
            frontImageUri = null,
            backImageUri = null
        )
        assertTrue(result.isSamplePlaceholder)
        assertTrue(result.noticeText.contains("Firebase", ignoreCase = true))
    }

    @Test
    fun extremeMeasurementBoundsNeverThrow() {
        GarmentCategory.entries.forEach { category ->
            var minMeasurements = category.defaultMeasurements
            var maxMeasurements = category.defaultMeasurements
            MeasurementField.entries.forEach { field ->
                minMeasurements = minMeasurements.withField(field, field.minCm)
                maxMeasurements = maxMeasurements.withField(field, field.maxCm)
            }
            NecklineStyle.entries.forEach { neck ->
                BackOpeningStyle.entries.forEach { back ->
                    val minPattern = PatternDraftingEngine.draftPattern(
                        category, minMeasurements, MeasurementUnit.INCHES, neck, back
                    )
                    val maxPattern = PatternDraftingEngine.draftPattern(
                        category, maxMeasurements, MeasurementUnit.CM, neck, back
                    )
                    assertTrue(minPattern.nodes.isNotEmpty())
                    assertTrue(maxPattern.nodes.isNotEmpty())
                }
            }
        }
    }
}
