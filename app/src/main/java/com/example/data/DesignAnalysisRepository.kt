package com.example.data

import android.net.Uri
import com.example.model.BackOpeningStyle
import com.example.model.GarmentCategory
import com.example.model.NecklineStyle
import kotlinx.coroutines.delay

data class DesignAnalysisResult(
    val detectedNeckline: NecklineStyle,
    val detectedBackOpening: BackOpeningStyle,
    val styleSummary: String,
    val adaptationNotes: List<String>,
    val isSamplePlaceholder: Boolean = true,
    val noticeText: String = "Sample design adaptation shown — automatic AI photo analysis requires Firebase."
)

interface DesignAnalysisRepository {
    suspend fun analyzeDesigns(
        category: GarmentCategory,
        frontImageUri: Uri?,
        backImageUri: Uri?
    ): DesignAnalysisResult
}

/**
 * Local placeholder implementation used when Firebase AI Logic is not enabled.
 * Provides clearly labeled sample adaptations mapped to the uploaded slots and garment type.
 */
class SampleDesignAnalysisRepository : DesignAnalysisRepository {
    override suspend fun analyzeDesigns(
        category: GarmentCategory,
        frontImageUri: Uri?,
        backImageUri: Uri?
    ): DesignAnalysisResult {
        delay(350)
        val hasFront = frontImageUri != null
        val hasBack = backImageUri != null

        val sampleNeckline = when (category) {
            GarmentCategory.BLOUSE -> if (hasFront) NecklineStyle.SWEETHEART else category.defaultNeckline
            GarmentCategory.KURTI -> if (hasFront) NecklineStyle.V_NECK else category.defaultNeckline
            GarmentCategory.GOWN -> if (hasFront) NecklineStyle.SQUARE else category.defaultNeckline
            GarmentCategory.TOP -> if (hasFront) NecklineStyle.BOAT else category.defaultNeckline
            else -> category.defaultNeckline
        }

        val sampleBack = when (category) {
            GarmentCategory.BLOUSE -> if (hasBack) BackOpeningStyle.DEEP_U_DORI else category.defaultBackOpening
            GarmentCategory.KURTI -> if (hasBack) BackOpeningStyle.KEYHOLE_TIE else category.defaultBackOpening
            GarmentCategory.GOWN -> if (hasBack) BackOpeningStyle.CENTER_ZIP else category.defaultBackOpening
            GarmentCategory.TOP -> if (hasBack) BackOpeningStyle.BUTTON_PLACKET else category.defaultBackOpening
            else -> category.defaultBackOpening
        }

        val notes = buildList {
            if (hasFront && !category.isLowerBodyOnly) {
                add("Front preview adapted to ${sampleNeckline.label} (${sampleNeckline.dropCm} cm drop) using ${sampleNeckline.finishingMethod.lowercase()}.")
            } else if (hasFront) {
                add("Front silhouette adapted with balanced rise and clean front waistband contour.")
            }
            if (hasBack) {
                add("Back preview adapted to ${sampleBack.label}: ${sampleBack.constructionNote}.")
            }
            add("You can also tap the Neckline or Back Opening chips below to fine-tune the pattern cutout manually.")
        }

        val summary = when {
            hasFront && hasBack -> "Sample Adaptation: ${sampleNeckline.label} + ${sampleBack.label}"
            hasFront -> "Sample Front Adaptation: ${sampleNeckline.label}"
            hasBack -> "Sample Back Adaptation: ${sampleBack.label}"
            else -> "Default ${category.displayName} Cut"
        }

        return DesignAnalysisResult(
            detectedNeckline = sampleNeckline,
            detectedBackOpening = sampleBack,
            styleSummary = summary,
            adaptationNotes = notes,
            isSamplePlaceholder = true,
            noticeText = "Sample design adaptation shown — automatic AI photo analysis requires Firebase."
        )
    }
}
