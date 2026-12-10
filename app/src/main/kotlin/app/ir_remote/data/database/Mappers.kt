package app.ir_remote.data.database

import app.ir_remote.core.model.DecodingStatus
import app.ir_remote.core.model.Device
import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.HomeRoom
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.IrSignal
import app.ir_remote.core.model.LearnedSignal
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal
import app.ir_remote.core.model.RemoteProfile

private const val RAW = "raw"
private const val PROTOCOL = "protocol"

fun RoomEntity.toDomain() = HomeRoom(id, name, sortOrder)
fun HomeRoom.toEntity() = RoomEntity(id, name, sortOrder)

fun DeviceEntity.toDomain() =
    Device(id, name, DeviceCategory(categoryId), manufacturer, model, roomId, profileId, createdAt)

fun Device.toEntity() = DeviceEntity(id, name, category.id, manufacturer, model, roomId, profileId, createdAt)

fun ProfileWithCommands.toDomain() = RemoteProfile(
    id = profile.id,
    category = DeviceCategory(profile.categoryId),
    manufacturer = profile.manufacturer,
    model = profile.model,
    protocol = profile.protocol,
    commands = commands.sortedBy { it.sortOrder }.map { it.toDomain() },
    version = profile.version,
    source = ProfileSource.valueOf(profile.source),
    notes = profile.notes,
)

fun RemoteProfile.toEntity() =
    ProfileEntity(id, category.id, manufacturer, model, protocol, version, source.name, notes)

fun RemoteProfile.commandEntities(): List<CommandEntity> = commands.mapIndexed { i, c -> c.toEntity(id, i) }

/**
 * Command rows are keyed by profile and command id together: several profiles define a "power" command, and the
 * table's primary key must not let one overwrite another's.
 */
internal fun rowId(profileId: String, commandId: String) = "$profileId:$commandId"

fun CommandEntity.toDomain(): IrCommand {
    val id = id.removePrefix("$profileId:")
    val signal: IrSignal = when (signalType) {
        RAW -> RawSignal(
            frequencyHz = requireNotNull(frequencyHz) { "raw command $id has no frequency" },
            timingsMicros = TimingsCodec.decode(requireNotNull(rawTimings) { "raw command $id has no timings" }),
            repeat = repeatTimings?.let(TimingsCodec::decode),
        )
        PROTOCOL -> ProtocolSignal(
            protocol = requireNotNull(protocol) { "protocol command $id has no protocol" },
            address = address,
            command = command,
            bitLength = bitLength,
            frequencyHz = frequencyHz,
        )
        else -> error("unknown signal type '$signalType' in command $id")
    }
    return IrCommand(id, name, signal, notes)
}

fun IrCommand.toEntity(profileId: String, sortOrder: Int): CommandEntity = when (val s = signal) {
    is RawSignal -> CommandEntity(
        rowId(profileId, id), profileId, name, sortOrder, RAW, null, s.frequencyHz, null, null, null,
        TimingsCodec.encode(s.timingsMicros), s.repeat?.let(TimingsCodec::encode), notes,
    )
    is ProtocolSignal -> CommandEntity(
        rowId(profileId, id), profileId, name, sortOrder, PROTOCOL, s.protocol, s.frequencyHz, s.address, s.command, s.bitLength,
        null, null, notes,
    )
}

fun LearnedSignalEntity.toDomain() = LearnedSignal(
    id = id,
    deviceId = deviceId,
    commandId = commandId,
    capturedAt = capturedAt,
    raw = RawSignal(frequencyHz, TimingsCodec.decode(rawTimings), repeatTimings?.let(TimingsCodec::decode)),
    protocol = protocol,
    decodingStatus = DecodingStatus.valueOf(decodingStatus),
    receiverInfo = receiverInfo,
)

fun LearnedSignal.toEntity() = LearnedSignalEntity(
    id, deviceId, commandId, capturedAt, raw.frequencyHz, TimingsCodec.encode(raw.timingsMicros),
    raw.repeat?.let(TimingsCodec::encode), protocol, decodingStatus.name, receiverInfo,
)
