package com.example.data.service

import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LocalChangelogGenerator {
    fun generate(
        project: ProjectEntity,
        history: List<GeneratedContentEntity>
    ): String {
        val sb = StringBuilder()
        sb.append("# 🚀 ${project.name.ifBlank { "Project" }} - Changelog & Release Summary\n\n")
        sb.append("## 📌 Version **${project.version.ifBlank { "1.0.0" }}**\n\n")
        
        sb.append("### ✨ Key Features & Capabilities\n")
        if (project.features.isNotBlank()) {
            project.features.split(",").forEach {
                if (it.isNotBlank()) {
                    sb.append("- ${it.trim()}\n")
                }
            }
        } else {
            sb.append("- Initial core features implemented.\n")
        }
        sb.append("\n")

        sb.append("### 🧠 Engineering Challenges & Resolutions\n")
        if (project.challenges.isNotBlank() || project.fixes.isNotBlank()) {
            if (project.challenges.isNotBlank()) {
                sb.append("**Obstacle encountered:** ${project.challenges.trim()}\n\n")
            }
            if (project.fixes.isNotBlank()) {
                sb.append("**Engineering resolution:** ${project.fixes.trim()}\n\n")
            }
        } else {
            sb.append("- Refactored and optimized project architecture.\n")
        }
        sb.append("\n")

        sb.append("### 🔬 Testing & Verification Status\n")
        if (project.testNotes.isNotBlank()) {
            sb.append("${project.testNotes.trim()}\n")
        } else {
            sb.append("- Tested and verified through automated test suites.\n")
        }
        sb.append("\n")

        val finalDocs = history.filter { it.status == "Final" }
        sb.append("### 📄 Approved Final Documents\n")
        if (finalDocs.isNotEmpty()) {
            finalDocs.forEach { doc ->
                val displayType = doc.contentType.replace("_", " ")
                    .split(" ")
                    .joinToString(" ") { word ->
                        word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                    }
                sb.append("- **${doc.title}** ($displayType) - Verified Quality Score: ${DocumentationQualityChecker.check(doc.content).score}%\n")
            }
        } else {
            sb.append("- No documents marked as Final yet.\n")
        }
        sb.append("\n")

        sb.append("### 📜 Generation Revision History\n")
        if (history.isNotEmpty()) {
            history.take(10).forEach { doc ->
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(doc.createdAt))
                sb.append("- `$dateStr` - ${doc.title} [${doc.status}]\n")
            }
        } else {
            sb.append("- No generation history recorded.\n")
        }

        return sb.toString()
    }
}
