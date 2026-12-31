package com.example

import com.example.firebase.OnlineRoomDoc
import com.example.firebase.OnlineRoomSerializer
import com.example.firebase.OnlineRoomTransportController
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LiveReaction
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.example.ui.gameengine.RoundState
import com.example.ui.gameengine.VotingSessionPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class OnlineFirebaseRoomSerializerTest {

    @Test
    fun buildCreateRoomMap_matchesFirestoreRulesSchemaExactly() {
        val expectedKeys = setOf(
            "roomCode",
            "roomInstanceId",
            "hostUid",
            "hostDeviceId",
            "memberUids",
            "roomState",
            "selectedPack",
            "intensityLevel",
            "atmosphereTheme",
            "timeLimitSeconds",
            "countdownSeconds",
            "currentRoundNumber",
            "currentCardText",
            "currentTurnPlayerName",
            "currentTurnDeviceId",
            "currentTurnPhase",
            "currentTurnChoiceType",
            "currentTargetPlayerName",
            "truthLocked",
            "dareLocked",
            "chaosRemaining",
            "tvModeEnabled",
            "latestNudgeTimestamp",
            "latestNudgeDeviceId",
            "devicesJson",
            "reactionsJson",
            "voteStateJson",
            "createdAt",
            "updatedAt"
        )

        val session = LocalRoomSession(
            roomCode = "4821",
            hostDeviceId = "DEV_1001",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(
                    id = "DEV_1001",
                    name = "Salomão",
                    role = DeviceRole.HOST,
                    avatarEmoji = "👑",
                    isReady = true,
                    gender = "Masculino",
                    physicalPreference = "🟪",
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                )
            ),
            snapshot = RoomSessionSnapshot(
                selectedPack = "❤️ Casal",
                intensityLevel = 3,
                atmosphereTheme = "❤️ Romântico",
                timeLimitSeconds = 60,
                currentRoundNumber = 1
            ),
            currentTurnPhase = RoundState.CONTENT_SELECTION.name,
            isTruthLockedForTurn = true,
            isDareLockedForTurn = false,
            chaosRemainingForTurn = 2
        )

        val createMap = OnlineRoomSerializer.buildCreateRoomMap(session, hostUid = "uid_host_1")
        assertEquals(expectedKeys, createMap.keys)
        assertEquals("CONTENT_SELECTION", createMap["currentTurnPhase"])
        assertEquals(true, createMap["truthLocked"])
        assertEquals(false, createMap["dareLocked"])
        assertFalse(createMap.keys.any { it.startsWith("is") })
    }

    @Test
    fun allRoundStates_roundTripThroughOnlineRoomSerializer() {
        RoundState.entries.forEach { roundState ->
            val normalized = OnlineRoomSerializer.normalizeTurnPhaseForFirestore(roundState.name)
            assertEquals(roundState.name, normalized)
            assertEquals(roundState.name, OnlineRoomSerializer.parseTurnPhaseFromFirestore(normalized))
        }
        assertEquals("IDLE", OnlineRoomSerializer.normalizeTurnPhaseForFirestore(""))
        assertEquals("", OnlineRoomSerializer.parseTurnPhaseFromFirestore("IDLE"))
    }

    @Test
    fun onlineRoomDoc_toLocalRoomSession_preservesDevicesReactionsAndVotes() {
        val devices = listOf(
            ConnectedDevice(
                id = "DEV_1001",
                name = "Anfitrião",
                role = DeviceRole.HOST,
                avatarEmoji = "👑",
                isReady = true,
                gender = "Masculino",
                physicalPreference = "🟪"
            ),
            ConnectedDevice(
                id = "CLOUD_guest123",
                name = "Convidado",
                role = DeviceRole.GUEST,
                avatarEmoji = "🔥",
                isReady = true,
                gender = "Feminino",
                physicalPreference = "⚪"
            )
        )
        val reactions = listOf(
            LiveReaction(id = "r1", senderName = "Convidado", emoji = "🔥", timestamp = 123456L)
        )
        val vote = VotingSessionPayload(
            sessionId = "VOTE_1",
            question = "Quem paga a rodada?",
            options = listOf("Anfitrião", "Convidado"),
            votes = mapOf("CLOUD_guest123" to "Anfitrião"),
            isClosed = false
        )

        val doc = OnlineRoomDoc(
            docId = "7742",
            roomCode = "7742",
            roomInstanceId = "inst-xyz",
            hostUid = "uid_host",
            hostDeviceId = "DEV_1001",
            memberUids = listOf("uid_host", "uid_guest"),
            roomState = "GAME_IN_PROGRESS",
            selectedPack = "🎉 Festa",
            intensityLevel = 4,
            atmosphereTheme = "🔥 Picante",
            timeLimitSeconds = 45,
            currentRoundNumber = 3,
            currentCardText = "Faça um brinde dramático.",
            currentTurnPlayerName = "Convidado",
            currentTurnDeviceId = "CLOUD_guest123",
            currentTurnPhase = RoundState.CONTENT_PRESENTATION.name,
            currentTurnChoiceType = "DARE",
            truthLocked = false,
            dareLocked = true,
            chaosRemaining = 1,
            devicesJson = OnlineRoomSerializer.serializeDevices(devices),
            reactionsJson = OnlineRoomSerializer.serializeReactions(reactions),
            voteStateJson = OnlineRoomSerializer.serializeVoteSession(vote)
        )

        val restored = OnlineRoomSerializer.toLocalRoomSession(doc)
        assertEquals("7742", restored.roomCode)
        assertEquals(RoomState.GAME_IN_PROGRESS, restored.roomState)
        assertEquals(2, restored.devices.size)
        assertEquals("Convidado", restored.devices[1].name)
        assertEquals("⚪", restored.devices[1].physicalPreference)
        assertEquals(1, restored.activeReactions.size)
        assertEquals("🔥", restored.activeReactions.first().emoji)
        assertNotNull(restored.activeVotingSession)
        assertEquals("Anfitrião", restored.activeVotingSession?.votes?.get("CLOUD_guest123"))
        assertEquals(RoundState.CONTENT_PRESENTATION.name, restored.currentTurnPhase)
        assertTrue(restored.isDareLockedForTurn)
    }

    @Test
    fun canonicalCloudDeviceId_isDeterministicAndSafe() {
        val id1 = OnlineRoomTransportController.canonicalCloudDeviceId("abc-123_XYZ/999")
        val id2 = OnlineRoomTransportController.canonicalCloudDeviceId("abc-123_XYZ/999")
        assertEquals(id1, id2)
        assertTrue(id1.startsWith("CLOUD_"))
        assertFalse(id1.contains("/"))
    }
}
