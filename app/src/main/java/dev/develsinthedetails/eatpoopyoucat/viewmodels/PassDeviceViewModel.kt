package dev.develsinthedetails.eatpoopyoucat.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.Game
import dev.develsinthedetails.eatpoopyoucat.utilities.ID
import dev.develsinthedetails.eatpoopyoucat.utilities.PartyExtrasStore
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PassDeviceViewModel @Inject constructor(
    state: SavedStateHandle,
    private val repository: AppRepository,
) : ViewModel() {
    private val previousEntryId: String = checkNotNull(state.get<String>(ID))

    var previousEntry: Entry? by mutableStateOf(null)
        private set
    var game: Game? by mutableStateOf(null)
        private set
    var nextPlayerName: String? by mutableStateOf(null)
        private set
    var isLoading: Boolean by mutableStateOf(true)
        private set

    init {
        viewModelScope.launch {
            try {
                val entry = repository.getEntryAsync(previousEntryId)
                previousEntry = entry
                if (entry != null) {
                    val gwe = repository.getGameWithEntriesAsync(entry.gameId)
                    game = gwe?.game
                    val isFirstTurn = entry.sequence == 0 && entry.sentence == null
                    val nextTurnZeroBased = if (isFirstTurn) 0 else entry.sequence + 1
                    nextPlayerName = PartyExtrasStore.playerForTurn(
                        entry.gameId.toString(),
                        nextTurnZeroBased
                    )
                }
            } finally {
                isLoading = false
            }
        }
    }

    fun deleteEmptyGame() {
        val entry = previousEntry ?: return
        viewModelScope.launch {
            repository.deleteGame(entry.gameId)
            PartyExtrasStore.removeGame(entry.gameId.toString())
        }
    }
}
