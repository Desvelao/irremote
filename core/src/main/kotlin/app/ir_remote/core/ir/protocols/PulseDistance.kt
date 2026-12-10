package app.ir_remote.core.ir.protocols

import app.ir_remote.core.ir.IrProtocol
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal

/**
 * Protocols that send a fixed-length value as a constant mark followed by a short or long space (NEC and
 * relatives). [pack] maps fields to the bit value and [unpack] checks and splits it again.
 */
internal class PulseDistanceProtocol(
    override val id: String,
    private val carrierHz: Int,
    private val headerMark: Int,
    private val headerSpace: Int,
    private val bitMark: Int,
    private val oneSpace: Int,
    private val zeroSpace: Int,
    private val bits: Int,
    private val msbFirst: Boolean,
    private val repeatOf: (List<Int>) -> List<Int>?,
    private val pack: (ProtocolSignal) -> Long?,
    private val unpack: (Long) -> ProtocolSignal?,
) : IrProtocol {
    private val hasHeader = headerMark > 0

    override fun encode(signal: ProtocolSignal): RawSignal? {
        if (signal.protocol != id) return null
        if (signal.bitLength != null && signal.bitLength != bits) return null
        val value = pack(signal) ?: return null
        val hz = signal.frequencyHz ?: carrierHz
        val t = ArrayList<Int>()
        if (hasHeader) {
            t += headerMark
            t += headerSpace
        }
        for (i in 0 until bits) {
            val shift = if (msbFirst) bits - 1 - i else i
            t += bitMark
            t += if ((value shr shift) and 1L == 1L) oneSpace else zeroSpace
        }
        t += bitMark
        return RawSignal(hz, t, repeatOf(t))
    }

    override fun decode(signal: RawSignal): ProtocolSignal? {
        if (!carrierMatches(signal.frequencyHz, carrierHz)) return null
        val t = signal.timingsMicros
        val head = if (hasHeader) 2 else 0
        val frame = head + bits * 2 + 1
        if (t.size != frame && t.size != frame + 1) return null
        if (hasHeader && !(near(t[0], headerMark) && near(t[1], headerSpace))) return null
        var value = 0L
        for (i in 0 until bits) {
            val mark = t[head + i * 2]
            val space = t[head + i * 2 + 1]
            if (!near(mark, bitMark)) return null
            val bit = when {
                near(space, oneSpace) -> 1L
                near(space, zeroSpace) -> 0L
                else -> return null
            }
            val shift = if (msbFirst) bits - 1 - i else i
            value = value or (bit shl shift)
        }
        if (!near(t[frame - 1], bitMark)) return null
        return unpack(value)?.copy(bitLength = bits, frequencyHz = signal.frequencyHz)
    }
}

private fun inv(b: Long): Long = b.inv() and 0xFF

private fun ProtocolSignal.inRange(maxAddress: Long, maxCommand: Long = 0xFF): Boolean {
    val a = address ?: return false
    val c = command ?: return false
    return a in 0..maxAddress && c in 0..maxCommand
}

private fun necValue(a: Long, c: Long) = a or (inv(a) shl 8) or (c shl 16) or (inv(c) shl 24)

private val necRepeat: (List<Int>) -> List<Int>? = { listOf(9000, 2250, 560) }
private val wholeFrame: (List<Int>) -> List<Int>? = { it }

/** NEC: 8-bit address and command, each followed by its inverse. 38 kHz. */
val Nec: IrProtocol = PulseDistanceProtocol(
    id = "nec", carrierHz = 38_000, headerMark = 9000, headerSpace = 4500, bitMark = 560,
    oneSpace = 1690, zeroSpace = 560, bits = 32, msbFirst = false, repeatOf = necRepeat,
    pack = { s -> if (s.inRange(0xFF)) necValue(s.address!!, s.command!!) else null },
    unpack = { v ->
        val a = v and 0xFF
        val c = (v shr 16) and 0xFF
        if (((v shr 8) and 0xFF) == inv(a) && ((v shr 24) and 0xFF) == inv(c)) ProtocolSignal("nec", a, c) else null
    },
)

/** NEC extended: 16-bit address (the second byte is not the inverse of the first), 8-bit command. 38 kHz. */
val NecExtended: IrProtocol = PulseDistanceProtocol(
    id = "nec_ext", carrierHz = 38_000, headerMark = 9000, headerSpace = 4500, bitMark = 560,
    oneSpace = 1690, zeroSpace = 560, bits = 32, msbFirst = false, repeatOf = necRepeat,
    pack = { s ->
        // Addresses whose bytes are inverses of each other are plain NEC and must use that protocol.
        if (!s.inRange(0xFFFF) || (s.address!! and 0xFF) == inv(s.address!! shr 8)) {
            null
        } else {
            s.address!! or (s.command!! shl 16) or (inv(s.command!!) shl 24)
        }
    },
    unpack = { v ->
        val a = v and 0xFFFF
        val c = (v shr 16) and 0xFF
        val plain = (a and 0xFF) == inv(a shr 8)
        if (!plain && ((v shr 24) and 0xFF) == inv(c)) ProtocolSignal("nec_ext", a, c) else null
    },
)

