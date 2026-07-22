package com.example.data.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupService(private val context: Context) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val settingsRepository = com.example.data.repository.SettingsRepository(
        context.getSharedPreferences("projectforge_prefs", Context.MODE_PRIVATE)
    )

    /**
     * Converts current workspace entities into a sanitized JSON string.
     */
    fun generateBackupJson(
        projects: List<ProjectEntity>,
        generatedContents: List<GeneratedContentEntity>,
        activityLogs: List<ActivityLogEntity>,
        excludeSensitive: Boolean
    ): String {
        val mappedProjects = projects.map { proj ->
            ProjectBackupItem(
                id = proj.id,
                name = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.name) else proj.name,
                description = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.description) else proj.description,
                problemSolved = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.problemSolved) else proj.problemSolved,
                features = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.features) else proj.features,
                techStack = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.techStack) else proj.techStack,
                challenges = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.challenges) else proj.challenges,
                fixes = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.fixes) else proj.fixes,
                testNotes = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.testNotes) else proj.testNotes,
                version = proj.version,
                portfolioNotes = if (excludeSensitive) PrivacySanitizer.sanitizeText(proj.portfolioNotes) else proj.portfolioNotes,
                status = proj.status,
                publishStatus = proj.publishStatus,
                checklistItems = proj.checklistItems,
                createdAt = proj.createdAt,
                updatedAt = proj.updatedAt
            )
        }

        val mappedContents = generatedContents.map { content ->
            GeneratedContentBackupItem(
                id = content.id,
                projectId = content.projectId,
                contentType = content.contentType,
                title = if (excludeSensitive) PrivacySanitizer.sanitizeText(content.title) else content.title,
                content = if (excludeSensitive) PrivacySanitizer.sanitizeText(content.content) else content.content,
                createdAt = content.createdAt,
                status = content.status
            )
        }

        val mappedLogs = activityLogs.map { log ->
            ActivityLogBackupItem(
                id = log.id,
                projectId = log.projectId,
                actionType = log.actionType,
                message = if (excludeSensitive) PrivacySanitizer.sanitizeText(log.message) else log.message,
                createdAt = log.createdAt
            )
        }

        val metadata = BackupMetadata(
            appName = "ProjectForge AI",
            appVersion = com.example.BuildConfig.VERSION_NAME,
            backupVersion = 1,
            createdAt = System.currentTimeMillis(),
            projectCount = mappedProjects.size,
            generatedContentCount = mappedContents.size,
            activityLogCount = mappedLogs.size,
            isPrivacySafe = excludeSensitive
        )

        val backupSettings = BackupSettings(
            appLanguage = settingsRepository.getAppLanguage(),
            generatedContentLanguage = settingsRepository.getGeneratedContentLanguage(),
            showcaseMode = settingsRepository.isShowcaseModeEnabled(),
            demoWalkthrough = settingsRepository.isDemoWalkthroughEnabled()
        )

        val backup = WorkspaceBackup(
            metadata = metadata,
            projects = mappedProjects,
            generatedContents = mappedContents,
            activityLogs = mappedLogs,
            settings = backupSettings
        )

        val adapter = moshi.adapter(WorkspaceBackup::class.java)
        return adapter.toJson(backup)
    }

    /**
     * Converts current workspace entities into an encrypted backup JSON string containing metadata and ciphertext.
     */
    fun generateEncryptedBackupJson(
        projects: List<ProjectEntity>,
        generatedContents: List<GeneratedContentEntity>,
        activityLogs: List<ActivityLogEntity>,
        password: CharSequence,
        excludeSensitive: Boolean
    ): String {
        // 1. Generate plain JSON
        val plainJson = generateBackupJson(projects, generatedContents, activityLogs, excludeSensitive)

        // 2. Generate Salt and IV
        val saltBytes = BackupEncryptionService.generateSalt()
        val ivBytes = BackupEncryptionService.generateIv()

        // 3. Encrypt
        val ciphertext = BackupEncryptionService.encrypt(plainJson, password.toString(), saltBytes, ivBytes)

        // 4. Create Integrity Manifest
        val backup = moshi.adapter(WorkspaceBackup::class.java).fromJson(plainJson)!!
        val manifest = BackupIntegrityService.createManifest(plainJson, backup, encrypted = true)

        // 5. Wrap in EncryptedBackupWrapper
        val wrapper = EncryptedBackupWrapper(
            salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP),
            iv = Base64.encodeToString(ivBytes, Base64.NO_WRAP),
            ciphertext = ciphertext,
            iterationCount = BackupEncryptionService.ITERATION_COUNT,
            algorithm = "AES/GCM/NoPadding",
            keyLength = 256,
            tagLength = 128,
            encryptionAlgorithm = "AES/GCM/NoPadding",
            keyDerivationAlgorithm = "PBKDF2WithHmacSHA256",
            keyLengthBits = 256,
            gcmTagLengthBits = 128,
            manifest = manifest,
            profileVersion = "v2"
        )

        val adapter = moshi.adapter(EncryptedBackupWrapper::class.java)
        return adapter.toJson(wrapper)
    }

    /**
     * Decrypts an EncryptedBackupWrapper using the specified password.
     */
    private fun decryptBackup(wrapper: EncryptedBackupWrapper, password: CharSequence): String {
        val salt = wrapper.salt
        val iv = wrapper.iv
        val ciphertext = wrapper.ciphertext
        val iterations = wrapper.iterationCount
        
        if (salt.isNullOrBlank() || iv.isNullOrBlank() || ciphertext.isNullOrBlank() || iterations == null) {
            throw com.example.data.model.BackupValidationException(
                com.example.data.model.BackupValidationError.CORRUPTED_JSON,
                "Missing essential cryptographic metadata."
            )
        }
        val saltBytes = try {
            Base64.decode(salt, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw com.example.data.model.BackupValidationException(
                com.example.data.model.BackupValidationError.INVALID_SALT_ENCODING,
                "Invalid salt encoding."
            )
        }
        val ivBytes = try {
            Base64.decode(iv, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw com.example.data.model.BackupValidationException(
                com.example.data.model.BackupValidationError.INVALID_IV_ENCODING,
                "Invalid IV encoding."
            )
        }
        return try {
            BackupEncryptionService.decrypt(ciphertext, password.toString(), saltBytes, ivBytes, iterations)
        } catch (e: Exception) {
            throw com.example.data.model.BackupValidationException(
                com.example.data.model.BackupValidationError.WRONG_PASSWORD,
                "Incorrect password or decryption failed."
            )
        }
    }

    /**
     * Strict Encrypted Metadata Validation, Decryption and Integrity check combined in one service method.
     */
    fun decryptAndValidateBackup(wrapper: EncryptedBackupWrapper, password: CharSequence): WorkspaceBackup {
        val validator = BackupValidator()

        // 1. Validate wrapper constraints via policy
        EncryptedBackupPolicy.validate(wrapper)

        // 2. Perform decryption
        val decryptedJson = decryptBackup(wrapper, password)

        // 3. Validate decrypted payload (integrity & structure & version check)
        val validationResult = validator.validateDecryptedBackup(decryptedJson, wrapper.manifest)
        if (validationResult is BackupValidator.ValidationResult.Failure) {
            throw com.example.data.model.BackupValidationException(
                validationResult.error,
                "Security or integrity violation: ${validationResult.error}"
            )
        }

        return (validationResult as BackupValidator.ValidationResult.Success).backup
    }

    /**
     * Saves JSON backup string to app-specific external files directory.
     */
    fun saveBackupFile(jsonString: String): File? {
        return try {
            val exportDir = context.getExternalFilesDir("Backups")
            if (exportDir != null && !exportDir.exists()) {
                exportDir.mkdirs()
            }
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
            val filename = "ProjectForgeAI_Backup_$timestamp.json"
            val file = File(exportDir, filename)
            file.writeText(jsonString)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Saves encrypted backup string to app-specific external files directory.
     */
    fun saveEncryptedBackupFile(jsonString: String): File? {
        return try {
            val exportDir = context.getExternalFilesDir("Backups")
            if (exportDir != null && !exportDir.exists()) {
                exportDir.mkdirs()
            }
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
            val filename = "ProjectForgeAI_Backup_$timestamp.pfbackup"
            val file = File(exportDir, filename)
            file.writeText(jsonString)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Shares backup file via native share sheet.
     */
    fun shareBackupFile(file: File) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Export Workspace Backup").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Reads a backup string from a given content URI.
     */
    fun readBackupFromUri(uri: Uri): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader().use { it.readText() }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
