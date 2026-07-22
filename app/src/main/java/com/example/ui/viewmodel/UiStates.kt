package com.example.ui.viewmodel

import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import com.example.data.model.ActivityLogEntity
import com.example.data.service.ReleaseChecklistItem

// 1. DashboardUiState
data class DashboardUiState(
    val isLoading: Boolean = false,
    val projects: List<ProjectEntity> = emptyList(),
    val allGeneratedContents: List<GeneratedContentEntity> = emptyList(),
    val searchQueries: String = "",
    val selectedFilter: String = "All Projects",
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val isEmpty: Boolean get() = projects.isEmpty()
}

// 2. ProjectDetailUiState
data class ProjectDetailUiState(
    val isLoading: Boolean = false,
    val project: ProjectEntity? = null,
    val history: List<GeneratedContentEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList(),
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val isEmpty: Boolean get() = project == null
}

// 3. GenerateContentUiState
data class GenerateContentUiState(
    val isLoading: Boolean = false,
    val project: ProjectEntity? = null,
    val generatedText: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val selectedTemplate: String = "GitHub Standard",
    val selectedTone: String = "Professional",
    val selectedSections: Set<String> = emptySet()
)

// 4. ReleasePackUiState
data class ReleasePackUiState(
    val isLoading: Boolean = false,
    val releaseChecklist: List<ReleaseChecklistItem> = emptyList(),
    val publishStatus: String = "Draft",
    val errorMessage: String? = null,
    val successMessage: String? = null
)

// 5. SettingsUiState
data class SettingsUiState(
    val isShowcaseModeEnabled: Boolean = false,
    val isApiKeyConfigured: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)
