package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MhbTechColorScheme = darkColorScheme(
    primary = TechYellow,
    onPrimary = TechBlack,
    primaryContainer = TechGoldContainer,
    onPrimaryContainer = TechOnGoldContainer,
    secondary = TechAmber,
    onSecondary = TechBlack,
    secondaryContainer = TechAmberContainer,
    onSecondaryContainer = TechOnAmberContainer,
    tertiary = TechLemon,
    onTertiary = TechBlack,
    tertiaryContainer = TechLemonContainer,
    onTertiaryContainer = TechOnLemonContainer,
    background = TechBlack,
    onBackground = TechTextPrimary,
    surface = TechCarbon,
    onSurface = TechTextPrimary,
    surfaceVariant = TechSlate,
    onSurfaceVariant = TechTextSecondary,
    outline = TechBorderBright,
    outlineVariant = TechBorder,
    error = TechError,
    onError = TechBlack,
    errorContainer = TechErrorContainer,
    onErrorContainer = TechOnErrorContainer
)

val NamaaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun NamaaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MhbTechColorScheme,
        typography = NamaaTypography,
        shapes = NamaaShapes,
        content = content
    )
}
