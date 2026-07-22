package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ProjectForgeDatabase
import com.example.data.local.ProjectForgeDao
import com.example.data.local.GeneratedContentDao
import com.example.data.local.ActivityLogDao
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import com.example.data.model.ActivityEventType
import com.example.data.model.ActivityLogEntity
import com.example.data.model.WorkspaceBackup
import org.json.JSONObject
import kotlinx.coroutines.flow.Flow

class ProjectForgeRepository(
    private val database: ProjectForgeDatabase,
    private val projectDao: ProjectForgeDao,
    private val generatedContentDao: GeneratedContentDao,
    private val activityLogDao: ActivityLogDao
) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjects()

    fun getProjectById(id: Int): Flow<ProjectEntity?> = projectDao.getProjectById(id)

    suspend fun getProjectByIdOneShot(id: Int): ProjectEntity? = projectDao.getProjectByIdOneShot(id)

    suspend fun insertProject(project: ProjectEntity): Long = projectDao.insertProject(project)

    suspend fun updateProject(project: ProjectEntity) = projectDao.updateProject(project)

    suspend fun deleteProject(project: ProjectEntity) = projectDao.deleteProject(project)

    // Generated Content Methods
    fun getGeneratedContentForProject(projectId: Int): Flow<List<GeneratedContentEntity>> =
        generatedContentDao.getGeneratedContentForProject(projectId)

    fun getAllGeneratedContents(): Flow<List<GeneratedContentEntity>> =
        generatedContentDao.getAllGeneratedContents()

    suspend fun insertGeneratedContent(content: GeneratedContentEntity): Long =
        generatedContentDao.insertGeneratedContent(content)

    suspend fun updateGeneratedContent(content: GeneratedContentEntity) =
        generatedContentDao.updateGeneratedContent(content)

    suspend fun deleteGeneratedContent(content: GeneratedContentEntity) =
        generatedContentDao.deleteGeneratedContent(content)

    // Activity Log Methods
    fun getActivityLogsForProject(projectId: Int): Flow<List<ActivityLogEntity>> =
        activityLogDao.getActivityLogsForProject(projectId)

    fun getAllActivityLogs(): Flow<List<ActivityLogEntity>> =
        activityLogDao.getAllActivityLogs()

    suspend fun logActivity(projectId: Int, eventType: ActivityEventType, metadata: JSONObject) {
        activityLogDao.insertActivityLog(
            ActivityLogEntity(
                projectId = projectId,
                actionType = eventType.name,
                message = metadata.toString(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun restoreBackup(backup: WorkspaceBackup) {
        database.withTransaction {
            // Clear all projects (which cascades to generated_contents and activity_logs)
            projectDao.deleteAllProjects()

            // Re-populate projects
            for (item in backup.projects) {
                projectDao.insertProject(
                    ProjectEntity(
                        id = item.id,
                        name = item.name,
                        description = item.description,
                        problemSolved = item.problemSolved,
                        features = item.features,
                        techStack = item.techStack,
                        challenges = item.challenges,
                        fixes = item.fixes,
                        testNotes = item.testNotes,
                        version = item.version,
                        portfolioNotes = item.portfolioNotes,
                        status = item.status,
                        publishStatus = item.publishStatus,
                        checklistItems = item.checklistItems,
                        createdAt = item.createdAt,
                        updatedAt = item.updatedAt
                    )
                )
            }

            // Re-populate generated contents
            for (item in backup.generatedContents) {
                generatedContentDao.insertGeneratedContent(
                    GeneratedContentEntity(
                        id = item.id,
                        projectId = item.projectId,
                        contentType = item.contentType,
                        title = item.title,
                        content = item.content,
                        createdAt = item.createdAt,
                        status = item.status
                    )
                )
            }

            // Re-populate activity logs
            for (item in backup.activityLogs) {
                activityLogDao.insertActivityLog(
                    ActivityLogEntity(
                        id = item.id,
                        projectId = item.projectId,
                        actionType = item.actionType,
                        message = item.message,
                        createdAt = item.createdAt
                    )
                )
            }
        }
    }
}
