package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.VoiceNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceNoteDao {
    @Query("SELECT * FROM voice_notes WHERE cardId = :cardId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestForCard(cardId: String): VoiceNoteEntity?

    @Query("SELECT * FROM voice_notes WHERE cardId = :cardId ORDER BY createdAt DESC")
    fun observeForCard(cardId: String): Flow<List<VoiceNoteEntity>>

    @Query("SELECT * FROM voice_notes WHERE type = :type ORDER BY createdAt DESC")
    fun observeByType(type: String): Flow<List<VoiceNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: VoiceNoteEntity): Long

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}
