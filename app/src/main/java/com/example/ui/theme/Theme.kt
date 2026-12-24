package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Palette exclusivement bleue et blanche — y compris les états d'erreur/alerte
private val NimbaColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueLight,
    onPrimaryContainer = NavyBlue,
    secondary = NavyBlue,
    onSecondary = PureWhite,
    secondaryContainer = IceBlue,
    onSecondaryContainer = DeepNavy,
    tertiary = MediumBlue,
    onTertiary = PureWhite,
    tertiaryContainer = LightCyanTint,
    onTertiaryContainer = MidnightBlue,
    background = PureWhite,
    onBackground = InkNavy,
    surface = PureWhite,
    onSurface = InkNavy,
    surfaceVariant = IceBlue,
    onSurfaceVariant = SteelBlueText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SnowSurface,
    surfaceContainer = IceBlue,
    surfaceContainerHigh = SkyBlueLight,
    surfaceContainerHighest = PaleAzure,
    outline = BorderBlue,
    outlineVariant = HairlineBlue,
    // Pas de rouge pour les erreurs : bleu marine profond + bleu glacé à fort contraste
    error = DeepNavy,
    onError = PureWhite,
    errorContainer = SkyBlueLight,
    onErrorContainer = DeepNavy
)

val NimbaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NimbaStockProTheme(
    content: @Composable () -> Unit
) {
    // Dynamic color désactivé intentionnellement afin de garantir
    // l'identité visuelle strictement bleue et blanche sur tous les appareils.
    MaterialTheme(
        colorScheme = NimbaColorScheme,
        typography = Typography,
        shapes = NimbaShapes,
        content = content
    )
}
