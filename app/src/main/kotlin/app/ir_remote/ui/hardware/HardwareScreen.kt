package app.ir_remote.ui.hardware

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.R
import app.ir_remote.ui.components.ScreenTitle
import app.ir_remote.core.ir.Availability
import app.ir_remote.core.ir.TransmitterEntry
import app.ir_remote.core.ir.TransmitterKind
import app.ir_remote.hardware.TransmitterSelector
import app.ir_remote.hardware.UsbDeviceInfo
import app.ir_remote.hardware.UsbDiscovery
import app.ir_remote.ui.components.AppPanel
import app.ir_remote.ui.components.SectionLabel
import app.ir_remote.ui.components.SelectChip
import app.ir_remote.ui.components.StatusPill
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HardwareViewModel @Inject constructor(
    private val selector: TransmitterSelector,
    private val usb: UsbDiscovery,
) : ViewModel() {
    val entries: List<TransmitterEntry> = selector.entries
    val selectedId: StateFlow<String?> = selector.selectedId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The entry the engine uses, which may differ from the stored id when that one no longer exists. */
    fun activeId(): String? = selector.transmitter.active()?.id

    fun select(id: String) { viewModelScope.launch { selector.select(id) } }

    /** Read again every time the screen is shown, because devices come and go. */
    fun usbDevices(): List<UsbDeviceInfo> = usb.attached()
}

@Composable
fun HardwareScreen(viewModel: HardwareViewModel = hiltViewModel()) {
    val selected by viewModel.selectedId.collectAsState()
    var usbDevices by remember { mutableStateOf(viewModel.usbDevices()) }
    val active = viewModel.activeId().takeIf { selected == null || viewModel.entries.any { it.id == selected } } ?: viewModel.activeId()
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.hardware_title))
        SectionLabel(stringResource(R.string.hardware_transmitters))
        viewModel.entries.forEach { e ->
            val availability = e.transmitter.availability()
            AppPanel(Modifier.fillMaxWidth()) {
                Text(e.transmitter.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    when (availability) {
                        Availability.Available -> e.transmitter.supportedFrequencies().map {
                            stringResource(R.string.ir_range_khz, it.minHz / 1000, it.maxHz / 1000)
                        }.joinToString(" · ").ifEmpty { stringResource(R.string.ir_ready_detail) }
                        Availability.NoHardware -> stringResource(R.string.ir_none_detail)
                        is Availability.Unavailable -> availability.reason
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SelectChip(stringResource(if (e.id == active) R.string.hardware_in_use else R.string.hardware_use), e.id == active, { viewModel.select(e.id) })
            }
        }
        SectionLabel(stringResource(R.string.hardware_external))
        listOf(
            TransmitterKind.USB to R.string.hardware_usb,
            TransmitterKind.WIFI_HUB to R.string.hardware_wifi,
            TransmitterKind.BLUETOOTH to R.string.hardware_bluetooth,
        ).forEach { (kind, label) ->
            val supported = viewModel.entries.any { it.kind == kind }
            AppPanel(Modifier.fillMaxWidth()) {
                Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
                StatusPill(stringResource(if (supported) R.string.ir_ready else R.string.hardware_not_supported))
                Text(
                    stringResource(R.string.hardware_needs_model),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        SectionLabel(stringResource(R.string.hardware_usb_attached))
        if (usbDevices.isEmpty()) {
            Text(stringResource(R.string.hardware_usb_none), style = MaterialTheme.typography.bodyMedium)
        }
        usbDevices.forEach { d ->
            AppPanel(Modifier.fillMaxWidth()) {
                Text(d.name ?: stringResource(R.string.hardware_usb_unnamed), style = MaterialTheme.typography.titleSmall)
                Text("%04x:%04x".format(d.vendorId, d.productId), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.hardware_usb_unsupported), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedButton(onClick = { usbDevices = viewModel.usbDevices() }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
            Text(stringResource(R.string.hardware_refresh))
        }
    }
}
