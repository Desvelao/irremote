package app.ir_remote.core.dev

import app.ir_remote.core.ir.defaultProtocolRegistry
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.profiles.BundledProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DevToolsTest {
    @Test
    fun jsonRoundTripsAndEscapes() {
        val v = mapOf("a" to listOf(1L, 2L), "s" to "q\"\\\n\u0001é", "n" to null, "b" to true, "m" to mapOf("x" to -5L), "e" to emptyList<Any>())
        assertEquals(v, Json.parse(Json.write(v)))
        assertEquals(v, Json.parse(Json.write(v, indent = false)))
        assertEquals(2.5, Json.parse("2.5"))
    }

    @Test
    fun jsonRejectsGarbage() {
        listOf("", "{", "[1,]", "{\"a\" 1}", "[1] x", "\"abc", "nul", "{1:2}", "[".repeat(100)).forEach {
            assertFailsWith<Json.ParseException>(it) { Json.parse(it) }
        }
    }

    @Test
    fun bundledProfilesExportAndImportBack() {
        val result = ProfileJson.import(ProfileJson.export(BundledProfiles.all))
        assertTrue(result.errors.isEmpty(), result.errors.toString())
        assertEquals(BundledProfiles.all.size, result.profiles.size)
        assertEquals(BundledProfiles.lgTv.commands, result.profiles.first { it.id == "lg_tv_nec_04" }.commands)
        assertTrue(result.profiles.all { it.source == ProfileSource.IMPORTED })
    }

    @Test
    fun rawCommandRoundTripsThroughJson() {
        val c = IrCommand("c1", "Test", RawSignal(36_000, listOf(500, 600, 500), listOf(500, 500, 500)), "note")
        val (back, err) = ProfileJson.importCommand(ProfileJson.exportCommand(c))
        assertNull(err)
        assertEquals(c, back)
    }

    @Test
    fun importRejectsBadDataWithoutThrowing() {
        assertTrue(ProfileJson.import("nope").errors.isNotEmpty())
        assertTrue(ProfileJson.import("""{"type":"other","schema":1}""").errors.isNotEmpty())
        assertTrue(ProfileJson.import("""{"type":"ir_remote_profiles","schema":99,"profiles":[]}""").errors.single().contains("newer"))
        val bad = """{"type":"ir_remote_profiles","schema":1,"profiles":[{"id":"p","commands":[
            {"id":"x","signal":{"type":"raw","frequencyHz":5,"timings":[1,2]}}]}]}"""
        val r = ProfileJson.import(bad)
        assertTrue(r.profiles.isEmpty())
        assertTrue(r.errors.single().contains("FREQUENCY_OUT_OF_RANGE"))
        val dup = """{"type":"ir_remote_profiles","schema":1,"profiles":[{"id":"p","commands":[
            {"id":"x","signal":{"type":"protocol","protocol":"nec","command":1}},
            {"id":"x","signal":{"type":"protocol","protocol":"nec","command":2}}]}]}"""
        assertTrue(ProfileJson.import(dup).errors.single().contains("duplicate"))
    }

    @Test
    fun rawTextParsesAndFormats() {
        assertEquals(listOf(9000, 4500, 560), RawText.parse("+9000, -4500\n560").first)
        assertNotNull(RawText.parse("12, abc").second)
        assertEquals("1, 2, 3", RawText.format(listOf(1, 2, 3)))
        val p = RawText.preview(listOf(900, 450, 900, 450))
        assertTrue(p.startsWith("█") && '·' in p)
        assertEquals("", RawText.preview(emptyList()))
    }

    @Test
    fun protocolVectorsPassForRealEncoders() {
        val samples = listOf(ProtocolSignal("rc5", 5, 35), ProtocolSignal("samsung", 7, 2))
        val results = ProtocolTester.run(defaultProtocolRegistry(), samples)
        assertTrue(results.all { it.passed }, results.filter { !it.passed }.toString())
        assertEquals(ProtocolTester.vectors.size * 2 + samples.size, results.size)
    }

    @Test
    fun vectorMismatchIsReported() {
        val bad = ProtocolTester.vectors.first().let { it.copy(timings = it.timings.toMutableList().also { t -> t[2] = 600 }) }
        val registry = defaultProtocolRegistry()
        val raw = registry.find("nec")!!.encode(bad.signal)!!
        assertTrue(raw.timingsMicros != bad.timings)
    }

    @Test
    fun comparesCaptures() {
        val a = RawSignal(38_000, listOf(9000, 4500, 560))
        assertTrue(ProtocolTester.compare(a, a.copy(timingsMicros = listOf(8800, 4600, 580))).matches)
        assertTrue(!ProtocolTester.compare(a, a.copy(timingsMicros = listOf(9000, 2250, 560))).matches)
        assertTrue(!ProtocolTester.compare(a, a.copy(timingsMicros = listOf(9000, 4500))).sameLength)
    }
}
