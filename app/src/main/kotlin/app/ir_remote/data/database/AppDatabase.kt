package app.ir_remote.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Version 2 (1 plus favorites, scenes, custom buttons and macro steps; see [MIGRATION_1_2]). Any schema change needs a version bump and a real Migration (never destructive); the exported schema
 * in app/schemas/ is committed.
 */
@Database(
    entities = [
        RoomEntity::class, ProfileEntity::class, DeviceEntity::class, CommandEntity::class, LearnedSignalEntity::class,
        FavoriteEntity::class, SceneEntity::class, ButtonEntity::class, StepEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun rooms(): RoomDao
    abstract fun devices(): DeviceDao
    abstract fun profiles(): ProfileDao
    abstract fun learnedSignals(): LearnedSignalDao
    abstract fun favorites(): FavoriteDao
    abstract fun scenes(): SceneDao
    abstract fun buttons(): ButtonDao
    abstract fun steps(): StepDao

    companion object {
        const val NAME = "app.db"
    }
}
