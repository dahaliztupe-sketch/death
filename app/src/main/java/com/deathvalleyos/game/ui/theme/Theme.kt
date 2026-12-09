package com.deathvalleyos.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

enum class ThemeMode {
    DAYLIGHT,
    CHARCOAL,
}

val LocalDvosPalette = staticCompositionLocalOf { DaylightPalette }

private val DvosShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun DeathValleyTheme(
    themeMode: ThemeMode = ThemeMode.DAYLIGHT,
    content: @Composable () -> Unit,
) {
    val palette = if (themeMode == ThemeMode.CHARCOAL) CharcoalPalette else DaylightPalette
    val colorScheme = if (themeMode == ThemeMode.CHARCOAL) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.amber,
            tertiary = palette.terracotta,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.hairline,
            error = palette.terracotta,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.amber,
            tertiary = palette.terracotta,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.hairline,
            error = palette.terracotta,
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDvosPalette provides palette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DvosTypography,
            shapes = DvosShapes,
            content = content,
        )
    }
}
