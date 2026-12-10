package app.ir_remote.hardware.builtin

import android.content.Context
import android.hardware.ConsumerIrManager
import app.ir_remote.core.ir.Availability
import app.ir_remote.core.ir.FrequencyRange
import app.ir_remote.core.ir.IrTransmitter
import app.ir_remote.core.ir.TransmitResult
import app.ir_remote.core.model.RawSignal
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Sends IR through the phone's own emitter (`ConsumerIrManager`). Reports failure when there is no emitter. */
@Singleton
class BuiltInIrTransmitter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val detector: BuiltInIrDetector,
) : IrTransmitter {
    override val name = "Built-in IR emitter"

    override fun availability(): Availability = detector.status().availability

    override fun supportedFrequencies(): List<FrequencyRange> = detector.status().frequencies

    override suspend fun transmit(signal: RawSignal): TransmitResult {
        val manager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            ?: return TransmitResult.Failed("No IR service on this device")
        return withContext(Dispatchers.IO) {
            try {
                manager.transmit(signal.frequencyHz, signal.timingsMicros.toIntArray())
                TransmitResult.Sent
            } catch (e: SecurityException) {
                TransmitResult.Failed("Permission denied")
            } catch (e: IllegalArgumentException) {
                TransmitResult.Failed(e.message ?: "Signal rejected by the emitter")
            } catch (e: UnsupportedOperationException) {
                TransmitResult.Failed("This device has no IR emitter")
            }
        }
    }
}
