package com.example.ui.util

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.data.model.ActivityEventType
import com.example.data.model.ActivityLogEntity
import com.example.data.service.GeneratedContentType
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date

data class LocalizedActivity(
    val title: String,
    val message: String,
    val formattedDate: String,
    val icon: ImageVector,
    val iconColor: Color
)

object ActivityLogLocalizer {

    fun formatActivity(
        log: ActivityLogEntity,
        context: Context
    ): LocalizedActivity {
        return formatActivity(
            actionType = log.actionType,
            message = log.message,
            createdAt = log.createdAt,
            context = context
        )
    }

    fun formatActivity(
        actionType: String,
        message: String,
        createdAt: Long,
        context: Context
    ): LocalizedActivity {
        val appLocale = try {
            context.resources.configuration.locales[0]
        } catch (e: Exception) {
            java.util.Locale.getDefault()
        }

        val formattedDate = try {
            java.text.DateFormat.getDateTimeInstance(
                java.text.DateFormat.MEDIUM,
                java.text.DateFormat.SHORT,
                appLocale
            ).format(Date(createdAt))
        } catch (e: Exception) {
            SimpleDateFormat("MMM dd, yyyy - HH:mm", appLocale).format(Date(createdAt))
        }

        val jsonObj = try {
            if (message.trim().startsWith("{")) JSONObject(message) else null
        } catch (e: Exception) {
            null
        }

        val normalizedActionType = actionType.trim().replace(" ", "_")
        val eventType = ActivityEventType.values().find {
            it.name.equals(actionType, ignoreCase = true) || it.name.equals(normalizedActionType, ignoreCase = true)
        }

        var title: String
        var msg: String
        var icon: ImageVector
        var iconColor: Color

        when (eventType) {
            ActivityEventType.PROJECT_CREATED -> {
                title = context.getString(R.string.activity_action_project_created)
                icon = Icons.Default.Add
                iconColor = Color(0xFF81C784)
                val param = jsonObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: jsonObj?.optString("projectName")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_project_created_param, param)
                } else {
                    context.getString(R.string.activity_msg_project_created)
                }
            }

