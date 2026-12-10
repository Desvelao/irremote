package app.ir_remote.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.ir_remote.R

private fun figtree(weight: FontWeight) = Font(
    resId = R.font.figtree,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

/** Figtree (SIL OFL, `docs/licenses/Figtree-OFL.txt`), bundled as a variable font so it works offline. */
internal val Figtree = FontFamily(
    figtree(FontWeight.Normal),
    figtree(FontWeight.Medium),
    figtree(FontWeight.SemiBold),
    figtree(FontWeight.Bold),
)

private fun TextStyle.soft(weight: FontWeight = fontWeight ?: FontWeight.Normal) =
    copy(fontFamily = Figtree, fontWeight = weight)

internal fun softTypography(): Typography = Typography().run {
    copy(
        displayLarge = displayLarge.soft(FontWeight.Bold),
        displayMedium = displayMedium.soft(FontWeight.Bold),
        displaySmall = displaySmall.soft(FontWeight.Bold),
        headlineLarge = headlineLarge.soft(FontWeight.Bold),
        headlineMedium = headlineMedium.soft(FontWeight.Bold),
        headlineSmall = headlineSmall.soft(FontWeight.Bold),
        titleLarge = titleLarge.soft(FontWeight.Bold),
        titleMedium = titleMedium.soft(FontWeight.Bold),
        titleSmall = titleSmall.soft(FontWeight.SemiBold),
        bodyLarge = bodyLarge.soft(),
        bodyMedium = bodyMedium.soft(),
        bodySmall = bodySmall.soft(),
        labelLarge = labelLarge.soft(FontWeight.SemiBold),
        labelMedium = labelMedium.soft(FontWeight.SemiBold),
        labelSmall = labelSmall.soft(FontWeight.SemiBold),
    )
}
