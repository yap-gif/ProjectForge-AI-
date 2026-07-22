package com.example.ui.viewmodel

import com.example.data.model.BackupIntegrityManifest
import com.example.data.model.WorkspaceBackup

data class BackupRestorePreviewState(
    val backup: WorkspaceBackup,
    val manifest: BackupIntegrityManifest,
    val isEncrypted: Boolean,
    val integrityStatus: String,
    val warnings: List<String> = emptyList()
)
