package dev.develsinthedetails.eatpoopyoucat.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@HiltViewModel
class ImportGamesViewModel @Inject constructor(
    val repository: AppRepository,
) : ViewModel() {

    private val _isFinished: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isFinished = _isFinished.asLiveData()
    private val _numberOfGamesAdded: MutableStateFlow<Int> = MutableStateFlow(0)
    val numberOfGamesAdded = _numberOfGamesAdded.asLiveData()

    private val _numberOfEntriesAdded: MutableStateFlow<Int> = MutableStateFlow(0)
    val numberOfEntriesAdded = _numberOfEntriesAdded.asLiveData()

    private suspend fun addGame(gameWithEntries: GameWithEntries) {
        repository.createGame(gameWithEntries.game)
        addEntries(gameWithEntries.entries)
        _numberOfGamesAdded.emit(_numberOfGamesAdded.value + 1)
    }

    private suspend fun addEntries(entries: List<Entry>) {
        val localPlayerId = SharedPref.playerId()
        entries.forEach {
            val newEntry = it.copy(playerId = localPlayerId)
            repository.createEntry(newEntry)
            _numberOfEntriesAdded.emit(_numberOfEntriesAdded.value + 1)
        }
    }

    suspend fun addGames(
        gamesToImport: List<GameWithEntries>,
        defaultPlayerName: String = "Player",
        closeStream: () -> Unit
    ) {
        try {
            // Ensure local player row exists before inserting entries (prevents FK crash on cold-start import)
            repository.ensurePlayerExists(SharedPref.playerId(), defaultPlayerName)
            val existingGameIds = repository.getAllGames().map { g -> g.id }.toSet()
            gamesToImport.forEach { gameWithEntries ->
                if (!existingGameIds.contains(gameWithEntries.game.id)) {
                    addGame(gameWithEntries)
                } else {
                    val existingEntryIds = repository.getEntriesAsync(gameWithEntries.game.id.toString())
                        .map { it.id }
                        .toSet()
                    val missingEntries = gameWithEntries.entries.filterNot { existingEntryIds.contains(it.id) }
                    if (missingEntries.isNotEmpty()) {
                        addEntries(missingEntries)
                    }
                }
            }
        } finally {
            closeStream()
            _isFinished.emit(true)
        }
    }

    // Overload preserving exact upstream signature for existing instrumented tests
    suspend fun addGames(gamesToImport: List<GameWithEntries>, closeStream: () -> Unit) {
        addGames(gamesToImport, "Player", closeStream)
    }
}
