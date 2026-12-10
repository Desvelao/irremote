package app.ir_remote.data.repository

import app.ir_remote.core.advanced.MacroProgress
import app.ir_remote.core.advanced.MacroReport
import app.ir_remote.core.advanced.MacroRunner
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.core.ir.IrSender
import app.ir_remote.core.ir.SendContext
import app.ir_remote.core.model.IrCommand
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs macro steps through the real engine: looks the command up in the device's profile and sends it with
 * [IrSender]. Used by scenes, custom buttons, favorites, shortcuts and widgets, so they all behave the same.
 */
@Singleton
class MacroExecutor @Inject constructor(
    private val devices: DeviceRepository,
    private val profiles: ProfileRepository,
    private val sender: IrSender,
) {
    suspend fun run(steps: List<MacroStep>, onProgress: (MacroProgress) -> Unit = {}): MacroReport {
        val names = HashMap<String, String?>()
        val runner = MacroRunner(
            resolve = { deviceId, commandId ->
                val device = devices.get(deviceId)
                names[deviceId] = device?.name
                device?.profileId?.let { profiles.get(it) }?.commands?.firstOrNull { it.id == commandId }
            },
            send = { deviceId, command: IrCommand -> sender.send(command.signal, SendContext(device = names[deviceId], command = command.id)) },
            pause = { delay(it) },
        )
        return runner.run(steps, onProgress)
    }

    suspend fun sendCommand(deviceId: String, commandId: String): MacroReport = run(listOf(MacroStep("single", deviceId, commandId)))

    /** Every remote with its commands, for pickers. */
    suspend fun catalog(): List<CatalogEntry> = devices.observeDevices().first().map { d ->
        val commands = d.profileId?.let { profiles.get(it) }?.commands.orEmpty()
        CatalogEntry(d.id, d.name, commands.map { it.id to it.name })
    }
}

/** A remote and its commands as (id, stored name) pairs. */
data class CatalogEntry(val deviceId: String, val deviceName: String, val commands: List<Pair<String, String>>)
