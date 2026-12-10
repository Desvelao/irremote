package app.ir_remote.ui.learn

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ir_remote.core.ir.IrCaptureEvent
import app.ir_remote.core.ir.IrReceiver
import app.ir_remote.core.ir.defaultProtocolRegistry
import app.ir_remote.core.learning.CaptureAnalysis
import app.ir_remote.core.learning.CaptureAnalyzer
import app.ir_remote.core.model.Device
import app.ir_remote.data.repository.DeviceRepository
import app.ir_remote.data.repository.LearningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LearnPhase { IDLE, WAITING, CAPTURED, SAVED }

data class LearnState(
    val device: Device? = null,
    val receiverAvailable: Boolean = false,
    val phase: LearnPhase = LearnPhase.IDLE,
    val name: String = "",
    val analysis: CaptureAnalysis? = null,
    val receiverInfo: String? = null,
    val capturedAt: Long = 0,
    val error: String? = null,
)

@HiltViewModel
class LearnViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val receiver: IrReceiver,
    private val devices: DeviceRepository,
    private val learning: LearningRepository,
) : ViewModel() {
    private val deviceId: String = checkNotNull(savedState["deviceId"])
    private val analyzer = CaptureAnalyzer(defaultProtocolRegistry())
    private val _state = MutableStateFlow(LearnState(receiverAvailable = receiver.isAvailable()))
    val state: StateFlow<LearnState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch { _state.update { it.copy(device = devices.get(deviceId)) } }
    }

    fun setName(name: String) = _state.update { it.copy(name = name) }

    /** Waits for one capture. Without a receiver nothing is captured and the error says so. */
    fun startCapture() {
        if (!receiver.isAvailable()) {
            _state.update { it.copy(error = null, receiverAvailable = false) }
            return
        }
        _state.update { it.copy(phase = LearnPhase.WAITING, error = null, analysis = null) }
        job?.cancel()
        job = viewModelScope.launch {
            when (val e = receiver.startCapture().first()) {
                is IrCaptureEvent.Captured -> _state.update {
                    it.copy(
                        phase = LearnPhase.CAPTURED,
                        analysis = analyzer.analyze(e),
                        receiverInfo = e.receiverInfo,
                        capturedAt = e.capturedAt,
                    )
                }
                is IrCaptureEvent.Error -> _state.update { it.copy(phase = LearnPhase.IDLE, error = e.reason) }
            }
            receiver.stopCapture()
        }
    }

    fun cancel() {
        job?.cancel()
        viewModelScope.launch { receiver.stopCapture() }
        _state.update { it.copy(phase = LearnPhase.IDLE) }
    }

    fun save() {
        val s = _state.value
        val device = s.device ?: return
        val analysis = s.analysis ?: return
        if (s.name.isBlank() || analysis.raw == null) return
        viewModelScope.launch {
            learning.saveLearned(device, s.name.trim(), analysis, s.receiverInfo, s.capturedAt)
            _state.update { it.copy(phase = LearnPhase.SAVED) }
        }
    }

    /** Back to capturing another command. */
    fun another() = _state.update { it.copy(phase = LearnPhase.IDLE, name = "", analysis = null) }
}
