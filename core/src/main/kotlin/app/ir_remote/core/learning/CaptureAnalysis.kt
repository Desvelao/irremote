package app.ir_remote.core.learning

import app.ir_remote.core.ir.IrCaptureEvent
import app.ir_remote.core.ir.ProtocolRegistry
import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal

/**
 * What a capture turned out to be. [raw] is always kept exactly as captured (after dropping a trailing gap), so a
 * command can be replayed even when [decoded] is null.
 */
data class CaptureAnalysis(
    val raw: RawSignal?,
    val decoded: ProtocolSignal?,
    val status: DecodingStatus,
    /** True when the receiver gave no carrier and [DEFAULT_CARRIER_HZ] was assumed. */
    val carrierAssumed: Boolean,
    val problems: List<String> = emptyList(),
) {
    val protocol: String? get() = decoded?.protocol
}

const val DEFAULT_CARRIER_HZ = 38_000

/** Turns captured timings into a replayable raw signal and tries every registered protocol on it. */
class CaptureAnalyzer(private val registry: ProtocolRegistry) {
    fun analyze(event: IrCaptureEvent.Captured): CaptureAnalysis {
        val timings = event.timingsMicros.toMutableList()
        // A receiver reports the idle time after the frame as a last space. A signal must end with a mark.
        if (timings.size % 2 == 0 && timings.isNotEmpty()) timings.removeAt(timings.lastIndex)
        val carrier = event.carrierHz ?: DEFAULT_CARRIER_HZ
        val raw = RawSignal(carrier, timings)
        val errors = raw.validate()
        if (errors.isNotEmpty()) {
            return CaptureAnalysis(null, null, DecodingStatus.FAILED, event.carrierHz == null, errors.map { "${it.code} ${it.detail}".trim() })
        }
        val decoded = registry.all().firstNotNullOfOrNull { it.decode(raw) }
        return CaptureAnalysis(
            raw = raw,
            decoded = decoded,
            status = if (decoded != null) DecodingStatus.DECODED else DecodingStatus.UNKNOWN_PROTOCOL,
            carrierAssumed = event.carrierHz == null,
        )
    }
}
