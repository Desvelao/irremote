package app.ir_remote.ui.designer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import app.ir_remote.ui.components.IconTextButton
import app.ir_remote.ui.components.RowIconButton
import app.ir_remote.ui.components.AppIcons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.advanced.CustomButton
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.core.model.Device
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.CatalogEntry
import app.ir_remote.data.repository.DeviceRepository
import app.ir_remote.data.repository.MacroExecutor
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SectionLabel
import app.ir_remote.ui.components.SelectChip
import app.ir_remote.ui.macro.StepsEditor
import app.ir_remote.util.AppEnvironment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DesignerViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repo: AdvancedRepository,
    private val devices: DeviceRepository,
    private val executor: MacroExecutor,
    private val env: AppEnvironment,
) : ViewModel() {
    val deviceId: String = checkNotNull(savedState["deviceId"])
    val buttons: StateFlow<List<CustomButton>> = repo.observeButtons(deviceId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val _catalog = MutableStateFlow<List<CatalogEntry>>(emptyList())
    val catalog: StateFlow<List<CatalogEntry>> = _catalog.asStateFlow()
    private val _device = MutableStateFlow<Device?>(null)
    val device: StateFlow<Device?> = _device.asStateFlow()
    val otherDevices: StateFlow<List<CatalogEntry>> = _catalog

    init {
        viewModelScope.launch {
            _catalog.value = executor.catalog()
            _device.value = devices.get(deviceId)
        }
    }

    fun newId() = env.newId()
    fun save(b: CustomButton) { viewModelScope.launch { repo.saveButton(b) } }
    fun delete(b: CustomButton) { viewModelScope.launch { repo.deleteButton(b.id) } }
    fun move(b: CustomButton, delta: Int) { viewModelScope.launch { repo.move(deviceId, b.id, delta) } }
    fun duplicateButton(b: CustomButton) {
        viewModelScope.launch { repo.saveButton(b.copy(id = env.newId(), label = b.label, sortOrder = buttons.value.size, steps = b.steps.map { it.copy(id = env.newId()) })) }
    }

    /** New remote with the same profile and a copy of this layout. */
    fun duplicateLayout(onDone: (String) -> Unit) {
        val d = _device.value ?: return
        viewModelScope.launch {
            val copy = d.copy(id = env.newId(), name = d.name + " copy", createdAt = env.now())
            devices.save(copy)
            repo.duplicateLayout(d.id, copy.id)
            onDone(copy.id)
        }
    }
}

@Composable
fun DesignerScreen(onOpenRemote: (String) -> Unit, viewModel: DesignerViewModel = hiltViewModel()) {
    val buttons by viewModel.buttons.collectAsState()
    val catalog by viewModel.catalog.collectAsState()
    var editing by remember { mutableStateOf<CustomButton?>(null) }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.designer_title))
        Text(viewModel.device.collectAsState().value?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconTextButton(Icons.Filled.Add, stringResource(R.string.designer_add), { editing = CustomButton(viewModel.newId(), viewModel.deviceId, "", sortOrder = buttons.size) })
            IconTextButton(AppIcons.Copy, stringResource(R.string.designer_duplicate_layout), { viewModel.duplicateLayout(onOpenRemote) }, tonal = true)
        }
        if (buttons.isEmpty()) Text(stringResource(R.string.designer_empty), style = MaterialTheme.typography.bodyMedium)
        buttons.forEachIndexed { i, b ->
            AppPanel(Modifier.fillMaxWidth()) {
                Text(b.label, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.designer_summary, b.steps.size, b.span, b.group ?: "–"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    RowIconButton(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), { viewModel.move(b, -1) }, enabled = i > 0)
                    RowIconButton(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_down), { viewModel.move(b, 1) }, enabled = i < buttons.lastIndex)
                    RowIconButton(Icons.Filled.Edit, stringResource(R.string.scenes_edit), { editing = b })
                    RowIconButton(AppIcons.Copy, stringResource(R.string.designer_duplicate), { viewModel.duplicateButton(b) })
                    RowIconButton(Icons.Filled.Delete, stringResource(R.string.remotes_delete), { viewModel.delete(b) })
                }
            }
        }
        OutlinedButton(onClick = { onOpenRemote(viewModel.deviceId) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text(stringResource(R.string.designer_open_remote)) }
    }
    editing?.let { b ->
        ButtonEditor(b, catalog, viewModel::newId, onDismiss = { editing = null }) { viewModel.save(it); editing = null }
    }
}

@Composable
private fun ButtonEditor(initial: CustomButton, catalog: List<CatalogEntry>, newId: () -> String, onDismiss: () -> Unit, onSave: (CustomButton) -> Unit) {
    var b by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.designer_edit_button)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = b.label, onValueChange = { b = b.copy(label = it) }, label = { Text(stringResource(R.string.designer_label)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = b.group.orEmpty(), onValueChange = { b = b.copy(group = it.ifBlank { null }) }, label = { Text(stringResource(R.string.designer_group)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel(stringResource(R.string.designer_width))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..CustomButton.MAX_SPAN).forEach { n -> SelectChip("$n", b.span == n, { b = b.copy(span = n) }) }
                }
                SectionLabel(stringResource(R.string.designer_color))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomButton.COLORS.forEach { c -> SelectChip(c, (b.color ?: "default") == c, { b = b.copy(color = c) }) }
                }
                SectionLabel(stringResource(R.string.designer_icon))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomButton.ICONS.forEach { c -> SelectChip(c, (b.icon ?: "none") == c, { b = b.copy(icon = c) }) }
                }
                SectionLabel(stringResource(R.string.designer_commands))
                StepsEditor(b.steps, catalog, newId) { b = b.copy(steps = it) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(b.copy(label = b.label.trim())) }, enabled = b.label.isNotBlank() && b.steps.isNotEmpty()) { Text(stringResource(R.string.scenes_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
