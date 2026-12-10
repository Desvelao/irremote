package app.ir_remote.core.ir

import app.ir_remote.core.model.RawSignal
import kotlinx.coroutines.flow.Flow

/** Inclusive carrier frequency range a transmitter supports. */
data class FrequencyRange(val minHz: Int, val maxHz: Int) {
    operator fun contains(hz: Int) = hz in minHz..maxHz
}

/** Why a transmitter can or cannot be used right now. Never guessed: it comes from the hardware. */
sealed interface Availability {
    data object Available : Availability

    /** The device has no such hardware (for example a phone without an IR emitter). */
    data object NoHardware : Availability

    /** Hardware exists but cannot be used now (permission missing, disconnected). */
    data class Unavailable(val reason: String) : Availability
}

sealed interface TransmitResult {
    data object Sent : TransmitResult

    /** Nothing was sent. [reason] is shown to the user and logged. */
    data class Failed(val reason: String) : TransmitResult
}

/** Every way of sending IR (built-in emitter, USB, Wi-Fi hub, Bluetooth) implements this. */
interface IrTransmitter {
    /** Short name of the hardware for the UI and logs. */
    val name: String

    fun availability(): Availability

    /** Empty when unavailable. */
    fun supportedFrequencies(): List<FrequencyRange>

    /** Sends [signal] once. A transmitter that cannot send it must return [TransmitResult.Failed], never pretend. */
    suspend fun transmit(signal: RawSignal): TransmitResult
}

sealed interface IrCaptureEvent {
    /** [carrierHz] is null when the hardware cannot measure it. */
    data class Captured(
        val timingsMicros: List<Int>,
        val carrierHz: Int?,
        val capturedAt: Long,
        val receiverInfo: String,
    ) : IrCaptureEvent

    data class Error(val reason: String) : IrCaptureEvent
}

/**
 * Receives signals from a physical remote. Android's ConsumerIrManager cannot receive, so this needs external
 * hardware (USB receiver, learning hub). No implementation exists yet and none may be simulated.
 */
interface IrReceiver {
    suspend fun startCapture(): Flow<IrCaptureEvent>

    suspend fun stopCapture()

    fun isAvailable(): Boolean
}
