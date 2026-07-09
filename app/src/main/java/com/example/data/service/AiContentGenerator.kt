package com.example.data.service

import com.example.BuildConfig
import com.example.data.model.ProjectEntity
import com.example.data.remote.Content
import com.example.data.remote.GenerateContentRequest
import com.example.data.remote.Part
import com.example.data.remote.RetrofitClient

enum class GeneratedContentType(val displayName: String) {
    GITHUB_README("GitHub README"),
    PORTFOLIO_SUMMARY("Portfolio Summary"),
    RELEASE_NOTES("Release Notes"),
    APP_STORE_DESCRIPTION("App Store Description"),
    SOCIAL_MEDIA_CAPTION("Social Media Caption"),
    DEMO_VIDEO_SCRIPT("Demo Video Script"),
    RELEASE_PACK("Release Pack")
}

data class GenerationOptions(
    val template: String = "GitHub Standard",
    val tone: String = "Professional",
    val sections: Set<String> = setOf(
        "Overview", "Problem", "Solution", "Features", "Tech Stack",
        "Architecture", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
    )
)

interface AiContentGenerator {
    suspend fun generateContent(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): String

    fun buildPrompt(
        project: ProjectEntity,
        contentType: GeneratedContentType,
        options: GenerationOptions
    ): String
}

class MockAiContentGenerator : AiContentGenerator {
    
    private fun formatSection(sectionName: String, project: ProjectEntity, tone: String, template: String): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val desc = project.description.ifBlank { "An innovative portfolio-ready application." }
        val problem = project.problemSolved.ifBlank { "The core developer experience required structuring." }
        val features = project.features.ifBlank { "Clean visual components, offline caching, modular architecture." }
        val tech = project.techStack.ifBlank { "Kotlin, Jetpack Compose, Room Database, StateFlow" }
        val challenges = project.challenges.ifBlank { "Managing network state volatility and local-remote state synchronization safely." }
        val fixes = project.fixes.ifBlank { "Implemented decoupled fallback service wrappers and asynchronous Flow streams." }
        val testNotes = project.testNotes.ifBlank { "Verified using Robolectric local JVM testing and screenshot verification tests." }
        val portfolioNotes = project.portfolioNotes.ifBlank { "Designed as a robust reference implementation showcasing clean architecture." }
        val version = project.version.ifBlank { "1.5.0" }
        val status = project.status

        val toneIntro = when (tone) {
            "Concise" -> "Direct analysis:"
            "Technical" -> "Architectural analysis & systemic deep-dive:"
            "Beginner Friendly" -> "Let's break this down simply:"
            "Product-focused" -> "Value proposition & product market fit:"
            else -> "Professional documentation details:"
        }

