package app.ir_remote.core.advanced

import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.IrCommand

enum class StepStatus { SENT, FAILED, WAITED, SKIPPED }

data class StepReport(val step: MacroStep, val status: StepStatus, val detail: String? = null)

/** Reported just before a step runs: its place in the list and how long it waits first. */
data class MacroProgress(val index: Int, val total: Int, val step: MacroStep, val waitMs: Long)

/** What happened. IR gives no feedback, so "sent" only means the emitter accepted it, not that the device reacted. */
data class MacroReport(val steps: List<StepReport>) {
    val failed: Int get() = steps.count { it.status == StepStatus.FAILED || it.status == StepStatus.SKIPPED }
    val allSent: Boolean get() = failed == 0
}

/**
 * Runs steps in order. All time and sending go through the lambdas so tests are deterministic. A step that fails
 * does not stop the rest, because the later steps are usually independent devices; the report lists every failure.
 */
class MacroRunner(
    private val resolve: suspend (deviceId: String, commandId: String) -> IrCommand?,
    private val send: suspend (deviceId: String, command: IrCommand) -> TransmitResult,
    private val pause: suspend (millis: Long) -> Unit,
) {
    suspend fun run(steps: List<MacroStep>, onProgress: (MacroProgress) -> Unit = {}): MacroReport {
        val limit = validate(steps)
        if (limit != null) return MacroReport(steps.map { StepReport(it, StepStatus.SKIPPED, limit) })
        val out = ArrayList<StepReport>()
        for ((index, step) in steps.withIndex()) {
            onProgress(MacroProgress(index, steps.size, step, step.delayMs))
            if (step.delayMs > 0) pause(step.delayMs)
            val deviceId = step.deviceId
            val commandId = step.commandId
            if (commandId == null) {
                out += StepReport(step, StepStatus.WAITED)
                continue
            }
            val command = deviceId?.let { resolve(it, commandId) }
            if (command == null) {
                out += StepReport(step, StepStatus.SKIPPED, "Command not found (device or command was removed)")
                continue
            }
            var result = send(deviceId, command)
            var n = 0
            while (result is TransmitResult.Sent && n < step.repeats.coerceIn(0, MAX_REPEATS)) {
                pause(REPEAT_GAP_MS)
                result = send(deviceId, command)
                n++
            }
            out += when (result) {
                TransmitResult.Sent -> StepReport(step, StepStatus.SENT)
                is TransmitResult.Failed -> StepReport(step, StepStatus.FAILED, result.reason)
            }
        }
        return MacroReport(out)
    }

    companion object {
        const val MAX_STEPS = 50
        const val MAX_DELAY_MS = 10_000L
        const val MAX_TOTAL_MS = 60_000L
        const val MAX_REPEATS = 5
        const val REPEAT_GAP_MS = 150L

        /** Safety limits so a macro cannot run away or block the emitter for long. Null when fine. */
        fun validate(steps: List<MacroStep>): String? {
            if (steps.size > MAX_STEPS) return "More than $MAX_STEPS steps"
            if (steps.any { it.delayMs < 0 || it.delayMs > MAX_DELAY_MS }) return "A delay is longer than ${MAX_DELAY_MS / 1000} s"
            val total = steps.sumOf { it.delayMs + it.repeats.coerceIn(0, MAX_REPEATS) * REPEAT_GAP_MS }
            if (total > MAX_TOTAL_MS) return "Total waiting is longer than ${MAX_TOTAL_MS / 1000} s"
            return null
        }
    }
}
