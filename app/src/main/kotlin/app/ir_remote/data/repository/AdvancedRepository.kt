package app.ir_remote.data.repository

import app.ir_remote.core.advanced.CustomButton
import app.ir_remote.core.advanced.Favorite
import app.ir_remote.core.advanced.FavoriteKind
import app.ir_remote.core.advanced.MacroStep
import app.ir_remote.core.advanced.Scene
import app.ir_remote.data.database.ButtonDao
import app.ir_remote.data.database.ButtonEntity
import app.ir_remote.data.database.FavoriteDao
import app.ir_remote.data.database.FavoriteEntity
import app.ir_remote.data.database.SceneDao
import app.ir_remote.data.database.SceneEntity
import app.ir_remote.data.database.StepDao
import app.ir_remote.data.database.StepEntity
import app.ir_remote.util.AppEnvironment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

fun FavoriteEntity.toDomain() = Favorite(id, FavoriteKind.valueOf(kind), deviceId, commandId, sceneId, sortOrder)
fun Favorite.toEntity() = FavoriteEntity(id, kind.name, deviceId, commandId, sceneId, sortOrder)
fun StepEntity.toDomain() = MacroStep(id, deviceId, commandId, delayMs, repeats)
fun MacroStep.toEntity(ownerId: String, order: Int) = StepEntity(id, ownerId, order, deviceId, commandId, delayMs, repeats)
fun ButtonEntity.toDomain(steps: List<MacroStep>) = CustomButton(id, deviceId, label, icon, color, span, sortOrder, groupName, steps)
fun CustomButton.toEntity() = ButtonEntity(id, deviceId, label, icon, color, span.coerceIn(1, CustomButton.MAX_SPAN), sortOrder, group)

/** Favorites, scenes and custom remote layouts (Phase 6). Steps live in one table, keyed by their scene or button. */
@Singleton
class AdvancedRepository @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val sceneDao: SceneDao,
    private val buttonDao: ButtonDao,
    private val stepDao: StepDao,
    private val env: AppEnvironment,
) {
    // Favorites
    fun observeFavorites(): Flow<List<Favorite>> = favoriteDao.observeAll().map { l -> l.map { it.toDomain() } }

    /** Adds the favorite when it is not there, removes it otherwise. Returns true when it is now a favorite. */
    suspend fun toggleFavorite(kind: FavoriteKind, deviceId: String? = null, commandId: String? = null, sceneId: String? = null): Boolean {
        val all = favoriteDao.all()
        val existing = all.firstOrNull { it.kind == kind.name && it.deviceId == deviceId && it.commandId == commandId && it.sceneId == sceneId }
        if (existing != null) { favoriteDao.delete(existing.id); return false }
        favoriteDao.upsert(Favorite(env.newId(), kind, deviceId, commandId, sceneId, (all.maxOfOrNull { it.sortOrder } ?: 0) + 1).toEntity())
        return true
    }

    suspend fun removeFavorite(id: String) = favoriteDao.delete(id)

    // Scenes
    fun observeScenes(): Flow<List<Scene>> = combine(sceneDao.observeAll(), stepDao.observeAll()) { scenes, steps ->
        val byOwner = steps.groupBy { it.ownerId }
        scenes.map { Scene(it.id, it.name, it.sortOrder, byOwner[it.id].orEmpty().map(StepEntity::toDomain)) }
    }

    suspend fun getScene(id: String): Scene? = sceneDao.get(id)?.let { Scene(it.id, it.name, it.sortOrder, stepDao.forOwner(id).map(StepEntity::toDomain)) }

    suspend fun saveScene(scene: Scene) {
        sceneDao.upsert(SceneEntity(scene.id, scene.name, scene.sortOrder))
        stepDao.replace(scene.id, scene.steps.mapIndexed { i, s -> s.toEntity(scene.id, i) })
    }

    suspend fun deleteScene(id: String) {
        sceneDao.delete(id)
        stepDao.deleteForOwner(id)
        favoriteDao.deleteForScene(id)
    }

    // Custom buttons
    fun observeButtons(deviceId: String): Flow<List<CustomButton>> = combine(buttonDao.observeForDevice(deviceId), stepDao.observeAll()) { buttons, steps ->
        val byOwner = steps.groupBy { it.ownerId }
        buttons.map { it.toDomain(byOwner[it.id].orEmpty().map(StepEntity::toDomain)) }
    }

    suspend fun buttonsFor(deviceId: String): List<CustomButton> =
        buttonDao.forDevice(deviceId).map { it.toDomain(stepDao.forOwner(it.id).map(StepEntity::toDomain)) }

    suspend fun saveButton(button: CustomButton) {
        buttonDao.upsert(button.toEntity())
        stepDao.replace(button.id, button.steps.mapIndexed { i, s -> s.toEntity(button.id, i) })
    }

    suspend fun deleteButton(id: String) {
        buttonDao.delete(id)
        stepDao.deleteForOwner(id)
    }

    /** Swaps a button with its neighbour ([delta] -1 up, +1 down). */
    suspend fun move(deviceId: String, buttonId: String, delta: Int) {
        val list = buttonsFor(deviceId)
        val i = list.indexOfFirst { it.id == buttonId }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        val reordered = list.toMutableList().apply { add(j, removeAt(i)) }
        reordered.forEachIndexed { order, b -> if (b.sortOrder != order) buttonDao.upsert(b.copy(sortOrder = order).toEntity()) }
    }

    /** Copies every button of one remote to another, with new ids. Steps keep pointing at the same commands. */
    suspend fun duplicateLayout(fromDeviceId: String, toDeviceId: String) {
        for (b in buttonsFor(fromDeviceId)) {
            saveButton(b.copy(id = env.newId(), deviceId = toDeviceId, steps = b.steps.map { it.copy(id = env.newId()) }))
        }
    }

    /** Clean-up when a remote is deleted: its favorites and the steps of its buttons (the buttons cascade). */
    suspend fun removeDeviceData(deviceId: String) {
        buttonDao.forDevice(deviceId).forEach { stepDao.deleteForOwner(it.id) }
        favoriteDao.deleteForDevice(deviceId)
    }

    suspend fun snapshotScenes(): List<Scene> = observeScenes().first()
}
