package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.VoiceAnalysisEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VoiceAnalysisDao {
    @Query("SELECT * FROM voice_analyses")
    fun observeAll(): Flow<List<VoiceAnalysisEntity>>

    @Query("SELECT * FROM voice_analyses WHERE voiceNoteId = :voiceNoteId LIMIT 1")
    suspend fun getByVoiceNoteId(voiceNoteId: Long): VoiceAnalysisEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(analysis: VoiceAnalysisEntity)
}
