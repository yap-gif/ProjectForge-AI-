package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import com.example.data.repository.ProjectRepository
import com.example.data.service.AiService
import com.example.data.service.GeneratedContentType
import com.example.data.service.AiContentGenerator
import com.example.data.service.GeminiAiContentGenerator
import com.example.data.service.ExportService
import android.content.Context
import java.io.File
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GenerationState {
    object Idle : GenerationState
    object Loading : GenerationState
    data class Success(val content: String, val contentType: GeneratedContentType) : GenerationState
    data class Error(val message: String) : GenerationState
}

class ProjectViewModel(
    private val repository: ProjectRepository,
    private val aiService: AiService,
    private val exportService: ExportService,
    private val sharedPreferences: android.content.SharedPreferences,
    private val releasePackService: com.example.data.service.ReleasePackService
) : ViewModel() {

    // Showcase mode preference
    private val _isShowcaseMode = MutableStateFlow(sharedPreferences.getBoolean("showcase_mode_enabled", false))
    val isShowcaseMode: StateFlow<Boolean> = _isShowcaseMode.asStateFlow()

    fun setShowcaseMode(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("showcase_mode_enabled", enabled).apply()
        _isShowcaseMode.value = enabled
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

    fun getGenerationOptions(): com.example.data.service.GenerationOptions {
        return com.example.data.service.GenerationOptions(
            template = _selectedTemplate.value,
            tone = _selectedTone.value,
            sections = _selectedSections.value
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

    // All projects
    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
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

    // AI Generation state
    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    // API Key Configuration status
    private val _isApiKeyConfigured = MutableStateFlow(aiService.isApiKeyConfigured())
    val isApiKeyConfigured: StateFlow<Boolean> = _isApiKeyConfigured.asStateFlow()

    private val aiContentGenerator: AiContentGenerator = GeminiAiContentGenerator()
    private var historyJob: Job? = null

    fun checkApiKeyConfig() {
        _isApiKeyConfigured.value = aiService.isApiKeyConfigured()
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
    }

    fun clearCurrentProject() {
        _currentProject.value = null
        _projectHistory.value = emptyList()
        historyJob?.cancel()
        historyJob = null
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
                repository.insertProject(project).toInt()
            } else {
                repository.updateProject(project)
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

    fun generateAiContent(contentType: GeneratedContentType, project: ProjectEntity) {
        _generationState.value = GenerationState.Loading
        viewModelScope.launch {
            try {
                val options = getGenerationOptions()
                val result = aiContentGenerator.generateContent(project, contentType, options)
                _generationState.value = GenerationState.Success(result, contentType)
            } catch (e: Exception) {
                _generationState.value = GenerationState.Error(e.localizedMessage ?: "Generation failed.")
            }
        }
    }

    fun previewPrompt(project: ProjectEntity, contentType: GeneratedContentType): String {
        val options = getGenerationOptions()
        val rawPrompt = aiContentGenerator.buildPrompt(project, contentType, options)
        
        return if (isShowcaseMode.value) {
            """
            [SHOWCASE MODE ACTIVE - DEMO SAFE PROMPT PREVIEW]
            
            You are a technical documentation expert. Write an outstanding, professional ${contentType.displayName} for the project: "${project.name}".
            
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
        return entity.copy(id = id.toInt())
    }

    fun updateGeneratedContent(entity: GeneratedContentEntity) {
        viewModelScope.launch {
            repository.updateGeneratedContent(entity)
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
                }
            }
        }
    }
}

class ProjectViewModelFactory(
    private val repository: ProjectRepository,
    private val aiService: AiService,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProjectViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            val exportService = ExportService(context.applicationContext)
            val sharedPreferences = context.applicationContext.getSharedPreferences("projectforge_prefs", Context.MODE_PRIVATE)
            val releasePackService = com.example.data.service.ReleasePackService(context.applicationContext)
            return ProjectViewModel(repository, aiService, exportService, sharedPreferences, releasePackService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
