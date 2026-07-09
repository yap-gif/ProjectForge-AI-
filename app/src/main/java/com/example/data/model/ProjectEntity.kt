package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val problemSolved: String,
    val features: String,
    val techStack: String,
    val challenges: String,
    val fixes: String,
    val testNotes: String,
    val version: String,
    val portfolioNotes: String,
    val status: String = "Draft",
    val publishStatus: String = "Draft",
    val checklistItems: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
