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

/**
 * Offline asset loader parsing modular JSON LanguagePack assets with built-in org.json
 * (zero extra dependencies, fast compile time on GitHub Actions).
 */
object AssetPackLoader {
    private const val CHUNKS_ASSET = "packs/en_chunks_2000.json"
    private const val WAKEUP_ASSET = "packs/en_wakeup_content.json"

    private fun iconCategoryFor(category: String): String = when {
        category.contains("Work", ignoreCase = true) -> "work"
        category.contains("Time", ignoreCase = true) || category.contains("Schedule", ignoreCase = true) -> "schedule"
        category.contains("Study", ignoreCase = true) || category.contains("Learning", ignoreCase = true) -> "memory"
        category.contains("Emergency", ignoreCase = true) || category.contains("Health", ignoreCase = true) -> "warning"
        category.contains("Feeling", ignoreCase = true) -> "feeling"
        category.contains("Idiom", ignoreCase = true) || category.contains("Problem", ignoreCase = true) -> "drill"
        else -> "social"
    }

    suspend fun loadEnglishChunks2000(context: Context): List<ChunkCardEntity> = withContext(Dispatchers.IO) {
        val raw = context.assets.open(CHUNKS_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(raw)
        val result = ArrayList<ChunkCardEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val cat = obj.optString("category", "Everyday Conversation")
            result.add(
                ChunkCardEntity(
                    id = obj.getString("id"),
                    packId = "pack-en-core",
                    lessonNumber = obj.optInt("lessonNumber", 1),
                    lessonTitle = obj.optString("lessonTitle", "Lesson"),
                    category = cat,
                    level = obj.optString("level", "A1"),
                    phrase = obj.getString("phrase"),
                    contextSituation = obj.optString("contextSituation", ""),
                    stressPattern = obj.optString("stressPattern", ""),
                    consonantClusterTip = obj.optString("consonantClusterTip", ""),
                    exampleDialogue = obj.optString("exampleDialogue", ""),
                    iconCategory = iconCategoryFor(cat),
                    difficulty = when (obj.optString("level", "A1")) {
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
