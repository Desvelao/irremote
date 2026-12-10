package app.ir_remote.hardware.builtin

import android.content.Context
import android.hardware.ConsumerIrManager
import app.ir_remote.core.ir.Availability
import app.ir_remote.core.ir.FrequencyRange
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** What the built-in IR emitter reports. Read-only: nothing is transmitted here (transmission is Phase 2). */
data class BuiltInIrStatus(val availability: Availability, val frequencies: List<FrequencyRange>)

/** Asks Android whether this phone has an IR emitter. Many phones do not, and the app must say so. */
@Singleton
class BuiltInIrDetector @Inject constructor(@ApplicationContext private val context: Context) {
    fun status(): BuiltInIrStatus {
        val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            ?: return BuiltInIrStatus(Availability.NoHardware, emptyList())
        return try {
            if (!manager.hasIrEmitter()) {
                BuiltInIrStatus(Availability.NoHardware, emptyList())
            } else {
                val ranges = manager.carrierFrequencies?.map { FrequencyRange(it.minFrequency, it.maxFrequency) }.orEmpty()
                BuiltInIrStatus(Availability.Available, ranges)
            }
        } catch (e: SecurityException) {
            BuiltInIrStatus(Availability.Unavailable("Permission denied"), emptyList())
        }
    }
}
