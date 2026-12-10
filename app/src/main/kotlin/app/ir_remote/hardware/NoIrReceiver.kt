package app.ir_remote.hardware

import app.ir_remote.core.ir.IrCaptureEvent
import app.ir_remote.core.ir.IrReceiver
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stands in until a supported receiver is integrated. It never reports a capture: learning must not be simulated
 * (PLAN.md section 23), so the Learn screen shows that no receiver is connected.
 */
@Singleton
class NoIrReceiver @Inject constructor() : IrReceiver {
    override suspend fun startCapture(): Flow<IrCaptureEvent> = flowOf(IrCaptureEvent.Error("No IR receiver connected"))

    override suspend fun stopCapture() = Unit

    override fun isAvailable(): Boolean = false
}
