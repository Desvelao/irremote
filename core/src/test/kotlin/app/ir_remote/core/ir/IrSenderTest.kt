package app.ir_remote.core.ir

import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class IrSenderTest {
    private class FakeTransmitter(
        var availability: Availability = Availability.Available,
        var ranges: List<FrequencyRange> = listOf(FrequencyRange(30_000, 60_000)),
        var throwOnTransmit: Throwable? = null,
    ) : IrTransmitter {
        override val name = "Fake"
        val sent = mutableListOf<RawSignal>()

        override fun availability() = availability

        override fun supportedFrequencies() = ranges

        override suspend fun transmit(signal: RawSignal): TransmitResult {
            throwOnTransmit?.let { throw it }
            sent += signal
            return TransmitResult.Sent
        }
    }

    private val log = mutableListOf<TransmitLogEntry>()
    private val tx = FakeTransmitter()
    private val sender = IrSender(tx, defaultProtocolRegistry(), { log += it }, { 1234L })

    @Test
    fun sendsProtocolSignalAndLogsIt() = runTest {
        val r = sender.send(ProtocolSignal("nec", 4, 8), SendContext(device = "TV", command = "Power"))
        assertEquals(TransmitResult.Sent, r)
        assertEquals(67, tx.sent.single().timingsMicros.size)
        val e = log.single()
        assertEquals(1234L, e.timestampMillis)
        assertEquals("nec", e.protocol)
        assertEquals(38_000, e.frequencyHz)
        assertEquals(67, e.timingCount)
        assertEquals("TV", e.device)
        assertTrue(e.sent)
    }

    @Test
    fun cancellationIsNotReportedAsAFailedSend() = runTest {
        val cancelling = IrSender(FakeTransmitter(throwOnTransmit = kotlinx.coroutines.CancellationException("stop")), defaultProtocolRegistry(), { log += it }, { 1L })
        assertFailsWith<kotlinx.coroutines.CancellationException> { cancelling.send(ProtocolSignal("nec", 4, 8)) }
    }

    @Test
    fun repeatsAreAppendedWithGap() = runTest {
        sender.send(ProtocolSignal("nec", 4, 8), SendContext(repeats = 2))
        val t = tx.sent.single().timingsMicros
        assertEquals(67 + 1 + 3 + 1 + 3, t.size)
        assertEquals(IrSender.REPEAT_GAP_MICROS, t[67])
        assertEquals(2, log.single().repeats)
    }

    @Test
    fun noHardwareFailsWithoutSending() = runTest {
        tx.availability = Availability.NoHardware
        val r = sender.send(RawSignal(38_000, listOf(500, 500)))
        assertIs<TransmitResult.Failed>(r)
        assertTrue(tx.sent.isEmpty())
        assertEquals(false, log.single().sent)
    }

    @Test
    fun unavailableReasonIsReported() = runTest {
        tx.availability = Availability.Unavailable("permission missing")
        assertEquals(TransmitResult.Failed("permission missing"), sender.send(RawSignal(38_000, listOf(500, 500))))
    }

    @Test
    fun unsupportedFrequencyFails() = runTest {
        assertIs<TransmitResult.Failed>(sender.send(RawSignal(36_000, listOf(500, 500)).copy(frequencyHz = 70_000)))
        assertTrue(tx.sent.isEmpty())
    }

    @Test
    fun invalidSignalsFail() = runTest {
        assertIs<TransmitResult.Failed>(sender.send(RawSignal(5, listOf(500, 500))))
        assertIs<TransmitResult.Failed>(sender.send(RawSignal(38_000, listOf(500))))
        assertIs<TransmitResult.Failed>(sender.send(ProtocolSignal("nope", 1, 1)))
        assertIs<TransmitResult.Failed>(sender.send(ProtocolSignal("nec", 999, 1)))
        assertTrue(tx.sent.isEmpty())
        assertEquals(4, log.size)
    }
}
