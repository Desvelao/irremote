package app.ir_remote.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ProfileWithCommands(
    @Embedded val profile: ProfileEntity,
    @Relation(parentColumn = "id", entityColumn = "profileId") val commands: List<CommandEntity>,
)

@Dao
interface RoomDao {
    @Query("SELECT * FROM rooms ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<RoomEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(room: RoomEntity)

    @Delete
    suspend fun delete(room: RoomEntity)
}

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY createdAt")
    fun observeAll(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE id = :id")
    suspend fun get(id: String): DeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceEntity)

    @Delete
    suspend fun delete(device: DeviceEntity)
}

@Dao
interface ProfileDao {
    @Transaction
    @Query("SELECT * FROM profiles ORDER BY manufacturer, model")
    fun observeAll(): Flow<List<ProfileWithCommands>>

    @Transaction
    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun get(id: String): ProfileWithCommands?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Query("DELETE FROM commands WHERE profileId = :profileId")
    suspend fun deleteCommands(profileId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommands(commands: List<CommandEntity>)

    /** Replaces the profile and all its commands in one transaction. */
    @Transaction
    suspend fun save(profile: ProfileEntity, commands: List<CommandEntity>) {
        upsertProfile(profile)
        deleteCommands(profile.id)
        insertCommands(commands)
    }

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface LearnedSignalDao {
    @Query("SELECT * FROM learned_signals WHERE deviceId = :deviceId ORDER BY capturedAt")
    fun observeForDevice(deviceId: String): Flow<List<LearnedSignalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(signal: LearnedSignalEntity)

    @Query("DELETE FROM learned_signals WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun all(): List<FavoriteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM favorites WHERE deviceId = :deviceId")
    suspend fun deleteForDevice(deviceId: String)

    @Query("DELETE FROM favorites WHERE sceneId = :sceneId")
    suspend fun deleteForScene(sceneId: String)
}

@Dao
interface SceneDao {
    @Query("SELECT * FROM scenes ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<SceneEntity>>

    @Query("SELECT * FROM scenes")
    suspend fun all(): List<SceneEntity>

    @Query("SELECT * FROM scenes WHERE id = :id")
    suspend fun get(id: String): SceneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(scene: SceneEntity)

    @Query("DELETE FROM scenes WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ButtonDao {
    @Query("SELECT * FROM custom_buttons WHERE deviceId = :deviceId ORDER BY sortOrder, id")
    fun observeForDevice(deviceId: String): Flow<List<ButtonEntity>>

    @Query("SELECT * FROM custom_buttons")
    suspend fun all(): List<ButtonEntity>

    @Query("SELECT * FROM custom_buttons WHERE deviceId = :deviceId ORDER BY sortOrder, id")
    suspend fun forDevice(deviceId: String): List<ButtonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(button: ButtonEntity)

    @Query("DELETE FROM custom_buttons WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface StepDao {
    @Query("SELECT * FROM macro_steps ORDER BY ownerId, sortOrder")
    fun observeAll(): Flow<List<StepEntity>>

    @Query("SELECT * FROM macro_steps WHERE ownerId = :ownerId ORDER BY sortOrder")
    suspend fun forOwner(ownerId: String): List<StepEntity>

    @Query("SELECT * FROM macro_steps")
    suspend fun all(): List<StepEntity>

    @Query("DELETE FROM macro_steps WHERE ownerId = :ownerId")
    suspend fun deleteForOwner(ownerId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(steps: List<StepEntity>)

    @Transaction
    suspend fun replace(ownerId: String, steps: List<StepEntity>) {
        deleteForOwner(ownerId)
        insert(steps)
    }
}
