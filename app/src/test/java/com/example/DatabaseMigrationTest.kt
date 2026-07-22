package com.example

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.ProjectForgeDatabase
import com.example.data.model.ProjectEntity
import com.example.data.model.WorkspaceBackup
import com.example.data.repository.ProjectForgeRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ProjectForgeDatabase::class.java
    )

    @Test
    fun testAllMigrationsChain() {
        // 1. Create a real version 1 database using MigrationTestHelper
        var db = helper.createDatabase("test_migration_database", 1)
        
        // 2. Insert version 1 sample records
        db.execSQL("""
            INSERT INTO projects (id, name, description, problemSolved, features, techStack, challenges, fixes, testNotes, version, portfolioNotes, status, createdAt, updatedAt)
            VALUES (101, 'Legacy Project V1', 'Legacy Description', 'Problem solved', 'Features', 'Kotlin', 'Challenges', 'Fixes', 'Test notes', '1.0', 'Portfolio notes', 'Draft', 123456789, 123456789)
        """)
        db.close()

        // 3. Run migrations 1 through 6
        db = helper.runMigrationsAndValidate(
            "test_migration_database",
            6,
            true,
            ProjectForgeDatabase.MIGRATION_1_2,
            ProjectForgeDatabase.MIGRATION_2_3,
            ProjectForgeDatabase.MIGRATION_3_4,
            ProjectForgeDatabase.MIGRATION_4_5,
            ProjectForgeDatabase.MIGRATION_5_6
        )

        // 4. Validate the final schema and verify original records remain
        val cursor = db.query("SELECT * FROM projects WHERE id = 101")
        assertTrue("Original project record should remain in migrated database", cursor.moveToFirst())
        
        val nameIndex = cursor.getColumnIndex("name")
        val descIndex = cursor.getColumnIndex("description")
        val publishStatusIndex = cursor.getColumnIndex("publishStatus")
        val checklistItemsIndex = cursor.getColumnIndex("checklistItems")
        
        assertEquals("Legacy Project V1", cursor.getString(nameIndex))
        assertEquals("Legacy Description", cursor.getString(descIndex))
        
        // Check new columns added in version 5 are populated with their default values
        assertEquals("Draft", cursor.getString(publishStatusIndex))
        assertEquals("", cursor.getString(checklistItemsIndex))
        
        cursor.close()
        db.close()
    }

    @Test
    fun testRestoreBackup_atomicTransactionRollbackOnFailure() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        
        // Use an in-memory database to represent active DB state
        val db = Room.inMemoryDatabaseBuilder(context, ProjectForgeDatabase::class.java)
            .allowMainThreadQueries()
            .addMigrations(
                ProjectForgeDatabase.MIGRATION_1_2,
                ProjectForgeDatabase.MIGRATION_2_3,
                ProjectForgeDatabase.MIGRATION_3_4,
                ProjectForgeDatabase.MIGRATION_4_5,
                ProjectForgeDatabase.MIGRATION_5_6
            )
            .build()

        val projectDao = db.projectDao()
        val generatedDao = db.generatedContentDao()
        val activityDao = db.activityLogDao()
        
        val repository = ProjectForgeRepository(db, projectDao, generatedDao, activityDao)

        // 1. Setup initial active database state
        val originalProject = ProjectEntity(
            id = 101,
            name = "Original Active Project",
            description = "Initial",
            problemSolved = "",
            features = "",
            techStack = "",
            challenges = "",
            fixes = "",
            testNotes = "",
            version = "1.0",
            portfolioNotes = ""
        )
        repository.insertProject(originalProject)

        // Confirm initial project is present
        var currentProjects = repository.allProjects.first()
        assertEquals(1, currentProjects.size)
        assertEquals("Original Active Project", currentProjects[0].name)

        // 2. Construct a corrupted backup that will fail midway during restore
        val badBackup = WorkspaceBackup(
            metadata = com.example.data.model.BackupMetadata(
                appName = "ProjectForge AI",
                appVersion = "2.5.0",
                backupVersion = 1,
                createdAt = System.currentTimeMillis(),
                projectCount = 1,
                generatedContentCount = 1,
                activityLogCount = 0,
                isPrivacySafe = false
            ),
            projects = listOf(
                com.example.data.model.ProjectBackupItem(
                    id = 202,
                    name = "Restored Project",
                    description = "Should rollback",
                    problemSolved = "",
                    features = "",
                    techStack = "",
                    challenges = "",
                    fixes = "",
                    testNotes = "",
                    version = "1.0",
                    portfolioNotes = "",
                    status = "Draft",
                    publishStatus = "Draft",
                    checklistItems = "",
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            ),
            generatedContents = listOf(
                com.example.data.model.GeneratedContentBackupItem(
                    id = 1,
                    projectId = 9999, // INVALID PROJECT ID (causes foreign key constraint failure!)
                    contentType = "Readme",
                    title = "Failed Item",
                    content = "Violates FK constraint",
                    createdAt = System.currentTimeMillis(),
                    status = "Draft"
                )
            ),
            activityLogs = emptyList()
        )

        // 3. Attempt to restore and expect it to fail
        var restoreThrewException = false
        try {
            repository.restoreBackup(badBackup)
        } catch (e: Exception) {
            restoreThrewException = true
        }

        assertTrue("Restore should have thrown exception due to constraint violation", restoreThrewException)

        // 4. Verify that the restore transaction rolled back completely!
        currentProjects = repository.allProjects.first()
        assertEquals("Database changes must have rolled back completely upon failure!", 1, currentProjects.size)
        assertEquals("Original Active Project", currentProjects[0].name)

        db.close()
    }
}
