package com.petmed.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Brand,
    onPrimary = Paper,
    primaryContainer = Mint,
    onPrimaryContainer = Ink,
    secondary = Sun,
    onSecondary = Ink,
    tertiary = Leaf,
    error = Coral,
    background = Mint,
    surface = Paper,
    surfaceVariant = Mint,
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = Sub,
    outline = Leaf,
)

@Composable
fun PetMedAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
