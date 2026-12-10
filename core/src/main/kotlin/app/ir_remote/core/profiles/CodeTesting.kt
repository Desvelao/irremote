package app.ir_remote.core.profiles

import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.RemoteProfile

/**
 * Walks through candidate profiles one by one: the app sends [testCommand] and the user says whether the device
 * reacted. Pure state, so the order and outcome are easy to test.
 */
class CodeTesting(private val candidates: List<RemoteProfile>) {
    private var index = 0
    private var chosen: RemoteProfile? = null

    val current: RemoteProfile? get() = if (chosen == null) candidates.getOrNull(index) else null
    val position: Int get() = index + 1
    val total: Int get() = candidates.size

    /** The profile the user confirmed, or null. */
    val selected: RemoteProfile? get() = chosen

    /** True when every candidate was tried or skipped without a match. */
    val exhausted: Boolean get() = chosen == null && index >= candidates.size

    /** What to send to check the current candidate: power, else volume, else mute, else the first command. */
    fun testCommand(): IrCommand? {
        val p = current ?: return null
        return listOf(CommandIds.POWER, CommandIds.VOLUME_UP, CommandIds.MUTE).firstNotNullOfOrNull { id ->
            p.commands.firstOrNull { it.id == id }
        } ?: p.commands.firstOrNull()
    }

    /** The user saw the device react. */
    fun worked() {
        chosen = current
    }

    /** It did not react, or the user skipped this candidate. */
    fun next() {
        if (chosen == null && index < candidates.size) index++
    }
}
