package app.ir_remote.data.repository

import app.ir_remote.core.learning.CaptureAnalysis
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.LearnedSignal
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.data.database.LearnedSignalDao
import app.ir_remote.data.database.rowId
import app.ir_remote.data.database.toEntity
import app.ir_remote.util.AppEnvironment
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores a learned command: the raw capture is kept in `learned_signals`, and the command is added to the device's
 * own profile (`custom_<deviceId>`) so it is replayed like any other. Bundled profiles are never modified.
 */
@Singleton
class LearningRepository @Inject constructor(
    private val profiles: ProfileRepository,
    private val devices: DeviceRepository,
    private val learned: LearnedSignalDao,
    private val env: AppEnvironment,
) {
    /** Returns the new command's id. */
    suspend fun saveLearned(device: Device, name: String, analysis: CaptureAnalysis, receiverInfo: String?, capturedAt: Long): String {
        val raw = requireNotNull(analysis.raw) { "nothing was captured" }
        val profileId = customProfileId(device.id)
        val base = device.profileId?.let { profiles.get(it) }
        val profile = if (base != null && base.id == profileId) base else RemoteProfile(
            id = profileId,
            category = device.category,
            manufacturer = device.manufacturer,
            model = device.model,
            commands = base?.commands.orEmpty(), // copy of a bundled profile's commands, so the bundled one stays intact
            source = if (base == null) ProfileSource.LEARNED else ProfileSource.USER_CREATED,
        )
        val commandId = "learned_" + env.newId().take(8)
        val notes = analysis.protocol?.let { "Decoded as $it" } ?: "Unknown protocol, raw timings kept"
        val command = IrCommand(commandId, name, raw, notes)
        profiles.save(profile.copy(commands = profile.commands + command))
        if (device.profileId != profileId) devices.save(device.copy(profileId = profileId))
        learned.upsert(
            LearnedSignal(
                id = env.newId(),
                deviceId = device.id,
                commandId = rowId(profileId, commandId),
                capturedAt = capturedAt,
                raw = raw,
                protocol = analysis.protocol,
                decodingStatus = analysis.status,
                receiverInfo = receiverInfo,
            ).toEntity(),
        )
        return commandId
    }

    companion object {
        fun customProfileId(deviceId: String) = "custom_$deviceId"
    }
}
