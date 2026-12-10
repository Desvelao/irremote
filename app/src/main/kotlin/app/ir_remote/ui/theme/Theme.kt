package app.ir_remote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** User choice from Settings (see `docs/APP_STANDARDS.md`). Persisting it comes with the Settings screen. */
enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        /** Unknown or missing values fall back to [SYSTEM], so a bad stored value never breaks start-up. */
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/**
 * Everything that makes one visual style: colours, type and shapes. The app is styled through this seam, so a
 * second style can be added without touching screens or components, which only read `MaterialTheme`.
 */
interface AppStyle {
    fun colorScheme(dark: Boolean): ColorScheme
    val typography: Typography
    val shapes: Shapes
}

/** Style "A · Material You Soft": tonal surfaces, 16-28dp rounded shapes, filled buttons. The app default. */
object SoftStyle : AppStyle {
    override fun colorScheme(dark: Boolean) = if (dark) SoftDarkColors else SoftLightColors
    override val typography: Typography by lazy { softTypography() }
    override val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )
}

/**
 * Style of the Developer Mode screens. Today it is the same as [SoftStyle].
 *
 * Reserved for a future "C · Technical Minimal" style (flat, 1dp rules, 4dp corners, monospace headings, dense
 * tables): implement it as another [AppStyle] and point this at it. Developer Mode screens must wrap their
 * content in [DeveloperTheme], and must use only `MaterialTheme` tokens and `ui/components`, never hard-coded
 * colours or corner radii, so that swap needs no screen changes.
 */
val DeveloperStyle: AppStyle = SoftStyle

/** Whether the dark scheme is active; set by [AppTheme]. */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** App-wide Material 3 theme. [ThemeMode.SYSTEM] follows the system dark/light setting. */
@Composable
fun AppTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    style: AppStyle = SoftStyle,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = style.colorScheme(dark),
            typography = style.typography,
            shapes = style.shapes,
            content = content,
        )
    }
}

/** Wraps Developer Mode content so it can later take a different style. Keeps the light/dark choice of the app. */
@Composable
fun DeveloperTheme(content: @Composable () -> Unit) {
    val dark = LocalDarkTheme.current
    MaterialTheme(
        colorScheme = DeveloperStyle.colorScheme(dark),
        typography = DeveloperStyle.typography,
        shapes = DeveloperStyle.shapes,
        content = content,
    )
}
