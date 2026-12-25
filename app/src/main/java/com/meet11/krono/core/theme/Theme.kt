package com.meet11.krono.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.semantics.error

private val LocalColors = staticCompositionLocalOf { LightColors }

object Krono {
    val colors: KronoColors @Composable @ReadOnlyComposable get() = LocalColors.current
}

@Composable
fun KronoTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    val other = if (darkTheme) LightColors else DarkColors
    val scheme = remember(colors) {
        (if (darkTheme) darkColorScheme() else lightColorScheme()).copy(
            primary = colors.ink,
            onPrimary = colors.background,
            secondaryContainer = colors.well,
            onSecondaryContainer = colors.ink,
            background = colors.background,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.well,
            onSurfaceVariant = colors.inkSoft,
            surfaceTint = Color.Transparent,
            surfaceContainerLowest = colors.background,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surface,
            surfaceContainerHighest = colors.well,
            inverseSurface = other.surface,
            inverseOnSurface = other.ink,
            inversePrimary = other.ink,
            outline = colors.inkFaint,
            outlineVariant = colors.well,
            error = colors.bad,
            onError = colors.background,
            scrim = Color.Black
        )
    }
    CompositionLocalProvider(LocalColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = KronoTypography, shapes = MaterialShapes, content = content)
    }
}
