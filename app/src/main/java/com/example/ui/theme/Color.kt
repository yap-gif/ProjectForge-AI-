package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Sophisticated Dark theme colors
val SophisticatedBackground = Color(0xFF1A1C1E)
val SophisticatedSurface = Color(0xFF232429)
val SophisticatedSurfaceVariant = Color(0xFF33485D)
val SophisticatedBorder = Color(0xFF43474E)

val TextPrimary = Color(0xFFE2E2E6)
val TextSecondary = Color(0xFFC4C6D0)
val TextTertiary = Color(0xFF8E9199)

val AccentBlueLight = Color(0xFFD1E4FF)
val OnAccentBlueDark = Color(0xFF003258)

val StatusInProgressBg = Color(0xFF3F484A)
val StatusInProgressText = Color(0xFFBFC8CA)
val StatusCompletedBg = Color(0xFF2D312E)
val StatusCompletedText = Color(0xFFB5CCBA)

// Draft & Showcase Ready Status Colors
val StatusDraftBg = Color(0xFF232429)
val StatusDraftText = Color(0xFF8E9199)
val StatusDraftBorder = Color(0xFF43474E)

val StatusShowcaseBg = Color(0xFF003258)
val StatusShowcaseText = Color(0xFFD1E4FF)
val StatusShowcaseBorder = Color(0x4DD1E4FF) // AccentBlueLight with alpha

fun getStatusColors(status: String): Triple<Color, Color, Color> {
    return when (status) {
        "Draft" -> Triple(StatusDraftBg, StatusDraftText, StatusDraftBorder)
        "In Progress" -> Triple(StatusInProgressBg, StatusInProgressText, Color.Transparent)
        "Completed" -> Triple(StatusCompletedBg, StatusCompletedText, Color.Transparent)
        "Showcase Ready" -> Triple(StatusShowcaseBg, StatusShowcaseText, StatusShowcaseBorder)
        else -> Triple(StatusDraftBg, StatusDraftText, StatusDraftBorder)
    }
}

