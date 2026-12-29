package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.domain.CanonicalGameId
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.TruthOrDareModeId
import com.example.domain.profile.PlayerProfileManager
import com.example.ui.components.RoomJoinModalCard
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomState
import com.example.ui.screens.GameLobbyScreen
import com.example.ui.screens.GuestWaitingLobbyView
import com.example.ui.screens.HostWaitingLobbyView
import com.example.ui.screens.lobby.ParticipantProfileEditorCard
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.VDColorPalette
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * MICRO-SPRINT 2.3-C — Capturas visuais Roborazzi para auditoria do novo Lobby,
 * modais de participante/convidado e Salas de Espera (Anfitrião e Convidado).
 *
 * Restrição respeitada: NÃO captura a tela Home.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class LobbyVisualAuditSprint23CScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val outputDir = "../docs/screenshots-auditoria-23c"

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

    @Composable
    private fun AuditScreenContainer(content: @Composable () -> Unit) {
        MyApplicationTheme {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VDColorPalette.CarbonBlack)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                content()
            }
        }
    }

    @Test
    fun capture_01_lobby_config_shared_device() {
        composeTestRule.setContent {
            MyApplicationTheme {
                GameLobbyScreen(
                    selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                    selectedModeId = TruthOrDareModeId.CASAL,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/01_lobby_config_shared_device.png"
        )
    }

    @Test
    fun capture_02_lobby_config_individual_lan() {
        composeTestRule.setContent {
            MyApplicationTheme {
                GameLobbyScreen(
                    selectedGameId = CanonicalGameId.TRUTH_OR_DARE,
                    selectedModeId = TruthOrDareModeId.FESTA,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lobby_format_individual_devices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/02_lobby_config_individual_lan.png"
        )
    }

    @Test
    fun capture_03_lobby_config_eu_nunca() {
        composeTestRule.setContent {
            MyApplicationTheme {
                GameLobbyScreen(
                    selectedGameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                    selectedModeId = null,
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/03_lobby_config_eu_nunca.png"
        )
    }

    @Test
    fun capture_04_lobby_participant_editor_dialog() {
        val sampleProfile = LobbyParticipantProfile(
            participantId = "p-audit-1",
            displayName = "Marina",
            avatarId = "🔥",
            gender = "Feminino",
            interactionPreference = InteractionPreferenceContract.ANY
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(VDColorPalette.CarbonBlack)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ParticipantProfileEditorCard(
                        initialProfile = sampleProfile,
                        title = "Editar Participante",
                        requireExplicitPreference = true,
                        helperNotice = "Defina como este participante aceita interações físicas na partida.",
                        onDismiss = {},
                        onSave = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/04_lobby_participant_editor_dialog.png"
        )
    }

    @Test
    fun capture_05_lobby_android_guest_join_modal() {
        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(VDColorPalette.CarbonBlack)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RoomJoinModalCard(
                        onDismiss = {},
                        onJoin = { _, _ -> },
                        onJoinWithProfile = { _, _, _, _, _ -> },
                        initialTabPin = true
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/05_lobby_android_guest_join_modal.png"
        )
    }

    @Test
    fun capture_06_waiting_room_host_blocked() {
        val blockedSession = LocalRoomSession(
            roomCode = "4821",
            hostDeviceId = "host-1",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(
                    id = "host-1",
                    name = "Alex",
                    role = DeviceRole.HOST,
                    isReady = true,
                    avatarEmoji = "😎",
                    gender = "Masculino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                ),
                ConnectedDevice(
                    id = "guest-1",
                    name = "Bia",
                    role = DeviceRole.GUEST,
                    isReady = false,
                    avatarEmoji = "✨",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.UNSPECIFIED,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                ),
                ConnectedDevice(
                    id = "guest-2",
                    name = "Rafa",
                    role = DeviceRole.GUEST,
                    isReady = false,
                    avatarEmoji = "🎭",
                    gender = "Não informado",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                    connectionStatus = ParticipantConnectionStatus.RECONNECTING
                )
            )
        )
        composeTestRule.setContent {
            AuditScreenContainer {
                HostWaitingLobbyView(
                    roomSession = blockedSession,
                    participants = listOf("Alex", "Bia", "Rafa"),
                    onNudgeGuests = {},
                    onOpenSecretModal = {},
                    onOpenHostDiagnostics = {},
                    onStartMatch = {},
                    isDebugBuild = false,
                    onKickGuest = {},
                    onLeaveRoom = {},
                    onEditHostProfile = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/06_waiting_room_host_blocked.png"
        )
    }

    @Test
    fun capture_07_waiting_room_host_ready() {
        val readySession = LocalRoomSession(
            roomCode = "4821",
            hostDeviceId = "host-1",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(
                    id = "host-1",
                    name = "Alex",
                    role = DeviceRole.HOST,
                    isReady = true,
                    avatarEmoji = "😎",
                    gender = "Masculino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                ),
                ConnectedDevice(
                    id = "guest-1",
                    name = "Bia",
                    role = DeviceRole.GUEST,
                    isReady = true,
                    avatarEmoji = "✨",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                ),
                ConnectedDevice(
                    id = "guest-2",
                    name = "Rafa",
                    role = DeviceRole.GUEST,
                    isReady = true,
                    avatarEmoji = "🔥",
                    gender = "Não informado",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                )
            )
        )
        composeTestRule.setContent {
            AuditScreenContainer {
                HostWaitingLobbyView(
                    roomSession = readySession,
                    participants = listOf("Alex", "Bia", "Rafa"),
                    onNudgeGuests = {},
                    onOpenSecretModal = {},
                    onOpenHostDiagnostics = {},
                    onStartMatch = {},
                    isDebugBuild = false,
                    onKickGuest = {},
                    onLeaveRoom = {},
                    onEditHostProfile = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/07_waiting_room_host_ready.png"
        )
    }

    @Test
    fun capture_08_waiting_room_guest_profile() {
        val guestSession = LocalRoomSession(
            roomCode = "4821",
            hostDeviceId = "host-1",
            roomState = RoomState.LOBBY_WAITING,
            devices = listOf(
                ConnectedDevice(
                    id = "host-1",
                    name = "Alex",
                    role = DeviceRole.HOST,
                    isReady = true,
                    avatarEmoji = "😎",
                    gender = "Masculino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                ),
                ConnectedDevice(
                    id = "guest-1",
                    name = "Bia",
                    role = DeviceRole.GUEST,
                    isReady = true,
                    avatarEmoji = "✨",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                ),
                ConnectedDevice(
                    id = "guest-2",
                    name = "Rafa",
                    role = DeviceRole.GUEST,
                    isReady = false,
                    avatarEmoji = "🎭",
                    gender = "Não informado",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    connectionStatus = ParticipantConnectionStatus.CONNECTED
                )
            )
        )
        composeTestRule.setContent {
            AuditScreenContainer {
                GuestWaitingLobbyView(
                    roomSession = guestSession,
                    myDeviceId = "guest-1",
                    onToggleReady = {},
                    onUpdateOwnProfile = {},
                    onLeaveRoom = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "$outputDir/08_waiting_room_guest_profile.png"
        )
    }
}
