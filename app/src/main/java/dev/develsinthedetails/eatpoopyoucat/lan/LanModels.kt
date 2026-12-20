package dev.develsinthedetails.eatpoopyoucat.lan

import dev.develsinthedetails.eatpoopyoucat.data.Line
import kotlinx.serialization.Serializable

@Serializable
data class LanPlayer(
    val id: String,
    val name: String,
    val isHost: Boolean = false,
)

@Serializable
data class LanChainEntry(
    val round: Int,
    val playerId: String,
    val playerName: String,
    val sentence: String? = null,
    val lines: List<Line>? = null,
)

@Serializable
data class LanChain(
    val chainId: String,
    val ownerName: String,
    val entries: List<LanChainEntry>,
)

@Serializable
data class LanAssignment(
    val chainIndex: Int,
    val round: Int,
    val taskType: String, // "WRITE" or "DRAW"
    val promptSentence: String? = null,
    val promptLines: List<Line>? = null,
    val alreadySubmitted: Boolean = false,
)

@Serializable
data class LanRoomStatus(
    val phase: String, // "LOBBY", "PLAYING", "FINISHED"
    val currentRound: Int = 0,
    val totalRounds: Int = 0,
    val timeoutSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val players: List<LanPlayer> = emptyList(),
    val submittedPlayerIds: List<String> = emptyList(),
    val myAssignment: LanAssignment? = null,
    val finishedChains: List<LanChain>? = null,
    val savedGameIds: List<String> = emptyList(),
)

@Serializable
data class LanJoinRequest(
    val playerId: String,
    val name: String,
)

@Serializable
data class LanSubmitRequest(
    val playerId: String,
    val round: Int,
    val sentence: String? = null,
    val lines: List<Line>? = null,
)

@Serializable
data class LanActionResponse(
    val ok: Boolean,
    val error: String? = null,
    val status: LanRoomStatus? = null,
)
