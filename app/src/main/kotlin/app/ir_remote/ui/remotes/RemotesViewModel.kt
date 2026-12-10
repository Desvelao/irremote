package app.ir_remote.ui.remotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.HomeRoom
import app.ir_remote.data.repository.DeviceRepository
import app.ir_remote.data.repository.ProfileRepository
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
class RemotesViewModel @Inject constructor(
    private val devices: DeviceRepository,
    profiles: ProfileRepository,
    private val env: AppEnvironment,
) : ViewModel() {
    val remotes: StateFlow<List<Device>?> =
        devices.observeDevices().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val rooms: StateFlow<List<HomeRoom>> =
        devices.observeRooms().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Null shows every remote. */
    private val _roomFilter = MutableStateFlow<String?>(null)
    val roomFilter: StateFlow<String?> = _roomFilter.asStateFlow()

    init {
        viewModelScope.launch { profiles.ensureSeeded() }
    }

    fun filterRoom(roomId: String?) { _roomFilter.value = roomId }

    fun delete(device: Device) {
        viewModelScope.launch { devices.delete(device) }
    }

    fun addRoom(name: String) {
        val n = name.trim()
        if (n.isEmpty() || rooms.value.any { it.name.equals(n, ignoreCase = true) }) return
        viewModelScope.launch { devices.saveRoom(HomeRoom(env.newId(), n, rooms.value.size)) }
    }

    fun deleteRoom(room: HomeRoom) {
        viewModelScope.launch {
            if (_roomFilter.value == room.id) _roomFilter.value = null
            devices.deleteRoom(room)
        }
    }

    fun assignRoom(device: Device, roomId: String?) {
        viewModelScope.launch { devices.save(device.copy(roomId = roomId)) }
    }

    fun rename(device: Device, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { devices.save(device.copy(name = name.trim())) }
    }
}
