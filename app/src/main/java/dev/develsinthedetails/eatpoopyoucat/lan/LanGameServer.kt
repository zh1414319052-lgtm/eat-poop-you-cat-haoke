package dev.develsinthedetails.eatpoopyoucat.lan

import dev.develsinthedetails.eatpoopyoucat.data.Line
import dev.develsinthedetails.eatpoopyoucat.utilities.AppLocaleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.UUID

/**
 * Pure-Kotlin offline local LAN HTTP/1.1 game host server.
 * Zero external dependencies; serves both native App clients (/api/...) and browser guests (GET /).
 */
class LanGameServer(
    private val hostPlayerId: String,
    private val hostPlayerName: String,
    private val onMatchFinished: (List<LanChain>) -> Unit,
) {
    companion object {
        const val DEFAULT_PORT = 8765
        private const val MAX_BODY_BYTES = 4 * 1024 * 1024
        private const val MAX_HEADER_BYTES = 16 * 1024
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val lock = Any()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null

    private var phase: String = "LOBBY"
    private var currentRound: Int = 0
    private var totalRounds: Int = 0
    private var timeoutSeconds: Int = 0
    private var roundStartedAtMs: Long = 0L
    private val players = mutableListOf<LanPlayer>()
    private val chains = mutableListOf<MutableList<LanChainEntry>>()
    private val chainIds = mutableListOf<String>()
    private val roundSubmissions = mutableSetOf<String>()
    private var savedGameIds: List<String> = emptyList()
    private var finishedNotified: Boolean = false

    private val _hostStatus = MutableStateFlow(buildStatusLocked(hostPlayerId))
    val hostStatus: StateFlow<LanRoomStatus> = _hostStatus.asStateFlow()

    var boundPort: Int = 0
        private set

    init {
        synchronized(lock) {
            players.add(LanPlayer(id = hostPlayerId, name = hostPlayerName, isHost = true))
            emitHostStatusLocked()
        }
    }

    fun start(): Int {
        if (serverSocket != null) return boundPort
        val socket = try {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(DEFAULT_PORT))
            }
        } catch (_: Exception) {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(0))
            }
        }
        serverSocket = socket
        boundPort = socket.localPort

        scope.launch {
            while (isActive && !socket.isClosed) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                launch {
                    handleClient(client)
                }
            }
        }
        return boundPort
    }

    fun stop() {
        try {
            serverSocket?.close()
        } catch (_: Exception) {
        }
        serverSocket = null
        boundPort = 0
        scope.cancel()
    }

    fun updateTimeoutSeconds(seconds: Int) {
        synchronized(lock) {
            timeoutSeconds = seconds.coerceAtLeast(0)
            emitHostStatusLocked()
        }
    }

    fun updateHostName(name: String) {
        val cleaned = name.trim().take(24)
        if (cleaned.isEmpty()) return
        synchronized(lock) {
            val idx = players.indexOfFirst { it.id == hostPlayerId }
            if (idx >= 0) {
                players[idx] = players[idx].copy(name = cleaned)
                emitHostStatusLocked()
            }
        }
    }

    fun setSavedGameIds(ids: List<String>) {
        synchronized(lock) {
            savedGameIds = ids
            emitHostStatusLocked()
        }
    }

    fun startMatch(): Boolean {
        synchronized(lock) {
            if (players.size < 2) return false
            val n = players.size
            phase = "PLAYING"
            currentRound = 0
            totalRounds = if (n == 2) 4 else n
            roundStartedAtMs = System.currentTimeMillis()
            roundSubmissions.clear()
            chains.clear()
            chainIds.clear()
            savedGameIds = emptyList()
            finishedNotified = false
            repeat(n) {
                chains.add(mutableListOf())
                chainIds.add(UUID.randomUUID().toString())
            }
            emitHostStatusLocked()
            return true
        }
    }

    fun resetToLobby() {
        synchronized(lock) {
            phase = "LOBBY"
            currentRound = 0
            totalRounds = 0
            roundStartedAtMs = 0L
            roundSubmissions.clear()
            chains.clear()
            chainIds.clear()
            savedGameIds = emptyList()
            finishedNotified = false
            emitHostStatusLocked()
        }
    }

    fun joinPlayer(playerId: String, name: String): Result<LanRoomStatus> {
        val cleanedName = name.trim().take(24)
        if (playerId.isBlank() || cleanedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid player name"))
        }
        synchronized(lock) {
            val existingIdx = players.indexOfFirst { it.id == playerId }
            if (existingIdx >= 0) {
                players[existingIdx] = players[existingIdx].copy(name = cleanedName)
                emitHostStatusLocked()
                return Result.success(buildStatusLocked(playerId))
            }
            if (phase != "LOBBY") {
                return Result.failure(IllegalStateException("Match already in progress"))
            }
            if (players.size >= 12) {
                return Result.failure(IllegalStateException("Room is full"))
            }
            players.add(LanPlayer(id = playerId, name = cleanedName, isHost = false))
            emitHostStatusLocked()
            return Result.success(buildStatusLocked(playerId))
        }
    }

    fun submitTurn(request: LanSubmitRequest): Result<LanRoomStatus> {
        var chainsToPersist: List<LanChain>? = null
        val statusResult: Result<LanRoomStatus> = synchronized(lock) {
            if (phase != "PLAYING") {
                return@synchronized Result.failure(IllegalStateException("Not in playing phase"))
            }
            if (request.round != currentRound) {
                return@synchronized Result.success(buildStatusLocked(request.playerId))
            }
            val playerIdx = players.indexOfFirst { it.id == request.playerId }
            if (playerIdx < 0) {
                return@synchronized Result.failure(IllegalArgumentException("Unknown player"))
            }
            if (roundSubmissions.contains(request.playerId)) {
                return@synchronized Result.success(buildStatusLocked(request.playerId))
            }

            val player = players[playerIdx]
            val n = players.size
            val chainIdx = (playerIdx + currentRound) % n
            val isWriteTurn = (currentRound % 2 == 0)

            val entry = if (isWriteTurn) {
                val sentence = request.sentence?.trim().orEmpty()
                if (sentence.isEmpty()) {
                    return@synchronized Result.failure(IllegalArgumentException("Empty sentence"))
                }
                LanChainEntry(
                    round = currentRound,
                    playerId = player.id,
                    playerName = player.name,
                    sentence = sentence,
                    lines = null,
                )
            } else {
                val lines = request.lines.orEmpty()
                LanChainEntry(
                    round = currentRound,
                    playerId = player.id,
                    playerName = player.name,
                    sentence = null,
                    lines = lines,
                )
            }

            chains[chainIdx].add(entry)
            roundSubmissions.add(player.id)

            if (roundSubmissions.size >= n) {
                if (currentRound + 1 >= totalRounds) {
                    phase = "FINISHED"
                    if (!finishedNotified) {
                        finishedNotified = true
                        chainsToPersist = buildFinishedChainsLocked()
                    }
                } else {
                    currentRound += 1
                    roundSubmissions.clear()
                    roundStartedAtMs = System.currentTimeMillis()
                }
            }

            emitHostStatusLocked()
            Result.success(buildStatusLocked(request.playerId))
        }

        if (chainsToPersist != null) {
            onMatchFinished(chainsToPersist!!)
        }
        return statusResult
    }

    fun getStatusForPlayer(playerId: String): LanRoomStatus = synchronized(lock) {
        buildStatusLocked(playerId)
    }

    private fun emitHostStatusLocked() {
        _hostStatus.value = buildStatusLocked(hostPlayerId)
    }

    private fun buildFinishedChainsLocked(): List<LanChain> {
        return chains.mapIndexed { idx, entries ->
            val owner = players.getOrNull(idx)?.name ?: "#${idx + 1}"
            LanChain(
                chainId = chainIds.getOrElse(idx) { UUID.randomUUID().toString() },
                ownerName = owner,
                entries = entries.toList()
            )
        }
    }

    private fun buildStatusLocked(playerId: String): LanRoomStatus {
        val remaining = if (phase == "PLAYING" && timeoutSeconds > 0 && roundStartedAtMs > 0L) {
            val elapsedSec = ((System.currentTimeMillis() - roundStartedAtMs) / 1000L).toInt()
            (timeoutSeconds - elapsedSec).coerceAtLeast(0)
        } else {
            0
        }

        val playerIdx = players.indexOfFirst { it.id == playerId }
        val assignment = if (phase == "PLAYING" && playerIdx >= 0 && players.isNotEmpty()) {
            val n = players.size
            val chainIdx = (playerIdx + currentRound) % n
            val chain = chains.getOrNull(chainIdx).orEmpty()
            val prevEntry = chain.lastOrNull()
            val taskType = if (currentRound % 2 == 0) "WRITE" else "DRAW"
            LanAssignment(
                chainIndex = chainIdx,
                round = currentRound,
                taskType = taskType,
                promptSentence = if (taskType == "DRAW") prevEntry?.sentence else null,
                promptLines = if (taskType == "WRITE" && currentRound > 0) prevEntry?.lines else null,
                alreadySubmitted = roundSubmissions.contains(playerId),
            )
        } else {
            null
        }

        return LanRoomStatus(
            phase = phase,
            currentRound = currentRound,
            totalRounds = totalRounds,
            timeoutSeconds = timeoutSeconds,
            remainingSeconds = remaining,
            players = players.toList(),
            submittedPlayerIds = roundSubmissions.toList(),
            myAssignment = assignment,
            finishedChains = if (phase == "FINISHED") buildFinishedChainsLocked() else null,
            savedGameIds = savedGameIds,
        )
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = 10_000
            socket.use { s ->
                val input = BufferedInputStream(s.getInputStream())
                val output = s.getOutputStream()
                val req = readHttpRequest(input) ?: return

                when {
                    req.method == "GET" && (req.path == "/" || req.path == "/index.html") -> {
                        val html = LanWebClientHtml.build(defaultChinese = AppLocaleManager.isChinese())
                        writeResponse(output, 200, "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                    }

                    req.method == "GET" && req.path == "/api/state" -> {
                        val pid = req.queryParams["playerId"].orEmpty()
                        val status = getStatusForPlayer(pid)
                        val body = json.encodeToString(status).toByteArray(Charsets.UTF_8)
                        writeResponse(output, 200, "application/json; charset=utf-8", body)
                    }

                    req.method == "POST" && req.path == "/api/join" -> {
                        val payload = runCatching {
                            json.decodeFromString<LanJoinRequest>(req.body.decodeToString())
                        }.getOrNull()
                        if (payload == null) {
                            writeJsonAction(output, 400, LanActionResponse(ok = false, error = "Invalid JSON"))
                            return
                        }
                        val res = joinPlayer(payload.playerId, payload.name)
                        res.fold(
                            onSuccess = { st -> writeJsonAction(output, 200, LanActionResponse(ok = true, status = st)) },
                            onFailure = { err -> writeJsonAction(output, 400, LanActionResponse(ok = false, error = err.message)) }
                        )
                    }

                    req.method == "POST" && req.path == "/api/submit" -> {
                        val payload = runCatching {
                            json.decodeFromString<LanSubmitRequest>(req.body.decodeToString())
                        }.getOrNull()
                        if (payload == null) {
                            writeJsonAction(output, 400, LanActionResponse(ok = false, error = "Invalid JSON"))
                            return
                        }
                        val res = submitTurn(payload)
                        res.fold(
                            onSuccess = { st -> writeJsonAction(output, 200, LanActionResponse(ok = true, status = st)) },
                            onFailure = { err -> writeJsonAction(output, 400, LanActionResponse(ok = false, error = err.message)) }
                        )
                    }

                    else -> {
                        writeResponse(output, 404, "text/plain; charset=utf-8", "Not Found".toByteArray())
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore dropped client sockets
        }
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val queryParams: Map<String, String>,
        val body: ByteArray,
    )

    private fun readHttpRequest(input: BufferedInputStream): HttpRequest? {
        val headerBuf = ByteArrayOutputStream()
        var matched = 0
        while (headerBuf.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            headerBuf.write(b)
            matched = when {
                matched == 0 && b == '\r'.code -> 1
                matched == 1 && b == '\n'.code -> 2
                matched == 2 && b == '\r'.code -> 3
                matched == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (matched == 4) break
        }
        if (matched != 4) return null

        val headerText = headerBuf.toByteArray().decodeToString()
        val lines = headerText.split("\r\n")
        if (lines.isEmpty()) return null
        val reqParts = lines[0].split(" ")
        if (reqParts.size < 2) return null

        val method = reqParts[0].uppercase()
        val rawTarget = reqParts[1]
        val qIdx = rawTarget.indexOf('?')
        val path = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
        val queryParams = mutableMapOf<String, String>()
        if (qIdx >= 0 && qIdx + 1 < rawTarget.length) {
            rawTarget.substring(qIdx + 1).split("&").forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val k = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                    val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                    queryParams[k] = v
                }
            }
        }

        var contentLength = 0
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colon = line.indexOf(':')
            if (colon > 0) {
                val key = line.substring(0, colon).trim().lowercase()
                if (key == "content-length") {
                    contentLength = line.substring(colon + 1).trim().toIntOrNull() ?: 0
                }
            }
        }
        if (contentLength < 0 || contentLength > MAX_BODY_BYTES) return null

        val body = ByteArray(contentLength)
        var readSoFar = 0
        while (readSoFar < contentLength) {
            val n = input.read(body, readSoFar, contentLength - readSoFar)
            if (n <= 0) break
            readSoFar += n
        }
        val actualBody = if (readSoFar == contentLength) body else body.copyOf(readSoFar)
        return HttpRequest(method = method, path = path, queryParams = queryParams, body = actualBody)
    }

    private fun writeJsonAction(output: OutputStream, statusCode: Int, response: LanActionResponse) {
        val bytes = json.encodeToString(response).toByteArray(Charsets.UTF_8)
        writeResponse(output, statusCode, "application/json; charset=utf-8", bytes)
    }

    private fun writeResponse(output: OutputStream, statusCode: Int, contentType: String, body: ByteArray) {
        val statusText = when (statusCode) {
            200 -> "OK"
            400 -> "Bad Request"
            404 -> "Not Found"
            else -> "Error"
        }
        val header = buildString {
            append("HTTP/1.1 ").append(statusCode).append(' ').append(statusText).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)
        output.write(header)
        output.write(body)
        output.flush()
    }
}
