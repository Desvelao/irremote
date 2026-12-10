package app.ir_remote.data.database

/** Timings (microseconds) <-> "9000,4500,560". Parsing is strict: bad data raises, it is never silently cut. */
object TimingsCodec {
    fun encode(timings: List<Int>): String = timings.joinToString(",")

    fun decode(text: String): List<Int> =
        if (text.isEmpty()) emptyList() else text.split(',').map { it.trim().toInt() }
}
