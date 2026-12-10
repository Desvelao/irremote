package app.ir_remote.core.model

/** Limits applied to every IR signal before it can be stored or sent. Imported data goes through the same checks. */
object IrLimits {
    const val MIN_FREQUENCY_HZ = 10_000
    const val MAX_FREQUENCY_HZ = 100_000
    const val MIN_TIMINGS = 2
    const val MAX_TIMINGS = 2_000
    const val MAX_TIMING_MICROS = 100_000
    const val MAX_TOTAL_MICROS = 1_000_000L
}

/** One reason a signal is not acceptable. Stable [code] so the UI can map it to a string resource. */
data class IrValidationError(val code: Code, val detail: String = "") {
    enum class Code {
        FREQUENCY_OUT_OF_RANGE,
        TOO_FEW_TIMINGS,
        TOO_MANY_TIMINGS,
        TIMING_NOT_POSITIVE,
        TIMING_TOO_LONG,
        TOTAL_TOO_LONG,
        MISSING_PROTOCOL_FIELD,
    }
}

/** What a command sends: either a known protocol with its fields, or raw timings. */
sealed interface IrSignal {
    val frequencyHz: Int?

    fun validate(): List<IrValidationError>
}

/**
 * Raw on/off timings in microseconds, starting with a mark (carrier on). Used for learned and unknown signals.
 * [repeat] is an optional timing sequence sent again while a key is held.
 */
data class RawSignal(
    override val frequencyHz: Int,
    val timingsMicros: List<Int>,
    val repeat: List<Int>? = null,
) : IrSignal {
    override fun validate(): List<IrValidationError> = buildList {
        if (frequencyHz !in IrLimits.MIN_FREQUENCY_HZ..IrLimits.MAX_FREQUENCY_HZ) {
            add(IrValidationError(IrValidationError.Code.FREQUENCY_OUT_OF_RANGE, frequencyHz.toString()))
        }
        addAll(validateTimings(timingsMicros))
        repeat?.let { addAll(validateTimings(it)) }
    }

    private fun validateTimings(t: List<Int>): List<IrValidationError> = buildList {
        if (t.size < IrLimits.MIN_TIMINGS) add(IrValidationError(IrValidationError.Code.TOO_FEW_TIMINGS, t.size.toString()))
        if (t.size > IrLimits.MAX_TIMINGS) add(IrValidationError(IrValidationError.Code.TOO_MANY_TIMINGS, t.size.toString()))
        val bad = t.indexOfFirst { it <= 0 }
        if (bad >= 0) add(IrValidationError(IrValidationError.Code.TIMING_NOT_POSITIVE, "index $bad"))
        val long = t.indexOfFirst { it > IrLimits.MAX_TIMING_MICROS }
        if (long >= 0) add(IrValidationError(IrValidationError.Code.TIMING_TOO_LONG, "index $long"))
        if (t.sumOf { it.toLong() } > IrLimits.MAX_TOTAL_MICROS) add(IrValidationError(IrValidationError.Code.TOTAL_TOO_LONG))
    }
}

/**
 * A command of a known protocol. The encoder for [protocol] turns it into timings (Phase 2). Which fields a
 * protocol needs differs, so unused ones stay null; protocols are never assumed to be interchangeable.
 */
data class ProtocolSignal(
    val protocol: String,
    val address: Long?,
    val command: Long?,
    val bitLength: Int? = null,
    override val frequencyHz: Int? = null,
) : IrSignal {
    override fun validate(): List<IrValidationError> = buildList {
        if (protocol.isBlank()) add(IrValidationError(IrValidationError.Code.MISSING_PROTOCOL_FIELD, "protocol"))
        if (command == null) add(IrValidationError(IrValidationError.Code.MISSING_PROTOCOL_FIELD, "command"))
        frequencyHz?.let {
            if (it !in IrLimits.MIN_FREQUENCY_HZ..IrLimits.MAX_FREQUENCY_HZ) {
                add(IrValidationError(IrValidationError.Code.FREQUENCY_OUT_OF_RANGE, it.toString()))
            }
        }
    }
}
