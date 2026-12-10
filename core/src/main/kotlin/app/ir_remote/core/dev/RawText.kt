package app.ir_remote.core.dev

/** Text form of timing sequences for the raw editor: integers in microseconds separated by commas or spaces. */
object RawText {
    /** Null result plus an error message when the text is not a list of integers. A leading + or - is ignored. */
    fun parse(text: String): Pair<List<Int>?, String?> {
        val parts = text.split(',', ' ', '\n', '\t', ';').filter { it.isNotBlank() }
        val out = ArrayList<Int>(parts.size)
        for ((i, p) in parts.withIndex()) {
            val n = p.trim().removePrefix("+").removePrefix("-").toIntOrNull()
                ?: return null to "Item ${i + 1} ('$p') is not a whole number"
            out += n
        }
        return out to null
    }

    fun format(timings: List<Int>): String = timings.joinToString(", ")

    /**
     * One character per slice of time: `█` while the carrier is on (marks, even positions) and `·` while it is off.
     * Scaled so the whole signal fits [columns] characters, but every timing gets at least one.
     */
    fun preview(timings: List<Int>, columns: Int = 64): String {
        if (timings.isEmpty()) return ""
        val total = timings.sumOf { it.toLong().coerceAtLeast(1) }
        return buildString {
            timings.forEachIndexed { i, t ->
                val n = maxOf(1, (t.coerceAtLeast(1) * columns / total).toInt())
                append((if (i % 2 == 0) '█' else '·').toString().repeat(n))
            }
        }
    }

    fun totalMicros(timings: List<Int>): Long = timings.sumOf { it.toLong() }
}
