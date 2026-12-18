package com.example.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pdf.PdfExportResult
import com.example.ui.canvas.Garment3DPreviewCanvas
import com.example.ui.canvas.Interactive2DPatternBlueprint
import com.example.ui.components.BodyMeasurementsPanel
import com.example.ui.components.DesignUploadSection
import com.example.ui.components.GarmentCategorySelector
import com.example.ui.components.InstructionsAndPdfSection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternStudioScreen(
    viewModel: PatternViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val colorScheme = MaterialTheme.colorScheme

    val frontImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setFrontDesignUri(uri)
    }

    val backImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setBackDesignUri(uri)
    }

    fun openOrSharePdf(result: PdfExportResult) {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(result.shareUri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(viewIntent, "Open or Print Pattern Guide")
        runCatching { context.startActivity(chooser) }.onFailure {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, result.shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Pattern Guide PDF"))
        }
    }

    LaunchedEffect(state.pdfExportState) {
        when (val export = state.pdfExportState) {
            is PdfExportUiState.Success -> {
                snackbarHostState.showSnackbar("PDF exported: ${export.result.fileName}")
            }
            is PdfExportUiState.Error -> {
                snackbarHostState.showSnackbar(export.message)
            }
            else -> Unit
        }
    }

    Scaffold(
        containerColor = colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colorScheme.background,
                    titleContentColor = colorScheme.onBackground
                ),
                navigationIcon = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(start = 12.dp)
                    ) {
                        Surface(
                            color = colorScheme.primary,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Architecture,
                                    contentDescription = "PatternCraft Atelier",
                                    tint = colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PatternCraft",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.selectedCategory.displayName} Studio · ${state.unit.symbol.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.exportPdfGuide(context) },
                        modifier = Modifier.testTag("top_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = "Download PDF Guide",
                            tint = colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpandedLayout = maxWidth >= 840.dp

            if (isExpandedLayout) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        PatternCanvasCard(
                            state = state,
                            onSelectMode = viewModel::setCanvasMode,
                            onSelectNode = viewModel::selectPatternNode
                        )
                        InstructionsAndPdfSection(
                            guide = state.guide,
                            expandedStage = state.expandedStage,
                            pdfExportState = state.pdfExportState,
                            onToggleStage = viewModel::toggleStage,
                            onDownloadPdf = { viewModel.exportPdfGuide(context) },
                            onOpenPdf = ::openOrSharePdf
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        GarmentCategorySelector(
                            selectedCategory = state.selectedCategory,
                            onSelectCategory = viewModel::selectCategory
                        )
                        DesignUploadSection(
                            category = state.selectedCategory,
                            frontUri = state.frontDesignUri,
                            backUri = state.backDesignUri,
                            neckline = state.neckline,
                            backOpening = state.backOpening,
                            isAnalyzing = state.isAnalyzingDesign,
                            analysisResult = state.designAnalysis,
                            onPickFrontDesign = {
                                frontImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickBackDesign = {
                                backImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearFrontDesign = { viewModel.setFrontDesignUri(null) },
                            onClearBackDesign = { viewModel.setBackDesignUri(null) },
                            onSelectNeckline = viewModel::selectNeckline,
                            onSelectBackOpening = viewModel::selectBackOpening
                        )
                        BodyMeasurementsPanel(
                            category = state.selectedCategory,
                            unit = state.unit,
                            measurements = state.measurements,
                            onUnitChange = viewModel::setUnit,
                            onStepField = viewModel::stepMeasurement,
                            onEditField = viewModel::setMeasurementFromInput,
                            onResetDefaults = viewModel::resetMeasurementsToDefault
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                            .padding(PaddingValues(horizontal = 16.dp, vertical = 10.dp))
                    ) {
                        GarmentCategorySelector(
                            selectedCategory = state.selectedCategory,
                            onSelectCategory = viewModel::selectCategory
                        )

                        PatternCanvasCard(
                            state = state,
                            onSelectMode = viewModel::setCanvasMode,
                            onSelectNode = viewModel::selectPatternNode
                        )

                        BodyMeasurementsPanel(
                            category = state.selectedCategory,
                            unit = state.unit,
                            measurements = state.measurements,
                            onUnitChange = viewModel::setUnit,
                            onStepField = viewModel::stepMeasurement,
                            onEditField = viewModel::setMeasurementFromInput,
                            onResetDefaults = viewModel::resetMeasurementsToDefault
                        )

                        DesignUploadSection(
                            category = state.selectedCategory,
                            frontUri = state.frontDesignUri,
                            backUri = state.backDesignUri,
                            neckline = state.neckline,
                            backOpening = state.backOpening,
                            isAnalyzing = state.isAnalyzingDesign,
                            analysisResult = state.designAnalysis,
                            onPickFrontDesign = {
                                frontImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickBackDesign = {
                                backImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearFrontDesign = { viewModel.setFrontDesignUri(null) },
                            onClearBackDesign = { viewModel.setBackDesignUri(null) },
                            onSelectNeckline = viewModel::selectNeckline,
                            onSelectBackOpening = viewModel::selectBackOpening
                        )

                        InstructionsAndPdfSection(
                            guide = state.guide,
                            expandedStage = state.expandedStage,
                            pdfExportState = state.pdfExportState,
                            onToggleStage = viewModel::toggleStage,
                            onDownloadPdf = { viewModel.exportPdfGuide(context) },
                            onOpenPdf = ::openOrSharePdf
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PatternCanvasCard(
    state: PatternStudioUiState,
    onSelectMode: (CanvasViewMode) -> Unit,
    onSelectNode: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.draftedPattern.pieceTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.draftedPattern.foldLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.secondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2D / 3D Toggle at the top of the visual canvas
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("canvas_mode_toggle")
            ) {
                SegmentedButton(
                    selected = state.canvasMode == CanvasViewMode.MODE_2D,
                    onClick = { onSelectMode(CanvasViewMode.MODE_2D) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.GridOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("toggle_2d_button")
                ) {
                    Text("2D Blueprint", style = MaterialTheme.typography.labelLarge)
                }
                SegmentedButton(
                    selected = state.canvasMode == CanvasViewMode.MODE_3D,
                    onClick = { onSelectMode(CanvasViewMode.MODE_3D) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.ViewInAr,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("toggle_3d_button")
                ) {
                    Text("3D Drape", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Key metric readout strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                state.draftedPattern.keyMetrics.forEach { (label, value) ->
                    Surface(
                        color = colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.canvasMode == CanvasViewMode.MODE_2D) {
                Interactive2DPatternBlueprint(
                    pattern = state.draftedPattern,
                    measurements = state.measurements,
                    neckline = state.neckline,
                    backOpening = state.backOpening,
                    selectedNodeId = state.selectedNodeId,
                    onSelectNode = onSelectNode
                )
            } else {
                Garment3DPreviewCanvas(
                    category = state.selectedCategory,
                    measurements = state.measurements,
                    unit = state.unit,
                    neckline = state.neckline,
                    backOpening = state.backOpening
                )
            }
        }
    }
}
