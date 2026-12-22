package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.MistakeLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MistakeLogDao {
    @Query("SELECT * FROM mistake_logs WHERE packId = :packId ORDER BY createdAt DESC")
    fun observeByPack(packId: String): Flow<List<MistakeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: MistakeLogEntity): Long
}
