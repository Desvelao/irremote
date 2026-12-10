package app.ir_remote.ui.devicesetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.core.ir.IrSender
import app.ir_remote.core.ir.SendContext
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.core.profiles.CodeTesting
import app.ir_remote.core.profiles.ProfileSearch
import app.ir_remote.data.repository.DeviceRepository
import app.ir_remote.data.repository.ProfileRepository
import app.ir_remote.util.AppEnvironment
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SetupStep { CATEGORY, MANUFACTURER, TEST, DETAILS }

data class SetupState(
    val step: SetupStep = SetupStep.CATEGORY,
    val category: DeviceCategory? = null,
    val query: String = "",
    val manufacturers: List<String> = emptyList(),
    /** Null while on the unknown-manufacturer path. */
    val manufacturer: String? = null,
    val candidate: RemoteProfile? = null,
    val position: Int = 0,
    val total: Int = 0,
    val exhausted: Boolean = false,
    val selected: RemoteProfile? = null,
    val testResult: TransmitResult? = null,
    val name: String = "",
    val model: String = "",
    val savedDeviceId: String? = null,
)

@HiltViewModel
class DeviceSetupViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    private val devices: DeviceRepository,
    private val sender: IrSender,
    private val env: AppEnvironment,
) : ViewModel() {
    private val _state = MutableStateFlow(SetupState())
    val state: StateFlow<SetupState> = _state.asStateFlow()

    private var all: List<RemoteProfile> = emptyList()
    private var testing: CodeTesting? = null

    val categories = listOf(
        DeviceCategory.TV, DeviceCategory.AIR_CONDITIONER, DeviceCategory.AUDIO, DeviceCategory.PROJECTOR,
        DeviceCategory.FAN, DeviceCategory.SET_TOP_BOX, DeviceCategory.MEDIA_PLAYER, DeviceCategory.GENERIC,
    )

    init {
        viewModelScope.launch {
            profiles.ensureSeeded()
            profiles.observeAll().collect { list ->
                all = list
                _state.value.category?.let { c ->
                    _state.update { it.copy(manufacturers = ProfileSearch.manufacturers(all, c)) }
                }
            }
        }
    }

    fun chooseCategory(category: DeviceCategory) = _state.update {
        it.copy(
            step = SetupStep.MANUFACTURER,
            category = category,
            query = "",
            manufacturers = ProfileSearch.manufacturers(all, category),
        )
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }

    fun chooseManufacturer(manufacturer: String) {
        val category = _state.value.category ?: return
        val t = CodeTesting(ProfileSearch.search(all, category, manufacturer))
        testing = t
        _state.update { it.copy(manufacturer = manufacturer, name = manufacturer, testResult = null) }
        publishTesting(SetupStep.TEST)
    }

    /** The user does not know the manufacturer, or it is not listed: a generic device without a profile. */
    fun chooseUnknownManufacturer() {
        testing = null
        _state.update { it.copy(step = SetupStep.DETAILS, manufacturer = null, selected = null, name = "") }
    }

    /** Sends the current candidate's test command. The user decides whether the device reacted. */
    fun sendTest() {
        val t = testing ?: return
        val command = t.testCommand() ?: return
        val device = _state.value.manufacturer
        viewModelScope.launch {
            val result = sender.send(command.signal, SendContext(device = device, command = command.id))
            _state.update { it.copy(testResult = result) }
        }
    }

    fun testWorked() {
        testing?.worked()
        publishTesting(SetupStep.DETAILS)
    }

    fun testNext() {
        testing?.next()
        _state.update { it.copy(testResult = null) }
        publishTesting(SetupStep.TEST)
    }

    /** Gives up on testing and continues with a generic device. */
    fun skipTesting() = _state.update { it.copy(step = SetupStep.DETAILS, selected = null) }

    private fun publishTesting(step: SetupStep) {
        val t = testing
        _state.update {
            it.copy(
                step = step,
                candidate = t?.current,
                position = t?.position ?: 0,
                total = t?.total ?: 0,
                exhausted = t?.exhausted ?: false,
                selected = t?.selected,
            )
        }
    }

    fun setName(name: String) = _state.update { it.copy(name = name) }

    fun setModel(model: String) = _state.update { it.copy(model = model) }

    fun back() = _state.update {
        when (it.step) {
            SetupStep.CATEGORY -> it
            SetupStep.MANUFACTURER -> it.copy(step = SetupStep.CATEGORY)
            SetupStep.TEST -> it.copy(step = SetupStep.MANUFACTURER)
            SetupStep.DETAILS -> it.copy(step = if (it.manufacturer != null && it.total > 0) SetupStep.TEST else SetupStep.MANUFACTURER)
        }
    }

    fun save() {
        val s = _state.value
        val category = s.category ?: return
        val name = s.name.trim()
        if (name.isEmpty()) return
        val device = Device(
            id = env.newId(),
            name = name,
            category = category,
            manufacturer = s.manufacturer,
            model = s.model.trim().ifEmpty { null },
            profileId = s.selected?.id,
            createdAt = env.now(),
        )
        viewModelScope.launch {
            devices.save(device)
            _state.update { it.copy(savedDeviceId = device.id) }
        }
    }
}
