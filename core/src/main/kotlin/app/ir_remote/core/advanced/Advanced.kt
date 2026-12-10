package app.ir_remote.core.advanced

/** One step of a macro: send [commandId] of [deviceId], or just wait when [commandId] is null. */
data class MacroStep(
    val id: String,
    val deviceId: String? = null,
    val commandId: String? = null,
    val delayMs: Long = 0,
    /** Extra sends of the same command (IR is one-way, so a repeat can help a device that missed the first). */
    val repeats: Int = 0,
) {
    val isDelayOnly: Boolean get() = commandId == null
}

/** A named sequence of steps ("Watch TV"). */
data class Scene(val id: String, val name: String, val sortOrder: Int = 0, val steps: List<MacroStep> = emptyList())

/** A button of a custom remote layout. One button can run several commands (a macro). */
data class CustomButton(
    val id: String,
    val deviceId: String,
    val label: String,
    val icon: String? = null,
    val color: String? = null,
    /** Width in grid columns, 1 to [MAX_SPAN]. */
    val span: Int = 1,
    val sortOrder: Int = 0,
    val group: String? = null,
    val steps: List<MacroStep> = emptyList(),
) {
    companion object {
        const val MAX_SPAN = 3
        val COLORS = listOf("default", "primary", "red", "green", "blue", "amber")
        val ICONS = listOf("none", "power", "plus", "minus", "up", "down", "left", "right", "ok", "home", "back", "mute")
    }
}

enum class FavoriteKind { DEVICE, COMMAND, SCENE }

data class Favorite(
    val id: String,
    val kind: FavoriteKind,
    val deviceId: String? = null,
    val commandId: String? = null,
    val sceneId: String? = null,
    val sortOrder: Int = 0,
)
