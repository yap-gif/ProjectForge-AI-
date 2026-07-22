package com.example.data.service

import android.util.Base64
import com.example.data.model.BackupIntegrityManifest
import com.example.data.model.EncryptedBackupWrapper
import com.example.data.model.WorkspaceBackup
import com.example.data.model.BackupValidationError
import com.example.data.model.BackupValidationException
import com.example.data.model.BackupFileClassification
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class BackupValidator {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    /**
     * Classifies a backup file payload into Encrypted, Plain, or Invalid state.
     */
    fun classifyBackupFile(jsonString: String): BackupFileClassification {
        // 1. Try fully parsing and validating EncryptedBackupWrapper
        try {
            val adapter = moshi.adapter(EncryptedBackupWrapper::class.java)
            val wrapper = adapter.fromJson(jsonString)
            if (wrapper != null && (wrapper.salt.isNotBlank() || wrapper.ciphertext.isNotBlank() || wrapper.iv.isNotBlank())) {
                EncryptedBackupPolicy.validate(wrapper)
                return BackupFileClassification.Encrypted(wrapper)
            }
        } catch (e: BackupValidationException) {
            return BackupFileClassification.Invalid(e.error)
        } catch (e: Exception) {
            // Fall through to plain check
        }

        // 2. Otherwise try fully parsing and structurally validating WorkspaceBackup
        try {
            val adapter = moshi.adapter(WorkspaceBackup::class.java)
            val backup = adapter.fromJson(jsonString)
            if (backup != null && backup.metadata != null) {
                val structuralError = checkStructuralValidityEnum(backup)
                if (structuralError != null) {
                    return BackupFileClassification.Invalid(structuralError)
                }
                return BackupFileClassification.Plain(backup)
            }
        } catch (e: Exception) {
            // Fall through
        }

        return BackupFileClassification.Invalid(BackupValidationError.CORRUPTED_JSON)
    }

    /**
     * Checks if a JSON string matches the EncryptedBackupWrapper format.
     */
    fun isEncryptedBackup(jsonString: String): Boolean {
        return classifyBackupFile(jsonString) is BackupFileClassification.Encrypted
    }

    /**
     * Parses the EncryptedBackupWrapper from a JSON string with rigorous validation.
     */
    fun parseEncryptedWrapper(jsonString: String): EncryptedBackupWrapper {
        val adapter = moshi.adapter(EncryptedBackupWrapper::class.java)
        val wrapper = try {
            adapter.fromJson(jsonString)
        } catch (e: Exception) {
            throw BackupValidationException(
                BackupValidationError.CORRUPTED_JSON,
                "Invalid JSON format or corrupted file: ${e.localizedMessage}"
            )
        } ?: throw BackupValidationException(
            BackupValidationError.EMPTY_PAYLOAD,
            "Backup file wrapper is empty."
        )
        EncryptedBackupPolicy.validate(wrapper)
        return wrapper
    }

    /**
     * Validates a plain (unencrypted) WorkspaceBackup JSON.
     * Computes a manifest on the fly for the dry-run preview.
     */
    fun validatePlainBackup(jsonString: String): ValidationResult {
        return try {
            val adapter = moshi.adapter(WorkspaceBackup::class.java)
            val backup = adapter.fromJson(jsonString) ?: return ValidationResult.Failure(BackupValidationError.EMPTY_PAYLOAD)

            val structuralError = checkStructuralValidityEnum(backup)
            if (structuralError != null) {
                return ValidationResult.Failure(structuralError)
            }

            // Create manifest on-the-fly
            val manifest = BackupIntegrityService.createManifest(jsonString, backup, encrypted = false)

            ValidationResult.Success(
                backup = backup,
                isEncrypted = false,
                manifest = manifest
            )
        } catch (e: Exception) {
            ValidationResult.Failure(BackupValidationError.CORRUPTED_JSON)
        }
    }

    /**
     * Validates a decrypted JSON string against its integrity manifest.
     */
    fun validateDecryptedBackup(decryptedJson: String, manifest: BackupIntegrityManifest): ValidationResult {
        return try {
            val adapter = moshi.adapter(WorkspaceBackup::class.java)
            val backup = adapter.fromJson(decryptedJson) ?: return ValidationResult.Failure(BackupValidationError.EMPTY_PAYLOAD)

            val structuralError = checkStructuralValidityEnum(backup)
            if (structuralError != null) {
                return ValidationResult.Failure(structuralError)
            }

            // 2. Integrity Verification
            val integrityResult = BackupIntegrityService.verifyIntegrity(decryptedJson, backup, manifest)
            if (integrityResult is BackupIntegrityService.IntegrityResult.Failure) {
                return ValidationResult.Failure(BackupValidationError.INTEGRITY_CHECK_FAILED)
            }

            ValidationResult.Success(
                backup = backup,
                isEncrypted = true,
                manifest = manifest
            )
        } catch (e: Exception) {
            ValidationResult.Failure(BackupValidationError.CORRUPTED_JSON)
        }
    }

    fun checkStructuralValidityEnum(backup: WorkspaceBackup): BackupValidationError? {
        val metadata = backup.metadata ?: return BackupValidationError.CORRUPTED_JSON
        if (metadata.appName.isBlank()) {
            return BackupValidationError.CORRUPTED_JSON
        }
        if (metadata.backupVersion != 1) {
            return BackupValidationError.UNSUPPORTED_BACKUP_VERSION
        }

        val projects = backup.projects ?: return BackupValidationError.CORRUPTED_JSON
        val projectIds = projects.map { it.id }
        if (projectIds.toSet().size != projects.size) {
            return BackupValidationError.DUPLICATE_PROJECT_ID
        }
        if (projects.any { it.id <= 0 }) {
            return BackupValidationError.CORRUPTED_JSON
        }

        val validProjectStatuses = setOf("Draft", "In Progress", "Completed", "Showcase Ready", "Production Ready", "Stable")
        val validProjectPublishStatuses = setOf("Draft", "Docs Ready", "Release Pack Ready", "Published", "Showcase Ready")

        for (proj in projects) {
            if (proj.name.isBlank()) {
                return BackupValidationError.CORRUPTED_JSON
            }
            if (!validProjectStatuses.contains(proj.status)) {
                return BackupValidationError.CORRUPTED_JSON
            }
            if (!validProjectPublishStatuses.contains(proj.publishStatus)) {
                return BackupValidationError.CORRUPTED_JSON
            }
        }

        val generatedContents = backup.generatedContents ?: return BackupValidationError.CORRUPTED_JSON
        val contentIds = generatedContents.map { it.id }
        if (contentIds.toSet().size != generatedContents.size) {
            return BackupValidationError.CORRUPTED_JSON
        }
        if (generatedContents.any { it.id <= 0 }) {
            return BackupValidationError.CORRUPTED_JSON
        }

        val validDocStatuses = setOf("Draft", "Review", "Published", "Showcase", "Saved", "Final", "Archived")

        for (content in generatedContents) {
            if (!projectIds.contains(content.projectId)) {
                return BackupValidationError.INVALID_REFERENCE
            }
            if (content.title.isBlank() || content.contentType.isBlank()) {
                return BackupValidationError.CORRUPTED_JSON
            }
            if (!validDocStatuses.contains(content.status)) {
                return BackupValidationError.CORRUPTED_JSON
            }
        }

        val activityLogs = backup.activityLogs ?: return BackupValidationError.CORRUPTED_JSON
        val logIds = activityLogs.map { it.id }
        if (logIds.toSet().size != activityLogs.size) {
            return BackupValidationError.CORRUPTED_JSON
        }
        if (activityLogs.any { it.id <= 0 }) {
            return BackupValidationError.CORRUPTED_JSON
        }

        for (log in activityLogs) {
            if (!projectIds.contains(log.projectId)) {
                return BackupValidationError.INVALID_REFERENCE
            }
        }

        if (projects.size != metadata.projectCount) {
            return BackupValidationError.INTEGRITY_CHECK_FAILED
        }
        if (generatedContents.size != metadata.generatedContentCount) {
            return BackupValidationError.INTEGRITY_CHECK_FAILED
        }
        if (activityLogs.size != metadata.activityLogCount) {
            return BackupValidationError.INTEGRITY_CHECK_FAILED
        }

        return null
    }

    private fun checkStructuralValidity(backup: WorkspaceBackup): String? {
        val err = checkStructuralValidityEnum(backup) ?: return null
        return "Validation Error: ${err.name}"
    }

    sealed class ValidationResult {
        data class Success(
            val backup: WorkspaceBackup,
            val isEncrypted: Boolean,
            val manifest: BackupIntegrityManifest,
            val warningMessage: String? = null
        ) : ValidationResult()

        data class Failure(val error: BackupValidationError) : ValidationResult()
    }
}
