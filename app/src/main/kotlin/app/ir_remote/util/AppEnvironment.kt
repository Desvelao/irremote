package app.ir_remote.util

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Time and ids come from here so view models stay deterministic in tests. */
interface AppEnvironment {
    fun now(): Long

    fun newId(): String
}

@Singleton
class SystemEnvironment @Inject constructor() : AppEnvironment {
    override fun now() = System.currentTimeMillis()

    override fun newId() = UUID.randomUUID().toString()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class EnvironmentModule {
    @Binds abstract fun environment(impl: SystemEnvironment): AppEnvironment
}
