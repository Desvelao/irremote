package app.ir_remote.hardware

import app.ir_remote.core.ir.IrSender
import app.ir_remote.core.ir.TransmitterEntry
import app.ir_remote.core.ir.TransmitterKind
import app.ir_remote.core.ir.defaultProtocolRegistry
import app.ir_remote.hardware.builtin.BuiltInIrTransmitter
import app.ir_remote.core.ir.IrReceiver
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.multibindings.IntoSet
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ReceiverModule {
    /** Replace with a real receiver implementation when one is integrated. */
    @Binds abstract fun receiver(impl: NoIrReceiver): IrReceiver
}

@Module
@InstallIn(SingletonComponent::class)
object HardwareModule {
    @Provides
    @Singleton
    fun irSender(selector: TransmitterSelector, log: TransmitLogStore): IrSender =
        IrSender(selector.transmitter, defaultProtocolRegistry(), log, System::currentTimeMillis)

    /** The phone's own emitter. A new driver adds one more `@Provides @IntoSet` entry like this one. */
    @Provides
    @IntoSet
    fun builtInEntry(transmitter: BuiltInIrTransmitter): TransmitterEntry =
        TransmitterEntry(BUILT_IN_ID, TransmitterKind.BUILT_IN, transmitter)

    const val BUILT_IN_ID = "builtin"

}
