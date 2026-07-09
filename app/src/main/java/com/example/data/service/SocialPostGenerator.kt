package com.example.data.service

import com.example.data.model.ProjectEntity

object SocialPostGenerator {

    fun generateLinkedInPost(project: ProjectEntity, highlights: List<String>): String {
        val name = project.name.ifBlank { "My Project" }
        val desc = project.description.ifBlank { "An innovative new software application." }
        val tech = project.techStack.ifBlank { "Modern technologies" }
        val version = project.version.ifBlank { "1.0.0" }
        
        val bulletHighlights = if (highlights.isNotEmpty()) {
            highlights.take(4).joinToString("\n") { "🔹 $it" }
        } else {
            "🔹 Streamlined architecture & offline support\n🔹 Enhanced developer workspace tools\n🔹 Polished Material 3 user interface"
        }

        return """
🚀 Proud to announce the official release of **$name (v$version)**!

$desc

Key Highlights:
$bulletHighlights

🛠️ Built with a modern technical stack:
${tech.split(",").joinToString(" | ") { "#${it.trim().replace(" ", "")}" }}

This project represents a major milestone in engineering-led documentation and showcase quality. Check out the GitHub repository or reach out to chat about the system architecture!

#SoftwareEngineering #AndroidDev #PortfolioProject #CleanCode #Kotlin #JetpackCompose #MVVM #IndieHacker #DeveloperShowcase
        """.trimIndent()
    }

    fun generateGitHubReleaseCaption(project: ProjectEntity, highlights: List<String>): String {
        val name = project.name.ifBlank { "Project" }
        val version = project.version.ifBlank { "1.0.0" }
        val fixes = project.fixes.ifBlank { "Performance refactoring and bug fixes." }

        val bulletHighlights = if (highlights.isNotEmpty()) {
            highlights.joinToString("\n") { "- $it" }
        } else {
            "- Full production release build\n- Automated documentation validation checks\n- Decoupled interface-based service architecture"
        }

        return """
## 📦 Release v$version - Core Production Launch

We are excited to ship version `$version` of **$name**! This release bundles all essential showcase-ready assets, verified local unit tests, and polished visual styles.

### ⚡ What's Changed
$bulletHighlights

### 🔧 Fixes & Refactoring
- $fixes

---
*Verify files or check the local release bundle for detailed checklist items and QA matrices.*
        """.trimIndent()
    }

    fun generateInstagramCaption(project: ProjectEntity): String {
        val name = project.name.ifBlank { "My App" }
        val version = project.version.ifBlank { "1.0.0" }
        val tech = project.techStack.ifBlank { "Kotlin" }

        return """
🚀 $name (v$version) is LIVE! 🚀

Drafted, compiled, and finalized entirely offline. This project showcases premium Material 3 designs, fluid gestures, and advanced Kotlin StateFlow architectures.

Tech Stack Emojis:
📱 Kotlin + Jetpack Compose
🗄️ Room Local SQLite Cache
📡 Decoupled Service Fallbacks

Swipe to see the interactive Diff Studio and Quality Checker! Let me know what you think in the comments below! 👇

#coding #devlife #androiddeveloper #jetpackcompose #kotlin #uidesign #programmer #appdevelopment #portfolio #showcase #indiedev #developer
        """.trimIndent()
    }

    fun generateShortPortfolioSummary(project: ProjectEntity): String {
        val name = project.name.ifBlank { "Project" }
        val desc = project.description.ifBlank { "An innovative portfolio-ready application." }
        val problem = project.problemSolved.ifBlank { "Standard representation hurdles." }
        val tech = project.techStack.ifBlank { "Kotlin, Compose" }
        val fixes = project.fixes.ifBlank { "Designed responsive UI components." }

        return """
### 💼 Portfolio Summary: $name

**Problem Addressed:** 
$problem

**Strategic Solution:** 
$fixes

**Aesthetic & Architecture:**
Built leveraging **$tech** under a clean MVVM structure. $desc

**Key Takeaway:**
Demonstrates production-level engineering execution, rigorous testing benchmarks, and dynamic Material 3 design systems.
        """.trimIndent()
    }
}
