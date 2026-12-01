package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

data class VocalCorColors(
    val bass: Color,
    val tenor: Color,
    val mezzo: Color,
    val soprano: Color,
    val ok: Color,
    val warn: Color,
    val stop: Color,
    val muted: Color,
    val champagne: Color,
    val outlineSubtle: Color,
    val outlineStrong: Color,
    val stageBackdrop: Color,
    val stageElevated: Color,
    val concertMonitorBg: Color,
    val concertMonitorElevated: Color,
    val concertMonitorInk: Color,
    val concertMonitorMuted: Color,
    val concertMonitorOutline: Color,
    val concertMonitorPrimary: Color,
    val concertMonitorGold: Color,
    val concertMonitorOk: Color,
    val pianoIvory: Color,
    val pianoIvoryInk: Color,
    val pianoIvoryBorder: Color,
    val pianoEbony: Color,
    val pianoEbonyBorder: Color,
    val isDark: Boolean
)

private val LightVocalCorColors = VocalCorColors(
    bass = BassBlueLight,
    tenor = TenorTealLight,
    mezzo = MezzoRoseLight,
    soprano = SopranoGoldLight,
    ok = OkGreenLight,
    warn = WarnAmberLight,
    stop = StopRedLight,
    muted = LightMuted,
    champagne = ChampagneAmberLight,
    outlineSubtle = LightOutline,
    outlineStrong = LightOutlineStrong,
    stageBackdrop = Color(0xFFFCFCF9),
    stageElevated = Color(0xFFF2EFE8),
    concertMonitorBg = ConcertMonitorBg,
    concertMonitorElevated = ConcertMonitorElevated,
    concertMonitorInk = ConcertMonitorInk,
    concertMonitorMuted = ConcertMonitorMuted,
    concertMonitorOutline = ConcertMonitorOutline,
    concertMonitorPrimary = ConcertMonitorPrimary,
    concertMonitorGold = ConcertMonitorGold,
    concertMonitorOk = ConcertMonitorOk,
    pianoIvory = PianoIvory,
    pianoIvoryInk = PianoIvoryInk,
    pianoIvoryBorder = PianoIvoryBorder,
    pianoEbony = PianoEbony,
    pianoEbonyBorder = PianoEbonyBorder,
    isDark = false
)

private val DarkVocalCorColors = VocalCorColors(
    bass = BassBlueDark,
    tenor = TenorTealDark,
    mezzo = MezzoRoseDark,
    soprano = SopranoGoldDark,
    ok = OkGreenDark,
    warn = WarnAmberDark,
    stop = StopRedDark,
    muted = DarkMuted,
    champagne = ChampagneAmberDark,
    outlineSubtle = DarkOutline,
    outlineStrong = DarkOutlineStrong,
    stageBackdrop = Color(0xFF11141D),
    stageElevated = Color(0xFF1A1F2C),
    concertMonitorBg = ConcertMonitorBg,
    concertMonitorElevated = ConcertMonitorElevated,
    concertMonitorInk = ConcertMonitorInk,
    concertMonitorMuted = ConcertMonitorMuted,
    concertMonitorOutline = ConcertMonitorOutline,
    concertMonitorPrimary = ConcertMonitorPrimary,
    concertMonitorGold = ConcertMonitorGold,
    concertMonitorOk = ConcertMonitorOk,
    pianoIvory = PianoIvory,
    pianoIvoryInk = PianoIvoryInk,
    pianoIvoryBorder = PianoIvoryBorder,
    pianoEbony = PianoEbony,
    pianoEbonyBorder = PianoEbonyBorder,
    isDark = true
)

val LocalVocalCorColors = staticCompositionLocalOf { LightVocalCorColors }

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = Color(0xFF071124),
    primaryContainer = Color(0xFF182A4D),
    onPrimaryContainer = Color(0xFFDCE9FF),
    secondary = ChampagneAmberDark,
    onSecondary = Color(0xFF231604),
    secondaryContainer = Color(0xFF1A253B),
    onSecondaryContainer = Color(0xFFE8EFFC),
    tertiary = TenorTealDark,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = DarkOutlineStrong,
    outlineVariant = DarkOutline,
    error = StopRedDark,
    onError = Color(0xFF280505)
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FC),
    onPrimaryContainer = Color(0xFF13254D),
    secondary = ChampagneAmberLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6ECF7),
    onSecondaryContainer = Color(0xFF1A2844),
    tertiary = TenorTealLight,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMuted,
    outline = LightOutlineStrong,
    outlineVariant = LightOutline,
    error = StopRedLight,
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
            content = content
        )
    }
}