/** Pioneer: NEC framing on a 40 kHz carrier. */
val Pioneer: IrProtocol = PulseDistanceProtocol(
    id = "pioneer", carrierHz = 40_000, headerMark = 9000, headerSpace = 4500, bitMark = 560,
    oneSpace = 1690, zeroSpace = 560, bits = 32, msbFirst = false, repeatOf = necRepeat,
    pack = { s -> if (s.inRange(0xFF)) necValue(s.address!!, s.command!!) else null },
    unpack = { v ->
        val a = v and 0xFF
        val c = (v shr 16) and 0xFF
        if (((v shr 8) and 0xFF) == inv(a) && ((v shr 24) and 0xFF) == inv(c)) ProtocolSignal("pioneer", a, c) else null
    },
)

/** Samsung (Samsung32): the 8-bit address is sent twice, the command is followed by its inverse. 38 kHz. */
val Samsung: IrProtocol = PulseDistanceProtocol(
    id = "samsung", carrierHz = 38_000, headerMark = 4500, headerSpace = 4500, bitMark = 560,
    oneSpace = 1690, zeroSpace = 560, bits = 32, msbFirst = false, repeatOf = wholeFrame,
    pack = { s ->
        if (s.inRange(0xFF)) s.address!! or (s.address!! shl 8) or (s.command!! shl 16) or (inv(s.command!!) shl 24) else null
    },
    unpack = { v ->
        val a = v and 0xFF
        val c = (v shr 16) and 0xFF
        if (((v shr 8) and 0xFF) == a && ((v shr 24) and 0xFF) == inv(c)) ProtocolSignal("samsung", a, c) else null
    },
)

/** JVC: 8-bit address and command, no inverses. Repeats skip the header. 38 kHz. */
val Jvc: IrProtocol = PulseDistanceProtocol(
    id = "jvc", carrierHz = 38_000, headerMark = 8400, headerSpace = 4200, bitMark = 526,
    oneSpace = 1574, zeroSpace = 526, bits = 16, msbFirst = false, repeatOf = { it.drop(2) },
    pack = { s -> if (s.inRange(0xFF)) s.address!! or (s.command!! shl 8) else null },
    unpack = { v -> ProtocolSignal("jvc", v and 0xFF, (v shr 8) and 0xFF) },
)

/** Mitsubishi: 8-bit address and command, most significant bit first, no header. 40 kHz. */
val Mitsubishi: IrProtocol = PulseDistanceProtocol(
    id = "mitsubishi", carrierHz = 40_000, headerMark = 0, headerSpace = 0, bitMark = 300,
    oneSpace = 2100, zeroSpace = 900, bits = 16, msbFirst = true, repeatOf = wholeFrame,
    pack = { s -> if (s.inRange(0xFF)) (s.address!! shl 8) or s.command!! else null },
    unpack = { v -> ProtocolSignal("mitsubishi", (v shr 8) and 0xFF, v and 0xFF) },
)

private const val PANASONIC_BITS = 48

private fun xorNibbles(vendor: Long): Long {
    val b = (vendor and 0xFF) xor ((vendor shr 8) and 0xFF)
    return (b and 0xF) xor (b shr 4)
}

/**
 * Panasonic / Kaseikyo: 48 bits. `address` holds the 16-bit vendor code in bits 12..27 and the 12-bit
 * device/sub-device in bits 0..11; `command` is 8 bits. A parity nibble and a final XOR byte protect the frame.
 * 37 kHz.
 */
val Panasonic: IrProtocol = PulseDistanceProtocol(
    id = "panasonic", carrierHz = 37_000, headerMark = 3456, headerSpace = 1728, bitMark = 432,
    oneSpace = 1296, zeroSpace = 432, bits = PANASONIC_BITS, msbFirst = false, repeatOf = wholeFrame,
    pack = { s ->
        if (!s.inRange(0xFFFFFFF)) {
            null
        } else {
            val vendor = s.address!! shr 12
            val device = s.address!! and 0xFFF
            val b2 = xorNibbles(vendor) or ((device and 0xF) shl 4)
            val b3 = device shr 4
            val b4 = s.command!!
            vendor or (b2 shl 16) or (b3 shl 24) or (b4 shl 32) or ((b2 xor b3 xor b4) shl 40)
        }
    },
    unpack = { v ->
        val vendor = v and 0xFFFF
        val b2 = (v shr 16) and 0xFF
        val b3 = (v shr 24) and 0xFF
        val b4 = (v shr 32) and 0xFF
        val check = (v shr 40) and 0xFF
        if ((b2 and 0xF) != xorNibbles(vendor) || check != (b2 xor b3 xor b4)) {
            null
        } else {
            ProtocolSignal("panasonic", (vendor shl 12) or (b3 shl 4) or (b2 shr 4), b4)
        }
    },
)
