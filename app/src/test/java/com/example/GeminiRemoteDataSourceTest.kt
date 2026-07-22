package com.example

import com.example.data.model.ProjectEntity
import com.example.data.remote.Candidate
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.GenerateContentResponse
import com.example.data.remote.GeminiRemoteDataSource
import com.example.data.remote.Part
import com.example.data.service.GeminiAiContentGenerator
import com.example.data.service.GeneratedContentType
import com.example.data.service.GenerationOptions
import com.example.data.service.MockAiContentGenerator
import com.example.data.service.GenerationResult
import com.example.data.service.GenerationError
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class GeminiRemoteDataSourceTest {

    private val testProject = ProjectEntity(
        id = 1,
        name = "Test Project",
        description = "A description",
        problemSolved = "None",
        features = "None",
        techStack = "Kotlin",
        challenges = "None",
        fixes = "None",
        testNotes = "None",
        version = "1.0",
        portfolioNotes = "None",
        status = "In Progress",
        createdAt = System.currentTimeMillis()
    )

    class MockGeminiRemoteDataSource(
        private val mockResponse: GenerateContentResponse?,
        private val shouldThrow: Boolean = false
    ) : GeminiRemoteDataSource {
        var lastRequest: GenerateContentRequest? = null

        override suspend fun generateContent(apiKey: String, request: GenerateContentRequest): GenerateContentResponse {
            if (shouldThrow) {
                throw Exception("Simulated network error")
            }
            lastRequest = request
            return mockResponse ?: GenerateContentResponse(null)
        }
    }

    @Test
    fun testGeminiContentGenerator_remoteSuccess() = runBlocking {
        val mockResponse = GenerateContentResponse(
            candidates = listOf(
                Candidate(
                    content = Content(
                        parts = listOf(Part(text = "Hello from remote Gemini!"))
                    )
                )
            )
        )
        val mockDataSource = MockGeminiRemoteDataSource(mockResponse)
        val generator = GeminiAiContentGenerator(
            isConsentAccepted = { true },
            remoteDataSource = mockDataSource,
            isApiKeyConfigured = { true }
        )

        val result = generator.generateContent(
            project = testProject,
            contentType = GeneratedContentType.GITHUB_README,
            options = GenerationOptions()
        )

        assertTrue(result is GenerationResult.Success)
        assertEquals("Hello from remote Gemini!", (result as GenerationResult.Success).content)
        assertTrue(mockDataSource.lastRequest != null)
    }

    @Test
    fun testGeminiContentGenerator_offlineFallbackOnException() = runBlocking {
        val mockDataSource = MockGeminiRemoteDataSource(mockResponse = null, shouldThrow = true)
        val generator = GeminiAiContentGenerator(
            isConsentAccepted = { true },
            remoteDataSource = mockDataSource,
            isApiKeyConfigured = { true }
        )

        val result = generator.generateContent(
            project = testProject,
            contentType = GeneratedContentType.GITHUB_README,
            options = GenerationOptions()
        )

        assertTrue(result is GenerationResult.OfflineFallback)
        val content = (result as GenerationResult.OfflineFallback).content
        assertTrue(content.contains("Test Project"))
    }

    @Test
    fun testGeminiContentGenerator_forceOfflineMode() = runBlocking {
        val mockResponse = GenerateContentResponse(
            candidates = listOf(Candidate(content = Content(parts = listOf(Part(text = "Should not see this")))))
        )
        val mockDataSource = MockGeminiRemoteDataSource(mockResponse)
        val generator = GeminiAiContentGenerator(
            isConsentAccepted = { true },
            remoteDataSource = mockDataSource,
            isApiKeyConfigured = { true }
        )

        val result = generator.generateContent(
            project = testProject,
            contentType = GeneratedContentType.GITHUB_README,
            options = GenerationOptions(generationMode = com.example.data.service.GenerationMode.OFFLINE)
        )

        assertTrue(result is GenerationResult.Success)
        val content = (result as GenerationResult.Success).content
        assertEquals(com.example.data.service.GenerationSource.OFFLINE_TEMPLATE, (result as GenerationResult.Success).source)
        assertTrue(content.contains("Test Project") && !content.contains("Should not see this"))
        assertTrue(mockDataSource.lastRequest == null)
    }

    @Test
    fun testGeminiContentGenerator_remoteGeminiWithNoConsent() = runBlocking {
        val mockDataSource = MockGeminiRemoteDataSource(mockResponse = null)
        val generator = GeminiAiContentGenerator(
            isConsentAccepted = { false },
            remoteDataSource = mockDataSource,
            isApiKeyConfigured = { true }
        )

        val result = generator.generateContent(
            project = testProject,
            contentType = GeneratedContentType.GITHUB_README,
            options = GenerationOptions(generationMode = com.example.data.service.GenerationMode.REMOTE_GEMINI)
        )

        assertTrue(result is GenerationResult.OfflineFallback)
        assertEquals(com.example.data.service.GenerationError.CONSENT_REQUIRED, (result as GenerationResult.OfflineFallback).error)
    }
}
