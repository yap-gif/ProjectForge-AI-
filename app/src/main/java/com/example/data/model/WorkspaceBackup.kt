package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class WorkspaceBackup(
    val metadata: BackupMetadata,
    val projects: List<ProjectBackupItem>,
    val generatedContents: List<GeneratedContentBackupItem>,
    val activityLogs: List<ActivityLogBackupItem>,
    val settings: BackupSettings? = null
)

@JsonClass(generateAdapter = true)
data class BackupSettings(
    val appLanguage: String? = null,
    val generatedContentLanguage: String? = null,
    val showcaseMode: Boolean? = null,
    val demoWalkthrough: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class BackupMetadata(
    val appName: String,
    val appVersion: String,
    val backupVersion: Int,
    val createdAt: Long,
    val projectCount: Int,
    val generatedContentCount: Int,
    val activityLogCount: Int,
    val isPrivacySafe: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ProjectBackupItem(
    val id: Int,
    val name: String,
    val description: String,
    val problemSolved: String,
    val features: String,
    val techStack: String,
    val challenges: String,
    val fixes: String,
    val testNotes: String,
    val version: String,
    val portfolioNotes: String,
    val status: String,
    val publishStatus: String,
    val checklistItems: String,
    val createdAt: Long,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class GeneratedContentBackupItem(
    val id: Int,
    val projectId: Int,
    val contentType: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val status: String
)

@JsonClass(generateAdapter = true)
data class ActivityLogBackupItem(
    val id: Int,
    val projectId: Int,
    val actionType: String,
    val message: String,
    val createdAt: Long
)
