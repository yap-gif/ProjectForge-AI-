package com.example.data.service

object PrivacySanitizer {
    private val emailRegex = "[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\\.[a-zA-Z0-9-]+".toRegex()
    
    // Matches standard windows paths or Unix/Android local directories
    private val pathRegex = ("(?i)(?:[a-zA-Z]:\\\\|/)(?:data/user|Users|home|var|usr|etc|bin|opt|lib|tmp|private|sdcard|storage)[/\\\\][\\w/\\\\\\s.\\-]+?\\b").toRegex()
    
    // API keys, secrets, tokens, passwords, credentials
    private val sensitiveWordsRegex = "(?i)\\b(?:api[_-]?key|secret|password|token|auth[_-]?key|credential)\\b\\s*[:=]\\s*\"?[a-zA-Z0-9_\\-+=]{8,}\"?".toRegex()

    fun sanitizeText(text: String): String {
        if (text.isBlank()) return text
        var sanitized = text
        sanitized = emailRegex.replace(sanitized, "[REDACTED_EMAIL]")
        sanitized = pathRegex.replace(sanitized, "[REDACTED_PATH]")
        sanitized = sensitiveWordsRegex.replace(sanitized, "[REDACTED_SECRET]")
        return sanitized
    }
}
