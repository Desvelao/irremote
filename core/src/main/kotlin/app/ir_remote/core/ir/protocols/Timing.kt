package app.ir_remote.core.ir.protocols

import kotlin.math.abs
import kotlin.math.roundToInt

/** Relative tolerance when matching received timings against a protocol's nominal timings. */
internal const val TOLERANCE = 0.3

/** Carrier frequencies may differ by this much between a protocol's nominal value and a received signal. */
internal const val CARRIER_TOLERANCE_HZ = 1_500

internal fun near(actual: Int, nominal: Int, tolerance: Double = TOLERANCE): Boolean =
    abs(actual - nominal) <= nominal * tolerance

internal fun carrierMatches(actualHz: Int, nominalHz: Int): Boolean = abs(actualHz - nominalHz) <= CARRIER_TOLERANCE_HZ

/**
 * Turns carrier levels (true = mark) of equal [unit] length into alternating mark/space timings. Leading and
 * trailing spaces are dropped, because a signal starts with a mark and the silence after it carries no information.
 */
internal fun levelsToTimings(levels: List<Boolean>, unit: Int): List<Int> {
    val trimmed = levels.dropWhile { !it }.dropLastWhile { !it }
    val out = ArrayList<Int>()
    var i = 0
    while (i < trimmed.size) {
        var j = i
        while (j < trimmed.size && trimmed[j] == trimmed[i]) j++
        out += (j - i) * unit
        i = j
    }
    return out
}

/** Inverse of [levelsToTimings]. Null when a timing is not close to a whole number of [unit]s. */
internal fun timingsToLevels(timings: List<Int>, unit: Int): List<Boolean>? {
    val out = ArrayList<Boolean>()
    var mark = true
    for (t in timings) {
        val units = t.toDouble() / unit
        val n = units.roundToInt()
        if (n < 1 || abs(units - n) > TOLERANCE) return null
        repeat(n) { out += mark }
        mark = !mark
    }
    return out
}
