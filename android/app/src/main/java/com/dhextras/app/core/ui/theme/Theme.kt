package com.dhextras.app.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppWorld {
    HOURS,
    DAYS,
    ADMIN,
}

@Immutable
data class WorldPalette(
    val world: AppWorld,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val ground: Color,
    val card: Color,
    val surfaceLow: Color,
    val surfaceHigh: Color,
    val ink: Color,
    val inkVariant: Color,
    val outline: Color,
    val outlineSubtle: Color,
)

val HoursPalette = WorldPalette(
    world = AppWorld.HOURS,
    accent = DhColors.Primary,
    onAccent = DhColors.OnPrimary,
    accentContainer = DhColors.PrimaryContainer,
    onAccentContainer = DhColors.OnPrimaryContainer,
    ground = DhColors.Surface,
    card = DhColors.SurfaceContainer,
    surfaceLow = DhColors.SurfaceContainerLow,
    surfaceHigh = DhColors.SurfaceContainerHigh,
    ink = DhColors.OnSurface,
    inkVariant = DhColors.OnSurfaceVariant,
    outline = DhColors.Outline,
    outlineSubtle = DhColors.OutlineSubtle,
)

val DaysPalette = WorldPalette(
    world = AppWorld.DAYS,
    accent = DhColors.Secondary,
    onAccent = DhColors.OnSecondary,
    accentContainer = DhColors.SecondaryContainer,
    onAccentContainer = DhColors.OnSecondaryContainer,
    ground = DhColors.DaysSurface,
    card = DhColors.SurfaceContainer,
    surfaceLow = DhColors.DaysSurfaceContainerLow,
    surfaceHigh = DhColors.DaysSurfaceContainerHigh,
    ink = DhColors.DaysOnSurface,
    inkVariant = DhColors.DaysOnSurfaceVariant,
    outline = DhColors.DaysOutline,
    outlineSubtle = DhColors.DaysOutlineSubtle,
)

val AdminPalette = WorldPalette(
    world = AppWorld.ADMIN,
    accent = DhColors.AdminPrimary,
    onAccent = DhColors.AdminOnHeader,
    accentContainer = DhColors.AdminContainer,
    onAccentContainer = DhColors.AdminOnContainer,
    ground = DhColors.AdminSurface,
    card = DhColors.SurfaceContainer,
    surfaceLow = DhColors.AdminSurfaceLow,
    surfaceHigh = DhColors.AdminContainer,
    ink = DhColors.AdminInk,
    inkVariant = DhColors.AdminInkVariant,
    outline = DhColors.AdminOutline,
    outlineSubtle = DhColors.AdminOutlineSubtle,
)

val LocalWorldPalette = staticCompositionLocalOf { HoursPalette }

fun paletteForWorld(world: AppWorld): WorldPalette = when (world) {
    AppWorld.HOURS -> HoursPalette
    AppWorld.DAYS -> DaysPalette
    AppWorld.ADMIN -> AdminPalette
}

private fun buildColorScheme(palette: WorldPalette) = lightColorScheme(
    primary = palette.accent,
    onPrimary = palette.onAccent,
    primaryContainer = palette.accentContainer,
    onPrimaryContainer = palette.onAccentContainer,
    secondary = DhColors.Secondary,
    onSecondary = DhColors.OnSecondary,
    secondaryContainer = DhColors.SecondaryContainer,
    onSecondaryContainer = DhColors.OnSecondaryContainer,
    tertiary = DhColors.AdminPrimary,
    onTertiary = DhColors.AdminOnHeader,
    tertiaryContainer = DhColors.AdminContainer,
    onTertiaryContainer = DhColors.AdminOnContainer,
    error = DhColors.Error,
    onError = DhColors.OnError,
    errorContainer = DhColors.ErrorContainer,
    onErrorContainer = DhColors.OnErrorContainer,
    background = palette.ground,
    onBackground = palette.ink,
    surface = palette.card,
    onSurface = palette.ink,
    surfaceVariant = palette.surfaceLow,
    onSurfaceVariant = palette.inkVariant,
    outline = palette.outline,
    outlineVariant = palette.outlineSubtle,
    scrim = DhColors.Scrim,
)

private val HoursColorScheme = buildColorScheme(HoursPalette)
private val DaysColorScheme = buildColorScheme(DaysPalette)
private val AdminColorScheme = buildColorScheme(AdminPalette)

fun colorSchemeForWorld(world: AppWorld) = when (world) {
    AppWorld.HOURS -> HoursColorScheme
    AppWorld.DAYS -> DaysColorScheme
    AppWorld.ADMIN -> AdminColorScheme
}

@Composable
fun DhExtrasTheme(
    world: AppWorld = AppWorld.HOURS,
    content: @Composable () -> Unit,
) {
    val palette = paletteForWorld(world)
    val colorScheme = colorSchemeForWorld(world)

    CompositionLocalProvider(LocalWorldPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DhTypography,
            content = content,
        )
    }
}
