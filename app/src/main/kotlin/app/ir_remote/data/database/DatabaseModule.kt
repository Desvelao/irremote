package app.ir_remote.data.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).addMigrations(MIGRATION_1_2).build()

    @Provides fun rooms(db: AppDatabase) = db.rooms()
    @Provides fun devices(db: AppDatabase) = db.devices()
    @Provides fun profiles(db: AppDatabase) = db.profiles()
    @Provides fun learnedSignals(db: AppDatabase) = db.learnedSignals()
    @Provides fun favorites(db: AppDatabase) = db.favorites()
    @Provides fun scenes(db: AppDatabase) = db.scenes()
    @Provides fun buttons(db: AppDatabase) = db.buttons()
    @Provides fun steps(db: AppDatabase) = db.steps()
}
