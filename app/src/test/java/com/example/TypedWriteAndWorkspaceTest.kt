package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ProjectForgeDatabase
import com.example.data.model.ActivityEventType
import com.example.data.model.ProjectEntity
import com.example.data.repository.ProjectForgeRepository
import com.example.data.service.BackupService
import com.example.data.service.BackupValidator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TypedWriteAndWorkspaceTest {

    private lateinit var db: ProjectForgeDatabase
    private lateinit var repository: ProjectForgeRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ProjectForgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ProjectForgeRepository(
            projectDao = db.projectDao(),
            generatedContentDao = db.generatedContentDao(),
            activityLogDao = db.activityLogDao(),
            database = db
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testTypedWriteApiWithInMemoryRoom() = runBlocking {
        val projectId = 1
        db.projectDao().insertProject(
            ProjectEntity(
                id = projectId,
                name = "Alpha's App",
                description = "Desc",
                problemSolved = "Problem",
                features = "Features",
                techStack = "Tech",
                challenges = "Challenges",
                fixes = "Fixes",
                testNotes = "Notes",
                version = "1.0",
                portfolioNotes = "Portfolio",
                status = "Draft",
                createdAt = 1000L,
                updatedAt = 1000L
            )
        )
        val metadata = JSONObject().put("name", "Alpha's App")

        repository.logActivity(
            projectId = projectId,
            eventType = ActivityEventType.PROJECT_CREATED,
            metadata = metadata
        )

        val logs = repository.getActivityLogsForProject(projectId).first()
        assertEquals(1, logs.size)

        val record = logs[0]
        assertEquals("PROJECT_CREATED", record.actionType)
        assertTrue(record.createdAt > 0L)

        val parsedJson = JSONObject(record.message)
        assertEquals("Alpha's App", parsedJson.getString("name"))

        val rawOverloadExists = ProjectForgeRepository::class.java.declaredMethods.any { method ->
            method.name == "logActivity" &&
                    method.parameterTypes.size == 3 &&
                    method.parameterTypes[1] == String::class.java &&
                    method.parameterTypes[2] == String::class.java
        }
        assertFalse("Raw String production overload must not be present", rawOverloadExists)
    }

    @Test
    fun testWorkspaceBackupAndRestoreIsolation() = runBlocking {
        val p1 = ProjectEntity(
            id = 1,
            name = "Project One",
            description = "Desc 1",
            problemSolved = "Problem 1",
            features = "Features 1",
            techStack = "Tech 1",
            challenges = "Challenges 1",
            fixes = "Fixes 1",
            testNotes = "Test 1",
            version = "1.0",
            portfolioNotes = "Notes 1",
            status = "Draft",
            createdAt = 1000L,
            updatedAt = 1000L
        )
        val p2 = ProjectEntity(
            id = 2,
            name = "Project Two",
            description = "Desc 2",
            problemSolved = "Problem 2",
            features = "Features 2",
            techStack = "Tech 2",
            challenges = "Challenges 2",
            fixes = "Fixes 2",
            testNotes = "Test 2",
            version = "1.0",
            portfolioNotes = "Notes 2",
            status = "In Progress",
            createdAt = 2000L,
            updatedAt = 2000L
        )
        db.projectDao().insertProject(p1)
        db.projectDao().insertProject(p2)

        repository.logActivity(1, ActivityEventType.PROJECT_CREATED, JSONObject().put("name", "Project One"))
        repository.logActivity(2, ActivityEventType.PROJECT_CREATED, JSONObject().put("name", "Project Two"))

        val p1Logs = repository.getActivityLogsForProject(1).first()
        val p2Logs = repository.getActivityLogsForProject(2).first()
        val allLogs = repository.getAllActivityLogs().first()

        val backupService = BackupService(context)
        val plainJson = backupService.generateBackupJson(
            projects = listOf(p1, p2),
            generatedContents = emptyList(),
            activityLogs = allLogs,
            excludeSensitive = false
        )

        val validator = BackupValidator()
        val validatedPlain = validator.validatePlainBackup(plainJson)
        assertTrue(validatedPlain is BackupValidator.ValidationResult.Success)

        val encryptedJson = backupService.generateEncryptedBackupJson(
            projects = listOf(p1, p2),
            generatedContents = emptyList(),
            activityLogs = allLogs,
            password = "secretPass123",
            excludeSensitive = false
        )

        val wrapper = validator.parseEncryptedWrapper(encryptedJson)
        val restoredBackup = backupService.decryptAndValidateBackup(wrapper, "secretPass123")
        repository.restoreBackup(restoredBackup)

        val restoredP1Logs = repository.getActivityLogsForProject(1).first()
        val restoredP2Logs = repository.getActivityLogsForProject(2).first()

        assertTrue(restoredP1Logs.none { it.actionType.startsWith("BACKUP_") })
        assertTrue(restoredP2Logs.none { it.actionType.startsWith("BACKUP_") })

        assertEquals(1, restoredP1Logs.size)
        assertEquals("PROJECT_CREATED", restoredP1Logs[0].actionType)

        assertEquals(1, restoredP2Logs.size)
        assertEquals("PROJECT_CREATED", restoredP2Logs[0].actionType)
    }

    @Test
    fun testBackupHealthStateUpdatesAndNoTimelineEvents() = runBlocking {
        val sharedPrefs = context.getSharedPreferences("projectforge_prefs", Context.MODE_PRIVATE)
        val settingsRepo = com.example.data.repository.SettingsRepository(sharedPrefs)
        val exportService = com.example.data.service.ExportService(context)
        val releasePackService = com.example.data.service.ReleasePackService(context)
        val backupService = BackupService(context)
        val backupValidator = BackupValidator()

        val viewModel = com.example.ui.viewmodel.ProjectViewModel(
            repository = repository,
            exportService = exportService,
            settingsRepository = settingsRepo,
            releasePackService = releasePackService,
            backupService = backupService,
            backupValidator = backupValidator
        )

        // 1. Plain backup updates Backup Health
        viewModel.updateBackupHealthMetadata(1700000000000L, "Plain JSON", 5, "Passed (Plain)")
        assertEquals(1700000000000L, viewModel.lastBackupTime.value)
        assertEquals("Plain JSON", viewModel.lastBackupType.value)
        assertEquals(5, viewModel.lastBackupItemCount.value)
        assertEquals("Passed (Plain)", viewModel.lastValidationStatus.value)

        // 2. Encrypted backup updates Backup Health
        viewModel.updateBackupHealthMetadata(1700005000000L, "Encrypted JSON (AES-256-GCM)", 5, "Passed (AES-256-GCM)")
        assertEquals(1700005000000L, viewModel.lastBackupTime.value)
        assertEquals("Encrypted JSON (AES-256-GCM)", viewModel.lastBackupType.value)

        // 3. Restore status updates validation status
        viewModel.updateValidationStatus("Passed (Validated Encrypted)")
        assertEquals("Passed (Validated Encrypted)", viewModel.lastValidationStatus.value)

        // 4. Verify no project receives a BACKUP_* timeline event
        val allLogs = repository.getAllActivityLogs().first()
        assertTrue("No project activity log should be a BACKUP_* event", allLogs.none { it.actionType.startsWith("BACKUP_") })
    }
}
