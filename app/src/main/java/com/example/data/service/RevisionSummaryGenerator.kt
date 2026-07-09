package com.example.data.service

import java.util.Locale

object RevisionSummaryGenerator {

    fun generateSummary(oldText: String, newText: String): List<String> {
        val summaries = mutableListOf<String>()

        val oldScore = DocumentationQualityChecker.check(oldText).score
        val newScore = DocumentationQualityChecker.check(newText).score

        val oldWords = countWords(oldText)
        val newWords = countWords(newText)

        // 1. Score change summary
        if (newScore > oldScore) {
            summaries.add("Increased documentation quality score from $oldScore% to $newScore%.")
        } else if (newScore < oldScore) {
            summaries.add("Adjusted content focus, changing quality score from $oldScore% to $newScore%.")
        }

        // 2. Word count summary
        val wordDiff = newWords - oldWords
        if (wordDiff > 40) {
            summaries.add("Expanded total document depth by adding $wordDiff words of detailed context.")
        } else if (wordDiff < -40) {
            summaries.add("Condensed document by removing ${-wordDiff} words of redundant or placeholder text.")
        }

        // 3. Section changes
        val oldSections = parseMarkdownSections(oldText)
        val newSections = parseMarkdownSections(newText)

        for ((key, content) in newSections) {
            val title = formatHeaderName(key)
            val oldContent = oldSections[key]
            
            if (oldContent == null) {
                if (content.isNotBlank()) {
                    summaries.add("Added a dedicated '$title' section.")
                }
            } else {
                val oldSecWords = countWords(oldContent)
                val newSecWords = countWords(content)
                val secWordDiff = newSecWords - oldSecWords
                if (secWordDiff > 25) {
                    summaries.add("Expanded and detailed the '$title' section with richer technical context.")
                } else if (secWordDiff < -25) {
                    summaries.add("Streamlined and refined the '$title' section.")
                }
            }
        }

        // Check for specific categories of additions
        val oldHasTesting = oldText.lowercase().contains("test") || oldText.lowercase().contains("verification")
        val newHasTesting = newText.lowercase().contains("test") || newText.lowercase().contains("verification")
        if (newHasTesting && !oldHasTesting) {
            summaries.add("Added essential testing and quality assurance guidelines.")
        }

        val oldHasChallenges = oldText.lowercase().contains("challenge") || oldText.lowercase().contains("obstacle")
        val newHasChallenges = newText.lowercase().contains("challenge") || newText.lowercase().contains("obstacle")
        if (newHasChallenges && !oldHasChallenges) {
            summaries.add("Documented developer obstacles and engineering challenges.")
        }

        // 4. Placeholders check
        val placeholderKeywords = listOf("[insert", "<your", "todo", "replace me", "placeholder")
        val oldHasPlaceholders = placeholderKeywords.any { oldText.lowercase().contains(it) }
        val newHasPlaceholders = placeholderKeywords.any { newText.lowercase().contains(it) }
        if (oldHasPlaceholders && !newHasPlaceholders) {
            summaries.add("Successfully cleaned up unreplaced draft placeholders and TODO markers.")
        }

        if (summaries.isEmpty()) {
            summaries.add("No significant structural or content changes detected.")
        }

        return summaries
    }

    private fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return text.split("\\s+".toRegex()).filter { it.isNotBlank() }.size
    }

    private fun formatHeaderName(rawHeader: String): String {
        return rawHeader.split(" ")
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            }
    }

    private fun parseMarkdownSections(content: String): Map<String, String> {
        val sections = mutableMapOf<String, StringBuilder>()
        var currentHeader = "Introduction"
        val lines = content.split("\n")
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("## ")) {
                currentHeader = trimmed.removePrefix("## ").trim().lowercase()
                sections[currentHeader] = StringBuilder()
            } else if (trimmed.startsWith("# ")) {
                currentHeader = trimmed.removePrefix("# ").trim().lowercase()
                sections[currentHeader] = StringBuilder()
            } else {
                sections.getOrPut(currentHeader) { StringBuilder() }.append(line).append("\n")
            }
        }
        return sections.mapValues { it.value.toString().trim() }
    }
}