        return when (sectionName) {
            "Overview" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🏷️ Executive Overview\n$toneIntro This project, **$name**, is designed specifically to showcase elite engineering practices. $desc\n\n"
                    "Technical Deep Dive" -> "### 🛠️ System Overview & Paradigm\n$toneIntro **$name** serves as a high-fidelity reference implementation. $desc It demonstrates reactive UI programming, decoupled business domains, and solid local persistence.\n\n"
                    "Recruiter Friendly" -> "### 🌟 At a Glance (Overview)\n$toneIntro **$name** is a showcase-ready mobile application: $desc\n\n"
                    "Startup Pitch" -> "### 🚀 The Big Picture (Pitch Overview)\n$toneIntro Meet **$name**! $desc This innovative product targets modern developer productivity workflows directly.\n\n"
                    else -> "### 📌 Project Overview\n$toneIntro **$name** is $desc It currently operates under the **$status** stage.\n\n"
                }
            }
            "Problem" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🎯 The Challenge & Objectives\n$toneIntro *Core Problem:* $problem This creates a critical friction point in the user's daily workflow.\n\n"
                    "Technical Deep Dive" -> "### ⚡ Systemic Pain Point (The Problem)\n$toneIntro *Underlying Problem:* $problem This results in elevated computational overhead, state mismatch, and subpar user experiences under suboptimal network configurations.\n\n"
                    "Recruiter Friendly" -> "### ❓ What problem does this solve?\n$toneIntro Many professionals encounter this major challenge: $problem\n\n"
                    "Startup Pitch" -> "### 📉 Market Need (Problem Statement)\n$toneIntro *The Pain Point:* $problem Existing legacy applications fail to solve this elegantly, leaving a major gap in the market.\n\n"
                    else -> "### 💡 The Problem\n$toneIntro $problem\n\n"
                }
            }
            "Solution" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🔑 Execution Strategy (The Solution)\n$toneIntro *Strategic Solution:* $fixes By introducing these modern mechanisms, we successfully achieved all core project goals.\n\n"
                    "Technical Deep Dive" -> "### 🔧 Architectural Resolution (The Solution)\n$toneIntro *Resolution:* We implemented a highly resilient solution. $fixes This pattern effectively mitigates synchronization conflicts and provides thread-safe operations.\n\n"
                    "Recruiter Friendly" -> "### ✅ The Solution\n$toneIntro We resolved the problem by building a smart mobile app. Here is how: $fixes\n\n"
                    "Startup Pitch" -> "### 🎯 Our Value Proposition (Solution)\n$toneIntro project **$name** resolves this pain point elegantly: $fixes\n\n"
                    else -> "### 🔑 Solution\n$toneIntro $fixes\n\n"
                }
            }
            "Features" -> {
                val featureList = features.split(",").map { "- **${it.trim()}**" }.joinToString("\n")
                when (template) {
                    "Portfolio Case Study" -> "### 🔨 High-Impact Deliverables\n$toneIntro Evaluated against strict criteria, the application implements these key features:\n$featureList\n\n"
                    "Technical Deep Dive" -> "### 🔬 Core Specifications & Features\n$toneIntro Subsystems are completely decoupled. The visible features include:\n$featureList\n\n"
                    "Recruiter Friendly" -> "### ✨ Key Capabilities (What it does)\n$toneIntro Here are the exciting features that make this app stand out:\n$featureList\n\n"
                    "Startup Pitch" -> "### 💎 Product Features & Highlights\n$toneIntro High-value features built for rapid adoption:\n$featureList\n\n"
                    else -> "### ✨ Key Features\n$toneIntro\n$featureList\n\n"
                }
            }
            "Tech Stack" -> {
                val techList = tech.split(",").map { "- **${it.trim()}**" }.joinToString("\n")
                when (template) {
                    "Portfolio Case Study" -> "### 💻 Technical Infrastructure\n$toneIntro Selected to maximize maintainability and scalability, our stack consists of:\n$techList\n\n"
                    "Technical Deep Dive" -> "### 💾 Engineering Stack (Decoupled Layers)\n$toneIntro We selected industry-standard tools for maximum memory efficiency, fluid async handling, and relational caching:\n$techList\n\n"
                    "Recruiter Friendly" -> "### 🛠️ Industry Skills & Tech Stack\n$toneIntro Proudly built using top industry-standard technologies:\n$techList\n\n"
                    "Startup Pitch" -> "### 🔋 Technology Foundation\n$toneIntro Designed for rapid iteration, stability, and fast deployment cycles:\n$techList\n\n"
                    else -> "### 🛠️ Tech Stack\n$toneIntro\n$techList\n\n"
                }
            }
            "Architecture" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🏗️ Architectural Foundations\n$toneIntro Utilizing a decoupled **Model-View-ViewModel (MVVM)** pattern, business flow is fully managed through a centralized Repository layer, promoting loose coupling and solid separation of concerns.\n\n"
                    "Technical Deep Dive" -> "### 🏗️ Advanced MVVM & Local Room Scheme\n$toneIntro Implements unidirectional data flow (UDF) with Jetpack Compose. State is emitted as a Kotlin **StateFlow** within view models, while data layers communicate through thread-safe Room SQLite queries, optimizing memory footprint and disk I/O.\n\n"
                    "Recruiter Friendly" -> "### 🏗️ Professional Design Patterns\n$toneIntro Built using professional Android development standards, ensuring the code is easy to read, test, expand, and maintain.\n\n"
                    "Startup Pitch" -> "### 🏗️ Scalable System Design\n$toneIntro Designed with modular architectures that allow the app to scale fluidly as user demand grows without costly rewrites.\n\n"
                    else -> "### 🏗️ Architecture\n$toneIntro The project implements standard Model-View-ViewModel (MVVM) architecture with an offline-first repository caching system.\n\n"
                }
            }
            "Challenges" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🧠 Key Obstacles & Engineering Hurdles\n$toneIntro *Technical Challenge:* $challenges This required meticulous diagnostic profiling and state isolation.\n\n"
                    "Technical Deep Dive" -> "### ⚡ Bottlenecks & Race Conditions (Challenges)\n$toneIntro *Bottleneck:* $challenges Under high stress, this caused blocking main-thread locks and synchronization delays.\n\n"
                    "Recruiter Friendly" -> "### 💪 Toughest Challenge Faced\n$toneIntro *What we overcame:* We hit a significant technical hurdle: $challenges\n\n"
                    "Startup Pitch" -> "### 📈 Risk Mitigation (Challenges)\n$toneIntro *Product Challenge:* We identified and successfully addressed a potential friction point: $challenges\n\n"
                    else -> "### 🧠 Challenges\n$toneIntro $challenges\n\n"
                }
            }
            "Fixes" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🔧 Strategic Solutions (The Fixes)\n$toneIntro *Resolution:* $fixes This solved the bottlenecks completely and kept overall memory leak index to absolute zero.\n\n"
                    "Technical Deep Dive" -> "### 🔧 Performance Tuning & Refactoring (Fixes)\n$toneIntro *Optimization Details:* $fixes This reduced execution latency, avoided redundant operations, and guaranteed data consistency.\n\n"
                    "Recruiter Friendly" -> "### 🛠️ How we solved it\n$toneIntro *Our Solution:* We engineered a solid fix: $fixes This resulted in an exceptionally stable user experience.\n\n"
                    "Startup Pitch" -> "### 🏆 Product Success & Fixes\n$toneIntro *Resolution:* We successfully optimized this workflow: $fixes This delivers immediate value to our target users.\n\n"
                    else -> "### 🔧 Fixes\n$toneIntro $fixes\n\n"
                }
            }
            "Testing Notes" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 🔬 Quality Assurance & Testing Metrics\n$toneIntro $testNotes This ensures regressions are identified instantly before any deployment.\n\n"
                    "Technical Deep Dive" -> "### 🔬 Local JVM & Mock Verification (Testing)\n$toneIntro $testNotes Configured offline unit test assertions using standard JUnit/Robolectric frameworks to isolate business logic.\n\n"
                    "Recruiter Friendly" -> "### 🔬 Testing & Reliability\n$toneIntro $testNotes The code has been fully tested to make sure there are no unexpected crashes or bugs.\n\n"
                    "Startup Pitch" -> "### 🔬 Deployment Readiness (Testing)\n$toneIntro $testNotes Tested thoroughly to meet standard production release quality bars.\n\n"
                    else -> "### 🔬 Testing Notes\n$toneIntro $testNotes\n\n"
                }
            }
            "Version" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 📦 Distribution & Release State\n- **Current Version:** `v$version`\n- **Project Status:** $status\n- **Release Cycle:** Continuous Integration ready\n\n"
                    "Technical Deep Dive" -> "### 📦 Build Manifest Details\n- **Compile Sdk Version:** 34\n- **Target Version:** `v$version`\n- **Local Stage:** $status\n\n"
                    "Recruiter Friendly" -> "### 📦 App Version Info\n- **Active Version:** `v$version`\n- **Current Stage:** Completed & ready for showcase\n\n"
                    "Startup Pitch" -> "### 📦 Product Roadmap & Release\n- **Beta Launch Version:** `v$version`\n- **Status:** Market-ready prototype\n\n"
                    else -> "### 📦 Version\n- **Current Version:** `v$version`\n- **Status:** $status\n\n"
                }
            }
            "Portfolio Notes" -> {
                when (template) {
                    "Portfolio Case Study" -> "### 💼 Key Portfolio Takeaways\n$toneIntro $portfolioNotes This proves the ability to execute clean designs under realistic resource constraints.\n\n"
                    "Technical Deep Dive" -> "### 💼 Architectural Takeaways\n$toneIntro $portfolioNotes Demonstrates master-level comprehension of Unidirectional Data Flow, offline database indexes, and modern Android runtime environments.\n\n"
                    "Recruiter Friendly" -> "### 💼 Core Takeaways for Interviews\n$toneIntro $portfolioNotes A fantastic example of professional-grade software development that shows strong attention to detail.\n\n"
                    "Startup Pitch" -> "### 💼 Business Takeaways\n$toneIntro $portfolioNotes An excellent foundation built with high growth potential, ready for future feature iterations and market expansion.\n\n"
                    else -> "### 💼 Portfolio Notes\n$toneIntro $portfolioNotes\n\n"
                }
            }
            else -> ""
        }
    }

    override fun buildPrompt(
        project: ProjectEntity,
        contentType: GeneratedContentType,
        options: GenerationOptions
    ): String {
        return "[Local Offline Mock Mode] Prompt structure matching requested options:\n" +
                "Template Style: ${options.template}\n" +
                "Writing Tone: ${options.tone}\n" +
                "Included Sections: ${options.sections.joinToString(", ")}"
    }

    override suspend fun generateContent(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val version = project.version.ifBlank { "1.5.0" }

        return when (contentType) {
            GeneratedContentType.GITHUB_README -> {
                val activeSections = listOf(
                    "Overview", "Problem", "Solution", "Features", "Tech Stack",
                    "Architecture", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
                ).filter { it in options.sections }

                val sb = StringBuilder()
                sb.append("# $name 🛠️✨\n")
                sb.append("> **Template:** ${options.template} | **Tone:** ${options.tone}\n\n")

                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template))
                }

                sb.append("---\n*Generated and compiled by ProjectForge AI (Mock Mode)*")
                sb.toString()
            }

            GeneratedContentType.PORTFOLIO_SUMMARY -> {
                val sb = StringBuilder()
                sb.append("# Portfolio Case Study: $name 💼\n")
                sb.append("> **Case Study Style:** ${options.template} | **Tone:** ${options.tone}\n\n")
                val activeSections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Challenges", "Fixes", "Portfolio Notes").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template))
                }
                sb.append("---\n*Generated by ProjectForge AI (Mock Case Study)*")
                sb.toString()
            }

            GeneratedContentType.RELEASE_NOTES -> {
                val sb = StringBuilder()
                sb.append("# Release Notes - $name (v$version) 📦\n")
                sb.append("> **Release Template:** ${options.template} | **Tone:** ${options.tone}\n\n")
                val activeSections = listOf("Overview", "Features", "Tech Stack", "Challenges", "Fixes", "Testing Notes", "Version").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template))
                }
                sb.append("---\n*Generated by ProjectForge AI (Mock Release Notes)*")
                sb.toString()
            }

            GeneratedContentType.APP_STORE_DESCRIPTION -> {
                val sb = StringBuilder()
                sb.append("# $name - App Store Description 🌟\n")
                sb.append("> **Marketing Style:** ${options.template} | **Tone:** ${options.tone}\n\n")
                val activeSections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Version").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template))
                }
                sb.append("---\n*Generated by ProjectForge AI (Mock App Store Listing)*")
                sb.toString()
            }

            GeneratedContentType.SOCIAL_MEDIA_CAPTION -> {
                val sb = StringBuilder()
                sb.append("🚀 Launching: **$name** (v$version)!\n")
                sb.append("> **Social Style:** ${options.template} | **Tone:** ${options.tone}\n\n")
                val activeSections = listOf("Overview", "Problem", "Features", "Tech Stack", "Challenges", "Portfolio Notes").filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template))
                }
                sb.append("#SoftwareEngineering #AndroidDev #PortfolioProject #CleanCode\n")
                sb.append("---\n*Generated by ProjectForge AI (Mock Social Caption)*")
                sb.toString()
            }

            GeneratedContentType.DEMO_VIDEO_SCRIPT -> {
                val sb = StringBuilder()
                sb.append("# Demo Video Script: $name 🎬\n")
                sb.append("> **Video Style:** ${options.template} | **Tone:** ${options.tone}\n\n")
                sb.append("| Section | Description | Narrative Guide |\n")
                sb.append("| --- | --- | --- |\n")
                val activeSections = listOf("Overview", "Problem", "Solution", "Features", "Tech Stack", "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes").filter { it in options.sections }
                for (section in activeSections) {
                    val content = formatSection(section, project, options.tone, options.template)
                        .replace("\n", " ")
                        .replace("|", "\\|")
                    sb.append("| **$section** | ${options.template} Style | $content |\n")
                }
                sb.append("\n---\n*Generated by ProjectForge AI (Mock Video Script)*")
                sb.toString()
            }

            GeneratedContentType.RELEASE_PACK -> {
                val sb = StringBuilder()
                sb.append("# Release Pack: $name v$version 📦\n\n")
                sb.append("> Compiled unified Release Pack Bundle under v1.8.0 specification.\n\n")
                val activeSections = listOf(
                    "Overview", "Problem", "Solution", "Features", "Tech Stack",
                    "Challenges", "Fixes", "Testing Notes", "Version", "Portfolio Notes"
                ).filter { it in options.sections }
                for (section in activeSections) {
                    sb.append(formatSection(section, project, options.tone, options.template))
                }
                sb.append("---\n*Generated by ProjectForge AI (Unified Release Pack)*")
                sb.toString()
            }
        }
    }
}

