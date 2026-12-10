package app.ir_remote.core.model

import app.ir_remote.core.model.IrValidationError.Code
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SignalTest {
    // Illustrative timings, not a real captured remote command.
    private val ok = RawSignal(38_000, listOf(9000, 4500, 560, 560, 560, 1690))

    @Test
    fun validRawSignalHasNoErrors() = assertTrue(ok.validate().isEmpty())

    @Test
    fun frequencyOutOfRangeIsRejected() {
        assertEquals(listOf(Code.FREQUENCY_OUT_OF_RANGE), ok.copy(frequencyHz = 455_000).validate().map { it.code })
        assertEquals(listOf(Code.FREQUENCY_OUT_OF_RANGE), ok.copy(frequencyHz = 0).validate().map { it.code })
    }

    @Test
    fun tooFewTimingsIsRejected() =
        assertEquals(listOf(Code.TOO_FEW_TIMINGS), ok.copy(timingsMicros = listOf(500)).validate().map { it.code })

    @Test
    fun nonPositiveTimingIsRejected() =
        assertTrue(Code.TIMING_NOT_POSITIVE in ok.copy(timingsMicros = listOf(9000, 0, 560)).validate().map { it.code })

    @Test
    fun overlongTimingIsRejected() =
        assertTrue(Code.TIMING_TOO_LONG in ok.copy(timingsMicros = listOf(9000, 200_000)).validate().map { it.code })

    @Test
    fun tooManyTimingsIsRejected() =
        assertTrue(Code.TOO_MANY_TIMINGS in ok.copy(timingsMicros = List(2_001) { 500 }).validate().map { it.code })

    @Test
    fun totalDurationIsLimited() {
        val longButEachOk = List(100) { 50_000 } // 5 s
        assertTrue(Code.TOTAL_TOO_LONG in ok.copy(timingsMicros = longButEachOk).validate().map { it.code })
    }

    @Test
    fun repeatSequenceIsValidatedToo() =
        assertTrue(Code.TIMING_NOT_POSITIVE in ok.copy(repeat = listOf(9000, -1)).validate().map { it.code })

    @Test
    fun protocolSignalNeedsProtocolAndCommand() {
        assertTrue(ProtocolSignal("nec", address = 0x04, command = 0x08).validate().isEmpty())
        val codes = ProtocolSignal("", address = null, command = null).validate().map { it.detail }
        assertEquals(listOf("protocol", "command"), codes)
    }

    @Test
    fun protocolSignalFrequencyIsChecked() =
        assertEquals(
            listOf(Code.FREQUENCY_OUT_OF_RANGE),
            ProtocolSignal("nec", 1, 2, frequencyHz = 1).validate().map { it.code },
        )
}
