package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.languesy.app.data.entity.TranscriptCorrectionLineEntity
import com.languesy.app.data.entity.TranscriptEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptDao {
    @Query("SELECT * FROM transcript_entries WHERE packId = :packId ORDER BY createdAt DESC")
    fun observeEntries(packId: String): Flow<List<TranscriptEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: TranscriptEntryEntity): Long

    @Query("SELECT * FROM transcript_correction_lines WHERE entryId = :entryId ORDER BY lineIndex ASC")
    fun observeLines(entryId: Long): Flow<List<TranscriptCorrectionLineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLines(lines: List<TranscriptCorrectionLineEntity>)

    @Update
    suspend fun updateLine(line: TranscriptCorrectionLineEntity)
}
