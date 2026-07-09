package com.example.data.service

import com.example.data.model.DocumentationQualityResult

object DocumentationQualityChecker {

    fun check(content: String): DocumentationQualityResult {
        if (content.isBlank()) {
            return DocumentationQualityResult(
                score = 0,
                strengths = emptyList(),
                suggestions = listOf("Please generate content first."),
                warnings = listOf("Empty content.")
            )
        }

        var score = 0
        val strengths = mutableListOf<String>()
        val suggestions = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 1. Has clear title
        val hasTitle = content.contains("# ") || content.trimStart().startsWith("#")
        if (hasTitle) {
            score += 15
            strengths.add("Has a clear H1 document title.")
        } else {
            suggestions.add("Add a main H1 title at the beginning (e.g., # Project Title).")
        }

        // Helper regex matching case-insensitive headings
        val headingRegex = """^##\s+(.*)$""".toRegex(RegexOption.MULTILINE)
        val headings = headingRegex.findAll(content).map { it.groupValues[1].trim().lowercase() }.toList()

        // 2. Has problem or overview
        val hasOverview = headings.any { 
            it.contains("overview") || it.contains("problem") || it.contains("summary") || it.contains("objective") 
        }
        if (hasOverview) {
            score += 15
            strengths.add("Includes context via an Overview or Problem section.")
        } else {
            suggestions.add("Include a dedicated Overview or Problem description section.")
        }

        // 3. Has solution or features
        val hasSolution = headings.any { 
            it.contains("solution") || it.contains("feature") 
        }
        if (hasSolution) {
            score += 15
            strengths.add("Highlights core features or system solutions.")
        } else {
            suggestions.add("Include a features or solution summary to list implemented capabilities.")
        }

        // 4. Has tech stack
        val hasTechStack = headings.any { 
            it.contains("tech") || it.contains("technology") || it.contains("stack") || it.contains("architecture")
        }
        if (hasTechStack) {
            score += 15
            strengths.add("Documents the technologies and architecture stack.")
        } else {
            suggestions.add("Specify the technical stack or architecture overview.")
        }

        // 5. Has challenges or fixes
        val hasChallenges = headings.any { 
            it.contains("challenge") || it.contains("fix") || it.contains("resolution") || it.contains("hurdle")
        }
        if (hasChallenges) {
            score += 15
            strengths.add("Illustrates technical engineering challenges and resolutions.")
        } else {
            suggestions.add("Detail the technical challenges and fixes to prove engineering problem-solving.")
        }

        // 6. Has testing notes
        val hasTesting = headings.any { 
            it.contains("test") || it.contains("testing") || it.contains("verification")
        }
        if (hasTesting) {
            score += 15
            strengths.add("Documents verification plans or testing notes.")
        } else {
            suggestions.add("Add a testing or validation section to detail how your work was verified.")
        }

        // 7. Length check
        if (content.length > 600) {
            score += 10
            strengths.add("Document has strong coverage and sufficient detail.")
        } else if (content.length > 250) {
            score += 5
            strengths.add("Document has moderate length.")
            suggestions.add("Elaborate on core sections to provide richer technical context.")
        } else {
            suggestions.add("Expand the text significantly to build a professional portfolio pack.")
            warnings.add("Document is too brief and may fail recruiter screening.")
        }

        // 8. Placeholder check
        val placeholderKeywords = listOf("[insert", "<your", "todo", "replace me", "placeholder")
        val contentLower = content.lowercase()
        val hasPlaceholders = placeholderKeywords.any { contentLower.contains(it) }
        if (!hasPlaceholders) {
            score += 10
            strengths.add("Clean of unreplaced templates or TODO placeholders.")
        } else {
            warnings.add("Contains template placeholders (e.g., '[Insert]', '<Your>', 'TODO'). Ensure you replace these before export.")
        }

        return DocumentationQualityResult(
            score = score.coerceIn(0, 100),
            strengths = strengths,
            suggestions = suggestions,
            warnings = warnings
        )
    }
}
