package com.example.data.model

sealed interface BackupFileClassification {
    data class Encrypted(val wrapper: EncryptedBackupWrapper) : BackupFileClassification
    data class Plain(val backup: WorkspaceBackup) : BackupFileClassification
    data class Invalid(val error: BackupValidationError) : BackupFileClassification
}
