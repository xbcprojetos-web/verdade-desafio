package com.example.network

import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LiveReaction
import com.example.ui.gameengine.LiveVote
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.example.ui.gameengine.SecretCardPayload
import com.example.ui.gameengine.VotingSessionPayload
import org.json.JSONArray
import org.json.JSONObject

/**
 * Protocol messages and JSON serialization for real local network communication.
 * Micro-Sprint 2.3-B: adds authenticated viewer-scoped state projection, public relay projection
 * (zero secret leakage), participant profile updates, and explicit room closure/kick messages.
 */
object RoomSyncProtocol {

    const val DEFAULT_PORT = 8888
    const val DEFAULT_WEB_PORT = 8889
    const val URI_SCHEME = "vd://"

    enum class MessageType {
        HELLO,
        HOST_ACK,
        JOIN_REJECTED,
        SYNC_SESSION,
        UPDATE_LOBBY_CONFIG,
        START_COUNTDOWN,
        UPDATE_ROUND,
        TOGGLE_READY,
        UPDATE_PROFILE,
        NUDGE,
        SEND_REACTION,
        SUBMIT_VOTE,
        START_VOTING,
        CAST_SIMULTANEOUS_VOTE,
        CLOSE_VOTING,
        CLEAR_VOTING,
        DISPATCH_SECRET_CARD,
        MARK_SECRET_COMPLETED,
        REVEAL_SECRET,
        CLEAR_SECRET,
        START_GAME,
        TURN_ACTION,
        LEAVE_ROOM,
        ROOM_CLOSED,
        KICKED,
        PING,
        PONG
    }

