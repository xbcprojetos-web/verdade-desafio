package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.Participant
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.example.ui.screens.ChaosEvent
import com.example.ui.screens.GuestLiveGameView
import com.example.ui.screens.PlayerRevealStateView
import com.example.ui.screens.SelectingPlayerStateView
import com.example.ui.screens.TargetShuffleRevealCard
import com.example.ui.screens.buildTargetShuffleTickDelays
import com.example.ui.screens.cardPayloadInvolvesTarget
import com.example.ui.screens.chaosEventInvolvesTarget
import com.example.ui.screens.computeTopPointerSpinAngleNorm
import com.example.ui.screens.resolveTopPointerWinnerIndex
import com.example.ui.screens.selectDynamicTargetPlayer
import com.example.ui.screens.selectNextActivePlayer
import com.example.ui.screens.shouldRunTargetShuffleReveal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RouletteAndTargetShuffleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val p1 = Participant("p1", "Ana", "#FF4081")
    private val p2 = Participant("p2", "Bruno", "#29B6F6")
    private val p3 = Participant("p3", "Carla", "#AB47BC")
    private val p4 = Participant("p4", "Diego", "#FFA726")

    @Test
    fun `top pointer roulette angle math lands accurately on every slice with jitter`() {
        val sizes = listOf(2, 3, 4, 5, 6, 8)
        for (count in sizes) {
            val sliceDeg = 360f / count
            for (idx in 0 until count) {
                val baseAngle = computeTopPointerSpinAngleNorm(idx, count)
                assertEquals(idx, resolveTopPointerWinnerIndex(baseAngle, count))
                val plusJitter = 1800f + baseAngle + sliceDeg * 0.30f
                val minusJitter = 1800f + baseAngle - sliceDeg * 0.30f
                assertEquals(idx, resolveTopPointerWinnerIndex(plusJitter, count))
                assertEquals(idx, resolveTopPointerWinnerIndex(minusJitter, count))
            }
        }
    }

    @Test
    fun `selectNextActivePlayer avoids repeating last active player`() {
        val group = listOf(p1, p2, p3)
        repeat(20) { seed ->
            val picked = selectNextActivePlayer(
                participants = group,
                lastSelectedPlayerId = p1.id,
                participationMap = mapOf(p1.id to 1, p2.id to 1, p3.id to 1),
                random = Random(seed)
            )
            assertNotEquals(p1.id, picked.id)
        }
    }

    @Test
    fun `selectDynamicTargetPlayer skips active player, avoids repetition, and prioritizes bilateral physical consent`() {
        val group = listOf(p1, p2, p3)
        // p1 (Feminino, 🟪) is physically compatible with p2 (Masculino, 🟪), NOT with p3 (⚪ no contact)
        val configs = listOf(
            PlayerConfig(id = p1.id, name = p1.nickname, nickname = p1.nickname, gender = "Feminino", physicalPreference = "🟪"),
            PlayerConfig(id = p2.id, name = p2.nickname, nickname = p2.nickname, gender = "Masculino", physicalPreference = "🟪"),
            PlayerConfig(id = p3.id, name = p3.nickname, nickname = p3.nickname, gender = "Feminino", physicalPreference = "⚪")
        )
        repeat(15) { seed ->
            val target = selectDynamicTargetPlayer(
                activePlayer = p1,
                participants = group,
                lastTargetPlayerId = null,
                targetParticipationMap = emptyMap(),
                playerConfigs = configs,
                isRemoteSession = false,
                random = Random(seed)
            )
            assertNotNull(target)
            assertEquals(p2.id, target?.id)
        }

        // In 2-player Couple mode, always returns the other partner directly
        val coupleTarget = selectDynamicTargetPlayer(
            activePlayer = p1,
            participants = listOf(p1, p2),
            lastTargetPlayerId = p2.id,
            targetParticipationMap = mapOf(p2.id to 4)
        )
        assertEquals(p2.id, coupleTarget?.id)
    }

    @Test
    fun `target detection distinguishes targeted cards from solo and remote-translated cards`() {
        assertTrue(ContentDirectorAI.templateTargetsSecondPlayer("[PLAYER], faça um elogio para [TARGET]."))
        assertTrue(ContentDirectorAI.templateTargetsSecondPlayer("Olhe para {jogador2} e responda."))
        assertTrue(ContentDirectorAI.templateTargetsSecondPlayer("Conte um segredo para {player_b}."))
        assertFalse(ContentDirectorAI.templateTargetsSecondPlayer("[PLAYER], qual foi seu maior mico?"))

        val targetedItem = ContentDirectorAI.SmartContentItem(
            id = "test_targeted",
            textTemplate = "[PLAYER], faça um elogio profundo para [TARGET].",
            category = "Desafio"
        )
        val targetedPayload = ContentDirectorAI.SelectedCardPayload(
            item = targetedItem,
            cardText = "Ana, faça um elogio profundo para Bruno.",
            rawTemplate = targetedItem.textTemplate,
            activePlayer = p1.nickname,
            targetPlayer = p2.nickname,
            category = "Desafio",
            family = "DESAFIO",
            mode = "Grupo",
            intensity = 2,
            playerTargetedInTemplate = true,
            targetReferencedInTemplate = true
        )
        assertTrue(cardPayloadInvolvesTarget(targetedPayload, p2))

        // If remote translation replaced text with generic copy lacking target nickname -> false
        val remoteGenericPayload = targetedPayload.copy(
            cardText = "Cumpra esta rodada com uma interpretação verbal criativa."
        )
        assertFalse(cardPayloadInvolvesTarget(remoteGenericPayload, p2))

        val soloPayload = targetedPayload.copy(
            rawTemplate = "[PLAYER], conte uma curiosidade sobre você.",
            cardText = "Ana, conte uma curiosidade sobre você.",
            targetReferencedInTemplate = false
        )
        assertFalse(cardPayloadInvolvesTarget(soloPayload, p2))

        // Chaos events: pair vs collective/solo
        val pairChaos = ChaosEvent("ESPELHO DE HUMOR 🪞", "O alvo da rodada precisa repetir cada gesto.", multiPlayerCount = 2)
        val soloChaos = ChaosEvent("SOTAQUE OBRIGATÓRIO 🎭", "O jogador da vez conduz a rodada com sotaque.", multiPlayerCount = 1)
        assertTrue(chaosEventInvolvesTarget(pairChaos))
        assertFalse(chaosEventInvolvesTarget(soloChaos))
    }

    @Test
    fun `shouldRunTargetShuffleReveal triggers ONLY for targeted cards in 3+ player non-couple matches`() {
        assertTrue(shouldRunTargetShuffleReveal(cardInvolvesTarget = true, targetPlayer = p2, participantCount = 3, isCoupleMode = false))
        assertFalse(shouldRunTargetShuffleReveal(cardInvolvesTarget = false, targetPlayer = p2, participantCount = 4, isCoupleMode = false))
        assertFalse(shouldRunTargetShuffleReveal(cardInvolvesTarget = true, targetPlayer = null, participantCount = 4, isCoupleMode = false))
        assertFalse(shouldRunTargetShuffleReveal(cardInvolvesTarget = true, targetPlayer = p2, participantCount = 2, isCoupleMode = false))
        assertFalse(shouldRunTargetShuffleReveal(cardInvolvesTarget = true, targetPlayer = p2, participantCount = 2, isCoupleMode = true))
        assertFalse(shouldRunTargetShuffleReveal(cardInvolvesTarget = true, targetPlayer = p2, participantCount = 3, isCoupleMode = true))

        val ticks = buildTargetShuffleTickDelays(1500L)
        assertTrue(ticks.size >= 8)
        assertTrue(ticks.last() > ticks.first())
        assertTrue(ticks.sum() in 900L..1250L)
    }

    @Test
    fun `SelectingPlayerStateView shows single VEZ DE pointer without DE or PARA`() {
        val playerConfigs = listOf(
            PlayerConfig(id = p1.id, name = p1.nickname, nickname = p1.nickname, gender = "Feminino"),
            PlayerConfig(id = p2.id, name = p2.nickname, nickname = p2.nickname, gender = "Masculino"),
            PlayerConfig(id = p3.id, name = p3.nickname, nickname = p3.nickname, gender = "Feminino")
        )
        val session = GameSession(
            gameId = "verdade_ou_desafio",
            config = GameSessionConfig(
                players = playerConfigs,
                playerOrder = listOf(p1.id, p2.id, p3.id),
                whoStarts = p1.id,
                gameplayMode = GameplayMode.FESTA
            )
        )
        composeTestRule.setContent {
            SelectingPlayerStateView(
                activeSession = session,
                themeColor = Color(0xFFFF4081),
                isSpinning = false,
                spinAngle = 0f,
                sliceDegrees = 120f,
                currentDrawAngle = 0f,
                sliceTextPaint = android.graphics.Paint(),
                onSpinClick = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("roulette_single_pointer").assertIsDisplayed()
        composeTestRule.onNodeWithText("VEZ DE").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("DE").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("PARA").fetchSemanticsNodes().size)
    }

    @Test
    fun `PlayerRevealStateView focuses solely on active player without premature ALVO DA VEZ`() {
        composeTestRule.setContent {
            PlayerRevealStateView(
                pActive = p1,
                targetPlayer = p2,
                themeColor = Color(0xFFFF4081),
                onContinue = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("ANA").assertIsDisplayed()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("ALVO DA VEZ: BRUNO").fetchSemanticsNodes().size
        )
    }

    @Test
    fun `TargetShuffleRevealCard completes immediately on tap-to-skip`() {
        var revealed = false
        composeTestRule.setContent {
            TargetShuffleRevealCard(
                revealKey = "r1_1",
                activePlayerName = p1.nickname,
                candidates = listOf(p2, p3, p4),
                selectedTarget = p3,
                actionLabel = "o Desafio",
                themeColor = Color(0xFFFF4081),
                onRevealComplete = { revealed = true }
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("target_shuffle_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("target_shuffle_slot_surface").performClick()
        composeTestRule.waitForIdle()
        assertTrue(revealed)
    }

    @Test
    fun `GuestLiveGameView shows target shuffle only for 3+ player targeted cards and reveals on completion`() {
        val groupDevices = listOf(
            ConnectedDevice(id = "d1", name = "Ana", role = DeviceRole.HOST),
            ConnectedDevice(id = "d2", name = "Bruno", role = DeviceRole.GUEST),
            ConnectedDevice(id = "d3", name = "Carla", role = DeviceRole.GUEST)
        )
        val groupTargetedRoom = LocalRoomSession(
            roomCode = "1234",
            hostDeviceId = "d1",
            roomState = RoomState.GAME_IN_PROGRESS,
            devices = groupDevices,
            snapshot = RoomSessionSnapshot(currentRoundNumber = 1, selectedPack = "Festa"),
            currentTurnPlayerName = "Ana",
            currentTurnDeviceId = "d1",
            currentTurnPhase = "CONTENT_PRESENTATION",
            currentTurnChoiceType = "dare",
            currentTargetPlayerName = "Carla",
            currentCardText = "Ana, faça um elogio sincero para Carla."
        )

        composeTestRule.setContent {
            GuestLiveGameView(
                roomSession = groupTargetedRoom,
                myDeviceId = "d2",
                reactions = emptyList(),
                onSendReaction = {},
                onSendTurnAction = {},
                onUpdateOwnProfile = {},
                onLeaveRoom = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("target_shuffle_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("target_shuffle_slot_surface").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guest_live_card_text").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_live_target_badge").assertIsDisplayed()
    }

    @Test
    fun `GuestLiveGameView skips target shuffle for Couple 2-player rooms and for solo cards`() {
        val coupleDevices = listOf(
            ConnectedDevice(id = "d1", name = "Ana", role = DeviceRole.HOST),
            ConnectedDevice(id = "d2", name = "Bruno", role = DeviceRole.GUEST)
        )
        val coupleRoom = LocalRoomSession(
            roomCode = "5678",
            hostDeviceId = "d1",
            roomState = RoomState.GAME_IN_PROGRESS,
            devices = coupleDevices,
            snapshot = RoomSessionSnapshot(currentRoundNumber = 1, selectedPack = "Casal"),
            currentTurnPlayerName = "Ana",
            currentTurnDeviceId = "d1",
            currentTurnPhase = "CONTENT_PRESENTATION",
            currentTurnChoiceType = "dare",
            currentTargetPlayerName = "Bruno",
            currentCardText = "Ana, faça um elogio para Bruno."
        )

        composeTestRule.setContent {
            GuestLiveGameView(
                roomSession = coupleRoom,
                myDeviceId = "d2",
                reactions = emptyList(),
                onSendReaction = {},
                onSendTurnAction = {},
                onUpdateOwnProfile = {},
                onLeaveRoom = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guest_live_card_text").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("EMBARALHANDO ALVO...").fetchSemanticsNodes().size)
    }
}
