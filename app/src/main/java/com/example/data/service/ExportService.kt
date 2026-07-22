package com.example.data.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.ProjectEntity
import com.example.data.model.GeneratedContentEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExportService(private val context: Context) {

    /**
     * Sanitizes a string for use as a filename
     */
    fun sanitizeFilename(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    }

    /**
     * Generates a filename for a generated content item
     */
    fun generateContentFilename(projectName: String, contentType: String): String {
        val sanitizedProjectName = sanitizeFilename(projectName)
        val sanitizedContentType = sanitizeFilename(contentType)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        return "${sanitizedProjectName}_${sanitizedContentType}_$timestamp.md"
    }

    /**
     * Generates a filename for the full project pack
     */
    fun generateProjectPackFilename(projectName: String): String {
        val sanitizedProjectName = sanitizeFilename(projectName)
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        return "${sanitizedProjectName}_ProjectPack_$timestamp.md"
    }

    /**
     * Writes text content to a shared cache file and returns its Uri using FileProvider.
     */
    fun writeToSharedFile(filename: String, content: String): Uri? {
        return try {
            val sharedDir = File(context.cacheDir, "shared_documents")
            if (!sharedDir.exists()) {
                sharedDir.mkdirs()
            }
            val file = File(sharedDir, filename)
            file.writeText(content)
            
            val authority = "${context.packageName}.fileprovider"
            FileProvider.getUriForFile(context, authority, file)
        } catch (e: Exception) {
            e.printStackTrace()
            val errMsg = context.getString(com.example.R.string.toast_err_sharing_file, e.localizedMessage ?: "")
            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
            null
        }
    }

    /**
     * Exports content as a markdown file to the app's external files directory.
     * Returns the File object or null if failed.
     */
    fun exportToExternalFile(filename: String, content: String): File? {
        return try {
            val exportDir = context.getExternalFilesDir("Exports")
            if (exportDir != null && !exportDir.exists()) {
                exportDir.mkdirs()
            }
            val file = File(exportDir, filename)
            file.writeText(content)
            file
        } catch (e: Exception) {
            e.printStackTrace()
            val errMsg = context.getString(com.example.R.string.toast_err_exporting_file, e.localizedMessage ?: "")
            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
            null
        }
    }

    /**
     * Builds the markdown Project Pack content.
     */
    fun buildProjectPackContent(project: ProjectEntity, history: List<GeneratedContentEntity>): String {
        val name = project.name.ifBlank { "Untitled Project" }
        val desc = project.description.ifBlank { "No description provided." }
        val problem = project.problemSolved.ifBlank { "No description provided." }
        val features = project.features.ifBlank { "No features listed." }
        val tech = project.techStack.ifBlank { "No tech stack listed." }
        val challenges = project.challenges.ifBlank { "No challenges listed." }
        val fixes = project.fixes.ifBlank { "No solutions/fixes listed." }
        val testNotes = project.testNotes.ifBlank { "No test notes listed." }
        val version = project.version.ifBlank { "1.0.0" }
        val portfolioNotes = project.portfolioNotes.ifBlank { "No portfolio notes listed." }
        val status = project.status
        val lastUpdatedStr = SimpleDateFormat("MMM dd, yyyy - HH:mm", Locale.getDefault()).format(Date(project.updatedAt))

        val builder = StringBuilder()
        builder.append("# Project Pack: $name 🛠️\n\n")
        
        builder.append("## 📌 General Information & Metadata\n\n")
        builder.append("| Attribute | Detail |\n")
        builder.append("| :--- | :--- |\n")
        builder.append("| **Project Name** | $name |\n")
        builder.append("| **Status** | $status |\n")
        builder.append("| **Version** | $version |\n")
        builder.append("| **Last Updated** | $lastUpdatedStr |\n")
        builder.append("| **Tech Stack** | $tech |\n\n")

        builder.append("## 📝 Description\n")
        builder.append("$desc\n\n")

        builder.append("## 💡 Problem Solved\n")
        builder.append("$problem\n\n")

        builder.append("## ✨ Key Features\n")
        features.split(",").forEach {
            if (it.isNotBlank()) builder.append("- ${it.trim()}\n")
        }
        builder.append("\n")

        builder.append("## 🧠 Technical Challenges & Learnings\n")
        builder.append("### The Challenge\n")
        builder.append("$challenges\n\n")
        builder.append("### The Solution\n")
        builder.append("$fixes\n\n")

        builder.append("## 🔬 Testing & QA Notes\n")
        builder.append("$testNotes\n\n")

        builder.append("## 💼 Portfolio Showcase Notes\n")
        builder.append("$portfolioNotes\n\n")

        if (history.isNotEmpty()) {
            builder.append("## 📜 AI Generated Content History\n\n")
            // Sort history to show most recent first
            val sortedHistory = history.sortedByDescending { it.createdAt }
            sortedHistory.forEach { item ->
                val itemDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(item.createdAt))
                builder.append("### 📄 ${item.title} (Compiled on: $itemDate)\n\n")
                builder.append("```markdown\n")
                builder.append(item.content)
                builder.append("\n```\n\n")
            }
        }

        builder.append("---\n")
        builder.append("*Generated and compiled by ProjectForge AI*\n")
        return builder.toString()
    }

    /**
     * Triggers the Android Native Share Sheet for a given URI.
     */
    fun shareFileUri(uri: Uri, mimeType: String = "text/markdown", title: String = "Share Document") {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(com.example.R.string.toast_err_share_interface), Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Triggers the Android Native Share Sheet for raw text.
     */
    fun shareText(text: String, title: String = "Share Text") {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(com.example.R.string.toast_err_share_interface), Toast.LENGTH_LONG).show()
        }
    }
}
