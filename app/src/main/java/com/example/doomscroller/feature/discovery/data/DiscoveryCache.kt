package com.example.doomscroller.feature.discovery.data

import android.content.Context
import android.content.SharedPreferences
import com.example.doomscroller.feature.discovery.domain.ContentItem
import com.example.doomscroller.feature.discovery.domain.ContentPlatform
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

interface DiscoverySavedStore {
    fun isSaved(itemId: String): Boolean
    fun toggleSave(item: ContentItem): Boolean
    fun getSavedItems(): List<ContentItem>
}

class InMemoryDiscoverySavedStore : DiscoverySavedStore {
    private val savedItemMap = ConcurrentHashMap<String, ContentItem>()

    override fun isSaved(itemId: String): Boolean = savedItemMap.containsKey(itemId)

    override fun toggleSave(item: ContentItem): Boolean {
        return if (savedItemMap.containsKey(item.id)) {
            savedItemMap.remove(item.id)
            false
        } else {
            savedItemMap[item.id] = item.copy(isSaved = true)
            true
        }
    }

    override fun getSavedItems(): List<ContentItem> = savedItemMap.values.toList()
}

class PrefsDiscoverySavedStore(context: Context) : DiscoverySavedStore {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    override fun isSaved(itemId: String): Boolean = synchronized(lock) {
        loadMapLocked().containsKey(itemId)
    }

    override fun toggleSave(item: ContentItem): Boolean = synchronized(lock) {
        val map = loadMapLocked()
        val nowSaved = if (map.containsKey(item.id)) {
            map.remove(item.id)
            false
        } else {
            map[item.id] = item.copy(isSaved = true)
            true
        }
        saveMapLocked(map)
        nowSaved
    }

    override fun getSavedItems(): List<ContentItem> = synchronized(lock) {
        loadMapLocked().values.toList()
    }

    private fun loadMapLocked(): LinkedHashMap<String, ContentItem> {
        val raw = prefs.getString(KEY_SAVED_ITEMS, null) ?: return linkedMapOf()
        val result = linkedMapOf<String, ContentItem>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                if (id.isBlank()) continue
                val platform = runCatching {
                    ContentPlatform.valueOf(obj.optString("platform", ContentPlatform.YOUTUBE.name))
                }.getOrDefault(ContentPlatform.YOUTUBE)
                result[id] = ContentItem(
                    id = id,
                    platform = platform,
                    title = obj.optString("title"),
                    creator = obj.optString("creator"),
                    url = obj.optString("url"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                    durationText = obj.optString("durationText").takeIf { it.isNotBlank() },
                    topic = obj.optString("topic"),
                    description = obj.optString("description"),
                    isSaved = true
                )
            }
        }
        return result
    }

    private fun saveMapLocked(map: Map<String, ContentItem>) {
        val array = JSONArray()
        map.values.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("platform", item.platform.name)
                    put("title", item.title)
                    put("creator", item.creator)
                    put("url", item.url)
                    put("thumbnailUrl", item.thumbnailUrl)
                    put("durationText", item.durationText.orEmpty())
                    put("topic", item.topic)
                    put("description", item.description)
                }
            )
        }
        prefs.edit().putString(KEY_SAVED_ITEMS, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "doomscroller_discovery"
        private const val KEY_SAVED_ITEMS = "saved_items_json"
    }
}

/**
 * In-memory query cache + persistent saved items store for content discovery.
 */
class DiscoveryCache(
    private val cacheTtlMillis: Long = 24 * 60 * 60 * 1000L,
    private val savedStore: DiscoverySavedStore = InMemoryDiscoverySavedStore()
) {
    private data class CacheEntry(
        val timestamp: Long,
        val result: SearchResult
    )

    private val queryCache = ConcurrentHashMap<String, CacheEntry>()

    fun get(topic: String, platform: ContentPlatform): SearchResult? {
        val key = buildKey(topic, platform)
        val entry = queryCache[key] ?: return null
        if (System.currentTimeMillis() - entry.timestamp > cacheTtlMillis) {
            queryCache.remove(key)
            return null
        }
        // Always refresh isSaved from persistent savedStore on cache hits
        return entry.result.copy(
            items = entry.result.items.map { it.copy(isSaved = isSaved(it.id)) }
        )
    }

    fun put(topic: String, platform: ContentPlatform, result: SearchResult) {
        val key = buildKey(topic, platform)
        queryCache[key] = CacheEntry(
            timestamp = System.currentTimeMillis(),
            result = result
        )
    }

    fun clear() {
        queryCache.clear()
    }

    fun isSaved(itemId: String): Boolean = savedStore.isSaved(itemId)

    fun toggleSave(item: ContentItem): Boolean = savedStore.toggleSave(item)

    fun getSavedItems(): List<ContentItem> = savedStore.getSavedItems()

    private fun buildKey(topic: String, platform: ContentPlatform): String {
        return "${platform.name}:${topic.trim().lowercase()}"
    }
}
