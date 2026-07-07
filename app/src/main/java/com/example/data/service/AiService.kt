package com.example.data.service

import com.example.BuildConfig
import com.example.data.model.ProjectEntity
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.Part
import com.example.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ContentType(val displayName: String) {
    README("GitHub README Draft"),
    PORTFOLIO_SUMMARY("Portfolio Summary"),
    RELEASE_NOTES("Release Notes"),
    APP_STORE("App Store Description"),
    SOCIAL_MEDIA("Social Media Caption"),
    VIDEO_SCRIPT("Demo Video Script")
}

class AiService {

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }

    suspend fun generateContent(contentType: ContentType, project: ProjectEntity): String = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            return@withContext generateMockContent(contentType, project)
        }

        val prompt = buildPromptForType(contentType, project)
        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "No content generated. Please try again."
        } catch (e: Exception) {
            "API Connection Error: ${e.localizedMessage ?: e.message}\n\n[Fallback to local generation]\n\n" + 
                generateMockContent(contentType, project)
        }
    }

    private fun buildPromptForType(contentType: ContentType, project: ProjectEntity): String {
        val baseDetails = """
            Project Name: ${project.name}
            Description: ${project.description}
            Problem Solved: ${project.problemSolved}
            Main Features: ${project.features}
            Tech Stack: ${project.techStack}
            Challenges faced: ${project.challenges}
            Fixes/Solutions: ${project.fixes}
            Test Result Notes: ${project.testNotes}
            Release Version: ${project.version}
            Portfolio Notes: ${project.portfolioNotes}
        """.trimIndent()

        return when (contentType) {
            ContentType.README -> """
                You are a technical documentation expert. Write an outstanding, professional GitHub README.md for the following project:
                $baseDetails
                
                Use professional markdown. Include sections like Project Overview, Problem & Solution, Key Features, Tech Stack, Challenges & Learnings, and Setup/Installation instructions.
            """.trimIndent()

            ContentType.PORTFOLIO_SUMMARY -> """
                You are a senior developer and portfolio curator. Create a compelling, professional portfolio case study summary for this project:
                $baseDetails
                
                Focus on the business or user value, technical decisions, architecture, and the specific impact of the solutions implemented. Format nicely with markdown headings.
            """.trimIndent()

            ContentType.RELEASE_NOTES -> """
                You are a release manager. Generate structured, clean release notes for version ${project.version} of this project:
                $baseDetails
                
                Include sections: "What's New in ${project.version}", "Bugs Fixed & Challenges Resolved", and "Future Roadmap/Test Notes". Format nicely.
            """.trimIndent()

            ContentType.APP_STORE -> """
                You are an app store marketer. Create an engaging, copy-ready App Store / Google Play style store description for this project:
                $baseDetails
                
                Include a catchy hook, brief summary, value propositions, bulleted key features, and a tech highlight list. Keep the tone exciting yet professional.
            """.trimIndent()

            ContentType.SOCIAL_MEDIA -> """
                You are a tech influencer and developer advocate. Write an engaging LinkedIn / Twitter / Threads social media announcement caption for this project launch:
                $baseDetails
                
                Include an attention-grabbing opener, highlights of what was built, tech stack emojis, and clean, relevant hashtags. Keep it developer-focused and motivating.
            """.trimIndent()

            ContentType.VIDEO_SCRIPT -> """
                You are a developer creator. Write a highly engaging 1-2 minute walkthrough video script demonstrating this project:
                $baseDetails
                
                Format as a 2-column or structured script with [VISUAL/ACTION] cues and the actual [SPOKEN TEXT] to read aloud. Focus on demonstrating the problem, then the solution/features, and concluding with version/release.
            """.trimIndent()
        }
    }

    private fun generateMockContent(contentType: ContentType, project: ProjectEntity): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val desc = project.description.ifBlank { "No description provided." }
        val tech = project.techStack.ifBlank { "Kotlin, Jetpack Compose" }
        val problem = project.problemSolved.ifBlank { "No problem description specified." }
        val features = project.features.ifBlank { "Custom UI, responsive layout." }
        val version = project.version.ifBlank { "1.0.0" }
        val challenges = project.challenges.ifBlank { "Optimizing local storage performance." }
        val fixes = project.fixes.ifBlank { "Implemented indexing and local cache mechanisms." }

        return when (contentType) {
            ContentType.README -> """
                # $name 🚀
                
                $desc
                
                ## 💡 The Problem
                $problem
                
                ## 🛠️ Tech Stack
                ${tech.split(",").joinToString("\n") { "- ${it.trim()}" }}
                
                ## ✨ Key Features
                ${features.split(",").joinToString("\n") { "- ${it.trim()}" }}
                
                ## 🧠 Challenges & Learnings
                **Challenge:** $challenges
                
                **Solution:** $fixes
                
                ## ⚙️ Installation
                ```bash
                # Clone the repository
                git clone https://github.com/developer/$name.git
                
                # Navigate to the directory
                cd $name
                
                # Run build tasks
                ./gradlew assembleDebug
                ```
                
                ---
                *Generated locally by ProjectForge AI (Mock Mode)*
            """.trimIndent()

            ContentType.PORTFOLIO_SUMMARY -> """
                # Case Study: $name
                
                ### 🏷️ Executive Summary
                $desc
                
                ### 🎯 Objectives & Problem Statement
                *The Core Challenge:* $problem
                
                ### 💻 Technical Architecture & Strategy
                The application was built leveraging **$tech** to solve the primary challenges of scaling, offline accessibility, and state fidelity.
                
                ### 🔨 Key Features Implemented
                ${features.split(",").joinToString("\n") { "- **${it.trim()}**: Built to streamline workflow operations." }}
                
                ### 🔬 Engineering Hardships & Solutions
                * **Challenge Encountered:** $challenges
                * **Strategic Resolution:** $fixes
                
                ### 📊 Key Takeaways & Portfolio Highlights
                - Standardized modular patterns for future scalability.
                - Demonstrated ownership of complex problem-solving.
                
                ---
                *Generated locally by ProjectForge AI (Mock Mode)*
            """.trimIndent()

            ContentType.RELEASE_NOTES -> """
                # Release Notes - Version $version 📦
                
                We are proud to announce the release of **$name (v$version)**! This update focuses on stability, responsive layout behaviors, and feature parity.
                
                ## 🚀 What's New
                ${features.split(",").joinToString("\n") { "- **New Feature**: ${it.trim()}" }}
                
                ## 🔧 Bug Fixes & Refactoring
                - **Resolved:** Resolved issue involving: $challenges.
                - **Fix details:** $fixes.
                
                ## 📋 Testing & Quality Assurance Notes
                ${project.testNotes.ifBlank { "All test cases passing locally. Robolectric and instrumentation suites evaluated." }}
                
                ---
                *Generated locally by ProjectForge AI (Mock Mode)*
            """.trimIndent()

            ContentType.APP_STORE -> """
                # $name - Next Gen Showcase
                
                ### 🌟 Elevate Your Portfolio Experience
                $desc
                
                Are you ready to experience the future of showcase engineering? **$name** addresses standard development pain points by delivering a robust interface built with the modern stack: **$tech**.
                
                ### 🔥 Features You'll Love:
                ${features.split(",").joinToString("\n") { "- ✅ **${it.trim()}**" }}
                
                ### 🎯 Why Download?
                - **Solves real issues:** Directly addresses the challenge: "$problem".
                - **Optimized for speed:** Fully localized storage, low latency.
                - **Beautiful execution:** Pure Material 3 design, eye-safe themes.
                
                *Designed with ❤️ for developers.*
                
                ---
                *Generated locally by ProjectForge AI (Mock Mode)*
            """.trimIndent()

            ContentType.SOCIAL_MEDIA -> """
                🚀 Excited to share my latest project launch: **$name** (v$version)!
                
                $desc
                
                💡 **The Problem:** 
                "$problem"
                
                🛠️ **The Stack:** 
                ${tech.split(",").joinToString(" | ") { "#${it.trim().replace(" ", "")}" }}
                
                ✨ **What I Built:**
                ${features.split(",").take(3).joinToString("\n") { "• ${it.trim()}" }}
                
                Check it out and let me know your thoughts! 👇
                
                #WebDevelopment #AndroidDev #SoftwareEngineering #PortfolioProject #CleanCode #IndieHacker #DeveloperCommunity
                
                ---
                *Generated locally by ProjectForge AI (Mock Mode)*
            """.trimIndent()

            ContentType.VIDEO_SCRIPT -> """
                # Video Demonstration Script: $name
                **Target Duration:** 60-90 seconds
                
                | Time | Visual / Action | Spoken Text / Narration |
                | --- | --- | --- |
                | **0:00** | *Show a neat dashboard screen on an Android device.* | "Hey everyone! Today I want to show you my latest project called **$name**." |
                | **0:15** | *Pan to a screen highlighting the core problem.* | "I built this specifically because of a common challenge: **$problem**." |
                | **0:30** | *Tap through the main features live in the app.* | "To solve this, I leveraged **$tech**. Here are some of the main features in action, including: **$features**." |
                | **0:50** | *Zoom in on a complex section or challenge resolution.* | "One of the toughest challenges was **$challenges**, which I solved by **$fixes**." |
                | **1:10** | *Show the settings or summary page.* | "The project is currently at version **$version**. You can check out more details in my portfolio notes." |
                | **1:20** | *Outro and call to action.* | "Thanks for watching! Check out the GitHub repository, and let me know what you think!" |
                
                ---
                *Generated locally by ProjectForge AI (Mock Mode)*
            """.trimIndent()
        }
    }
}
