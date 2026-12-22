package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.ChunkCardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChunkCardDao {
    @Query("SELECT * FROM chunk_cards WHERE packId = :packId ORDER BY lessonNumber ASC, id ASC")
    fun observeByPack(packId: String): Flow<List<ChunkCardEntity>>

    @Query("SELECT * FROM chunk_cards WHERE packId = :packId ORDER BY lessonNumber ASC, id ASC")
    suspend fun getByPack(packId: String): List<ChunkCardEntity>

    @Query("SELECT * FROM chunk_cards WHERE packId = :packId AND lessonNumber = :lessonNumber ORDER BY id ASC")
    fun observeByLesson(packId: String, lessonNumber: Int): Flow<List<ChunkCardEntity>>

    @Query("SELECT * FROM chunk_cards WHERE packId = :packId AND isDifficult = 1 ORDER BY lessonNumber ASC, id ASC")
    fun observeDifficultByPack(packId: String): Flow<List<ChunkCardEntity>>

    @Query("SELECT * FROM chunk_cards WHERE packId = :packId AND completedAt IS NOT NULL ORDER BY completedAt DESC")
    fun observeCompletedByPack(packId: String): Flow<List<ChunkCardEntity>>

    @Query("SELECT COUNT(*) FROM chunk_cards WHERE packId = :packId")
    suspend fun countByPack(packId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<ChunkCardEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(cards: List<ChunkCardEntity>)

    @Query("UPDATE chunk_cards SET isDifficult = :difficult WHERE id = :cardId")
    suspend fun setDifficult(cardId: String, difficult: Boolean)

    @Query("UPDATE chunk_cards SET completedAt = :timestamp WHERE id = :cardId")
    suspend fun markCompleted(cardId: String, timestamp: Long)
}
