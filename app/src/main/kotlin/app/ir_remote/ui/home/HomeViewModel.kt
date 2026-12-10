package app.ir_remote.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.core.ir.IrSender
import app.ir_remote.core.ir.SendContext
import app.ir_remote.core.ir.TransmitLogEntry
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.hardware.TransmitLogStore
import app.ir_remote.hardware.builtin.BuiltInIrDetector
import app.ir_remote.hardware.builtin.BuiltInIrStatus
import app.ir_remote.core.advanced.FavoriteKind
import app.ir_remote.core.model.Device
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeOverview(
    val favorites: List<Device>,
    val byRoom: List<Pair<String, List<Device>>>,
    val unassigned: List<Device>,
    val total: Int,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    detector: BuiltInIrDetector,
    private val sender: IrSender,
    log: TransmitLogStore,
    devices: DeviceRepository,
    advanced: AdvancedRepository,
) : ViewModel() {
    /** Read once: the emitter does not appear or disappear while the app runs. */
    val irStatus: BuiltInIrStatus = detector.status()

    val log: StateFlow<List<TransmitLogEntry>> = log.entries

    /** Saved remotes, favorites first, grouped by room for quick access (PLAN.md section 6). */
    val overview: StateFlow<HomeOverview?> = combine(devices.observeDevices(), devices.observeRooms(), advanced.observeFavorites()) { list, rooms, favs ->
        val favIds = favs.filter { it.kind == FavoriteKind.DEVICE }.mapNotNull { it.deviceId }.toSet()
        HomeOverview(
            favorites = list.filter { it.id in favIds },
            byRoom = rooms.mapNotNull { r -> list.filter { it.roomId == r.id }.takeIf { it.isNotEmpty() }?.let { r.name to it } },
            unassigned = list.filter { d -> rooms.none { it.id == d.roomId } },
            total = list.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _lastResult = MutableStateFlow<TransmitResult?>(null)
    val lastResult: StateFlow<TransmitResult?> = _lastResult.asStateFlow()

    /** Sends one NEC frame (address 0, command 0) so the emitter can be checked with a phone camera. */
    fun testTransmit() {
        viewModelScope.launch {
            _lastResult.value = sender.send(
                ProtocolSignal("nec", address = 0, command = 0),
                SendContext(device = "Test", command = "NEC 0/0"),
            )
        }
    }
}
