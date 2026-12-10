package app.ir_remote.ui.developer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.dev.ProfileBuilder
import app.ir_remote.core.dev.RawText
import app.ir_remote.core.ir.Availability
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.IrSignal
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.ui.devicesetup.categoryLabel
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SectionLabel
import app.ir_remote.ui.components.SelectChip
import app.ir_remote.ui.theme.DeveloperTheme

private enum class Section(val label: Int, val help: Int) {
    DASHBOARD(R.string.dev_dashboard, R.string.dev_help_dashboard), RAW(R.string.dev_raw, R.string.dev_help_raw),
    PROTOCOL(R.string.dev_protocol, R.string.dev_help_protocol), PROFILES(R.string.dev_profiles, R.string.dev_help_profiles),
    CAPTURE(R.string.dev_capture, R.string.dev_help_capture),
    LOG(R.string.dev_log, R.string.dev_help_log), FILES(R.string.dev_files, R.string.dev_help_files),
    TESTS(R.string.dev_tests, R.string.dev_help_tests),
}

@Composable
fun DeveloperScreen(viewModel: DeveloperViewModel = hiltViewModel()) {
    DeveloperTheme {
        val s by viewModel.state.collectAsState()
        var section by rememberSaveable { mutableStateOf(Section.DASHBOARD) }
        var confirmLabel by remember { mutableStateOf("") }
        var showHelp by remember { mutableStateOf(false) }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenTitle(stringResource(R.string.dev_title))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Section.entries.forEach { SelectChip(stringResource(it.label), section == it, { section = it }) }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(section.label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { showHelp = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Info, contentDescription = stringResource(R.string.dev_info))
                }
            }
            when (section) {
                Section.DASHBOARD -> Dashboard(viewModel)
                Section.RAW -> RawEditor(viewModel, s) { confirmLabel = it }
                Section.PROTOCOL -> ProtocolEditor(viewModel, s) { confirmLabel = it }
                Section.PROFILES -> Profiles(viewModel, s) { confirmLabel = it }
                Section.CAPTURE -> CaptureMonitor(viewModel, s)
                Section.LOG -> Log(viewModel)
                Section.FILES -> Files(viewModel, s)
                Section.TESTS -> Tests(viewModel, s)
            }
            s.result?.let { Result(it) }
        }
        if (showHelp) {
            AlertDialog(
                onDismissRequest = { showHelp = false },
                title = { Text(stringResource(section.label)) },
                text = { Text(stringResource(section.help), modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = { TextButton(onClick = { showHelp = false }) { Text(stringResource(R.string.learn_done)) } },
            )
        }
        ProfileDialogs(viewModel, s)
        s.pending?.let {
            AlertDialog(
                onDismissRequest = viewModel::cancelSend,
                title = { Text(stringResource(R.string.dev_confirm_title)) },
                text = { Text(stringResource(R.string.dev_confirm_text)) },
                confirmButton = { TextButton(onClick = { viewModel.confirmSend(confirmLabel) }) { Text(stringResource(R.string.dev_send)) } },
                dismissButton = { TextButton(onClick = viewModel::cancelSend) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

@Composable
private fun Result(r: TransmitResult) {
    Text(
        when (r) {
            TransmitResult.Sent -> stringResource(R.string.tx_result_sent)
            is TransmitResult.Failed -> stringResource(R.string.tx_result_failed, r.reason)
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun Mono(text: String, modifier: Modifier = Modifier) =
    Text(text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, modifier = modifier)

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, singleLine: Boolean = true, help: Int? = null) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = singleLine,
        supportingText = help?.let { { Text(stringResource(it)) } },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Act(text: String, enabled: Boolean = true, outlined: Boolean = false, onClick: () -> Unit) {
    val m = Modifier.defaultMinSize(minHeight = 48.dp)
    if (outlined) OutlinedButton(onClick, m, enabled = enabled) { Text(text) } else Button(onClick, m, enabled = enabled) { Text(text) }
}

private fun copy(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("IR", text))
}

@Composable
private fun Dashboard(vm: DeveloperViewModel) {
    val log by vm.log.collectAsState()
    val transmitter = vm.transmitter
    val last = log.firstOrNull()
    AppPanel(Modifier.fillMaxWidth()) {
        val hw = when (val a = transmitter.availability()) {
            Availability.Available -> stringResource(R.string.ir_ready)
            Availability.NoHardware -> stringResource(R.string.dev_no_hardware)
            is Availability.Unavailable -> a.reason
        }
        listOf(
            stringResource(R.string.dev_hw) to hw,
            stringResource(R.string.dev_transmitter) to transmitter.name,
            stringResource(R.string.dev_carriers) to transmitter.supportedFrequencies().joinToString { "${it.minHz}–${it.maxHz} Hz" }.ifEmpty { "–" },
            stringResource(R.string.dev_last_tx) to (last?.let { "${it.protocol ?: "raw"} / ${it.command ?: "–"}" } ?: "–"),
            stringResource(R.string.dev_last_status) to (last?.let { if (it.sent) "sent" else "failed" } ?: "–"),
            stringResource(R.string.dev_last_error) to (last?.error ?: "–"),
            stringResource(R.string.dev_last_capture) to stringResource(if (vm.receiverAvailable) R.string.dev_none_yet else R.string.dev_no_receiver),
            stringResource(R.string.dev_protocols) to vm.protocols.joinToString(),
            stringResource(R.string.dev_version) to vm.engineVersion,
        ).forEach { (k, v) ->
            SectionLabel(k)
            Mono(v, Modifier.padding(bottom = 6.dp))
        }
    }
}

@Composable
private fun RawEditor(vm: DeveloperViewModel, s: DevState, setLabel: (String) -> Unit) {
    val context = LocalContext.current
    val (signal, problems) = vm.rawSignal(s)
    Field(stringResource(R.string.dev_frequency), s.frequency, { v -> vm.update { copy(frequency = v) } }, help = R.string.dev_help_frequency)
    Field(stringResource(R.string.dev_timings), s.timings, { v -> vm.update { copy(timings = v) } }, singleLine = false, help = R.string.dev_help_timings)
    Field(stringResource(R.string.dev_repeat), s.repeat, { v -> vm.update { copy(repeat = v) } }, singleLine = false, help = R.string.dev_help_repeat)
    Field(stringResource(R.string.dev_notes), s.rawNotes, { v -> vm.update { copy(rawNotes = v) } }, help = R.string.dev_help_notes)
    signal?.let {
        SectionLabel(stringResource(R.string.dev_preview))
        Mono(RawText.preview(it.timingsMicros))
        Mono(stringResource(R.string.dev_totals, it.timingsMicros.size, RawText.totalMicros(it.timingsMicros)))
    }
    problems.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Act(stringResource(R.string.dev_send), enabled = signal != null && problems.isEmpty()) {
            setLabel("raw"); vm.requestSend(signal)
        }
        Act(stringResource(R.string.dev_copy_json), enabled = signal != null, outlined = true) { vm.exportRawCommand()?.let { copy(context, it) } }
    }
    Act(stringResource(R.string.dev_add_to_profile), enabled = signal != null && problems.isEmpty(), outlined = true) { vm.startAdd(signal) }
}

@Composable
private fun ProtocolEditor(vm: DeveloperViewModel, s: DevState, setLabel: (String) -> Unit) {
    val context = LocalContext.current
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        vm.protocols.forEach { p -> SelectChip(p, s.protocol == p, { vm.update { copy(protocol = p) } }) }
    }
    Field(stringResource(R.string.dev_address), s.address, { v -> vm.update { copy(address = v) } }, help = R.string.dev_help_address)
    Field(stringResource(R.string.dev_command), s.command, { v -> vm.update { copy(command = v) } })
    if (s.protocol == "sony") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("12", "15", "20").forEach { b -> SelectChip("$b bit", s.bitLength == b, { vm.update { copy(bitLength = b) } }) }
        }
        Text(stringResource(R.string.dev_help_bits), style = MaterialTheme.typography.bodySmall)
    }
    val (sig, raw) = vm.protocolSignal(s)
    if (raw == null) {
        Text(stringResource(R.string.dev_protocol_invalid), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    } else {
        SectionLabel(stringResource(R.string.dev_generated, raw.frequencyHz))
        Mono(RawText.preview(raw.timingsMicros))
        Mono(RawText.format(raw.timingsMicros))
        Mono(stringResource(R.string.dev_totals, raw.timingsMicros.size, RawText.totalMicros(raw.timingsMicros)))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Act(stringResource(R.string.dev_send), enabled = raw != null) { setLabel(s.protocol); vm.requestSend(sig) }
        Act(stringResource(R.string.dev_copy_timings), enabled = raw != null, outlined = true) { raw?.let { copy(context, RawText.format(it.timingsMicros)) } }
    }
    Act(stringResource(R.string.dev_add_to_profile), enabled = raw != null, outlined = true) { vm.startAdd(sig) }
}

@Composable
private fun CaptureMonitor(vm: DeveloperViewModel, s: DevState) {
    val context = LocalContext.current
    if (!vm.receiverAvailable) {
        AppPanel(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.learn_no_receiver_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.dev_capture_none), style = MaterialTheme.typography.bodySmall)
        }
    }
    SectionLabel(stringResource(R.string.dev_analyze))
    Field(stringResource(R.string.dev_frequency_optional), s.analyzeFrequency, { v -> vm.update { copy(analyzeFrequency = v) } }, help = R.string.dev_help_frequency_optional)
    Field(stringResource(R.string.dev_timings), s.analyzeTimings, { v -> vm.update { copy(analyzeTimings = v) } }, singleLine = false, help = R.string.dev_help_timings)
    Act(stringResource(R.string.dev_analyze_action)) { vm.analyze() }
    s.analyzeError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    s.analysis?.let { a ->
        AppPanel(Modifier.fillMaxWidth()) {
            Mono("status: ${a.status}")
            Mono("protocol: ${a.protocol ?: "–"}")
            a.decoded?.let { Mono("address=${it.address} command=${it.command} bits=${it.bitLength ?: "–"}") }
            a.raw?.let {
                Mono("carrier: ${it.frequencyHz} Hz${if (a.carrierAssumed) " (assumed)" else ""}")
                Mono("duration: ${RawText.totalMicros(it.timingsMicros)} us, ${it.timingsMicros.size} timings")
                Mono(RawText.preview(it.timingsMicros))
            }
            a.problems.forEach { Mono("error: $it") }
        }
        a.raw?.let { Act(stringResource(R.string.dev_copy_timings), outlined = true) { copy(context, RawText.format(it.timingsMicros)) } }
        (a.decoded ?: a.raw)?.let { Act(stringResource(R.string.dev_add_to_profile), outlined = true) { vm.startAdd(it) } }
    }
}

@Composable
private fun Log(vm: DeveloperViewModel) {
    val log by vm.log.collectAsState()
    if (log.isEmpty()) Text(stringResource(R.string.dev_log_empty), style = MaterialTheme.typography.bodyMedium)
    log.forEach { e ->
        AppPanel(Modifier.fillMaxWidth()) {
            Mono("${e.timestampMillis}  ${if (e.sent) "SENT" else "FAILED"}")
            Mono("device=${e.device ?: "–"} command=${e.command ?: "–"}")
            Mono("protocol=${e.protocol ?: "raw"} freq=${e.frequencyHz ?: "–"} timings=${e.timingCount} repeats=${e.repeats}")
            Mono("via ${e.transmitter}")
            e.error?.let { Mono("error: $it") }
        }
    }
}

@Composable
private fun Files(vm: DeveloperViewModel, s: DevState) {
    val context = LocalContext.current
    SectionLabel(stringResource(R.string.dev_export))
    Act(stringResource(R.string.dev_export_build)) { vm.buildExport() }
    if (s.exportText.isNotEmpty()) {
        Act(stringResource(R.string.dev_copy_json), outlined = true) { copy(context, s.exportText) }
        Mono(s.exportText.take(600) + if (s.exportText.length > 600) "\n…" else "")
    }
    SectionLabel(stringResource(R.string.dev_import))
    Text(stringResource(R.string.dev_import_note), style = MaterialTheme.typography.bodySmall)
    Field(stringResource(R.string.dev_import_paste), s.importText, { v -> vm.update { copy(importText = v) } }, singleLine = false, help = R.string.dev_help_import)
    Act(stringResource(R.string.dev_import_action), enabled = s.importText.isNotBlank()) { vm.import() }
    s.importMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun Tests(vm: DeveloperViewModel, s: DevState) {
    Act(stringResource(R.string.dev_run_tests)) { vm.runTests() }
    s.tests?.let { list ->
        Text(stringResource(R.string.dev_tests_summary, list.count { it.passed }, list.size), style = MaterialTheme.typography.titleMedium)
        list.forEach { Mono("${if (it.passed) "PASS" else "FAIL"}  ${it.name}: ${it.detail}") }
    }
    SectionLabel(stringResource(R.string.dev_compare))
    Field(stringResource(R.string.dev_compare_a), s.compareA, { v -> vm.update { copy(compareA = v) } }, singleLine = false, help = R.string.dev_help_compare)
    Field(stringResource(R.string.dev_compare_b), s.compareB, { v -> vm.update { copy(compareB = v) } }, singleLine = false)
    Act(stringResource(R.string.dev_compare_action)) { vm.compare() }
    s.comparison?.let { Mono(it) }
}

private fun describeSignal(signal: IrSignal): String = when (signal) {
    is ProtocolSignal -> "${signal.protocol} address=${signal.address ?: "–"} command=${signal.command ?: "–"}" +
        (signal.bitLength?.let { " bits=$it" } ?: "")
    is RawSignal -> "raw ${signal.frequencyHz} Hz, ${signal.timingsMicros.size} timings"
}

@Composable
private fun profileLabel(p: RemoteProfile): String {
    val name = listOfNotNull(p.manufacturer, p.model).joinToString(" ").ifBlank { p.id }
    return if (ProfileBuilder.isEditable(p)) name else name + " " + stringResource(R.string.dev_profile_readonly_tag)
}

@Composable
private fun Profiles(vm: DeveloperViewModel, s: DevState, setLabel: (String) -> Unit) {
    val list by vm.profileList.collectAsState()
    val selected = list.firstOrNull { it.id == s.profileId }
    SectionLabel(stringResource(R.string.dev_profiles))
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { p -> SelectChip(profileLabel(p), selected?.id == p.id, { vm.selectProfile(p.id) }) }
    }
    s.profileMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    if (selected == null) {
        Text(stringResource(R.string.dev_profile_pick), style = MaterialTheme.typography.bodySmall)
    } else {
        val editable = ProfileBuilder.isEditable(selected)
        AppPanel(Modifier.fillMaxWidth()) {
            Text(profileLabel(selected), style = MaterialTheme.typography.titleMedium)
            Mono("id: ${selected.id}  v${selected.version}  ${selected.source.name.lowercase()}")
            if (!editable) Text(stringResource(R.string.dev_profile_readonly), style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Act(stringResource(R.string.dev_profile_duplicate), outlined = true) { vm.duplicateProfile(selected.id) }
            if (editable) Act(stringResource(R.string.dev_profile_delete), outlined = true) { vm.askDeleteProfile(true) }
        }
        if (selected.commands.isEmpty()) Text(stringResource(R.string.dev_cmd_empty), style = MaterialTheme.typography.bodySmall)
        selected.commands.forEachIndexed { i, c ->
            AppPanel(Modifier.fillMaxWidth()) {
                Text(c.name, style = MaterialTheme.typography.titleSmall)
                Mono("${c.id}  ·  ${describeSignal(c.signal)}")
                Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                    Act(stringResource(R.string.dev_send), outlined = true) { setLabel(c.id); vm.requestSendCommand(c) }
                    if (editable) {
                        IconButton(onClick = { vm.moveCommand(c.id, -1) }, enabled = i > 0, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.dev_cmd_up, c.name))
                        }
                        IconButton(onClick = { vm.moveCommand(c.id, 1) }, enabled = i < selected.commands.lastIndex, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.dev_cmd_down, c.name))
                        }
                        IconButton(onClick = { vm.askRename(c.id, c.name) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.dev_cmd_rename, c.name))
                        }
                        IconButton(onClick = { vm.deleteCommand(c.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.dev_cmd_delete, c.name))
                        }
                    }
                }
            }
        }
    }
    SectionLabel(stringResource(R.string.dev_profile_new))
    Field(stringResource(R.string.dev_profile_name), s.newName, { v -> vm.update { copy(newName = v) } })
    Field(stringResource(R.string.dev_profile_manufacturer), s.newManufacturer, { v -> vm.update { copy(newManufacturer = v) } }, help = R.string.dev_help_profile_manufacturer)
    Field(stringResource(R.string.dev_profile_model), s.newModel, { v -> vm.update { copy(newModel = v) } })
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            DeviceCategory.TV, DeviceCategory.AIR_CONDITIONER, DeviceCategory.AUDIO, DeviceCategory.PROJECTOR,
            DeviceCategory.FAN, DeviceCategory.SET_TOP_BOX, DeviceCategory.MEDIA_PLAYER, DeviceCategory.GENERIC,
        ).forEach { c -> SelectChip(stringResource(categoryLabel(c)), s.newCategory == c.id, { vm.update { copy(newCategory = c.id) } }) }
    }
    Act(stringResource(R.string.dev_profile_create), enabled = s.newName.isNotBlank()) { vm.createProfile() }
}

