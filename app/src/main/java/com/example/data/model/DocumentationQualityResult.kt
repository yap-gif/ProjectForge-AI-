package com.example.data.model

data class DocumentationQualityResult(
    val score: Int,
    val strengths: List<String>,
    val suggestions: List<String>,
    val warnings: List<String>
)
