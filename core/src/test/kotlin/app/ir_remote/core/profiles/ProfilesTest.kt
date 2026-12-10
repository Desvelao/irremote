package app.ir_remote.core.profiles

import app.ir_remote.core.ir.defaultProtocolRegistry
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfilesTest {
    private val registry = defaultProtocolRegistry()
    private val all = BundledProfiles.all

    @Test
    fun idsAreUnique() {
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { p -> assertEquals(p.commands.size, p.commands.map { it.id }.toSet().size, p.id) }
    }

    @Test
    fun everyCommandIsValidAndRoundTripsThroughItsProtocol() {
        for (p in all) {
            assertEquals(ProfileSource.BUNDLED, p.source)
            assertTrue(p.commands.any { it.id == CommandIds.POWER }, "${p.id} has power")
            for (c in p.commands) {
                val s = c.signal as ProtocolSignal
                assertTrue(s.validate().isEmpty(), "${p.id}/${c.id}")
                val proto = assertNotNull(registry.find(s.protocol), "${p.id} protocol")
                assertEquals(p.protocol, proto.id)
                val raw = assertNotNull(proto.encode(s), "${p.id}/${c.id} encodes")
                assertTrue(raw.validate().isEmpty(), "${p.id}/${c.id} raw valid")
                val back = assertNotNull(proto.decode(raw), "${p.id}/${c.id} decodes")
                assertEquals(s.address, back.address)
                assertEquals(s.command, back.command)
            }
        }
    }

    @Test
    fun lgPowerIsTheKnownNecFrame() {
        val power = BundledProfiles.lgTv.commands.first { it.id == CommandIds.POWER }.signal as ProtocolSignal
        assertEquals("nec", power.protocol)
        assertEquals(0x04L, power.address)
        assertEquals(0x08L, power.command)
        val raw = registry.find("nec")!!.encode(power)!!
        val bits = (0 until 32).map { if (raw.timingsMicros[3 + it * 2] > 1000) 1 else 0 }
        assertEquals(listOf(0x04, 0xFB, 0x08, 0xF7), bits.chunked(8).map { b -> b.indices.sumOf { b[it] shl it } })
    }

    @Test
    fun lgDigitsAreContiguous() {
        val codes = (0..9).map { n ->
            (BundledProfiles.lgTv.commands.first { it.id == CommandIds.digit(n) }.signal as ProtocolSignal).command
        }
        assertEquals((0x10L..0x19L).toList(), codes)
    }

    @Test
    fun manufacturersAreListedPerCategory() {
        assertEquals(listOf("LG", "Philips", "Samsung", "Sony"), ProfileSearch.manufacturers(all, DeviceCategory.TV))
        assertEquals(listOf("LG", "Sony"), ProfileSearch.manufacturers(all, DeviceCategory.AUDIO))
        assertEquals(listOf("Epson", "Optoma"), ProfileSearch.manufacturers(all, DeviceCategory.PROJECTOR))
        assertEquals(listOf("LG", "Sony"), ProfileSearch.manufacturers(all, DeviceCategory.MEDIA_PLAYER))
        assertTrue(ProfileSearch.manufacturers(all, DeviceCategory.AIR_CONDITIONER).isEmpty())
    }

    @Test
    fun searchFiltersIgnoringCase() {
        assertEquals(listOf("lg_tv_nec_04"), ProfileSearch.search(all, category = DeviceCategory.TV, manufacturer = "lg").map { it.id })
        assertEquals(listOf("samsung_tv_samsung_07"), ProfileSearch.search(all, query = "SAMSUNG32").map { it.id })
        assertEquals(4, ProfileSearch.search(all, category = DeviceCategory.TV).size)
        assertTrue(ProfileSearch.search(all, category = DeviceCategory.FAN).isEmpty())
        assertTrue(ProfileSearch.search(all, query = "zzz").isEmpty())
    }

    @Test
    fun codeTestingWalksCandidatesAndStopsOnMatch() {
        val t = CodeTesting(listOf(BundledProfiles.lgTv, BundledProfiles.samsungTv))
        assertEquals("lg_tv_nec_04", t.current?.id)
        assertEquals(CommandIds.POWER, t.testCommand()?.id)
        t.next()
        assertEquals("samsung_tv_samsung_07", t.current?.id)
        assertEquals(2, t.position)
        t.worked()
        assertEquals("samsung_tv_samsung_07", t.selected?.id)
        assertNull(t.current)
        assertFalse(t.exhausted)
        t.next()
        assertEquals("samsung_tv_samsung_07", t.selected?.id)
    }

    @Test
    fun codeTestingExhaustsWithoutMatch() {
        val t = CodeTesting(listOf(BundledProfiles.lgTv))
        t.next()
        assertTrue(t.exhausted)
        assertNull(t.selected)
        assertNull(t.testCommand())
        assertTrue(CodeTesting(emptyList()).exhausted)
    }
}
