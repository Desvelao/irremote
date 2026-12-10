package app.ir_remote.ui.remotes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.core.advanced.CustomButton
import app.ir_remote.core.advanced.FavoriteKind
import app.ir_remote.core.ir.IrSender
import app.ir_remote.core.ir.SendContext
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.IrCommand
import app.ir_remote.data.repository.AdvancedRepository
import app.ir_remote.data.repository.DeviceRepository
import app.ir_remote.data.repository.MacroExecutor
import app.ir_remote.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemoteUiState(
    val loaded: Boolean = false,
    val device: Device? = null,
    val commands: Map<String, IrCommand> = emptyMap(),
    val buttons: List<CustomButton> = emptyList(),
    val favoriteDevice: Boolean = false,
    val favoriteCommands: Set<String> = emptySet(),
    val lastResult: TransmitResult? = null,
)

@HiltViewModel
class RemoteViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val devices: DeviceRepository,
    private val profiles: ProfileRepository,
    private val sender: IrSender,
    private val advanced: AdvancedRepository,
    private val executor: MacroExecutor,
) : ViewModel() {
    private val deviceId: String = checkNotNull(savedState["deviceId"])
    private val _state = MutableStateFlow(RemoteUiState())
    val state: StateFlow<RemoteUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            profiles.ensureSeeded()
            val device = devices.get(deviceId)
            val profile = device?.profileId?.let { profiles.get(it) }
            _state.value = RemoteUiState(loaded = true, device = device, commands = profile?.commands?.associateBy { it.id }.orEmpty())
        }
        viewModelScope.launch {
            advanced.observeButtons(deviceId).collect { b -> _state.update { it.copy(buttons = b) } }
        }
        viewModelScope.launch {
            advanced.observeFavorites().collect { favs ->
                _state.update {
                    it.copy(
                        favoriteDevice = favs.any { f -> f.kind == FavoriteKind.DEVICE && f.deviceId == deviceId },
                        favoriteCommands = favs.filter { f -> f.kind == FavoriteKind.COMMAND && f.deviceId == deviceId }.mapNotNull { f -> f.commandId }.toSet(),
                    )
                }
            }
        }
    }

    fun press(commandId: String) {
        val s = _state.value
        val command = s.commands[commandId] ?: return
        viewModelScope.launch {
            val result = sender.send(command.signal, SendContext(device = s.device?.name, command = command.id))
            _state.update { it.copy(lastResult = result) }
        }
    }

    /** Runs a custom button's macro. The result shows the first problem, if any. */
    fun pressButton(button: CustomButton) {
        viewModelScope.launch {
            val report = executor.run(button.steps)
            val problem = report.steps.firstOrNull { it.detail != null }?.detail
            _state.update { it.copy(lastResult = if (report.allSent) TransmitResult.Sent else TransmitResult.Failed(problem ?: "failed")) }
        }
    }

    fun toggleFavoriteDevice() { viewModelScope.launch { advanced.toggleFavorite(FavoriteKind.DEVICE, deviceId = deviceId) } }

    fun toggleFavoriteCommand(commandId: String) {
        viewModelScope.launch { advanced.toggleFavorite(FavoriteKind.COMMAND, deviceId = deviceId, commandId = commandId) }
    }
}
