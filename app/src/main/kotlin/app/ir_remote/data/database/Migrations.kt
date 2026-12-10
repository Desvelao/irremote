package app.ir_remote.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Version 1 to 2: adds favorites, scenes, custom buttons and macro steps. Existing tables are untouched, so no user
 * data is lost. The SQL is the exact `createSql` of the exported schema `2.json`; `MigrationSchemaTest` checks that.
 */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_1_2_SQL.forEach(db::execSQL)
    }
}

internal val MIGRATION_1_2_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS `favorites` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, `deviceId` TEXT, `commandId` TEXT, `sceneId` TEXT, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `scenes` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `custom_buttons` (`id` TEXT NOT NULL, `deviceId` TEXT NOT NULL, `label` TEXT NOT NULL, `icon` TEXT, `color` TEXT, `span` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `groupName` TEXT, PRIMARY KEY(`id`), FOREIGN KEY(`deviceId`) REFERENCES `devices`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
    "CREATE INDEX IF NOT EXISTS `index_custom_buttons_deviceId` ON `custom_buttons` (`deviceId`)",
    "CREATE TABLE IF NOT EXISTS `macro_steps` (`id` TEXT NOT NULL, `ownerId` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `deviceId` TEXT, `commandId` TEXT, `delayMs` INTEGER NOT NULL, `repeats` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_macro_steps_ownerId` ON `macro_steps` (`ownerId`)",
)
