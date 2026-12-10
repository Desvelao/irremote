package app.ir_remote.ui.remotes

import androidx.annotation.StringRes
import app.ir_remote.R
import app.ir_remote.core.profiles.CommandIds

/** String resource for a command id. Unknown ids (custom commands) show their own name. */
@StringRes
fun commandLabel(id: String): Int? = when (id) {
    CommandIds.POWER -> R.string.cmd_power
    CommandIds.VOLUME_UP -> R.string.cmd_volume_up
    CommandIds.VOLUME_DOWN -> R.string.cmd_volume_down
    CommandIds.MUTE -> R.string.cmd_mute
    CommandIds.CHANNEL_UP -> R.string.cmd_channel_up
    CommandIds.CHANNEL_DOWN -> R.string.cmd_channel_down
    CommandIds.UP -> R.string.cmd_up
    CommandIds.DOWN -> R.string.cmd_down
    CommandIds.LEFT -> R.string.cmd_left
    CommandIds.RIGHT -> R.string.cmd_right
    CommandIds.OK -> R.string.cmd_ok
    CommandIds.BACK -> R.string.cmd_back
    CommandIds.HOME -> R.string.cmd_home
    CommandIds.MENU -> R.string.cmd_menu
    CommandIds.INPUT -> R.string.cmd_input
    else -> null
}
