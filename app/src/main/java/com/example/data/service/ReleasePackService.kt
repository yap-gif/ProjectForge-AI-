package com.example.data.service

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ReleaseChecklistItem(
    val id: String,
    val title: String,
    val description: String,
    val isCompleted: Boolean,
    val isAutomatic: Boolean
)

class ReleasePackService(private val context: Context) {

    private val mockGenerator = MockAiContentGenerator()

    /**
     * Requirement 3: Evaluates release readiness checklist items dynamically and integrates user selection
     */
    fun getReleaseChecklist(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>
    ): List<ReleaseChecklistItem> {
        val userChecked = project.checklistItems.split(",").filter { it.isNotBlank() }.toSet()

        val readmeFinalized = history.any { it.contentType == "GITHUB_README" && it.status == "Final" }
        val releaseNotesFinalized = history.any { it.contentType == "RELEASE_NOTES" && it.status == "Final" }
        val changelogGenerated = history.any { it.contentType == "RELEASE_NOTES" && it.title.contains("Changelog", ignoreCase = true) }
        val finalDocsSelected = history.any { it.status == "Final" }
        
        val docQualityAbove80 = if (history.isNotEmpty()) {
            history.any { DocumentationQualityChecker.check(it.content).score >= 80 }
        } else false

        return listOf(
            ReleaseChecklistItem(
                id = "readme_finalized",
                title = "README Finalized",
                description = "At least one GitHub README draft is marked as 'Final'.",
                isCompleted = readmeFinalized,
                isAutomatic = true
            ),
            ReleaseChecklistItem(
                id = "release_notes_finalized",
                title = "Release Notes Finalized",
                description = "At least one Release Notes draft is marked as 'Final'.",
                isCompleted = releaseNotesFinalized,
                isAutomatic = true
            ),
            ReleaseChecklistItem(
                id = "changelog_generated",
                title = "Changelog Generated",
                description = "Offline Changelog has been successfully compiled.",
                isCompleted = changelogGenerated,
                isAutomatic = true
            ),
            ReleaseChecklistItem(
                id = "final_docs_selected",
                title = "Final Documents Selected",
                description = "Showcase-ready files have been promoted to 'Final' state.",
                isCompleted = finalDocsSelected,
                isAutomatic = true
            ),
            ReleaseChecklistItem(
                id = "doc_quality_above_80",
                title = "Documentation Quality > 80%",
                description = "At least one finalized document scores above 80% on the quality scale.",
                isCompleted = docQualityAbove80,
                isAutomatic = true
            ),
            ReleaseChecklistItem(
                id = "export_tested",
                title = "Export Tested",
                description = "Verified markdown compiles cleanly to app exports.",
                isCompleted = userChecked.contains("export_tested"),
                isAutomatic = false
            ),
            ReleaseChecklistItem(
                id = "share_tested",
                title = "Share Tested",
                description = "Validated FileProvider file sharing works natively.",
                isCompleted = userChecked.contains("share_tested"),
                isAutomatic = false
            ),
            ReleaseChecklistItem(
                id = "no_sensitive_info",
                title = "No Sensitive Info Exposed",
                description = "Verified no raw passwords, keys, or personal paths are hardcoded.",
                isCompleted = userChecked.contains("no_sensitive_info"),
                isAutomatic = false
            ),
            ReleaseChecklistItem(
                id = "showcase_mode_verified",
                title = "Showcase Mode Verified",
                description = "Enabled Showcase Mode to safely sanitize live demonstration metrics.",
                isCompleted = userChecked.contains("showcase_mode_verified"),
                isAutomatic = false
            )
        )
    }

