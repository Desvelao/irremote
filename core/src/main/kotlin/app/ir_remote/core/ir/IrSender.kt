package app.ir_remote.core.ir

import app.ir_remote.core.model.IrLimits
import app.ir_remote.core.model.IrSignal
import app.ir_remote.core.model.IrValidationError
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import kotlin.coroutines.cancellation.CancellationException

/** What a transmission is for, recorded in the log only. */
data class SendContext(val device: String? = null, val command: String? = null, val repeats: Int = 0)

/**
 * Validates a signal, resolves protocols, and hands raw timings to an [IrTransmitter]. Anything that cannot be sent
 * returns [TransmitResult.Failed] with a reason; success is only reported when the transmitter reports it.
 */
class IrSender(
    private val transmitter: IrTransmitter,
    private val registry: ProtocolRegistry,
    private val logger: TransmitLogger,
    private val clock: () -> Long,
) {
    suspend fun send(signal: IrSignal, context: SendContext = SendContext()): TransmitResult {
        val repeats = context.repeats.coerceIn(0, MAX_REPEATS)
        var protocol: String? = null
        var raw: RawSignal? = null
        val result = try {
            val errors = signal.validate()
            if (errors.isNotEmpty()) {
                fail(errors)
            } else {
                when (signal) {
                    is RawSignal -> raw = signal
                    is ProtocolSignal -> {
                        protocol = signal.protocol
                        raw = registry.find(signal.protocol)?.encode(signal)
                    }
                }
                if (raw == null) {
                    TransmitResult.Failed("Unknown protocol or fields it cannot represent: ${(signal as? ProtocolSignal)?.protocol}")
                } else {
                    transmitRaw(withRepeats(raw, repeats))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TransmitResult.Failed(e.message ?: e::class.simpleName.orEmpty())
        }
        logger.log(
            TransmitLogEntry(
                timestampMillis = clock(),
                device = context.device,
                command = context.command,
                protocol = protocol,
                frequencyHz = raw?.frequencyHz ?: signal.frequencyHz,
                timingCount = raw?.let { withRepeats(it, repeats).timingsMicros.size } ?: 0,
                repeats = repeats,
                transmitter = transmitter.name,
                sent = result is TransmitResult.Sent,
                error = (result as? TransmitResult.Failed)?.reason,
            ),
        )
        return result
    }

    private suspend fun transmitRaw(signal: RawSignal): TransmitResult {
        when (val a = transmitter.availability()) {
            Availability.Available -> Unit
            Availability.NoHardware -> return TransmitResult.Failed("This device has no IR hardware: ${transmitter.name}")
            is Availability.Unavailable -> return TransmitResult.Failed(a.reason)
        }
        val errors = signal.validate()
        if (errors.isNotEmpty()) return fail(errors)
        val ranges = transmitter.supportedFrequencies()
        if (ranges.none { signal.frequencyHz in it }) {
            return TransmitResult.Failed("Carrier ${signal.frequencyHz} Hz is not supported by ${transmitter.name}")
        }
        return transmitter.transmit(signal)
    }

    private fun fail(errors: List<IrValidationError>) =
        TransmitResult.Failed("Invalid signal: " + errors.joinToString { "${it.code} ${it.detail}".trim() })

    /** One pattern: the frame, then [repeats] copies of its repeat sequence, separated by [REPEAT_GAP_MICROS]. */
    private fun withRepeats(signal: RawSignal, repeats: Int): RawSignal {
        val rep = signal.repeat
        if (repeats == 0 || rep == null) return signal.copy(repeat = null)
        val out = ArrayList(signal.timingsMicros)
        repeat(repeats) {
            if (out.size % 2 == 1) out += REPEAT_GAP_MICROS
            out += rep
        }
        return RawSignal(signal.frequencyHz, out)
    }

    companion object {
        const val MAX_REPEATS = 5
        const val REPEAT_GAP_MICROS = 40_000
    }
}
