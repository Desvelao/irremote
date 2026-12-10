package app.ir_remote.core.advanced

import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.HomeRoom
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.LearnedSignal
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.profiles.BundledProfiles
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AdvancedTest {
    private val sent = mutableListOf<String>()
    private val pauses = mutableListOf<Long>()
    private val cmd = IrCommand("power", "Power", ProtocolSignal("nec", 4, 8))
    private var fail = false

    private val runner = MacroRunner(
        resolve = { d, c -> if (d == "tv" && c == "power") cmd else null },
        send = { d, c -> sent += "$d/${c.id}"; if (fail) TransmitResult.Failed("no hardware") else TransmitResult.Sent },
        pause = { pauses += it },
    )

    @Test
    fun runsStepsInOrderWithDelays() = runTest {
        val r = runner.run(listOf(MacroStep("1", "tv", "power"), MacroStep("2", delayMs = 500), MacroStep("3", "tv", "power", delayMs = 200, repeats = 1)))
        assertEquals(listOf("tv/power", "tv/power", "tv/power"), sent)
        assertEquals(listOf(500L, 200L, MacroRunner.REPEAT_GAP_MS), pauses)
        assertEquals(listOf(StepStatus.SENT, StepStatus.WAITED, StepStatus.SENT), r.steps.map { it.status })
        assertTrue(r.allSent)
    }

    @Test
    fun reportsProgressBeforeEachStep() = runTest {
        val seen = mutableListOf<Triple<Int, Int, Long>>()
        runner.run(listOf(MacroStep("1", "tv", "power"), MacroStep("2", delayMs = 500), MacroStep("3", "tv", "power"))) { seen += Triple(it.index, it.total, it.waitMs) }
        assertEquals(listOf(Triple(0, 3, 0L), Triple(1, 3, 500L), Triple(2, 3, 0L)), seen)
    }

    @Test
    fun failuresAndMissingCommandsAreReportedAndDoNotStopTheRest() = runTest {
        val r = runner.run(listOf(MacroStep("1", "gone", "x"), MacroStep("2", "tv", "power")))
        assertEquals(listOf(StepStatus.SKIPPED, StepStatus.SENT), r.steps.map { it.status })
        assertEquals(1, r.failed)
        fail = true
        val r2 = runner.run(listOf(MacroStep("1", "tv", "power", repeats = 3)))
        assertEquals(StepStatus.FAILED, r2.steps.single().status)
        assertEquals("no hardware", r2.steps.single().detail)
        assertEquals(2, sent.count { it == "tv/power" }) // one in the first run, one failed attempt, no repeats after a failure
    }

    @Test
    fun limitsStopRunawayMacros() = runTest {
        val r = runner.run(listOf(MacroStep("1", "tv", "power", delayMs = 20_000)))
        assertEquals(StepStatus.SKIPPED, r.steps.single().status)
        assertTrue(sent.isEmpty())
        assertNotNull(MacroRunner.validate(List(51) { MacroStep("$it", "tv", "power") }))
        assertNotNull(MacroRunner.validate(List(7) { MacroStep("$it", "tv", "power", delayMs = 10_000) }))
        assertNull(MacroRunner.validate(listOf(MacroStep("1", "tv", "power", delayMs = 10_000))))
    }

    @Test
    fun backupRoundTrips() {
        val raw = RawSignal(36_000, listOf(500, 600, 500), listOf(500, 500, 500))
        val b = Backup(
            rooms = listOf(HomeRoom("r1", "Living room", 1)),
            devices = listOf(Device("d1", "TV", DeviceCategory.TV, "LG", "C1", "r1", "lg_tv_nec_04", 42)),
            profiles = listOf(BundledProfiles.lgTv.copy(id = "custom_d1")),
            learned = listOf(LearnedSignal("l1", "d1", "custom_d1:x", 7, raw, null, DecodingStatus.UNKNOWN_PROTOCOL, "rx")),
            favorites = listOf(Favorite("f1", FavoriteKind.COMMAND, "d1", "power", null, 2), Favorite("f2", FavoriteKind.SCENE, sceneId = "s1")),
            scenes = listOf(Scene("s1", "Watch TV", 0, listOf(MacroStep("a", "d1", "power", 0, 1), MacroStep("b", delayMs = 1500)))),
            buttons = listOf(CustomButton("b1", "d1", "Movie", "power", "red", 2, 3, "Group", listOf(MacroStep("c", "d1", "power")))),
        )
        val result = BackupJson.import(BackupJson.export(b, 99))
        assertNull(result.error)
        val back = result.backup!!
        assertEquals(b.rooms, back.rooms)
        assertEquals(b.devices, back.devices)
        assertEquals(b.learned, back.learned)
        assertEquals(b.favorites, back.favorites)
        assertEquals(b.scenes, back.scenes)
        assertEquals(b.buttons, back.buttons)
        assertEquals(b.profiles.single().commands, back.profiles.single().commands)
    }

    @Test
    fun badBackupsAreRejected() {
        assertNotNull(BackupJson.import("x").error)
        assertNotNull(BackupJson.import("""{"type":"ir_remote_profiles","schema":1}""").error)
        assertTrue(BackupJson.import("""{"type":"ir_remote_backup","schema":5}""").error!!.contains("newer"))
        assertNotNull(BackupJson.import("""{"type":"ir_remote_backup","schema":1,"devices":[{"name":"x"}]}""").error)
        val badLearned = """{"type":"ir_remote_backup","schema":1,"learned":[{"id":"l","deviceId":"d","commandId":"c","frequencyHz":5,"timings":[1,2]}]}"""
        assertNotNull(BackupJson.import(badLearned).error)
        assertNull(BackupJson.import("""{"type":"ir_remote_backup","schema":1}""").error)
    }
}
