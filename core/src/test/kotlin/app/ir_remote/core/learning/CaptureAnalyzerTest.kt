package app.ir_remote.core.learning

import app.ir_remote.core.ir.IrCaptureEvent
import app.ir_remote.core.ir.defaultProtocolRegistry
import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.core.model.ProtocolSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CaptureAnalyzerTest {
    private val registry = defaultProtocolRegistry()
    private val analyzer = CaptureAnalyzer(registry)

    private fun capture(timings: List<Int>, carrier: Int?) = IrCaptureEvent.Captured(timings, carrier, 0L, "test receiver")

    @Test
    fun knownFrameIsDecodedAndRawKept() {
        val raw = registry.find("nec")!!.encode(ProtocolSignal("nec", 4, 8))!!
        val a = analyzer.analyze(capture(raw.timingsMicros + 40_000, 38_000))
        assertEquals(DecodingStatus.DECODED, a.status)
        assertEquals("nec", a.protocol)
        assertEquals(raw.timingsMicros, a.raw!!.timingsMicros)
        assertEquals(false, a.carrierAssumed)
    }

    @Test
    fun missingCarrierIsAssumedAndFlagged() {
        val raw = registry.find("nec")!!.encode(ProtocolSignal("nec", 4, 8))!!
        val a = analyzer.analyze(capture(raw.timingsMicros, null))
        assertTrue(a.carrierAssumed)
        assertEquals(DEFAULT_CARRIER_HZ, a.raw!!.frequencyHz)
    }

    @Test
    fun unknownSignalKeepsRawAndIsNotGuessed() {
        val a = analyzer.analyze(capture(listOf(700, 300, 700, 900, 300, 300, 500), 36_000))
        assertEquals(DecodingStatus.UNKNOWN_PROTOCOL, a.status)
        assertNull(a.decoded)
        assertNotNull(a.raw)
    }

    @Test
    fun unusableCaptureFailsWithoutRaw() {
        val a = analyzer.analyze(capture(listOf(500), 38_000))
        assertEquals(DecodingStatus.FAILED, a.status)
        assertNull(a.raw)
        assertTrue(a.problems.isNotEmpty())
    }
}
