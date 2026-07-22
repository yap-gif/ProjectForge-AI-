package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.GeneratedContentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeneratedContentDao {
    @Query("SELECT * FROM generated_contents WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun getGeneratedContentForProject(projectId: Int): Flow<List<GeneratedContentEntity>>

    @Query("SELECT * FROM generated_contents ORDER BY createdAt DESC")
    fun getAllGeneratedContents(): Flow<List<GeneratedContentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedContent(content: GeneratedContentEntity): Long

    @androidx.room.Update
    suspend fun updateGeneratedContent(content: GeneratedContentEntity)

    @Delete
    suspend fun deleteGeneratedContent(content: GeneratedContentEntity)
}
