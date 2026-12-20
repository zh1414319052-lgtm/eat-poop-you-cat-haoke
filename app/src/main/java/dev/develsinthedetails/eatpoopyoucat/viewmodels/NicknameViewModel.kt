package dev.develsinthedetails.eatpoopyoucat.viewmodels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.utilities.ID
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NicknameViewModel @Inject constructor(
    state: SavedStateHandle,
    private val repository: AppRepository,
) : ViewModel() {
    private val previousEntryId: String = checkNotNull(state.get<String>(ID))
    var previousNicknames: List<String> by mutableStateOf(listOf())
        private set
    var previousEntry: Entry? by mutableStateOf(null)
        private set

    var nickname: String by mutableStateOf("")
        private set

    var isLoading: Boolean by mutableStateOf(false)
        private set

    var isError: Boolean by mutableStateOf(false)
        private set

    init {
        isLoading = true
        viewModelScope.launch {
            try {
                val entry = repository.getEntryAsync(previousEntryId)
                previousEntry = entry
                if (entry != null) {
                    val game = repository.getGameWithEntriesAsync(entry.gameId)
                    previousNicknames = game?.entries
                        ?.sortedBy { it.sequence }
                        ?.mapNotNull { it.localPlayerName?.trim()?.takeIf { name -> name.isNotEmpty() } }
                        ?.distinct()
                        ?: emptyList()
                }
            } finally {
                isLoading = false
            }
        }
    }

    fun updateNickname(it: String) {
        nickname = it
        isError = false
    }

    fun selectPreviousNickname(name: String) {
        nickname = name
        isError = false
    }

    /**
     * Allows reusing previous player nicknames across multiple turns in small groups (Issue #53).
     * If the field is left blank, suggests a fun unused localized nickname for the player to accept or edit.
     */
    fun isValidNickname(context: Context): Boolean {
        val trimmed = nickname.trim()
        if (trimmed.isNotBlank()) {
            nickname = trimmed
            isError = false
            return true
        }
        val poolOfNickName = context.resources.getStringArray(R.array.nicknames)
            .filterNot { candidate -> previousNicknames.any { it.equals(candidate, ignoreCase = true) } }
        val madeUpNickName = if (poolOfNickName.isNotEmpty()) {
            poolOfNickName.random()
        } else {
            context.getString(R.string.oof)
        }
        nickname = madeUpNickName
        isError = true
        return false
    }
}
