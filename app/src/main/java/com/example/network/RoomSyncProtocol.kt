package com.example.network

import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LiveReaction
import com.example.ui.gameengine.LiveVote
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.example.ui.gameengine.SecretCardPayload
import com.example.ui.gameengine.VotingSessionPayload
import org.json.JSONArray
import org.json.JSONObject

/**
 * Protocol messages and JSON serialization for real local network communication.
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
        LEAVE_ROOM,
        PING,
        PONG
    }

    data class NetMessage(
        val type: MessageType,
        val senderId: String = "",
        val roomCode: String = "",
        val payloadJson: String = ""
    ) {
        fun toJson(): String {
            val json = JSONObject()
            json.put("type", type.name)
            json.put("senderId", senderId)
            json.put("roomCode", roomCode)
            json.put("payload", payloadJson)
            return json.toString()
        }

        companion object {
            fun parse(rawJson: String): NetMessage? {
                return try {
                    val json = JSONObject(rawJson)
                    val type = MessageType.valueOf(json.optString("type", MessageType.PING.name))
                    val senderId = json.optString("senderId", "")
                    val roomCode = json.optString("roomCode", "")
                    val payload = json.optString("payload", "")
                    NetMessage(type, senderId, roomCode, payload)
                } catch (e: Exception) {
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

    fun buildWebGuestUrl(hostIp: String, webPort: Int, pin: String): String {
        return "http://$hostIp:$webPort/?pin=$pin"
    }

    fun parseRoomAddress(rawInput: String): ParsedRoomAddress {
        val clean = rawInput.trim()
        if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            val withoutScheme = clean.substringAfter("://")
            val authority = withoutScheme.substringBefore("/")
            val query = withoutScheme.substringAfter("?", "")
            val ip = authority.substringBefore(":").ifBlank { "127.0.0.1" }
            val pinFromQuery = query.split("&")
                .firstOrNull { it.startsWith("pin=", ignoreCase = true) }
                ?.substringAfter("=")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val pin = pinFromQuery ?: withoutScheme.substringAfterLast("/").substringBefore("?").ifBlank { "1234" }
            return ParsedRoomAddress(hostIp = ip, port = DEFAULT_PORT, pin = pin)
        } else if (clean.startsWith(URI_SCHEME)) {
            val stripped = clean.removePrefix(URI_SCHEME)
            val parts = stripped.split("/")
            if (parts.isNotEmpty()) {
                val ipPort = parts[0].split(":")
                val pin = if (parts.size > 1) parts[1] else "1234"
                val ip = ipPort.getOrNull(0) ?: "127.0.0.1"
                val port = ipPort.getOrNull(1)?.toIntOrNull() ?: DEFAULT_PORT
                return ParsedRoomAddress(ip, port, pin)
            }
        } else if (clean.contains(":")) {
            val parts = clean.split("/")
            val ipPort = parts[0].split(":")
            val pin = if (parts.size > 1) parts[1] else "1234"
            val ip = ipPort.getOrNull(0) ?: "127.0.0.1"
            val port = ipPort.getOrNull(1)?.toIntOrNull() ?: DEFAULT_PORT
            return ParsedRoomAddress(ip, port, pin)
        }

        // Standard 4-digit PIN fallback
        return ParsedRoomAddress(hostIp = null, port = DEFAULT_PORT, pin = clean)
    }

    // --- JSON Converters for LocalRoomSession ---

    fun serializeSession(session: LocalRoomSession): String {
        val json = JSONObject()
        json.put("roomCode", session.roomCode)
        json.put("hostDeviceId", session.hostDeviceId)
        json.put("roomState", session.roomState.name)
        json.put("isTvModeEnabled", session.isTvModeEnabled)
        json.put("currentCardText", session.currentCardText)
        json.put("currentTurnPlayerName", session.currentTurnPlayerName)
        json.put("latestNudgeDeviceId", session.latestNudgeDeviceId ?: "")
        json.put("latestNudgeTimestamp", session.latestNudgeTimestamp)

        // Room Session Snapshot
        val snapObj = JSONObject()
        snapObj.put("roomName", session.snapshot.roomName)
        snapObj.put("hostName", session.snapshot.hostName)
        snapObj.put("selectedPack", session.snapshot.selectedPack)
        snapObj.put("intensityLevel", session.snapshot.intensityLevel)
        snapObj.put("atmosphereTheme", session.snapshot.atmosphereTheme)
        snapObj.put("timeLimitSeconds", session.snapshot.timeLimitSeconds)
        snapObj.put("totalRounds", session.snapshot.totalRounds)
        snapObj.put("currentRoundNumber", session.snapshot.currentRoundNumber)
        snapObj.put("countdownSeconds", session.snapshot.countdownSeconds)

        val rulesObj = JSONObject()
        session.snapshot.gameRules.forEach { (rule, enabled) -> rulesObj.put(rule, enabled) }
        snapObj.put("gameRules", rulesObj)

        json.put("snapshot", snapObj)

        // Devices
        val devArray = JSONArray()
        session.devices.forEach { dev ->
            val d = JSONObject()
            d.put("id", dev.id)
            d.put("name", dev.name)
            d.put("role", dev.role.name)
            d.put("avatarEmoji", dev.avatarEmoji)
            d.put("isReady", dev.isReady)
            devArray.put(d)
        }
        json.put("devices", devArray)

        // Active Reactions
        val reactArray = JSONArray()
        session.activeReactions.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("senderName", r.senderName)
            obj.put("emoji", r.emoji)
            obj.put("timestamp", r.timestamp)
            reactArray.put(obj)
        }
        json.put("activeReactions", reactArray)

        // Active Secret Payload
        session.secretPayload?.let { secret ->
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
            json.put("secretPayload", sObj)
        }

        // Active Voting Session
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

    fun deserializeSession(jsonStr: String): LocalRoomSession? {
        return try {
            val json = JSONObject(jsonStr)
            val roomCode = json.optString("roomCode", "")
            val hostDeviceId = json.optString("hostDeviceId", "")
            val roomState = try {
                RoomState.valueOf(json.optString("roomState", RoomState.LOBBY_WAITING.name))
            } catch (e: Exception) {
                RoomState.LOBBY_WAITING
            }
            val isTvMode = json.optBoolean("isTvModeEnabled", false)
            val currentCardText = json.optString("currentCardText", "")
            val currentTurnPlayerName = json.optString("currentTurnPlayerName", "")
            val latestNudgeDeviceId = json.optString("latestNudgeDeviceId", "").takeIf { it.isNotBlank() }
            val latestNudgeTimestamp = json.optLong("latestNudgeTimestamp", 0L)

            // Devices
            val devicesList = mutableListOf<ConnectedDevice>()
            val devArray = json.optJSONArray("devices")
            if (devArray != null) {
                for (i in 0 until devArray.length()) {
                    val d = devArray.getJSONObject(i)
                    val role = try {
                        DeviceRole.valueOf(d.optString("role", DeviceRole.GUEST.name))
                    } catch (e: Exception) {
                        DeviceRole.GUEST
                    }
                    devicesList.add(
                        ConnectedDevice(
                            id = d.optString("id", ""),
                            name = d.optString("name", "Jogador"),
                            role = role,
                            avatarEmoji = d.optString("avatarEmoji", "😃"),
                            isReady = d.optBoolean("isReady", false)
                        )
                    )
                }
            }

            // Reactions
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

            // Secret payload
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

            // Voting session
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

            // Snapshot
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
                latestNudgeDeviceId = latestNudgeDeviceId,
                latestNudgeTimestamp = latestNudgeTimestamp
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
