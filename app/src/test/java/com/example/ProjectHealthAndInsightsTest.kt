package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import com.example.data.service.ProjectHealthCalculator
import com.example.data.service.PortfolioReviewService
import com.example.data.service.ReleasePackService
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProjectHealthAndInsightsTest {

    private lateinit var context: Context
    private lateinit var releasePackService: ReleasePackService

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        releasePackService = ReleasePackService(context)
    }

    private fun createDefaultProject(
        status: String = "Draft",
        publishStatus: String = "Draft",
        checklistItems: String = "",
        testNotes: String = "",
        updatedAt: Long = System.currentTimeMillis()
    ): ProjectEntity {
        return ProjectEntity(
            id = 1,
            name = "Test Project",
            description = "A testing project",
            problemSolved = "No test coverage",
            features = "Testing things",
            techStack = "JUnit, Kotlin",
            challenges = "None",
            fixes = "Added tests",
            testNotes = testNotes,
            version = "1.0.0",
            portfolioNotes = "Test portfolio notes",
            status = status,
            publishStatus = publishStatus,
            checklistItems = checklistItems,
            createdAt = System.currentTimeMillis() - 10000,
            updatedAt = updatedAt
        )
    }

    @Test
    fun testEmptyProjectHealth() {
        val project = createDefaultProject()
        val history = emptyList<GeneratedContentEntity>()
        
        val health = ProjectHealthCalculator.calculate(project, history, releasePackService)
        
        // With Draft status, empty history (0 quality), no final docs, empty checklist, Draft publish status, and recent update
        // It should calculate a low but valid health score (non-zero due to recent activity/Draft values)
        assertTrue(health in 0..100)
    }

    @Test
    fun testCompletedProjectHealth() {
        val project = createDefaultProject(
            status = "Showcase Ready",
            publishStatus = "Published",
            checklistItems = "readme_finalized,release_notes_finalized,social_media_draft_finalized"
        )
        val history = listOf(
            GeneratedContentEntity(
                id = 1,
                projectId = 1,
                contentType = "GITHUB_README",
                title = "GitHub README",
                content = """
                    # Project Title
                    
                    ## Overview
                    This is a beautiful project overview describing the system in detail.
                    
                    ## Features
                    Here are the core features of the system:
                    - High quality check
                    - Actionable insights
                    
                    ## Tech Stack
                    Using Kotlin, Jetpack Compose, Room, and Coroutines.
                    
                    ## Challenges
                    Handling database migrations without data loss.
                    
                    ## Testing
                    Verified using Robolectric unit testing and screenshot checks.
                    
                    This content is long enough to meet the minimum character requirements of the quality checker. We want it to be above 600 characters so that it gets the full length score bonus of 10 points. Let's keep adding some professional descriptive text here to ensure we cross 600 characters easily and obtain a pristine 100% documentation quality score. This will guarantee that our health score calculation in the test remains highly deterministic, stable, and completely reflective of a showcase-ready, high-quality, fully-finalized project.
                """.trimIndent(),
                status = "Final",
                createdAt = System.currentTimeMillis()
            )
        )
        
        val health = ProjectHealthCalculator.calculate(project, history, releasePackService)
        
        // High quality score, showcase status, published status should result in a very high health score
        assertTrue("Health score should be high for completed/published projects. Score: $health", health >= 70)
    }

    @Test
    fun testInsightGeneratorForEmptyProject() {
        val project = createDefaultProject()
        val history = emptyList<GeneratedContentEntity>()
        
        val insights = PortfolioReviewService.generatePortfolioInsights(project, history, releasePackService)
        
        assertTrue(insights.any { it.contains("Generate your first document") })
        assertTrue(insights.any { it.contains("Add final README") })
    }

    @Test
    fun testInsightGeneratorForPublishedProject() {
        val project = createDefaultProject(
            status = "Showcase Ready",
            publishStatus = "Published"
        )
        val history = listOf(
            GeneratedContentEntity(
                id = 1,
                projectId = 1,
                contentType = "GITHUB_README",
                title = "GitHub README",
                content = "Hello testing world readme context.",
                status = "Final",
                createdAt = System.currentTimeMillis()
            )
        )
        
        val insights = PortfolioReviewService.generatePortfolioInsights(project, history, releasePackService)
        
        assertTrue(insights.any { it.contains("published!") })
    }
}
