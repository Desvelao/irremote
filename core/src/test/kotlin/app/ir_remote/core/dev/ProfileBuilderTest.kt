package app.ir_remote.core.dev

import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.core.profiles.BundledProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ProfileBuilderTest {
    private val nec = ProtocolSignal("nec", 4, 8)
    private val raw = RawSignal(38_000, listOf(9000, 4500, 560, 560))

    private fun profile(): RemoteProfile =
        (ProfileBuilder.newProfile("My TV", emptySet()) as BuildResult.Ok).profile

    private fun ok(r: BuildResult) = (r as BuildResult.Ok).profile

    @Test
    fun newProfileIsUserCreatedWithUniqueId() {
        val p = profile()
        assertEquals("user_my_tv", p.id)
        assertEquals(ProfileSource.USER_CREATED, p.source)
        assertEquals("My TV", p.manufacturer)
        assertTrue(p.commands.isEmpty())
        val second = ProfileBuilder.newProfile("My TV", setOf("user_my_tv", "user_my_tv_2")) as BuildResult.Ok
        assertEquals("user_my_tv_3", second.profile.id)
    }

    @Test
    fun newProfileNeedsAName() {
        val r = ProfileBuilder.newProfile("  ", emptySet())
        assertEquals(BuildError.BLANK_NAME, assertIs<BuildResult.Failed>(r).error)
        assertEquals("user_profile", ProfileBuilder.uniqueId("!!!", emptySet()))
    }

    @Test
    fun addsCommandsInOrderAndNormalisesIds() {
        val p = ok(ProfileBuilder.withCommand(ok(ProfileBuilder.withCommand(profile(), "Volume Up", "", nec)), "mute", "Mute", raw))
        assertEquals(listOf("volume_up", "mute"), p.commands.map { it.id })
        assertEquals("volume_up", p.commands[0].name)
        assertEquals(raw, p.commands[1].signal)
    }

    @Test
    fun duplicateIdIsRefusedUnlessReplacing() {
        val p = ok(ProfileBuilder.withCommand(profile(), "power", "Power", nec))
        val refused = ProfileBuilder.withCommand(p, "power", "Power", raw)
        assertEquals(BuildError.DUPLICATE_ID, assertIs<BuildResult.Failed>(refused).error)
        val replaced = ok(ProfileBuilder.withCommand(p, "power", "Power", raw, replace = true))
        assertEquals(1, replaced.commands.size)
        assertEquals(raw, replaced.commands[0].signal)
    }

    @Test
    fun invalidSignalAndBlankIdAreRefused() {
        val bad = ProfileBuilder.withCommand(profile(), "power", "P", RawSignal(5, listOf(1)))
        val failed = assertIs<BuildResult.Failed>(bad)
        assertEquals(BuildError.INVALID_SIGNAL, failed.error)
        assertTrue(failed.details.isNotEmpty())
        assertEquals(BuildError.BLANK_ID, assertIs<BuildResult.Failed>(ProfileBuilder.withCommand(profile(), "  ", "P", nec)).error)
    }

    @Test
    fun bundledProfilesCannotBeEditedButCanBeDuplicated() {
        val lg = BundledProfiles.lgTv
        assertFalse(ProfileBuilder.isEditable(lg))
        assertEquals(BuildError.NOT_EDITABLE, assertIs<BuildResult.Failed>(ProfileBuilder.withCommand(lg, "x", "X", nec)).error)
        val copy = ProfileBuilder.duplicate(lg, setOf("user_lg"))
        assertEquals(ProfileSource.USER_CREATED, copy.source)
        assertTrue(copy.id.startsWith("user_"))
        assertEquals(lg.commands, copy.commands)
        assertTrue(ProfileBuilder.isEditable(copy))
    }

    @Test
    fun renameMoveAndRemove() {
        var p = ok(ProfileBuilder.withCommand(profile(), "a", "A", nec))
        p = ok(ProfileBuilder.withCommand(p, "b", "B", nec))
        p = ok(ProfileBuilder.withCommand(p, "c", "C", nec))
        p = ok(ProfileBuilder.moveCommand(p, "c", -1))
        assertEquals(listOf("a", "c", "b"), p.commands.map { it.id })
        p = ok(ProfileBuilder.moveCommand(p, "a", -5))
        assertEquals(listOf("a", "c", "b"), p.commands.map { it.id })
        p = ok(ProfileBuilder.renameCommand(p, "b", " Bee "))
        assertEquals("Bee", p.commands.last().name)
        assertEquals("b", p.commands.last().id)
        p = ok(ProfileBuilder.withoutCommand(p, "c"))
        assertEquals(listOf("a", "b"), p.commands.map { it.id })
        assertEquals(BuildError.UNKNOWN_COMMAND, assertIs<BuildResult.Failed>(ProfileBuilder.withoutCommand(p, "zzz")).error)
        assertEquals(BuildError.BLANK_NAME, assertIs<BuildResult.Failed>(ProfileBuilder.renameCommand(p, "a", " ")).error)
    }

    @Test
    fun suggestsStandardIdsNotYetUsed() {
        val p = ok(ProfileBuilder.withCommand(profile(), "power", "Power", nec))
        val s = ProfileBuilder.suggestedIds(p)
        assertFalse("power" in s)
        assertEquals("volume_up", s.first())
    }

    @Test
    fun builtProfileSurvivesJsonExportAndImport() {
        val p = ok(ProfileBuilder.withCommand(ok(ProfileBuilder.withCommand(profile(), "power", "Power", nec)), "mute", "Mute", raw))
        val back = ProfileJson.import(ProfileJson.export(listOf(p)))
        assertTrue(back.errors.isEmpty(), back.errors.toString())
        assertEquals(p.commands, back.profiles.single().commands)
    }
}
