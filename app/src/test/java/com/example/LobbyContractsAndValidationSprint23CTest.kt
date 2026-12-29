package com.example

import com.example.domain.CanonicalGameId
import com.example.domain.ConnectivityMode
import com.example.domain.GameIdentityContract
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.MatchNavigationContract
import com.example.domain.ParticipationFormat
import com.example.domain.SessionPersistence
import com.example.domain.SessionSnapshotValidator
import com.example.domain.TruthOrDareModeId
import com.example.domain.profile.PlayerProfile
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.RoomStartBlockReason
import com.example.ui.gameengine.RoomState
import com.example.ui.screens.lobby.LobbyDomainRules
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * MICRO-SPRINT 2.3-C — Testes de Domínio:
 * - Contratos tipados (ParticipationFormat / ConnectivityMode) sem REMOTE_ONLINE.
 * - Perfis estruturados com ID estável, sem inferência de gênero ou pré-seleção de ANY.
 * - Contagem real de pacotes derivada de UniversalContentLibrary.
 * - Todas as 11 condições de validação autoritativa de início de sala.
 * - Bloqueio real em startRoomMatch() e startSynchronizedCountdown(), incluindo cancelamento dinâmico.
 * - Persistência retrocompatível sem vazar PIN ou Bearer token.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LobbyContractsAndValidationSprint23CTest {

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
    }

    @Test
    fun typedParticipationAndConnectivityContractsExposeOnlySupportedModes() {
        assertEquals(listOf("SHARED_DEVICE", "INDIVIDUAL_DEVICES"), ParticipationFormat.values().map { it.name })
        assertEquals(listOf("NONE", "LOCAL_LAN"), ConnectivityMode.values().map { it.name })
        assertFalse("REMOTE_ONLINE não deve existir no escopo 2.3-C", ConnectivityMode.values().any { it.name.contains("REMOTE") || it.name.contains("ONLINE") })
    }

    @Test
    fun hostHydrationNeverInfersGenderOrPreSelectsAnyConsent() {
        val saved = PlayerProfile(displayName = "Rafael", avatar = "🔥", gender = "Masculino")
        val hydrated = LobbyDomainRules.hydrateHostProfile(saved, hostLevel = 4)

        assertEquals("Rafael", hydrated.displayName)
        assertEquals("🔥", hydrated.avatarId)
        assertEquals("Não informado", hydrated.gender)
        assertEquals(InteractionPreferenceContract.UNSPECIFIED, hydrated.interactionPreference)
        assertFalse("Host sem preferência explícita não deve ser considerado completo", hydrated.isProfileComplete())
        assertFalse("Não pode criar sala LAN sem preferência explícita do Host", LobbyDomainRules.canCreateLanRoom(hydrated))

        val completed = hydrated.copy(interactionPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
        assertTrue("Gênero 'Não informado' com preferência explícita deve ser perfil completo", completed.isProfileComplete())
        assertTrue(LobbyDomainRules.canCreateLanRoom(completed))
    }

    @Test
    fun localParticipantsUseUniqueStableIdsNotDerivedFromNames() {
        val p1 = LobbyDomainRules.createLocalParticipant("Ana")
        val p2 = LobbyDomainRules.createLocalParticipant("Ana")
        assertNotEquals("Participantes com mesmo nome devem ter IDs únicos", p1.participantId, p2.participantId)
        assertFalse(p1.participantId.contains("Ana"))
        assertEquals(InteractionPreferenceContract.UNSPECIFIED, p1.interactionPreference)
    }

    @Test
    fun packOptionsComputeRealCountsAndKeepFestaDistinctFromHot() {
        val packs = LobbyDomainRules.buildPackOptions()
        assertTrue("Deve haver pacotes canônicos carregados", packs.size >= 5)
        assertTrue("Pacotes devem refletir contagem real positiva da biblioteca", packs.any { it.compatibleCardCount > 0 })
        assertNotEquals(
            LobbyDomainRules.modeDescription(TruthOrDareModeId.FESTA),
            LobbyDomainRules.modeDescription(TruthOrDareModeId.HOT)
        )
        assertTrue(LobbyDomainRules.supportsLocalLanMultiplayer(CanonicalGameId.TRUTH_OR_DARE))
        assertFalse(LobbyDomainRules.supportsLocalLanMultiplayer(CanonicalGameId.NEVER_HAVE_I_EVER))
        assertFalse(LobbyDomainRules.supportsLocalLanMultiplayer(CanonicalGameId.DESIRE_AUCTION))
    }

    @Test
    fun validateStartReadinessEnforcesAll11MandatoryConditions() {
        val hostComplete = ConnectedDevice(
            id = "HOST_1", name = "Host", role = DeviceRole.HOST,
            avatarEmoji = "👑", isReady = true, gender = "Não informado",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )
        val guestReady = ConnectedDevice(
            id = "GUEST_1", name = "Convidado", role = DeviceRole.GUEST,
            avatarEmoji = "😎", isReady = true, gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.WOMEN_ONLY,
            connectionStatus = ParticipantConnectionStatus.CONNECTED
        )

        val validRoom = LocalRoomSession(
            roomCode = "4567",
            hostDeviceId = "HOST_1",
            roomState = RoomState.READY_TO_START,
            devices = listOf(hostComplete, guestReady)
        )
        assertTrue(validRoom.validateStartReadiness(isHostAuthenticated = true).canStart)

        // 1. Not authenticated host
        assertTrue(
            RoomStartBlockReason.NOT_AUTHENTICATED_HOST in
                validRoom.validateStartReadiness(isHostAuthenticated = false).blockingReasons
        )
        // 2. Invalid room state
        assertTrue(
            RoomStartBlockReason.INVALID_ROOM_STATE in
                validRoom.copy(roomState = RoomState.ENDED).validateStartReadiness().blockingReasons
        )
        // 3. Host disconnected
        assertTrue(
            RoomStartBlockReason.HOST_DISCONNECTED in
                validRoom.copy(devices = listOf(hostComplete.copy(connectionStatus = ParticipantConnectionStatus.DISCONNECTED), guestReady))
                    .validateStartReadiness().blockingReasons
        )
        // 4. Host profile incomplete
        assertTrue(
            RoomStartBlockReason.HOST_PROFILE_INCOMPLETE in
                validRoom.copy(devices = listOf(hostComplete.copy(physicalPreference = ""), guestReady))
                    .validateStartReadiness().blockingReasons
        )
        // 5 & 6. No guests & < 2 participants
        val hostOnly = validRoom.copy(devices = listOf(hostComplete)).validateStartReadiness()
        assertTrue(RoomStartBlockReason.NO_GUESTS_CONNECTED in hostOnly.blockingReasons)
        assertTrue(RoomStartBlockReason.INSUFFICIENT_PARTICIPANTS in hostOnly.blockingReasons)
        // 7. Duplicate IDs
        assertTrue(
            RoomStartBlockReason.DUPLICATE_OR_INVALID_IDS in
                validRoom.copy(devices = listOf(hostComplete, guestReady, guestReady)).validateStartReadiness().blockingReasons
        )
        // 8. Incomplete guest profile
        assertTrue(
            RoomStartBlockReason.INCOMPLETE_PARTICIPANT_PROFILES in
                validRoom.copy(devices = listOf(hostComplete, guestReady.copy(physicalPreference = "")))
                    .validateStartReadiness().blockingReasons
        )
        // 9. Reconnecting/disconnected guest
        assertTrue(
            RoomStartBlockReason.DISCONNECTED_OR_RECONNECTING_GUESTS in
                validRoom.copy(devices = listOf(hostComplete, guestReady.copy(connectionStatus = ParticipantConnectionStatus.RECONNECTING)))
                    .validateStartReadiness().blockingReasons
        )
        // 10. Unready guest
        assertTrue(
            RoomStartBlockReason.UNREADY_GUESTS in
                validRoom.copy(devices = listOf(hostComplete, guestReady.copy(isReady = false)))
                    .validateStartReadiness().blockingReasons
        )
        // 11. Conflicting countdown/shutdown
        assertTrue(
            RoomStartBlockReason.CONFLICTING_COUNTDOWN_OR_SHUTDOWN in
                validRoom.validateStartReadiness(hasConflictingCountdownOrShutdown = true).blockingReasons
        )
    }

    @Test
    fun domainStartRoomMatchAndCountdownBlockInvalidRoomsAndAbortOnMidCountdownInvalidation() {
        val room = LocalRoomSyncEngine.createRoom(
            hostName = "Anfitrião",
            hostPhysicalPreference = InteractionPreferenceContract.ANY
        )

        // Sem convidado -> bloqueado em startRoomMatch() e startSynchronizedCountdown()
        assertFalse(LocalRoomSyncEngine.startRoomMatch())
        assertFalse(LocalRoomSyncEngine.startSynchronizedCountdown(stepDelayMs = 40L, callbackDispatcher = Dispatchers.Default))
        assertNotEquals(RoomState.GAME_IN_PROGRESS, LocalRoomSyncEngine.currentRoom.value?.roomState)

        // Convidado sem preferência -> não consegue marcar pronto -> bloqueado
        assertTrue(LocalRoomSyncEngine.joinRoom(code = room.roomCode, guestName = "Pedro", physicalPreference = ""))
        val guestId = LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.role == DeviceRole.GUEST }.id
        assertFalse("Convidado com perfil incompleto não pode marcar pronto", LocalRoomSyncEngine.toggleReadyState(guestId))
        assertFalse(LocalRoomSyncEngine.startRoomMatch())

        // Convidado completa perfil e confirma pronto -> countdown inicia
        assertTrue(
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
                actorDeviceId = guestId,
                targetDeviceId = guestId,
                physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
            )
        )
        assertTrue(LocalRoomSyncEngine.toggleReadyState(guestId))
        assertTrue(LocalRoomSyncEngine.validateRoomStart().canStart)

        val cancelledLatch = CountDownLatch(1)
        val finished = AtomicBoolean(false)
        assertTrue(
            LocalRoomSyncEngine.startSynchronizedCountdown(
                onFinished = { finished.set(true) },
                stepDelayMs = 120L,
                callbackDispatcher = Dispatchers.Default,
                onCancelled = { cancelledLatch.countDown() }
            )
        )
        // Duplo disparo concorrente bloqueado
        assertFalse("Não pode iniciar countdown duplicado", LocalRoomSyncEngine.startSynchronizedCountdown(stepDelayMs = 120L))

        // Edição de perfil do convidado durante countdown invalida isReady e cancela início!
        Thread.sleep(60)
        assertTrue(
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
                actorDeviceId = guestId,
                targetDeviceId = guestId,
                physicalPreference = InteractionPreferenceContract.WOMEN_ONLY
            )
        )
        Thread.sleep(250)
        assertFalse("Partida não pode iniciar após invalidação de prontidão", finished.get())
        assertFalse(LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestId }.isReady)
        assertNotEquals(RoomState.GAME_IN_PROGRESS, LocalRoomSyncEngine.currentRoom.value?.roomState)
    }

    @Test
    fun sessionPersistenceRoundTripsTypedParticipationWithoutLeakingVolatileCredentials() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.FESTA,
            participants = listOf("Ana", "Bruno"),
            participantProfiles = listOf(
                LobbyParticipantProfile("id_a", "Ana", "🔥", "Feminino", InteractionPreferenceContract.WOMEN_ONLY),
                LobbyParticipantProfile("id_b", "Bruno", "😎", "Masculino", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
            ),
            participationFormat = ParticipationFormat.INDIVIDUAL_DEVICES,
            connectivityMode = ConnectivityMode.LOCAL_LAN
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        assertEquals(ParticipationFormat.INDIVIDUAL_DEVICES, session.config.participationFormat)
        assertEquals(ConnectivityMode.LOCAL_LAN, session.config.connectivityMode)

        val serialized = SessionPersistence.serializeActiveGameSession(session, sequenceNumber = 1L)
        assertFalse("Snapshot nunca pode persistir Bearer token", serialized.contains("sessionToken"))
        assertFalse("Snapshot nunca pode persistir roomCode volátil", serialized.contains("roomCode"))

        val warnings = mutableListOf<String>()
        val defaults = mutableListOf<String>()
        val (restored, report) = SessionSnapshotValidator.validateAndBuildSession(JSONObject(serialized), warnings, defaults)
        assertTrue(report.isValid)
        assertNotNull(restored)
        assertEquals(ParticipationFormat.INDIVIDUAL_DEVICES, restored!!.config.participationFormat)
        assertEquals(ConnectivityMode.LOCAL_LAN, restored.config.connectivityMode)

        val roundTrippedContract = GameIdentityContract.contractFromSession(restored)
        assertEquals(ParticipationFormat.INDIVIDUAL_DEVICES, roundTrippedContract.participationFormat)
        assertEquals(ConnectivityMode.LOCAL_LAN, roundTrippedContract.connectivityMode)
    }
}
