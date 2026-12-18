package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DesignAnalysisRepository
import com.example.data.DesignAnalysisResult
import com.example.data.SampleDesignAnalysisRepository
import com.example.model.BackOpeningStyle
import com.example.model.BodyMeasurements
import com.example.model.DraftedPattern
import com.example.model.GarmentCategory
import com.example.model.InstructionStage
import com.example.model.MeasurementField
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle
import com.example.model.TailoringGuide
import com.example.pattern.PatternDraftingEngine
import com.example.pdf.PdfExportResult
import com.example.pdf.PdfGuideExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CanvasViewMode {
    MODE_2D,
    MODE_3D
}

sealed interface PdfExportUiState {
    data object Idle : PdfExportUiState
    data object Exporting : PdfExportUiState
    data class Success(val result: PdfExportResult) : PdfExportUiState
    data class Error(val message: String) : PdfExportUiState
}

data class PatternStudioUiState(
    val selectedCategory: GarmentCategory = GarmentCategory.KURTI,
    val unit: MeasurementUnit = MeasurementUnit.CM,
    val measurements: BodyMeasurements = GarmentCategory.KURTI.defaultMeasurements,
    val neckline: NecklineStyle = GarmentCategory.KURTI.defaultNeckline,
    val backOpening: BackOpeningStyle = GarmentCategory.KURTI.defaultBackOpening,
    val frontDesignUri: Uri? = null,
    val backDesignUri: Uri? = null,
    val isAnalyzingDesign: Boolean = false,
    val designAnalysis: DesignAnalysisResult? = null,
    val canvasMode: CanvasViewMode = CanvasViewMode.MODE_2D,
    val selectedNodeId: String? = "chest",
    val expandedStage: InstructionStage = InstructionStage.FABRIC_PREP,
    val draftedPattern: DraftedPattern = PatternDraftingEngine.draftPattern(
        GarmentCategory.KURTI,
        GarmentCategory.KURTI.defaultMeasurements,
        MeasurementUnit.CM,
        GarmentCategory.KURTI.defaultNeckline,
        GarmentCategory.KURTI.defaultBackOpening
    ),
    val guide: TailoringGuide = PatternDraftingEngine.buildTailoringGuide(
        GarmentCategory.KURTI,
        GarmentCategory.KURTI.defaultMeasurements,
        MeasurementUnit.CM,
        GarmentCategory.KURTI.defaultNeckline,
        GarmentCategory.KURTI.defaultBackOpening
    ),
    val pdfExportState: PdfExportUiState = PdfExportUiState.Idle
)

