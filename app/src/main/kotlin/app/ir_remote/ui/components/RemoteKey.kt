package app.ir_remote.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

enum class KeyStyle {
    /** Ordinary key. */
    Tonal,

    /** Main action (power, OK, add). */
    Primary,

    /** Secondary, low-emphasis key. */
    Outlined,
}

/**
 * A button of a remote: filled, rounded and at least 48dp. Use [CircleShape] for round keys such as the D-pad.
 * Pass [contentDescription] when the content is only an icon. [selected] adds the selected container colour and
 * the selected semantic; pair it with a visible mark (see [SelectChip]) because colour alone is not enough.
 */
@Composable
fun RemoteKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    style: KeyStyle = KeyStyle.Tonal,
    selected: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    containerColor: Color? = null,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val container = when {
        selected -> colors.secondaryContainer
        style == KeyStyle.Primary -> colors.primary
        style == KeyStyle.Tonal -> colors.surfaceContainerHigh
        else -> colors.surface
    }
    val onContainer = when {
        selected -> colors.onSecondaryContainer
        style == KeyStyle.Primary -> colors.onPrimary
        else -> colors.onSurface
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = containerColor ?: container,
        contentColor = contentColor ?: onContainer,
        border = if (style == KeyStyle.Outlined && !selected) BorderStroke(1.dp, colors.outlineVariant) else null,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                this.selected = selected
            },
    ) {
        Row(
            modifier = Modifier.padding(PaddingValues(horizontal = 12.dp, vertical = 8.dp)),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
