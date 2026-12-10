package app.ir_remote.core.ir.protocols

import app.ir_remote.core.ir.IrProtocol
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal

private fun bitsOf(value: Long, count: Int): List<Boolean> = (count - 1 downTo 0).map { (value shr it) and 1L == 1L }

private fun List<Boolean>.toLong(): Long = fold(0L) { acc, b -> (acc shl 1) or if (b) 1L else 0L }

/**
 * Philips RC-5: 14 bits (start, field, toggle, 5-bit address, 6-bit command) Manchester coded with 889 us half
 * bits. `command` is 0..127: the 7th bit travels in the field bit, inverted. The toggle bit is always sent as 0.
 * 36 kHz.
 */
object Rc5 : IrProtocol {
    override val id = "rc5"
    private const val CARRIER = 36_000
    private const val UNIT = 889
    private const val BITS = 14

    override fun encode(signal: ProtocolSignal): RawSignal? {
        if (signal.protocol != id || (signal.bitLength != null && signal.bitLength != BITS)) return null
        val a = signal.address ?: return null
        val c = signal.command ?: return null
        if (a !in 0..31 || c !in 0..127) return null
        val bits = listOf(true, c < 64, false) + bitsOf(a, 5) + bitsOf(c and 0x3F, 6)
        val levels = bits.flatMap { if (it) listOf(false, true) else listOf(true, false) }
        return RawSignal(signal.frequencyHz ?: CARRIER, levelsToTimings(levels, UNIT))
    }

    override fun decode(signal: RawSignal): ProtocolSignal? {
        if (!carrierMatches(signal.frequencyHz, CARRIER)) return null
        // The first half bit is silence, and the final one may have been dropped by the receiver.
        val levels = listOf(false) + (timingsToLevels(signal.timingsMicros, UNIT) ?: return null)
        val padded = if (levels.size == BITS * 2 - 1) levels + false else levels
        if (padded.size != BITS * 2) return null
        val bits = padded.chunked(2).map {
            when {
                !it[0] && it[1] -> true
                it[0] && !it[1] -> false
                else -> return null
            }
        }
        if (!bits[0]) return null
        val address = bits.subList(3, 8).toLong()
        val command = bits.subList(8, 14).toLong() or if (bits[1]) 0L else 64L
        return ProtocolSignal(id, address, command, BITS, signal.frequencyHz)
    }
}

/**
 * Philips RC-6 mode 0: leader, start bit, 3 mode bits, double-width trailer (toggle) bit, 8-bit address and
 * 8-bit command, Manchester coded with 444 us half bits. The toggle bit is always sent as 0. 36 kHz.
 */
object Rc6 : IrProtocol {
    override val id = "rc6"
    private const val CARRIER = 36_000
    private const val UNIT = 444
    private const val BITS = 21
    private const val UNITS = 52

    private fun bit(b: Boolean) = if (b) listOf(true, false) else listOf(false, true)

    override fun encode(signal: ProtocolSignal): RawSignal? {
        if (signal.protocol != id || (signal.bitLength != null && signal.bitLength != BITS)) return null
        val a = signal.address ?: return null
        val c = signal.command ?: return null
        if (a !in 0..255 || c !in 0..255) return null
        val levels = List(6) { true } + List(2) { false } + bit(true) + List(3) { false }.flatMap { bit(it) } +
            listOf(false, false, true, true) + (bitsOf(a, 8) + bitsOf(c, 8)).flatMap { bit(it) }
        return RawSignal(signal.frequencyHz ?: CARRIER, levelsToTimings(levels, UNIT))
    }

    override fun decode(signal: RawSignal): ProtocolSignal? {
        if (!carrierMatches(signal.frequencyHz, CARRIER)) return null
        var levels = timingsToLevels(signal.timingsMicros, UNIT) ?: return null
        if (levels.size == UNITS - 1) levels = levels + false
        if (levels.size != UNITS) return null
        if (levels.subList(0, 6).any { !it } || levels[6] || levels[7]) return null
        // Start bit 1, then mode 000.
        if (!(levels[8] && !levels[9])) return null
        for (i in 0 until 3) if (!(!levels[10 + i * 2] && levels[11 + i * 2])) return null
        // Trailer (toggle 0) is two units of space, two of mark.
        if (levels[16] || levels[17] || !levels[18] || !levels[19]) return null
        val data = levels.subList(20, UNITS).chunked(2).map {
            when {
                it[0] && !it[1] -> true
                !it[0] && it[1] -> false
                else -> return null
            }
        }
        return ProtocolSignal(id, data.subList(0, 8).toLong(), data.subList(8, 16).toLong(), BITS, signal.frequencyHz)
    }
}
