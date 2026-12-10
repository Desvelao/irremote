package app.ir_remote.data.repository

import app.ir_remote.core.advanced.CustomButton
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedRepositoryTest {
    private class Env : AppEnvironment {
        var n = 0
        override fun now() = 1L
        override fun newId() = "id${n++}"
    }

    private class Favs : FavoriteDao {
        val rows = MutableStateFlow<List<FavoriteEntity>>(emptyList())
        override fun observeAll(): Flow<List<FavoriteEntity>> = rows
        override suspend fun all() = rows.value
        override suspend fun upsert(favorite: FavoriteEntity) { rows.value = rows.value.filter { it.id != favorite.id } + favorite }
        override suspend fun delete(id: String) { rows.value = rows.value.filter { it.id != id } }
        override suspend fun deleteForDevice(deviceId: String) { rows.value = rows.value.filter { it.deviceId != deviceId } }
        override suspend fun deleteForScene(sceneId: String) { rows.value = rows.value.filter { it.sceneId != sceneId } }
    }

    private class Scenes : SceneDao {
        val rows = MutableStateFlow<List<SceneEntity>>(emptyList())
        override fun observeAll(): Flow<List<SceneEntity>> = rows
        override suspend fun all() = rows.value
        override suspend fun get(id: String) = rows.value.firstOrNull { it.id == id }
        override suspend fun upsert(scene: SceneEntity) { rows.value = rows.value.filter { it.id != scene.id } + scene }
        override suspend fun delete(id: String) { rows.value = rows.value.filter { it.id != id } }
    }

    private class Buttons : ButtonDao {
        val rows = MutableStateFlow<List<ButtonEntity>>(emptyList())
        override fun observeForDevice(deviceId: String): Flow<List<ButtonEntity>> = rows
        override suspend fun all() = rows.value
        override suspend fun forDevice(deviceId: String) = rows.value.filter { it.deviceId == deviceId }.sortedBy { it.sortOrder }
        override suspend fun upsert(button: ButtonEntity) { rows.value = rows.value.filter { it.id != button.id } + button }
        override suspend fun delete(id: String) { rows.value = rows.value.filter { it.id != id } }
    }

    private class Steps : StepDao {
        val rows = MutableStateFlow<List<StepEntity>>(emptyList())
        override fun observeAll(): Flow<List<StepEntity>> = rows
        override suspend fun forOwner(ownerId: String) = rows.value.filter { it.ownerId == ownerId }.sortedBy { it.sortOrder }
        override suspend fun all() = rows.value
        override suspend fun deleteForOwner(ownerId: String) { rows.value = rows.value.filter { it.ownerId != ownerId } }
        override suspend fun insert(steps: List<StepEntity>) { rows.value = rows.value.filter { r -> steps.none { it.id == r.id } } + steps }
        override suspend fun replace(ownerId: String, steps: List<StepEntity>) { deleteForOwner(ownerId); insert(steps) }
    }

    private val favs = Favs()
    private val steps = Steps()
    private val buttons = Buttons()
    private val repo = AdvancedRepository(favs, Scenes(), buttons, steps, Env())

    @Test
    fun favoriteTogglesOnAndOff() = runTest {
        assertTrue(repo.toggleFavorite(FavoriteKind.COMMAND, deviceId = "d", commandId = "power"))
        assertTrue(repo.toggleFavorite(FavoriteKind.COMMAND, deviceId = "d", commandId = "mute"))
        assertFalse(repo.toggleFavorite(FavoriteKind.COMMAND, deviceId = "d", commandId = "power"))
        assertEquals(listOf("mute"), repo.observeFavorites().first().map { it.commandId })
    }

    @Test
    fun sceneKeepsStepOrderAndDeleteCleansUp() = runTest {
        val scene = Scene("s", "Watch TV", 0, listOf(MacroStep("a", "d", "power"), MacroStep("b", delayMs = 500), MacroStep("c", "d", "input")))
        repo.saveScene(scene)
        repo.toggleFavorite(FavoriteKind.SCENE, sceneId = "s")
        assertEquals(scene, repo.getScene("s"))
        repo.saveScene(scene.copy(steps = scene.steps.reversed()))
        assertEquals(listOf("c", "b", "a"), repo.getScene("s")!!.steps.map { it.id })
        repo.deleteScene("s")
        assertNull(repo.getScene("s"))
        assertTrue(steps.rows.value.isEmpty())
        assertTrue(favs.rows.value.isEmpty())
    }

    @Test
    fun buttonsReorderAndDuplicateWithNewIds() = runTest {
        repeat(3) { i -> repo.saveButton(CustomButton("b$i", "d1", "B$i", sortOrder = i, steps = listOf(MacroStep("st$i", "d1", "power")))) }
        repo.move("d1", "b2", -1)
        assertEquals(listOf("b0", "b2", "b1"), repo.buttonsFor("d1").map { it.id })
        repo.move("d1", "b0", -1) // already first: nothing changes
        assertEquals("b0", repo.buttonsFor("d1").first().id)
        repo.duplicateLayout("d1", "d2")
        val copy = repo.buttonsFor("d2")
        assertEquals(3, copy.size)
        assertTrue(copy.none { c -> repo.buttonsFor("d1").any { it.id == c.id } })
        assertTrue(copy.flatMap { it.steps }.map { it.id }.toSet().intersect(setOf("st0", "st1", "st2")).isEmpty())
        assertEquals(6, steps.rows.value.size)
    }

    @Test
    fun removingADeviceDropsItsFavoritesAndButtonSteps() = runTest {
        repo.saveButton(CustomButton("b", "d1", "B", steps = listOf(MacroStep("s", "d1", "power"))))
        repo.toggleFavorite(FavoriteKind.DEVICE, deviceId = "d1")
        repo.removeDeviceData("d1")
        assertTrue(favs.rows.value.isEmpty())
        assertTrue(steps.rows.value.isEmpty())
    }
}
