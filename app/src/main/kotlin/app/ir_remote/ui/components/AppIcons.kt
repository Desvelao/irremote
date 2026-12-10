package app.ir_remote.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Icons that `material-icons-core` does not have. Drawn on a 24dp grid, filled, tinted by the caller. */
object AppIcons {
    /** A remote control body with three keys. */
    val Remote: ImageVector by lazy {
        ImageVector.Builder("Remote", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(8f, 2f); horizontalLineTo(16f); quadTo(18f, 2f, 18f, 4f); verticalLineTo(20f)
                quadTo(18f, 22f, 16f, 22f); horizontalLineTo(8f); quadTo(6f, 22f, 6f, 20f); verticalLineTo(4f)
                quadTo(6f, 2f, 8f, 2f); close()
                // Key holes (even-odd cut-outs).
                moveTo(12f, 6f); arcToRelative(1.5f, 1.5f, 0f, true, true, 0f, 3f); arcToRelative(1.5f, 1.5f, 0f, true, true, 0f, -3f); close()
                moveTo(12f, 10.5f); arcToRelative(1.5f, 1.5f, 0f, true, true, 0f, 3f); arcToRelative(1.5f, 1.5f, 0f, true, true, 0f, -3f); close()
                moveTo(12f, 15f); arcToRelative(1.5f, 1.5f, 0f, true, true, 0f, 3f); arcToRelative(1.5f, 1.5f, 0f, true, true, 0f, -3f); close()
            }
        }.build()
    }

    /** Two stacked rounded bars: a scene of steps. */
    val Scenes: ImageVector by lazy {
        ImageVector.Builder("Scenes", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 4f); horizontalLineTo(19f); quadTo(21f, 4f, 21f, 6f); verticalLineTo(9f)
                quadTo(21f, 11f, 19f, 11f); horizontalLineTo(5f); quadTo(3f, 11f, 3f, 9f); verticalLineTo(6f)
                quadTo(3f, 4f, 5f, 4f); close()
                moveTo(5f, 13f); horizontalLineTo(19f); quadTo(21f, 13f, 21f, 15f); verticalLineTo(18f)
                quadTo(21f, 20f, 19f, 20f); horizontalLineTo(5f); quadTo(3f, 20f, 3f, 18f); verticalLineTo(15f)
                quadTo(3f, 13f, 5f, 13f); close()
            }
        }.build()
    }

    /** Power symbol: a ring open at the top with a bar. */
    val Power: ImageVector by lazy {
        ImageVector.Builder("Power", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13f, 3f); horizontalLineTo(11f); verticalLineTo(13f); horizontalLineTo(13f); close()
                moveTo(17.83f, 5.17f); lineTo(16.41f, 6.59f)
                curveTo(17.99f, 7.86f, 19f, 9.81f, 19f, 12f)
                curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
                curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f)
                curveTo(5f, 9.81f, 6.01f, 7.86f, 7.58f, 6.58f)
                lineTo(6.17f, 5.17f)
                curveTo(4.23f, 6.82f, 3f, 9.26f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 9.26f, 19.77f, 6.82f, 17.83f, 5.17f); close()
            }
        }.build()
    }

    /** A minus sign. */
    val Minus: ImageVector by lazy {
        ImageVector.Builder("Minus", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5f, 11f); horizontalLineTo(19f); verticalLineTo(13f); horizontalLineTo(5f); close()
            }
        }.build()
    }

    /** A speaker with a slash: mute. */
    val Mute: ImageVector by lazy {
        ImageVector.Builder("Mute", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 9f); horizontalLineTo(7f); lineTo(12f, 4f); verticalLineTo(20f); lineTo(7f, 15f); horizontalLineTo(3f); close()
                moveTo(15f, 9.4f); lineTo(16.4f, 8f); lineTo(18.5f, 10.1f); lineTo(20.6f, 8f); lineTo(22f, 9.4f)
                lineTo(19.9f, 11.5f); lineTo(22f, 13.6f); lineTo(20.6f, 15f); lineTo(18.5f, 12.9f); lineTo(16.4f, 15f)
                lineTo(15f, 13.6f); lineTo(17.1f, 11.5f); close()
            }
        }.build()
    }

    private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply { path(fill = SolidColor(Color.Black), pathBuilder = block) }.build()

    /** Two overlapping sheets: duplicate. */
    val Copy: ImageVector by lazy {
        icon("Copy") {
            moveTo(16f, 1f); horizontalLineTo(4f); curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f); verticalLineTo(17f); horizontalLineTo(4f)
            verticalLineTo(3f); horizontalLineTo(16f); close()
            moveTo(19f, 5f); horizontalLineTo(8f); curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f); verticalLineTo(21f)
            curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f); horizontalLineTo(19f); curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
            verticalLineTo(7f); curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f); close()
            moveTo(19f, 21f); horizontalLineTo(8f); verticalLineTo(7f); horizontalLineTo(19f); close()
        }
    }

    /** A floppy disk: save. */
    val Save: ImageVector by lazy {
        icon("Save") {
            moveTo(17f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f); curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(7f); close()
            moveTo(12f, 19f); curveTo(10.34f, 19f, 9f, 17.66f, 9f, 16f); curveTo(9f, 14.34f, 10.34f, 13f, 12f, 13f)
            curveTo(13.66f, 13f, 15f, 14.34f, 15f, 16f); curveTo(15f, 17.66f, 13.66f, 19f, 12f, 19f); close()
            moveTo(15f, 9f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(15f); close()
        }
    }

    /** A circular arrow: refresh. */
    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            moveTo(17.65f, 6.35f); curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f); curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
            curveTo(4.01f, 16.42f, 7.58f, 20f, 12f, 20f); curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
            horizontalLineTo(17.65f); curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f); curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
            curveTo(6f, 8.69f, 8.69f, 6f, 12f, 6f); curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
            lineTo(13f, 11f); horizontalLineTo(20f); verticalLineTo(4f); close()
        }
    }

    /** A right-pointing triangle: run. */
    val Play: ImageVector by lazy {
        icon("Play") { moveTo(8f, 5f); verticalLineTo(19f); lineTo(19f, 12f); close() }
    }

    /** A square: stop. */
    val Stop: ImageVector by lazy {
        icon("Stop") { moveTo(6f, 6f); horizontalLineTo(18f); verticalLineTo(18f); horizontalLineTo(6f); close() }
    }
}
