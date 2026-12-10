package app.ir_remote.core.ir

import app.ir_remote.core.ir.protocols.Nec
import app.ir_remote.core.ir.protocols.Rc5
import app.ir_remote.core.ir.protocols.Sony
import app.ir_remote.core.model.ProtocolSignal
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProtocolsTest {
    private val registry = defaultProtocolRegistry()

    private fun roundTrip(s: ProtocolSignal) {
        val p = registry.find(s.protocol)!!
        val raw = assertNotNull(p.encode(s), "encode ${s.protocol}")
        assertTrue(raw.validate().isEmpty(), "valid ${s.protocol}: ${raw.validate()}")
        val back = assertNotNull(p.decode(raw), "decode ${s.protocol}")
        assertEquals(s.address, back.address)
        assertEquals(s.command, back.command)
    }

    @Test
    fun everyProtocolRoundTrips() {
        roundTrip(ProtocolSignal("nec", 0x04, 0x08))
        roundTrip(ProtocolSignal("nec", 0xFF, 0x00))
        roundTrip(ProtocolSignal("nec_ext", 0x1234, 0x56))
        roundTrip(ProtocolSignal("samsung", 0x07, 0x02))
        roundTrip(ProtocolSignal("sony", 0x01, 0x15, 12))
        roundTrip(ProtocolSignal("sony", 0x1A, 0x7F, 15))
        roundTrip(ProtocolSignal("sony", 0x1FFF, 0x00, 20))
        roundTrip(ProtocolSignal("rc5", 0x05, 0x35))
        roundTrip(ProtocolSignal("rc5", 0x1F, 0x7F))
        roundTrip(ProtocolSignal("rc5", 0x00, 0x00))
        roundTrip(ProtocolSignal("rc6", 0x00, 0x0C))
        roundTrip(ProtocolSignal("rc6", 0xFF, 0xA5))
        roundTrip(ProtocolSignal("panasonic", (0x2002L shl 12) or 0x080, 0x3D))
        roundTrip(ProtocolSignal("jvc", 0x03, 0x17))
        roundTrip(ProtocolSignal("pioneer", 0xA5, 0x1B))
        roundTrip(ProtocolSignal("mitsubishi", 0x23, 0xCB))
    }

    @Test
    fun necMatchesSpecFrame() {
        // Address 0x04, command 0x08: bytes 04 FB 08 F7, least significant bit first.
        val raw = assertNotNull(Nec.encode(ProtocolSignal("nec", 0x04, 0x08)))
        assertEquals(38_000, raw.frequencyHz)
        assertEquals(2 + 64 + 1, raw.timingsMicros.size)
        assertEquals(listOf(9000, 4500), raw.timingsMicros.take(2))
        val spaces = (0 until 32).map { raw.timingsMicros[3 + it * 2] }
        val bits = spaces.map { if (it == 1690) 1 else 0 }
        val bytes = bits.chunked(8).map { b -> b.indices.sumOf { b[it] shl it } }
        assertEquals(listOf(0x04, 0xFB, 0x08, 0xF7), bytes)
        assertContentEquals(listOf(9000, 2250, 560), raw.repeat)
    }

    @Test
    fun sonyUsesPulseWidthAndTwelveBits() {
        val raw = assertNotNull(Sony.encode(ProtocolSignal("sony", 1, 0x15)))
        assertEquals(40_000, raw.frequencyHz)
        assertEquals(2 + 12 + 11, raw.timingsMicros.size)
        assertEquals(listOf(2400, 600), raw.timingsMicros.take(2))
        // command 0x15 = 0b0010101, least significant bit first: 1,0,1,0,1,0,0
        assertEquals(listOf(1200, 600, 1200, 600, 1200, 600, 600), (0 until 7).map { raw.timingsMicros[2 + it * 2] })
    }

    @Test
    fun rc5StartsWithMarkAndAlternates() {
        val raw = assertNotNull(Rc5.encode(ProtocolSignal("rc5", 5, 35)))
        assertEquals(36_000, raw.frequencyHz)
        assertTrue(raw.timingsMicros.all { it % 889 == 0 })
    }

    @Test
    fun wrongCarrierDoesNotDecode() {
        val raw = assertNotNull(Nec.encode(ProtocolSignal("nec", 1, 2)))
        assertNull(Nec.decode(raw.copy(frequencyHz = 56_000)))
        // Same framing at 40 kHz is Pioneer, not NEC.
        assertNull(Nec.decode(raw.copy(frequencyHz = 40_000)))
        assertEquals("pioneer", registry.all().firstNotNullOf { it.decode(raw.copy(frequencyHz = 40_000)) }.protocol)
    }

    @Test
    fun corruptedFramesAreRejected() {
        val raw = assertNotNull(Nec.encode(ProtocolSignal("nec", 0x10, 0x20)))
        val bad = raw.timingsMicros.toMutableList().also { it[3] = if (it[3] == 560) 1690 else 560 }
        assertNull(Nec.decode(raw.copy(timingsMicros = bad)))
        assertNull(Nec.decode(raw.copy(timingsMicros = raw.timingsMicros.dropLast(5))))
    }

    @Test
    fun fieldsOutOfRangeAreNotEncoded() {
        assertNull(Nec.encode(ProtocolSignal("nec", 0x100, 0)))
        assertNull(Nec.encode(ProtocolSignal("nec", 0, null)))
        assertNull(Nec.encode(ProtocolSignal("samsung", 0, 0)))
        assertNull(Rc5.encode(ProtocolSignal("rc5", 32, 0)))
        assertNull(Sony.encode(ProtocolSignal("sony", 0, 0, 13)))
        // Plain NEC addresses must not be sent as NEC extended.
        assertNull(registry.find("nec_ext")!!.encode(ProtocolSignal("nec_ext", 0xFB04, 1)))
    }
}
