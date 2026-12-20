package dev.develsinthedetails.eatpoopyoucat.utilities

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

enum class PartyStamp(val key: String) {
    SPOT_ON("spot_on"),
    HILARIOUS("hilarious"),
    SOUL_ARTIST("soul_artist"),
    PLOT_TWIST("plot_twist");

    companion object {
        fun fromKey(key: String): PartyStamp? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
private data class PartyExtrasData(
    val entryStamps: Map<String, List<String>> = emptyMap(),
    val gameRosters: Map<String, List<String>> = emptyMap(),
)

/**
 * Lightweight local JSON persistence for party stamps/awards and preset per-game player rosters.
 * Keeps Room schema v3 and upstream .json.gz backup format 100% backward-compatible.
 */
object PartyExtrasStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private var storageFile: File? = null
    private var currentData = PartyExtrasData()

    private val _stampsFlow = MutableStateFlow<Map<String, Set<PartyStamp>>>(emptyMap())
    val stampsFlow: StateFlow<Map<String, Set<PartyStamp>>> = _stampsFlow.asStateFlow()

    fun init(context: Context) {
        val file = File(context.applicationContext.filesDir, "party_extras.json")
        synchronized(lock) {
            if (storageFile == file) return
            storageFile = file
        }
        scope.launch {
            loadFromDisk(file)
        }
    }

    private fun loadFromDisk(file: File) {
        if (!file.exists()) return
        val parsed = runCatching {
            json.decodeFromString<PartyExtrasData>(file.readText(Charsets.UTF_8))
        }.getOrNull() ?: return
        synchronized(lock) {
            currentData = parsed
            publishStampsLocked()
        }
    }

    private fun publishStampsLocked() {
        _stampsFlow.value = currentData.entryStamps.mapValues { (_, keys) ->
            keys.mapNotNull { PartyStamp.fromKey(it) }.toSet()
        }
    }

    private fun persistAsync() {
        val snapshot: PartyExtrasData
        val target: File
        synchronized(lock) {
            snapshot = currentData
            target = storageFile ?: return
        }
        scope.launch {
            runCatching {
                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    fun getStamps(entryId: String): Set<PartyStamp> {
        return _stampsFlow.value[entryId] ?: emptySet()
    }

    fun toggleStamp(entryId: String, stamp: PartyStamp) {
        synchronized(lock) {
            val existing = currentData.entryStamps[entryId].orEmpty().toMutableList()
            if (existing.contains(stamp.key)) {
                existing.remove(stamp.key)
            } else {
                existing.add(stamp.key)
            }
            val nextMap = currentData.entryStamps.toMutableMap()
            if (existing.isEmpty()) {
                nextMap.remove(entryId)
            } else {
                nextMap[entryId] = existing
            }
            currentData = currentData.copy(entryStamps = nextMap)
            publishStampsLocked()
        }
        persistAsync()
    }

    fun setGameRoster(gameId: String, roster: List<String>) {
        val cleaned = roster.map { it.trim() }.filter { it.isNotEmpty() }
        synchronized(lock) {
            val nextRosters = currentData.gameRosters.toMutableMap()
            if (cleaned.isEmpty()) {
                nextRosters.remove(gameId)
            } else {
                nextRosters[gameId] = cleaned
            }
            currentData = currentData.copy(gameRosters = nextRosters)
        }
        persistAsync()
    }

    fun getGameRoster(gameId: String): List<String> {
        synchronized(lock) {
            return currentData.gameRosters[gameId].orEmpty()
        }
    }

    fun playerForTurn(gameId: String, turnIndex: Int): String? {
        val roster = getGameRoster(gameId)
        if (roster.isEmpty() || turnIndex < 0) return null
        return roster[turnIndex % roster.size]
    }

    fun removeGame(gameId: String, entryIds: Collection<String> = emptyList()) {
        var changed = false
        synchronized(lock) {
            val nextRosters = currentData.gameRosters.toMutableMap()
            if (nextRosters.remove(gameId) != null) changed = true
            val nextStamps = currentData.entryStamps.toMutableMap()
            for (entryId in entryIds) {
                if (nextStamps.remove(entryId) != null) changed = true
            }
            if (changed) {
                currentData = currentData.copy(entryStamps = nextStamps, gameRosters = nextRosters)
                publishStampsLocked()
            }
        }
        if (changed) persistAsync()
    }
}
