package app.ir_remote.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Palette of style "A · Material You Soft": a calm indigo accent on lavender-tinted tonal surfaces.
 * Every role is spelled out so the app looks the same on every device (no dynamic colour).
 * Text pairs are at least 4.5:1; `outline` is at least 3:1 against `surface`.
 */
internal val SoftLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF4F5BD5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDE0FF),
    onPrimaryContainer = Color(0xFF0E1A6B),
    secondary = Color(0xFF5A5D72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE0FF),
    onSecondaryContainer = Color(0xFF0E1A6B),
    tertiary = Color(0xFF76546E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD7F2),
    onTertiaryContainer = Color(0xFF2D1228),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE3DFF2),
    onSurfaceVariant = Color(0xFF54545F),
    surfaceTint = Color(0xFF4F5BD5),
    inverseSurface = Color(0xFF303036),
    inverseOnSurface = Color(0xFFF2EFF7),
    inversePrimary = Color(0xFFB8BEFF),
    outline = Color(0xFF7A7685),
    outlineVariant = Color(0xFFCBC6D6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBF8FF),
    surfaceDim = Color(0xFFDBD8E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F2FB),
    surfaceContainer = Color(0xFFF1EDF9),
    surfaceContainerHigh = Color(0xFFE3DFF2),
    surfaceContainerHighest = Color(0xFFDAD6E8),
)

internal val SoftDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFB8BEFF),
    onPrimary = Color(0xFF1A2275),
    primaryContainer = Color(0xFF343E9E),
    onPrimaryContainer = Color(0xFFDDE0FF),
    secondary = Color(0xFFC4C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF343E9E),
    onSecondaryContainer = Color(0xFFDDE0FF),
    tertiary = Color(0xFFE5BAD9),
    onTertiary = Color(0xFF44263E),
    tertiaryContainer = Color(0xFF5C3C55),
    onTertiaryContainer = Color(0xFFFFD7F2),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF121318),
    onBackground = Color(0xFFE4E1EA),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE4E1EA),
    surfaceVariant = Color(0xFF2B2D36),
    onSurfaceVariant = Color(0xFFB4B4C4),
    surfaceTint = Color(0xFFB8BEFF),
    inverseSurface = Color(0xFFE4E1EA),
    inverseOnSurface = Color(0xFF303036),
    inversePrimary = Color(0xFF4F5BD5),
    outline = Color(0xFF938F9E),
    outlineVariant = Color(0xFF3A3B46),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF383940),
    surfaceDim = Color(0xFF121318),
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1A1B21),
    surfaceContainer = Color(0xFF1E1F26),
    surfaceContainerHigh = Color(0xFF2B2D36),
    surfaceContainerHighest = Color(0xFF353741),
)