class PatternViewModel(
    private val designAnalysisRepository: DesignAnalysisRepository = SampleDesignAnalysisRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PatternStudioUiState())
    val uiState: StateFlow<PatternStudioUiState> = _uiState.asStateFlow()

    fun selectCategory(category: GarmentCategory) {
        _uiState.update { current ->
            val updatedMeasurements = category.defaultMeasurements
            val nextNeckline = category.defaultNeckline
            val nextBack = category.defaultBackOpening
            val drafted = PatternDraftingEngine.draftPattern(
                category = category,
                m = updatedMeasurements,
                unit = current.unit,
                neckline = nextNeckline,
                backOpening = nextBack
            )
            val guide = PatternDraftingEngine.buildTailoringGuide(
                category = category,
                m = updatedMeasurements,
                unit = current.unit,
                neckline = nextNeckline,
                backOpening = nextBack
            )
            current.copy(
                selectedCategory = category,
                measurements = updatedMeasurements,
                neckline = nextNeckline,
                backOpening = nextBack,
                selectedNodeId = drafted.nodes.firstOrNull()?.id,
                draftedPattern = drafted,
                guide = guide,
                designAnalysis = null
            )
        }
        val state = _uiState.value
        if (state.frontDesignUri != null || state.backDesignUri != null) {
            runDesignAnalysis(state.frontDesignUri, state.backDesignUri)
        }
    }

    fun setUnit(unit: MeasurementUnit) {
        _uiState.update { current ->
            recomputeState(current.copy(unit = unit))
        }
    }

    fun stepMeasurement(field: MeasurementField, deltaSign: Int) {
        _uiState.update { current ->
            val step = current.unit.stepCm() * deltaSign
            val nextVal = current.measurements.get(field) + step
            val nextMeasurements = current.measurements.withField(field, nextVal)
            recomputeState(current.copy(measurements = nextMeasurements))
        }
    }

    fun setMeasurementFromInput(field: MeasurementField, rawValueInCurrentUnit: Double) {
        _uiState.update { current ->
            val cm = current.unit.toCm(rawValueInCurrentUnit)
            val nextMeasurements = current.measurements.withField(field, cm)
            recomputeState(current.copy(measurements = nextMeasurements))
        }
    }

    fun resetMeasurementsToDefault() {
        _uiState.update { current ->
            recomputeState(current.copy(measurements = current.selectedCategory.defaultMeasurements))
        }
    }

    fun selectNeckline(neckline: NecklineStyle) {
        _uiState.update { current ->
            recomputeState(current.copy(neckline = neckline))
        }
    }

    fun selectBackOpening(backOpening: BackOpeningStyle) {
        _uiState.update { current ->
            recomputeState(current.copy(backOpening = backOpening))
        }
    }

    fun setFrontDesignUri(uri: Uri?) {
        _uiState.update { it.copy(frontDesignUri = uri) }
        val state = _uiState.value
        if (uri != null || state.backDesignUri != null) {
            runDesignAnalysis(uri, state.backDesignUri)
        } else {
            _uiState.update { it.copy(designAnalysis = null) }
        }
    }

    fun setBackDesignUri(uri: Uri?) {
        _uiState.update { it.copy(backDesignUri = uri) }
        val state = _uiState.value
        if (state.frontDesignUri != null || uri != null) {
            runDesignAnalysis(state.frontDesignUri, uri)
        } else {
            _uiState.update { it.copy(designAnalysis = null) }
        }
    }

    private fun runDesignAnalysis(frontUri: Uri?, backUri: Uri?) {
        val category = _uiState.value.selectedCategory
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingDesign = true) }
            val result = designAnalysisRepository.analyzeDesigns(category, frontUri, backUri)
            _uiState.update { current ->
                recomputeState(
                    current.copy(
                        isAnalyzingDesign = false,
                        designAnalysis = result,
                        neckline = if (frontUri != null) result.detectedNeckline else current.neckline,
                        backOpening = if (backUri != null) result.detectedBackOpening else current.backOpening
                    )
                )
            }
        }
    }

    fun setCanvasMode(mode: CanvasViewMode) {
        _uiState.update { it.copy(canvasMode = mode) }
    }

    fun selectPatternNode(nodeId: String) {
        _uiState.update { it.copy(selectedNodeId = nodeId) }
    }

    fun toggleStage(stage: InstructionStage) {
        _uiState.update { it.copy(expandedStage = stage) }
    }

    fun exportPdfGuide(context: Context) {
        val snapshot = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(pdfExportState = PdfExportUiState.Exporting) }
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    PdfGuideExporter.exportGuidePdf(
                        context = context.applicationContext,
                        category = snapshot.selectedCategory,
                        measurements = snapshot.measurements,
                        unit = snapshot.unit,
                        neckline = snapshot.neckline,
                        backOpening = snapshot.backOpening,
                        pattern = snapshot.draftedPattern,
                        guide = snapshot.guide
                    )
                }
            }
            _uiState.update { current ->
                outcome.fold(
                    onSuccess = { res -> current.copy(pdfExportState = PdfExportUiState.Success(res)) },
                    onFailure = { err ->
                        current.copy(
                            pdfExportState = PdfExportUiState.Error(
                                err.localizedMessage ?: "Unable to export PDF guide."
                            )
                        )
                    }
                )
            }
        }
    }

    fun clearPdfStatus() {
        _uiState.update { it.copy(pdfExportState = PdfExportUiState.Idle) }
    }

    private fun recomputeState(state: PatternStudioUiState): PatternStudioUiState {
        val drafted = PatternDraftingEngine.draftPattern(
            category = state.selectedCategory,
            m = state.measurements,
            unit = state.unit,
            neckline = state.neckline,
            backOpening = state.backOpening
        )
        val guide = PatternDraftingEngine.buildTailoringGuide(
            category = state.selectedCategory,
            m = state.measurements,
            unit = state.unit,
            neckline = state.neckline,
            backOpening = state.backOpening
        )
        val validNodeId = if (drafted.nodes.any { it.id == state.selectedNodeId }) {
            state.selectedNodeId
        } else {
            drafted.nodes.firstOrNull()?.id
        }
        return state.copy(
            draftedPattern = drafted,
            guide = guide,
            selectedNodeId = validNodeId
        )
    }
}
