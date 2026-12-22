package com.languesy.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.languesy.app.data.entity.LanguagePackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LanguagePackDao {
    @Query("SELECT * FROM language_packs ORDER BY isActive DESC, isAvailable DESC, displayName ASC")
    fun observeAll(): Flow<List<LanguagePackEntity>>

    @Query("SELECT * FROM language_packs WHERE isAvailable = 1")
    suspend fun getAvailable(): List<LanguagePackEntity>

    @Query("SELECT * FROM language_packs WHERE packId = :packId LIMIT 1")
    suspend fun getById(packId: String): LanguagePackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(packs: List<LanguagePackEntity>)

    @Query("UPDATE language_packs SET isActive = (packId = :packId)")
    suspend fun setActivePack(packId: String)

    @Query("SELECT COUNT(*) FROM language_packs")
    suspend fun count(): Int
}
