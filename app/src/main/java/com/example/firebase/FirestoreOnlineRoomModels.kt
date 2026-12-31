package com.example.firebase

import androidx.annotation.Keep
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LiveReaction
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.example.ui.gameengine.VotingSessionPayload
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class OnlineRoomDoc(
    @DocumentId val docId: String = "",
    val roomCode: String = "",
    val roomInstanceId: String = "",
    val hostUid: String = "",
    val hostDeviceId: String = "",
    val memberUids: List<String> = emptyList(),
    val roomState: String = "LOBBY_WAITING",
    val selectedPack: String = "🎲 Clássico",
    val intensityLevel: Int = 3,
    val atmosphereTheme: String = "🎉 Festa",
    val timeLimitSeconds: Int = 60,
    val countdownSeconds: Int = 0,
    val currentRoundNumber: Int = 0,
    val currentCardText: String = "",
    val currentTurnPlayerName: String = "",
    val currentTurnDeviceId: String = "",
    val currentTurnPhase: String = "IDLE",
    val currentTurnChoiceType: String = "",
    val currentTargetPlayerName: String = "",
    val truthLocked: Boolean = false,
    val dareLocked: Boolean = false,
    val chaosRemaining: Int = 2,
    val tvModeEnabled: Boolean = false,
    val latestNudgeTimestamp: Long = 0L,
    val latestNudgeDeviceId: String = "",
    val devicesJson: String = "[]",
    val reactionsJson: String = "[]",
    val voteStateJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomActionDoc(
    @DocumentId val actionId: String = "",
    val senderUid: String = "",
    val hostUid: String = "",
    val senderDeviceId: String = "",
    val roomCode: String = "",
    val roomInstanceId: String = "",
    val actionType: String = "",
    val payloadJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val displayName: String = "Jogador",
    val avatarEmoji: String = "🔥",
    val gender: String = "UNSPECIFIED",
    val physicalPreference: String = "UNSPECIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemberConsentDoc(
    @DocumentId val docId: String = "",
    val memberUid: String = "",
    val hostUid: String = "",
    val deviceId: String = "",
    val roomCode: String = "",
    val roomInstanceId: String = "",
    val adultConfirmed18Plus: Boolean = false,
    val allowText: Boolean = false,
    val allowSendAudio: Boolean = false,
    val allowReceiveAudio: Boolean = false,
    val allowSendPhoto: Boolean = false,
    val allowReceivePhoto: Boolean = false,
    val allowSendRecordedVideo: Boolean = false,
    val allowReceiveRecordedVideo: Boolean = false,
    val allowVideoCall: Boolean = false,
    val revision: Long = 0L,
    val confirmedRevision: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDigitalPreferences(): com.example.domain.DigitalInteractionPreferences =
        com.example.domain.DigitalInteractionPreferences(
            adultConfirmed18Plus = adultConfirmed18Plus,
            allowText = allowText,
            allowSendAudio = allowSendAudio,
            allowReceiveAudio = allowReceiveAudio,
            allowSendPhoto = allowSendPhoto,
            allowReceivePhoto = allowReceivePhoto,
            allowSendRecordedVideo = allowSendRecordedVideo,
            allowReceiveRecordedVideo = allowReceiveRecordedVideo,
            allowVideoCall = allowVideoCall
        )
}

object OnlineRoomSerializer {

    private val allowedTurnPhases = setOf(
        "IDLE",
        "WAITING_ROUND",
        "SELECTING_PLAYER",
        "PLAYER_REVEAL",
        "GAME_MASTER_INTRO",
        "PLAYER_CONFIRMATION",
        "CONTENT_SELECTION",
        "CONTENT_PRESENTATION",
        "PLAYER_ACTION",
        "RESULT_PROCESSING",
        "ROUND_SUMMARY",
        "NEXT_ROUND"
    )

    fun normalizeRoomStateForFirestore(state: RoomState): String = when (state) {
        RoomState.CREATING, RoomState.LOBBY_WAITING -> "LOBBY_WAITING"
        RoomState.CONFIGURING -> "CONFIGURING"
        RoomState.READY_TO_START -> "READY_TO_START"
        RoomState.GAME_IN_PROGRESS, RoomState.ROUND_SUMMARY, RoomState.PAUSED, RoomState.HOST_UNSTABLE -> "GAME_IN_PROGRESS"
        RoomState.ENDED, RoomState.HOST_TIMEOUT -> "ENDED"
    }

    fun parseRoomStateFromFirestore(raw: String?): RoomState = when (raw?.trim()?.uppercase()) {
        "CONFIGURING" -> RoomState.CONFIGURING
        "READY_TO_START" -> RoomState.READY_TO_START
        "GAME_IN_PROGRESS" -> RoomState.GAME_IN_PROGRESS
        "ENDED" -> RoomState.ENDED
        else -> RoomState.LOBBY_WAITING
    }

    fun normalizeTurnPhaseForFirestore(raw: String): String {
        val normalized = raw.trim().uppercase()
        return if (normalized in allowedTurnPhases) normalized else "IDLE"
    }

    fun parseTurnPhaseFromFirestore(raw: String?): String {
        val normalized = raw?.trim()?.uppercase().orEmpty()
        return if (normalized == "IDLE" || normalized !in allowedTurnPhases) "" else normalized
    }

    fun serializeDevices(devices: List<ConnectedDevice>): String {
        val arr = JSONArray()
        devices.take(12).forEach { dev ->
            arr.put(
                JSONObject().apply {
                    put("id", dev.id.take(64))
                    put("name", dev.name.take(40))
                    put("role", dev.role.name)
                    put("avatarEmoji", dev.avatarEmoji.take(12))
                    put("ready", dev.isReady)
                    put("score", dev.score)
                    put("specialCardsCount", dev.specialCardsCount)
                    put("gender", dev.gender.take(24))
                    put("physicalPreference", dev.physicalPreference.take(16))
                    put("playerLevel", dev.playerLevel)
                    put("connectionStatus", dev.connectionStatus.name)
                }
            )
        }
        return arr.toString().take(16000)
    }

    fun deserializeDevices(json: String?): List<ConnectedDevice> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val role = runCatching {
                        DeviceRole.valueOf(obj.optString("role", DeviceRole.GUEST.name))
                    }.getOrDefault(DeviceRole.GUEST)
                    val connStatus = runCatching {
                        ParticipantConnectionStatus.valueOf(
                            obj.optString("connectionStatus", ParticipantConnectionStatus.CONNECTED.name)
                        )
                    }.getOrDefault(ParticipantConnectionStatus.CONNECTED)
                    add(
                        ConnectedDevice(
                            id = obj.optString("id", ""),
                            name = obj.optString("name", "Jogador"),
                            role = role,
                            avatarEmoji = obj.optString("avatarEmoji", "🔥"),
                            isReady = obj.optBoolean("ready", false),
                            score = obj.optInt("score", 0),
                            specialCardsCount = obj.optInt("specialCardsCount", 2),
                            gender = obj.optString("gender", "Não informado"),
                            physicalPreference = obj.optString("physicalPreference", ""),
                            playerLevel = obj.optInt("playerLevel", 1).coerceAtLeast(1),
                            connectionStatus = connStatus
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeReactions(reactions: List<LiveReaction>): String {
        val arr = JSONArray()
        reactions.take(20).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id.take(48))
                    put("senderName", r.senderName.take(40))
                    put("emoji", r.emoji.take(12))
                    put("timestamp", r.timestamp)
                }
            )
        }
        return arr.toString().take(8000)
    }

    fun deserializeReactions(json: String?): List<LiveReaction> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        LiveReaction(
                            id = obj.optString("id", ""),
                            senderName = obj.optString("senderName", "Jogador"),
                            emoji = obj.optString("emoji", "🔥"),
                            timestamp = obj.optLong("timestamp", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun serializeVoteSession(vote: VotingSessionPayload?): String {
        if (vote == null) return ""
        return JSONObject().apply {
            put("sessionId", vote.sessionId.take(64))
            put("question", vote.question.take(200))
            put("options", JSONArray(vote.options.take(12)))
            put("votes", JSONObject().apply {
                vote.votes.forEach { (k, v) -> put(k, v) }
            })
            put("closed", vote.isClosed)
            if (vote.winningOption != null) put("winningOption", vote.winningOption)
        }.toString().take(4000)
    }

    fun deserializeVoteSession(json: String?): VotingSessionPayload? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(json)
            val optionsArr = obj.optJSONArray("options") ?: JSONArray()
            val options = buildList {
                for (i in 0 until optionsArr.length()) {
                    add(optionsArr.optString(i, ""))
                }
            }.filter { it.isNotBlank() }
            val votesObj = obj.optJSONObject("votes") ?: JSONObject()
            val votes = buildMap {
                val keys = votesObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, votesObj.optString(k, ""))
                }
            }
            VotingSessionPayload(
                sessionId = obj.optString("sessionId", ""),
                question = obj.optString("question", ""),
                options = options,
                votes = votes,
                isClosed = obj.optBoolean("closed", false),
                winningOption = obj.optString("winningOption", "").ifBlank { null }
            )
        }.getOrNull()
    }

    fun buildCreateRoomMap(
        session: LocalRoomSession,
        hostUid: String
    ): Map<String, Any> {
        return buildHostStateUpdateMap(session) + mapOf(
            "roomCode" to session.roomCode.take(8),
            "roomInstanceId" to session.roomInstanceId.take(64),
            "hostUid" to hostUid.take(128),
            "hostDeviceId" to session.hostDeviceId.take(64),
            "memberUids" to listOf(hostUid.take(128)),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    /**
     * Builds the partial update map for authoritative Host session publication.
     * Deliberately excludes `memberUids` so concurrent guest `arrayUnion` joins
     * can NEVER be overwritten by an in-memory Host snapshot.
     */
    fun buildHostStateUpdateMap(
        session: LocalRoomSession
    ): Map<String, Any> {
        return mapOf(
            "roomState" to normalizeRoomStateForFirestore(session.roomState),
            "selectedPack" to session.snapshot.selectedPack.take(64),
            "intensityLevel" to session.snapshot.intensityLevel.coerceIn(1, 5),
            "atmosphereTheme" to session.snapshot.atmosphereTheme.take(64),
            "timeLimitSeconds" to session.snapshot.timeLimitSeconds.coerceIn(0, 600),
            "countdownSeconds" to session.snapshot.countdownSeconds.coerceIn(0, 10),
            "currentRoundNumber" to session.snapshot.currentRoundNumber.coerceIn(0, 10000),
            "currentCardText" to session.currentCardText.take(2000),
            "currentTurnPlayerName" to session.currentTurnPlayerName.take(64),
            "currentTurnDeviceId" to session.currentTurnDeviceId.take(64),
            "currentTurnPhase" to normalizeTurnPhaseForFirestore(session.currentTurnPhase),
            "currentTurnChoiceType" to session.currentTurnChoiceType.take(32),
            "currentTargetPlayerName" to session.currentTargetPlayerName.take(64),
            "truthLocked" to session.isTruthLockedForTurn,
            "dareLocked" to session.isDareLockedForTurn,
            "chaosRemaining" to session.chaosRemainingForTurn.coerceIn(0, 10),
            "tvModeEnabled" to session.isTvModeEnabled,
            "latestNudgeTimestamp" to session.latestNudgeTimestamp.coerceAtLeast(0L),
            "latestNudgeDeviceId" to (session.latestNudgeDeviceId ?: "").take(64),
            "devicesJson" to serializeDevices(session.devices),
            "reactionsJson" to serializeReactions(session.activeReactions),
            "voteStateJson" to serializeVoteSession(session.activeVotingSession),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildUpdateRoomMap(
        session: LocalRoomSession
    ): Map<String, Any> = buildHostStateUpdateMap(session)

    fun toLocalRoomSession(doc: OnlineRoomDoc): LocalRoomSession {
        val devices = deserializeDevices(doc.devicesJson)
        val reactions = deserializeReactions(doc.reactionsJson)
        val voteSession = deserializeVoteSession(doc.voteStateJson)
        val hostName = devices.find { it.id == doc.hostDeviceId }?.name ?: "Anfitrião"
        return LocalRoomSession(
            roomCode = doc.roomCode.ifBlank { doc.docId },
            hostDeviceId = doc.hostDeviceId,
            roomState = parseRoomStateFromFirestore(doc.roomState),
            devices = devices,
            snapshot = RoomSessionSnapshot(
                roomName = "Sala Online #${doc.roomCode.ifBlank { doc.docId }}",
                hostName = hostName,
                selectedPack = doc.selectedPack,
                intensityLevel = doc.intensityLevel.coerceIn(1, 5),
                atmosphereTheme = doc.atmosphereTheme,
                timeLimitSeconds = doc.timeLimitSeconds.coerceIn(0, 600),
                currentRoundNumber = doc.currentRoundNumber.coerceAtLeast(0),
                countdownSeconds = doc.countdownSeconds.coerceIn(0, 10)
            ),
            currentCardText = doc.currentCardText,
            currentTurnPlayerName = doc.currentTurnPlayerName,
            currentTurnDeviceId = doc.currentTurnDeviceId,
            currentTurnPhase = parseTurnPhaseFromFirestore(doc.currentTurnPhase),
            currentTurnChoiceType = doc.currentTurnChoiceType,
            currentTargetPlayerName = doc.currentTargetPlayerName,
            isTruthLockedForTurn = doc.truthLocked,
            isDareLockedForTurn = doc.dareLocked,
            chaosRemainingForTurn = doc.chaosRemaining.coerceIn(0, 10),
            activeVotingSession = voteSession,
            activeReactions = reactions,
            isTvModeEnabled = doc.tvModeEnabled,
            latestNudgeDeviceId = doc.latestNudgeDeviceId.ifBlank { null },
            latestNudgeTimestamp = doc.latestNudgeTimestamp,
            roomInstanceId = doc.roomInstanceId
        )
    }

    fun mapGenderToRuleEnum(raw: String): String = when (raw.trim().lowercase()) {
        "feminino", "female", "mulher" -> "FEMALE"
        "masculino", "male", "homem" -> "MALE"
        "outro", "other" -> "OTHER"
        else -> "UNSPECIFIED"
    }

    fun mapPhysicalPrefToRuleEnum(raw: String): String = when (raw.trim()) {
        "⚪" -> "NO_PHYSICAL"
        "🟦" -> "WOMEN_ONLY"
        "🟥" -> "MEN_ONLY"
        "🟪" -> "ANY_PARTICIPANT"
        else -> "UNSPECIFIED"
    }

    fun buildMemberConsentCreateMap(
        memberUid: String,
        hostUid: String,
        deviceId: String,
        roomCode: String,
        roomInstanceId: String,
        preferences: com.example.domain.DigitalInteractionPreferences,
        revision: Long,
        confirmedRevision: Long
    ): Map<String, Any> {
        val safeRev = revision.coerceIn(1L, 100000L)
        val safeConfirmed = confirmedRevision.coerceIn(0L, safeRev)
        return mapOf(
            "memberUid" to memberUid.take(128),
            "hostUid" to hostUid.take(128),
            "deviceId" to deviceId.take(64),
            "roomCode" to roomCode.take(8),
            "roomInstanceId" to roomInstanceId.take(64),
            "adultConfirmed18Plus" to preferences.adultConfirmed18Plus,
            "allowText" to preferences.allowText,
            "allowSendAudio" to preferences.allowSendAudio,
            "allowReceiveAudio" to preferences.allowReceiveAudio,
            "allowSendPhoto" to preferences.allowSendPhoto,
            "allowReceivePhoto" to preferences.allowReceivePhoto,
            "allowSendRecordedVideo" to preferences.allowSendRecordedVideo,
            "allowReceiveRecordedVideo" to preferences.allowReceiveRecordedVideo,
            "allowVideoCall" to preferences.allowVideoCall,
            "revision" to safeRev,
            "confirmedRevision" to safeConfirmed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildMemberConsentOwnerUpdateMap(
        preferences: com.example.domain.DigitalInteractionPreferences,
        revision: Long,
        isHostSelf: Boolean
    ): Map<String, Any> {
        val safeRev = revision.coerceIn(1L, 100000L)
        val base = mutableMapOf<String, Any>(
            "adultConfirmed18Plus" to preferences.adultConfirmed18Plus,
            "allowText" to preferences.allowText,
            "allowSendAudio" to preferences.allowSendAudio,
            "allowReceiveAudio" to preferences.allowReceiveAudio,
            "allowSendPhoto" to preferences.allowSendPhoto,
            "allowReceivePhoto" to preferences.allowReceivePhoto,
            "allowSendRecordedVideo" to preferences.allowSendRecordedVideo,
            "allowReceiveRecordedVideo" to preferences.allowReceiveRecordedVideo,
            "allowVideoCall" to preferences.allowVideoCall,
            "revision" to safeRev,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isHostSelf) {
            base["confirmedRevision"] = safeRev
        }
        return base
    }

    fun buildMemberConsentHostConfirmMap(confirmedRevision: Long): Map<String, Any> {
        return mapOf(
            "confirmedRevision" to confirmedRevision.coerceIn(0L, 100000L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun mapRuleEnumToGender(raw: String?): String = when (raw?.trim()?.uppercase()) {
        "FEMALE" -> "Feminino"
        "MALE" -> "Masculino"
        else -> "Masculino"
    }
}
