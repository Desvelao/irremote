package app.ir_remote.data.repository

import app.ir_remote.core.advanced.Backup
import app.ir_remote.core.advanced.BackupJson
import app.ir_remote.core.advanced.CustomButton
import app.ir_remote.core.advanced.Scene
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.data.database.ButtonDao
import app.ir_remote.data.database.DeviceDao
import app.ir_remote.data.database.FavoriteDao
import app.ir_remote.data.database.LearnedSignalDao
import app.ir_remote.data.database.RoomDao
import app.ir_remote.data.database.SceneDao
import app.ir_remote.data.database.StepDao
import app.ir_remote.data.database.toDomain
import app.ir_remote.data.database.toEntity
import app.ir_remote.util.AppEnvironment
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Whole-app backup to one JSON file and restore from it. Restoring merges by id and never deletes anything. */
@Singleton
class BackupRepository @Inject constructor(
    private val rooms: RoomDao,
    private val devices: DeviceDao,
    private val profiles: ProfileRepository,
    private val learned: LearnedSignalDao,
    private val favorites: FavoriteDao,
    private val scenes: SceneDao,
    private val buttons: ButtonDao,
    private val steps: StepDao,
    private val advanced: AdvancedRepository,
    private val env: AppEnvironment,
) {
    suspend fun export(): String {
        profiles.ensureSeeded()
        val deviceList = devices.observeAll().first().map { it.toDomain() }
        val stepsByOwner = steps.all().groupBy { it.ownerId }
        val learnedAll = deviceList.flatMap { learned.observeForDevice(it.id).first().map { l -> l.toDomain() } }
        return BackupJson.export(
            Backup(
                rooms = rooms.observeAll().first().map { it.toDomain() },
                devices = deviceList,
                // Bundled profiles come with the app; everything else is the user's.
                profiles = profiles.observeAll().first().filter { it.source != ProfileSource.BUNDLED },
                learned = learnedAll,
                favorites = favorites.all().map { it.toDomain() },
                scenes = scenes.all().map { Scene(it.id, it.name, it.sortOrder, stepsByOwner[it.id].orEmpty().map { s -> s.toDomain() }) },
                buttons = buttons.all().map { it.toDomain(stepsByOwner[it.id].orEmpty().map { s -> s.toDomain() }) },
            ),
            env.now(),
        )
    }

    /** Returns a one-line summary, or the reason nothing was restored. */
    suspend fun restore(text: String): Result<String> {
        val r = BackupJson.import(text)
        val b = r.backup ?: return Result.failure(IllegalArgumentException(r.error ?: "Invalid backup"))
        profiles.ensureSeeded()
        b.rooms.forEach { rooms.upsert(it.toEntity()) }
        // Profiles first (devices point at them), then devices, then everything that points at devices.
        b.profiles.forEach { profiles.save(it.copy(source = if (it.id.startsWith("custom_")) ProfileSource.LEARNED else ProfileSource.USER_CREATED)) }
        b.devices.forEach { devices.upsert(it.toEntity()) }
        b.learned.forEach { learned.upsert(it.toEntity()) }
        b.favorites.forEach { favorites.upsert(it.toEntity()) }
        b.scenes.forEach { advanced.saveScene(it) }
        b.buttons.forEach { advanced.saveButton(it) }
        return Result.success("Restored ${b.devices.size} remotes, ${b.scenes.size} scenes, ${b.buttons.size} buttons, ${b.favorites.size} favorites")
    }
}
