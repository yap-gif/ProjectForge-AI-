package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import com.example.data.model.ActivityLogEntity

@Database(entities = [ProjectEntity::class, GeneratedContentEntity::class, ActivityLogEntity::class], version = 6, exportSchema = true)
abstract class ProjectForgeDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectForgeDao
    abstract fun generatedContentDao(): GeneratedContentDao
    abstract fun activityLogDao(): ActivityLogDao

    companion object {
        @Volatile
        private var INSTANCE: ProjectForgeDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Schema version 1 and 2 are identical, migration paths are preserved.
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `generated_contents` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `projectId` INTEGER NOT NULL, 
                        `contentType` TEXT NOT NULL, 
                        `title` TEXT NOT NULL, 
                        `content` TEXT NOT NULL, 
                        `createdAt` INTEGER NOT NULL, 
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE 
                    )
                """)
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_generated_contents_projectId` ON `generated_contents` (`projectId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `generated_contents` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'Draft'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `projects` ADD COLUMN `publishStatus` TEXT NOT NULL DEFAULT 'Draft'")
                database.execSQL("ALTER TABLE `projects` ADD COLUMN `checklistItems` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `activity_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `projectId` INTEGER NOT NULL, 
                        `actionType` TEXT NOT NULL, 
                        `message` TEXT NOT NULL, 
                        `createdAt` INTEGER NOT NULL, 
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE 
                    )
                """)
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_logs_projectId` ON `activity_logs` (`projectId`)")
            }
        }

        fun getDatabase(context: Context): ProjectForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ProjectForgeDatabase::class.java,
                    "life_control_database" // Legacy physical database filename retained to preserve existing installations
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