class GeminiAiContentGenerator(
    private val fallbackGenerator: MockAiContentGenerator = MockAiContentGenerator()
) : AiContentGenerator {

    private fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }

    override fun buildPrompt(
        project: ProjectEntity,
        contentType: GeneratedContentType,
        options: GenerationOptions
    ): String {
        return buildPromptForType(contentType, project, options)
    }

    override suspend fun generateContent(
        project: ProjectEntity, 
        contentType: GeneratedContentType, 
        options: GenerationOptions
    ): String {
        if (!isApiKeyConfigured()) {
            return fallbackGenerator.generateContent(project, contentType, options)
        }

        val prompt = buildPromptForType(contentType, project, options)
        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        return try {
            val response = RetrofitClient.service.generateContent(BuildConfig.GEMINI_API_KEY, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No content generated from Gemini. Please try again."
        } catch (e: Exception) {
            // Safe fallback
            "API Connection Error: ${e.localizedMessage ?: e.message}\n\n[Fallback to Mock Content]\n\n" +
                    fallbackGenerator.generateContent(project, contentType, options)
        }
    }

    private fun buildPromptForType(
        contentType: GeneratedContentType, 
        project: ProjectEntity, 
        options: GenerationOptions
    ): String {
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
            Status: ${project.status}
        """.trimIndent()

        val generationDirectives = """
            Template Style: ${options.template}
            Selected Writing Tone: ${options.tone}
            Included Sections: ${options.sections.joinToString(", ")}
            
            Please tailor your output following these requirements:
            1. Reflect the Selected Writing Tone ("${options.tone}") in the writing style (e.g. Concise should use shorter sentences, Technical should emphasize engineering terminology, etc.).
            2. Match the Template Style ("${options.template}") to structure the presentation format.
            3. Only include content related to these requested sections: ${options.sections.joinToString(", ")}.
        """.trimIndent()

        return when (contentType) {
            GeneratedContentType.GITHUB_README -> """
                You are a technical documentation expert. Write an outstanding, professional GitHub README.md for the following project:
                $baseDetails
                
                $generationDirectives
                
                Ensure the Markdown document incorporates relevant headings for each of the specified sections.
            """.trimIndent()

            GeneratedContentType.PORTFOLIO_SUMMARY -> """
                You are a senior developer and portfolio curator. Create a compelling, professional portfolio case study summary for this project:
                $baseDetails
                
                $generationDirectives
                
                Focus on the business or user value, technical decisions, architecture, and the specific impact of the solutions implemented. Format nicely with markdown headings.
            """.trimIndent()

            GeneratedContentType.RELEASE_NOTES -> """
                You are a release manager. Generate structured, clean release notes for version ${project.version} of this project:
                $baseDetails
                
                $generationDirectives
                
                Include sections and format nicely.
            """.trimIndent()

            GeneratedContentType.APP_STORE_DESCRIPTION -> """
                You are an app store marketer. Create an engaging, copy-ready App Store / Google Play style store description for this project:
                $baseDetails
                
                $generationDirectives
                
                Keep the tone exciting yet professional.
            """.trimIndent()

            GeneratedContentType.SOCIAL_MEDIA_CAPTION -> """
                You are a tech influencer and developer advocate. Write an engaging LinkedIn / Twitter / Threads social media announcement caption for this project launch:
                $baseDetails
                
                $generationDirectives
                
                Include hashtags and stack highlights.
            """.trimIndent()

            GeneratedContentType.DEMO_VIDEO_SCRIPT -> """
                You are a developer creator. Write a highly engaging 1-2 minute walkthrough video script demonstrating this project:
                $baseDetails
                
                $generationDirectives
                
                Format as a 2-column or structured script with visual cues and narration spoken text.
            """.trimIndent()

            GeneratedContentType.RELEASE_PACK -> """
                You are a senior release engineer and product manager. Generate a comprehensive, high-quality unified Release Pack markdown document for version ${project.version} of this project:
                $baseDetails
                
                $generationDirectives
                
                Compile all sections (Overview, Problem, Solution, Features, Tech Stack, Challenges, Fixes, Testing, Portfolio Notes) into a master launch-ready package.
            """.trimIndent()
        }
    }
}
