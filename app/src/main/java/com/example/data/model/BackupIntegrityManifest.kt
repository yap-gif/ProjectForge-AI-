package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupIntegrityManifest(
    val payloadSha256: String,
    val projectCount: Int,
    val generatedContentCount: Int,
    val activityLogCount: Int,
    val backupVersion: Int,
    val appVersion: String,
    val createdAt: Long,
    val encrypted: Boolean
)