    /**
     * Requirement 1: Compiles complete Release Pack Markdown document
     */
    fun compileReleasePack(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>
    ): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val status = project.status
        val pubStatus = project.publishStatus
        val version = project.version.ifBlank { "1.0.0" }
        val desc = project.description.ifBlank { "No description provided." }
        val problem = project.problemSolved.ifBlank { "No problem statement specified." }
        val features = project.features.ifBlank { "No features listed." }
        val tech = project.techStack.ifBlank { "No tech stack defined." }
        val challenges = project.challenges.ifBlank { "No challenges specified." }
        val fixes = project.fixes.ifBlank { "No fixes provided." }
        val testNotes = project.testNotes.ifBlank { "No testing notes." }
        val portfolioNotes = project.portfolioNotes.ifBlank { "No portfolio notes." }
        val dateStr = SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault()).format(Date())

        val sb = StringBuilder()
        sb.append("# 📦 Complete Project Release Pack: $name\n\n")
        sb.append("> **Compiled:** $dateStr | **Version:** $version\n\n")

        sb.append("## 📌 General Information & Status\n")
        sb.append("| Metric | Value |\n")
        sb.append("| :--- | :--- |\n")
        sb.append("| **Project Name** | $name |\n")
        sb.append("| **Project Status** | $status |\n")
        sb.append("| **Publish Status** | $pubStatus |\n")
        sb.append("| **Active Version** | v$version |\n")
        sb.append("| **Tech Stack** | $tech |\n\n")

        sb.append("## 📝 Description & Target Problem\n")
        sb.append("### Project Description\n$desc\n\n")
        sb.append("### Problem Solved\n$problem\n\n")

        sb.append("## ✨ System Features & Capabilities\n")
        features.split(",").forEach {
            if (it.isNotBlank()) sb.append("- **${it.trim()}**\n")
        }
        sb.append("\n")

        sb.append("## 🧠 Engineering Log & Resolutions\n")
        sb.append("### Major Challenge\n$challenges\n\n")
        sb.append("### Architectural Solution\n$fixes\n\n")

        sb.append("## 🔬 Verification & Portfolio Alignment\n")
        sb.append("### Testing and QA Notes\n$testNotes\n\n")
        sb.append("### Portfolio Focus & Recruiter Strategy\n$portfolioNotes\n\n")

        // Final documents section
        sb.append("## 📁 Final Documentation Set\n")
        val finalDocs = history.filter { it.status == "Final" }
        if (finalDocs.isEmpty()) {
            sb.append("*No documents have been promoted to the Final state yet.*\n\n")
        } else {
            finalDocs.forEach { doc ->
                sb.append("### 📄 ${doc.title} (${doc.contentType.replace("_", " ")})\n")
                sb.append("```markdown\n")
                sb.append(doc.content)
                sb.append("\n```\n\n")
            }
        }

        // Changelog section
        sb.append("## 🚀 Changelog & Release History\n")
        val changelogDoc = history.find { it.contentType == "RELEASE_NOTES" && it.title.contains("Changelog", ignoreCase = true) }
        if (changelogDoc != null) {
            sb.append(changelogDoc.content)
            sb.append("\n\n")
        } else {
            sb.append("### Local Autogenerated Changelog Summary\n")
            sb.append(LocalChangelogGenerator.generate(project, history))
            sb.append("\n\n")
        }

        // Documentation quality summary
        sb.append("## 📊 Documentation Quality & Health Summary\n")
        if (history.isEmpty()) {
            sb.append("*No active documentation records found to measure quality metrics.*\n\n")
        } else {
            sb.append("| Document Title | Type | Quality Score | Alignment Status |\n")
            sb.append("| :--- | :--- | :--- | :--- |\n")
            var totalScore = 0
            history.forEach { doc ->
                val result = DocumentationQualityChecker.check(doc.content)
                totalScore += result.score
                val alignment = when {
                    result.score >= 80 -> "🟢 Highly Aligned (Excellent)"
                    result.score >= 60 -> "🟡 Moderately Aligned"
                    else -> "🔴 Action Required (Draft)"
                }
                sb.append("| ${doc.title} | ${doc.contentType} | ${result.score}% | $alignment |\n")
            }
            val avgScore = totalScore / history.size
            sb.append("\n**Average Project Quality Score:** $avgScore% ")
            sb.append(if (avgScore >= 80) "🟢 (Release Ready)" else "🟡 (Needs Expansion)")
            sb.append("\n\n")
        }

        sb.append("## 📜 Historical Documentation Registry\n")
        if (history.isEmpty()) {
            sb.append("*History empty.*\n\n")
        } else {
            history.sortedByDescending { it.createdAt }.forEach { item ->
                val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(item.createdAt))
                sb.append("- **${item.title}** (`${item.contentType}`) • *Status:* ${item.status} • *Date:* $date\n")
            }
            sb.append("\n")
        }

        sb.append("---\n")
        sb.append("*Generated & compiled offline via ProjectForge AI Release Pack Builder*\n")
        return sb.toString()
    }

    /**
     * Requirement 2: Compiles multiple documents and packages them into a ZIP archive
     */
    suspend fun exportReleaseBundleZip(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>
    ): File? {
        return try {
            val bundleDir = File(context.cacheDir, "release_packs")
            if (!bundleDir.exists()) {
                bundleDir.mkdirs()
            }
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
            val sanitizedProjectName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val zipFile = File(bundleDir, "${sanitizedProjectName}_ReleaseBundle_$timestamp.zip")

            // Gather highlights
            val highlights = history.filter { it.status == "Final" }.map { "Polished ${it.title}" }

            // 1. README.md
            val readmeContent = history.find { it.contentType == "GITHUB_README" && it.status == "Final" }?.content
                ?: history.find { it.contentType == "GITHUB_README" }?.content
                ?: mockGenerator.generateContentRaw(project, GeneratedContentType.GITHUB_README, GenerationOptions())

            // 2. RELEASE_NOTES.md
            val releaseNotesContent = history.find { it.contentType == "RELEASE_NOTES" && it.status == "Final" }?.content
                ?: history.find { it.contentType == "RELEASE_NOTES" }?.content
                ?: mockGenerator.generateContentRaw(project, GeneratedContentType.RELEASE_NOTES, GenerationOptions())

            // 3. CHANGELOG.md
            val changelogContent = history.find { it.contentType == "RELEASE_NOTES" && it.title.contains("Changelog", ignoreCase = true) }?.content
                ?: LocalChangelogGenerator.generate(project, history)

            // 4. PORTFOLIO_CASE_STUDY.md
            val portfolioContent = history.find { it.contentType == "PORTFOLIO_SUMMARY" && it.status == "Final" }?.content
                ?: history.find { it.contentType == "PORTFOLIO_SUMMARY" }?.content
                ?: mockGenerator.generateContentRaw(project, GeneratedContentType.PORTFOLIO_SUMMARY, GenerationOptions())

            // 5. DEMO_SCRIPT.md
            val demoScriptContent = history.find { it.contentType == "DEMO_VIDEO_SCRIPT" && it.status == "Final" }?.content
                ?: history.find { it.contentType == "DEMO_VIDEO_SCRIPT" }?.content
                ?: mockGenerator.generateContentRaw(project, GeneratedContentType.DEMO_VIDEO_SCRIPT, GenerationOptions())

            // 6. SOCIAL_POST.md
            val linkedinPost = SocialPostGenerator.generateLinkedInPost(project, highlights)
            val githubCaption = SocialPostGenerator.generateGitHubReleaseCaption(project, highlights)
            val instagramCaption = SocialPostGenerator.generateInstagramCaption(project)
            val shortPortfolio = SocialPostGenerator.generateShortPortfolioSummary(project)
            val socialPostContent = """
# 📱 Social Post Marketing Kit: ${project.name}

This marketing kit contains pre-formatted social updates compiled offline to showcase your engineering milestones.

---

## 💼 LinkedIn Announcement Post
```markdown
$linkedinPost
```

---

## 📦 GitHub Release Caption
```markdown
$githubCaption
```

---

## 📸 Instagram Caption & Hashtags
```markdown
$instagramCaption
```

---

## 👔 Interview Portfolio Brief
```markdown
$shortPortfolio
```
            """.trimIndent()

            // 7. PROJECT_SUMMARY.md
            val summaryContent = """
# 📋 Project Summary: ${project.name} (v${project.version})

### 📝 Core Overview
${project.description.ifBlank { "No description specified." }}

### 💡 Problem Solved
${project.problemSolved.ifBlank { "No problem specified." }}

### ✨ Key Features Implemented
${project.features.split(",").joinToString("\n") { "- ${it.trim()}" }}

### 🛠️ Technology Stack
${project.techStack.split(",").joinToString("\n") { "- ${it.trim()}" }}

### 🧠 Major Challenges & Solutions
- **Hurdle:** ${project.challenges.ifBlank { "None." }}
- **Remediation:** ${project.fixes.ifBlank { "None." }}

---
*Generated by ProjectForge AI Release Pack Studio.*
            """.trimIndent()

            // 8. QA_CHECKLIST.md
            val checklist = getReleaseChecklist(project, history)
            val qaChecklistSb = StringBuilder()
            qaChecklistSb.append("# ⚖️ QA Release Readiness Checklist: ${project.name}\n\n")
            qaChecklistSb.append("| Check | Readiness Criteria | Status | Type |\n")
            qaChecklistSb.append("| :--- | :--- | :--- | :--- |\n")
            checklist.forEach { item ->
                val statusText = if (item.isCompleted) "✅ Passed" else "❌ Pending"
                val typeText = if (item.isAutomatic) "Auto-Evaluated" else "Manual Verify"
                qaChecklistSb.append("| **${item.title}** | ${item.description} | $statusText | $typeText |\n")
            }
            qaChecklistSb.append("\n---\n*Compiled on ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}*")
            val qaChecklistContent = qaChecklistSb.toString()

            // Package into ZIP
            val filesMap = mapOf(
                "README.md" to readmeContent,
                "RELEASE_NOTES.md" to releaseNotesContent,
                "CHANGELOG.md" to changelogContent,
                "PORTFOLIO_CASE_STUDY.md" to portfolioContent,
                "DEMO_SCRIPT.md" to demoScriptContent,
                "SOCIAL_POST.md" to socialPostContent,
                "PROJECT_SUMMARY.md" to summaryContent,
                "QA_CHECKLIST.md" to qaChecklistContent
            )

            ZipOutputStream(FileOutputStream(zipFile)).use { zipOut ->
                filesMap.forEach { (filename, content) ->
                    val zipEntry = ZipEntry(filename)
                    zipOut.putNextEntry(zipEntry)
                    zipOut.write(content.toByteArray(Charsets.UTF_8))
                    zipOut.closeEntry()
                }
            }

            zipFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Obtains FileProvider Uri for sharing
     */
    fun getShareUri(file: File): Uri? {
        return try {
            val authority = "${context.packageName}.fileprovider"
            FileProvider.getUriForFile(context, authority, file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
