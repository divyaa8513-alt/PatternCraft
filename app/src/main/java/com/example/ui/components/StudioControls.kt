package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DesignAnalysisResult
import com.example.model.BackOpeningStyle
import com.example.model.BodyMeasurements
import com.example.model.GarmentCategory
import com.example.model.MeasurementField
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle

@Composable
fun GarmentCategorySelector(
    selectedCategory: GarmentCategory,
    onSelectCategory: (GarmentCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Checkroom,
                contentDescription = null,
                tint = colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Garment Category",
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            GarmentCategory.entries.forEach { category ->
                val selected = category == selectedCategory
                Surface(
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) colorScheme.primary else colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) colorScheme.primary else colorScheme.outline
                    ),
                    modifier = Modifier
                        .width(134.dp)
                        .testTag("category_card_${category.name.lowercase()}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = category.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) colorScheme.onPrimary else colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = category.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) {
                                colorScheme.onPrimary.copy(alpha = 0.86f)
                            } else {
                                colorScheme.onSurfaceVariant
                            },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DesignUploadSection(
    category: GarmentCategory,
    frontUri: Uri?,
    backUri: Uri?,
    neckline: NecklineStyle,
    backOpening: BackOpeningStyle,
    isAnalyzing: Boolean,
    analysisResult: DesignAnalysisResult?,
    onPickFrontDesign: () -> Unit,
    onPickBackDesign: () -> Unit,
    onClearFrontDesign: () -> Unit,
    onClearBackDesign: () -> Unit,
    onSelectNeckline: (NecklineStyle) -> Unit,
    onSelectBackOpening: (BackOpeningStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Front & Back Design Adaptation",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Upload inspiration photos to adapt neckline, back opening, and stitching steps to your measurements.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DesignUploadBox(
                    title = "Upload Front Design",
                    subtitle = if (category.isLowerBodyOnly) "Front waist / pleat look" else "Neckline & yoke style",
                    imageUri = frontUri,
                    onClick = onPickFrontDesign,
                    onClear = onClearFrontDesign,
                    testTag = "upload_front_design",
                    modifier = Modifier.weight(1f)
                )
                DesignUploadBox(
                    title = "Upload Back Design",
                    subtitle = if (category.isLowerBodyOnly) "Back rise / zip style" else "Back opening / tie style",
                    imageUri = backUri,
                    onClick = onPickBackDesign,
                    onClear = onClearBackDesign,
                    testTag = "upload_back_design",
                    modifier = Modifier.weight(1f)
                )
            }

            if (isAnalyzing) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AnimatedVisibility(visible = analysisResult != null) {
                analysisResult?.let { res ->
                    Surface(
                        color = colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("design_adaptation_result")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = res.styleSummary,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            res.adaptationNotes.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                            if (res.isSamplePlaceholder) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = res.noticeText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Neckline & Back Opening Cutout Selectors
            if (!category.isLowerBodyOnly) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Front Neckline Cut",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    NecklineStyle.entries.forEach { style ->
                        FilterChip(
                            selected = style == neckline,
                            onClick = { onSelectNeckline(style) },
                            label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Back Opening & Closure",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    BackOpeningStyle.entries.forEach { opening ->
                        FilterChip(
                            selected = opening == backOpening,
                            onClick = { onSelectBackOpening(opening) },
                            label = { Text(opening.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.secondaryContainer,
                                selectedLabelColor = colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesignUploadBox(
    title: String,
    subtitle: String,
    imageUri: Uri?,
    onClick: () -> Unit,
    onClear: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .height(148.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, colorScheme.outline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        if (imageUri != null) {
            AsyncImage(
                model = imageUri,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(colorScheme.surface.copy(alpha = 0.88f))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surface.copy(alpha = 0.9f))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove $title",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colorScheme.primaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = title,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun BodyMeasurementsPanel(
    category: GarmentCategory,
    unit: MeasurementUnit,
    measurements: BodyMeasurements,
    onUnitChange: (MeasurementUnit) -> Unit,
    onStepField: (MeasurementField, Int) -> Unit,
    onEditField: (MeasurementField, Double) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Straighten,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Body Measurements",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.testTag("reset_measurements_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Unit toggle (cm / in)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unit_toggle_row")
            ) {
                MeasurementUnit.entries.forEachIndexed { idx, mUnit ->
                    SegmentedButton(
                        selected = unit == mUnit,
                        onClick = { onUnitChange(mUnit) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = MeasurementUnit.entries.size
                        ),
                        modifier = Modifier.testTag("unit_btn_${mUnit.symbol}")
                    ) {
                        Text(mUnit.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            category.requiredFields.forEachIndexed { index, field ->
                MeasurementStepperRow(
                    field = field,
                    valueCm = measurements.get(field),
                    unit = unit,
                    onStep = { delta -> onStepField(field, delta) },
                    onValueCommit = { newVal -> onEditField(field, newVal) }
                )
                if (index < category.requiredFields.lastIndex) {
                    HorizontalDivider(
                        color = colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeasurementStepperRow(
    field: MeasurementField,
    valueCm: Double,
    unit: MeasurementUnit,
    onStep: (Int) -> Unit,
    onValueCommit: (Double) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val formatted = unit.formatNumber(valueCm)
    var textValue by remember(field, unit, formatted) { mutableStateOf(formatted) }

    LaunchedEffect(formatted) {
        textValue = formatted
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = field.label,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface
            )
            Text(
                text = field.shortHint,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Minus stepper with guaranteed 48dp touch target
            IconButton(
                onClick = { onStep(-1) },
                modifier = Modifier.testTag("minus_${field.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorScheme.surfaceVariant)
                        .border(1.dp, colorScheme.outline, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Decrease ${field.label}",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedTextField(
                value = textValue,
                onValueChange = { input ->
                    textValue = input
                    input.toDoubleOrNull()?.let { parsed ->
                        if (parsed > 0.0) onValueCommit(parsed)
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelMedium,
                suffix = {
                    Text(
                        text = unit.symbol,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        textValue.toDoubleOrNull()?.let { onValueCommit(it) }
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier
                    .width(96.dp)
                    .testTag("input_${field.name.lowercase()}")
            )

            // Plus stepper with guaranteed 48dp touch target
            IconButton(
                onClick = { onStep(1) },
                modifier = Modifier.testTag("plus_${field.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorScheme.primaryContainer)
                        .border(1.dp, colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Increase ${field.label}",
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
