package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.HighlightedChunkEntity
import com.languesy.app.data.entity.ImportedTextEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContentImportDao {
    @Query("SELECT * FROM imported_texts WHERE packId = :packId ORDER BY createdAt DESC")
    fun observeTexts(packId: String): Flow<List<ImportedTextEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertText(entity: ImportedTextEntity): Long

    @Query("DELETE FROM imported_texts WHERE id = :textId")
    suspend fun deleteText(textId: Long)

    @Query("SELECT * FROM highlighted_chunks WHERE importedTextId = :textId ORDER BY startIndex ASC")
    fun observeHighlights(textId: Long): Flow<List<HighlightedChunkEntity>>

    @Query("SELECT * FROM highlighted_chunks WHERE packId = :packId ORDER BY createdAt DESC")
    fun observeAllHighlights(packId: String): Flow<List<HighlightedChunkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(entity: HighlightedChunkEntity): Long

    @Query("UPDATE highlighted_chunks SET linkedCardId = :cardId WHERE id = :highlightId")
    suspend fun linkCard(highlightId: Long, cardId: String)

    @Query("DELETE FROM highlighted_chunks WHERE importedTextId = :textId")
    suspend fun deleteHighlightsForText(textId: Long)
}
