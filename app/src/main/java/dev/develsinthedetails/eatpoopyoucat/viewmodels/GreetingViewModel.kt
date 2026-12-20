package dev.develsinthedetails.eatpoopyoucat.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.Game
import dev.develsinthedetails.eatpoopyoucat.data.Player
import dev.develsinthedetails.eatpoopyoucat.utilities.PartyExtrasStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class GreetingViewModel @Inject constructor(
    private val repository: AppRepository,
    private val application: Application
) : ViewModel() {

    var useNicknames: Boolean by mutableStateOf(false)
        private set
    var passPrivacyShield: Boolean by mutableStateOf(true)
        private set
    var turnLimit: Int by mutableIntStateOf(0)
        private set
    var turnTimeoutSeconds: Int by mutableIntStateOf(0)
        private set
    var presetRoster: List<String> by mutableStateOf(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set

    private var userName by mutableStateOf("")
    private val playerId: UUID = SharedPref.playerId()

    init {
        useNicknames = SharedPref.useNicknames()
        passPrivacyShield = SharedPref.passPrivacyShieldEnabled()
        turnLimit = SharedPref.turnLimit()
        turnTimeoutSeconds = SharedPref.turnTimeoutSeconds()
        presetRoster = SharedPref.presetRoster()
        viewModelScope.launch {
            val player = repository.getPlayer(playerId).first()
            userName = player?.name ?: application.getString(R.string.default_nickname)
            if (player == null) {
                repository.createPlayer(Player(playerId, userName))
            }
        }
    }

    fun saveNewGame(entryId: UUID, onNavigateToStart: (Boolean) -> Unit) {
        if (isLoading) return
        isLoading = true
        val gameId = UUID.randomUUID()
        val effectiveTurns = turnLimit.takeIf { it > 0 }
        val effectiveTimeout = turnTimeoutSeconds.takeIf { it > 0 }
        val rosterSnapshot = presetRoster.toList()
        viewModelScope.launch {
            try {
                repository.ensurePlayerExists(
                    playerId,
                    userName.ifBlank { application.getString(R.string.default_nickname) }
                )
                repository.createGame(
                    Game(
                        id = gameId,
                        timeout = effectiveTimeout,
                        turns = effectiveTurns
                    )
                )
                if (rosterSnapshot.isNotEmpty()) {
                    PartyExtrasStore.setGameRoster(gameId.toString(), rosterSnapshot)
                }
                repository.createEntry(
                    Entry(
                        id = entryId,
                        playerId = playerId,
                        sequence = 0,
                        gameId = gameId,
                        timePassed = 0,
                        sentence = null,
                        drawing = null
                    )
                )
                onNavigateToStart.invoke(rosterSnapshot.isNotEmpty())
            } finally {
                isLoading = false
            }
        }
    }

    fun updateUseNicknames() {
        useNicknames = !useNicknames
        SharedPref.write(SharedPref.USE_NICKNAMES, useNicknames.toString())
    }

    fun updatePassPrivacyShield() {
        passPrivacyShield = !passPrivacyShield
        SharedPref.setPassPrivacyShieldEnabled(passPrivacyShield)
    }

    fun selectTurnLimit(limit: Int) {
        turnLimit = limit.coerceAtLeast(0)
        SharedPref.setTurnLimit(turnLimit)
    }

    fun selectTurnTimeout(seconds: Int) {
        turnTimeoutSeconds = seconds.coerceAtLeast(0)
        SharedPref.setTurnTimeoutSeconds(turnTimeoutSeconds)
    }

    fun addRosterPlayer(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || presetRoster.size >= 16) return
        val updated = presetRoster + trimmed
        presetRoster = updated
        SharedPref.setPresetRoster(updated)
    }

    fun removeRosterPlayer(index: Int) {
        if (index !in presetRoster.indices) return
        val updated = presetRoster.toMutableList().apply { removeAt(index) }
        presetRoster = updated
        SharedPref.setPresetRoster(updated)
    }

    fun clearRoster() {
        presetRoster = emptyList()
        SharedPref.setPresetRoster(emptyList())
    }
}
