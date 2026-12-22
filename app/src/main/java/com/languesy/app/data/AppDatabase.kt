package com.languesy.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.languesy.app.data.dao.ChunkCardDao
import com.languesy.app.data.dao.FsrsStateDao
import com.languesy.app.data.dao.LanguagePackDao
import com.languesy.app.data.dao.MistakeLogDao
import com.languesy.app.data.dao.SpeakingTopicDao
import com.languesy.app.data.dao.TimerScheduleDao
import com.languesy.app.data.dao.VoiceNoteDao
import com.languesy.app.data.entity.ChunkCardEntity
import com.languesy.app.data.entity.FsrsStateEntity
import com.languesy.app.data.entity.LanguagePackEntity
import com.languesy.app.data.entity.MistakeLogEntity
import com.languesy.app.data.entity.SpeakingTopicEntity
import com.languesy.app.data.entity.TimerScheduleEntity
import com.languesy.app.data.entity.VoiceNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        LanguagePackEntity::class,
        ChunkCardEntity::class,
        FsrsStateEntity::class,
        VoiceNoteEntity::class,
        SpeakingTopicEntity::class,
        MistakeLogEntity::class,
        TimerScheduleEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun languagePackDao(): LanguagePackDao
    abstract fun chunkCardDao(): ChunkCardDao
    abstract fun fsrsStateDao(): FsrsStateDao
    abstract fun voiceNoteDao(): VoiceNoteDao
    abstract fun speakingTopicDao(): SpeakingTopicDao
    abstract fun mistakeLogDao(): MistakeLogDao
    abstract fun timerScheduleDao(): TimerScheduleDao

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (languagePackDao().count() == 0) {
            languagePackDao().insertAll(SeedData.packs)
        }
        val activePack = "pack-en-core"
        if (chunkCardDao().countByPack(activePack) == 0) {
            val cards = SeedData.englishChunks
            chunkCardDao().insertAll(cards)
            val now = System.currentTimeMillis()
            val states = cards.map { card ->
                FsrsStateEntity(
                    cardId = card.id,
                    stability = 0.0,
                    difficulty = 5.0,
                    elapsedDays = 0,
                    scheduledDays = 0,
                    reps = 0,
                    lapses = 0,
                    state = 0,
                    dueTimestamp = now,
                    lastReview = null
                )
            }
            fsrsStateDao().insertAll(states)
        }
        if (speakingTopicDao().countByPack(activePack) == 0) {
            speakingTopicDao().insertAll(SeedData.englishSpeakingTopics)
        }
        if (timerScheduleDao().getMain() == null) {
            timerScheduleDao().upsert(TimerScheduleEntity(id = 1, hour = 7, minute = 0, enabled = false))
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "languesy_offline.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
