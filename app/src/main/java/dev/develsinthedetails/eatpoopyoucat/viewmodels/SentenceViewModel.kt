package dev.develsinthedetails.eatpoopyoucat.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.Game
import dev.develsinthedetails.eatpoopyoucat.utilities.ID
import dev.develsinthedetails.eatpoopyoucat.utilities.PartyExtrasStore
import dev.develsinthedetails.eatpoopyoucat.utilities.PromptBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class SentenceViewModel @Inject constructor(
    state: SavedStateHandle,
    private val repository: AppRepository,
) : ViewModel() {
    private val playerId = SharedPref.playerId()
    var isError: Boolean by mutableStateOf(false)
        private set
    var isLoading: Boolean by mutableStateOf(false)
        private set
    var gameConfig: Game? by mutableStateOf(null)
        private set

    private val previousEntryId: String = checkNotNull(state.get<String>(ID))
    val previousEntry: LiveData<Entry?> = repository.getEntry(previousEntryId).asLiveData()

    val entryId = UUID.randomUUID().toString()

    var sentence: String by mutableStateOf("")
        private set

    init {
        viewModelScope.launch {
            val prev = repository.getEntryAsync(previousEntryId)
            if (prev != null) {
                gameConfig = repository.getGameWithEntriesAsync(prev.gameId)?.game
            }
        }
    }

    fun updateSentence(it: String) {
        sentence = it
        if (isError && it.isNotBlank()) {
            isError = false
        }
    }

    fun applyRandomIdea() {
        sentence = PromptBank.randomPrompt()
        isError = false
    }

    fun pickRandomPastSentence(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val candidates = withContext(Dispatchers.IO) {
                repository.getAllNonBlankSentencesAsync()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            }
            if (candidates.isEmpty()) {
                onResult(false)
            } else {
                val filtered = candidates.filterNot { it == sentence.trim() }
                sentence = (if (filtered.isNotEmpty()) filtered else candidates).random()
                isError = false
                onResult(true)
            }
        }
    }

    fun sentenceIsNotBlank(): Boolean {
        isError = sentence.isBlank()
        return !isError
    }

    fun saveEntry(
        onNextTurn: (String) -> Unit,
        onGameFinished: (String) -> Unit
    ) {
        if (isLoading) return
        val entry = previousEntry.value ?: return
        val trimmedSentence = sentence.trim()
        if (trimmedSentence.isBlank()) {
            isError = true
            return
        }
        isLoading = true
        val isNewGame = entry.sequence == 0 && entry.sentence == null
        val playerName = SharedPref.read(SharedPref.NICKNAME, null)
        val turnLimit = gameConfig?.turns
        viewModelScope.launch {
            try {
                val completedTurnsCount: Int
                val nextEntryId: String
                if (isNewGame) {
                    val newEntry = entry.copy(
                        localPlayerName = playerName,
                        sentence = trimmedSentence,
                        drawing = null
                    )
                    repository.updateEntry(newEntry)
                    completedTurnsCount = 1
                    nextEntryId = entry.id.toString()
                } else {
                    val nextSeq = entry.sequence.inc()
                    val newEntry = entry.copy(
                        id = UUID.fromString(entryId),
                        localPlayerName = playerName,
                        sentence = trimmedSentence,
                        drawing = null,
                        sequence = nextSeq,
                        playerId = playerId,
                        createdAt = null
                    )
                    repository.createEntry(newEntry)
                    completedTurnsCount = nextSeq + 1
                    nextEntryId = entryId
                }
                SharedPref.write(SharedPref.NICKNAME, null)
                if (turnLimit != null && turnLimit > 0 && completedTurnsCount >= turnLimit) {
                    onGameFinished(entry.gameId.toString())
                } else {
                    onNextTurn(nextEntryId)
                }
            } finally {
                isLoading = false
            }
        }
    }

    fun deleteGame() {
        viewModelScope.launch {
            previousEntry.value?.let {
                repository.deleteGame(it.gameId)
                PartyExtrasStore.removeGame(it.gameId.toString())
            }
        }
    }
}
