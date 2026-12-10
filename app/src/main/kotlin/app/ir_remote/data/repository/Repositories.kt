package app.ir_remote.data.repository

import app.ir_remote.core.model.Device
import app.ir_remote.core.model.HomeRoom
import app.ir_remote.core.model.RemoteProfile
import app.ir_remote.core.profiles.BundledProfiles
import app.ir_remote.data.database.DeviceDao
import app.ir_remote.data.database.ProfileDao
import app.ir_remote.data.database.RoomDao
import app.ir_remote.data.database.commandEntities
import app.ir_remote.data.database.toDomain
import app.ir_remote.data.database.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Profiles stored in the local database. Bundled profiles are copied in, so everything works offline. */
@Singleton
class ProfileRepository @Inject constructor(private val dao: ProfileDao) {
    private val seedLock = Mutex()
    private var seeded = false

    /** Adds bundled profiles that are missing or older than the shipped version. User profiles are never touched. */
    suspend fun ensureSeeded() = seedLock.withLock {
        if (seeded) return
        seedBundled(BundledProfiles.all)
        seeded = true
    }

    internal suspend fun seedBundled(bundled: List<RemoteProfile>) {
        for (p in bundled) {
            val existing = dao.get(p.id)?.profile
            if (existing == null || existing.version < p.version) save(p)
        }
    }

    fun observeAll(): Flow<List<RemoteProfile>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun get(id: String): RemoteProfile? = dao.get(id)?.toDomain()

    suspend fun save(profile: RemoteProfile) = dao.save(profile.toEntity(), profile.commandEntities())

    suspend fun delete(id: String) = dao.delete(id)
}

@Singleton
class DeviceRepository @Inject constructor(
    private val dao: DeviceDao,
    private val rooms: RoomDao,
    private val advanced: AdvancedRepository,
) {
    fun observeDevices(): Flow<List<Device>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeRooms(): Flow<List<HomeRoom>> = rooms.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun get(id: String): Device? = dao.get(id)?.toDomain()

    suspend fun save(device: Device) = dao.upsert(device.toEntity())

    suspend fun delete(device: Device) {
        advanced.removeDeviceData(device.id)
        dao.delete(device.toEntity())
    }

    suspend fun deleteRoom(room: HomeRoom) = rooms.delete(room.toEntity())

    suspend fun saveRoom(room: HomeRoom) = rooms.upsert(room.toEntity())
}
