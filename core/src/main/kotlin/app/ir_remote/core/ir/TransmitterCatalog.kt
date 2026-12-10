package app.ir_remote.core.ir

import app.ir_remote.core.model.RawSignal

enum class TransmitterKind { BUILT_IN, USB, WIFI_HUB, BLUETOOTH }

/** One way of sending IR the user can pick. [id] is stored in settings, so it must never change once shipped. */
data class TransmitterEntry(val id: String, val kind: TransmitterKind, val transmitter: IrTransmitter)

/**
 * The transmitter currently chosen by the user. [IrSender] talks to this one object, so adding a driver never
 * touches the engine. If the stored choice no longer exists (a removed driver) it falls back to the built-in
 * emitter, and with no entries at all it reports that there is no hardware instead of pretending.
 */
class SelectedTransmitter(
    private val entries: () -> List<TransmitterEntry>,
    private val selectedId: () -> String?,
) : IrTransmitter {
    fun active(): TransmitterEntry? {
        val all = entries()
        return all.firstOrNull { it.id == selectedId() } ?: all.firstOrNull { it.kind == TransmitterKind.BUILT_IN } ?: all.firstOrNull()
    }

    override val name: String get() = active()?.transmitter?.name ?: "No transmitter"

    override fun availability(): Availability = active()?.transmitter?.availability() ?: Availability.NoHardware

    override fun supportedFrequencies(): List<FrequencyRange> = active()?.transmitter?.supportedFrequencies().orEmpty()

    override suspend fun transmit(signal: RawSignal): TransmitResult =
        active()?.transmitter?.transmit(signal) ?: TransmitResult.Failed("No transmitter is available")
}
