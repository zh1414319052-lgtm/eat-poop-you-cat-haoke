package dev.develsinthedetails.eatpoopyoucat.utilities

import android.util.LruCache
import dev.develsinthedetails.eatpoopyoucat.data.Line
import kotlinx.serialization.json.Json

/**
 * Thread-safe bounded cache for GZIP-compressed vector drawings so LazyGrid/LazyColumn scrolling
 * and typing recompositions never repeatedly decompress/parse drawings on the main thread.
 */
object DrawingDecodeCache {
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = object : LruCache<Int, List<Line>>(64) {}

    private fun cacheKey(bytes: ByteArray): Int {
        var key = bytes.size * 31
        key = 31 * key + bytes.contentHashCode()
        return key
    }

    fun getOrNull(bytes: ByteArray?): List<Line>? {
        if (bytes == null || bytes.isEmpty()) return emptyList()
        return synchronized(cache) {
            cache.get(cacheKey(bytes))
        }
    }

    fun decode(bytes: ByteArray?): List<Line> {
        if (bytes == null || bytes.isEmpty()) return emptyList()
        val key = cacheKey(bytes)
        synchronized(cache) {
            cache.get(key)?.let { return it }
        }
        val decoded = try {
            json.decodeFromString<List<Line>>(Gzip.decompressToString(bytes))
        } catch (_: Exception) {
            emptyList()
        }
        synchronized(cache) {
            cache.put(key, decoded)
        }
        return decoded
    }
}
