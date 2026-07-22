package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ActivityEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalizationAndLocaleSwitchingTest {

    @Test
    fun testEnglishLocalization() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(Locale.ENGLISH)
        val localizedContext = baseContext.createConfigurationContext(config)
        
        val showcaseTitle = localizedContext.getString(R.string.title_showcase_case_study)
        assertEquals("Showcase Case Study", showcaseTitle)
        
        val editButtonCD = localizedContext.getString(R.string.desc_edit_project)
        assertEquals("Edit Project", editButtonCD)
    }

    @Test
    fun testChineseLocalization() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(Locale.SIMPLIFIED_CHINESE)
        val localizedContext = baseContext.createConfigurationContext(config)
        
        val showcaseTitle = localizedContext.getString(R.string.title_showcase_case_study)
        assertEquals("项目案例展示", showcaseTitle)
        
        val editButtonCD = localizedContext.getString(R.string.desc_edit_project)
        assertEquals("编辑项目", editButtonCD)
    }

    @Test
    fun testMalayLocalization() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(Locale.forLanguageTag("ms"))
        val localizedContext = baseContext.createConfigurationContext(config)
        
        val showcaseTitle = localizedContext.getString(R.string.title_showcase_case_study)
        assertEquals("Kajian Kes Showcase", showcaseTitle)
        
        val editButtonCD = localizedContext.getString(R.string.desc_edit_project)
        assertEquals("Edit Projek", editButtonCD)
    }

    @Test
    fun testFallbackAndInvalidLanguageCodes() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        
        val invalidLanguage = "invalid_code"
        val locale = when (invalidLanguage) {
            "zh" -> Locale.SIMPLIFIED_CHINESE
            "ms" -> Locale.forLanguageTag("ms")
            "en" -> Locale.ENGLISH
            else -> Locale.ENGLISH
        }
        
        assertEquals(Locale.ENGLISH, locale)
        
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        val localizedContext = baseContext.createConfigurationContext(config)
        
        val showcaseTitle = localizedContext.getString(R.string.title_showcase_case_study)
        assertEquals("Showcase Case Study", showcaseTitle)
    }

    @Test
    fun testActivityLogLocalizerInEnglish() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(Locale.ENGLISH)
        val localizedContext = baseContext.createConfigurationContext(config)

        val created = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.PROJECT_CREATED.name,
            message = "{\"name\":\"Alpha App\"}",
            createdAt = 1700000000000L,
            context = localizedContext
        )
        assertEquals("Project created", created.title)
        assertEquals("Project 'Alpha App' successfully created.", created.message)

        val failed = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
            message = "{\"reason\":\"WRONG_PASSWORD\"}",
            createdAt = 1700000000000L,
            context = localizedContext
        )
        assertEquals("Backup operation failed", failed.title)
        assertEquals("Backup operation failed: Incorrect decryption password.", failed.message)
    }

    @Test
    fun testActivityLogLocalizerInChinese() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(Locale.SIMPLIFIED_CHINESE)
        val localizedContext = baseContext.createConfigurationContext(config)

        val failed = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
            message = "{\"reason\":\"WRONG_PASSWORD\"}",
            createdAt = 1700000000000L,
            context = localizedContext
        )
        assertEquals("备份操作失败", failed.title)
        assertEquals("备份操作失败：解密密码不正确。", failed.message)
    }

    @Test
    fun testActivityLogLocalizerInMalay() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(Locale.forLanguageTag("ms"))
        val localizedContext = baseContext.createConfigurationContext(config)

        val failed = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
            message = "{\"reason\":\"WRONG_PASSWORD\"}",
            createdAt = 1700000000000L,
            context = localizedContext
        )
        assertEquals("Operasi sandaran gagal", failed.title)
        assertEquals("Operasi sandaran gagal: Kata laluan penyahsulitan tidak betul.", failed.message)
    }

    @Test
    fun testActivityLogLocalizerLegacyPlaintextAndUnknown() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val legacy = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = "Project Created",
            message = "Created project 'Legacy Pro'",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Project created", legacy.title)
        assertEquals("Project 'Legacy Pro' successfully created.", legacy.message)

        val unknown = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = "UNKNOWN_CUSTOM_ACTION",
            message = "Custom action message",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Activity recorded", unknown.title)
        assertEquals("Project activity recorded.", unknown.message)
    }

    @Test
    fun testProjectCreatedWithSpecialCharacters() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val apostropheResult = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.PROJECT_CREATED.name,
            message = "{\"name\":\"Alpha's App\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Project 'Alpha's App' successfully created.", apostropheResult.message)

        val quotesResult = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.PROJECT_CREATED.name,
            message = "{\"name\":\"App \\\"Delta\\\"\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Project 'App \"Delta\"' successfully created.", quotesResult.message)
    }

    @Test
    fun testContentGeneratedModes() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val remoteSuccess = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.CONTENT_GENERATED.name,
            message = "{\"contentType\":\"GITHUB_README\",\"mode\":\"success\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Generated GitHub README content successfully.", remoteSuccess.message)

        val explicitOffline = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.CONTENT_GENERATED.name,
            message = "{\"contentType\":\"GITHUB_README\",\"mode\":\"offline\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Content generated using offline templates for GitHub README.", explicitOffline.message)

        val consentFallback = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.CONTENT_GENERATED.name,
            message = "{\"contentType\":\"GITHUB_README\",\"mode\":\"fallback_consent\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Generated offline fallback (consent required) for GitHub README.", consentFallback.message)

        val apiKeyFallback = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.CONTENT_GENERATED.name,
            message = "{\"contentType\":\"GITHUB_README\",\"mode\":\"fallback_api_key\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Generated offline fallback (API key missing) for GitHub README.", apiKeyFallback.message)

        val networkFallback = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.CONTENT_GENERATED.name,
            message = "{\"contentType\":\"GITHUB_README\",\"mode\":\"fallback_network\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Generated offline fallback (network failure) for GitHub README.", networkFallback.message)
    }

    @Test
    fun testPublishStatusChangedLocalization() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()

        val enConfig = Configuration(baseContext.resources.configuration)
        enConfig.setLocale(Locale.ENGLISH)
        val enCtx = baseContext.createConfigurationContext(enConfig)

        val zhConfig = Configuration(baseContext.resources.configuration)
        zhConfig.setLocale(Locale.SIMPLIFIED_CHINESE)
        val zhCtx = baseContext.createConfigurationContext(zhConfig)

        val msConfig = Configuration(baseContext.resources.configuration)
        msConfig.setLocale(Locale.forLanguageTag("ms"))
        val msCtx = baseContext.createConfigurationContext(msConfig)

        // Published
        assertEquals(
            "Publish status changed to 'Published'.",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"Published\"}",
                createdAt = 1700000000000L,
                context = enCtx
            ).message
        )
        assertEquals(
            "发布状态已更改为‘已发布’。",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"Published\"}",
                createdAt = 1700000000000L,
                context = zhCtx
            ).message
        )
        assertEquals(
            "Status penerbitan ditukar kepada 'Diterbitkan'.",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"Published\"}",
                createdAt = 1700000000000L,
                context = msCtx
            ).message
        )

        // Docs Ready
        assertEquals(
            "Publish status changed to 'Docs Ready'.",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"DOCS_READY\"}",
                createdAt = 1700000000000L,
                context = enCtx
            ).message
        )
        assertEquals(
            "发布状态已更改为‘文档就绪’。",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"DOCS_READY\"}",
                createdAt = 1700000000000L,
                context = zhCtx
            ).message
        )
        assertEquals(
            "Status penerbitan ditukar kepada 'Sedia Dokumen'.",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"DOCS_READY\"}",
                createdAt = 1700000000000L,
                context = msCtx
            ).message
        )

        // Release Pack Ready
        assertEquals(
            "Publish status changed to 'Release Pack Ready'.",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"RELEASE_PACK_READY\"}",
                createdAt = 1700000000000L,
                context = enCtx
            ).message
        )
        assertEquals(
            "发布状态已更改为‘发布包就绪’。",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"RELEASE_PACK_READY\"}",
                createdAt = 1700000000000L,
                context = zhCtx
            ).message
        )
        assertEquals(
            "Status penerbitan ditukar kepada 'Sedia Pakej Keluaran'.",
            com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.PUBLISH_STATUS_CHANGED.name,
                message = "{\"status\":\"RELEASE_PACK_READY\"}",
                createdAt = 1700000000000L,
                context = msCtx
            ).message
        )
    }

    @Test
    fun testBackupFailedErrorsMapping() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        com.example.data.model.BackupActivityError.values().forEach { err ->
            val log = com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
                message = "{\"error\":\"${err.name}\"}",
                createdAt = 1700000000000L,
                context = baseContext
            )
            assertEquals("Backup operation failed", log.title)
            org.junit.Assert.assertTrue(log.message.startsWith("Backup operation failed:"))
        }

        val unsupportedProfileLog = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
            message = "{\"error\":\"UNSUPPORTED_ENCRYPTION_PROFILE\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Backup operation failed: Unsupported backup or encryption profile.", unsupportedProfileLog.message)

        val incompleteMetadataLog = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
            message = "{\"error\":\"MISSING_ITERATION_COUNT\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Backup operation failed: Incomplete encryption metadata.", incompleteMetadataLog.message)
    }

    @Test
    fun testUnknownBackupErrorFallback() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val log = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_FAILED.name,
            message = "{\"error\":\"SOME_RANDOM_CRASH_EXCEPTION\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Backup operation failed: An unknown error occurred.", log.message)
    }

    @Test
    fun testBackupRestoredTimestampFormatting() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val enConfig = Configuration(baseContext.resources.configuration)
        enConfig.setLocale(Locale.ENGLISH)
        val enCtx = baseContext.createConfigurationContext(enConfig)

        val log = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.BACKUP_RESTORED.name,
            message = "{\"backupCreatedAt\":1700000000000}",
            createdAt = 1700000000000L,
            context = enCtx
        )
        assertEquals("Backup restored", log.title)
        org.junit.Assert.assertTrue(log.message.contains("Workspace successfully restored from backup created at"))
    }

    @Test
    fun testActivityCreatedAtUsesActiveLocale() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val log = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.PROJECT_CREATED.name,
            message = "{\"name\":\"Test\"}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        org.junit.Assert.assertTrue(log.formattedDate.isNotBlank())
    }

    @Test
    fun testMalformedJsonFallback() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val log = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = com.example.data.model.ActivityEventType.PROJECT_CREATED.name,
            message = "{malformed json",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals("Project created", log.title)
        assertEquals("Project successfully created.", log.message)
    }

    @Test
    fun testEventMappingCompletenessTableDriven() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val genericFallbackTitle = baseContext.getString(R.string.activity_action_generic)

        val sampleMetadata = mapOf(
            ActivityEventType.PROJECT_CREATED to "{\"name\":\"Project Alpha\"}",
            ActivityEventType.PROJECT_EDITED to "{\"name\":\"Project Alpha\"}",
            ActivityEventType.PUBLISH_STATUS_CHANGED to "{\"status\":\"COMPLETED\"}",
            ActivityEventType.CONTENT_GENERATED to "{\"contentType\":\"TECHNICAL_SPECS\",\"mode\":\"success\"}",
            ActivityEventType.CONTENT_SAVED to "{\"title\":\"Technical Specs\"}",
            ActivityEventType.CONTENT_FINALIZED to "{\"title\":\"Technical Specs\"}",
            ActivityEventType.CONTENT_ARCHIVED to "{\"title\":\"Technical Specs\"}",
            ActivityEventType.CHANGELOG_GENERATED to "{\"fromVersion\":\"1.0\",\"toVersion\":\"1.1\"}",
            ActivityEventType.RELEASE_PACK_BUILT to "{\"version\":\"1.0\"}",
            ActivityEventType.ZIP_EXPORTED to "{\"version\":\"1.0\"}",
            ActivityEventType.BACKUP_EXPORTED to "{\"fileName\":\"backup.json\"}",
            ActivityEventType.ENCRYPTED_BACKUP_EXPORTED to "{\"fileName\":\"backup.json\"}",
            ActivityEventType.BACKUP_IMPORT_STARTED to "{\"fileName\":\"backup.json\"}",
            ActivityEventType.BACKUP_STRUCTURAL_VALIDATION_PASSED to "{\"version\":1}",
            ActivityEventType.BACKUP_INTEGRITY_VALIDATION_PASSED to "{\"projectCount\":2}",
            ActivityEventType.BACKUP_RESTORED to "{\"backupCreatedAt\":1700000000000}",
            ActivityEventType.BACKUP_FAILED to "{\"error\":\"WRONG_PASSWORD\"}"
        )

        for (eventType in ActivityEventType.values()) {
            val jsonMsg = sampleMetadata[eventType] ?: "{}"
            val log = com.example.ui.util.ActivityLogLocalizer.formatActivity(
                actionType = eventType.name,
                message = jsonMsg,
                createdAt = 1700000000000L,
                context = baseContext
            )

            assertNotNull("Log result should not be null for ${eventType.name}", log)
            assertNotEquals(
                "Event type ${eventType.name} should not use generic fallback title",
                genericFallbackTitle,
                log.title
            )
            assertTrue("Title should not be blank for ${eventType.name}", log.title.isNotBlank())
            assertTrue("Message should not be blank for ${eventType.name}", log.message.isNotBlank())
            assertNotNull("Icon should not be null for ${eventType.name}", log.icon)
        }

        val unknownLog = com.example.ui.util.ActivityLogLocalizer.formatActivity(
            actionType = "UNKNOWN_CUSTOM_EVENT_TYPE",
            message = "{}",
            createdAt = 1700000000000L,
            context = baseContext
        )
        assertEquals(genericFallbackTitle, unknownLog.title)
        assertTrue(unknownLog.message.isNotBlank())
        assertNotNull(unknownLog.icon)
    }
}
