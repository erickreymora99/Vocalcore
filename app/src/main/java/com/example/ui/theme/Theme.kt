package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

object VocalCorSpacing {
    val grid1: Dp = 8.dp
    val grid2: Dp = 16.dp
    val grid3: Dp = 24.dp
    val grid4: Dp = 32.dp
    val radiusSmall: Dp = 8.dp
    val radiusLarge: Dp = 16.dp
    val minTouchTarget: Dp = 48.dp
}

val VocalCorShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

data class VocalCorColors(
    val bass: Color,
    val tenor: Color,
    val mezzo: Color,
    val soprano: Color,
    val accentAmber: Color,
    val onAccentAmber: Color,
    val inTune: Color,
    val outOfTune: Color,
    val ok: Color,
    val warn: Color,
    val stop: Color,
    val ink: Color,
    val inkSecondary: Color,
    val muted: Color,
    val surfaceHigh: Color,
    val lineSubtle: Color,
    val lineAccessible: Color,
    val outlineSubtle: Color,
    val outlineStrong: Color,
    val pianoIvory: Color,
    val pianoIvoryInk: Color,
    val pianoIvoryBorder: Color,
    val pianoEbony: Color,
    val pianoEbonyBorder: Color,
    val isDark: Boolean
)

private val LightVocalCorColors = VocalCorColors(
    bass = BassLight,
    tenor = TenorLight,
    mezzo = AltoLight,
    soprano = SopranoLight,
    accentAmber = LightAccentAmber,
    onAccentAmber = LightOnAccentAmber,
    inTune = LightInTuneGreen,
    outOfTune = LightOutOfTuneCoral,
    ok = LightInTuneGreen,
    warn = LightAccentAmber,
    stop = LightOutOfTuneCoral,
    ink = LightInk,
    inkSecondary = LightInkSecondary,
    muted = LightInkSecondary,
    surfaceHigh = LightSurfaceHigh,
    lineSubtle = LightLineSubtle,
    lineAccessible = LightLineAccessible,
    outlineSubtle = LightLineSubtle,
    outlineStrong = LightLineAccessible,
    pianoIvory = PianoIvory,
    pianoIvoryInk = PianoIvoryInk,
    pianoIvoryBorder = PianoIvoryBorder,
    pianoEbony = PianoEbony,
    pianoEbonyBorder = PianoEbonyBorder,
    isDark = false
)

private val DarkVocalCorColors = VocalCorColors(
    bass = BassDark,
    tenor = TenorDark,
    mezzo = AltoDark,
    soprano = SopranoDark,
    accentAmber = DarkAccentAmber,
    onAccentAmber = DarkOnAccentAmber,
    inTune = DarkInTuneGreen,
    outOfTune = DarkOutOfTuneCoral,
    ok = DarkInTuneGreen,
    warn = DarkAccentAmber,
    stop = DarkOutOfTuneCoral,
    ink = DarkInk,
    inkSecondary = DarkInkSecondary,
    muted = DarkInkSecondary,
    surfaceHigh = DarkSurfaceHigh,
    lineSubtle = DarkLineSubtle,
    lineAccessible = DarkLineAccessible,
    outlineSubtle = DarkLineSubtle,
    outlineStrong = DarkLineAccessible,
    pianoIvory = PianoIvory,
    pianoIvoryInk = PianoIvoryInk,
    pianoIvoryBorder = PianoIvoryBorder,
    pianoEbony = PianoEbony,
    pianoEbonyBorder = PianoEbonyBorder,
    isDark = true
)

val LocalVocalCorColors = staticCompositionLocalOf { LightVocalCorColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentAmber,
    onPrimary = DarkOnAccentAmber,
    primaryContainer = DarkSurfaceHigh,
    onPrimaryContainer = DarkInk,
    secondary = DarkInkSecondary,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkInk,
    tertiary = AltoDark,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkLineAccessible,
    outlineVariant = DarkLineSubtle,
    error = DarkOutOfTuneCoral,
    onError = DarkBackground
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccentAmber,
    onPrimary = LightOnAccentAmber,
    primaryContainer = LightSurfaceHigh,
    onPrimaryContainer = LightInk,
    secondary = LightInkSecondary,
    onSecondary = LightSurface,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = LightInk,
    tertiary = AltoLight,
    onTertiary = LightSurface,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightInkSecondary,
    outline = LightLineAccessible,
    outlineVariant = LightLineSubtle,
    error = LightOutOfTuneCoral,
    onError = Color.White
)

@Composable
fun VocalCorTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (useDark) DarkVocalCorColors else LightVocalCorColors

    CompositionLocalProvider(LocalVocalCorColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VocalCorShapes,
            content = content
        )
    }
}
