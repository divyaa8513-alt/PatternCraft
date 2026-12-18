package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = BlueprintCobalt,
    onPrimary = Color.White,
    primaryContainer = BlueprintCobaltContainer,
    onPrimaryContainer = BlueprintOnCobaltContainer,
    secondary = CutCrimson,
    onSecondary = Color.White,
    secondaryContainer = CutCrimsonContainer,
    onSecondaryContainer = CutOnCrimsonContainer,
    tertiary = BrassRuler,
    onTertiary = Color.White,
    tertiaryContainer = BrassRulerContainer,
    onTertiaryContainer = BrassOnRulerContainer,
    background = DraftingVellum,
    onBackground = TailoredInk,
    surface = DraftingPaper,
    onSurface = TailoredInk,
    surfaceVariant = DraftingSurfaceAlt,
    onSurfaceVariant = TailoredInkMuted,
    surfaceContainerLowest = DraftingPaper,
    surfaceContainerLow = DraftingVellum,
    surfaceContainer = DraftingSurfaceAlt,
    surfaceContainerHigh = DraftingSurfaceHigh,
    outline = DraftingOutline,
    outlineVariant = DraftingGridLine
)

private val DarkColors = darkColorScheme(
    primary = DarkBlueprintCyan,
    onPrimary = Color(0xFF0A2444),
    primaryContainer = DarkBlueprintContainer,
    onPrimaryContainer = Color(0xFFD8E8FA),
    secondary = DarkCutCoral,
    onSecondary = Color(0xFF47120D),
    secondaryContainer = DarkCutContainer,
    onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = DarkBrassGold,
    onTertiary = Color(0xFF332404),
    tertiaryContainer = DarkBrassContainer,
    onTertiaryContainer = Color(0xFFFAEBCA),
    background = DarkDraftingBoard,
    onBackground = DarkInk,
    surface = DarkDraftingSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkDraftingSurfaceHigh,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkDraftingBoard,
    surfaceContainerLow = DarkDraftingSurface,
    surfaceContainer = DarkDraftingSurfaceHigh,
    surfaceContainerHigh = Color(0xFF2C3950),
    outline = DarkOutline,
    outlineVariant = Color(0xFF243044)
)

val PatternCraftShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PatternCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = PatternCraftTypography,
        shapes = PatternCraftShapes,
        content = content
    )
}
