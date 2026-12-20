package dev.develsinthedetails.eatpoopyoucat.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Coordinates
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.Game
import dev.develsinthedetails.eatpoopyoucat.data.Line
import dev.develsinthedetails.eatpoopyoucat.data.LineProperties
import dev.develsinthedetails.eatpoopyoucat.data.LineSegment
import dev.develsinthedetails.eatpoopyoucat.data.Resolution
import dev.develsinthedetails.eatpoopyoucat.lan.LanChain
import dev.develsinthedetails.eatpoopyoucat.lan.LanClient
import dev.develsinthedetails.eatpoopyoucat.lan.LanGameServer
import dev.develsinthedetails.eatpoopyoucat.lan.LanRoomStatus
import dev.develsinthedetails.eatpoopyoucat.lan.LanSubmitRequest
import dev.develsinthedetails.eatpoopyoucat.lan.QrCodeEncoder
import dev.develsinthedetails.eatpoopyoucat.utilities.BrushPalette
import dev.develsinthedetails.eatpoopyoucat.utilities.Gzip
import dev.develsinthedetails.eatpoopyoucat.utilities.PromptBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

enum class LanSessionMode {
    IDLE,
    HOSTING,
    JOINED
}

@HiltViewModel
class LanViewModel @Inject constructor(
    private val repository: AppRepository,
    private val application: Application,
) : ViewModel() {

    private val localPlayerUuid: UUID = SharedPref.playerId()
    private val localPlayerId: String = localPlayerUuid.toString()

    var sessionMode: LanSessionMode by mutableStateOf(LanSessionMode.IDLE)
        private set
    var selectedTabIndex: Int by mutableIntStateOf(0)
        private set
    var playerName: String by mutableStateOf(
        SharedPref.read(SharedPref.LAN_PLAYER_NAME, null)
            ?.takeIf { it.isNotBlank() }
            ?: application.getString(R.string.default_nickname)
    )
        private set
    var joinAddressInput: String by mutableStateOf("")
        private set
    var hostRoomUrl: String? by mutableStateOf(null)
        private set
    var hostAlternativeUrls: List<String> by mutableStateOf(emptyList())
        private set
    var hostQrMatrix: Array<BooleanArray>? by mutableStateOf(null)
        private set
    var hostTimeoutSeconds: Int by mutableIntStateOf(SharedPref.turnTimeoutSeconds())
        private set
    var errorMessage: String? by mutableStateOf(null)
        private set
    var isBusy: Boolean by mutableStateOf(false)
        private set

    private val _roomStatus = MutableStateFlow<LanRoomStatus?>(null)
    val roomStatus: StateFlow<LanRoomStatus?> = _roomStatus.asStateFlow()

    // Active round input state (reset whenever round changes)
    private var trackedRoundKey: String? = null
    var sentenceDraft: String by mutableStateOf("")
        private set
    var drawMode: DrawMode by mutableStateOf(DrawMode.Draw)
        private set
    var brushSize: BrushSize by mutableStateOf(BrushSize.Medium)
        private set
    var selectedColorArgb: Int by mutableIntStateOf(BrushPalette.ADAPTIVE_INK_ARGB)
        private set
    var showGridGuide: Boolean by mutableStateOf(SharedPref.showGridGuide())
        private set

    private var currentResolution: Resolution = Resolution(0, 0)
    private var currentX: Float = 0f
    private var currentY: Float = 0f

    private val _drawingLines = MutableStateFlow<List<Line>>(emptyList())
    val drawingLines: StateFlow<List<Line>> = _drawingLines.asStateFlow()

    private val _undoneLines = MutableStateFlow<List<Line>>(emptyList())
    private val _lineSegments = MutableStateFlow<List<LineSegment>>(emptyList())
    val lineSegments: StateFlow<List<LineSegment>> = _lineSegments.asStateFlow()

    private val _lineProperties = MutableStateFlow(
        LineProperties(
            strokeWidth = BrushSize.Medium.drawStroke,
            color = BrushPalette.ADAPTIVE_INK_ARGB
        )
    )
    val lineProperties: StateFlow<LineProperties> = _lineProperties.asStateFlow()

    private var server: LanGameServer? = null
    private var joinedBaseUrl: String? = null
    private var observeJob: Job? = null
    private var tickerJob: Job? = null
    private var autoSubmittedRound: Int = -1

    fun selectTab(index: Int) {
        selectedTabIndex = index.coerceIn(0, 1)
        errorMessage = null
    }

    fun updatePlayerName(value: String) {
        playerName = value.take(24)
        errorMessage = null
    }

    fun updateJoinAddress(value: String) {
        joinAddressInput = value
        errorMessage = null
    }

    fun updateHostTimeout(seconds: Int) {
        hostTimeoutSeconds = seconds.coerceAtLeast(0)
        server?.updateTimeoutSeconds(hostTimeoutSeconds)
    }

    fun startHostRoom() {
        val cleanedName = playerName.trim()
        if (cleanedName.isEmpty()) {
            errorMessage = application.getString(R.string.no_nickname_chosen_warning)
            return
        }
        SharedPref.write(SharedPref.LAN_PLAYER_NAME, cleanedName)
        errorMessage = null
        isBusy = true

        viewModelScope.launch {
            try {
                val ips = withContext(Dispatchers.IO) { LanClient.findLocalIpv4Addresses() }
                if (ips.isEmpty()) {
                    errorMessage = application.getString(R.string.lan_no_wifi_hint)
                    return@launch
                }

                stopInternal()
                val newServer = LanGameServer(
                    hostPlayerId = localPlayerId,
                    hostPlayerName = cleanedName,
                    onMatchFinished = { finishedChains ->
                        persistFinishedChainsToRoom(finishedChains)
                    }
                )
                newServer.updateTimeoutSeconds(hostTimeoutSeconds)
                val port = withContext(Dispatchers.IO) { newServer.start() }
                server = newServer

                val urls = ips.map { "http://$it:$port" }
                val primaryUrl = urls.first()
                hostRoomUrl = primaryUrl
                hostAlternativeUrls = urls.drop(1)
                hostQrMatrix = withContext(Dispatchers.Default) {
                    QrCodeEncoder.encode(primaryUrl)
                }
                sessionMode = LanSessionMode.HOSTING

                observeJob = viewModelScope.launch {
                    newServer.hostStatus.collect { status ->
                        applyRoomStatus(status)
                    }
                }
                tickerJob = viewModelScope.launch {
                    while (isActive) {
                        delay(1000)
                        val s = server ?: break
                        val fresh = s.getStatusForPlayer(localPlayerId)
                        if (fresh.phase == "PLAYING" && fresh.timeoutSeconds > 0) {
                            applyRoomStatus(fresh)
                        }
                    }
                }
            } catch (_: Exception) {
                errorMessage = application.getString(R.string.lan_no_wifi_hint)
                stopInternal()
            } finally {
                isBusy = false
            }
        }
    }

    fun startMatchAsHost() {
        val s = server ?: return
        if (!s.startMatch()) {
            errorMessage = application.getString(R.string.lan_need_two_players)
        } else {
            errorMessage = null
            autoSubmittedRound = -1
        }
    }

    fun playAgainAsHost() {
        autoSubmittedRound = -1
        server?.resetToLobby()
    }

    fun joinRoom() {
        val cleanedName = playerName.trim()
        if (cleanedName.isEmpty()) {
            errorMessage = application.getString(R.string.no_nickname_chosen_warning)
            return
        }
        val normalizedUrl = LanClient.normalizeAndValidateLanUrl(joinAddressInput)
        if (normalizedUrl == null) {
            errorMessage = application.getString(R.string.lan_invalid_lan_address)
            return
        }

        SharedPref.write(SharedPref.LAN_PLAYER_NAME, cleanedName)
        errorMessage = null
        isBusy = true

        viewModelScope.launch {
            try {
                val res = LanClient.join(normalizedUrl, localPlayerId, cleanedName)
                res.fold(
                    onSuccess = { status ->
                        stopInternal()
                        joinedBaseUrl = normalizedUrl
                        sessionMode = LanSessionMode.JOINED
                        autoSubmittedRound = -1
                        applyRoomStatus(status)
                        startGuestPolling(normalizedUrl)
                    },
                    onFailure = {
                        errorMessage = application.getString(R.string.lan_connection_failed)
                    }
                )
            } finally {
                isBusy = false
            }
        }
    }

    private fun startGuestPolling(baseUrl: String) {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1200)
                val res = LanClient.fetchState(baseUrl, localPlayerId)
                res.onSuccess { status ->
                    applyRoomStatus(status)
                }
            }
        }
    }

    fun leaveOrStopRoom() {
        stopInternal()
        sessionMode = LanSessionMode.IDLE
        _roomStatus.value = null
        hostRoomUrl = null
        hostAlternativeUrls = emptyList()
        hostQrMatrix = null
        errorMessage = null
        trackedRoundKey = null
        autoSubmittedRound = -1
        resetDrafts()
    }

    private fun applyRoomStatus(status: LanRoomStatus) {
        _roomStatus.value = status
        val assignment = status.myAssignment
        if (status.phase == "PLAYING" && assignment != null) {
            val key = "${status.currentRound}:${assignment.chainIndex}:${assignment.taskType}"
            if (key != trackedRoundKey) {
                trackedRoundKey = key
                errorMessage = null
                resetDrafts()
            }
            // Auto-submit if countdown expires
            if (!assignment.alreadySubmitted &&
                status.timeoutSeconds > 0 &&
                status.remainingSeconds <= 0 &&
                autoSubmittedRound != status.currentRound
            ) {
                if (assignment.taskType == "WRITE") {
                    autoSubmittedRound = status.currentRound
                    if (sentenceDraft.trim().isEmpty()) {
                        sentenceDraft = PromptBank.randomPrompt()
                    }
                    submitCurrentTurn(force = true)
                } else if (assignment.taskType == "DRAW" && _drawingLines.value.isNotEmpty()) {
                    autoSubmittedRound = status.currentRound
                    submitCurrentTurn(force = true)
                }
            }
        } else if (status.phase != "PLAYING") {
            trackedRoundKey = null
        }
    }

    private fun resetDrafts() {
        sentenceDraft = ""
        _drawingLines.value = emptyList()
        _undoneLines.value = emptyList()
        _lineSegments.value = emptyList()
    }

    fun updateSentenceDraft(value: String) {
        sentenceDraft = value.take(160)
        errorMessage = null
    }

    fun fillRandomPrompt() {
        sentenceDraft = PromptBank.randomPrompt()
        errorMessage = null
    }

    fun setCanvasResolution(height: Int, width: Int) {
        if (height > 0 && width > 0) {
            currentResolution = Resolution(height = height, width = width)
        }
    }

    fun selectDrawMode(mode: DrawMode) {
        drawMode = mode
        refreshLineProperties()
    }

    fun selectBrushSize(size: BrushSize) {
        brushSize = size
        refreshLineProperties()
    }

    fun selectBrushColor(colorArgb: Int) {
        selectedColorArgb = colorArgb
        if (drawMode == DrawMode.Erase) {
            drawMode = DrawMode.Draw
        }
        refreshLineProperties()
    }

    fun toggleGridGuide() {
        showGridGuide = !showGridGuide
        SharedPref.setShowGridGuide(showGridGuide)
    }

    private fun refreshLineProperties() {
        val isErase = drawMode == DrawMode.Erase
        _lineProperties.value = LineProperties(
            strokeWidth = if (isErase) brushSize.eraseStroke else brushSize.drawStroke,
            color = selectedColorArgb,
            eraseMode = isErase
        )
    }

    fun touchStart(change: PointerInputChange) {
        currentX = change.position.x
        currentY = change.position.y
        _lineSegments.value = listOf(
            LineSegment(
                Coordinates(currentX, currentY),
                Coordinates(currentX, currentY)
            )
        )
        errorMessage = null
    }

    fun touchMove(change: PointerInputChange) {
        val nextX = change.position.x
        val nextY = change.position.y
        _lineSegments.value = _lineSegments.value + LineSegment(
            Coordinates(currentX, currentY),
            Coordinates(nextX, nextY)
        )
        currentX = nextX
        currentY = nextY
    }

    fun touchUp(change: PointerInputChange) {
        val segments = _lineSegments.value + LineSegment(
            Coordinates(currentX, currentY),
            Coordinates(change.position.x, change.position.y)
        )
        val res = if (currentResolution.width > 0 && currentResolution.height > 0) {
            currentResolution
        } else {
            Resolution(600, 600)
        }
        val line = Line(
            lineSegments = segments,
            properties = _lineProperties.value.copy(),
            resolution = res
        )
        _drawingLines.value = _drawingLines.value + line
        _undoneLines.value = emptyList()
        _lineSegments.value = emptyList()
    }

    fun undo() {
        val current = _drawingLines.value
        if (current.isEmpty()) return
        _undoneLines.value = _undoneLines.value + current.last()
        _drawingLines.value = current.dropLast(1)
    }

    fun redo() {
        val undone = _undoneLines.value
        if (undone.isEmpty()) return
        _drawingLines.value = _drawingLines.value + undone.last()
        _undoneLines.value = undone.dropLast(1)
    }

    fun clearCanvas() {
        _drawingLines.value = emptyList()
        _undoneLines.value = emptyList()
        _lineSegments.value = emptyList()
    }

    fun canUndo(): Boolean = _drawingLines.value.isNotEmpty()
    fun canRedo(): Boolean = _undoneLines.value.isNotEmpty()

    fun submitCurrentTurn(force: Boolean = false) {
        val status = _roomStatus.value ?: return
        val assignment = status.myAssignment ?: return
        if (assignment.alreadySubmitted || isBusy) return

        val request = if (assignment.taskType == "WRITE") {
            val cleaned = sentenceDraft.trim()
            if (cleaned.isEmpty() && !force) {
                errorMessage = application.getString(R.string.write_sentence_error)
                return
            }
            LanSubmitRequest(
                playerId = localPlayerId,
                round = status.currentRound,
                sentence = cleaned.ifEmpty { PromptBank.randomPrompt() },
                lines = null,
            )
        } else {
            val lines = _drawingLines.value
            if (lines.isEmpty() && !force) {
                errorMessage = application.getString(R.string.drawing_error)
                return
            }
            LanSubmitRequest(
                playerId = localPlayerId,
                round = status.currentRound,
                sentence = null,
                lines = lines,
            )
        }

        errorMessage = null
        isBusy = true

        viewModelScope.launch {
            try {
                val res = if (sessionMode == LanSessionMode.HOSTING) {
                    server?.submitTurn(request)
                        ?: Result.failure(IllegalStateException("Host server stopped"))
                } else {
                    val base = joinedBaseUrl
                        ?: return@launch
                    LanClient.submit(base, request)
                }
                res.fold(
                    onSuccess = { updated ->
                        applyRoomStatus(updated)
                    },
                    onFailure = {
                        errorMessage = application.getString(R.string.lan_connection_failed)
                    }
                )
            } finally {
                isBusy = false
            }
        }
    }

    private fun persistFinishedChainsToRoom(chains: List<LanChain>) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val hostDisplayName = playerName.trim()
                    .ifEmpty { application.getString(R.string.default_nickname) }
                repository.ensurePlayerExists(localPlayerUuid, hostDisplayName)
                val savedIds = mutableListOf<String>()

                for (chain in chains) {
                    val gameId = UUID.randomUUID()
                    repository.createGame(
                        Game(
                            id = gameId,
                            timeout = hostTimeoutSeconds.takeIf { it > 0 },
                            turns = chain.entries.size
                        )
                    )
                    chain.entries.forEachIndexed { seq, entry ->
                        val compressedDrawing = if (entry.sentence == null) {
                            Gzip.compress(Json.encodeToString(entry.lines.orEmpty()))
                        } else {
                            null
                        }
                        repository.createEntry(
                            Entry(
                                id = UUID.randomUUID(),
                                playerId = localPlayerUuid,
                                localPlayerName = entry.playerName,
                                sequence = seq,
                                gameId = gameId,
                                timePassed = 0,
                                sentence = entry.sentence,
                                drawing = compressedDrawing,
                            )
                        )
                    }
                    savedIds.add(gameId.toString())
                }
                server?.setSavedGameIds(savedIds)
            } catch (_: Exception) {
                // Keep in-memory finishedChains visible even if persistence fails
            }
        }
    }

    private fun stopInternal() {
        observeJob?.cancel()
        observeJob = null
        tickerJob?.cancel()
        tickerJob = null
        server?.stop()
        server = null
        joinedBaseUrl = null
    }

    override fun onCleared() {
        stopInternal()
        super.onCleared()
    }
}
