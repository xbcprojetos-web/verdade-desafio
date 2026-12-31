package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.DigitalInteractionPreferences
import com.example.domain.DigitalMediaRequirement
import com.example.domain.ExperienceJourneyEngine
import com.example.domain.InteractionPreferenceContract
import com.example.firebase.MemberConsentDoc
import com.example.firebase.OnlineRoomBackend
import com.example.firebase.OnlineRoomDoc
import com.example.firebase.OnlineRoomSerializer
import com.example.firebase.OnlineRoomTransportController
import com.example.firebase.RoomActionDoc
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.LocalRoomSession
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.ParticipantConnectionStatus
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.RoomSessionSnapshot
import com.example.ui.gameengine.RoomState
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.screens.ChaosEventSystem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/**
 * MICRO-SPRINT — Fechamento do Consentimento Digital.
 *
 * Cobre integralmente os 6 cenários obrigatórios dos dois defeitos corrigidos:
 * 1. Alterar preferências digitais no convidado Online e reabrir perfil (fail-closed antes da confirmação;
 *    preferências confirmadas preservadas após confirmação individual do anfitrião).
 * 2. Receber atualizações da sala compartilhada (sem digitalPreferences em devicesJson) sem perder
 *    as preferências confirmadas do próprio convidado nem expor preferências de terceiros.
 * 3. Revogar preferência durante partida Online: efeito restritivo imediato, recebimento pelo anfitrião
 *    e invalidação imediata da carta ativa incompatível.
 * 4. Dois participantes com apelidos idênticos e IDs autenticados distintos: isolamento estrito.
 * 5. Provar que alterar um participante NÃO modifica o consentimento de terceiros e que identidade
 *    ambígua/ausente falha fechada em todos os resolvedores de consentimento.
 * 6. Provar que terceiros não conseguem visualizar ou alterar preferências privadas, sem armazenar
 *    mídias/contatos/conversas externas e mantendo fail-closed quando a atualização falha.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DigitalConsentClosureMicroSprintTest {

    private lateinit var context: Context
    private lateinit var backend: ConsentRulesOnlineBackend

    private val fullAdultPrefs = DigitalInteractionPreferences(
        adultConfirmed18Plus = true,
        allowText = true,
        allowSendAudio = true,
        allowReceiveAudio = true,
        allowSendPhoto = true,
        allowReceivePhoto = true,
        allowSendRecordedVideo = false,
        allowReceiveRecordedVideo = false,
        allowVideoCall = false
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.resetForTests()
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
        ContentDirectorAI.clearAllHistory()
        ChaosEventSystem.resetHistory()
        backend = ConsentRulesOnlineBackend()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        OnlineRoomTransportController.resetForTests()
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
    }

    private fun setupSession(
        mode: GameplayMode,
        players: List<PlayerConfig>,
        level: Int = 5
    ): GameSession {
        val order = players.map { it.id }
        val session = GameSession(
            gameId = "verdade_ou_desafio",
            config = GameSessionConfig(
                players = players,
                playerOrder = order,
                whoStarts = order.firstOrNull() ?: "p1",
                gameplayMode = mode,
                baseIntensity = level,
                sessionProfile = "Ousado 🔥"
            )
        )
        SessionConstitution.activeSession = session
        return session
    }

    // =========================================================================
    // TESTE 1: Convidado Online salva preferências -> fail-closed até confirmação -> reabre perfil
    // =========================================================================
    @Test
    fun test1_onlineGuestSavesDigitalPreferences_failClosedBeforeConfirmation_andPersistsOnProfileReopen() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val roomCode = "518294"
        val bobDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid)

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode, hostName = "Alice")).isSuccess)

        // Convidado entra na sala Online
        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        val joinRes = LocalRoomSyncEngine.joinOnlineRoom(
            context = context,
            code = roomCode,
            guestName = "Bob",
            gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.ANY
        )
        assertTrue(joinRes.isSuccess)

        // Host publica estado incluindo Bob na lista pública de dispositivos (sem digitalPreferences)
        backend.publishRoomWithDevicesAs(
            uid = hostUid,
            roomCode = roomCode,
            devices = listOf(
                buildHostDevice("Alice"),
                buildGuestDevice(bobDeviceId, "Bob")
            )
        )
        waitUntil { LocalRoomSyncEngine.currentRoom.value?.devices?.any { it.id == bobDeviceId } == true }

        // Convidado habilita preferências digitais enquanto ainda NÃO confirmadas pelo anfitrião
        val desired = DigitalInteractionPreferences(
            adultConfirmed18Plus = true,
            allowText = true,
            allowSendAudio = true,
            allowReceiveAudio = true
        )
        assertTrue(LocalRoomSyncEngine.updateOwnProfile(digitalPreferences = desired))
        waitUntil { backend.readConsentInternal(roomCode, bobUid) != null }

        val unconfirmedDoc = backend.readConsentInternal(roomCode, bobUid)!!
        assertEquals(1L, unconfirmedDoc.revision)
        assertEquals(0L, unconfirmedDoc.confirmedRevision)

        // Antes da confirmação do anfitrião: comportamento seguro (fail-closed)
        assertTrue(LocalRoomSyncEngine.isOnlineSelfConsentPendingConfirmation())
        assertEquals(
            DigitalInteractionPreferences.DEFAULT_DISABLED,
            LocalRoomSyncEngine.effectiveOnlineSelfDigitalPreferences()
        )
        val deviceBeforeConfirm = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == bobDeviceId }
        assertEquals(DigitalInteractionPreferences.DEFAULT_DISABLED, deviceBeforeConfirm?.digitalPreferences)

        // Anfitrião confirma individualmente a revisão 1 do convidado
        assertTrue(backend.confirmMemberDigitalConsentAs(hostUid, roomCode, bobUid, confirmedRevision = 1L).isSuccess)
        waitUntil { !LocalRoomSyncEngine.isOnlineSelfConsentPendingConfirmation() }

        // Ao reabrir o perfil (lendo myDevice.digitalPreferences do currentRoom), o convidado vê suas preferências confirmadas
        val reopenedProfileDevice = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == bobDeviceId }
        assertNotNull(reopenedProfileDevice)
        assertEquals(desired, reopenedProfileDevice!!.digitalPreferences)
        assertEquals(desired, LocalRoomSyncEngine.effectiveOnlineSelfDigitalPreferences())
    }

    // =========================================================================
    // TESTE 2: Atualizações da sala compartilhada preservam preferências confirmadas sem vazamento
    // =========================================================================
    @Test
    fun test2_sharedRoomUpdatesPreserveConfirmedSelfPreferences_andNeverExposeOthersInSharedRoomDoc() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val carolUid = "uid_guest_carol"
        val roomCode = "629384"
        val bobDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid)
        val carolDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(carolUid)

        backend.actingUid = hostUid
        assertTrue(backend.createRoom(buildHostSession(roomCode, hostName = "Alice")).isSuccess)

        // Carol também está na sala com preferências próprias habilitadas
        assertTrue(backend.joinRoomAs(carolUid, roomCode, buildGuestDevice(carolDeviceId, "Carol")).isSuccess)
        assertTrue(
            backend.upsertOwnDigitalConsentAs(
                uid = carolUid,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = backend.snapshot(roomCode)!!.roomInstanceId,
                deviceId = carolDeviceId,
                preferences = fullAdultPrefs,
                revision = 1L,
                isHostSelf = false
            ).isSuccess
        )

        // Bob entra e confirma suas preferências
        backend.actingUid = bobUid
        OnlineRoomTransportController.installTestBackendForTests(backend, bobUid)
        assertTrue(
            LocalRoomSyncEngine.joinOnlineRoom(
                context = context,
                code = roomCode,
                guestName = "Bob",
                gender = "Masculino",
                physicalPreference = InteractionPreferenceContract.ANY
            ).isSuccess
        )

        val bobPrefs = DigitalInteractionPreferences(
            adultConfirmed18Plus = true,
            allowText = true,
            allowSendPhoto = true,
            allowReceivePhoto = true
        )
        assertTrue(LocalRoomSyncEngine.updateOwnProfile(digitalPreferences = bobPrefs))
        waitUntil { backend.readConsentInternal(roomCode, bobUid) != null }
        assertTrue(backend.confirmMemberDigitalConsentAs(hostUid, roomCode, bobUid, confirmedRevision = 1L).isSuccess)

        // Anfitrião publica múltiplas atualizações da sala compartilhada (mudança de rodada, carta, participantes)
        val hostDevicesWithPrefs = listOf(
            buildHostDevice("Alice").copy(digitalPreferences = fullAdultPrefs),
            buildGuestDevice(bobDeviceId, "Bob").copy(digitalPreferences = bobPrefs),
            buildGuestDevice(carolDeviceId, "Carol").copy(digitalPreferences = fullAdultPrefs)
        )
        backend.publishRoomWithDevicesAs(
            uid = hostUid,
            roomCode = roomCode,
            devices = hostDevicesWithPrefs,
            roundNumber = 3,
            cardText = "Rodada 3 em andamento"
        )
        backend.publishRoomWithDevicesAs(
            uid = hostUid,
            roomCode = roomCode,
            devices = hostDevicesWithPrefs,
            roundNumber = 4,
            cardText = "Rodada 4 em andamento"
        )

        waitUntil { LocalRoomSyncEngine.currentRoom.value?.snapshot?.currentRoundNumber == 4 }

        // Documento compartilhado da sala NÃO contém preferências digitais de nenhum participante
        val sharedRoomDoc = backend.snapshot(roomCode)!!
        assertFalse(sharedRoomDoc.devicesJson.contains("digitalPreferences"))
        assertFalse(sharedRoomDoc.devicesJson.contains("allowSendPhoto"))
        assertFalse(sharedRoomDoc.devicesJson.contains("adultConfirmed18Plus"))

        // Bob mantém suas próprias preferências confirmadas intactas após todas as atualizações da sala
        val syncedRoom = LocalRoomSyncEngine.currentRoom.value!!
        assertEquals(bobPrefs, syncedRoom.devices.find { it.id == bobDeviceId }?.digitalPreferences)
        // Preferências digitais do anfitrião e de Carol NÃO são expostas para Bob
        assertEquals(
            DigitalInteractionPreferences.DEFAULT_DISABLED,
            syncedRoom.devices.find { it.id == syncedRoom.hostDeviceId }?.digitalPreferences
        )
        assertEquals(
            DigitalInteractionPreferences.DEFAULT_DISABLED,
            syncedRoom.devices.find { it.id == carolDeviceId }?.digitalPreferences
        )
    }

    // =========================================================================
    // TESTE 3: Revogação durante partida Online -> Host recebe e invalida carta ativa
    // =========================================================================
    @Test
    fun test3_revocationDuringOnlineMatch_receivedByHost_andImmediatelyInvalidatesActiveCard() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val bobDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid)
        val virtualPhotoCard = ContentDirectorAI.getLibrarySnapshot()
            .first { it.mediaRequirement == DigitalMediaRequirement.PHOTO }

        // 1. Anfitrião cria a sala Online via LocalRoomSyncEngine
        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Alice",
            hostGender = "Feminino",
            hostPhysicalPreference = InteractionPreferenceContract.ANY
        ).getOrThrow()
        val roomCode = created.roomCode
        val hostDeviceId = created.hostDeviceId

        // Host habilita suas preferências digitais e recebe Bob
        assertTrue(LocalRoomSyncEngine.applyAuthorizedProfileUpdate(hostDeviceId, hostDeviceId, digitalPreferences = fullAdultPrefs))
        assertTrue(backend.joinRoomAs(bobUid, roomCode, buildGuestDevice(bobDeviceId, "Bob")).isSuccess)
        waitUntil { LocalRoomSyncEngine.currentRoom.value?.devices?.any { it.id == bobDeviceId } == true }

        // Bob habilita e sincroniza consentimento digital (rev 1) -> Host recebe e confirma automaticamente
        assertTrue(
            backend.upsertOwnDigitalConsentAs(
                uid = bobUid,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = created.roomInstanceId,
                deviceId = bobDeviceId,
                preferences = fullAdultPrefs,
                revision = 1L,
                isHostSelf = false
            ).isSuccess
        )
        waitUntil { backend.readConsentInternal(roomCode, bobUid)?.confirmedRevision == 1L }
        assertEquals(
            fullAdultPrefs,
            LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == bobDeviceId }?.digitalPreferences
        )

        // Partida ativa em modo remoto (Online Cloud Room -> isCurrentSessionRemote == true)
        setupSession(
            mode = GameplayMode.CASAL,
            players = listOf(
                PlayerConfig(
                    id = hostDeviceId,
                    name = "Alice",
                    nickname = "Alice",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    digitalPreferences = fullAdultPrefs
                ),
                PlayerConfig(
                    id = bobDeviceId,
                    name = "Bob",
                    nickname = "Bob",
                    gender = "Masculino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    digitalPreferences = fullAdultPrefs
                )
            )
        )

        assertTrue(
            "Carta virtual de foto deve ser válida antes da revogação",
            ContentDirectorAI.isCardCompatibleWithCurrentPreferences(
                item = virtualPhotoCard,
                activePlayerId = hostDeviceId,
                targetPlayerId = bobDeviceId,
                activePlayerName = "Alice",
                targetPlayerName = "Bob"
            )
        )

        // 2. Bob revoga allowReceivePhoto durante a partida (rev 2)
        val revokedPrefs = fullAdultPrefs.copy(allowReceivePhoto = false, allowSendPhoto = false)
        assertTrue(
            backend.upsertOwnDigitalConsentAs(
                uid = bobUid,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = created.roomInstanceId,
                deviceId = bobDeviceId,
                preferences = revokedPrefs,
                revision = 2L,
                isHostSelf = false
            ).isSuccess
        )

        // Host recebe a revogação, atualiza o dispositivo e a sessão ativa e confirma rev 2
        waitUntil { backend.readConsentInternal(roomCode, bobUid)?.confirmedRevision == 2L }

        val updatedBobInRoom = LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == bobDeviceId }
        val updatedBobInMatch = SessionConstitution.activeSession?.config?.players?.find { it.id == bobDeviceId }
        assertEquals(revokedPrefs, updatedBobInRoom?.digitalPreferences)
        assertEquals(revokedPrefs, updatedBobInMatch?.digitalPreferences)

        // Carta ativa incompatível deve ser invalidada imediatamente
        assertFalse(
            "Carta virtual de foto DEVE ser invalidada imediatamente após revogação online",
            ContentDirectorAI.isCardCompatibleWithCurrentPreferences(
                item = virtualPhotoCard,
                activePlayerId = hostDeviceId,
                targetPlayerId = bobDeviceId,
                activePlayerName = "Alice",
                targetPlayerName = "Bob"
            )
        )
    }

    // =========================================================================
    // TESTE 4: Dois participantes com apelidos idênticos e IDs distintos -> isolamento total
    // =========================================================================
    @Test
    fun test4_duplicateNicknamesWithDistinctIds_updatingOneNeverModifiesThirdParty() = runBlocking {
        val hostUid = "uid_host_alice"
        val ana1Uid = "uid_guest_ana_01"
        val ana2Uid = "uid_guest_ana_02"
        val ana1Id = OnlineRoomTransportController.canonicalCloudDeviceId(ana1Uid)
        val ana2Id = OnlineRoomTransportController.canonicalCloudDeviceId(ana2Uid)

        backend.actingUid = hostUid
        OnlineRoomTransportController.installTestBackendForTests(backend, hostUid)
        val created = LocalRoomSyncEngine.createOnlineRoom(
            context = context,
            hostName = "Host",
            hostGender = "Masculino",
            hostPhysicalPreference = InteractionPreferenceContract.ANY
        ).getOrThrow()

        // Duas convidadas com o EXATO mesmo apelido "Ana" e IDs autenticados distintos
        assertTrue(backend.joinRoomAs(ana1Uid, created.roomCode, buildGuestDevice(ana1Id, "Ana")).isSuccess)
        assertTrue(backend.joinRoomAs(ana2Uid, created.roomCode, buildGuestDevice(ana2Id, "Ana")).isSuccess)
        waitUntil {
            val ids = LocalRoomSyncEngine.currentRoom.value?.devices?.map { it.id }.orEmpty()
            ana1Id in ids && ana2Id in ids
        }

        val ana1Prefs = fullAdultPrefs
        val ana2Prefs = DigitalInteractionPreferences(
            adultConfirmed18Plus = true,
            allowText = true
        )

        setupSession(
            mode = GameplayMode.FESTA,
            players = listOf(
                PlayerConfig(
                    id = created.hostDeviceId,
                    name = "Host",
                    nickname = "Host",
                    gender = "Masculino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    digitalPreferences = fullAdultPrefs
                ),
                PlayerConfig(
                    id = ana1Id,
                    name = "Ana",
                    nickname = "Ana",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    digitalPreferences = ana1Prefs
                ),
                PlayerConfig(
                    id = ana2Id,
                    name = "Ana",
                    nickname = "Ana",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                    digitalPreferences = ana2Prefs
                )
            )
        )

        // Alterar preferências de ana1 NÃO pode afetar ana2 (mesmo com apelido "Ana" idêntico)
        val ana1Revoked = DigitalInteractionPreferences.DEFAULT_DISABLED
        assertTrue(
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
                actorDeviceId = ana1Id,
                targetDeviceId = ana1Id,
                gender = "Feminino",
                physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                digitalPreferences = ana1Revoked
            )
        )

        val playersAfterAna1Update = SessionConstitution.activeSession!!.config.players
        assertEquals(ana1Revoked, playersAfterAna1Update.first { it.id == ana1Id }.digitalPreferences)
        assertEquals(ana2Prefs, playersAfterAna1Update.first { it.id == ana2Id }.digitalPreferences)
        assertEquals(
            InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            playersAfterAna1Update.first { it.id == ana2Id }.physicalPreference
        )

        // Chamada direta com participantId vazio ou inexistente e previousName="Ana" NÃO pode alterar NINGUÉM
        LocalRoomSyncEngine.propagateProfileChangeToActiveMatch(
            participantId = "",
            previousName = "Ana",
            newName = "Ana",
            newGender = "Outro",
            newPhysicalPreference = InteractionPreferenceContract.ANY,
            newDigitalPreferences = fullAdultPrefs
        )
        LocalRoomSyncEngine.propagateProfileChangeToActiveMatch(
            participantId = "CLOUD_inexistente",
            previousName = "Ana",
            newName = "Ana",
            newGender = "Outro",
            newPhysicalPreference = InteractionPreferenceContract.ANY,
            newDigitalPreferences = fullAdultPrefs
        )

        val playersAfterInvalidCalls = SessionConstitution.activeSession!!.config.players
        assertEquals(ana1Revoked, playersAfterInvalidCalls.first { it.id == ana1Id }.digitalPreferences)
        assertEquals(ana2Prefs, playersAfterInvalidCalls.first { it.id == ana2Id }.digitalPreferences)
        assertEquals(
            InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            playersAfterInvalidCalls.first { it.id == ana1Id }.physicalPreference
        )
        assertEquals(
            InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            playersAfterInvalidCalls.first { it.id == ana2Id }.physicalPreference
        )
    }

    // =========================================================================
    // TESTE 5: Resolução de identidade por ID único + fail-closed para nomes duplicados/ambíguos
    // =========================================================================
    @Test
    fun test5_duplicateNicknamesAndUnknownIdentity_failClosedInConsentAndChaosResolution() = runBlocking {
        val anaAllowedId = "CLOUD_ana_allowed"
        val anaBlockedId = "CLOUD_ana_blocked"
        val hostId = "DEV_HOST_1"
        val virtualPhotoCard = ContentDirectorAI.getLibrarySnapshot()
            .first { it.mediaRequirement == DigitalMediaRequirement.PHOTO }

        val session = setupSession(
            mode = GameplayMode.FESTA,
            players = listOf(
                PlayerConfig(
                    id = hostId,
                    name = "Lucas",
                    nickname = "Lucas",
                    gender = "Masculino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    digitalPreferences = fullAdultPrefs
                ),
                PlayerConfig(
                    id = anaAllowedId,
                    name = "Ana",
                    nickname = "Ana",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.ANY,
                    digitalPreferences = fullAdultPrefs
                ),
                PlayerConfig(
                    id = anaBlockedId,
                    name = "Ana",
                    nickname = "Ana",
                    gender = "Feminino",
                    physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
                    digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED
                )
            )
        )

        // 1. Com IDs explícitos, cada "Ana" é resolvida de forma estritamente independente
        assertEquals(anaAllowedId, ContentDirectorAI.resolveSessionPlayer(session, anaAllowedId, "Ana")?.id)
        assertEquals(anaBlockedId, ContentDirectorAI.resolveSessionPlayer(session, anaBlockedId, "Ana")?.id)

        val constraintsAllowed = ChaosEventSystem.resolveConstraintsForSession(
            session = session,
            activePlayerId = hostId,
            targetPlayerId = anaAllowedId,
            activePlayerName = "Lucas",
            targetPlayerName = "Ana"
        )
        val constraintsBlocked = ChaosEventSystem.resolveConstraintsForSession(
            session = session,
            activePlayerId = hostId,
            targetPlayerId = anaBlockedId,
            activePlayerName = "Lucas",
            targetPlayerName = "Ana"
        )
        assertTrue("Par com anaAllowed deve permitir contato físico local", constraintsAllowed.allowPhysicalContact)
        assertFalse("Par com anaBlocked DEVE bloquear contato físico local", constraintsBlocked.allowPhysicalContact)

        // 2. Com ID desconhecido, NUNCA faz fallback para o apelido "Ana" -> fail-closed
        assertNull(ContentDirectorAI.resolveSessionPlayer(session, "CLOUD_unknown", "Ana"))
        val constraintsUnknownId = ChaosEventSystem.resolveConstraintsForSession(
            session = session,
            activePlayerId = hostId,
            targetPlayerId = "CLOUD_unknown",
            activePlayerName = "Lucas",
            targetPlayerName = "Ana"
        )
        assertFalse("ID desconhecido nunca pode presumir autorização", constraintsUnknownId.allowPhysicalContact)

        // 3. Sem ID em modo local com apelido duplicado "Ana" -> ambíguo -> retorna null (fail-closed)
        assertNull(ContentDirectorAI.resolveSessionPlayer(session, null, "Ana"))
        val constraintsAmbiguousName = ChaosEventSystem.resolveConstraintsForSession(
            session = session,
            activePlayerId = hostId,
            targetPlayerId = null,
            activePlayerName = "Lucas",
            targetPlayerName = "Ana"
        )
        assertFalse("Apelido duplicado sem ID deve falhar fechado", constraintsAmbiguousName.allowPhysicalContact)

        // 4. Em sessão multiplayer conectada, ausência de ID retorna null até para nome único ("Lucas")
        backend.actingUid = "uid_host_lucas"
        OnlineRoomTransportController.installTestBackendForTests(backend, "uid_host_lucas")
        assertTrue(
            LocalRoomSyncEngine.createOnlineRoom(
                context = context,
                hostName = "Lucas",
                hostGender = "Masculino",
                hostPhysicalPreference = InteractionPreferenceContract.ANY
            ).isSuccess
        )
        assertNull(
            "Em sessão multiplayer conectada, nome sem ID nunca resolve participante",
            ContentDirectorAI.resolveSessionPlayer(session, null, "Lucas")
        )
        assertFalse(
            "Carta virtual sem ID em sessão online deve falhar fechada",
            ContentDirectorAI.isCardCompatibleWithCurrentPreferences(
                item = virtualPhotoCard,
                activePlayerId = null,
                targetPlayerId = null,
                activePlayerName = "Lucas",
                targetPlayerName = "Ana"
            )
        )
    }

    // =========================================================================
    // TESTE 6: Terceiros bloqueados + sem mídias/contatos + falha mantém fail-closed
    // =========================================================================
    @Test
    fun test6_thirdPartiesCannotReadOrModifyPrivateConsents_noMediaStored_andFailureStaysFailClosed() = runBlocking {
        val hostUid = "uid_host_alice"
        val bobUid = "uid_guest_bob"
        val carolUid = "uid_guest_carol"
        val eveUid = "uid_outsider_eve"
        val roomCode = "734920"
        val bobDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(bobUid)
        val carolDeviceId = OnlineRoomTransportController.canonicalCloudDeviceId(carolUid)

        backend.actingUid = hostUid
        val created = backend.createRoom(buildHostSession(roomCode, hostName = "Alice")).getOrThrow()
        assertTrue(backend.joinRoomAs(bobUid, roomCode, buildGuestDevice(bobDeviceId, "Bob")).isSuccess)
        assertTrue(backend.joinRoomAs(carolUid, roomCode, buildGuestDevice(carolDeviceId, "Carol")).isSuccess)

        // Bob salva preferências privadas
        assertTrue(
            backend.upsertOwnDigitalConsentAs(
                uid = bobUid,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = created.roomInstanceId,
                deviceId = bobDeviceId,
                preferences = fullAdultPrefs,
                revision = 1L,
                isHostSelf = false
            ).isSuccess
        )

        // Outro convidado (Carol) NÃO pode ler, listar nem alterar preferências de Bob
        assertTrue(backend.readConsentAs(carolUid, roomCode, bobUid).isFailure)
        assertTrue(
            backend.upsertOwnDigitalConsentAs(
                uid = carolUid,
                targetMemberUid = bobUid,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = created.roomInstanceId,
                deviceId = bobDeviceId,
                preferences = DigitalInteractionPreferences.DEFAULT_DISABLED,
                revision = 2L,
                isHostSelf = false
            ).isFailure
        )

        // Estranho fora da sala (Eve) NÃO pode ler nem gravar
        assertTrue(backend.readConsentAs(eveUid, roomCode, bobUid).isFailure)

        // Anfitrião NÃO pode alterar flags booleanas de Bob (apenas confirmedRevision)
        assertTrue(
            backend.upsertOwnDigitalConsentAs(
                uid = hostUid,
                targetMemberUid = bobUid,
                roomCode = roomCode,
                hostUid = hostUid,
                roomInstanceId = created.roomInstanceId,
                deviceId = bobDeviceId,
                preferences = fullAdultPrefs.copy(allowVideoCall = true),
                revision = 2L,
                isHostSelf = false
            ).isFailure
        )
        assertFalse(backend.readConsentInternal(roomCode, bobUid)!!.allowVideoCall)

        // Schema de serialização contém exclusivamente flags booleanas e metadados técnicos (zero mídias/contatos/conversas)
        val createMap = OnlineRoomSerializer.buildMemberConsentCreateMap(
            memberUid = bobUid,
            hostUid = hostUid,
            deviceId = bobDeviceId,
            roomCode = roomCode,
            roomInstanceId = created.roomInstanceId,
            preferences = fullAdultPrefs,
            revision = 1L,
            confirmedRevision = 0L
        )
        val allowedKeys = setOf(
            "memberUid", "hostUid", "deviceId", "roomCode", "roomInstanceId",
            "adultConfirmed18Plus", "allowText", "allowSendAudio", "allowReceiveAudio",
            "allowSendPhoto", "allowReceivePhoto", "allowSendRecordedVideo",
            "allowReceiveRecordedVideo", "allowVideoCall",
            "revision", "confirmedRevision", "createdAt", "updatedAt"
        )
        assertEquals(allowedKeys, createMap.keys)

        // Quando a confirmação/envio falha no convidado, preferências permanecem fail-closed
        backend.actingUid = carolUid
        OnlineRoomTransportController.installTestBackendForTests(backend, carolUid)
        assertTrue(
            LocalRoomSyncEngine.joinOnlineRoom(
                context = context,
                code = roomCode,
                guestName = "Carol",
                gender = "Feminino",
                physicalPreference = InteractionPreferenceContract.ANY
            ).isSuccess
        )
        backend.failNextConsentWrite = true
        assertTrue(LocalRoomSyncEngine.updateOwnProfile(digitalPreferences = fullAdultPrefs))
        waitUntil { !LocalRoomSyncEngine.isOnlineSelfConsentPendingConfirmation() }

        assertEquals(
            "Falha no envio não pode habilitar preferências não confirmadas",
            DigitalInteractionPreferences.DEFAULT_DISABLED,
            LocalRoomSyncEngine.effectiveOnlineSelfDigitalPreferences()
        )
        assertEquals(
            DigitalInteractionPreferences.DEFAULT_DISABLED,
            LocalRoomSyncEngine.currentRoom.value?.devices?.find { it.id == carolDeviceId }?.digitalPreferences
        )
    }

    // =========================================================================
    // HELPERS & RULES-ENFORCING IN-MEMORY BACKEND
    // =========================================================================

    private fun buildHostDevice(name: String): ConnectedDevice = ConnectedDevice(
        id = "DEV_HOST_1",
        name = name,
        role = DeviceRole.HOST,
        avatarEmoji = "👑",
        isReady = true,
        gender = "Feminino",
        physicalPreference = InteractionPreferenceContract.ANY,
        connectionStatus = ParticipantConnectionStatus.CONNECTED
    )

    private fun buildGuestDevice(deviceId: String, name: String): ConnectedDevice = ConnectedDevice(
        id = deviceId,
        name = name,
        role = DeviceRole.GUEST,
        avatarEmoji = "🔥",
        isReady = false,
        gender = "Masculino",
        physicalPreference = InteractionPreferenceContract.ANY,
        connectionStatus = ParticipantConnectionStatus.CONNECTED
    )

    private fun buildHostSession(roomCode: String, hostName: String): LocalRoomSession = LocalRoomSession(
        roomCode = roomCode,
        roomInstanceId = "inst_$roomCode",
        hostDeviceId = "DEV_HOST_1",
        roomState = RoomState.LOBBY_WAITING,
        devices = listOf(buildHostDevice(hostName)),
        snapshot = RoomSessionSnapshot(
            roomName = "Sala Online #$roomCode",
            hostName = hostName
        )
    )

    private suspend fun waitUntil(timeoutMs: Long = 3000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(15L)
        }
        assertTrue("Condição assíncrona não foi satisfeita dentro de ${timeoutMs}ms", predicate())
    }

    private class ConsentRulesOnlineBackend : OnlineRoomBackend {
        @Volatile
        var actingUid: String = "uid_host_alice"

        @Volatile
        var failNextConsentWrite: Boolean = false

        private val lock = Any()
        private val rooms = mutableMapOf<String, OnlineRoomDoc>()
        private val roomFlows = mutableMapOf<String, MutableStateFlow<OnlineRoomDoc?>>()
        private val actions = mutableMapOf<String, MutableMap<String, RoomActionDoc>>()
        private val actionFlows = mutableMapOf<String, MutableStateFlow<List<RoomActionDoc>>>()
        private val consents = mutableMapOf<String, MutableMap<String, MemberConsentDoc>>()
        private val consentFlows = mutableMapOf<String, MutableStateFlow<List<MemberConsentDoc>>>()

        private fun roomFlow(roomCode: String): MutableStateFlow<OnlineRoomDoc?> =
            synchronized(lock) { roomFlows.getOrPut(roomCode) { MutableStateFlow(rooms[roomCode]) } }

        private fun actionFlow(roomCode: String): MutableStateFlow<List<RoomActionDoc>> =
            synchronized(lock) { actionFlows.getOrPut(roomCode) { MutableStateFlow(emptyList()) } }

        private fun consentFlow(roomCode: String): MutableStateFlow<List<MemberConsentDoc>> =
            synchronized(lock) { consentFlows.getOrPut(roomCode) { MutableStateFlow(emptyList()) } }

        fun snapshot(roomCode: String): OnlineRoomDoc? = synchronized(lock) { rooms[roomCode] }

        fun readConsentInternal(roomCode: String, memberUid: String): MemberConsentDoc? =
            synchronized(lock) { consents[roomCode]?.get(memberUid) }

        fun readConsentAs(callerUid: String, roomCode: String, memberUid: String): Result<MemberConsentDoc?> {
            synchronized(lock) {
                val room = rooms[roomCode]
                    ?: return Result.failure(permissionDenied("Sala inexistente"))
                val allowed = room.hostUid == callerUid ||
                    (callerUid == memberUid && room.roomState != "ENDED" && callerUid in room.memberUids)
                if (!allowed) return Result.failure(permissionDenied("Acesso negado às preferências privadas"))
                return Result.success(consents[roomCode]?.get(memberUid))
            }
        }

        override suspend fun createRoom(session: LocalRoomSession): Result<OnlineRoomDoc> {
            val uid = actingUid
            val doc = OnlineRoomDoc(
                docId = session.roomCode,
                roomCode = session.roomCode,
                roomInstanceId = session.roomInstanceId,
                hostUid = uid,
                hostDeviceId = session.hostDeviceId,
                memberUids = listOf(uid),
                roomState = OnlineRoomSerializer.normalizeRoomStateForFirestore(session.roomState),
                devicesJson = OnlineRoomSerializer.serializeDevices(session.devices),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            synchronized(lock) {
                rooms[session.roomCode] = doc
                roomFlow(session.roomCode).value = doc
            }
            return Result.success(doc)
        }

        override suspend fun publishRoomState(session: LocalRoomSession): Result<Unit> {
            val uid = actingUid
            synchronized(lock) {
                val existing = rooms[session.roomCode]
                    ?: return Result.failure(permissionDenied("Sala não encontrada"))
                if (existing.hostUid != uid || existing.roomState == "ENDED") {
                    return Result.failure(permissionDenied("Publicação não autorizada"))
                }
                val updated = existing.copy(
                    roomState = OnlineRoomSerializer.normalizeRoomStateForFirestore(session.roomState),
                    selectedPack = session.snapshot.selectedPack,
                    intensityLevel = session.snapshot.intensityLevel,
                    currentRoundNumber = session.snapshot.currentRoundNumber,
                    currentCardText = session.currentCardText,
                    devicesJson = OnlineRoomSerializer.serializeDevices(session.devices),
                    updatedAt = Timestamp.now()
                )
                rooms[session.roomCode] = updated
                roomFlow(session.roomCode).value = updated
            }
            return Result.success(Unit)
        }

        fun publishRoomWithDevicesAs(
            uid: String,
            roomCode: String,
            devices: List<ConnectedDevice>,
            roundNumber: Int = 1,
            cardText: String = ""
        ) {
            synchronized(lock) {
                val existing = rooms[roomCode] ?: return
                check(existing.hostUid == uid && existing.roomState != "ENDED")
                val updated = existing.copy(
                    currentRoundNumber = roundNumber,
                    currentCardText = cardText,
                    devicesJson = OnlineRoomSerializer.serializeDevices(devices),
                    updatedAt = Timestamp.now()
                )
                rooms[roomCode] = updated
                roomFlow(roomCode).value = updated
            }
        }

        override suspend fun removeMemberUid(roomCode: String, targetUid: String): Result<Unit> {
            synchronized(lock) {
                val existing = rooms[roomCode] ?: return Result.success(Unit)
                val updated = existing.copy(memberUids = existing.memberUids.filterNot { it == targetUid })
                rooms[roomCode] = updated
                roomFlow(roomCode).value = updated
            }
            return Result.success(Unit)
        }

        override suspend fun closeRoom(roomCode: String): Result<Unit> {
            synchronized(lock) {
                val existing = rooms[roomCode] ?: return Result.success(Unit)
                val closed = existing.copy(
                    roomState = "ENDED",
                    countdownSeconds = 0,
                    memberUids = listOf(existing.hostUid)
                )
                rooms[roomCode] = closed
                roomFlow(roomCode).value = closed
            }
            return Result.success(Unit)
        }

        override suspend fun joinRoom(roomCode: String, guestDevice: ConnectedDevice): Result<OnlineRoomDoc> =
            joinRoomAs(actingUid, roomCode, guestDevice)

        suspend fun joinRoomAs(uid: String, roomCode: String, guestDevice: ConnectedDevice): Result<OnlineRoomDoc> {
            val updatedDoc: OnlineRoomDoc
            synchronized(lock) {
                val existing = rooms[roomCode] ?: return Result.failure(permissionDenied("Sala não encontrada"))
                if (existing.roomState == "ENDED") return Result.failure(permissionDenied("Sala encerrada"))
                updatedDoc = existing.copy(memberUids = (existing.memberUids + uid).distinct())
                rooms[roomCode] = updatedDoc
                roomFlow(roomCode).value = updatedDoc

                val actId = "act_${UUID.randomUUID().toString().take(8)}"
                val act = RoomActionDoc(
                    actionId = actId,
                    senderUid = uid,
                    hostUid = existing.hostUid,
                    senderDeviceId = guestDevice.id,
                    roomCode = roomCode,
                    roomInstanceId = existing.roomInstanceId,
                    actionType = "JOIN_ROOM",
                    payloadJson = """{"uid":"$uid","deviceId":"${guestDevice.id}","name":"${guestDevice.name}","avatar":"${guestDevice.avatarEmoji}","gender":"${guestDevice.gender}","physicalPreference":"${guestDevice.physicalPreference}","playerLevel":${guestDevice.playerLevel}}""",
                    createdAt = Timestamp.now()
                )
                val map = actions.getOrPut(roomCode) { linkedMapOf() }
                map[actId] = act
                actionFlow(roomCode).value = map.values.toList()
            }
            return Result.success(updatedDoc)
        }

        override suspend fun leaveRoomAsGuest(
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            senderDeviceId: String
        ): Result<Unit> = removeMemberUid(roomCode, actingUid)

        override suspend fun sendGuestAction(
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            senderDeviceId: String,
            actionType: String,
            payloadJson: String
        ): Result<Unit> {
            val uid = actingUid
            synchronized(lock) {
                val room = rooms[roomCode] ?: return Result.failure(permissionDenied("Sala inexistente"))
                if (room.roomState == "ENDED" || uid !in room.memberUids) {
                    return Result.failure(permissionDenied("Sem permissão para ação"))
                }
                val actId = "act_${UUID.randomUUID().toString().take(8)}"
                val map = actions.getOrPut(roomCode) { linkedMapOf() }
                map[actId] = RoomActionDoc(
                    actionId = actId,
                    senderUid = uid,
                    hostUid = hostUid,
                    senderDeviceId = senderDeviceId,
                    roomCode = roomCode,
                    roomInstanceId = roomInstanceId,
                    actionType = actionType,
                    payloadJson = payloadJson,
                    createdAt = Timestamp.now()
                )
                actionFlow(roomCode).value = map.values.toList()
            }
            return Result.success(Unit)
        }

        override suspend fun deleteAction(roomCode: String, actionId: String) {
            synchronized(lock) {
                val map = actions[roomCode] ?: return
                map.remove(actionId)
                actionFlow(roomCode).value = map.values.toList()
            }
        }

        override fun observeRoom(roomCode: String): Flow<OnlineRoomDoc?> = roomFlow(roomCode)

        override fun observeHostActions(roomCode: String, hostUid: String): Flow<List<RoomActionDoc>> =
            actionFlow(roomCode).map { list -> list.filter { it.hostUid == hostUid } }

        override suspend fun saveUserProfile(
            displayName: String,
            avatarEmoji: String,
            gender: String,
            physicalPreference: String
        ): Result<Unit> = Result.success(Unit)

        override suspend fun upsertOwnDigitalConsent(
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            deviceId: String,
            preferences: DigitalInteractionPreferences,
            revision: Long,
            isHostSelf: Boolean
        ): Result<MemberConsentDoc> = upsertOwnDigitalConsentAs(
            uid = actingUid,
            targetMemberUid = actingUid,
            roomCode = roomCode,
            hostUid = hostUid,
            roomInstanceId = roomInstanceId,
            deviceId = deviceId,
            preferences = preferences,
            revision = revision,
            isHostSelf = isHostSelf
        )

        fun upsertOwnDigitalConsentAs(
            uid: String,
            targetMemberUid: String = uid,
            roomCode: String,
            hostUid: String,
            roomInstanceId: String,
            deviceId: String,
            preferences: DigitalInteractionPreferences,
            revision: Long,
            isHostSelf: Boolean
        ): Result<MemberConsentDoc> {
            if (failNextConsentWrite) {
                failNextConsentWrite = false
                return Result.failure(IllegalStateException("Falha simulada de rede ao gravar consentimento"))
            }
            synchronized(lock) {
                val room = rooms[roomCode] ?: return Result.failure(permissionDenied("Sala inexistente"))
                if (room.roomState == "ENDED") return Result.failure(permissionDenied("Sala encerrada"))
                if (uid != targetMemberUid) return Result.failure(permissionDenied("Apenas o próprio participante pode alterar suas preferências"))
                if (uid !in room.memberUids) return Result.failure(permissionDenied("Não é membro ativo"))

                val map = consents.getOrPut(roomCode) { linkedMapOf() }
                val existing = map[targetMemberUid]
                val effectiveRev = if (existing != null && existing.roomInstanceId == roomInstanceId) {
                    maxOf(revision, existing.revision + 1L)
                } else {
                    revision.coerceAtLeast(1L)
                }
                val confirmedRev = if (isHostSelf && uid == room.hostUid) {
                    effectiveRev
                } else {
                    existing?.takeIf { it.roomInstanceId == roomInstanceId }?.confirmedRevision ?: 0L
                }
                val doc = MemberConsentDoc(
                    docId = targetMemberUid,
                    memberUid = targetMemberUid,
                    hostUid = room.hostUid,
                    deviceId = deviceId,
                    roomCode = roomCode,
                    roomInstanceId = roomInstanceId,
                    adultConfirmed18Plus = preferences.adultConfirmed18Plus,
                    allowText = preferences.allowText,
                    allowSendAudio = preferences.allowSendAudio,
                    allowReceiveAudio = preferences.allowReceiveAudio,
                    allowSendPhoto = preferences.allowSendPhoto,
                    allowReceivePhoto = preferences.allowReceivePhoto,
                    allowSendRecordedVideo = preferences.allowSendRecordedVideo,
                    allowReceiveRecordedVideo = preferences.allowReceiveRecordedVideo,
                    allowVideoCall = preferences.allowVideoCall,
                    revision = effectiveRev,
                    confirmedRevision = confirmedRev,
                    createdAt = existing?.createdAt ?: Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                map[targetMemberUid] = doc
                consentFlow(roomCode).value = map.values.toList()
                return Result.success(doc)
            }
        }

        override suspend fun confirmMemberDigitalConsent(
            roomCode: String,
            memberUid: String,
            confirmedRevision: Long
        ): Result<Unit> = confirmMemberDigitalConsentAs(actingUid, roomCode, memberUid, confirmedRevision)

        fun confirmMemberDigitalConsentAs(
            callerUid: String,
            roomCode: String,
            memberUid: String,
            confirmedRevision: Long
        ): Result<Unit> {
            synchronized(lock) {
                val room = rooms[roomCode] ?: return Result.failure(permissionDenied("Sala inexistente"))
                if (room.hostUid != callerUid || room.roomState == "ENDED") {
                    return Result.failure(permissionDenied("Somente o anfitrião confirma preferências"))
                }
                val map = consents[roomCode] ?: return Result.failure(permissionDenied("Consentimento inexistente"))
                val existing = map[memberUid] ?: return Result.failure(permissionDenied("Consentimento inexistente"))
                if (confirmedRevision < existing.confirmedRevision || confirmedRevision > existing.revision) {
                    return Result.failure(permissionDenied("Revisão de confirmação inválida"))
                }
                map[memberUid] = existing.copy(confirmedRevision = confirmedRevision, updatedAt = Timestamp.now())
                consentFlow(roomCode).value = map.values.toList()
                return Result.success(Unit)
            }
        }

        override fun observeOwnDigitalConsent(roomCode: String, memberUid: String): Flow<MemberConsentDoc?> =
            consentFlow(roomCode).map { list -> list.firstOrNull { it.memberUid == memberUid } }

        override fun observeRoomMemberConsents(roomCode: String, hostUid: String): Flow<List<MemberConsentDoc>> =
            consentFlow(roomCode).map { list -> list.filter { it.hostUid == hostUid } }

        private fun permissionDenied(message: String) =
            FirebaseFirestoreException(message, FirebaseFirestoreException.Code.PERMISSION_DENIED)
    }
}
