package com.example.data.service

import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity

object PortfolioReviewService {

    fun analyzeProjectActivity(project: ProjectEntity): String? {
        val timeDiff = System.currentTimeMillis() - project.updatedAt
        val sevenDaysMs = 7 * 24 * 60 * 60 * 1000L
        return if (timeDiff > sevenDaysMs) {
            "No recent activity detected. Review this project before publishing."
        } else {
            null
        }
    }

    fun reviewDocumentationQuality(history: List<GeneratedContentEntity>): Int {
        return if (history.isNotEmpty()) {
            history.sumOf { DocumentationQualityChecker.check(it.content).score } / history.size
        } else {
            0
        }
    }

    fun evaluateReleaseReadiness(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>,
        checklistService: ReleasePackService
    ): List<String> {
        val readinessIssues = mutableListOf<String>()
        val readmeFinalized = history.any { it.contentType == "GITHUB_README" && it.status == "Final" }
        val checklist = checklistService.getReleaseChecklist(project, history)
        val completedChecklistCount = checklist.count { it.isCompleted }
        val allChecklistCompleted = completedChecklistCount == checklist.size

        if (project.publishStatus == "Published") {
            // Already published, no issues
        } else {
            if (!readmeFinalized) {
                readinessIssues.add("Add final README before building a release pack.")
            }
            if (project.testNotes.isBlank()) {
                readinessIssues.add("Add testing notes to improve release confidence.")
            }
            if (!allChecklistCompleted) {
                readinessIssues.add("Documentation quality is strong, but release checklist is incomplete.")
            }
        }
        return readinessIssues
    }

    fun generatePortfolioInsights(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>,
        checklistService: ReleasePackService
    ): List<String> {
        val insights = mutableListOf<String>()

        val readmeFinalized = history.any { it.contentType == "GITHUB_README" && it.status == "Final" }
        val docQualityAbove80 = if (history.isNotEmpty()) {
            history.any { DocumentationQualityChecker.check(it.content).score >= 80 }
        } else false

        val checklist = checklistService.getReleaseChecklist(project, history)
        val completedChecklistCount = checklist.count { it.isCompleted }
        val allChecklistCompleted = completedChecklistCount == checklist.size

        // 1. Check if completely published
        if (project.publishStatus == "Published") {
            insights.add("🎉 This project is published! Keep its records updated as the codebase evolves.")
        } else if (allChecklistCompleted) {
            insights.add("✨ All checklist items passed! This project is ready to publish.")
        }

        // 2. Check README finalized
        if (!readmeFinalized) {
            insights.add("Add final README before building a release pack.")
        }

        // 3. Documentation quality
        val avgQuality = reviewDocumentationQuality(history)
        if (avgQuality >= 75 && !allChecklistCompleted) {
            insights.add("Documentation quality is strong, but release checklist is incomplete.")
        }

        // 4. Testing notes
        if (project.testNotes.isBlank()) {
            insights.add("Add testing notes to improve release confidence.")
        }

        // 5. Activity
        val activityIssue = analyzeProjectActivity(project)
        if (activityIssue != null) {
            insights.add(activityIssue)
        }

        // 6. Project is empty
        if (history.isEmpty()) {
            insights.add("Generate your first document template to begin outlining your system.")
        }

        // 7. General ready to publish
        if (project.publishStatus != "Published" && readmeFinalized && docQualityAbove80 && completedChecklistCount >= 6) {
            insights.add("This project is ready to publish.")
        }

        return insights.distinct().take(3)
    }

    // For backward compatibility with existing generate() calls
    fun generate(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>,
        checklistService: ReleasePackService
    ): List<String> {
        return generatePortfolioInsights(project, history, checklistService)
    }
}
