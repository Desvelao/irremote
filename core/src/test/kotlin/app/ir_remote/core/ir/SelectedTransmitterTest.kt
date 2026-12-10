package app.ir_remote.core.ir

import app.ir_remote.core.model.RawSignal
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SelectedTransmitterTest {
    private class Fake(override val name: String, val availability: Availability = Availability.Available) : IrTransmitter {
        val sent = mutableListOf<RawSignal>()
        override fun availability() = availability
        override fun supportedFrequencies() = listOf(FrequencyRange(30_000, 60_000))
        override suspend fun transmit(signal: RawSignal): TransmitResult { sent += signal; return TransmitResult.Sent }
    }

    private val builtIn = Fake("Built-in")
    private val usb = Fake("USB dongle", Availability.Unavailable("unplugged"))
    private val entries = listOf(TransmitterEntry("builtin", TransmitterKind.BUILT_IN, builtIn), TransmitterEntry("usb1", TransmitterKind.USB, usb))
    private val signal = RawSignal(38_000, listOf(500, 500))

    @Test
    fun delegatesToTheChosenEntry() = runTest {
        val s = SelectedTransmitter({ entries }, { "usb1" })
        assertEquals("USB dongle", s.name)
        assertEquals(Availability.Unavailable("unplugged"), s.availability())
        s.transmit(signal)
        assertEquals(1, usb.sent.size)
        assertEquals(0, builtIn.sent.size)
    }

    @Test
    fun fallsBackToBuiltInWhenChoiceIsMissingOrUnset() = runTest {
        for (id in listOf(null, "gone")) {
            val s = SelectedTransmitter({ entries }, { id })
            assertEquals("Built-in", s.name)
            assertEquals(listOf(FrequencyRange(30_000, 60_000)), s.supportedFrequencies())
        }
    }

    @Test
    fun withoutEntriesItReportsNoHardwareAndFailsHonestly() = runTest {
        val s = SelectedTransmitter({ emptyList() }, { null })
        assertEquals(Availability.NoHardware, s.availability())
        assertEquals(emptyList(), s.supportedFrequencies())
        assertIs<TransmitResult.Failed>(s.transmit(signal))
    }

    @Test
    fun followsChangesOfTheChoice() {
        var id: String? = "builtin"
        val s = SelectedTransmitter({ entries }, { id })
        assertEquals("Built-in", s.name)
        id = "usb1"
        assertEquals("USB dongle", s.name)
    }
}