            ActivityEventType.PROJECT_EDITED -> {
                title = context.getString(R.string.activity_action_project_edited)
                icon = Icons.Outlined.Edit
                iconColor = Color(0xFF64B5F6)
                val param = jsonObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: jsonObj?.optString("projectName")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_project_edited_param, param)
                } else {
                    context.getString(R.string.activity_msg_project_edited)
                }
            }

            ActivityEventType.PUBLISH_STATUS_CHANGED -> {
                title = context.getString(R.string.activity_action_publish_status_changed)
                icon = Icons.Default.EditNote
                iconColor = Color(0xFF64B5F6)
                val rawStatus = jsonObj?.optString("status")?.takeIf { it.isNotBlank() }
                    ?: jsonObj?.optString("newStatus")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val normStatus = rawStatus.trim().uppercase().replace(" ", "_").replace("-", "_")
                val localizedStatus = when (normStatus) {
                    "DRAFT" -> context.getString(R.string.status_draft)
                    "IN_PROGRESS", "INPROGRESS" -> context.getString(R.string.status_in_progress)
                    "COMPLETED" -> context.getString(R.string.status_completed)
                    "SHOWCASE_READY", "SHOWCASEREADY" -> context.getString(R.string.status_showcase_ready)
                    "DOCS_READY", "DOCSREADY" -> context.getString(R.string.status_docs_ready)
                    "RELEASE_PACK_READY", "RELEASEPACKREADY" -> context.getString(R.string.status_release_pack_ready)
                    "PUBLISHED" -> context.getString(R.string.status_published)
                    else -> rawStatus
                }
                msg = context.getString(R.string.activity_msg_publish_status_changed, localizedStatus)
            }

            ActivityEventType.CONTENT_GENERATED -> {
                title = context.getString(R.string.activity_action_content_generated)
                icon = Icons.Default.AutoAwesome
                iconColor = Color(0xFFD1E4FF)

                val contentTypeStr = jsonObj?.optString("contentType") ?: ""
                val mode = jsonObj?.optString("mode") ?: ""

                var localizedType = ""
                for (type in GeneratedContentType.values()) {
                    if (contentTypeStr.equals(type.name, ignoreCase = true) || message.contains(type.name)) {
                        localizedType = context.getString(type.displayNameRes)
                        break
                    }
                }
                if (localizedType.isEmpty()) {
                    localizedType = context.getString(R.string.content_type_generic)
                }

                msg = when {
                    mode == "offline" || message.contains("offline templates") -> {
                        context.getString(R.string.activity_msg_gen_offline, localizedType)
                    }
                    mode == "fallback_consent" || message.contains("consent required") -> {
                        context.getString(R.string.activity_msg_gen_fallback_consent, localizedType)
                    }
                    mode == "fallback_api_key" || message.contains("API key missing") -> {
                        context.getString(R.string.activity_msg_gen_fallback_api_key, localizedType)
                    }
                    mode == "fallback_network" || message.contains("network failure") -> {
                        context.getString(R.string.activity_msg_gen_fallback_network, localizedType)
                    }
                    mode == "fallback_remote" || message.contains("remote failure") -> {
                        context.getString(R.string.activity_msg_gen_fallback_remote, localizedType)
                    }
                    mode.startsWith("fallback") || message.contains("offline fallback") -> {
                        context.getString(R.string.activity_msg_gen_fallback, localizedType)
                    }
                    else -> {
                        context.getString(R.string.activity_msg_gen_success, localizedType)
                    }
                }
            }

            ActivityEventType.CONTENT_SAVED -> {
                title = context.getString(R.string.activity_action_content_saved)
                icon = Icons.Default.Save
                iconColor = Color(0xFF64B5F6)
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_content_saved_param, param)
                } else {
                    context.getString(R.string.activity_msg_content_saved)
                }
            }

            ActivityEventType.CONTENT_FINALIZED -> {
                title = context.getString(R.string.activity_action_content_marked_final)
                icon = Icons.Default.CheckCircle
                iconColor = Color(0xFF81C784)
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_content_final_param, param)
                } else {
                    context.getString(R.string.activity_msg_content_final)
                }
            }

            ActivityEventType.CONTENT_ARCHIVED -> {
                title = context.getString(R.string.activity_action_content_archived)
                icon = Icons.Default.Archive
                iconColor = Color(0xFF64B5F6)
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_content_archived_param, param)
                } else {
                    context.getString(R.string.activity_msg_content_archived)
                }
            }

            ActivityEventType.CHANGELOG_GENERATED -> {
                title = context.getString(R.string.activity_action_changelog_generated)
                icon = Icons.Default.History
                iconColor = Color(0xFF64B5F6)
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_changelog_param, param)
                } else {
                    context.getString(R.string.activity_msg_changelog)
                }
            }

            ActivityEventType.RELEASE_PACK_BUILT -> {
                title = context.getString(R.string.activity_action_release_pack_built)
                icon = Icons.Default.Build
                iconColor = Color(0xFFFFB74D)
                val version = jsonObj?.optString("version")?.takeIf { it.isNotBlank() }
                    ?: extractVersionParam(message)
                msg = context.getString(R.string.activity_msg_release_pack_built, version)
            }

            ActivityEventType.ZIP_EXPORTED -> {
                title = context.getString(R.string.activity_action_zip_exported)
                icon = Icons.Default.FolderZip
                iconColor = Color(0xFF64B5F6)
                val version = jsonObj?.optString("version")?.takeIf { it.isNotBlank() }
                    ?: extractVersionParam(message)
                msg = context.getString(R.string.activity_msg_zip_exported, version)
            }

            ActivityEventType.BACKUP_EXPORTED -> {
                title = context.getString(R.string.activity_action_backup_exported)
                icon = Icons.Default.Backup
                iconColor = Color(0xFF64B5F6)
                val fileName = jsonObj?.optString("fileName")?.takeIf { it.isNotBlank() }
                    ?: extractFilenameParam(message)
                msg = context.getString(R.string.activity_msg_backup_exported, fileName)
            }

            ActivityEventType.ENCRYPTED_BACKUP_EXPORTED -> {
                title = context.getString(R.string.activity_action_encrypted_backup_exported)
                icon = Icons.Default.Lock
                iconColor = Color(0xFF64B5F6)
                val fileName = jsonObj?.optString("fileName")?.takeIf { it.isNotBlank() }
                    ?: extractFilenameParam(message)
                msg = context.getString(R.string.activity_msg_encrypted_backup_exported, fileName)
            }

            ActivityEventType.BACKUP_IMPORT_STARTED -> {
                title = context.getString(R.string.activity_action_backup_import_started)
                icon = Icons.Default.UploadFile
                iconColor = Color(0xFF64B5F6)
                msg = context.getString(R.string.activity_msg_backup_import_started)
            }

            ActivityEventType.BACKUP_STRUCTURAL_VALIDATION_PASSED -> {
                title = context.getString(R.string.activity_action_backup_struct_passed)
                icon = Icons.Default.FactCheck
                iconColor = Color(0xFF64B5F6)
                msg = context.getString(R.string.activity_msg_backup_struct_passed)
            }

            ActivityEventType.BACKUP_INTEGRITY_VALIDATION_PASSED -> {
                title = context.getString(R.string.activity_action_backup_integrity_passed)
                icon = Icons.Default.VerifiedUser
                iconColor = Color(0xFF64B5F6)
                msg = context.getString(R.string.activity_msg_backup_integrity_passed)
            }

            ActivityEventType.BACKUP_RESTORED -> {
                title = context.getString(R.string.activity_action_backup_restored)
                icon = Icons.Default.Restore
                iconColor = Color(0xFF81C784)
                val backupCreatedAt = jsonObj?.optLong("backupCreatedAt", 0L) ?: 0L
                msg = if (backupCreatedAt > 0L) {
                    val formatted = java.text.DateFormat.getDateTimeInstance(
                        java.text.DateFormat.MEDIUM,
                        java.text.DateFormat.SHORT,
                        appLocale
                    ).format(Date(backupCreatedAt))
                    context.getString(R.string.activity_msg_backup_restored_param, formatted)
                } else {
                    val dateStr = jsonObj?.optString("createdAtFormatted")?.takeIf { it.isNotBlank() }
                    if (!dateStr.isNullOrEmpty()) {
                        context.getString(R.string.activity_msg_backup_restored_param, dateStr)
                    } else {
                        context.getString(R.string.activity_msg_backup_restored)
                    }
                }
            }

            ActivityEventType.BACKUP_FAILED -> {
                title = context.getString(R.string.activity_action_backup_failed)
                icon = Icons.Default.Error
                iconColor = Color(0xFFE57373)
                val rawErr = jsonObj?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: jsonObj?.optString("reason")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val localizedReason = mapBackupErrorToReason(rawErr, context)
                msg = if (localizedReason.isNotBlank()) {
                    context.getString(R.string.activity_msg_backup_failed_param, localizedReason)
                } else {
                    context.getString(R.string.activity_msg_backup_failed)
                }
            }

            null -> {
                val parsed = parseLegacyPlaintext(actionType, message, jsonObj, context)
                title = parsed.title
                msg = parsed.message
                icon = parsed.icon
                iconColor = parsed.iconColor
            }
        }

        return LocalizedActivity(
            title = title,
            message = msg,
            formattedDate = formattedDate,
            icon = icon,
            iconColor = iconColor
        )
    }

    private fun parseLegacyPlaintext(
        actionType: String,
        message: String,
        jsonObj: JSONObject?,
        context: Context
    ): LocalizedActivity {
        val lowerAction = actionType.lowercase()
        return when {
            lowerAction.contains("project created") -> {
                val param = jsonObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_project_created_param, param)
                } else {
                    context.getString(R.string.activity_msg_project_created)
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_project_created),
                    message = msg,
                    formattedDate = "",
                    icon = Icons.Default.Add,
                    iconColor = Color(0xFF81C784)
                )
            }
            lowerAction.contains("project edited") -> {
                val param = jsonObj?.optString("name")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_project_edited_param, param)
                } else {
                    context.getString(R.string.activity_msg_project_edited)
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_project_edited),
                    message = msg,
                    formattedDate = "",
                    icon = Icons.Outlined.Edit,
                    iconColor = Color(0xFF64B5F6)
                )
            }
            lowerAction.contains("publish status") -> {
                val rawStatus = jsonObj?.optString("status")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val localizedStatus = when (rawStatus.lowercase()) {
                    "draft" -> context.getString(R.string.status_draft)
                    "in progress", "in_progress" -> context.getString(R.string.status_in_progress)
                    "completed" -> context.getString(R.string.status_completed)
                    "showcase ready", "showcase_ready" -> context.getString(R.string.status_showcase_ready)
                    else -> rawStatus
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_publish_status_changed),
                    message = context.getString(R.string.activity_msg_publish_status_changed, localizedStatus),
                    formattedDate = "",
                    icon = Icons.Default.EditNote,
                    iconColor = Color(0xFF64B5F6)
                )
            }
            lowerAction.contains("content generated") -> {
                val contentTypeStr = jsonObj?.optString("contentType") ?: ""
                var localizedType = ""
                for (type in GeneratedContentType.values()) {
                    if (contentTypeStr.equals(type.name, ignoreCase = true) || message.contains(type.name)) {
                        localizedType = context.getString(type.displayNameRes)
                        break
                    }
                }
                if (localizedType.isEmpty()) localizedType = context.getString(R.string.content_type_generic)
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_content_generated),
                    message = context.getString(R.string.activity_msg_gen_success, localizedType),
                    formattedDate = "",
                    icon = Icons.Default.AutoAwesome,
                    iconColor = Color(0xFFD1E4FF)
                )
            }
            lowerAction.contains("content saved") -> {
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_content_saved_param, param)
                } else {
                    context.getString(R.string.activity_msg_content_saved)
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_content_saved),
                    message = msg,
                    formattedDate = "",
                    icon = Icons.Default.Save,
                    iconColor = Color(0xFF64B5F6)
                )
            }
            lowerAction.contains("content marked final") || lowerAction.contains("finalized") -> {
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_content_final_param, param)
                } else {
                    context.getString(R.string.activity_msg_content_final)
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_content_marked_final),
                    message = msg,
                    formattedDate = "",
                    icon = Icons.Default.CheckCircle,
                    iconColor = Color(0xFF81C784)
                )
            }
            lowerAction.contains("content archived") -> {
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_content_archived_param, param)
                } else {
                    context.getString(R.string.activity_msg_content_archived)
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_content_archived),
                    message = msg,
                    formattedDate = "",
                    icon = Icons.Default.Archive,
                    iconColor = Color(0xFF64B5F6)
                )
            }
            lowerAction.contains("changelog generated") -> {
                val param = jsonObj?.optString("title")?.takeIf { it.isNotBlank() }
                    ?: extractQuotedParam(message)
                val msg = if (param.isNotEmpty()) {
                    context.getString(R.string.activity_msg_changelog_param, param)
                } else {
                    context.getString(R.string.activity_msg_changelog)
                }
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_changelog_generated),
                    message = msg,
                    formattedDate = "",
                    icon = Icons.Default.History,
                    iconColor = Color(0xFF64B5F6)
                )
            }
            lowerAction.contains("release pack built") -> {
                val version = jsonObj?.optString("version")?.takeIf { it.isNotBlank() }
                    ?: extractVersionParam(message)
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_release_pack_built),
                    message = context.getString(R.string.activity_msg_release_pack_built, version),
                    formattedDate = "",
                    icon = Icons.Default.Build,
                    iconColor = Color(0xFFFFB74D)
                )
            }
            lowerAction.contains("zip bundle exported") || lowerAction.contains("zip_exported") -> {
                val version = jsonObj?.optString("version")?.takeIf { it.isNotBlank() }
                    ?: extractVersionParam(message)
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_zip_exported),
                    message = context.getString(R.string.activity_msg_zip_exported, version),
                    formattedDate = "",
                    icon = Icons.Default.FolderZip,
                    iconColor = Color(0xFF64B5F6)
                )
            }
            else -> {
                LocalizedActivity(
                    title = context.getString(R.string.activity_action_generic),
                    message = context.getString(R.string.activity_msg_generic),
                    formattedDate = "",
                    icon = Icons.Default.Info,
                    iconColor = Color(0xFF64B5F6)
                )
            }
        }
    }

    fun mapBackupErrorToReason(rawErr: String?, context: Context): String {
        if (rawErr.isNullOrBlank()) return context.getString(R.string.backup_err_unknown_error)
        val upper = rawErr.trim().uppercase()
        val enumMatch = try {
            com.example.data.model.BackupValidationError.values().find { it.name.equals(upper, ignoreCase = true) }
        } catch (e: Exception) { null }
            ?: try {
                com.example.data.model.BackupActivityError.values().find { it.name.equals(upper, ignoreCase = true) }
            } catch (e: Exception) { null }

        val cleanErr = enumMatch?.let {
            if (it is com.example.data.model.BackupValidationError) it.name else (it as com.example.data.model.BackupActivityError).name
        } ?: upper

        return when (cleanErr) {
            "MISSING_ITERATION_COUNT", "ITERATION_OUT_OF_RANGE", "INVALID_SALT_ENCODING", "INVALID_IV_ENCODING" ->
                context.getString(R.string.backup_err_incomplete_encryption_metadata)
            "UNSUPPORTED_ENCRYPTION_PROFILE", "PROFILE_VERSION_MISMATCH", "UNSUPPORTED_ALGORITHM", "UNSUPPORTED_KDF", "UNSUPPORTED_BACKUP_VERSION" ->
                context.getString(R.string.backup_err_unsupported_profile)
            "INVALID_KEY_LENGTH", "INVALID_TAG_LENGTH", "INVALID_SALT_LENGTH", "INVALID_IV_LENGTH", "INVALID_CIPHERTEXT_ENCODING", "INVALID_CIPHERTEXT", "CIPHERTEXT" ->
                context.getString(R.string.backup_err_invalid_encryption_params)
            "CORRUPTED_JSON", "EMPTY_PAYLOAD", "CORRUPTED_PAYLOAD" ->
                context.getString(R.string.backup_err_corrupted_payload)
            "DUPLICATE_PROJECT_ID", "INVALID_REFERENCE" ->
                context.getString(R.string.backup_err_invalid_references)
            "INTEGRITY_CHECK_FAILED", "INTEGRITY" ->
                context.getString(R.string.backup_err_integrity_check_failed)
            "WRONG_PASSWORD", "PASSWORD" ->
                context.getString(R.string.backup_err_wrong_password)
            "FILE_READ_FAILED", "READ_FAILED" ->
                context.getString(R.string.backup_err_file_read_failed)
            "RESTORE_FAILED" ->
                context.getString(R.string.backup_err_restore_failed)
            else ->
                context.getString(R.string.backup_err_unknown_error)
        }
    }

    private fun extractQuotedParam(message: String): String {
        val firstQuote = message.indexOf('\'')
        val lastQuote = message.lastIndexOf('\'')
        return if (firstQuote != -1 && lastQuote > firstQuote) {
            message.substring(firstQuote + 1, lastQuote)
        } else {
            ""
        }
    }

    private fun extractVersionParam(message: String): String {
        val versionRegex = "v([0-9.]+)".toRegex()
        val match = versionRegex.find(message)
        return match?.groupValues?.get(1) ?: "1.0.0"
    }

    private fun extractFilenameParam(message: String): String {
        val colonIdx = message.indexOf(':')
        return if (colonIdx != -1 && colonIdx + 1 < message.length) {
            message.substring(colonIdx + 1).trim()
        } else {
            extractQuotedParam(message)
        }
    }
}
