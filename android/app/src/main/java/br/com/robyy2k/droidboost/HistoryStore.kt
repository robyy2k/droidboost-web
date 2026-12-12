package br.com.robyy2k.droidboost

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Histórico de otimizações em arquivo interno (history.json), máx. 50 registros. */
object HistoryStore {
    private const val FILE_NAME = "history.json"

    data class Entry(
        val atMillis: Long,
        val profile: String,
        val removed: Int,
        val restricted: Int,
        val cacheFreedMB: Double,
        val spaceGainMB: Double
    )

    @Synchronized
    fun load(context: Context): List<Entry> {
        return try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Entry(
                    atMillis = o.optLong("at"),
                    profile = o.optString("profile"),
                    removed = o.optInt("removed"),
                    restricted = o.optInt("restricted"),
                    cacheFreedMB = o.optDouble("cacheFreedMB", 0.0),
                    spaceGainMB = o.optDouble("spaceGainMB", 0.0)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun add(context: Context, entry: Entry) {
        try {
            val updated = (listOf(entry) + load(context)).take(50)
            val arr = JSONArray()
            for (e in updated) {
                arr.put(
                    JSONObject()
                        .put("at", e.atMillis)
                        .put("profile", e.profile)
                        .put("removed", e.removed)
                        .put("restricted", e.restricted)
                        .put("cacheFreedMB", e.cacheFreedMB)
                        .put("spaceGainMB", e.spaceGainMB)
                )
            }
            File(context.filesDir, FILE_NAME).writeText(arr.toString())
        } catch (e: Exception) {
            // histórico é acessório: nunca quebra a otimização
        }
    }

    @Synchronized
    fun clear(context: Context) {
        try {
            File(context.filesDir, FILE_NAME).delete()
        } catch (e: Exception) {
            // ignore
        }
    }
}
