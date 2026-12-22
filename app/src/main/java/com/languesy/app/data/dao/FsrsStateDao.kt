package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.FsrsStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FsrsStateDao {
    @Query("SELECT * FROM fsrs_states")
    fun observeAll(): Flow<List<FsrsStateEntity>>

    @Query("SELECT * FROM fsrs_states WHERE cardId = :cardId LIMIT 1")
    suspend fun getByCardId(cardId: String): FsrsStateEntity?

    @Query("SELECT * FROM fsrs_states WHERE dueTimestamp <= :nowMs ORDER BY dueTimestamp ASC")
    suspend fun getDueStates(nowMs: Long): List<FsrsStateEntity>

    @Query(
        """
        SELECT COUNT(*) FROM fsrs_states s
        INNER JOIN chunk_cards c ON c.id = s.cardId
        WHERE c.packId = :packId AND s.dueTimestamp <= :nowMs
        """
    )
    fun observeDueCount(packId: String, nowMs: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM fsrs_states s
        INNER JOIN chunk_cards c ON c.id = s.cardId
        WHERE c.packId = :packId AND s.dueTimestamp <= :nowMs
        """
    )
    suspend fun getDueCount(packId: String, nowMs: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: FsrsStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(states: List<FsrsStateEntity>)
}
