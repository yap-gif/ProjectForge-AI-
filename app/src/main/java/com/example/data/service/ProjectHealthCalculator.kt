package com.example.data.service

import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity

object ProjectHealthCalculator {

    fun calculate(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>,
        checklistService: ReleasePackService
    ): Int {
        // 1. Portfolio Readiness Status (15%)
        val readinessScore = when (project.status) {
            "Showcase Ready" -> 100
            "Completed" -> 80
            "In Progress" -> 50
            "Draft" -> 20
            else -> 20
        }

        // 2. Documentation Quality Score (20%)
        val qualityScore = if (history.isNotEmpty()) {
            val totalQuality = history.sumOf { DocumentationQualityChecker.check(it.content).score }
            totalQuality / history.size
        } else {
            0
        }

        // 3. Number of Final Documents (15%)
        val finalDocsCount = history.count { it.status == "Final" }
        val finalDocsScore = when {
            finalDocsCount >= 3 -> 100
            finalDocsCount == 2 -> 80
            finalDocsCount == 1 -> 50
            else -> 0
        }

        // 4. Release Checklist Completion (20%)
        val checklist = checklistService.getReleaseChecklist(project, history)
        val completedChecklistCount = checklist.count { it.isCompleted }
        val checklistScore = if (checklist.isNotEmpty()) {
            (completedChecklistCount * 100) / checklist.size
        } else {
            0
        }

        // 5. Publish Status (15%)
        val publishScore = when (project.publishStatus) {
            "Published" -> 100
            "Release Pack Ready" -> 80
            "Docs Ready" -> 50
            "Draft" -> 20
            else -> 20
        }

        // 6. Recent Update Activity (15%)
        val timeDiff = System.currentTimeMillis() - project.updatedAt
        val oneDayMs = 24 * 60 * 60 * 1000L
        val threeDaysMs = 3 * oneDayMs
        val sevenDaysMs = 7 * oneDayMs

        val activityScore = when {
            timeDiff < oneDayMs -> 100
            timeDiff < threeDaysMs -> 80
            timeDiff < sevenDaysMs -> 50
            else -> 20
        }

        val totalScore = (readinessScore * 0.15) +
                         (qualityScore * 0.20) +
                         (finalDocsScore * 0.15) +
                         (checklistScore * 0.20) +
                         (publishScore * 0.15) +
                         (activityScore * 0.15)

        return totalScore.toInt().coerceIn(0, 100)
    }
}
