package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.SpeakingTopicEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeakingTopicDao {
    @Query("SELECT * FROM speaking_topics WHERE packId = :packId ORDER BY id ASC")
    fun observeByPack(packId: String): Flow<List<SpeakingTopicEntity>>

    @Query("SELECT * FROM speaking_topics WHERE packId = :packId ORDER BY id ASC")
    suspend fun getByPack(packId: String): List<SpeakingTopicEntity>

    @Query("SELECT COUNT(*) FROM speaking_topics WHERE packId = :packId")
    suspend fun countByPack(packId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(topics: List<SpeakingTopicEntity>)
}