@Composable
private fun ProfileDialogs(vm: DeveloperViewModel, s: DevState) {
    val list by vm.profileList.collectAsState()
    s.addSignal?.let { signal ->
        val editable = list.filter(ProfileBuilder::isEditable)
        val target = editable.firstOrNull { it.id == s.addProfileId }
        AlertDialog(
            onDismissRequest = vm::cancelAdd,
            title = { Text(stringResource(R.string.dev_add_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mono(describeSignal(signal))
                    if (editable.isEmpty()) {
                        Text(stringResource(R.string.dev_add_no_profile), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            editable.forEach { p -> SelectChip(profileLabel(p), target?.id == p.id, { vm.update { copy(addProfileId = p.id, addError = null) } }) }
                        }
                        Field(stringResource(R.string.dev_add_id), s.addCommandId, { v -> vm.update { copy(addCommandId = v, addError = null, addCanReplace = false) } }, help = R.string.dev_help_add_id)
                        target?.let { p ->
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ProfileBuilder.suggestedIds(p).forEach { id ->
                                    SelectChip(id, s.addCommandId == id, { vm.update { copy(addCommandId = id, addError = null, addCanReplace = false) } })
                                }
                            }
                        }
                        Field(stringResource(R.string.dev_add_name), s.addName, { v -> vm.update { copy(addName = v) } })
                    }
                    s.addError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                    if (s.addCanReplace) Act(stringResource(R.string.dev_add_replace), outlined = true) { vm.confirmAdd(replace = true) }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.confirmAdd() }, enabled = target != null && s.addCommandId.isNotBlank()) { Text(stringResource(R.string.dev_add_confirm)) }
            },
            dismissButton = { TextButton(onClick = vm::cancelAdd) { Text(stringResource(R.string.cancel)) } },
        )
    }
    s.renameCommandId?.let {
        AlertDialog(
            onDismissRequest = { vm.askRename(null) },
            title = { Text(stringResource(R.string.dev_rename_title)) },
            text = { Field(stringResource(R.string.dev_add_name), s.renameText, { v -> vm.update { copy(renameText = v) } }) },
            confirmButton = { TextButton(onClick = vm::confirmRename, enabled = s.renameText.isNotBlank()) { Text(stringResource(R.string.dev_add_confirm)) } },
            dismissButton = { TextButton(onClick = { vm.askRename(null) }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (s.confirmDeleteProfile) {
        AlertDialog(
            onDismissRequest = { vm.askDeleteProfile(false) },
            title = { Text(stringResource(R.string.dev_profile_delete)) },
            text = { Text(stringResource(R.string.dev_profile_delete_text)) },
            confirmButton = { TextButton(onClick = vm::deleteProfile) { Text(stringResource(R.string.dev_profile_delete)) } },
            dismissButton = { TextButton(onClick = { vm.askDeleteProfile(false) }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
