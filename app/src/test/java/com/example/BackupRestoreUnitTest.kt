package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.*
import com.example.data.service.BackupService
import com.example.data.service.BackupValidator
import com.example.data.service.PrivacySanitizer
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRestoreUnitTest {

    @Test
    fun testPrivacySanitizer_redactsEmails() {
        val original = "My contact email is developer@example.com."
        val sanitized = PrivacySanitizer.sanitizeText(original)
        assertEquals("My contact email is [REDACTED_EMAIL].", sanitized)
    }

    @Test
    fun testPrivacySanitizer_redactsSensitivePaths() {
        val originalUnix = "Logs are written in /data/user/0/com.example/files/Logs.txt."
        val originalWindows = "File saved on C:\\Users\\Administrator\\Documents\\secrets.txt."
        
        assertTrue(PrivacySanitizer.sanitizeText(originalUnix).contains("[REDACTED_PATH]"))
        assertTrue(PrivacySanitizer.sanitizeText(originalWindows).contains("[REDACTED_PATH]"))
    }

    @Test
    fun testPrivacySanitizer_redactsSecretsAndKeys() {
        val originalKey = "api_key: \"AIzaSyB12345abcdef_xyz\""
        val originalPass = "password = \"mySecurePassWord123\""
        
        val sanitizedKey = PrivacySanitizer.sanitizeText(originalKey)
        val sanitizedPass = PrivacySanitizer.sanitizeText(originalPass)
        
        assertTrue(sanitizedKey.contains("[REDACTED_SECRET]"))
        assertTrue(sanitizedPass.contains("[REDACTED_SECRET]"))
    }

    @Test
    fun testBackupService_serializationAndValidation() {
        val projects = listOf(
            ProjectEntity(
                id = 1,
                name = "Backup Test App",
                description = "Testing backup serialisation developer@example.com",
                problemSolved = "Portability",
                features = "Backups",
                techStack = "Kotlin, Room",
                challenges = "None",
                fixes = "None",
                testNotes = "Tested on local JVM",
                version = "2.1.0",
                portfolioNotes = "Portfolio backup",
                status = "Production Ready",
                createdAt = 1000L,
                updatedAt = 2000L
            )
        )

        val contents = listOf(
            GeneratedContentEntity(
                id = 1,
                projectId = 1,
                contentType = "Readme",
                title = "README.md",
                content = "API_KEY=\"AIzaSyMySecretKey\"",
                createdAt = 1500L,
                status = "Saved"
            )
        )

        val logs = listOf(
            ActivityLogEntity(
                id = 1,
                projectId = 1,
                actionType = "Created",
                message = "Created new project",
                createdAt = 1000L
            )
        )

        // Test RAW Backup (No sanitization)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawBackupService = BackupService(context)
        val rawJson = rawBackupService.generateBackupJson(projects, contents, logs, excludeSensitive = false)
        
        assertTrue(rawJson.contains("developer@example.com"))
        assertTrue(rawJson.contains("AIzaSyMySecretKey"))

        // Validate RAW Json
        val validator = BackupValidator()
        val rawValidation = validator.validatePlainBackup(rawJson)
        assertTrue(
            if (rawValidation is BackupValidator.ValidationResult.Failure) "RAW validation failed: ${rawValidation.error}" else "Success",
            rawValidation is BackupValidator.ValidationResult.Success
        )
        val rawBackup = (rawValidation as BackupValidator.ValidationResult.Success).backup
        assertEquals(1, rawBackup.metadata.projectCount)
        assertEquals(1, rawBackup.metadata.generatedContentCount)
        assertEquals(1, rawBackup.metadata.activityLogCount)
        assertFalse(rawBackup.metadata.isPrivacySafe)

        // Test PRIVACY-SAFE Backup (Exclude sensitive data enabled)
        val sanitizedJson = rawBackupService.generateBackupJson(projects, contents, logs, excludeSensitive = true)
        
        assertFalse(sanitizedJson.contains("developer@example.com"))
        assertFalse(sanitizedJson.contains("AIzaSyMySecretKey"))
        assertTrue(sanitizedJson.contains("[REDACTED_EMAIL]"))
        assertTrue(sanitizedJson.contains("[REDACTED_SECRET]"))

        // Validate Sanitized Json
        val sanitizedValidation = validator.validatePlainBackup(sanitizedJson)
        assertTrue(
            if (sanitizedValidation is BackupValidator.ValidationResult.Failure) "Sanitized validation failed: ${sanitizedValidation.error}" else "Success",
            sanitizedValidation is BackupValidator.ValidationResult.Success
        )
        val sanitizedBackup = (sanitizedValidation as BackupValidator.ValidationResult.Success).backup
        assertTrue(sanitizedBackup.metadata.isPrivacySafe)
    }

    @Test
    fun testBackupValidator_detectsInvalidReferences() {
        val badJson = """
            {
              "metadata": {
                "appName": "ProjectForge AI",
                "appVersion": "2.1.0",
                "backupVersion": 1,
                "createdAt": 1700000000000,
                "projectCount": 0,
                "generatedContentCount": 1,
                "activityLogCount": 0,
                "isPrivacySafe": true
              },
              "projects": [],
              "generatedContents": [
                {
                  "id": 1,
                  "projectId": 999,
                  "contentType": "Readme",
                  "title": "README.md",
                  "content": "Empty content",
                  "createdAt": 1700000000000,
                  "status": "Saved"
                }
              ],
              "activityLogs": []
            }
        """.trimIndent()

        val validator = BackupValidator()
        val validation = validator.validatePlainBackup(badJson)
        
        assertTrue(validation is BackupValidator.ValidationResult.Failure)
        val errorEnum = (validation as BackupValidator.ValidationResult.Failure).error
        assertEquals(com.example.data.model.BackupValidationError.INVALID_REFERENCE, errorEnum)
    }

    @Test
    fun testBackupEncryptionService_encryptsAndDecryptsSuccessfully() {
        val payload = "Hello World! Secure Backup Payload 123."
        val password = "MyVerySecurePassword999!"
        val salt = com.example.data.service.BackupEncryptionService.generateSalt()
        val iv = com.example.data.service.BackupEncryptionService.generateIv()
        
        // Encrypt
        val ciphertext = com.example.data.service.BackupEncryptionService.encrypt(payload, password, salt, iv)
        assertNotNull(ciphertext)
        assertNotEquals(payload, ciphertext)
        
        // Decrypt
        val decrypted = com.example.data.service.BackupEncryptionService.decrypt(ciphertext, password, salt, iv)
        assertEquals(payload, decrypted)
    }

    @Test
    fun testBackupIntegrityService_generatesAndVerifiesManifest() {
        val payload = "{\"metadata\":{\"appName\":\"ProjectForge AI\",\"appVersion\":\"2.2.0\",\"backupVersion\":1,\"createdAt\":1700000000000,\"projectCount\":0,\"generatedContentCount\":0,\"activityLogCount\":0,\"isPrivacySafe\":true},\"projects\":[],\"generatedContents\":[],\"activityLogs\":[]}"
        
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val backup = moshi.adapter(WorkspaceBackup::class.java).fromJson(payload)!!
        
        // Generate manifest
        val manifest = com.example.data.service.BackupIntegrityService.createManifest(
            backupJson = payload,
            backup = backup,
            encrypted = false
        )
        
        assertNotNull(manifest)
        assertEquals(0, manifest.projectCount)
        assertEquals(0, manifest.generatedContentCount)
        assertEquals(0, manifest.activityLogCount)
        assertFalse(manifest.encrypted)
        
        // Verify manifest
        val result = com.example.data.service.BackupIntegrityService.verifyIntegrity(payload, backup, manifest)
        assertTrue(result is com.example.data.service.BackupIntegrityService.IntegrityResult.Success)
        
        // Tamper payload
        val tamperedPayload = payload.replace("ProjectForge AI", "Tampered Forge")
        val tamperedBackup = backup.copy(metadata = backup.metadata.copy(appName = "Tampered Forge"))
        val resultTamper = com.example.data.service.BackupIntegrityService.verifyIntegrity(tamperedPayload, tamperedBackup, manifest)
        assertTrue(resultTamper is com.example.data.service.BackupIntegrityService.IntegrityResult.Failure)
    }

    @Test
    fun testBackupService_encryptedBackupCycle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupService = BackupService(context)
        val validator = BackupValidator()
        
        val projects = listOf(
            ProjectEntity(
                id = 1,
                name = "Secure Backup App",
                description = "AES protected",
                problemSolved = "Portability",
                features = "Backups",
                techStack = "Kotlin",
                challenges = "None",
                fixes = "None",
                testNotes = "Tested on local JVM",
                version = "2.2.0",
                portfolioNotes = "Local-first",
                status = "Stable",
                createdAt = 1000L,
                updatedAt = 2000L
            )
        )
        
        val password = "SuperSecretPassword123"
        
        // Export encrypted
        val encryptedJson = backupService.generateEncryptedBackupJson(
            projects = projects,
            generatedContents = emptyList(),
            activityLogs = emptyList(),
            password = password,
            excludeSensitive = false
        )
        
        assertNotNull(encryptedJson)
        assertTrue(validator.isEncryptedBackup(encryptedJson))
        
        // Validate isEncrypted is recognized
        val wrapper = validator.parseEncryptedWrapper(encryptedJson)
        assertNotNull(wrapper)
        assertEquals("AES/GCM/NoPadding", wrapper!!.algorithm)
        assertEquals(250000, wrapper.iterationCount)
        
        // Decrypt and validate using backup service
        val decryptedBackup = backupService.decryptAndValidateBackup(wrapper, password)
        assertNotNull(decryptedBackup)
        assertEquals(1, decryptedBackup.metadata.projectCount)
        assertEquals("Secure Backup App", decryptedBackup.projects[0].name)
    }

    private fun getTestProjects() = listOf(
        ProjectEntity(
            id = 1,
            name = "Secure Backup App",
            description = "AES protected",
            problemSolved = "Portability",
            features = "Backups",
            techStack = "Kotlin",
            challenges = "None",
            fixes = "None",
            testNotes = "Tested on local JVM",
            version = "2.2.0",
            portfolioNotes = "Local-first",
            status = "Stable",
            createdAt = 1000L,
            updatedAt = 2000L
        )
    )

    @Test
    fun testBackupSecurity_iterationCountDefault() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupService = BackupService(context)
        val validator = BackupValidator()
        val projects = getTestProjects()
        val password = "MyVerySecurePassword999!"

        val encryptedJson = backupService.generateEncryptedBackupJson(projects, emptyList(), emptyList(), password, false)
        val wrapper = validator.parseEncryptedWrapper(encryptedJson)!!
        assertEquals(250000, wrapper.iterationCount)
    }

    @Test
    fun testBackupSecurity_passwordNotExposed() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupService = BackupService(context)
        val validator = BackupValidator()
        val projects = getTestProjects()
        val password = "MyVerySecurePassword999!"

        val encryptedJson1 = backupService.generateEncryptedBackupJson(projects, emptyList(), emptyList(), password, false)
        val wrapper1 = validator.parseEncryptedWrapper(encryptedJson1)!!
        
        // 2. Password is not written into backup metadata or plaintext
        assertFalse(encryptedJson1.contains(password))
        
        // 3. Salt and IV are random per export
        val encryptedJson2 = backupService.generateEncryptedBackupJson(projects, emptyList(), emptyList(), password, false)
        val wrapper2 = validator.parseEncryptedWrapper(encryptedJson2)!!
        assertNotEquals(wrapper1.salt, wrapper2.salt)
        assertNotEquals(wrapper1.iv, wrapper2.iv)
        
        // 4. Two backups of the same data with the same password produce different ciphertext
        assertNotEquals(wrapper1.ciphertext, wrapper2.ciphertext)
        
        // 5. Restore uses iteration count from backup metadata (backward compatibility)
        val plainPayload = backupService.generateBackupJson(projects, emptyList(), emptyList(), false)
        val oldSalt = com.example.data.service.BackupEncryptionService.generateSalt()
        val oldIv = com.example.data.service.BackupEncryptionService.generateIv()
        val oldCiphertext = com.example.data.service.BackupEncryptionService.encrypt(plainPayload, password, oldSalt, oldIv, 10000)
        
        val oldWrapper = EncryptedBackupWrapper(
            salt = android.util.Base64.encodeToString(oldSalt, android.util.Base64.NO_WRAP),
            iv = android.util.Base64.encodeToString(oldIv, android.util.Base64.NO_WRAP),
            ciphertext = oldCiphertext,
            iterationCount = 10000,
            algorithm = "AES/GCM/NoPadding",
            keyLength = 256,
            tagLength = 128,
            manifest = com.example.data.service.BackupIntegrityService.createManifest(plainPayload, moshiAdapter().fromJson(plainPayload)!!, true)
        )
        
        // Decrypt and validate using the old iteration count (10,000) from metadata, should succeed!
        val decryptedOldBackup = backupService.decryptAndValidateBackup(oldWrapper, password)
        assertNotNull(decryptedOldBackup)
        assertEquals(1, decryptedOldBackup.metadata.projectCount)
        assertEquals("Secure Backup App", decryptedOldBackup.projects[0].name)
        
        // 6. Wrong password fails safely
        try {
            backupService.decryptAndValidateBackup(wrapper1, "wrong_password_xyz")
            fail("Should have failed decryption with wrong password")
        } catch (e: Exception) {
            // expected
        }
        
        // 7. Tampered payload fails SHA-256 integrity validation
        val plainPayloadJson = backupService.generateBackupJson(projects, emptyList(), emptyList(), false)
        val tamperedDecryptedJson = plainPayloadJson.replace("Secure Backup App", "Tampered App")
        val integrityResult = validator.validateDecryptedBackup(tamperedDecryptedJson, wrapper1.manifest)
        assertTrue(
            if (integrityResult is BackupValidator.ValidationResult.Success) "Validation unexpectedly succeeded" else "Validation failed correctly: ${(integrityResult as BackupValidator.ValidationResult.Failure).error}",
            integrityResult is BackupValidator.ValidationResult.Failure
        )
        val errorEnum = (integrityResult as BackupValidator.ValidationResult.Failure).error
        assertEquals(com.example.data.model.BackupValidationError.INTEGRITY_CHECK_FAILED, errorEnum)
        
        // 8. Corrupted/Invalid iterationCount fails safely
        val missingIterationWrapper = wrapper1.copy(iterationCount = null)
        try {
            backupService.decryptAndValidateBackup(missingIterationWrapper, password)
            fail("Should have thrown exception due to missing iteration count")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.MISSING_ITERATION_COUNT, e.error)
        }

        // 9. Unsupported algorithm fails safely
        val badAlgorithmWrapper = wrapper1.copy(algorithm = "AES/CBC/PKCS5Padding", encryptionAlgorithm = "AES/CBC/PKCS5Padding")
        try {
            backupService.decryptAndValidateBackup(badAlgorithmWrapper, password)
            fail("Should have failed due to unsupported algorithm")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.UNSUPPORTED_ALGORITHM, e.error)
        }

        // 10. Unsupported key derivation algorithm fails safely
        val badKdfWrapper = wrapper1.copy(keyDerivationAlgorithm = "PBKDF2WithHmacSHA1")
        try {
            backupService.decryptAndValidateBackup(badKdfWrapper, password)
            fail("Should have failed due to unsupported KDF")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.UNSUPPORTED_KDF, e.error)
        }

        // 11. Wrong key length fails safely
        val badKeyLenWrapper = wrapper1.copy(keyLength = 128, keyLengthBits = 128)
        try {
            backupService.decryptAndValidateBackup(badKeyLenWrapper, password)
            fail("Should have failed due to unsupported key length")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.INVALID_KEY_LENGTH, e.error)
        }

        // 12. Invalid salt size fails safely
        val badSaltWrapper = wrapper1.copy(salt = android.util.Base64.encodeToString(ByteArray(8), android.util.Base64.NO_WRAP))
        try {
            backupService.decryptAndValidateBackup(badSaltWrapper, password)
            fail("Should have failed due to invalid salt size")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.INVALID_SALT_LENGTH, e.error)
        }

        // 13. Invalid IV size fails safely
        val badIvWrapper = wrapper1.copy(iv = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP))
        try {
            backupService.decryptAndValidateBackup(badIvWrapper, password)
            fail("Should have failed due to invalid IV size")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.INVALID_IV_LENGTH, e.error)
        }
    }

    @Test
    fun testBackupSecurityHardening_additionalEnforcements() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupService = BackupService(context)
        val validator = BackupValidator()
        
        val projects = listOf(
            ProjectEntity(
                id = 1,
                name = "Policy Enforcement App",
                description = "Strict cryptographic parameters",
                problemSolved = "Portability",
                features = "Backups",
                techStack = "Kotlin",
                challenges = "None",
                fixes = "None",
                testNotes = "Tested on local JVM",
                version = "2.2.0",
                portfolioNotes = "Local-first",
                status = "Stable",
                createdAt = 1000L,
                updatedAt = 2000L
            )
        )
        val password = "StrongBackupPassword123!"
        val encryptedJson = backupService.generateEncryptedBackupJson(projects, emptyList(), emptyList(), password, false)
        val wrapper = validator.parseEncryptedWrapper(encryptedJson)!!

        // 1. Invalid GCM tag length (96 bits instead of 128)
        val badTagWrapper = wrapper.copy(tagLength = 96, gcmTagLengthBits = 96)
        try {
            backupService.decryptAndValidateBackup(badTagWrapper, password)
            fail("Should have failed due to invalid GCM tag length")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("GCM tag length must be exactly 128 bits"))
        }

        // 2. Iterations below minimum limit (< 10,000)
        val lowIterWrapper = wrapper.copy(iterationCount = 9999)
        try {
            backupService.decryptAndValidateBackup(lowIterWrapper, password)
            fail("Should have failed because iterations are below minimum limit")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("PBKDF2 iteration count must be between"))
        }

        // 3. Iterations above maximum limit (> 500,000)
        val highIterWrapper = wrapper.copy(iterationCount = 500001)
        try {
            backupService.decryptAndValidateBackup(highIterWrapper, password)
            fail("Should have failed because iterations are above maximum limit")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("PBKDF2 iteration count must be between"))
        }

        // 4. Invalid base64 characters in salt
        val badSaltWrapper = wrapper.copy(salt = "!!!invalid_base64!!!")
        try {
            backupService.decryptAndValidateBackup(badSaltWrapper, password)
            fail("Should have failed due to invalid salt encoding")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Invalid salt encoding"))
        }

        // 5. Invalid base64 characters in IV
        val badIvWrapper = wrapper.copy(iv = "!!!invalid_base64!!!")
        try {
            backupService.decryptAndValidateBackup(badIvWrapper, password)
            fail("Should have failed due to invalid IV encoding")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Invalid IV encoding"))
        }

        // 6. Invalid base64 characters in ciphertext
        val badCipherWrapper = wrapper.copy(ciphertext = "!!!invalid_base64!!!")
        try {
            backupService.decryptAndValidateBackup(badCipherWrapper, password)
            fail("Should have failed due to invalid ciphertext encoding")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("Invalid ciphertext encoding"))
        }
    }

    @Test
    fun testGeminiDisclosureConsent_flow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("projectforge_settings", Context.MODE_PRIVATE)
        val settingsRepo = com.example.data.repository.SettingsRepository(prefs)

        // Reset consent state to ensure clean test environment
        settingsRepo.setGeminiDisclosureAccepted(false)
        assertFalse(settingsRepo.isGeminiDisclosureAccepted())

        // 1. Consent Accepted
        settingsRepo.setGeminiDisclosureAccepted(true)
        assertTrue(settingsRepo.isGeminiDisclosureAccepted())

        // 2. Consent Reset
        settingsRepo.setGeminiDisclosureAccepted(false)
        assertFalse(settingsRepo.isGeminiDisclosureAccepted())

        // 3. Verify GeminiAiContentGenerator respects consent when forceOffline is false but consent is declined
        var consentChecked = false
        val mockConsentProvider = {
            consentChecked = true
            false
        }
        val generator = com.example.data.service.GeminiAiContentGenerator(
            isConsentAccepted = mockConsentProvider
        )

        val project = ProjectEntity(
            id = 1,
            name = "Consent Test",
            description = "Test Description",
            problemSolved = "Consent Check",
            features = "Verification",
            techStack = "Kotlin",
            challenges = "None",
            fixes = "None",
            testNotes = "None",
            version = "1.0.0",
            portfolioNotes = "None",
            status = "Draft",
            createdAt = 1000L,
            updatedAt = 2000L
        )

        val options = com.example.data.service.GenerationOptions()
        
        // Let's run a coroutine block using runCatching or runBlocking
        kotlinx.coroutines.runBlocking {
            val result = generator.generateContent(
                project = project,
                contentType = com.example.data.service.GeneratedContentType.GITHUB_README,
                options = options
            )
            // It should fall back to mock generator because consent is false
            assertTrue(consentChecked)
            assertTrue(result is com.example.data.service.GenerationResult.OfflineFallback)
            val content = (result as com.example.data.service.GenerationResult.OfflineFallback).content
            assertTrue(content.contains("Consent Test") || content.contains("Mock"))
        }

        // 4. Verify GeminiAiContentGenerator bypasses consent checking and remote calls completely when forceOffline is true
        consentChecked = false
        val mockConsentProviderOffline = {
            consentChecked = true
            true
        }
        val generatorOffline = com.example.data.service.GeminiAiContentGenerator(
            isConsentAccepted = mockConsentProviderOffline
        )
        kotlinx.coroutines.runBlocking {
            val result = generatorOffline.generateContent(
                project = project,
                contentType = com.example.data.service.GeneratedContentType.GITHUB_README,
                options = options.copy(generationMode = com.example.data.service.GenerationMode.OFFLINE)
            )
            // It should fall back to mock generator immediately without checking consent or hitting network
            assertFalse(consentChecked)
            assertTrue(result is com.example.data.service.GenerationResult.Success)
            val content = (result as com.example.data.service.GenerationResult.Success).content
            assertTrue(content.contains("Consent Test") || content.contains("Mock"))
        }
    }
    
    private fun moshiAdapter() = com.squareup.moshi.Moshi.Builder()
        .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
        .build()
        .adapter(WorkspaceBackup::class.java)

    @Test
    fun testBackupPolicy_rejectsUnknownProfile() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v999",
            iterationCount = 250000,
            keyLength = 256,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper)
            fail("Should have rejected unknown profile")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.UNSUPPORTED_ENCRYPTION_PROFILE, e.error)
        }
    }

    @Test
    fun testBackupPolicy_rejectsV2ProfileWith10kIterations() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v2",
            iterationCount = 10000,
            keyLength = 256,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper)
            fail("Should have rejected v2 profile with 10,000 iterations")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.PROFILE_VERSION_MISMATCH, e.error)
        }
    }

    @Test
    fun testBackupPolicy_rejectsLegacyProfileWithCurrentIterations() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v1",
            iterationCount = 250000,
            keyLength = 256,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper)
            fail("Should have rejected legacy profile with 250,000 iterations")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.PROFILE_VERSION_MISMATCH, e.error)
        }
    }

    @Test
    fun testBackupPolicy_acceptsValidLegacyProfiles() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper10k = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v1",
            iterationCount = 10000,
            keyLength = 256,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper10k)
        } catch (e: com.example.data.model.BackupValidationException) {
            fail("wrapper10k failed with error: ${e.error}, message: ${e.message}")
        }

        val wrapper150k = wrapper10k.copy(iterationCount = 150000)
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper150k)
        } catch (e: com.example.data.model.BackupValidationException) {
            fail("wrapper150k failed with error: ${e.error}, message: ${e.message}")
        }
    }

    @Test
    fun testBackupPolicy_rejectsUnsupportedAlgorithm() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v2",
            iterationCount = 250000,
            keyLength = 256,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            algorithm = "DES",
            encryptionAlgorithm = "DES",
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper)
            fail("Should have rejected unsupported algorithm")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.UNSUPPORTED_ALGORITHM, e.error)
        }
    }

    @Test
    fun testBackupPolicy_rejectsUnsupportedKdf() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v2",
            iterationCount = 250000,
            keyLength = 256,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            keyDerivationAlgorithm = "BCrypt",
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper)
            fail("Should have rejected unsupported KDF")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.UNSUPPORTED_KDF, e.error)
        }
    }

    @Test
    fun testBackupPolicy_rejectsInvalidKeyLength() {
        val testManifest = com.example.data.model.BackupIntegrityManifest(
            payloadSha256 = "dummy_sha",
            projectCount = 1,
            generatedContentCount = 0,
            activityLogCount = 0,
            backupVersion = 1,
            appVersion = "1.0",
            createdAt = 1000L,
            encrypted = true
        )
        val testSalt = android.util.Base64.encodeToString(ByteArray(16), android.util.Base64.NO_WRAP)
        val testIv = android.util.Base64.encodeToString(ByteArray(12), android.util.Base64.NO_WRAP)
        val testCiphertext = android.util.Base64.encodeToString(ByteArray(32), android.util.Base64.NO_WRAP)

        val wrapper = com.example.data.model.EncryptedBackupWrapper(
            profileVersion = "v2",
            iterationCount = 250000,
            keyLength = 128,
            tagLength = 128,
            salt = testSalt,
            iv = testIv,
            ciphertext = testCiphertext,
            manifest = testManifest
        )
        try {
            com.example.data.service.EncryptedBackupPolicy.validate(wrapper)
            fail("Should have rejected invalid key length")
        } catch (e: com.example.data.model.BackupValidationException) {
            assertEquals(com.example.data.model.BackupValidationError.INVALID_KEY_LENGTH, e.error)
        }
    }
}
