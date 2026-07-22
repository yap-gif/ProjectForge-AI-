package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import com.example.data.model.WorkspaceBackup
import com.example.data.model.ActivityEventType
import org.json.JSONObject
import com.example.data.repository.ProjectForgeRepository
import com.example.data.service.GeneratedContentType
import com.example.data.service.AiContentGenerator
import com.example.data.service.GeminiAiContentGenerator
import com.example.data.service.GenerationMode
import com.example.data.service.GenerationResult
import com.example.data.service.GenerationError
import com.example.data.service.GenerationSource
import com.example.data.service.ExportService
import com.example.R
import com.example.data.service.BackupService
import com.example.data.service.BackupValidator
import com.example.data.service.BackupIntegrityService
import android.content.Context
import android.net.Uri
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface GenerationState {
    object Idle : GenerationState
    object Loading : GenerationState
    data class Success(val content: String, val contentType: GeneratedContentType) : GenerationState
    data class Error(val message: String, val messageRes: Int? = null) : GenerationState
}

class ProjectViewModel(
    private val repository: ProjectForgeRepository,
    private val exportService: ExportService,
    private val settingsRepository: com.example.data.repository.SettingsRepository,
    private val releasePackService: com.example.data.service.ReleasePackService,
    private val backupService: com.example.data.service.BackupService,
    private val backupValidator: com.example.data.service.BackupValidator
) : ViewModel() {

    init {
        // Consolidated on GeminiAiContentGenerator
    }

    // Showcase mode preference
    private val _isShowcaseMode = MutableStateFlow(settingsRepository.isShowcaseModeEnabled())
    val isShowcaseMode: StateFlow<Boolean> = _isShowcaseMode.asStateFlow()

    fun setShowcaseMode(enabled: Boolean) {
        settingsRepository.setShowcaseModeEnabled(enabled)
        _isShowcaseMode.value = enabled
    }

    // Onboarding preference
    private val _hasCompletedOnboarding = MutableStateFlow(settingsRepository.hasCompletedOnboarding())
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    fun setCompletedOnboarding(completed: Boolean) {
        settingsRepository.setCompletedOnboarding(completed)
        _hasCompletedOnboarding.value = completed
    }

    // Demo Walkthrough preference
    private val _isDemoWalkthrough = MutableStateFlow(settingsRepository.isDemoWalkthroughEnabled())
    val isDemoWalkthrough: StateFlow<Boolean> = _isDemoWalkthrough.asStateFlow()

    fun setDemoWalkthroughEnabled(enabled: Boolean) {
        settingsRepository.setDemoWalkthroughEnabled(enabled)
        _isDemoWalkthrough.value = enabled
    }

    // Backup settings
    private val _isBackupPrivacySafe = MutableStateFlow(settingsRepository.isBackupPrivacySafeEnabled())
    val isBackupPrivacySafe: StateFlow<Boolean> = _isBackupPrivacySafe.asStateFlow()

    fun setBackupPrivacySafe(enabled: Boolean) {
        settingsRepository.setBackupPrivacySafeEnabled(enabled)
        _isBackupPrivacySafe.value = enabled
    }

    // Language settings
    private val _appLanguage = MutableStateFlow(settingsRepository.getAppLanguage())
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    fun setAppLanguage(language: String) {
        settingsRepository.setAppLanguage(language)
        _appLanguage.value = settingsRepository.getAppLanguage()
    }

    private val _generatedContentLanguage = MutableStateFlow(settingsRepository.getGeneratedContentLanguage())
    val generatedContentLanguage: StateFlow<String> = _generatedContentLanguage.asStateFlow()

    fun setGeneratedContentLanguage(language: String) {
        settingsRepository.setGeneratedContentLanguage(language)
        _generatedContentLanguage.value = settingsRepository.getGeneratedContentLanguage()
    }

    // Gemini Disclosure preference
    private val _isGeminiDisclosureAccepted = MutableStateFlow(settingsRepository.isGeminiDisclosureAccepted())
    val isGeminiDisclosureAccepted: StateFlow<Boolean> = _isGeminiDisclosureAccepted.asStateFlow()

    fun setGeminiDisclosureAccepted(accepted: Boolean) {
        settingsRepository.setGeminiDisclosureAccepted(accepted)
        _isGeminiDisclosureAccepted.value = settingsRepository.isGeminiDisclosureAccepted()
    }

    fun resetGeminiDisclosureConsent() {
        settingsRepository.setGeminiDisclosureAccepted(false)
        _isGeminiDisclosureAccepted.value = false
    }

    // State for restore flow
    private val _backupRestorePreview = MutableStateFlow<BackupRestorePreviewState?>(null)
    val backupRestorePreview: StateFlow<BackupRestorePreviewState?> = _backupRestorePreview.asStateFlow()

    // Backup Health properties
    private val _lastBackupTime = MutableStateFlow(settingsRepository.getLastBackupTime())
    val lastBackupTime: StateFlow<Long> = _lastBackupTime.asStateFlow()

    private val _lastBackupType = MutableStateFlow(settingsRepository.getLastBackupType())
    val lastBackupType: StateFlow<String?> = _lastBackupType.asStateFlow()

    private val _lastBackupItemCount = MutableStateFlow(settingsRepository.getLastBackupItemCount())
    val lastBackupItemCount: StateFlow<Int> = _lastBackupItemCount.asStateFlow()

    private val _lastValidationStatus = MutableStateFlow(settingsRepository.getLastValidationStatus())
    val lastValidationStatus: StateFlow<String?> = _lastValidationStatus.asStateFlow()

    fun updateBackupHealthMetadata(time: Long, type: String, itemCount: Int, status: String) {
        settingsRepository.setLastBackupTime(time)
        settingsRepository.setLastBackupType(type)
        settingsRepository.setLastBackupItemCount(itemCount)
        settingsRepository.setLastValidationStatus(status)

        _lastBackupTime.value = time
        _lastBackupType.value = type
        _lastBackupItemCount.value = itemCount
        _lastValidationStatus.value = status
    }

    fun updateValidationStatus(status: String) {
        settingsRepository.setLastValidationStatus(status)
        _lastValidationStatus.value = status
    }

    fun clearBackupPreview() {
        _backupRestorePreview.value = null
    }

    fun exportWorkspaceBackup(onComplete: (File?) -> Unit) {
        viewModelScope.launch {
            try {
                val projects = repository.allProjects.first()
                val contents = repository.getAllGeneratedContents().first()
                val logs = repository.getAllActivityLogs().first()
                
                val excludeSensitive = _isBackupPrivacySafe.value || isShowcaseMode.value
                val json = backupService.generateBackupJson(projects, contents, logs, excludeSensitive)
                val file = backupService.saveBackupFile(json)
                
                if (file != null) {
                    val itemCount = projects.size + contents.size + logs.size
                    updateBackupHealthMetadata(
                        time = System.currentTimeMillis(),
                        type = "Plain",
                        itemCount = itemCount,
                        status = "Passed (Exported)"
                    )
                }
                onComplete(file)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(null)
            }
        }
    }

    fun exportWorkspaceBackupEncrypted(password: CharSequence, onComplete: (File?) -> Unit) {
        if (password.length < 12) {
            onComplete(null)
            return
        }
        viewModelScope.launch {
            try {
                val projects = repository.allProjects.first()
                val contents = repository.getAllGeneratedContents().first()
                val logs = repository.getAllActivityLogs().first()
                
                val excludeSensitive = _isBackupPrivacySafe.value || isShowcaseMode.value
                val json = backupService.generateEncryptedBackupJson(projects, contents, logs, password, excludeSensitive)
                val file = backupService.saveEncryptedBackupFile(json)
                
                if (file != null) {
                    val itemCount = projects.size + contents.size + logs.size
                    updateBackupHealthMetadata(
                        time = System.currentTimeMillis(),
                        type = "Encrypted",
                        itemCount = itemCount,
                        status = "Passed (Exported)"
                    )
                }
                onComplete(file)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(null)
            }
        }
    }

    fun shareBackup(file: File) {
        backupService.shareBackupFile(file)
    }

    fun handleBackupSelected(
        uri: Uri,
        onPasswordRequired: (com.example.data.model.EncryptedBackupWrapper) -> Unit,
        onResult: (com.example.data.service.BackupValidator.ValidationResult) -> Unit
    ) {
        viewModelScope.launch {
            val json = backupService.readBackupFromUri(uri)
            if (json == null) {
                onResult(BackupValidator.ValidationResult.Failure(com.example.data.model.BackupValidationError.EMPTY_PAYLOAD))
                return@launch
            }

            val classification = backupValidator.classifyBackupFile(json)
            when (classification) {
                is com.example.data.model.BackupFileClassification.Encrypted -> {
                    onPasswordRequired(classification.wrapper)
                }
                is com.example.data.model.BackupFileClassification.Plain -> {
                    val manifest = BackupIntegrityService.createManifest(json, classification.backup, encrypted = false)
                    _backupRestorePreview.value = BackupRestorePreviewState(
                        backup = classification.backup,
                        manifest = manifest,
                        isEncrypted = false,
                        integrityStatus = "Structural Only"
                    )
                    updateValidationStatus("Passed (Validated Plain)")
                    onResult(BackupValidator.ValidationResult.Success(classification.backup, false, manifest))
                }
                is com.example.data.model.BackupFileClassification.Invalid -> {
                    updateValidationStatus("Failed Validation")
                    onResult(BackupValidator.ValidationResult.Failure(classification.error))
                }
            }
        }
    }

    fun decryptAndValidateBackup(
        wrapper: com.example.data.model.EncryptedBackupWrapper,
        password: CharSequence,
        onResult: (com.example.data.service.BackupValidator.ValidationResult) -> Unit
    ) {
        viewModelScope.launch {
            try {
                // Centralized metadata validation, decryption, and integrity check
                val backup = backupService.decryptAndValidateBackup(wrapper, password)
                
                val result = BackupValidator.ValidationResult.Success(
                    backup = backup,
                    isEncrypted = true,
                    manifest = wrapper.manifest
                )
                
                _backupRestorePreview.value = BackupRestorePreviewState(
                    backup = backup,
                    manifest = wrapper.manifest,
                    isEncrypted = true,
                    integrityStatus = "Passed"
                )
                updateValidationStatus("Passed (Decrypted & Validated)")
                onResult(result)
            } catch (e: com.example.data.model.BackupValidationException) {
                updateValidationStatus("Decryption Failed")
                onResult(BackupValidator.ValidationResult.Failure(e.error))
            } catch (e: Exception) {
                updateValidationStatus("Decryption Failed")
                onResult(BackupValidator.ValidationResult.Failure(com.example.data.model.BackupValidationError.WRONG_PASSWORD))
            }
        }
    }

    fun confirmAndRestoreBackup(backup: WorkspaceBackup, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repository.restoreBackup(backup)
                
                // Safe restoration of backup settings with validation & safe defaults normalization
                backup.settings?.let { settings ->
                    val validatedAppLang = settingsRepository.normalizeAppLanguage(settings.appLanguage)
                    setAppLanguage(validatedAppLang)

                    val validatedContentLang = settingsRepository.normalizeGeneratedContentLanguage(settings.generatedContentLanguage)
                    setGeneratedContentLanguage(validatedContentLang)

                    settings.showcaseMode?.let { setShowcaseMode(it) }
                    settings.demoWalkthrough?.let { setDemoWalkthroughEnabled(it) }
                }
                _backupRestorePreview.value = null
                onComplete(true)
            } catch (e: Exception) {
                e.printStackTrace()
                onComplete(false)
            }
        }
    }

    // Selected options for AI Generation
    private val _selectedTemplate = MutableStateFlow("GitHub Standard")
    val selectedTemplate: StateFlow<String> = _selectedTemplate.asStateFlow()

    private val _selectedTone = MutableStateFlow("Professional")
    val selectedTone: StateFlow<String> = _selectedTone.asStateFlow()

    private val _selectedSections = MutableStateFlow<Set<String>>(
        setOf(
            "Overview", "Problem", "Solution", "Features", "Tech Stack",
            "Architecture", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
        )
    )
    val selectedSections: StateFlow<Set<String>> = _selectedSections.asStateFlow()

    fun updateTemplate(template: String) {
        _selectedTemplate.value = template
    }

    fun updateTone(tone: String) {
        _selectedTone.value = tone
    }

    fun toggleSection(section: String) {
        val current = _selectedSections.value.toMutableSet()
        if (current.contains(section)) {
            current.remove(section)
        } else {
            current.add(section)
        }
        _selectedSections.value = current
    }

    // Selected output language option for the prompt generation
    private val _selectedOutputLanguage = MutableStateFlow(settingsRepository.getGeneratedContentLanguage())
    val selectedOutputLanguage: StateFlow<String> = _selectedOutputLanguage.asStateFlow()

    fun updateOutputLanguage(language: String) {
        _selectedOutputLanguage.value = language
    }

    fun getGenerationOptions(): com.example.data.service.GenerationOptions {
        val selOutputLang = _selectedOutputLanguage.value
        val resolvedLang = if (selOutputLang == "follow_app" || selOutputLang == "follow") {
            val appLang = _appLanguage.value
            val actualAppLang = if (appLang == "system" || appLang == "default") {
                val defaultLang = java.util.Locale.getDefault().language
                if (defaultLang == "zh" || defaultLang == "ms") defaultLang else "en"
            } else {
                appLang
            }
            actualAppLang
        } else {
            selOutputLang
        }

        val finalLang = if (resolvedLang == "zh" || resolvedLang == "ms" || resolvedLang == "en") resolvedLang else "en"

        return com.example.data.service.GenerationOptions(
            template = _selectedTemplate.value,
            tone = _selectedTone.value,
            sections = _selectedSections.value,
            outputLanguage = finalLang
        )
    }

    fun calculatePortfolioReadiness(project: ProjectEntity): Pair<Int, String> {
        var score = 0
        val missingItems = mutableListOf<String>()

        if (project.name.isNotBlank()) score += 10 else missingItems.add("name")
        if (project.description.isNotBlank()) score += 10 else missingItems.add("description")
        if (project.problemSolved.isNotBlank()) score += 10 else missingItems.add("problem solved info")
        if (project.features.isNotBlank()) score += 10 else missingItems.add("features list")
        if (project.techStack.isNotBlank()) score += 10 else missingItems.add("tech stack")
        if (project.challenges.isNotBlank()) score += 10 else missingItems.add("challenges description")
        if (project.fixes.isNotBlank()) score += 10 else missingItems.add("solutions/fixes")
        if (project.testNotes.isNotBlank()) score += 10 else missingItems.add("testing notes")
        if (project.portfolioNotes.isNotBlank()) score += 10 else missingItems.add("portfolio notes")
        if (_projectHistory.value.isNotEmpty()) score += 10 else missingItems.add("generated AI content history")

        val suggestion = when {
            score == 100 -> "This project is showcase-ready."
            !project.testNotes.isNotBlank() -> "Add testing notes to improve your project pack."
            !project.challenges.isNotBlank() -> "Add technical challenges to make this stronger for interviews."
            !project.fixes.isNotBlank() -> "Add engineering solutions/fixes to make this stronger for interviews."
            !project.portfolioNotes.isNotBlank() -> "Add portfolio notes or architecture takeaways."
            _projectHistory.value.isEmpty() -> "Generate at least one AI document (README or Case Study) to populate history."
            missingItems.isNotEmpty() -> "Add ${missingItems.first()} to improve your score."
            else -> "Provide additional details to make this project showcase-ready."
        }

        return Pair(score, suggestion)
    }

    fun calculateProjectHealth(project: ProjectEntity, history: List<GeneratedContentEntity>): Int {
        return com.example.data.service.ProjectHealthCalculator.calculate(project, history, releasePackService)
    }

    fun getProjectInsights(project: ProjectEntity, history: List<GeneratedContentEntity>): List<String> {
        return com.example.data.service.PortfolioReviewService.generatePortfolioInsights(project, history, releasePackService)
    }

    // All projects
    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allGeneratedContents: StateFlow<List<GeneratedContentEntity>> = repository.getAllGeneratedContents()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allActivityLogs: StateFlow<List<com.example.data.model.ActivityLogEntity>> = repository.getAllActivityLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current project details/editing state
    private val _currentProject = MutableStateFlow<ProjectEntity?>(null)
    val currentProject: StateFlow<ProjectEntity?> = _currentProject.asStateFlow()

    // Generated content history for the current project
    private val _projectHistory = MutableStateFlow<List<GeneratedContentEntity>>(emptyList())
    val projectHistory: StateFlow<List<GeneratedContentEntity>> = _projectHistory.asStateFlow()

    private val _projectActivityLogs = MutableStateFlow<List<com.example.data.model.ActivityLogEntity>>(emptyList())
    val projectActivityLogs: StateFlow<List<com.example.data.model.ActivityLogEntity>> = _projectActivityLogs.asStateFlow()

    // AI Generation state
    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // API Key Configuration status
    private val _isApiKeyConfigured = MutableStateFlow(false)
    val isApiKeyConfigured: StateFlow<Boolean> = _isApiKeyConfigured.asStateFlow()

    private val aiContentGenerator by lazy {
        GeminiAiContentGenerator(
            isConsentAccepted = { settingsRepository.isGeminiDisclosureAccepted() }
        )
    }

    init {
        _isApiKeyConfigured.value = aiContentGenerator.isApiKeyConfigured()
    }
    private var historyJob: Job? = null
    private var logsJob: Job? = null

    fun checkApiKeyConfig() {
        _isApiKeyConfigured.value = aiContentGenerator.isApiKeyConfigured()
    }

    fun selectProject(id: Int) {
        viewModelScope.launch {
            repository.getProjectById(id).collect {
                _currentProject.value = it
            }
        }

        // Cancel old job and start a new collection for this project's history
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.getGeneratedContentForProject(id).collect {
                _projectHistory.value = it
            }
        }

        logsJob?.cancel()
        logsJob = viewModelScope.launch {
            repository.getActivityLogsForProject(id).collect {
                _projectActivityLogs.value = it
            }
        }
    }

    fun clearCurrentProject() {
        _currentProject.value = null
        _projectHistory.value = emptyList()
        _projectActivityLogs.value = emptyList()
        historyJob?.cancel()
        historyJob = null
        logsJob?.cancel()
        logsJob = null
    }

    private fun jsonMetadata(vararg pairs: Pair<String, Any?>): JSONObject {
        val obj = JSONObject()
        for ((key, value) in pairs) {
            if (value != null) obj.put(key, value)
        }
        return obj
    }

    private fun jsonMessage(vararg pairs: Pair<String, Any?>): String {
        return jsonMetadata(*pairs).toString()
    }

    fun logActivity(projectId: Int, eventType: ActivityEventType, metadata: JSONObject) {
        viewModelScope.launch {
            repository.logActivity(projectId, eventType, metadata)
        }
    }

    fun saveProject(
        id: Int = 0,
        name: String,
        description: String,
        problemSolved: String,
        features: String,
        techStack: String,
        challenges: String,
        fixes: String,
        testNotes: String,
        version: String,
        portfolioNotes: String,
        status: String = "Draft",
        onSuccess: (Int) -> Unit
    ) {
        viewModelScope.launch {
            val existingProject = if (id != 0) repository.getProjectByIdOneShot(id) else null
            val project = ProjectEntity(
                id = id,
                name = name,
                description = description,
                problemSolved = problemSolved,
                features = features,
                techStack = techStack,
                challenges = challenges,
                fixes = fixes,
                testNotes = testNotes,
                version = version,
                portfolioNotes = portfolioNotes,
                status = status,
                publishStatus = existingProject?.publishStatus ?: "Draft",
                checklistItems = existingProject?.checklistItems ?: "",
                createdAt = existingProject?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val savedId = if (id == 0) {
                val newId = repository.insertProject(project).toInt()
                repository.logActivity(newId, ActivityEventType.PROJECT_CREATED, jsonMetadata("name" to name))
                newId
            } else {
                repository.updateProject(project)
                repository.logActivity(id, ActivityEventType.PROJECT_EDITED, jsonMetadata("name" to name))
                id
            }
            onSuccess(savedId)
        }
    }

    fun toggleChecklistItem(projectId: Int, itemId: String) {
        viewModelScope.launch {
            val existing = repository.getProjectByIdOneShot(projectId) ?: return@launch
            val currentItems = existing.checklistItems.split(",").filter { it.isNotBlank() }.toMutableSet()
            if (currentItems.contains(itemId)) {
                currentItems.remove(itemId)
            } else {
                currentItems.add(itemId)
            }
            val updated = existing.copy(
                checklistItems = currentItems.joinToString(","),
                updatedAt = System.currentTimeMillis()
            )
            repository.updateProject(updated)
        }
    }

    fun updateProjectPublishStatus(projectId: Int, newStatus: String) {
        viewModelScope.launch {
            val existing = repository.getProjectByIdOneShot(projectId)
            if (existing != null) {
                val updated = existing.copy(
                    publishStatus = newStatus,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateProject(updated)
                repository.logActivity(projectId, ActivityEventType.PUBLISH_STATUS_CHANGED, jsonMetadata("status" to newStatus))
            }
        }
    }

    fun deleteProject(project: ProjectEntity, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.deleteProject(project)
            onSuccess()
        }
    }

    fun createDemoProject(onSuccess: (Int) -> Unit) {
        viewModelScope.launch {
            val demoProject = ProjectEntity(
                name = "ProjectForge AI",
                description = "An offline-first native Android assistant powered by local design patterns and AI integration fallbacks, enabling software engineers to draft, compile, and showcase high-impact portfolio project cards and full markdown specifications.",
                problemSolved = "Many developers struggle to present their technical achievements clearly on GitHub or in portfolio interviews, failing to highlight key architecture choices, technical hurdles, and mitigation strategies.",
                features = "Dynamic Portfolio Card Builder, AI-Assisted Architecture Drafts, GitHub README markdown generator, Unified Project Pack exports, and Local Offline Mode with high-fidelity fallbacks.",
                techStack = "Kotlin, Jetpack Compose, MVVM Architecture, Room Database, Material Design 3, FileProvider, Coroutines & Flow",
                challenges = "Handling poor network environments or missing API keys while maintaining full offline productivity and interactive AI-like content generation.",
                fixes = "Designed a fallback architecture with a dedicated MockAiContentGenerator loaded with high-fidelity, contextual response templates that activate automatically when no api key is specified.",
                testNotes = "Verified offline mode using custom local JVM unit tests, and validated the exported FileProvider file sharing across multiple apps on an Android emulator.",
                version = "1.4.0",
                portfolioNotes = "Showcases strong Android engineering practices, decoupled interface-based service architecture, and modern local caching mechanisms using Room database.",
                status = "Completed",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val savedId = repository.insertProject(demoProject).toInt()
            
            // Populate demo history records
            val readmeHistory = GeneratedContentEntity(
                projectId = savedId,
                contentType = "GITHUB_README",
                title = "GitHub README",
                content = """
                # ProjectForge AI 🚀
                
                ## 📌 Overview
                An offline-first native Android assistant powered by local design patterns and AI integration fallbacks, enabling software engineers to draft, compile, and showcase high-impact portfolio project cards and full markdown specifications.
                
                ## 💡 Problem
                Many developers struggle to present their technical achievements clearly on GitHub or in portfolio interviews, failing to highlight key architecture choices, technical hurdles, and mitigation strategies.
                
                ## 🔑 Solution
                Designed a fallback architecture with a dedicated MockAiContentGenerator loaded with high-fidelity, contextual response templates that activate automatically when no api key is specified.
                
                ## ✨ Features
                - Dynamic Portfolio Card Builder
                - AI-Assisted Architecture Drafts
                - GitHub README markdown generator
                - Unified Project Pack exports
                - Local Offline Mode with high-fidelity fallbacks
                
                ## 🛠️ Tech Stack
                - Kotlin
                - Jetpack Compose
                - MVVM Architecture
                - Room Database
                - Material Design 3
                - FileProvider
                - Coroutines & Flow
                
                ## 🏗️ Architecture
                The project utilizes modern Android architecture guidelines, implementing a decoupled **Model-View-ViewModel (MVVM)** pattern. Business logic is separated into a repository layer that interacts with a secure local **Room database** cache for fluid offline-first user experiences, while network operations securely integrate remote APIs.
                
                ## 🧠 Challenges
                Handling poor network environments or missing API keys while maintaining full offline productivity and interactive AI-like content generation.
                
                ## 🔧 Fixes
                Designed a fallback architecture with a dedicated MockAiContentGenerator loaded with high-fidelity, contextual response templates that activate automatically when no api key is specified.
                
                ## 🔬 Testing Notes
                Verified offline mode using custom local JVM unit tests, and validated the exported FileProvider file sharing across multiple apps on an Android emulator.
                
                ## 📦 Version
                Active Version: **1.4.0**
                
                ## 💼 Portfolio Notes
                Showcases strong Android engineering practices, decoupled interface-based service architecture, and modern local caching mechanisms using Room database.
                
                ---
                *Generated and compiled by ProjectForge AI (Mock Mode)*
                """.trimIndent(),
                createdAt = System.currentTimeMillis() - 3600000
            )
            
            val portfolioHistory = GeneratedContentEntity(
                projectId = savedId,
                contentType = "PORTFOLIO_SUMMARY",
                title = "Portfolio Case Study",
                content = """
                # Portfolio Case Study: ProjectForge AI 💼
                
                ## 🏷️ Executive Summary
                An offline-first native Android assistant powered by local design patterns and AI integration fallbacks, enabling software engineers to draft, compile, and showcase high-impact portfolio project cards and full markdown specifications.
                
                ## 🎯 Objectives & Problem Statement
                *The Core Challenge:* Many developers struggle to present their technical achievements clearly on GitHub or in portfolio interviews, failing to highlight key architecture choices, technical hurdles, and mitigation strategies.
                
                ## 💻 Technical Architecture & Strategy
                The application was built leveraging a modern Kotlin, Jetpack Compose, MVVM Architecture, Room Database, Material Design 3, FileProvider, Coroutines & Flow stack. The architecture is built with Clean Architecture / MVVM principles to ensure complete scalability, separation of concerns, and solid maintainability.
                
                ## 🔨 Implemented Features
                - Dynamic Portfolio Card Builder: Designed to optimize core user workflows.
                - AI-Assisted Architecture Drafts: Designed to optimize core user workflows.
                - GitHub README markdown generator: Designed to optimize core user workflows.
                - Unified Project Pack exports: Designed to optimize core user workflows.
                - Local Offline Mode with high-fidelity fallbacks: Designed to optimize core user workflows.
                
                ## 🔬 Engineering Challenges & Resolutions
                * **Challenge Encountered:** Handling poor network environments or missing API keys while maintaining full offline productivity and interactive AI-like content generation.
                * **Strategic Resolution:** Designed a fallback architecture with a dedicated MockAiContentGenerator loaded with high-fidelity, contextual response templates that activate automatically when no api key is specified.
                
                ## 📊 Key Highlights & Takeaways
                - **Project Status:** Currently active as Completed.
                - **Documentation & Notes:** Showcases strong Android engineering practices, decoupled interface-based service architecture, and modern local caching mechanisms using Room database.
                - Decoupled code structures allowing for seamless future expansions.
                
                ---
                *Generated by ProjectForge AI (Mock Mode)*
                """.trimIndent(),
                createdAt = System.currentTimeMillis() - 1800000
            )

            repository.insertGeneratedContent(readmeHistory)
            repository.insertGeneratedContent(portfolioHistory)
            
            onSuccess(savedId)
        }
    }

    fun generateAiContent(contentType: GeneratedContentType, project: ProjectEntity, forceOffline: Boolean = false) {
        _generationState.value = GenerationState.Loading
        viewModelScope.launch {
            try {
                val baseOptions = getGenerationOptions()
                val options = if (forceOffline) {
                    baseOptions.copy(generationMode = GenerationMode.OFFLINE)
                } else {
                    baseOptions
                }
                val result = aiContentGenerator.generateContent(
                    project = project,
                    contentType = contentType,
                    options = options
                )
                when (result) {
                    is GenerationResult.Success -> {
                        _generationState.value = GenerationState.Success(result.content, contentType)
                        val mode = if (result.source == GenerationSource.OFFLINE_TEMPLATE) "offline" else "success"
                        repository.logActivity(
                            project.id,
                            ActivityEventType.CONTENT_GENERATED,
                            jsonMetadata("contentType" to contentType.name, "mode" to mode)
                        )
                    }
                    is GenerationResult.OfflineFallback -> {
                        _generationState.value = GenerationState.Success(result.content, contentType)
                        val mode = when (result.error) {
                            GenerationError.CONSENT_REQUIRED -> "fallback_consent"
                            GenerationError.API_KEY_MISSING -> "fallback_api_key"
                            GenerationError.NETWORK_FAILURE -> "fallback_network"
                            GenerationError.REMOTE_SERVICE_FAILURE -> "fallback_remote"
                            else -> "fallback"
                        }
                        repository.logActivity(
                            project.id,
                            ActivityEventType.CONTENT_GENERATED,
                            jsonMetadata("contentType" to contentType.name, "mode" to mode)
                        )
                    }
                    is GenerationResult.Failure -> {
                        val errorRes = when (result.error) {
                            GenerationError.CONSENT_REQUIRED -> R.string.err_gen_consent_required
                            GenerationError.API_KEY_MISSING -> R.string.err_gen_api_key_missing
                            GenerationError.EMPTY_REMOTE_RESPONSE -> R.string.err_gen_empty_remote_response
                            GenerationError.NETWORK_FAILURE -> R.string.err_gen_network_failure
                            GenerationError.REMOTE_SERVICE_FAILURE -> R.string.err_gen_remote_service_failure
                        }
                        _generationState.value = GenerationState.Error("Generation failed", messageRes = errorRes)
                    }
                }
            } catch (e: Exception) {
                _generationState.value = GenerationState.Error(e.localizedMessage ?: "Generation failed.")
            }
        }
    }

    private fun getEnglishName(contentType: GeneratedContentType): String {
        return when (contentType) {
            GeneratedContentType.GITHUB_README -> "GitHub README"
            GeneratedContentType.PORTFOLIO_SUMMARY -> "Portfolio Summary"
            GeneratedContentType.RELEASE_NOTES -> "Release Notes"
            GeneratedContentType.APP_STORE_DESCRIPTION -> "App Store Description"
            GeneratedContentType.SOCIAL_MEDIA_CAPTION -> "Social Media Caption"
            GeneratedContentType.DEMO_VIDEO_SCRIPT -> "Demo Video Script"
            GeneratedContentType.RELEASE_PACK -> "Release Pack"
        }
    }

    fun previewPrompt(project: ProjectEntity, contentType: GeneratedContentType): String {
        val options = getGenerationOptions()
        val rawPrompt = aiContentGenerator.buildPrompt(project, contentType, options)
        
        return if (isShowcaseMode.value) {
            """
            [SHOWCASE MODE ACTIVE - DEMO SAFE PROMPT PREVIEW]
            
            You are a technical documentation expert. Write an outstanding, professional ${getEnglishName(contentType)} for the project: "${project.name}".
            
            Template Style: ${options.template}
            Selected Writing Tone: ${options.tone}
            Included Sections: ${options.sections.filter { it in options.sections }.joinToString(", ")}
            
            [Instruction sets and data fields have been stylized and sanitized for presentation]
            """.trimIndent()
        } else {
            rawPrompt
        }
    }

    fun saveGeneratedContent(projectId: Int, contentType: GeneratedContentType, title: String, content: String) {
        viewModelScope.launch {
            val entity = GeneratedContentEntity(
                projectId = projectId,
                contentType = contentType.name,
                title = title,
                content = content,
                createdAt = System.currentTimeMillis()
            )
            repository.insertGeneratedContent(entity)
            repository.logActivity(projectId, ActivityEventType.CONTENT_SAVED, jsonMetadata("title" to title))
        }
    }

    suspend fun generateAndSaveChangelog(projectId: Int, title: String, content: String): GeneratedContentEntity {
        val entity = GeneratedContentEntity(
            projectId = projectId,
            contentType = GeneratedContentType.RELEASE_NOTES.name,
            title = title,
            content = content,
            createdAt = System.currentTimeMillis()
        )
        val id = repository.insertGeneratedContent(entity)
        repository.logActivity(projectId, ActivityEventType.CHANGELOG_GENERATED, jsonMetadata("title" to title))
        return entity.copy(id = id.toInt())
    }

    fun updateGeneratedContent(entity: GeneratedContentEntity) {
        viewModelScope.launch {
            val oldEntity = _projectHistory.value.find { it.id == entity.id }
            repository.updateGeneratedContent(entity)
            repository.logActivity(entity.projectId, ActivityEventType.CONTENT_SAVED, jsonMetadata("title" to entity.title))
            if (oldEntity != null && oldEntity.status != entity.status) {
                if (entity.status == "Final") {
                    repository.logActivity(entity.projectId, ActivityEventType.CONTENT_FINALIZED, jsonMetadata("title" to entity.title))
                } else if (entity.status == "Archived") {
                    repository.logActivity(entity.projectId, ActivityEventType.CONTENT_ARCHIVED, jsonMetadata("title" to entity.title))
                }
            }
        }
    }

    fun deleteGeneratedContent(entity: GeneratedContentEntity) {
        viewModelScope.launch {
            repository.deleteGeneratedContent(entity)
        }
    }

    fun clearGenerationState() {
        _generationState.value = GenerationState.Idle
    }

    // Export & Share operations
    fun exportGeneratedContent(projectName: String, item: GeneratedContentEntity): File? {
        val filename = exportService.generateContentFilename(projectName, item.contentType)
        return exportService.exportToExternalFile(filename, item.content)
    }

    fun shareGeneratedContent(projectName: String, item: GeneratedContentEntity) {
        val filename = exportService.generateContentFilename(projectName, item.contentType)
        val uri = exportService.writeToSharedFile(filename, item.content)
        if (uri != null) {
            exportService.shareFileUri(uri, title = "Share ${item.title}")
        }
    }

    fun exportProjectPack(project: ProjectEntity): File? {
        val history = _projectHistory.value
        val filename = exportService.generateProjectPackFilename(project.name)
        val content = exportService.buildProjectPackContent(project, history)
        return exportService.exportToExternalFile(filename, content)
    }

    fun shareProjectPack(project: ProjectEntity) {
        val history = _projectHistory.value
        val filename = exportService.generateProjectPackFilename(project.name)
        val content = exportService.buildProjectPackContent(project, history)
        val uri = exportService.writeToSharedFile(filename, content)
        if (uri != null) {
            exportService.shareFileUri(uri, title = "Share ${project.name} Project Pack")
        }
    }

    // Release Pack Operations (v1.8.0)
    fun getReleaseChecklist(project: ProjectEntity): List<com.example.data.service.ReleaseChecklistItem> {
        return releasePackService.getReleaseChecklist(project, _projectHistory.value)
    }

    fun buildAndSaveReleasePack(project: ProjectEntity, onSuccess: (com.example.data.model.GeneratedContentEntity) -> Unit) {
        viewModelScope.launch {
            val markdown = releasePackService.compileReleasePack(project, _projectHistory.value)
            val entity = GeneratedContentEntity(
                projectId = project.id,
                contentType = "RELEASE_PACK",
                title = "Release Pack v${project.version.ifBlank { "1.0.0" }}",
                content = markdown,
                status = "Draft",
                createdAt = System.currentTimeMillis()
            )
            val id = repository.insertGeneratedContent(entity)
            repository.logActivity(
                project.id,
                ActivityEventType.RELEASE_PACK_BUILT,
                jsonMetadata("version" to project.version.ifBlank { "1.0.0" })
            )
            onSuccess(entity.copy(id = id.toInt()))
        }
    }

    fun shareReleaseBundleZip(project: ProjectEntity) {
        viewModelScope.launch {
            val file = releasePackService.exportReleaseBundleZip(project, _projectHistory.value)
            if (file != null) {
                val uri = releasePackService.getShareUri(file)
                if (uri != null) {
                    exportService.shareFileUri(uri, mimeType = "application/zip", title = "Share ${project.name} Release Bundle (.zip)")
                    repository.logActivity(
                        project.id,
                        ActivityEventType.ZIP_EXPORTED,
                        jsonMetadata("version" to project.version.ifBlank { "1.0.0" })
                    )
                }
            }
        }
    }
}

class ProjectViewModelFactory(
    private val repository: ProjectForgeRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProjectViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val appContext = context.applicationContext
            val exportService = ExportService(appContext)
            val sharedPreferences = appContext.getSharedPreferences("projectforge_prefs", Context.MODE_PRIVATE)
            val settingsRepository = com.example.data.repository.SettingsRepository(sharedPreferences)
            val releasePackService = com.example.data.service.ReleasePackService(appContext)
            val backupService = com.example.data.service.BackupService(appContext)
            val backupValidator = com.example.data.service.BackupValidator()
            return ProjectViewModel(
                repository,
                exportService,
                settingsRepository,
                releasePackService,
                backupService,
                backupValidator
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
