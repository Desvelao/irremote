package app.ir_remote.core.ir.protocols

import app.ir_remote.core.ir.IrProtocol
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal

/**
 * Sony SIRC, 12, 15 or 20 bits (`bitLength`, default 12). The 7-bit command is sent first, then the address
 * (5, 8 or 13 bits), least significant bit first, pulse-width coded. 40 kHz.
 */
object Sony : IrProtocol {
    override val id = "sony"
    private const val CARRIER = 40_000
    private const val HEADER = 2400
    private const val UNIT = 600
    private val lengths = mapOf(12 to 5, 15 to 8, 20 to 13)

    override fun encode(signal: ProtocolSignal): RawSignal? {
        if (signal.protocol != id) return null
        val bits = signal.bitLength ?: 12
        val addressBits = lengths[bits] ?: return null
        val a = signal.address ?: return null
        val c = signal.command ?: return null
        if (c !in 0..0x7F || a !in 0 until (1L shl addressBits)) return null
        val value = c or (a shl 7)
        val t = arrayListOf(HEADER, UNIT)
        for (i in 0 until bits) {
            t += if ((value shr i) and 1L == 1L) 2 * UNIT else UNIT
            if (i < bits - 1) t += UNIT
        }
        return RawSignal(signal.frequencyHz ?: CARRIER, t, t)
    }

    override fun decode(signal: RawSignal): ProtocolSignal? {
        if (!carrierMatches(signal.frequencyHz, CARRIER)) return null
        val t = signal.timingsMicros
        if (t.size < 3 || !near(t[0], HEADER) || !near(t[1], UNIT)) return null
        // Header (2) + n marks + n-1 spaces, optionally followed by one trailing space.
        val bits = if (t.size % 2 == 1) (t.size - 1) / 2 else (t.size - 2) / 2
        if (bits !in lengths) return null
        var value = 0L
        for (i in 0 until bits) {
            val mark = t[2 + i * 2]
            val bit = when {
                near(mark, 2 * UNIT) -> 1L
                near(mark, UNIT) -> 0L
                else -> return null
            }
            value = value or (bit shl i)
            if (i < bits - 1 && !near(t[3 + i * 2], UNIT)) return null
        }
        return ProtocolSignal(id, value shr 7, value and 0x7F, bits, signal.frequencyHz)
    }
}