    data class NetMessage(
        val type: MessageType,
        val senderId: String = "",
        val roomCode: String = "",
        val payloadJson: String = "",
        val authToken: String = "",
        val roomInstanceId: String = ""
    ) {
        fun hasCompleteRoomIdentity(): Boolean =
            roomCode.isNotBlank() && roomInstanceId.isNotBlank()

        fun toJson(): String {
            val json = JSONObject()
            json.put("type", type.name)
            json.put("senderId", senderId)
            json.put("roomCode", roomCode)
            if (roomInstanceId.isNotBlank()) {
                json.put("roomInstanceId", roomInstanceId)
            }
            json.put("payload", payloadJson)
            if (authToken.isNotBlank()) {
                json.put("authToken", authToken)
            }
            return json.toString()
        }

        companion object {
            fun parse(rawJson: String): NetMessage? {
                return try {
                    val json = JSONObject(rawJson)
                    val typeName = json.optString("type", "")
                    if (typeName.isBlank()) return null
                    val type = MessageType.valueOf(typeName)
                    val senderId = json.optString("senderId", "")
                    val roomCode = json.optString("roomCode", "")
                    val payload = json.optString("payload", "")
                    val authToken = json.optString("authToken", "")
                    val roomInstanceId = json.optString("roomInstanceId", "")
                    NetMessage(type, senderId, roomCode, payload, authToken, roomInstanceId)
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    /**
     * QR Code Payload Parser & Builder
     * Supports:
     * - Native URI: vd://<IP>:<PORT>/<PIN>
     * - Universal Web Guest URL (iPhone Safari + Android): http://<IP>:<WEB_PORT>/?pin=<PIN>
     * - Plain 4-digit PIN
     */
    data class ParsedRoomAddress(
        val hostIp: String?,
        val port: Int,
        val pin: String
    )

    fun buildQrPayload(hostIp: String, port: Int, pin: String): String {
        return "$URI_SCHEME$hostIp:$port/$pin"
    }

    fun buildWebGuestUrl(hostIp: String, webPort: Int, pin: String, tcpPort: Int? = null): String {
        val base = "http://$hostIp:$webPort/?pin=$pin"
        return if (tcpPort != null && tcpPort > 0 && tcpPort != DEFAULT_PORT) {
            "$base&tcpPort=$tcpPort"
        } else {
            base
        }
    }

    private val embeddedUrlRegex = Regex("(?:https?|vd)://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
    private val ipv4Regex = Regex("\\b((?:\\d{1,3}\\.){3}\\d{1,3})\\b")
    private val pinParamRegex = Regex("(?:[?&]|\\b)pin\\s*[=:]\\s*(\\d{4})\\b", RegexOption.IGNORE_CASE)
    private val tcpPortParamRegex = Regex("[?&]tcpport\\s*=\\s*(\\d{1,5})\\b", RegexOption.IGNORE_CASE)
    private val plainFourDigitPinRegex = Regex("\\b(\\d{4})\\b")

    fun parseRoomAddress(rawInput: String): ParsedRoomAddress {
        val raw = rawInput.trim()
        // If user pasted the whole WhatsApp/Share invite block, extract the embedded URL first.
        val clean = embeddedUrlRegex.find(raw)?.value?.trimEnd('.', ',', ';', ')', ']') ?: raw

        if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            val withoutScheme = clean.substringAfter("://")
            val authority = withoutScheme.substringBefore("/").substringBefore("?")
            val ip = ipv4Regex.find(authority)?.groupValues?.getOrNull(1)
                ?: authority.substringBefore(":").ifBlank { "127.0.0.1" }
            val pinFromQuery = pinParamRegex.find(withoutScheme)?.groupValues?.getOrNull(1)
            val tcpPort = tcpPortParamRegex.find(withoutScheme)?.groupValues?.getOrNull(1)
                ?.toIntOrNull()?.takeIf { it in 1..65535 } ?: DEFAULT_PORT
            val pin = pinFromQuery
                ?: withoutScheme.substringAfterLast("/").substringBefore("?")
                    .takeIf { it.all { ch -> ch.isDigit() } && it.length == 4 }
                ?: ""
            return ParsedRoomAddress(hostIp = ip, port = tcpPort, pin = pin)
        } else if (clean.startsWith(URI_SCHEME, ignoreCase = true)) {
            val stripped = clean.substring(URI_SCHEME.length)
            val parts = stripped.split("/")
            if (parts.isNotEmpty()) {
                val ipPort = parts[0].split(":")
                val pin = if (parts.size > 1) parts[1].substringBefore("?").trim() else ""
                val ip = ipPort.getOrNull(0).orEmpty().ifBlank { "127.0.0.1" }
                val port = ipPort.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..65535 } ?: DEFAULT_PORT
                return ParsedRoomAddress(ip, port, pin)
            }
        } else if (clean.contains(":") && ipv4Regex.containsMatchIn(clean)) {
            val parts = clean.split("/")
            val ipPort = parts[0].split(":")
            val pin = if (parts.size > 1) {
                parts[1].substringBefore("?").trim()
            } else {
                pinParamRegex.find(clean)?.groupValues?.getOrNull(1).orEmpty()
            }
            val ip = ipPort.getOrNull(0).orEmpty().ifBlank { "127.0.0.1" }
            val port = ipPort.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..65535 } ?: DEFAULT_PORT
            return ParsedRoomAddress(ip, port, pin)
        }

        // Handle pasted text containing "PIN: 5671" or raw 4-digit PIN
        val extractedPin = pinParamRegex.find(raw)?.groupValues?.getOrNull(1)
            ?: if (raw.length == 4 && raw.all { it.isDigit() }) raw else plainFourDigitPinRegex.find(raw)?.groupValues?.getOrNull(1)
            ?: clean
        return ParsedRoomAddress(hostIp = null, port = DEFAULT_PORT, pin = extractedPin)
    }

    // --- JSON Converters for LocalRoomSession ---

    private fun buildSnapshotJson(snapshot: RoomSessionSnapshot): JSONObject {
        val snapObj = JSONObject()
        snapObj.put("roomName", snapshot.roomName)
        snapObj.put("hostName", snapshot.hostName)
        snapObj.put("selectedPack", snapshot.selectedPack)
        snapObj.put("intensityLevel", snapshot.intensityLevel)
        snapObj.put("atmosphereTheme", snapshot.atmosphereTheme)
        snapObj.put("timeLimitSeconds", snapshot.timeLimitSeconds)
        snapObj.put("totalRounds", snapshot.totalRounds)
        snapObj.put("currentRoundNumber", snapshot.currentRoundNumber)
        snapObj.put("countdownSeconds", snapshot.countdownSeconds)

        val rulesObj = JSONObject()
        snapshot.gameRules.forEach { (rule, enabled) -> rulesObj.put(rule, enabled) }
        snapObj.put("gameRules", rulesObj)
        return snapObj
    }

    private fun buildReactionsArray(reactions: List<LiveReaction>): JSONArray {
        val reactArray = JSONArray()
        reactions.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("senderName", r.senderName)
            obj.put("emoji", r.emoji)
            obj.put("timestamp", r.timestamp)
            reactArray.put(obj)
        }
        return reactArray
    }

    private fun buildSecretPayloadJson(secret: SecretCardPayload): JSONObject {
        val sObj = JSONObject()
        sObj.put("cardId", secret.cardId)
        sObj.put("senderName", secret.senderName)
        sObj.put("targetPlayerId", secret.targetPlayerId)
        sObj.put("targetPlayerName", secret.targetPlayerName)
        sObj.put("title", secret.title)
        sObj.put("challengeText", secret.challengeText)
        sObj.put("secretType", secret.secretType)
        sObj.put("isCompleted", secret.isCompleted)
        sObj.put("isRevealed", secret.isRevealed)
        return sObj
    }

    /**
     * Projeção segura de estado para um participante autenticado específico (HTTP /api/state e TCP SYNC_SESSION).
     * - Nunca inclui credenciais ou tokens.
     * - Nunca expõe secretPayload para quem não é destinatário (exceto após isRevealed = true ou para HOST).
     * - Nunca expõe votos individuais de terceiros antes do encerramento da votação.
     * - Nunca expõe gênero/preferência física de outros participantes; retorna apenas `myProfile` do próprio requisitante.
     */
    fun serializeSessionForViewer(
        session: LocalRoomSession,
        viewerDeviceId: String,
        viewerRole: DeviceRole
    ): String {
        val json = JSONObject()
        json.put("roomCode", session.roomCode)
        json.put("roomInstanceId", session.roomInstanceId)
        json.put("hostDeviceId", session.hostDeviceId)
        json.put("roomState", session.roomState.name)
        json.put("isTvModeEnabled", session.isTvModeEnabled)
        json.put("currentCardText", session.currentCardText)
        json.put("currentTurnPlayerName", session.currentTurnPlayerName)
        json.put("currentTurnDeviceId", session.currentTurnDeviceId)
        json.put("currentTurnPhase", session.currentTurnPhase)
        json.put("currentTurnChoiceType", session.currentTurnChoiceType)
        json.put("currentTargetPlayerName", session.currentTargetPlayerName)
        json.put("isTruthLockedForTurn", session.isTruthLockedForTurn)
        json.put("isDareLockedForTurn", session.isDareLockedForTurn)
        json.put("chaosRemainingForTurn", session.chaosRemainingForTurn)
        json.put(
            "latestNudgeDeviceId",
            if (session.latestNudgeDeviceId == viewerDeviceId || viewerRole == DeviceRole.HOST) {
                session.latestNudgeDeviceId ?: ""
            } else {
                ""
            }
        )
        json.put("latestNudgeTimestamp", session.latestNudgeTimestamp)
        json.put("snapshot", buildSnapshotJson(session.snapshot))

        // Public participant roster (NO gender / physicalPreference leakage of other participants)
        val devArray = JSONArray()
        var viewerDevice: ConnectedDevice? = null
        session.devices.forEach { dev ->
            if (dev.id == viewerDeviceId) viewerDevice = dev
            val d = JSONObject()
            d.put("id", dev.id)
            d.put("name", dev.name)
            d.put("role", dev.role.name)
            d.put("avatarEmoji", dev.avatarEmoji)
            d.put("isReady", dev.isReady)
            d.put("isProfileComplete", dev.isProfileComplete())
            d.put("playerLevel", dev.playerLevel)
            d.put("connectionStatus", dev.connectionStatus.name)
            // Only host or self receives private preference fields when deserialized in Android clients
            if (viewerRole == DeviceRole.HOST || dev.id == viewerDeviceId) {
                d.put("gender", dev.gender)
                d.put("physicalPreference", dev.physicalPreference)
                d.put("digitalPreferences", dev.digitalPreferences.toJson())
            }
            devArray.put(d)
        }
        json.put("devices", devArray)

        // Private self-profile block for the authenticated caller
        viewerDevice?.let { me ->
            val myObj = JSONObject()
            myObj.put("id", me.id)
            myObj.put("name", me.name)
            myObj.put("role", me.role.name)
            myObj.put("avatarEmoji", me.avatarEmoji)
            myObj.put("gender", me.gender)
            myObj.put("physicalPreference", me.physicalPreference)
            myObj.put("digitalPreferences", me.digitalPreferences.toJson())
            myObj.put("playerLevel", me.playerLevel)
            myObj.put("isReady", me.isReady)
            myObj.put("isProfileComplete", me.isProfileComplete())
            myObj.put("connectionStatus", me.connectionStatus.name)
            json.put("myProfile", myObj)
        }

        json.put("activeReactions", buildReactionsArray(session.activeReactions))

        // Secret card: strictly authorized on the server!
        session.secretPayload?.let { secret ->
            val isAuthorizedForSecret =
                secret.isRevealed ||
                    secret.targetPlayerId == viewerDeviceId ||
                    viewerRole == DeviceRole.HOST
            if (isAuthorizedForSecret) {
                json.put("secretPayload", buildSecretPayloadJson(secret))
            }
        }

        // Voting session: hide individual votes of other players until closed
        session.activeVotingSession?.let { voteSession ->
            val vObj = JSONObject()
            vObj.put("sessionId", voteSession.sessionId)
            vObj.put("question", voteSession.question)
            vObj.put("isClosed", voteSession.isClosed)
            vObj.put("winningOption", if (voteSession.isClosed) (voteSession.winningOption ?: "") else "")
            vObj.put("totalVotes", voteSession.getTotalVotes())
            vObj.put("myVote", voteSession.votes[viewerDeviceId] ?: "")

            val opts = JSONArray()
            voteSession.options.forEach { opts.put(it) }
            vObj.put("options", opts)

            // Expose only caller's own vote while open; expose aggregate tally when closed
            val scopedVotesObj = JSONObject()
            voteSession.votes[viewerDeviceId]?.let { ownChoice ->
                scopedVotesObj.put(viewerDeviceId, ownChoice)
            }
            vObj.put("votes", scopedVotesObj)

            if (voteSession.isClosed) {
                val tallyObj = JSONObject()
                voteSession.getOptionTally().forEach { (option, count) ->
                    tallyObj.put(option, count)
                }
                vObj.put("optionTally", tallyObj)
            }

            json.put("activeVotingSession", vObj)
        }

        return json.toString()
    }

    /**
     * Projeção estritamente pública para Cloud Relay.
     * Nunca inclui secretPayload, activeSecretActions, votos individuais abertos, nem preferências privadas.
     */
    fun serializePublicRelaySession(session: LocalRoomSession): String {
        val json = JSONObject()
        json.put("roomCode", session.roomCode)
        json.put("roomInstanceId", session.roomInstanceId)
        json.put("hostDeviceId", session.hostDeviceId)
        json.put("roomState", session.roomState.name)
        json.put("isTvModeEnabled", session.isTvModeEnabled)
        json.put("currentCardText", session.currentCardText)
        json.put("currentTurnPlayerName", session.currentTurnPlayerName)
        json.put("currentTurnDeviceId", session.currentTurnDeviceId)
        json.put("currentTurnPhase", session.currentTurnPhase)
        json.put("currentTurnChoiceType", session.currentTurnChoiceType)
        json.put("currentTargetPlayerName", session.currentTargetPlayerName)
        json.put("isTruthLockedForTurn", session.isTruthLockedForTurn)
        json.put("isDareLockedForTurn", session.isDareLockedForTurn)
        json.put("chaosRemainingForTurn", session.chaosRemainingForTurn)
        json.put("latestNudgeTimestamp", session.latestNudgeTimestamp)
        json.put("snapshot", buildSnapshotJson(session.snapshot))

        val devArray = JSONArray()
        session.devices.forEach { dev ->
            val d = JSONObject()
            d.put("id", dev.id)
            d.put("name", dev.name)
            d.put("role", dev.role.name)
            d.put("avatarEmoji", dev.avatarEmoji)
            d.put("isReady", dev.isReady)
            d.put("playerLevel", dev.playerLevel)
            d.put("connectionStatus", dev.connectionStatus.name)
            devArray.put(d)
        }
        json.put("devices", devArray)
        json.put("activeReactions", buildReactionsArray(session.activeReactions))

        // Only public revealed secret card may ever appear in public relay state
        session.secretPayload?.takeIf { it.isRevealed }?.let { revealedSecret ->
            json.put("secretPayload", buildSecretPayloadJson(revealedSecret))
        }

        // Only aggregate voting metadata (never individual open votes)
        session.activeVotingSession?.let { voteSession ->
            val vObj = JSONObject()
            vObj.put("sessionId", voteSession.sessionId)
            vObj.put("question", voteSession.question)
            vObj.put("isClosed", voteSession.isClosed)
            vObj.put("winningOption", if (voteSession.isClosed) (voteSession.winningOption ?: "") else "")
            vObj.put("totalVotes", voteSession.getTotalVotes())
            val opts = JSONArray()
            voteSession.options.forEach { opts.put(it) }
            vObj.put("options", opts)
            if (voteSession.isClosed) {
                val tallyObj = JSONObject()
                voteSession.getOptionTally().forEach { (option, count) -> tallyObj.put(option, count) }
                vObj.put("optionTally", tallyObj)
            }
            json.put("activeVotingSession", vObj)
        }

        return json.toString()
    }

    /**
     * Serialização completa (uso exclusivo interno / Host). Não deve ser servida diretamente sem filtro por viewer.
     */
    fun serializeSession(session: LocalRoomSession): String {
        val json = JSONObject()
        json.put("roomCode", session.roomCode)
        json.put("roomInstanceId", session.roomInstanceId)
        json.put("hostDeviceId", session.hostDeviceId)
        json.put("roomState", session.roomState.name)
        json.put("isTvModeEnabled", session.isTvModeEnabled)
        json.put("currentCardText", session.currentCardText)
        json.put("currentTurnPlayerName", session.currentTurnPlayerName)
        json.put("currentTurnDeviceId", session.currentTurnDeviceId)
        json.put("currentTurnPhase", session.currentTurnPhase)
        json.put("currentTurnChoiceType", session.currentTurnChoiceType)
        json.put("currentTargetPlayerName", session.currentTargetPlayerName)
        json.put("isTruthLockedForTurn", session.isTruthLockedForTurn)
        json.put("isDareLockedForTurn", session.isDareLockedForTurn)
        json.put("chaosRemainingForTurn", session.chaosRemainingForTurn)
        json.put("latestNudgeDeviceId", session.latestNudgeDeviceId ?: "")
        json.put("latestNudgeTimestamp", session.latestNudgeTimestamp)
        json.put("snapshot", buildSnapshotJson(session.snapshot))

        val devArray = JSONArray()
        session.devices.forEach { dev ->
            val d = JSONObject()
            d.put("id", dev.id)
            d.put("name", dev.name)
            d.put("role", dev.role.name)
            d.put("avatarEmoji", dev.avatarEmoji)
            d.put("isReady", dev.isReady)
            d.put("gender", dev.gender)
            d.put("physicalPreference", dev.physicalPreference)
            d.put("digitalPreferences", dev.digitalPreferences.toJson())
            d.put("playerLevel", dev.playerLevel)
            d.put("connectionStatus", dev.connectionStatus.name)
            devArray.put(d)
        }
        json.put("devices", devArray)
        json.put("activeReactions", buildReactionsArray(session.activeReactions))

        session.secretPayload?.let { secret ->
            json.put("secretPayload", buildSecretPayloadJson(secret))
        }

        session.activeVotingSession?.let { voteSession ->
            val vObj = JSONObject()
            vObj.put("sessionId", voteSession.sessionId)
            vObj.put("question", voteSession.question)
            vObj.put("isClosed", voteSession.isClosed)
            vObj.put("winningOption", voteSession.winningOption ?: "")

            val opts = JSONArray()
            voteSession.options.forEach { opts.put(it) }
            vObj.put("options", opts)

            val votesObj = JSONObject()
            voteSession.votes.forEach { (voter, choice) -> votesObj.put(voter, choice) }
            vObj.put("votes", votesObj)

            json.put("activeVotingSession", vObj)
        }

        return json.toString()
    }

    private fun parseRoomState(raw: String): RoomState {
        return when (raw.trim().uppercase()) {
            "WAITING" -> RoomState.LOBBY_WAITING
            "READY" -> RoomState.READY_TO_START
            "IN_PROGRESS" -> RoomState.GAME_IN_PROGRESS
            "CLOSED" -> RoomState.ENDED
            else -> runCatching { RoomState.valueOf(raw.trim().uppercase()) }.getOrDefault(RoomState.LOBBY_WAITING)
        }
    }

    fun deserializeSession(jsonStr: String): LocalRoomSession? {
        return try {
            val json = JSONObject(jsonStr)
            val roomCode = json.optString("roomCode", "")
            val roomInstanceId = json.optString("roomInstanceId", "").ifBlank { "room_$roomCode" }
            val hostDeviceId = json.optString("hostDeviceId", "")
            val roomState = parseRoomState(json.optString("roomState", RoomState.LOBBY_WAITING.name))
            val isTvMode = json.optBoolean("isTvModeEnabled", false)
            val currentCardText = json.optString("currentCardText", "")
            val currentTurnPlayerName = json.optString("currentTurnPlayerName", "")
            val currentTurnDeviceId = json.optString("currentTurnDeviceId", "")
            val currentTurnPhase = json.optString("currentTurnPhase", "")
            val currentTurnChoiceType = json.optString("currentTurnChoiceType", "")
            val currentTargetPlayerName = json.optString("currentTargetPlayerName", "")
            val isTruthLockedForTurn = json.optBoolean("isTruthLockedForTurn", false)
            val isDareLockedForTurn = json.optBoolean("isDareLockedForTurn", false)
            val chaosRemainingForTurn = json.optInt("chaosRemainingForTurn", 2)
            val latestNudgeDeviceId = json.optString("latestNudgeDeviceId", "").takeIf { it.isNotBlank() }
            val latestNudgeTimestamp = json.optLong("latestNudgeTimestamp", 0L)

            val devicesList = mutableListOf<ConnectedDevice>()
            val devArray = json.optJSONArray("devices")
            if (devArray != null) {
                for (i in 0 until devArray.length()) {
                    val d = devArray.getJSONObject(i)
                    val role = runCatching {
                        DeviceRole.valueOf(d.optString("role", DeviceRole.GUEST.name))
                    }.getOrDefault(DeviceRole.GUEST)
                    val connStatus = runCatching {
                        ParticipantConnectionStatus.valueOf(
                            d.optString("connectionStatus", ParticipantConnectionStatus.CONNECTED.name)
                        )
                    }.getOrDefault(ParticipantConnectionStatus.CONNECTED)
                    devicesList.add(
                        ConnectedDevice(
                            id = d.optString("id", ""),
                            name = d.optString("name", "Jogador"),
                            role = role,
                            avatarEmoji = d.optString("avatarEmoji", "😃"),
                            isReady = d.optBoolean("isReady", false),
                            gender = d.optString("gender", "Não informado").ifBlank { "Não informado" },
                            physicalPreference = d.optString("physicalPreference", ""),
                            playerLevel = d.optInt("playerLevel", 1).coerceAtLeast(1),
                            connectionStatus = connStatus,
                            digitalPreferences = com.example.domain.DigitalInteractionPreferences.fromJson(
                                d.optJSONObject("digitalPreferences")
                            )
                        )
                    )
                }
            }

            val reactionsList = mutableListOf<LiveReaction>()
            val reactArray = json.optJSONArray("activeReactions")
            if (reactArray != null) {
                for (i in 0 until reactArray.length()) {
                    val r = reactArray.getJSONObject(i)
                    reactionsList.add(
                        LiveReaction(
                            id = r.optString("id", ""),
                            senderName = r.optString("senderName", "Jogador"),
                            emoji = r.optString("emoji", "🔥"),
                            timestamp = r.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }

            var secretPayload: SecretCardPayload? = null
            if (json.has("secretPayload") && !json.isNull("secretPayload")) {
                val sObj = json.getJSONObject("secretPayload")
                secretPayload = SecretCardPayload(
                    cardId = sObj.optString("cardId", ""),
                    senderName = sObj.optString("senderName", "Anfitrião"),
                    targetPlayerId = sObj.optString("targetPlayerId", ""),
                    targetPlayerName = sObj.optString("targetPlayerName", ""),
                    title = sObj.optString("title", ""),
                    challengeText = sObj.optString("challengeText", ""),
                    secretType = sObj.optString("secretType", "DESAFIO_SECRETO"),
                    isCompleted = sObj.optBoolean("isCompleted", false),
                    isRevealed = sObj.optBoolean("isRevealed", false)
                )
            }

            var activeVotingSession: VotingSessionPayload? = null
            if (json.has("activeVotingSession") && !json.isNull("activeVotingSession")) {
                val vObj = json.getJSONObject("activeVotingSession")
                val optsList = mutableListOf<String>()
                val optsArray = vObj.optJSONArray("options")
                if (optsArray != null) {
                    for (i in 0 until optsArray.length()) {
                        optsList.add(optsArray.getString(i))
                    }
                }

                val votesMap = mutableMapOf<String, String>()
                val votesObj = vObj.optJSONObject("votes")
                if (votesObj != null) {
                    val keys = votesObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        votesMap[key] = votesObj.getString(key)
                    }
                }

                activeVotingSession = VotingSessionPayload(
                    sessionId = vObj.optString("sessionId", ""),
                    question = vObj.optString("question", ""),
                    options = optsList,
                    votes = votesMap,
                    isClosed = vObj.optBoolean("isClosed", false),
                    winningOption = vObj.optString("winningOption", "").takeIf { it.isNotBlank() }
                )
            }

            var snapshot = RoomSessionSnapshot()
            if (json.has("snapshot") && !json.isNull("snapshot")) {
                val snapObj = json.getJSONObject("snapshot")
                val rulesMap = mutableMapOf<String, Boolean>()
                val rulesObj = snapObj.optJSONObject("gameRules")
                if (rulesObj != null) {
                    val keys = rulesObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        rulesMap[key] = rulesObj.getBoolean(key)
                    }
                }
                snapshot = RoomSessionSnapshot(
                    roomName = snapObj.optString("roomName", "Sala do Anfitrião"),
                    hostName = snapObj.optString("hostName", "Anfitrião"),
                    selectedPack = snapObj.optString("selectedPack", "🎲 Clássico"),
                    intensityLevel = snapObj.optInt("intensityLevel", 3),
                    atmosphereTheme = snapObj.optString("atmosphereTheme", "🎉 Festa"),
                    gameRules = if (rulesMap.isNotEmpty()) rulesMap else snapshot.gameRules,
                    timeLimitSeconds = snapObj.optInt("timeLimitSeconds", 60),
                    totalRounds = snapObj.optInt("totalRounds", 10),
                    currentRoundNumber = snapObj.optInt("currentRoundNumber", 1),
                    countdownSeconds = snapObj.optInt("countdownSeconds", 0)
                )
            }

            LocalRoomSession(
                roomCode = roomCode,
                roomInstanceId = roomInstanceId,
                hostDeviceId = hostDeviceId,
                roomState = roomState,
                devices = devicesList,
                snapshot = snapshot,
                isTvModeEnabled = isTvMode,
                activeReactions = reactionsList,
                secretPayload = secretPayload,
                activeVotingSession = activeVotingSession,
                currentCardText = currentCardText,
                currentTurnPlayerName = currentTurnPlayerName,
                currentTurnDeviceId = currentTurnDeviceId,
                currentTurnPhase = currentTurnPhase,
                currentTurnChoiceType = currentTurnChoiceType,
                currentTargetPlayerName = currentTargetPlayerName,
                isTruthLockedForTurn = isTruthLockedForTurn,
                isDareLockedForTurn = isDareLockedForTurn,
                chaosRemainingForTurn = chaosRemainingForTurn,
                latestNudgeDeviceId = latestNudgeDeviceId,
                latestNudgeTimestamp = latestNudgeTimestamp
            )
        } catch (_: Exception) {
            null
        }
    }
}
