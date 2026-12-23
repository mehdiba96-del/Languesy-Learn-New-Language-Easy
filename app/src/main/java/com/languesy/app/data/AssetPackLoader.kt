package com.languesy.app.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.languesy.app.data.entity.ChunkCardEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Immutable
data class WakeUpScript(
    val id: String,
    val packId: String,
    val title: String,
    val category: String,
    val durationMinutes: Int,
    val script: String
)

@Immutable
data class CoreWordEntry(
    val word: String,
    val lessonNumber: Int,
    val list: String,
    val domain: String,
    val level: String,
    val rank: Int,
    val sfi: Double,
    val sentenceId: String,
    val source: String,
    val example: String
)

/**
 * Offline asset loader parsing modular JSON LanguagePack assets with built-in org.json
 * (zero extra dependencies, fast compile time on GitHub Actions).
 *
 * v4.0 loads the open-corpus English pack (Tatoeba CC BY 2.0 FR + NGSL/NGSL-S/NAWL CC BY-SA 4.0):
 * - packs/en_chunks_2000.json  (3,770 deduplicated real sentences across 377 lessons, 10/lesson)
 * - packs/en_core_words.json   (3,770 prioritized target core words, 10/lesson)
 * - packs/en_wakeup_content.json (20 passive-listening wake-up scripts)
 */
object AssetPackLoader {
    private const val CHUNKS_ASSET = "packs/en_chunks_2000.json"
    private const val CORE_WORDS_ASSET = "packs/en_core_words.json"
    private const val WAKEUP_ASSET = "packs/en_wakeup_content.json"

    private fun iconCategoryFor(category: String): String = when {
        category.contains("Academic", ignoreCase = true) || category.contains("NAWL", ignoreCase = true) -> "memory"
        category.contains("Spoken", ignoreCase = true) || category.contains("NGSL-S", ignoreCase = true) -> "social"
        category.contains("General", ignoreCase = true) || category.contains("NGSL", ignoreCase = true) -> "drill"
        category.contains("Work", ignoreCase = true) -> "work"
        category.contains("Time", ignoreCase = true) || category.contains("Schedule", ignoreCase = true) -> "schedule"
        category.contains("Emergency", ignoreCase = true) || category.contains("Health", ignoreCase = true) -> "warning"
        category.contains("Feeling", ignoreCase = true) -> "feeling"
        else -> "social"
    }

    suspend fun loadEnglishChunks2000(context: Context): List<ChunkCardEntity> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(CHUNKS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<ChunkCardEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val cat = obj.optString("category", "General Core (NGSL)")
            val lvl = obj.optString("level", "A1")
            result.add(
                ChunkCardEntity(
                    id = obj.getString("id"),
                    packId = obj.optString("packId", "pack-en-core"),
                    lessonNumber = obj.optInt("lessonNumber", 1),
                    lessonTitle = obj.optString("lessonTitle", "Lesson"),
                    category = cat,
                    level = lvl,
                    phrase = obj.getString("phrase"),
                    contextSituation = obj.optString("contextSituation", ""),
                    stressPattern = obj.optString("stressPattern", ""),
                    consonantClusterTip = obj.optString("consonantClusterTip", ""),
                    exampleDialogue = obj.optString("exampleDialogue", ""),
                    iconCategory = iconCategoryFor(cat),
                    difficulty = when (lvl) {
                        "A1" -> 1
                        "A2" -> 1
                        "B1" -> 2
                        "B2" -> 2
                        else -> 3
                    }
                )
            )
        }
        result
    }

    suspend fun loadCoreWords(context: Context): List<CoreWordEntry> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(CORE_WORDS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<CoreWordEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                CoreWordEntry(
                    word = obj.getString("word"),
                    lessonNumber = obj.optInt("lessonNumber", 1),
                    list = obj.optString("list", "NGSL"),
                    domain = obj.optString("domain", "General"),
                    level = obj.optString("level", "B1"),
                    rank = obj.optInt("rank", 0),
                    sfi = obj.optDouble("sfi", 0.0),
                    sentenceId = obj.optString("sentenceId", ""),
                    source = obj.optString("source", ""),
                    example = obj.optString("example", "")
                )
            )
        }
        result
    }

    suspend fun loadWakeUpScripts(context: Context): List<WakeUpScript> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(WAKEUP_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<WakeUpScript>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                WakeUpScript(
                    id = obj.getString("id"),
                    packId = obj.optString("packId", "pack-en-core"),
                    title = obj.getString("title"),
                    category = obj.optString("category", "Reflection"),
                    durationMinutes = obj.optInt("durationMinutes", 1),
                    script = obj.getString("script")
                )
            )
        }
        result
    }
}
