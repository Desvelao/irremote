package app.ir_remote.core.dev

import app.ir_remote.core.ir.ProtocolRegistry
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import kotlin.math.abs

data class TestOutcome(val name: String, val passed: Boolean, val detail: String)

/** A stored vector: [signal] must encode to exactly [timings] at [carrierHz]. */
data class TestVector(val name: String, val signal: ProtocolSignal, val carrierHz: Int, val timings: List<Int>)

/** Developer-facing protocol checks (PLAN.md 11.7). The vectors were derived by hand from the protocol specs. */
object ProtocolTester {
    val vectors = listOf(
        TestVector(
            "NEC address 0x04 command 0x08 (bytes 04 FB 08 F7)", ProtocolSignal("nec", 0x04, 0x08), 38_000,
            listOf(
                9000, 4500, 560, 560, 560, 560, 560, 1690, 560, 560, 560, 560, 560, 560, 560, 560, 560, 560, 560, 1690,
                560, 1690, 560, 560, 560, 1690, 560, 1690, 560, 1690, 560, 1690, 560, 1690, 560, 560, 560, 560, 560, 560,
                560, 1690, 560, 560, 560, 560, 560, 560, 560, 560, 560, 1690, 560, 1690, 560, 1690, 560, 560, 560, 1690,
                560, 1690, 560, 1690, 560, 1690, 560,
            ),
        ),
        TestVector(
            "Sony SIRC 12-bit address 1 command 0x15", ProtocolSignal("sony", 1, 0x15, 12), 40_000,
            listOf(2400, 600, 1200, 600, 600, 600, 1200, 600, 600, 600, 1200, 600, 600, 600, 600, 600, 1200, 600, 600, 600, 600, 600, 600, 600, 600),
        ),
    )

    /** Encoder against stored vectors, plus encode/decode round trip for every vector and sample of each protocol. */
    fun run(registry: ProtocolRegistry, samples: List<ProtocolSignal> = emptyList()): List<TestOutcome> {
        val out = mutableListOf<TestOutcome>()
        for (v in vectors) {
            val p = registry.find(v.signal.protocol)
            if (p == null) { out += TestOutcome(v.name, false, "protocol not registered"); continue }
            val raw = p.encode(v.signal)
            out += when {
                raw == null -> TestOutcome(v.name, false, "encoder returned nothing")
                raw.frequencyHz != v.carrierHz -> TestOutcome(v.name, false, "carrier ${raw.frequencyHz} Hz, expected ${v.carrierHz} Hz")
                raw.timingsMicros != v.timings -> TestOutcome(v.name, false, firstDifference(raw.timingsMicros, v.timings))
                else -> TestOutcome(v.name, true, "${raw.timingsMicros.size} timings match")
            }
        }
        for (s in vectors.map { it.signal } + samples) {
            val name = "Round trip ${s.protocol} ${s.address}/${s.command}"
            val p = registry.find(s.protocol)
            val raw = p?.encode(s)
            val back = raw?.let { p.decode(it) }
            out += when {
                raw == null -> TestOutcome(name, false, "encoder returned nothing")
                back == null -> TestOutcome(name, false, "decoder rejected its own frame")
                back.address != s.address || back.command != s.command -> TestOutcome(name, false, "decoded ${back.address}/${back.command}")
                else -> TestOutcome(name, true, "ok")
            }
        }
        return out
    }

    private fun firstDifference(a: List<Int>, b: List<Int>): String {
        val i = (0 until minOf(a.size, b.size)).firstOrNull { a[it] != b[it] }
        return if (i != null) "timing ${i + 1} is ${a[i]}, expected ${b[i]}" else "length ${a.size}, expected ${b.size}"
    }

    /** How far two captures differ. [matches] uses a relative tolerance per timing. */
    data class Comparison(val sameLength: Boolean, val maxDeviation: Double, val meanDeviation: Double, val matches: Boolean)

    fun compare(a: RawSignal, b: RawSignal, tolerance: Double = 0.25): Comparison {
        val n = minOf(a.timingsMicros.size, b.timingsMicros.size)
        val dev = (0 until n).map { abs(a.timingsMicros[it] - b.timingsMicros[it]).toDouble() / maxOf(a.timingsMicros[it], b.timingsMicros[it]) }
        val same = a.timingsMicros.size == b.timingsMicros.size
        val max = dev.maxOrNull() ?: 1.0
        return Comparison(same, max, if (dev.isEmpty()) 1.0 else dev.average(), same && a.frequencyHz == b.frequencyHz && max <= tolerance)
    }
}
