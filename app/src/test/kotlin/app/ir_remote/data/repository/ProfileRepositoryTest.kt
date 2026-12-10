package app.ir_remote.data.repository

import app.ir_remote.core.profiles.BundledProfiles
import app.ir_remote.data.database.CommandEntity
import app.ir_remote.data.database.ProfileDao
import app.ir_remote.data.database.ProfileEntity
import app.ir_remote.data.database.ProfileWithCommands
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileRepositoryTest {
    private class FakeDao : ProfileDao {
        val profiles = mutableMapOf<String, ProfileEntity>()
        val commands = mutableMapOf<String, List<CommandEntity>>()
        var saves = 0

        override fun observeAll(): Flow<List<ProfileWithCommands>> = emptyFlow()

        override suspend fun get(id: String): ProfileWithCommands? =
            profiles[id]?.let { ProfileWithCommands(it, commands[id].orEmpty()) }

        override suspend fun upsertProfile(profile: ProfileEntity) { profiles[profile.id] = profile }

        override suspend fun deleteCommands(profileId: String) { commands.remove(profileId) }

        override suspend fun insertCommands(commands: List<CommandEntity>) {
            commands.groupBy { it.profileId }.forEach { (id, list) -> this.commands[id] = list }
        }

        override suspend fun save(profile: ProfileEntity, commands: List<CommandEntity>) {
            saves++
            upsertProfile(profile)
            deleteCommands(profile.id)
            insertCommands(commands)
        }

        override suspend fun delete(id: String) { profiles.remove(id) }
    }

    @Test
    fun seedsBundledProfilesOnce() = runTest {
        val dao = FakeDao()
        val repo = ProfileRepository(dao)
        repo.ensureSeeded()
        repo.ensureSeeded()
        assertEquals(BundledProfiles.all.size, dao.saves)
        assertTrue(dao.profiles.containsKey("lg_tv_nec_04"))
        assertEquals(BundledProfiles.lgTv.commands.size, dao.commands.getValue("lg_tv_nec_04").size)
    }

    @Test
    fun newerBundledVersionReplacesOlderButKeepsUserProfiles() = runTest {
        val dao = FakeDao()
        val repo = ProfileRepository(dao)
        val user = BundledProfiles.lgTv.copy(id = "mine", source = app.ir_remote.core.model.ProfileSource.USER_CREATED)
        repo.save(user)
        repo.seedBundled(BundledProfiles.all)
        val saves = dao.saves
        repo.seedBundled(BundledProfiles.all)
        assertEquals(saves, dao.saves)
        repo.seedBundled(listOf(BundledProfiles.lgTv.copy(version = 2, notes = "updated")))
        assertEquals(2, dao.profiles.getValue("lg_tv_nec_04").version)
        assertEquals("USER_CREATED", dao.profiles.getValue("mine").source)
    }

    @Test
    fun savesAndReadsBackAProfileBuiltInTheAdvancedTools() = runTest {
        val repo = ProfileRepository(FakeDao())
        val empty = (app.ir_remote.core.dev.ProfileBuilder.newProfile("My TV", emptySet()) as app.ir_remote.core.dev.BuildResult.Ok).profile
        val signal = app.ir_remote.core.model.ProtocolSignal("nec", 4, 8)
        val built = (app.ir_remote.core.dev.ProfileBuilder.withCommand(empty, "power", "Power", signal) as app.ir_remote.core.dev.BuildResult.Ok).profile
        repo.save(built)
        val back = repo.get(built.id)!!
        assertEquals(built.id, back.id)
        assertEquals(listOf("power"), back.commands.map { it.id })
        assertEquals(signal, back.commands.single().signal)
        assertEquals(app.ir_remote.core.model.ProfileSource.USER_CREATED, back.source)
    }
}
