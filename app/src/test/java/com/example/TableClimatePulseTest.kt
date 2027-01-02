package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.domain.InteractionPreferenceContract
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.RoomState
import com.example.ui.gameengine.TableClimatePulseEngine
import com.example.ui.gameengine.UniversalContentLibrary
import com.example.ui.screens.GuestLiveGameView
import com.example.ui.screens.TableClimatePulseCard
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TableClimatePulseTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        TableClimatePulseEngine.clearHistory()
    }

    @Test
    fun standaloneMetaCardReplacedByIntelligentMechanicWhilePreservingLibraryIntegrity() {
        val allItems = UniversalContentLibrary.getAllItems()
        assertFalse(
            "Carta solta ED_WYR_GP_20 deve ter sido substituída pela mecânica inteligente de clima",
            allItems.any { it.id == "ED_WYR_GP_20" }
        )
        assertTrue("Biblioteca central permanece íntegra (>= 1075 cartas)", allItems.size >= 1075)
    }

    @Test
    fun triggersAtRoundThreeOnStrongTruthOrDareImbalanceAndAtRoundFourWhenBalanced() {
        // Antes de 3 rodadas nunca dispara
        assertNull(
            TableClimatePulseEngine.evaluateTrigger(
                recentTurnChoices = listOf("truth", "truth"),
                roundsSinceLastPulse = 2,
                currentRound = 2,
                currentIntensity = 2,
                isPremium = false
            )
        )

        // 3 verdades seguidas -> dispara já na 3ª rodada com padrão HEAVY_TRUTHS
        val heavyTruths = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("truth", "truth", "truth"),
            roundsSinceLastPulse = 3,
            currentRound = 3,
            currentIntensity = 2,
            isPremium = false
        )
        assertNotNull(heavyTruths)
        assertEquals(TableClimatePulseEngine.ClimatePulsePattern.HEAVY_TRUTHS, heavyTruths!!.pattern)

        // 3 desafios seguidos -> dispara já na 3ª rodada com padrão HEAVY_DARES
        val heavyDares = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("dare", "dare", "dare"),
            roundsSinceLastPulse = 3,
            currentRound = 3,
            currentIntensity = 2,
            isPremium = true
        )
        assertNotNull(heavyDares)
        assertEquals(TableClimatePulseEngine.ClimatePulsePattern.HEAVY_DARES, heavyDares!!.pattern)

        // Ritmo equilibrado com 3 rodadas espera a 4ª rodada
        assertNull(
            TableClimatePulseEngine.evaluateTrigger(
                recentTurnChoices = listOf("truth", "dare", "truth"),
                roundsSinceLastPulse = 3,
                currentRound = 3,
                currentIntensity = 2,
                isPremium = false
            )
        )

        // Ritmo equilibrado dispara na 4ª rodada como Rodada Extra da Mesa
        val balanced = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("truth", "dare", "truth", "dare"),
            roundsSinceLastPulse = 4,
            currentRound = 4,
            currentIntensity = 2,
            isPremium = true
        )
        assertNotNull(balanced)
        assertEquals(TableClimatePulseEngine.ClimatePulsePattern.BALANCED_RHYTHM, balanced!!.pattern)
    }

    @Test
    fun resolveChoiceRespectsFreeCapAndEscalatesOnPremium() {
        // Gratuito no nível 2 -> Mais Desafios sobe para 3 e puxa Desafio coletivo
        val freeLvl2 = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("truth", "truth", "truth"),
            roundsSinceLastPulse = 3,
            currentRound = 3,
            currentIntensity = 2,
            isPremium = false
        )!!
        val resFreeUp = TableClimatePulseEngine.resolveChoice(
            freeLvl2,
            TableClimatePulseEngine.ClimatePulseChoice.MORE_DARES_ESCALATE
        )
        assertTrue(resFreeUp.didEscalate)
        assertEquals(3, resFreeUp.newIntensity)
        assertEquals("dare", resFreeUp.immediateGroupCardType)

        // Gratuito no nível 3 -> não passa de 3, marca isBlockedByFreePlan, mas ainda dispara Desafio coletivo
        val freeLvl3 = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("truth", "truth", "truth"),
            roundsSinceLastPulse = 3,
            currentRound = 6,
            currentIntensity = 3,
            isPremium = false
        )!!
        assertTrue(freeLvl3.isBlockedByFreePlan)
        assertFalse(freeLvl3.canEscalateIntensity)
        val resFreeCap = TableClimatePulseEngine.resolveChoice(
            freeLvl3,
            TableClimatePulseEngine.ClimatePulseChoice.MORE_DARES_ESCALATE
        )
        assertFalse(resFreeCap.didEscalate)
        assertEquals(3, resFreeCap.newIntensity)
        assertEquals("dare", resFreeCap.immediateGroupCardType)

        // Premium no nível 3 -> sobe para nível 4!
        val premLvl3 = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("dare", "dare", "dare"),
            roundsSinceLastPulse = 3,
            currentRound = 6,
            currentIntensity = 3,
            isPremium = true
        )!!
        assertTrue(premLvl3.canEscalateIntensity)
        assertFalse(premLvl3.isBlockedByFreePlan)
        val resPremUp = TableClimatePulseEngine.resolveChoice(
            premLvl3,
            TableClimatePulseEngine.ClimatePulseChoice.MORE_DARES_ESCALATE
        )
        assertTrue(resPremUp.didEscalate)
        assertEquals(4, resPremUp.newIntensity)
        assertEquals("dare", resPremUp.immediateGroupCardType)

        // Mais Verdades mantém nível e puxa Verdade coletiva
        val resTruth = TableClimatePulseEngine.resolveChoice(
            premLvl3,
            TableClimatePulseEngine.ClimatePulseChoice.MORE_TRUTHS
        )
        assertFalse(resTruth.didEscalate)
        assertEquals(3, resTruth.newIntensity)
        assertEquals("truth", resTruth.immediateGroupCardType)

        // Manter Equilíbrio mantém nível e volta para roleta (sem carta coletiva imediata)
        val resBalance = TableClimatePulseEngine.resolveChoice(
            premLvl3,
            TableClimatePulseEngine.ClimatePulseChoice.KEEP_BALANCE
        )
        assertFalse(resBalance.didEscalate)
        assertEquals(3, resBalance.newIntensity)
        assertNull(resBalance.immediateGroupCardType)
    }

    @Test
    fun groupPulseCardsStrictlyRespectRemoteAndNoPhysicalContactRestrictions() {
        val mixedPlayers = listOf(
            PlayerConfig(id = "p1", name = "Ana", nickname = "Ana", gender = "Feminino", physicalPreference = InteractionPreferenceContract.ANY),
            PlayerConfig(id = "p2", name = "Beto", nickname = "Beto", gender = "Masculino", physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
        )
        assertFalse(TableClimatePulseEngine.doAllParticipantsAllowPhysicalContact(mixedPlayers))

        val unspecifiedPlayers = listOf(
            PlayerConfig(id = "p1", name = "Ana", nickname = "Ana", gender = "Feminino", physicalPreference = InteractionPreferenceContract.ANY),
            PlayerConfig(id = "p2", name = "Beto", nickname = "Beto", gender = "Masculino", physicalPreference = InteractionPreferenceContract.UNSPECIFIED)
        )
        assertFalse(TableClimatePulseEngine.doAllParticipantsAllowPhysicalContact(unspecifiedPlayers))

        repeat(25) {
            val remoteDare = TableClimatePulseEngine.selectGroupPulseCard(
                cardType = "dare",
                intensity = 4,
                isRemoteSession = true,
                allAllowPhysicalContact = true
            )
            assertEquals("dare", remoteDare.type)
            assertTrue("Desafio remoto deve ser compatível à distância", remoteDare.remoteCompatible)
            assertFalse("Desafio remoto não pode exigir contato físico", remoteDare.requiresPhysicalContact)

            val noContactDare = TableClimatePulseEngine.selectGroupPulseCard(
                cardType = "dare",
                intensity = 4,
                isRemoteSession = false,
                allAllowPhysicalContact = false
            )
            assertFalse("Mesa sem contato físico nunca recebe carta física", noContactDare.requiresPhysicalContact)

            val groupTruth = TableClimatePulseEngine.selectGroupPulseCard(
                cardType = "truth",
                intensity = 4,
                isRemoteSession = true,
                allAllowPhysicalContact = false
            )
            assertEquals("truth", groupTruth.type)
            assertFalse(groupTruth.requiresPhysicalContact)
        }
    }

    @Test
    fun tableClimatePulseCardRendersAllThreeOptionsAndDispatchesChoice() {
        val prompt = TableClimatePulseEngine.evaluateTrigger(
            recentTurnChoices = listOf("truth", "truth", "truth"),
            roundsSinceLastPulse = 3,
            currentRound = 3,
            currentIntensity = 2,
            isPremium = true
        )!!
        var selected: TableClimatePulseEngine.ClimatePulseChoice? = null

        composeTestRule.setContent {
            TableClimatePulseCard(
                prompt = prompt,
                themeColor = Color(0xFFFF4081),
                onSelectChoice = { selected = it }
            )
        }

        composeTestRule.onNodeWithTag("table_climate_pulse_card").assertExists()
        composeTestRule.onNodeWithTag("climate_pulse_headline").assertExists()
        composeTestRule.onNodeWithTag("climate_pulse_question").assertExists()
        composeTestRule.onNodeWithTag("climate_pulse_insight").assertExists()
        composeTestRule.onNodeWithTag("climate_pulse_choice_truths").assertExists()
        composeTestRule.onNodeWithTag("climate_pulse_choice_balance").assertExists()
        composeTestRule.onNodeWithTag("climate_pulse_choice_dares").performScrollTo().performClick()

        assertEquals(TableClimatePulseEngine.ClimatePulseChoice.MORE_DARES_ESCALATE, selected)
    }

    @Test
    fun guestLiveGameViewShowsSynchronizedClimateCheckinCard() {
        val host = ConnectedDevice(
            id = "HOST_1", name = "Anfitrião", role = DeviceRole.HOST,
            isReady = true, physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = ConnectedDevice(
            id = "GUEST_1", name = "Convidada", role = DeviceRole.GUEST,
            isReady = true, physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val session = LocalRoomSession(
            roomCode = "4321",
            hostDeviceId = "HOST_1",
            roomState = RoomState.GAME_IN_PROGRESS,
            devices = listOf(host, guest),
            currentTurnPlayerName = "Todos da Mesa",
            currentTurnDeviceId = "",
            currentTurnPhase = "CLIMATE_CHECKIN",
            currentTurnChoiceType = "climate",
            currentCardText = "Vocês preferem continuar nas verdades ou virar o jogo para desafios criativos agora?"
        )

        composeTestRule.setContent {
            GuestLiveGameView(
                roomSession = session,
                myDeviceId = "GUEST_1",
                reactions = emptyList(),
                onSendReaction = {},
                onSendTurnAction = {},
                onUpdateOwnProfile = {},
                onLeaveRoom = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guest_climate_checkin_card").assertExists()
        composeTestRule.onNodeWithText("desafios criativos", substring = true).assertExists()
    }
}
