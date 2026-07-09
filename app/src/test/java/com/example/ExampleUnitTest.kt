package com.example

import com.example.data.service.SimpleDiffUtils
import com.example.data.service.DiffType
import com.example.data.service.RevisionSummaryGenerator
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testSimpleDiffUtils_identicalTexts() {
    val text = "Hello\nWorld"
    val diff = SimpleDiffUtils.generateDiff(text, text)
    assertEquals(2, diff.size)
    assertTrue(diff.all { it.type == DiffType.UNCHANGED })
  }

  @Test
  fun testSimpleDiffUtils_additionsAndDeletions() {
    val older = "Hello\nKotlin\nWorld"
    val newer = "Hello\nCompose\nWorld\nRocks"
    val diff = SimpleDiffUtils.generateDiff(older, newer)
    
    val added = diff.filter { it.type == DiffType.ADDED }
    val removed = diff.filter { it.type == DiffType.REMOVED }
    
    assertEquals(2, added.size)
    assertEquals("Compose", added[0].text)
    assertEquals("Rocks", added[1].text)
    
    assertEquals(1, removed.size)
    assertEquals("Kotlin", removed[0].text)
  }

  @Test
  fun testRevisionSummaryGenerator() {
    val older = "This is a draft readme file with TODO items."
    val newer = "This is a completed readme file explaining custom themes."
    val summary = RevisionSummaryGenerator.generateSummary(older, newer)
    
    assertTrue(summary.isNotEmpty())
    assertTrue(summary.any { it.contains("TODO") || it.contains("placeholder") || it.contains("expanded") || it.contains("polished") })
  }

  @Test
  fun testSocialPostGenerator() {
    val project = com.example.data.model.ProjectEntity(
        id = 1,
        name = "ProjectForge AI",
        description = "A native Android documentation workspace.",
        problemSolved = "Representing complex architecture in a portfolio is hard.",
        features = "Release Pack Studio, Diff, Timeline",
        techStack = "Kotlin, Compose, Room",
        challenges = "Room migrations can cause crashes.",
        fixes = "Used custom migration paths and unit tested with Robolectric.",
        testNotes = "Verified offline mode using unit tests.",
        version = "1.8.0",
        portfolioNotes = "A showcase app built to demonstrate professional craft.",
        status = "Showcase Ready",
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )
    val linkedin = com.example.data.service.SocialPostGenerator.generateLinkedInPost(project, listOf("Release Pack Studio and Checklist", "Robust Offline-first architecture"))
    assertTrue(linkedin.contains("ProjectForge AI"))
    assertTrue(linkedin.contains("1.8.0"))
    assertTrue(linkedin.contains("Release Pack Studio and Checklist"))

    val portfolio = com.example.data.service.SocialPostGenerator.generateShortPortfolioSummary(project)
    assertTrue(portfolio.contains("ProjectForge AI"))
    assertTrue(portfolio.contains("Representing complex architecture"))
  }
}
