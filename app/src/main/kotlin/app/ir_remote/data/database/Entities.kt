package app.ir_remote.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "rooms")
data class RoomEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
)

/** A saved remote profile. Its commands are in [CommandEntity] (one row each, not a JSON column). */
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val manufacturer: String?,
    val model: String?,
    val protocol: String?,
    val version: Int,
    val source: String,
    val notes: String?,
)

@Entity(
    tableName = "devices",
    foreignKeys = [
        ForeignKey(RoomEntity::class, ["id"], ["roomId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(ProfileEntity::class, ["id"], ["profileId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("roomId"), Index("profileId")],
)
data class DeviceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryId: String,
    val manufacturer: String?,
    val model: String?,
    val roomId: String?,
    val profileId: String?,
    val createdAt: Long,
)

/**
 * One command. [signalType] is "raw" or "protocol"; the columns of the other kind stay null.
 * Timings are stored as comma-separated microseconds (see [TimingsCodec]).
 */
@Entity(
    tableName = "commands",
    foreignKeys = [ForeignKey(ProfileEntity::class, ["id"], ["profileId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("profileId")],
)
data class CommandEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val sortOrder: Int,
    val signalType: String,
    val protocol: String?,
    val frequencyHz: Int?,
    val address: Long?,
    val command: Long?,
    val bitLength: Int?,
    val rawTimings: String?,
    val repeatTimings: String?,
    val notes: String?,
)

/** A signal captured from a physical remote. The raw timings are always kept, decoded or not. */
@Entity(
    tableName = "learned_signals",
    foreignKeys = [
        ForeignKey(DeviceEntity::class, ["id"], ["deviceId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(CommandEntity::class, ["id"], ["commandId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("deviceId"), Index("commandId")],
)
data class LearnedSignalEntity(
    @PrimaryKey val id: String,
    val deviceId: String,
    val commandId: String,
    val capturedAt: Long,
    val frequencyHz: Int,
    val rawTimings: String,
    val repeatTimings: String?,
    val protocol: String?,
    val decodingStatus: String,
    val receiverInfo: String?,
)

/** Phase 6 (schema version 2). */
@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val deviceId: String?,
    val commandId: String?,
    val sceneId: String?,
    val sortOrder: Int,
)

@Entity(tableName = "scenes")
data class SceneEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "custom_buttons",
    foreignKeys = [ForeignKey(DeviceEntity::class, ["id"], ["deviceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("deviceId")],
)
data class ButtonEntity(
    @PrimaryKey val id: String,
    val deviceId: String,
    val label: String,
    val icon: String?,
    val color: String?,
    val span: Int,
    val sortOrder: Int,
    val groupName: String?,
)

/** Steps of a scene or of a custom button. [ownerId] is a scene id or a button id; the repository deletes them with it. */
@Entity(tableName = "macro_steps", indices = [Index("ownerId")])
data class StepEntity(
    @PrimaryKey val id: String,
    val ownerId: String,
    val sortOrder: Int,
    val deviceId: String?,
    val commandId: String?,
    val delayMs: Long,
    val repeats: Int,
)
