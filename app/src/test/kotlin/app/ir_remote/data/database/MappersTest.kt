package app.ir_remote.data.database

import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.LearnedSignal
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.RemoteProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MappersTest {
    // Illustrative timings, not a real captured remote command.
    private val raw = RawSignal(38_000, listOf(9000, 4500, 560, 560), repeat = listOf(9000, 2250, 560))

    @Test
    fun timingsRoundTrip() {
        assertEquals(listOf(9000, 4500, 560), TimingsCodec.decode(TimingsCodec.encode(listOf(9000, 4500, 560))))
        assertEquals(emptyList<Int>(), TimingsCodec.decode(""))
    }

    @Test
    fun malformedTimingsFailLoudly() {
        assertThrows(NumberFormatException::class.java) { TimingsCodec.decode("9000,abc") }
    }

    @Test
    fun profileWithRawAndProtocolCommandsRoundTrips() {
        val profile = RemoteProfile(
            id = "p1",
            category = DeviceCategory.TV,
            manufacturer = "Acme",
            commands = listOf(
                IrCommand("c1", "Power", ProtocolSignal("nec", 4, 8, 32, 38_000), notes = "n"),
                IrCommand("c2", "Custom", raw),
            ),
            source = ProfileSource.LEARNED,
        )
        val back = ProfileWithCommands(profile.toEntity(), profile.commandEntities()).toDomain()
        assertEquals(profile, back)
    }

    @Test
    fun commandOrderIsKept() {
        val cmds = listOf("b", "a", "c").map { IrCommand(it, it, raw) }
        val profile = RemoteProfile("p", DeviceCategory.GENERIC, commands = cmds)
        val shuffled = profile.commandEntities().reversed()
        assertEquals(listOf("b", "a", "c"), ProfileWithCommands(profile.toEntity(), shuffled).toDomain().commands.map { it.id })
    }

    @Test
    fun deviceRoundTrips() {
        val d = Device("d", "TV", DeviceCategory("custom_cat"), null, null, "r", null, 5L)
        assertEquals(d, d.toEntity().toDomain())
    }

    @Test
    fun learnedSignalKeepsRawEvenWhenUndecoded() {
        val s = LearnedSignal("s", "d", "c", 9L, raw, null, DecodingStatus.UNKNOWN_PROTOCOL, "usb receiver")
        assertEquals(s, s.toEntity().toDomain())
    }
}

class BundledProfileRowsTest {
    @Test
    fun profilesSharingCommandIdsGetDistinctRowIds() {
        val rows = app.ir_remote.core.profiles.BundledProfiles.all.flatMap { it.commandEntities() }
        assertEquals(rows.size, rows.map { it.id }.toSet().size)
    }

    @Test
    fun bundledProfilesRoundTripThroughEntities() {
        for (p in app.ir_remote.core.profiles.BundledProfiles.all) {
            val back = ProfileWithCommands(p.toEntity(), p.commandEntities()).toDomain()
            assertEquals(p.commands, back.commands)
            assertEquals(p.id, back.id)
        }
    }
}
