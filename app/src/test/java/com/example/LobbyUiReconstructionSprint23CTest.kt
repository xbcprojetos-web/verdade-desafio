package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.domain.CanonicalGameId
import com.example.domain.InteractionPreferenceContract
import com.example.domain.MatchNavigationContract
import com.example.domain.ParticipationFormat
import com.example.domain.TruthOrDareModeId
import com.example.domain.profile.PlayerProfileManager
import com.example.ui.components.RoomJoinModal
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomState
import com.example.ui.screens.GameLobbyScreen
import com.example.ui.screens.GuestWaitingLobbyView
import com.example.ui.screens.HostWaitingLobbyView
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * MICRO-SPRINT 2.3-C — Testes de UI Compose + Robolectric do Lobby Reconstruído:
 * - Seleção única de modo para Verdade ou Desafio, zero jargão interno, jogos independentes sem seletor de modo.
 * - Formato de participação (1 celular vs Wi-Fi local) sem criação automática de sala.
 * - Criação explícita de sala LAN após completar perfil do Anfitrião -> transição para Sala de Espera.
 * - HostWaitingLobbyView: bloqueio de início, remoção (kick) com confirmação, botão Debug condicionado.
 * - GuestWaitingLobbyView: resolução estrita por myDeviceId (ZERO fallback para outro convidado!), edição própria.
 * - RoomJoinModal: sem menção 4G/5G, exige preferência explícita antes de entrar.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LobbyUiReconstructionSprint23CTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        LocalRoomSyncEngine.leaveRoom()
        PlayerProfileManager.clearProfile()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        PlayerProfileManager.clearProfile()
    }

    @Test
    fun lobbyRemovesInternalJargonAndNeverAutoCreatesRoom() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.FESTA,
                enableAutoRoomCreation = true, // Mesmo se caller passar true, nunca cria sala sozinho!
                onBack = {}
            )
        }

        composeTestRule.waitForIdle()
        assertNull("Lobby nunca pode criar sala automaticamente ao abrir", LocalRoomSyncEngine.currentRoom.value)

        composeTestRule.onNodeWithTag("lobby_mode_chips_row").assertExists()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Casal").assertExists()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Grupo").assertExists()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Festa").assertExists()
        composeTestRule.onNodeWithTag("lobby_mode_chip_Hot").assertExists()

        // Zero jargão interno
        composeTestRule.onNodeWithText("LOBBY UNIVERSAL", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Card 1", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Híbrido", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("4G", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("5G", substring = true).assertDoesNotExist()
    }

    @Test
    fun individualDevicesModeRequiresHostPreferenceAndCreatesRoomOnlyOnExplicitConfirm() {
        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.GRUPO,
                onBack = {}
            )
        }

        // Selecionar formato "Cada pessoa no seu celular" NÃO cria sala automaticamente
        composeTestRule.onNodeWithTag("lobby_format_individual_devices").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertNull("Trocar para formato conectado não pode criar sala antes da confirmação", LocalRoomSyncEngine.currentRoom.value)

        // Sem nome e preferência do Host -> botão de criar sala fica desabilitado
        composeTestRule.onNodeWithTag("btn_create_lan_room").performScrollTo().assertIsNotEnabled()

        // Preencher nome + preferência explícita do Anfitrião
        composeTestRule.onNodeWithTag("lobby_host_name_input").performScrollTo().performTextInput("Carlos")
        composeTestRule.onNodeWithTag("lobby_host_pref_${InteractionPreferenceContract.NO_PHYSICAL_CONTACT}")
            .performScrollTo().performClick()

        composeTestRule.onNodeWithTag("btn_create_lan_room").performScrollTo().assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        // Sala criada explicitamente e UI transita para Sala de Espera do Anfitrião
        assertNotNull("Sala deve ser criada após confirmação explícita", LocalRoomSyncEngine.currentRoom.value)
        composeTestRule.onNodeWithTag("host_waiting_room_view").assertExists()
        composeTestRule.onNodeWithTag("btn_start_room_match").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun sharedDeviceAllowsStructuredParticipantEditAndDispatchesTypedContract() {
        var dispatched: MatchNavigationContract? = null

        composeTestRule.setContent {
            GameLobbyScreen(
                selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                selectedModeId = TruthOrDareModeId.CASAL,
                onStartMatchContract = { dispatched = it },
                onBack = {}
            )
        }

        composeTestRule.onNodeWithTag("lobby_participant_input").performScrollTo().performTextInput("Clara")
        composeTestRule.onNodeWithTag("lobby_add_participant_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("lobby_participant_input").performScrollTo().performTextInput("Diego")
        composeTestRule.onNodeWithTag("lobby_add_participant_button").performScrollTo().performClick()

        // Abre editor estruturado do primeiro participante e define preferência explícita
        composeTestRule.onNodeWithTag("lobby_edit_participant_0").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("profile_editor_gender_Feminino").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("profile_editor_pref_${InteractionPreferenceContract.MEN_ONLY}")
            .performScrollTo().performClick()
        composeTestRule.onNodeWithTag("profile_editor_save_button").performClick()

        composeTestRule.onNodeWithTag("btn_start_match_lobby").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertNotNull(dispatched)
        assertEquals(ParticipationFormat.SHARED_DEVICE, dispatched!!.participationFormat)
        assertEquals(2, dispatched!!.participantProfiles.size)
        assertEquals("Feminino", dispatched!!.participantProfiles[0].gender)
        assertEquals(InteractionPreferenceContract.MEN_ONLY, dispatched!!.participantProfiles[0].interactionPreference)
        assertEquals(InteractionPreferenceContract.UNSPECIFIED, dispatched!!.participantProfiles[1].interactionPreference)
    }

    @Test
    fun hostWaitingRoomShowsKickConfirmationAndBlocksStartUntilAllGuestsReady() {
        var kickedId: String? = null
        val host = ConnectedDevice(
            id = "HOST_1", name = "Anfitrião", role = DeviceRole.HOST,
            avatarEmoji = "👑", isReady = true,
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val guest = ConnectedDevice(
            id = "GUEST_1", name = "Mariana", role = DeviceRole.GUEST,
            avatarEmoji = "💃", isReady = false,
            physicalPreference = InteractionPreferenceContract.WOMEN_ONLY
        )
        val session = LocalRoomSession(
            roomCode = "7788",
            hostDeviceId = "HOST_1",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(host, guest)
        )

        composeTestRule.setContent {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                HostWaitingLobbyView(
                    roomSession = session,
                    participants = listOf("Anfitrião", "Mariana"),
                    onNudgeGuests = {},
                    onOpenSecretModal = {},
                    onOpenHostDiagnostics = {},
                    onStartMatch = {},
                    isDebugBuild = false,
                    onKickGuest = { kickedId = it }
                )
            }
        }

        // Start bloqueado porque convidada ainda não marcou pronto
        composeTestRule.onNodeWithTag("btn_start_room_match").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("host_start_blocking_reasons").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("btn_host_diagnostics_panel").assertDoesNotExist()

        // Expulsar convidada exige confirmação
        composeTestRule.onNodeWithTag("host_kick_guest_GUEST_1").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("confirm_kick_guest_button").performClick()
        assertEquals("GUEST_1", kickedId)
    }

    @Test
    fun guestWaitingRoomNeverFallsBackToAnotherGuestWhenOwnDeviceIdMissing() {
        val host = ConnectedDevice(
            id = "HOST_1", name = "Anfitrião", role = DeviceRole.HOST,
            avatarEmoji = "👑", isReady = true,
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )
        val otherGuest = ConnectedDevice(
            id = "GUEST_OTHER", name = "OutroJogador", role = DeviceRole.GUEST,
            avatarEmoji = "🦊", isReady = true,
            physicalPreference = InteractionPreferenceContract.ANY
        )
        val session = LocalRoomSession(
            roomCode = "9900",
            hostDeviceId = "HOST_1",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(host, otherGuest)
        )

        composeTestRule.setContent {
            GuestWaitingLobbyView(
                roomSession = session,
                myDeviceId = "MY_MISSING_ID",
                onToggleReady = {},
                onUpdateOwnProfile = {},
                onLeaveRoom = {}
            )
        }

        // Deve exibir erro/recuperação e NUNCA renderizar o perfil do outro convidado como "Você"
        composeTestRule.onNodeWithTag("guest_identity_error_card").assertExists()
        composeTestRule.onNodeWithTag("guest_own_profile_card").assertDoesNotExist()
        composeTestRule.onNodeWithText("OutroJogador (Você)").assertDoesNotExist()
    }

    @Test
    fun androidRoomJoinModalRequiresExplicitPreferenceAndHasNo4g5gClaim() {
        var joinedPref: String? = null
        var joinedGender: String? = null

        composeTestRule.setContent {
            RoomJoinModal(
                onDismiss = {},
                initialTabPin = true,
                onJoinWithProfile = { _, _, _, gender, pref ->
                    joinedGender = gender
                    joinedPref = pref
                }
            )
        }

        // Sem 4G/5G
        composeTestRule.onNodeWithText("4G", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("5G", substring = true).assertDoesNotExist()

        // Preenche nome e PIN mas SEM preferência -> botão permanece desabilitado
        composeTestRule.onNodeWithTag("join_modal_name_input").performScrollTo().performTextInput("Lucas")
        composeTestRule.onNodeWithTag("join_modal_pin_input").performScrollTo().performTextInput("4321")
        composeTestRule.onNodeWithTag("join_modal_confirm_button").assertIsNotEnabled()

        // Escolhe gênero + preferência explícita -> libera entrada
        composeTestRule.onNodeWithTag("join_modal_gender_Masculino").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("join_modal_pref_${InteractionPreferenceContract.NO_PHYSICAL_CONTACT}")
            .performScrollTo().performClick()
        composeTestRule.onNodeWithTag("join_modal_confirm_button").assertIsEnabled().performClick()

        assertEquals("Masculino", joinedGender)
        assertEquals(InteractionPreferenceContract.NO_PHYSICAL_CONTACT, joinedPref)
    }
}
