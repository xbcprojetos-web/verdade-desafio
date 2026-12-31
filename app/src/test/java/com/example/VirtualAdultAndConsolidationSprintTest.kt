package com.example

import com.example.domain.DigitalConsentEvaluator
import com.example.domain.DigitalInteractionPreferences
import com.example.domain.DigitalMediaRequirement
import com.example.domain.ExperienceBlueprint
import com.example.domain.ExperienceJourneyEngine
import com.example.domain.FatigueEngine
import com.example.domain.GameIdentityContract
import com.example.domain.HumanContext
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.MatchNavigationContract
import com.example.domain.MoodType
import com.example.domain.RelationshipImpact
import com.example.domain.RelationshipState
import com.example.domain.SessionContext
import com.example.domain.SessionMode
import com.example.domain.SessionPrivacy
import com.example.network.RoomSyncProtocol
import com.example.ui.gameengine.AdaptiveInteractionEngine
import com.example.ui.gameengine.BatchPackVirtualAdultOnline
import com.example.ui.gameengine.ConnectedDevice
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.ContentTaxonomyClassifier
import com.example.ui.gameengine.DeviceRole
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.InteractionLevel
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.MiniChallengeLibrary
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.UniversalContentLibrary
import com.example.ui.screens.ChaosEventSystem
import com.example.ui.screens.ChaosEventsEditorialCatalog
import com.example.ui.screens.DEFAULT_AUCTION_CARDS
import com.example.ui.screens.DynamicPromptEngine
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VirtualAdultAndConsolidationSprintTest {

    private val allEnabledAdultPrefs = DigitalInteractionPreferences(
        adultConfirmed18Plus = true,
        allowText = true,
        allowSendAudio = true,
        allowReceiveAudio = true,
        allowSendPhoto = true,
        allowReceivePhoto = true,
        allowSendRecordedVideo = true,
        allowReceiveRecordedVideo = true,
        allowVideoCall = true
    )

    private val adultVerbalOnlyPrefs = DigitalInteractionPreferences(
        adultConfirmed18Plus = true
    )

    private fun buildRemoteBlueprint(intensity: Int = 5): ExperienceBlueprint {
        val ctx = SessionContext(
            sessionMode = SessionMode.REMOTE,
            humanContext = HumanContext.REMOTE_COUPLE,
            participants = listOf("Lucas", "Mariana"),
            relationshipContext = "LongDistance",
            privacyLevel = SessionPrivacy.COUPLE_ONLY,
            estimatedDuration = 30,
            activeExperienceMode = "Casal",
            intensity = intensity
        )
        return ExperienceBlueprint(
            sessionId = "remote_va_session",
            relationshipState = RelationshipState.LongDistance,
            relationshipImpact = RelationshipImpact(),
            fatigueAnalysis = FatigueEngine.analyze(emptyList()),
            emotionalProgression = emptyList(),
            allowedCapabilities = emptyMap(),
            activeSessionContext = ctx,
            recommendedMood = MoodType.Sensual,
            recommendedDurationMinutes = 30,
            targetObjective = "Experiência adulta à distância",
            narratorStyle = "Intenso",
            atmosphereName = "Ousado 🔥",
            activeParticipants = ctx.participants,
            allowedPacks = emptyList(),
            scheduledPacing = emptyList(),
            endPrompt = "Até a próxima!"
        )
    }

    private fun setupSession(
        mode: GameplayMode = GameplayMode.CASAL,
        level: Int = 5,
        players: List<PlayerConfig>,
        remote: Boolean = false
    ): GameSession {
        ExperienceJourneyEngine.activeBlueprint = if (remote) buildRemoteBlueprint(level) else null
        val order = players.map { it.id }
        val session = GameSession(
            gameId = "verdade_ou_desafio",
            config = GameSessionConfig(
                players = players,
                playerOrder = order,
                whoStarts = order.firstOrNull() ?: "p1",
                gameplayMode = mode,
                baseIntensity = level,
                sessionProfile = if (level >= 4) "Ousado 🔥" else "Equilibrado"
            )
        )
        SessionConstitution.activeSession = session
        return session
    }

    private fun addAuthenticatedGuestToRoom(
        deviceId: String,
        name: String,
        avatar: String,
        gender: String,
        physicalPreference: String
    ) {
        val room = LocalRoomSyncEngine.currentRoom.value!!
        LocalRoomSyncEngine.getAuthRegistryForTesting().issueCredential(
            deviceId = deviceId,
            roomInstanceId = room.roomInstanceId,
            roomCode = room.roomCode,
            role = DeviceRole.GUEST
        )
        LocalRoomSyncEngine.handleGuestConnectedOnHost(
            guestDevice = ConnectedDevice(
                id = deviceId,
                name = name,
                role = DeviceRole.GUEST,
                avatarEmoji = avatar,
                gender = gender,
                physicalPreference = physicalPreference
            ),
            expectedRoomInstanceId = room.roomInstanceId
        )
    }

    private fun significantTokens(text: String): Set<String> {
        val stopwords = setOf(
            "para", "como", "voce", "voces", "mais", "mais", "isso", "esse", "essa", "pelo",
            "pela", "sobre", "entre", "agora", "quando", "qual", "quais", "faca", "faça",
            "player", "target", "com", "sem", "uma", "uns", "das", "dos", "que", "seu", "sua",
            "seus", "suas", "ele", "ela", "dele", "dela", "num", "numa", "esta", "este", "ainda",
            "muito", "onde", "pois", "porque", "seja", "ate", "até", "aqui", "hoje", "mesmo"
        )
        return ContentTaxonomyClassifier.normalizeTextForDedup(text)
            .split(" ")
            .filter { it.length >= 4 && it !in stopwords }
            .toSet()
    }

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val intersection = a.intersect(b).size.toFloat()
        val union = a.union(b).size.toFloat()
        return if (union == 0f) 0f else intersection / union
    }

    @Before
    fun setUp() {
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
        ExperiencePackManager.syncActivePacks(emptyList())
        AdaptiveInteractionEngine.clearMatrix()
        AdaptiveInteractionEngine.clearAdaptationHistory()
        ChaosEventSystem.resetHistory()
        DynamicPromptEngine.clearRemoteAdaptationHistory()
        ExperienceJourneyEngine.activeBlueprint = null
        SessionConstitution.activeSession = null
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
    }

    @After
    fun tearDown() {
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        ExperiencePackManager.syncActivePacks(emptyList())
        AdaptiveInteractionEngine.clearMatrix()
        AdaptiveInteractionEngine.clearAdaptationHistory()
        ChaosEventSystem.resetHistory()
        ExperienceJourneyEngine.activeBlueprint = null
        SessionConstitution.activeSession = null
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
    }

    // =========================================================================
    // TESTE 1: Verdade de alta intensidade (L4-L5) permanece estritamente verbal
    // =========================================================================
    @Test
    fun test01_highIntensityTruthRemainsVerbal() {
        val p1 = PlayerConfig(
            id = "p1", name = "Lucas", nickname = "Lucas", gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.ANY,
            digitalPreferences = adultVerbalOnlyPrefs
        )
        val p2 = PlayerConfig(
            id = "p2", name = "Mariana", nickname = "Mariana", gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.ANY,
            digitalPreferences = adultVerbalOnlyPrefs
        )

        for (lvl in listOf(4, 5)) {
            setupSession(GameplayMode.CASAL, level = lvl, players = listOf(p1, p2), remote = false)
            repeat(30) {
                val payload = DynamicPromptEngine.generateTruthPayload("Ousado 🔥", lvl, "Lucas", "Mariana", "p1", "p2")
                assertTrue(
                    "Carta sorteada em VERDADE deve ser categoria verbal/verdade, mas foi '${payload.category}'",
                    ContentDirectorAI.isTruthCategory(payload.category)
                )
                assertFalse("Verdade L$lvl não pode exigir contato físico: ${payload.cardText}", payload.item.requiresPhysicalContact)
                assertFalse(
                    "Verdade L$lvl não pode ser substituída por abraço/tapinhas: ${payload.cardText}",
                    payload.cardText.contains("abraço social", true) || payload.cardText.contains("tapinhas no ombro", true)
                )
            }
        }

        for (lvl in listOf(4, 5)) {
            setupSession(GameplayMode.CASAL, level = lvl, players = listOf(p1, p2), remote = true)
            repeat(30) {
                val payload = DynamicPromptEngine.generateTruthPayload("Ousado 🔥", lvl, "Lucas", "Mariana", "p1", "p2")
                assertTrue("Verdade remota L$lvl deve permanecer categoria de verdade: ${payload.category}", ContentDirectorAI.isTruthCategory(payload.category))
                assertFalse("Verdade remota L$lvl nunca exige contato físico: ${payload.cardText}", payload.item.requiresPhysicalContact)
            }
        }
    }

    // =========================================================================
    // TESTE 2: Contato MODERADO nunca converte Verdade (nem desafio verbal) em desafio físico
    // =========================================================================
    @Test
    fun test02_moderateContactNeverTurnsTruthIntoPhysicalDare() {
        val p1 = PlayerConfig(id = "p1", name = "Ana", nickname = "Ana", gender = "Feminino", physicalPreference = InteractionPreferenceContract.ANY)
        val p2 = PlayerConfig(id = "p2", name = "Bruno", nickname = "Bruno", gender = "Masculino", physicalPreference = InteractionPreferenceContract.ANY)
        AdaptiveInteractionEngine.setInteraction("p1", "p2", InteractionLevel.MODERADO)

        val physicalSubstitutionMarkers = listOf("abraço social", "tapinhas no ombro", "dê um abraço", "aperto de mão")

        for (lvl in listOf(3, 4, 5)) {
            setupSession(GameplayMode.CASAL, level = lvl, players = listOf(p1, p2), remote = false)
            repeat(25) {
                val payload = DynamicPromptEngine.generateTruthPayload("Ousado 🔥", lvl, "Ana", "Bruno", "p1", "p2")
                assertTrue("Deve continuar sendo Verdade", ContentDirectorAI.isTruthCategory(payload.category))
                val lower = payload.cardText.lowercase()
                assertTrue(
                    "MODERADO nunca pode transformar Verdade L$lvl em desafio físico: ${payload.cardText}",
                    physicalSubstitutionMarkers.none { lower.contains(it) }
                )
            }
        }

        val verbalDare = "Ana, faça um elogio sincero para Bruno sem rir por 20 segundos."
        val adapted = AdaptiveInteractionEngine.adaptChallengeText(
            originalText = verbalDare,
            activePlayerName = "Ana",
            targetPlayerName = "Bruno",
            activePlayerId = "p1",
            targetPlayerId = "p2",
            intensityLevel = 5,
            itemCategory = "Desafio",
            isRemote = false
        )
        assertEquals("Desafio puramente verbal não deve ser alterado sob MODERADO", verbalDare, adapted)
    }

    // =========================================================================
    // TESTE 3: Modo Caos respeita ausência de consentimento físico (par, coletivo e indefinido)
    // =========================================================================
    @Test
    fun test03_chaosModeRespectsAbsenceOfPhysicalConsentAndCollectiveConsent() {
        val noContactPair = listOf(
            PlayerConfig(id = "p1", name = "A", nickname = "A", gender = "Feminino", physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT),
            PlayerConfig(id = "p2", name = "B", nickname = "B", gender = "Masculino", physicalPreference = InteractionPreferenceContract.ANY)
        )
        val sessionNoContact = setupSession(GameplayMode.CASAL, level = 5, players = noContactPair, remote = false)
        repeat(60) {
            val ev = ChaosEventSystem.triggerEventForSession(sessionNoContact, "p1", "p2", "A", "B")
            assertFalse("Modo Caos não pode sortear evento físico quando há '⚪': ${ev.name}", ev.requiresPhysicalContact)
        }

        val unspecifiedPair = listOf(
            PlayerConfig(id = "p1", name = "A", nickname = "A", gender = "Feminino", physicalPreference = InteractionPreferenceContract.UNSPECIFIED),
            PlayerConfig(id = "p2", name = "B", nickname = "B", gender = "Masculino", physicalPreference = InteractionPreferenceContract.ANY)
        )
        val sessionUnspecified = setupSession(GameplayMode.CASAL, level = 5, players = unspecifiedPair, remote = false)
        val constraintsUnspec = ChaosEventSystem.resolveConstraintsForSession(sessionUnspecified, "p1", "p2")
        assertFalse("Preferência indefinida não autoriza contato físico", constraintsUnspec.allowPhysicalContact)
        repeat(40) {
            val ev = ChaosEventSystem.triggerEventForSession(sessionUnspecified, "p1", "p2")
            assertFalse("Evento físico bloqueado com preferência indefinida: ${ev.name}", ev.requiresPhysicalContact)
        }

        val mixedGroup = listOf(
            PlayerConfig(id = "p1", name = "A", nickname = "A", gender = "Feminino", physicalPreference = InteractionPreferenceContract.ANY),
            PlayerConfig(id = "p2", name = "B", nickname = "B", gender = "Masculino", physicalPreference = InteractionPreferenceContract.ANY),
            PlayerConfig(id = "p3", name = "C", nickname = "C", gender = "Feminino", physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
        )
        val sessionMixedGroup = setupSession(GameplayMode.FESTA, level = 5, players = mixedGroup, remote = false)
        val groupConstraints = ChaosEventSystem.resolveConstraintsForSession(sessionMixedGroup, "p1", "p2")
        assertTrue("Par (p1, p2) pode ter contato entre si", groupConstraints.allowPhysicalContact)
        assertFalse("Coletivo físico DEVE ser bloqueado quando 1 integrante não autoriza", groupConstraints.allowCollectivePhysicalContact)
        repeat(60) {
            val ev = ChaosEventSystem.triggerEventForSession(sessionMixedGroup, "p1", "p2")
            if (ev.multiPlayerCount > 2) {
                assertFalse("Evento coletivo físico bloqueado em grupo misto: ${ev.name}", ev.requiresPhysicalContact)
            }
        }
    }

    // =========================================================================
    // TESTE 4: Modo Caos respeita partidas Online / Remotas
    // =========================================================================
    @Test
    fun test04_chaosModeRespectsRemoteOnlineSession() {
        val couple = listOf(
            PlayerConfig(id = "p1", name = "Lucas", nickname = "Lucas", gender = "Masculino", physicalPreference = InteractionPreferenceContract.ANY),
            PlayerConfig(id = "p2", name = "Mariana", nickname = "Mariana", gender = "Feminino", physicalPreference = InteractionPreferenceContract.ANY)
        )
        val remoteSession = setupSession(GameplayMode.CASAL, level = 5, players = couple, remote = true)
        val constraints = ChaosEventSystem.resolveConstraintsForSession(remoteSession, "p1", "p2")
        assertTrue("Sessão remota deve ativar remoteOnly", constraints.remoteOnly)
        assertFalse("Sessão remota nunca autoriza contato físico", constraints.allowPhysicalContact)

        repeat(80) {
            val ev = ChaosEventSystem.triggerEventForSession(remoteSession, "p1", "p2")
            assertTrue("Evento Caos em modo remoto deve ser remoteCompatible: ${ev.name}", ev.remoteCompatible)
            assertFalse("Evento Caos em modo remoto nunca exige contato físico: ${ev.name}", ev.requiresPhysicalContact)
        }
    }

    // =========================================================================
    // TESTE 5: Seleção da categoria Adulto Virtual (L4-L5) em partida Online 18+
    // =========================================================================
    @Test
    fun test05_virtualAdultSelectionInOnlineL4L5WhenBoth18Plus() {
        val p1 = PlayerConfig(
            id = "p1", name = "Lucas", nickname = "Lucas", gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            digitalPreferences = allEnabledAdultPrefs
        )
        val p2 = PlayerConfig(
            id = "p2", name = "Mariana", nickname = "Mariana", gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            digitalPreferences = allEnabledAdultPrefs
        )
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = true)

        val truthItems = (1..40).map { DynamicPromptEngine.generateTruthPayload("Ousado 🔥", 5, "Lucas", "Mariana", "p1", "p2") }
        val dareItems = (1..40).map { DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "Lucas", "Mariana", "p1", "p2") }

        assertTrue(
            "Partida Online L5 18+ deve sortear Verdades Adultas Virtuais",
            truthItems.any { it.item.isVirtualAdult && it.item.category == "Verdade Adulta Virtual" }
        )
        assertTrue(
            "Partida Online L5 18+ deve sortear Desafios Adultos Virtuais",
            dareItems.any { it.item.isVirtualAdult && it.item.category == "Adulto Virtual" }
        )
        assertTrue("Nenhuma carta remota deve exigir contato físico", (truthItems + dareItems).none { it.item.requiresPhysicalContact })
        assertTrue("Todas as cartas devem ser compatíveis com remoto", (truthItems + dareItems).all { it.item.remoteCompatible })
    }

    // =========================================================================
    // TESTE 6: Bloqueio de fotos quando não autorizadas; desbloqueio bilateral direcional
    // =========================================================================
    @Test
    fun test06_photosBlockedWhenUnauthorizedAndUnlockedOnlyBilaterally() {
        val p1NoPhoto = PlayerConfig(
            id = "p1", name = "A", nickname = "A", gender = "Feminino",
            digitalPreferences = adultVerbalOnlyPrefs.copy(allowText = true)
        )
        val p2NoPhoto = PlayerConfig(
            id = "p2", name = "B", nickname = "B", gender = "Masculino",
            digitalPreferences = adultVerbalOnlyPrefs.copy(allowText = true)
        )
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1NoPhoto, p2NoPhoto), remote = true)
        repeat(80) {
            val payload = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            assertTrue("Foto não autorizada nunca pode aparecer: ${payload.item.id}", payload.item.mediaRequirement != DigitalMediaRequirement.PHOTO)
            assertFalse(
                "Texto renderizado não deve pedir foto quando bloqueada: ${payload.cardText}",
                payload.cardText.contains("fotografia", true) || payload.cardText.contains("envie pelo canal externo uma foto", true)
            )
        }

        val p1SendOnly = p1NoPhoto.copy(digitalPreferences = adultVerbalOnlyPrefs.copy(allowSendPhoto = true))
        val p2DenyReceive = p2NoPhoto.copy(digitalPreferences = adultVerbalOnlyPrefs.copy(allowReceivePhoto = false))
        assertFalse(
            DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = p1SendOnly.digitalPreferences,
                target = p2DenyReceive.digitalPreferences,
                mediaRequirement = DigitalMediaRequirement.PHOTO,
                isVirtualAdultCard = true
            )
        )

        val p2AllowReceive = p2NoPhoto.copy(digitalPreferences = adultVerbalOnlyPrefs.copy(allowReceivePhoto = true))
        assertTrue(
            DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = p1SendOnly.digitalPreferences,
                target = p2AllowReceive.digitalPreferences,
                mediaRequirement = DigitalMediaRequirement.PHOTO,
                isVirtualAdultCard = true
            )
        )
    }

    // =========================================================================
    // TESTE 7: Bloqueio de vídeos gravados e chamadas de vídeo quando não autorizados
    // =========================================================================
    @Test
    fun test07_recordedVideosAndVideoCallsBlockedWhenUnauthorized() {
        val p1 = PlayerConfig(
            id = "p1", name = "A", nickname = "A", gender = "Feminino",
            digitalPreferences = adultVerbalOnlyPrefs.copy(allowText = true, allowSendAudio = true, allowReceiveAudio = true)
        )
        val p2 = PlayerConfig(
            id = "p2", name = "B", nickname = "B", gender = "Masculino",
            digitalPreferences = adultVerbalOnlyPrefs.copy(allowText = true, allowSendAudio = true, allowReceiveAudio = true)
        )
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = true)

        repeat(80) {
            val payload = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            assertTrue(
                "Vídeo gravado e chamada de vídeo não autorizados devem ser bloqueados: ${payload.item.id}",
                payload.item.mediaRequirement !in setOf(DigitalMediaRequirement.VIDEO_RECORDED, DigitalMediaRequirement.VIDEO_CALL)
            )
        }

        assertFalse(
            DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = adultVerbalOnlyPrefs.copy(allowVideoCall = true),
                target = adultVerbalOnlyPrefs.copy(allowVideoCall = false),
                mediaRequirement = DigitalMediaRequirement.VIDEO_CALL,
                isVirtualAdultCard = true,
                requiresSymmetricMedia = true
            )
        )
        assertTrue(
            DigitalConsentEvaluator.evaluateBilateralDigitalConsent(
                actor = adultVerbalOnlyPrefs.copy(allowVideoCall = true),
                target = adultVerbalOnlyPrefs.copy(allowVideoCall = true),
                mediaRequirement = DigitalMediaRequirement.VIDEO_CALL,
                isVirtualAdultCard = true,
                requiresSymmetricMedia = true
            )
        )
    }

    // =========================================================================
    // TESTE 8: Bloqueio de áudio quando não autorizado (catálogo e tradução remota)
    // =========================================================================
    @Test
    fun test08_audioBlockedWhenUnauthorizedInCatalogAndRemoteTranslation() {
        val p1 = PlayerConfig(id = "p1", name = "A", nickname = "A", gender = "Feminino", digitalPreferences = adultVerbalOnlyPrefs)
        val p2 = PlayerConfig(id = "p2", name = "B", nickname = "B", gender = "Masculino", digitalPreferences = adultVerbalOnlyPrefs)
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = true)

        repeat(60) {
            val dare = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            val truth = DynamicPromptEngine.generateTruthPayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            assertTrue("Áudio não autorizado em Desafio: ${dare.item.id}", dare.item.mediaRequirement != DigitalMediaRequirement.AUDIO)
            assertTrue("Áudio não autorizado em Verdade: ${truth.item.id}", truth.item.mediaRequirement != DigitalMediaRequirement.AUDIO)
        }

        repeat(20) {
            val translated = DynamicPromptEngine.translateChallengeToRemote(
                originalText = "Dê um beijo demorado no pescoço do seu par por 10 segundos.",
                allowAudio = false,
                allowTextExternal = false
            )
            val lower = translated.lowercase()
            assertFalse("Tradução remota sem áudio não pode sugerir áudio: $translated", lower.contains("áudio") || lower.contains("nota de voz"))
            assertFalse("Tradução remota sem foto/vídeo não pode sugerir foto/vídeo: $translated", lower.contains("foto") || lower.contains("vídeo"))
        }
    }

    // =========================================================================
    // TESTE 9: Insuficiência de autorização unilateral
    // =========================================================================
    @Test
    fun test09_unilateralAuthorizationIsStrictlyInsufficient() {
        val p1All = PlayerConfig(id = "p1", name = "A", nickname = "A", gender = "Feminino", digitalPreferences = allEnabledAdultPrefs)
        val p2Default = PlayerConfig(id = "p2", name = "B", nickname = "B", gender = "Masculino", digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED)
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1All, p2Default), remote = true)

        assertFalse(DigitalConsentEvaluator.isVirtualAdultUnlockedForPair(p1All.digitalPreferences, p2Default.digitalPreferences))
        repeat(60) {
            val truth = DynamicPromptEngine.generateTruthPayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            val dare = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            assertFalse("Autorização unilateral NÃO pode liberar Verdade Adulta Virtual", truth.item.isVirtualAdult)
            assertFalse("Autorização unilateral NÃO pode liberar Desafio Adulto Virtual", dare.item.isVirtualAdult)
            assertFalse("Autorização unilateral NÃO pode liberar mídia externa", dare.item.mediaRequirement.involvesExternalMedia)
        }
    }

    // =========================================================================
    // TESTE 10: Revogação durante a partida com efeito imediato + bloqueio de edição de terceiros
    // =========================================================================
    @Test
    fun test10_midMatchRevocationInvalidatesActiveCardAndBlocksHostTampering() {
        LocalRoomSyncEngine.createRoom(
            hostName = "Anfitriao",
            isTvMode = false,
            hostGender = "Masculino",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            hostAvatar = "😎"
        )
        val hostId = LocalRoomSyncEngine.getMyDeviceId()
        addAuthenticatedGuestToRoom(
            deviceId = "guest_01",
            name = "Convidada",
            avatar = "🔥",
            gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT
        )

        assertTrue(LocalRoomSyncEngine.applyAuthorizedProfileUpdate(hostId, hostId, digitalPreferences = allEnabledAdultPrefs))
        assertTrue(LocalRoomSyncEngine.applyAuthorizedProfileUpdate("guest_01", "guest_01", digitalPreferences = allEnabledAdultPrefs))

        assertFalse(
            "Anfitrião nunca pode alterar consentimento digital de convidado",
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
                actorDeviceId = hostId,
                targetDeviceId = "guest_01",
                digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED
            )
        )

        val players = LocalRoomSyncEngine.currentRoom.value!!.devices.map { dev ->
            PlayerConfig(
                id = dev.id,
                name = dev.name,
                nickname = dev.name,
                gender = dev.gender,
                physicalPreference = dev.physicalPreference,
                digitalPreferences = dev.digitalPreferences
            )
        }
        setupSession(GameplayMode.CASAL, level = 5, players = players, remote = true)

        val photoItem = ContentDirectorAI.getLibrarySnapshot().first { it.mediaRequirement == DigitalMediaRequirement.PHOTO }
        assertTrue(
            "Carta de foto deve ser compatível antes da revogação",
            ContentDirectorAI.isCardCompatibleWithCurrentPreferences(photoItem, hostId, "guest_01", "Anfitriao", "Convidada")
        )

        assertTrue(
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
                actorDeviceId = "guest_01",
                targetDeviceId = "guest_01",
                digitalPreferences = allEnabledAdultPrefs.copy(allowReceivePhoto = false)
            )
        )

        assertFalse(
            "Carta de foto em tela DEVE ser invalidada imediatamente após revogação",
            ContentDirectorAI.isCardCompatibleWithCurrentPreferences(photoItem, hostId, "guest_01", "Anfitriao", "Convidada")
        )

        repeat(40) {
            val next = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "Anfitriao", "Convidada", hostId, "guest_01")
            assertTrue("Após revogação, nenhuma carta PHOTO pode ser sorteada", next.item.mediaRequirement != DigitalMediaRequirement.PHOTO)
        }

        assertTrue(
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
                actorDeviceId = "guest_01",
                targetDeviceId = "guest_01",
                digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED
            )
        )
        repeat(25) {
            val next = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "Anfitriao", "Convidada", hostId, "guest_01")
            assertFalse("Após revogação 18+, nenhuma carta Adulto Virtual pode ser sorteada", next.item.isVirtualAdult)
        }
    }

    // =========================================================================
    // TESTE 11: Continuidade da partida com todas as mídias externas desativadas
    // =========================================================================
    @Test
    fun test11_matchContinuityWhenAllExternalMediaDisabled() {
        val p1 = PlayerConfig(
            id = "p1", name = "Lucas", nickname = "Lucas", gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            digitalPreferences = adultVerbalOnlyPrefs
        )
        val p2 = PlayerConfig(
            id = "p2", name = "Mariana", nickname = "Mariana", gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            digitalPreferences = adultVerbalOnlyPrefs
        )
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = true)

        val truths = (1..35).map { DynamicPromptEngine.generateTruthPayload("Ousado 🔥", 5, "Lucas", "Mariana", "p1", "p2") }
        val dares = (1..35).map { DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "Lucas", "Mariana", "p1", "p2") }

        assertTrue("Verdades devem ter ampla variedade verbal (>= 25 únicas)", truths.map { it.item.id }.toSet().size >= 25)
        assertTrue("Desafios devem ter ampla variedade verbal (>= 25 únicos)", dares.map { it.item.id }.toSet().size >= 25)
        assertTrue("Nenhuma carta pode exigir mídia externa", (truths + dares).none { it.item.mediaRequirement.involvesExternalMedia })
        assertTrue("Deve entregar cartas Adulto Virtual puramente verbais", dares.any { it.item.isVirtualAdult })
    }

    // =========================================================================
    // TESTE 12: Ausência de armazenamento/transmissão de mídia e de novas permissões
    // =========================================================================
    @Test
    fun test12_zeroMediaStorageTransmissionOrNewPermissions() {
        val json = allEnabledAdultPrefs.toJson()
        val keys = json.keys().asSequence().toList()
        assertEquals(9, keys.size)
        keys.forEach { key ->
            val value = json.get(key)
            assertTrue("Campo '$key' deve ser estritamente Boolean, mas foi ${value::class.java}", value is Boolean)
        }

        val endedContract = MatchNavigationContract(
            gameId = "verdade_ou_desafio",
            modeId = "hot",
            packId = "hot_padrao",
            authorizedIntensity = 5,
            participants = listOf("A", "B"),
            participantProfiles = listOf(
                LobbyParticipantProfile(participantId = "p1", displayName = "A", digitalPreferences = allEnabledAdultPrefs),
                LobbyParticipantProfile(participantId = "p2", displayName = "B", digitalPreferences = allEnabledAdultPrefs)
            )
        )
        val replayContract = GameIdentityContract.prepareReplayContract(endedContract)
        assertTrue(
            "Nova partida nunca pode herdar consentimento digital de partida encerrada",
            replayContract.participantProfiles.all { it.digitalPreferences == DigitalInteractionPreferences.DEFAULT_DISABLED }
        )

        val manifestFile = File("src/main/AndroidManifest.xml").takeIf { it.exists() }
            ?: File("app/src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml deve existir", manifestFile.exists())
        val manifestText = manifestFile.readText()
        // CAMERA já era pré-existente para leitura de QR Code de sala; nenhuma permissão de áudio, mídia ou armazenamento pode existir.
        val forbiddenNewPermissions = listOf(
            "android.permission.RECORD_AUDIO",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.READ_MEDIA_AUDIO"
        )
        forbiddenNewPermissions.forEach { perm ->
            assertFalse("Permissão proibida encontrada no Manifesto: $perm", manifestText.contains(perm))
        }
        val declaredPermissions = Regex("""<uses-permission\s+android:name="([^"]+)"""")
            .findAll(manifestText)
            .map { it.groupValues[1] }
            .toSet()
        val baselineAllowedPermissions = setOf(
            "android.permission.VIBRATE",
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.CHANGE_WIFI_MULTICAST_STATE",
            "android.permission.MODIFY_AUDIO_SETTINGS",
            "android.permission.CAMERA",
            "com.android.vending.BILLING"
        )
        assertTrue(
            "Nenhuma nova permissão pode ser adicionada ao Manifesto: ${declaredPermissions - baselineAllowedPermissions}",
            (declaredPermissions - baselineAllowedPermissions).isEmpty()
        )
        val forbiddenLinks = listOf("http://", "https://", "whatsapp://", "t.me", "instagram.com", "telegram")
        BatchPackVirtualAdultOnline.items.forEach { item ->
            val lower = item.textTemplate.lowercase()
            forbiddenLinks.forEach { link ->
                assertFalse("Carta ${item.id} não pode conter link/app externo '$link'", lower.contains(link))
            }
            if (item.mediaRequirement.involvesExternalMedia) {
                assertTrue("Carta ${item.id} com mídia deve exigir externalChannelOnly = true", item.externalChannelOnly)
            }
        }
    }

    // =========================================================================
    // TESTE 13: Anti-repetição semântica em Adulto Virtual L4-L5
    // =========================================================================
    @Test
    fun test13_semanticAntiRepetitionAcrossVirtualAdultDraws() {
        val p1 = PlayerConfig(id = "p1", name = "Lucas", nickname = "Lucas", gender = "Masculino", digitalPreferences = allEnabledAdultPrefs)
        val p2 = PlayerConfig(id = "p2", name = "Mariana", nickname = "Mariana", gender = "Feminino", digitalPreferences = allEnabledAdultPrefs)
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = true)

        val draws = (1..30).map {
            DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "Lucas", "Mariana", "p1", "p2").item
        }
        for (i in 1 until draws.size) {
            val prev = draws[i - 1].semanticGroup
            val curr = draws[i].semanticGroup
            if (prev != "general" && curr != "general") {
                assertFalse("Repetição semântica consecutiva no turno $i: $prev", prev == curr)
            }
        }
        assertEquals("30 sorteios consecutivos não devem repetir carta", 30, draws.map { it.id }.toSet().size)
    }

    // =========================================================================
    // TESTE 14: Fallback seguro nunca relaxa 18+, mídia externa ou consentimento físico
    // =========================================================================
    @Test
    fun test14_safeFallbackNeverRelaxesAgeMediaOrConsentRules() {
        val restrictedOnlyItems = listOf(
            ContentDirectorAI.SmartContentItem(
                id = "RESTRICTED_PHOTO",
                textTemplate = "[PLAYER], envie uma foto pelo canal externo para [TARGET].",
                category = "Adulto Virtual",
                minIntensity = 3.5f,
                maxIntensity = 4.5f,
                requiresPhysicalContact = false,
                remoteCompatible = true,
                adultOnly = true,
                isVirtualAdult = true,
                mediaRequirement = DigitalMediaRequirement.PHOTO,
                externalChannelOnly = true
            ),
            ContentDirectorAI.SmartContentItem(
                id = "RESTRICTED_PHYSICAL",
                textTemplate = "[PLAYER], dê um beijo apaixonado em [TARGET].",
                category = "Ação Adulta",
                minIntensity = 4.5f,
                maxIntensity = 5.5f,
                requiresPhysicalContact = true,
                remoteCompatible = false
            )
        )
        ContentDirectorAI.setLibraryForTesting(restrictedOnlyItems)

        val p1 = PlayerConfig(
            id = "p1", name = "A", nickname = "A", gender = "Feminino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED
        )
        val p2 = PlayerConfig(
            id = "p2", name = "B", nickname = "B", gender = "Masculino",
            physicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            digitalPreferences = DigitalInteractionPreferences.DEFAULT_DISABLED
        )
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = true)

        val payload = ContentDirectorAI.selectCardPayload("DESAFIO", "A", "B", currentLevel = 5, activePlayerId = "p1", targetPlayerId = "p2")
        assertTrue("Fallback deve ser safe_verbal_fallback", payload.item.id.startsWith("safe_verbal_fallback"))
        assertFalse("Fallback nunca pode ser adulto restrito", payload.item.adultOnly || payload.item.isVirtualAdult)
        assertFalse("Fallback nunca pode exigir mídia externa", payload.item.mediaRequirement.involvesExternalMedia)
        assertFalse("Fallback nunca pode exigir contato físico", payload.item.requiresPhysicalContact)
    }

    // =========================================================================
    // TESTE 15: Preservação das partidas presenciais e integridade da biblioteca
    // =========================================================================
    @Test
    fun test15_inPersonLocalMatchesPreservedAndCatalogIntegrity() {
        val allItems = UniversalContentLibrary.getAllItems()
        assertTrue("Biblioteca central deve ter >= 1075 cartas (965 + 114 Adulto Virtual)", allItems.size >= 1075)
        assertEquals("Zero colisões de ID na biblioteca", 0, UniversalContentLibrary.duplicateIdCollisionsCount)
        assertEquals("Zero duplicidades textuais exatas na biblioteca", 0, UniversalContentLibrary.duplicateExactTextCount)

        val vaItems = allItems.filter { it.isVirtualAdult }
        assertTrue("Catálogo Adulto Virtual deve ter >= 110 cartas", vaItems.size >= 110)
        assertTrue("Todas as cartas Adulto Virtual devem ser L4 ou L5", vaItems.all { it.nivelIntensidade in 4..5 })
        assertTrue("Todas as cartas Adulto Virtual devem ser 18+", vaItems.all { it.adultOnly && it.idadeMinima >= 18 })
        assertTrue("Todas as cartas Adulto Virtual devem ser remotas sem contato físico", vaItems.all { it.remoteCompatible && !it.requiresPhysicalContact })

        val allTokenSets = allItems.map { it.id to significantTokens(it.textTemplate) }
        val vaIds = vaItems.map { it.id }.toSet()
        val nearDups = mutableListOf<String>()
        for (i in allTokenSets.indices) {
            if (allTokenSets[i].first !in vaIds) continue
            for (j in allTokenSets.indices) {
                if (i == j) continue
                val sim = jaccardSimilarity(allTokenSets[i].second, allTokenSets[j].second)
                if (sim >= 0.55f) {
                    nearDups.add("${allTokenSets[i].first} <-> ${allTokenSets[j].first} ($sim)")
                }
            }
        }
        assertEquals("Nenhuma carta Adulto Virtual pode ter similaridade Jaccard >= 0.55: $nearDups", 0, nearDups.size)

        val p1 = PlayerConfig(id = "p1", name = "A", nickname = "A", gender = "Feminino", physicalPreference = InteractionPreferenceContract.ANY, digitalPreferences = allEnabledAdultPrefs)
        val p2 = PlayerConfig(id = "p2", name = "B", nickname = "B", gender = "Masculino", physicalPreference = InteractionPreferenceContract.ANY, digitalPreferences = allEnabledAdultPrefs)
        setupSession(GameplayMode.CASAL, level = 5, players = listOf(p1, p2), remote = false)
        repeat(40) {
            val draw = DynamicPromptEngine.generateDarePayload("Ousado 🔥", 5, "A", "B", "p1", "p2")
            assertFalse("Partida presencial não sorteia categoria exclusiva Online Adulto Virtual", draw.item.isVirtualAdult)
        }
    }

    // =========================================================================
    // TESTE 16: Sincronização Online e LAN preserva digitalPreferences com privacidade
    // =========================================================================
    @Test
    fun test16_onlineAndLanSyncPreservesSelfOnlyDigitalPreferences() {
        LocalRoomSyncEngine.createRoom(
            hostName = "Host",
            isTvMode = false,
            hostGender = "Masculino",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            hostAvatar = "😎"
        )
        addAuthenticatedGuestToRoom("guest_a", "ConvidadaA", "🔥", "Feminino", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)
        addAuthenticatedGuestToRoom("guest_b", "ConvidadoB", "⚡", "Masculino", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)

        assertTrue(LocalRoomSyncEngine.applyAuthorizedProfileUpdate("guest_a", "guest_a", digitalPreferences = allEnabledAdultPrefs))

        val room = LocalRoomSyncEngine.currentRoom.value!!
        val roundtrip = RoomSyncProtocol.deserializeSession(RoomSyncProtocol.serializeSession(room))
        assertNotNull(roundtrip)
        assertEquals(allEnabledAdultPrefs, roundtrip!!.devices.find { it.id == "guest_a" }?.digitalPreferences)
        assertEquals(DigitalInteractionPreferences.DEFAULT_DISABLED, roundtrip.devices.find { it.id == "guest_b" }?.digitalPreferences)

        val scopedForB = JSONObject(RoomSyncProtocol.serializeSessionForViewer(room, viewerDeviceId = "guest_b", viewerRole = DeviceRole.GUEST))
        val devicesArr = scopedForB.getJSONArray("devices")
        for (i in 0 until devicesArr.length()) {
            val d = devicesArr.getJSONObject(i)
            if (d.getString("id") == "guest_a") {
                assertFalse("Convidado B não pode receber preferências digitais de Convidada A", d.has("digitalPreferences"))
            }
            if (d.getString("id") == "guest_b") {
                assertTrue("Convidado B recebe suas próprias preferências digitais", d.has("digitalPreferences"))
            }
        }

        val publicRelay = RoomSyncProtocol.serializePublicRelaySession(room)
        assertFalse("Projeção pública de relay nunca pode expor digitalPreferences", publicRelay.contains("digitalPreferences"))
    }

    // =========================================================================
    // TESTE 17: Compatibilidade com encerramento de sala online
    // =========================================================================
    @Test
    fun test17_closedOnlineRoomRejectsDigitalConsentUpdates() {
        LocalRoomSyncEngine.createRoom(
            hostName = "Host",
            isTvMode = false,
            hostGender = "Masculino",
            hostPhysicalPreference = InteractionPreferenceContract.NO_PHYSICAL_CONTACT,
            hostAvatar = "😎"
        )
        val hostId = LocalRoomSyncEngine.getMyDeviceId()
        addAuthenticatedGuestToRoom("guest_1", "Convidada", "🔥", "Feminino", InteractionPreferenceContract.NO_PHYSICAL_CONTACT)

        LocalRoomSyncEngine.leaveRoom()

        assertFalse(
            "Sala encerrada deve rejeitar updateOwnProfile com digitalPreferences",
            LocalRoomSyncEngine.updateOwnProfile(digitalPreferences = allEnabledAdultPrefs)
        )
        assertFalse(
            "Sala encerrada deve rejeitar applyAuthorizedProfileUpdate",
            LocalRoomSyncEngine.applyAuthorizedProfileUpdate(hostId, hostId, digitalPreferences = allEnabledAdultPrefs)
        )
    }

    // =========================================================================
    // TESTE 18: Ausência de regressão nos jogos independentes + estrutura curada + telemetria
    // =========================================================================
    @Test
    fun test18_zeroRegressionsInIndependentGamesAndHumanCuratedExtensibility() {
        assertTrue("Leilão de Desejos preservado (>= 95)", DEFAULT_AUCTION_CARDS.size >= 95)
        assertTrue("Mini-Desafios preservados (>= 78)", MiniChallengeLibrary.challenges.size >= 78)
        assertTrue("Eventos de Caos preservados (>= 60)", ChaosEventsEditorialCatalog.groupEvents.size + ChaosEventsEditorialCatalog.coupleEvents.size >= 60)

        val (nhieId, nhieText) = ContentDirectorAI.selectNeverHaveIEverCard(maxIntensity = 5, isCouple = true)
        assertTrue("Eu Nunca funcional", nhieId.isNotBlank() && nhieText.isNotBlank())

        val customItem = UniversalContentLibrary.createVirtualAdultTruth(
            id = "HUMAN_CURATED_TEST_001",
            text = "[PLAYER], descreva uma conversa reservada de autoria humana que você gostaria de iniciar com [TARGET].",
            level = 5,
            subfamily = "Curadoria Humana",
            tags = listOf("AdultoVirtual", "CuradoriaHumana", "Remoto"),
            mediaRequirement = DigitalMediaRequirement.NONE
        )
        try {
            val added = UniversalContentLibrary.registerHumanCuratedVirtualAdultItems(listOf(customItem))
            assertEquals(1, added)
            assertTrue(UniversalContentLibrary.getHumanCuratedVirtualAdultIds().contains("HUMAN_CURATED_TEST_001"))
        } finally {
            UniversalContentLibrary.unregisterHumanCuratedItemForTesting("HUMAN_CURATED_TEST_001")
        }

        val metrics = UniversalContentLibrary.getDatabaseMetrics()
        val vaTruths = BatchPackVirtualAdultOnline.items.count { it.categoria == "Verdade Adulta Virtual" }
        val vaDares = BatchPackVirtualAdultOnline.items.count { it.categoria == "Adulto Virtual" }
        println(
            "=== SPRINT CONSOLIDAÇÃO TELEMETRIA === " +
                "TOTAL_CENTRAL=${metrics["TOTAL_CARDS"]} | " +
                "VA_TRUTHS=$vaTruths | VA_DARES=$vaDares | " +
                "AUCTION=${DEFAULT_AUCTION_CARDS.size} | " +
                "MINI=${MiniChallengeLibrary.challenges.size} | " +
                "CHAOS=${ChaosEventsEditorialCatalog.groupEvents.size + ChaosEventsEditorialCatalog.coupleEvents.size}"
        )
    }
}
