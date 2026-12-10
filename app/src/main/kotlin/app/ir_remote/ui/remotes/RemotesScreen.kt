package app.ir_remote.ui.remotes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import app.ir_remote.ui.components.IconTextButton
import app.ir_remote.ui.components.RowIconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.model.Device
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SelectChip

@Composable
fun RemotesScreen(
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    viewModel: RemotesViewModel = hiltViewModel(),
) {
    val remotes by viewModel.remotes.collectAsState()
    val rooms by viewModel.rooms.collectAsState()
    val filter by viewModel.roomFilter.collectAsState()
    var toDelete by remember { mutableStateOf<Device?>(null) }
    var roomFor by remember { mutableStateOf<Device?>(null) }
    var renaming by remember { mutableStateOf<Device?>(null) }
    var managingRooms by remember { mutableStateOf(false) }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.nav_remotes))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconTextButton(Icons.Filled.Add, stringResource(R.string.remotes_add), onAdd)
            OutlinedButton(onClick = { managingRooms = true }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.rooms_manage)) }
        }
        if (rooms.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectChip(stringResource(R.string.rooms_all), filter == null, { viewModel.filterRoom(null) })
                rooms.forEach { r -> SelectChip(r.name, filter == r.id, { viewModel.filterRoom(r.id) }) }
            }
        }
        val list = remotes?.filter { filter == null || it.roomId == filter }
        if (remotes != null && remotes!!.isEmpty()) {
            Text(stringResource(R.string.remotes_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (list != null && list.isEmpty()) {
            Text(stringResource(R.string.rooms_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        list.orEmpty().forEach { d ->
            AppPanel(Modifier.fillMaxWidth().clickable { onOpen(d.id) }, padding = 8) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(d.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            (listOfNotNull(d.manufacturer, d.model).joinToString(" ").ifEmpty { stringResource(R.string.remotes_generic) }) +
                                (rooms.firstOrNull { it.id == d.roomId }?.let { " · ${it.name}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    RowIconButton(Icons.Filled.Home, stringResource(R.string.rooms_set), { roomFor = d })
                    RowIconButton(Icons.Filled.Edit, stringResource(R.string.remotes_rename), { renaming = d })
                    RowIconButton(Icons.Filled.Delete, stringResource(R.string.remotes_delete), { toDelete = d })
                }
            }
        }
    }
    toDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.remotes_delete_title, d.name)) },
            confirmButton = { TextButton(onClick = { viewModel.delete(d); toDelete = null }) { Text(stringResource(R.string.remotes_delete)) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    roomFor?.let { d ->
        AlertDialog(
            onDismissRequest = { roomFor = null },
            title = { Text(stringResource(R.string.rooms_set)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectChip(stringResource(R.string.rooms_none), d.roomId == null, { viewModel.assignRoom(d, null); roomFor = null })
                    rooms.forEach { r -> SelectChip(r.name, d.roomId == r.id, { viewModel.assignRoom(d, r.id); roomFor = null }) }
                    if (rooms.isEmpty()) Text(stringResource(R.string.rooms_none_yet))
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { roomFor = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    renaming?.let { d ->
        var name by remember(d.id) { mutableStateOf(d.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(stringResource(R.string.remotes_rename)) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text(stringResource(R.string.setup_name)) }) },
            confirmButton = { TextButton(onClick = { viewModel.rename(d, name); renaming = null }, enabled = name.isNotBlank()) { Text(stringResource(R.string.scenes_save)) } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (managingRooms) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { managingRooms = false },
            title = { Text(stringResource(R.string.rooms_manage)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rooms.forEach { r ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            RowIconButton(Icons.Filled.Delete, stringResource(R.string.remotes_delete), { viewModel.deleteRoom(r) })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(R.string.room_living, R.string.room_bedroom, R.string.room_kitchen, R.string.room_office).forEach { res ->
                            val label = stringResource(res)
                            SelectChip(label, rooms.any { it.name == label }, { viewModel.addRoom(label) })
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text(stringResource(R.string.rooms_new)) }, modifier = Modifier.fillMaxWidth())
                    IconTextButton(Icons.Filled.Add, stringResource(R.string.rooms_add), { viewModel.addRoom(name); name = "" }, enabled = name.isNotBlank())
                }
            },
            confirmButton = { TextButton(onClick = { managingRooms = false }) { Text(stringResource(R.string.learn_done)) } },
        )
    }
}
