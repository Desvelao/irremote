package app.ir_remote.ui.remotes

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.ir_remote.ui.components.AppIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.ir_remote.ui.components.SelectChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.profiles.CommandIds
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.KeyStyle
import app.ir_remote.ui.components.RemoteKey
import app.ir_remote.ui.components.SectionLabel

@Composable
fun RemoteScreen(onLearn: (String) -> Unit, onDesign: (String) -> Unit, viewModel: RemoteViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.loaded && state.device == null) {
            Text(stringResource(R.string.remote_not_found), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        ScreenTitle(state.device?.name.orEmpty())
        var pinning by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::toggleFavoriteDevice, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text(stringResource(if (state.favoriteDevice) R.string.favorite_remove else R.string.favorite_add))
            }
            if (state.commands.isNotEmpty()) {
                OutlinedButton(onClick = { pinning = true }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.favorite_pin_commands)) }
            }
        }
        if (pinning) AlertDialog(
            onDismissRequest = { pinning = false },
            title = { Text(stringResource(R.string.favorite_pin_commands)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.commands.values.forEach { c ->
                        SelectChip(commandLabel(c.id)?.let { stringResource(it) } ?: c.name, c.id in state.favoriteCommands, { viewModel.toggleFavoriteCommand(c.id) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pinning = false }) { Text(stringResource(R.string.learn_done)) } },
        )
        if (state.buttons.isNotEmpty()) CustomLayout(state.buttons, viewModel::pressButton)
        if (state.loaded && state.commands.isEmpty()) {
            Text(stringResource(R.string.remote_no_commands), style = MaterialTheme.typography.bodyMedium)
        }

        @Composable
        fun key(id: String, modifier: Modifier = Modifier, style: KeyStyle = KeyStyle.Tonal, label: String? = null) {
            val command = state.commands[id]
            if (command == null) return
            val text = label ?: commandLabel(id)?.let { stringResource(it) } ?: command.name
            RemoteKey(
                onClick = { viewModel.press(id) },
                modifier = modifier.defaultMinSize(minHeight = 56.dp),
                style = style,
                contentDescription = stringResource(commandLabel(id) ?: R.string.cmd_custom, command.name),
            ) { Text(text, style = MaterialTheme.typography.titleMedium) }
        }

        @Composable
        fun row(vararg content: @Composable (Modifier) -> Unit) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                content.forEach { it(Modifier.weight(1f)) }
            }
        }

        row({ key(CommandIds.POWER, it, KeyStyle.Primary) }, { key(CommandIds.INPUT, it) }, { key(CommandIds.MUTE, it) })

        if (listOf(CommandIds.VOLUME_UP, CommandIds.CHANNEL_UP).any { it in state.commands }) {
            AppPanel(Modifier.fillMaxWidth()) {
                SectionLabel(stringResource(R.string.remote_volume_channel))
                row({ key(CommandIds.VOLUME_UP, it, label = "+") }, { key(CommandIds.CHANNEL_UP, it, label = "+") })
                Text(
                    stringResource(R.string.remote_volume_channel_names),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                row({ key(CommandIds.VOLUME_DOWN, it, label = "−") }, { key(CommandIds.CHANNEL_DOWN, it, label = "−") })
            }
        }

        if (CommandIds.OK in state.commands) {
            AppPanel(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    row({ Column(it) {} }, { key(CommandIds.UP, it, label = "▲") }, { Column(it) {} })
                    row({ key(CommandIds.LEFT, it, label = "◀") }, { key(CommandIds.OK, it, KeyStyle.Primary) }, { key(CommandIds.RIGHT, it, label = "▶") })
                    row({ Column(it) {} }, { key(CommandIds.DOWN, it, label = "▼") }, { Column(it) {} })
                }
            }
            row({ key(CommandIds.BACK, it) }, { key(CommandIds.HOME, it) }, { key(CommandIds.MENU, it) })
        }

        if (CommandIds.digit(0) in state.commands) {
            AppPanel(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0..2) {
                        row(*Array<@Composable (Modifier) -> Unit>(3) { c -> { m -> key(CommandIds.digit(r * 3 + c + 1), m, label = "${r * 3 + c + 1}") } })
                    }
                    row({ Column(it) {} }, { key(CommandIds.digit(0), it, label = "0") }, { Column(it) {} })
                }
            }
        }

        val standard = standardIds
        val custom = state.commands.values.filter { it.id !in standard }
        if (custom.isNotEmpty()) {
            AppPanel(Modifier.fillMaxWidth()) {
                SectionLabel(stringResource(R.string.remote_learned))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    custom.chunked(2).forEach { pair ->
                        row(*Array<@Composable (Modifier) -> Unit>(2) { i -> { m -> if (i < pair.size) key(pair[i].id, m) else Column(m) {} } })
                    }
                }
            }
        }
        state.device?.let { d ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onLearn(d.id) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.remote_learn)) }
                OutlinedButton(onClick = { onDesign(d.id) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.remote_design)) }
            }
        }

        when (val r = state.lastResult) {
            null -> Unit
            TransmitResult.Sent -> Text(stringResource(R.string.tx_result_sent), style = MaterialTheme.typography.bodyMedium)
            is TransmitResult.Failed -> Text(stringResource(R.string.tx_result_failed, r.reason), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val standardIds: Set<String> = setOf(
    CommandIds.POWER, CommandIds.VOLUME_UP, CommandIds.VOLUME_DOWN, CommandIds.MUTE, CommandIds.CHANNEL_UP,
    CommandIds.CHANNEL_DOWN, CommandIds.UP, CommandIds.DOWN, CommandIds.LEFT, CommandIds.RIGHT, CommandIds.OK,
    CommandIds.BACK, CommandIds.HOME, CommandIds.MENU, CommandIds.INPUT,
) + (0..9).map { CommandIds.digit(it) }

/** Custom buttons laid out in rows of up to [CustomButton.MAX_SPAN] columns, grouped by their group name. */
@Composable
private fun CustomLayout(buttons: List<app.ir_remote.core.advanced.CustomButton>, onPress: (app.ir_remote.core.advanced.CustomButton) -> Unit) {
    buttons.groupBy { it.group.orEmpty() }.forEach { (group, items) ->
        AppPanel(Modifier.fillMaxWidth()) {
            if (group.isNotEmpty()) SectionLabel(group)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val rows = mutableListOf<MutableList<app.ir_remote.core.advanced.CustomButton>>()
                var used = 0
                for (b in items) {
                    if (rows.isEmpty() || used + b.span > app.ir_remote.core.advanced.CustomButton.MAX_SPAN) { rows.add(mutableListOf()); used = 0 }
                    rows.last() += b
                    used += b.span
                }
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { b ->
                            val tint = keyTint(b.color)
                            RemoteKey(
                                onClick = { onPress(b) },
                                modifier = Modifier.weight(b.span.toFloat()).defaultMinSize(minHeight = 56.dp),
                                style = if (b.color == "primary") KeyStyle.Primary else KeyStyle.Tonal,
                                contentDescription = b.label,
                                containerColor = tint?.first,
                                contentColor = tint?.second,
                            ) {
                                keyIcon(b.icon)?.let { Icon(it, contentDescription = null, modifier = Modifier.size(20.dp)) }
                                // Colour is never the only cue: the label always shows.
                                Text(b.label, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Container and content colours for the named custom colour, or null to use the key style. */
private fun keyTint(color: String?): Pair<Color, Color>? = when (color) {
    "red" -> Color(0xFFC62828) to Color.White
    "green" -> Color(0xFF2E7D32) to Color.White
    "blue" -> Color(0xFF1565C0) to Color.White
    "amber" -> Color(0xFFFFB300) to Color.Black
    else -> null
}

private fun keyIcon(icon: String?): ImageVector? = when (icon) {
    "power" -> AppIcons.Power
    "plus" -> Icons.Filled.Add
    "minus" -> AppIcons.Minus
    "up" -> Icons.Filled.KeyboardArrowUp
    "down" -> Icons.Filled.KeyboardArrowDown
    "left" -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
    "right" -> Icons.AutoMirrored.Filled.KeyboardArrowRight
    "ok" -> Icons.Filled.Check
    "home" -> Icons.Filled.Home
    "back" -> Icons.AutoMirrored.Filled.ArrowBack
    "mute" -> AppIcons.Mute
    else -> null
}
