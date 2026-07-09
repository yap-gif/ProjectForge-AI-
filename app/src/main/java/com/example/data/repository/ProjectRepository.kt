package com.example.data.repository

import com.example.data.local.ProjectDao
import com.example.data.local.GeneratedContentDao
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import kotlinx.coroutines.flow.Flow

class ProjectRepository(
    private val projectDao: ProjectDao,
    private val generatedContentDao: GeneratedContentDao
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

    suspend fun insertGeneratedContent(content: GeneratedContentEntity): Long =
        generatedContentDao.insertGeneratedContent(content)

    suspend fun updateGeneratedContent(content: GeneratedContentEntity) =
        generatedContentDao.updateGeneratedContent(content)

    suspend fun deleteGeneratedContent(content: GeneratedContentEntity) =
        generatedContentDao.deleteGeneratedContent(content)
}
