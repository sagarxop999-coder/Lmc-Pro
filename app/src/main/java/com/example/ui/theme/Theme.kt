package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LmcDarkColorScheme = darkColorScheme(
    primary = PixelBlue,
    onPrimary = AmoledBlack,
    primaryContainer = PixelBlueContainer,
    onPrimaryContainer = PixelBlueOnContainer,
    secondary = CyanAccent,
    onSecondary = AmoledBlack,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldHdr,
    onTertiary = AmoledBlack,
    tertiaryContainer = GoldHdrContainer,
    onTertiaryContainer = TextPrimary,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateCardElevated,
    outline = SubtleOutline,
    outlineVariant = SubtleOutlineLight,
    error = RecordRed,
    onError = TextPrimary,
    errorContainer = RecordRedContainer,
    onErrorContainer = TextPrimary
)

val LmcShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Lmc8CameraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LmcDarkColorScheme,
        typography = LmcTypography,
        shapes = LmcShapes,
        content = content
    )
}
