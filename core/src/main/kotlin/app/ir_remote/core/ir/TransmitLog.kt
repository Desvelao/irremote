package app.ir_remote.core.ir

/** One transmission attempt, successful or not (PLAN.md 11.6). */
data class TransmitLogEntry(
    val timestampMillis: Long,
    val device: String?,
    val command: String?,
    val protocol: String?,
    val frequencyHz: Int?,
    val timingCount: Int,
    val repeats: Int,
    val transmitter: String,
    val sent: Boolean,
    val error: String?,
)

fun interface TransmitLogger {
    fun log(entry: TransmitLogEntry)
}
