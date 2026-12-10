package app.ir_remote.ui.macro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ir_remote.R
import app.ir_remote.core.advanced.MacroRunner
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.data.repository.CatalogEntry
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SelectChip
import app.ir_remote.ui.remotes.commandLabel

/** Editable list of macro steps, shared by scenes and custom buttons. Steps are plain data; [newId] makes ids. */
@Composable
fun StepsEditor(
    steps: List<MacroStep>,
    catalog: List<CatalogEntry>,
    newId: () -> String,
    onChange: (List<MacroStep>) -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var addingDelay by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (steps.isEmpty()) Text(stringResource(R.string.macro_empty), style = MaterialTheme.typography.bodyMedium)
        steps.forEachIndexed { i, step ->
            AppPanel(Modifier.fillMaxWidth(), padding = 10) {
                Text(describe(step, catalog), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Small(stringResource(R.string.move_up), i > 0) { onChange(steps.toMutableList().apply { add(i - 1, removeAt(i)) }) }
                    Small(stringResource(R.string.move_down), i < steps.lastIndex) { onChange(steps.toMutableList().apply { add(i + 1, removeAt(i)) }) }
                    if (!step.isDelayOnly) {
                        Small(stringResource(R.string.macro_repeat, step.repeats), true) {
                            onChange(steps.toMutableList().also { it[i] = step.copy(repeats = (step.repeats + 1) % 4) })
                        }
                    }
                    Small(stringResource(R.string.remotes_delete), true) { onChange(steps.toMutableList().apply { removeAt(i) }) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { adding = true }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.macro_add_command)) }
            OutlinedButton(onClick = { addingDelay = true }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.macro_add_delay)) }
        }
        MacroRunner.validate(steps)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
    if (adding) CommandPicker(catalog, onDismiss = { adding = false }) { deviceId, commandId ->
        adding = false
        onChange(steps + MacroStep(newId(), deviceId, commandId))
    }
    if (addingDelay) AlertDialog(
        onDismissRequest = { addingDelay = false },
        title = { Text(stringResource(R.string.macro_add_delay)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(250L, 500L, 1000L, 2000L, 5000L, 10_000L).forEach { ms ->
                    SelectChip("${ms} ms", false, { addingDelay = false; onChange(steps + MacroStep(newId(), delayMs = ms)) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { addingDelay = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Small(text: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun describe(step: MacroStep, catalog: List<CatalogEntry>): String {
    if (step.isDelayOnly) return stringResource(R.string.macro_wait, step.delayMs)
    val entry = catalog.firstOrNull { it.deviceId == step.deviceId }
    val name = entry?.commands?.firstOrNull { it.first == step.commandId }?.second ?: step.commandId.orEmpty()
    val label = commandLabel(step.commandId.orEmpty())?.let { stringResource(it) } ?: name
    val base = "${entry?.deviceName ?: stringResource(R.string.macro_missing_device)} · $label"
    return if (step.delayMs > 0) "$base (+${step.delayMs} ms)" else base
}

/** Two-step picker: a remote, then one of its commands. */
@Composable
fun CommandPicker(catalog: List<CatalogEntry>, onDismiss: () -> Unit, onPick: (deviceId: String, commandId: String) -> Unit) {
    var device by remember { mutableStateOf<CatalogEntry?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(device?.deviceName ?: stringResource(R.string.macro_pick_device)) },
        text = {
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val d = device
                if (d == null) {
                    if (catalog.isEmpty()) Text(stringResource(R.string.remotes_empty))
                    catalog.forEach { SelectChip(it.deviceName, false, { device = it }) }
                } else {
                    if (d.commands.isEmpty()) Text(stringResource(R.string.remote_no_commands))
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        d.commands.forEach { (id, name) ->
                            SelectChip(commandLabel(id)?.let { stringResource(it) } ?: name, false, { onPick(d.deviceId, id) })
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
