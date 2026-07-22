package com.example.data.service

import com.example.data.model.BackupIntegrityManifest
import com.example.data.model.WorkspaceBackup

object BackupIntegrityService {

    /**
     * Generates an integrity manifest for a WorkspaceBackup.
     * The payloadSha256 is computed from the serialized JSON string of the backup.
     */
    fun createManifest(
        backupJson: String,
        backup: WorkspaceBackup,
        encrypted: Boolean
    ): BackupIntegrityManifest {
        val hash = BackupEncryptionService.calculateSha256(backupJson)
        return BackupIntegrityManifest(
            payloadSha256 = hash,
            projectCount = backup.projects.size,
            generatedContentCount = backup.generatedContents.size,
            activityLogCount = backup.activityLogs.size,
            backupVersion = backup.metadata.backupVersion,
            appVersion = backup.metadata.appVersion,
            createdAt = backup.metadata.createdAt,
            encrypted = encrypted
        )
    }

    /**
     * Verifies that the manifest fields match the decrypted payload and computes SHA-256 hash.
     */
    fun verifyIntegrity(
        backupJson: String,
        backup: WorkspaceBackup,
        manifest: BackupIntegrityManifest
    ): IntegrityResult {
        // 1. Verify SHA-256 payload hash
        val calculatedHash = BackupEncryptionService.calculateSha256(backupJson)
        if (calculatedHash != manifest.payloadSha256) {
            return IntegrityResult.Failure("SHA-256 checksum mismatch. Decrypted payload is corrupted or has been tampered with.")
        }

        // 2. Verify metadata exists and values are positive
        if (manifest.backupVersion < 1) {
            return IntegrityResult.Failure("Invalid backup version: ${manifest.backupVersion}")
        }

        // 3. Verify counts match the payload
        if (backup.projects.size != manifest.projectCount) {
            return IntegrityResult.Failure("Project count mismatch: manifest expects ${manifest.projectCount}, but payload has ${backup.projects.size}.")
        }
        if (backup.generatedContents.size != manifest.generatedContentCount) {
            return IntegrityResult.Failure("Generated content count mismatch: manifest expects ${manifest.generatedContentCount}, but payload has ${backup.generatedContents.size}.")
        }
        if (backup.activityLogs.size != manifest.activityLogCount) {
            return IntegrityResult.Failure("Activity log count mismatch: manifest expects ${manifest.activityLogCount}, but payload has ${backup.activityLogs.size}.")
        }

        // 4. Verify project references are valid (Cascade references)
        val projectIds = backup.projects.map { it.id }.toSet()
        for (content in backup.generatedContents) {
            if (!projectIds.contains(content.projectId)) {
                return IntegrityResult.Failure("Data Integrity Error: Generated content '${content.title}' references project ID ${content.projectId}, which does not exist in the backup.")
            }
        }
        for (log in backup.activityLogs) {
            if (!projectIds.contains(log.projectId)) {
                return IntegrityResult.Failure("Data Integrity Error: Activity log '${log.actionType}' references project ID ${log.projectId}, which does not exist in the backup.")
            }
        }

        return IntegrityResult.Success
    }

    sealed class IntegrityResult {
        object Success : IntegrityResult()
        data class Failure(val reason: String) : IntegrityResult()
    }
}
