package app.ir_remote.core.model

import app.ir_remote.core.ir.InMemoryProtocolRegistry
import app.ir_remote.core.ir.IrProtocol
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProtocolRegistryTest {
    private class Fake(override val id: String) : IrProtocol {
        override fun encode(signal: ProtocolSignal): RawSignal? = null

        override fun decode(signal: RawSignal): ProtocolSignal? = null
    }

    @Test
    fun findsRegisteredProtocolById() {
        val registry = InMemoryProtocolRegistry(listOf(Fake("nec"), Fake("rc5")))
        assertEquals("rc5", registry.find("rc5")?.id)
        assertEquals(2, registry.all().size)
    }

    @Test
    fun unknownProtocolIsNull() = assertNull(InMemoryProtocolRegistry().find("nec"))

    @Test
    fun categoriesAreOpenIds() = assertEquals("tv", DeviceCategory.TV.id)
}
