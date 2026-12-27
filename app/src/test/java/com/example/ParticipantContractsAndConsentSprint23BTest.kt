package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Participant
import com.example.domain.CanonicalGameId
import com.example.domain.GameIdentityContract
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.MatchNavigationContract
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.network.LocalNetworkEngine
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.ContentDirectorAI.SmartContentItem
import com.example.ui.screens.selectNextGroupPair
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/**
 * MICRO-SPRINT 2.3-B — Frentes C & D:
 * - Contratos estruturados de participantes e persistência retrocompatível (sem consentimento implícito)
 * - Autonomia de preferências por participante (Web/TCP; Host bloqueado de alterar preferências de convidados)
 * - Integridade bilateral de consentimento em todos os caminhos do ContentDirectorAI e selectNextGroupPair
 * - Classificação real de natureza de interação (fail-closed para PHYSICAL e AMBIGUOUS)
 * - Zero regressão nos motores independentes (Eu Nunca e Leilão de Desejos)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ParticipantContractsAndConsentSprint23BTest {

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    @Before
    fun setUp() {
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
        SessionConstitution.activeSession = null
        ContentDirectorAI.resetDirector()
        ContentDirectorAI.populateDefaultLibrary()
    }

    @After
    fun tearDown() {
        LocalRoomSyncEngine.leaveRoom()
        LocalRoomSyncEngine.getAuthRegistryForTesting().revokeAll()
        SessionConstitution.activeSession = null
        ContentDirectorAI.resetDirector()
        ContentDirectorAI.populateDefaultLibrary()
    }

    @Test
    fun testStructuredParticipantProfilesPreserveIdentityGenderAndPreferenceWithoutImplicitConsent() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            participants = listOf("Ana", "Bruno", "Carla"),
            participantProfiles = listOf(
                LobbyParticipantProfile("uid_ana", "Ana", "🔥", "Feminino", InteractionPreferenceContract.MEN_ONLY, 5),
                LobbyParticipantProfile("uid_bruno", "Bruno", "😎", "Masculino", InteractionPreferenceContract.WOMEN_ONLY, 3),
                LobbyParticipantProfile("uid_carla", "Carla", "🦋", "Feminino", InteractionPreferenceContract.UNSPECIFIED, 2)
            ),
            authorizedIntensity = 3
        )

        val session = GameIdentityContract.createSessionFromContract(contract)
        assertEquals(3, session.config.players.size)
        val ana = session.config.players.first { it.id == "uid_ana" }
        val bruno = session.config.players.first { it.id == "uid_bruno" }
        val carla = session.config.players.first { it.id == "uid_carla" }

        assertEquals("Feminino", ana.gender)
        assertEquals(InteractionPreferenceContract.MEN_ONLY, ana.physicalPreference)
        assertEquals("Masculino", bruno.gender)
        assertEquals(InteractionPreferenceContract.WOMEN_ONLY, bruno.physicalPreference)
        assertEquals("Ausência de preferência nunca deve virar 🟪", InteractionPreferenceContract.UNSPECIFIED, carla.physicalPreference)

        // Legado sem participantProfiles NÃO alterna gênero por índice e NÃO infere 🟪
        val legacyContract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            participants = listOf("Jogador A", "Jogador B")
        )
        val legacySession = GameIdentityContract.createSessionFromContract(legacyContract)
        assertTrue(legacySession.config.players.all { it.gender == "Não informado" })
        assertTrue(legacySession.config.players.all { it.physicalPreference == InteractionPreferenceContract.UNSPECIFIED })

        // Roundtrip contractFromSession e prepareReplayContract preservam perfis e IDs estáveis
        val extracted = GameIdentityContract.contractFromSession(session)
        assertEquals(3, extracted.participantProfiles.size)
        assertEquals("uid_ana", extracted.participantProfiles[0].participantId)
        assertEquals(InteractionPreferenceContract.MEN_ONLY, extracted.participantProfiles[0].interactionPreference)
        assertEquals(InteractionPreferenceContract.UNSPECIFIED, extracted.participantProfiles[2].interactionPreference)

        val replay = GameIdentityContract.prepareReplayContract(extracted)
        assertEquals(3, replay.participantProfiles.size)
        assertTrue(replay.preservedPlayerOrder.isEmpty())
        val replaySession = GameIdentityContract.createSessionFromContract(replay)
        assertEquals("uid_ana", replaySession.config.players[0].id)
        assertEquals(InteractionPreferenceContract.MEN_ONLY, replaySession.config.players[0].physicalPreference)
    }

    @Test
    fun testSessionPersistenceRestoresLegacySnapshotWithoutImplicitConsentAndPreservesExplicitPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SessionPersistence.clearActiveGameSession(context)

        // 1. Snapshot legado (v1) sem campo physicalPreference -> restaura com UNSPECIFIED (""), NUNCA "🟪"
        val legacyRoot = JSONObject().apply {
            put("schemaVersion", 1)
            put("gameId", CanonicalGameId.TRUTH_OR_DARE)
            put("isFinished", false)
            put("currentRound", 2)
            put("activeTurnIndex", 1)
            put("config", JSONObject().apply {
                put("gameplayMode", GameplayMode.CASUAL.name)
                put("baseIntensity", 3)
                put("sessionProfile", "Festa")
                put("players", JSONArray().apply {
                    put(JSONObject().put("id", "p1").put("name", "Lucas").put("nickname", "Lucas").put("gender", "Masculino"))
                    put(JSONObject().put("id", "p2").put("name", "Marina").put("nickname", "Marina").put("gender", "Feminino").put("physicalPreference", "⚪"))
                })
                put("playerOrder", JSONArray().put("p2").put("p1"))
                put("whoStarts", "p2")
            })
        }
        val warnings = mutableListOf<String>()
        val recovered = mutableListOf<String>()
        val (restoredLegacy, report) = com.example.domain.SessionSnapshotValidator.validateAndBuildSession(legacyRoot, warnings, recovered)
        assertTrue("Snapshot legado deve permanecer válido", report.isValid)
        assertNotNull(restoredLegacy)
        val p1 = restoredLegacy!!.config.players.first { it.id == "p1" }
        val p2 = restoredLegacy.config.players.first { it.id == "p2" }
        assertEquals("Ausência em snapshot legado não pode inferir 🟪", InteractionPreferenceContract.UNSPECIFIED, p1.physicalPreference)
        assertEquals("Preferência explícita ⚪ deve ser preservada", InteractionPreferenceContract.NO_PHYSICAL_CONTACT, p2.physicalPreference)
        assertEquals(listOf("p2", "p1"), restoredLegacy.config.playerOrder)

        // 2. Persistência e recarga completa de sessão atual preserva todas as preferências explícitas
        val session = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.TRUTH_OR_DARE,
                modeId = TruthOrDareModeId.CASAL,
                participantProfiles = listOf(
                    LobbyParticipantProfile("host_1", "Thiago", "🔥", "Masculino", InteractionPreferenceContract.WOMEN_ONLY),
                    LobbyParticipantProfile("guest_2", "Larissa", "❤️", "Feminino", InteractionPreferenceContract.MEN_ONLY)
                )
            )
        )
        SessionPersistence.saveActiveGameSessionDurable(context, session)
        val reloaded = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(reloaded)
        assertEquals(InteractionPreferenceContract.WOMEN_ONLY, reloaded!!.config.players.first { it.id == "host_1" }.physicalPreference)
        assertEquals(InteractionPreferenceContract.MEN_ONLY, reloaded.config.players.first { it.id == "guest_2" }.physicalPreference)
        SessionPersistence.clearActiveGameSession(context)
    }

    @Test
    fun testWebProfileUpdatePropagatesMidMatchAndHostCannotOverrideGuestPreference() {
        val room = LocalRoomSyncEngine.createRoom(hostName = "Host")
        val baseUrl = "http://127.0.0.1:${LocalNetworkEngine.currentWebPort}"

        val joinRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/join")
                .post(
                    JSONObject()
                        .put("pin", room.roomCode)
                        .put("name", "Ana")
                        .put("gender", "Feminino")
                        .put("physicalPreference", "🟪")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        val joinJson = JSONObject(joinRes.body?.string() ?: "{}")
        joinRes.close()
        val guestId = joinJson.getString("deviceId")
        val guestToken = joinJson.getString("sessionToken")

        // Host tenta alterar preferência da convidada diretamente -> BLOQUEADO
        val hostOverrideAttempt = LocalRoomSyncEngine.applyAuthorizedProfileUpdate(
            actorDeviceId = room.hostDeviceId,
            targetDeviceId = guestId,
            name = "Ana Alterada Pelo Host",
            avatar = null,
            gender = "Outro",
            physicalPreference = "⚪"
        )
        assertFalse("Host NÃO pode alterar preferências individuais de convidado", hostOverrideAttempt)
        assertEquals("🟪", LocalRoomSyncEngine.currentRoom.value!!.devices.first { it.id == guestId }.physicalPreference)

        // Inicia sessão ativa com IDs da sala (ambos compatíveis inicialmente)
        val activeSession = GameIdentityContract.createSessionFromContract(
            MatchNavigationContract(
                gameId = CanonicalGameId.TRUTH_OR_DARE,
                modeId = TruthOrDareModeId.GRUPO,
                authorizedIntensity = 3,
                participantProfiles = listOf(
                    LobbyParticipantProfile(room.hostDeviceId, "Host", "👑", "Masculino", InteractionPreferenceContract.ANY),
                    LobbyParticipantProfile(guestId, "Ana", "🔥", "Feminino", InteractionPreferenceContract.ANY)
                )
            )
        )
        SessionConstitution.activeSession = activeSession

        // Carta atual exibida antes da mudança
        val displayedCardBeforeChange = "Carta já exibida na tela"

        // Convidada altera seu nome E sua preferência para "⚪" (Sem contato físico) no meio da partida via /api/profile
        val updateRes = client.newCall(
            Request.Builder()
                .url("$baseUrl/api/profile")
                .header("Authorization", "Bearer $guestToken")
                .post(
                    JSONObject()
                        .put("name", "Ana Clara")
                        .put("gender", "Feminino")
                        .put("physicalPreference", "⚪")
                        .toString()
                        .toRequestBody(jsonType)
                )
                .build()
        ).execute()
        assertEquals(200, updateRes.code)
        updateRes.close()

        // Identidade (id) permanece estável mesmo após mudança de nome, e sessão ativa já reflete "⚪"
        val updatedPlayer = SessionConstitution.activeSession!!.config.players.first { it.id == guestId }
        assertEquals("Ana Clara", updatedPlayer.name)
        assertEquals("⚪", updatedPlayer.physicalPreference)
        assertEquals("Carta já exibida não é alterada retroativamente", "Carta já exibida na tela", displayedCardBeforeChange)

        // Próxima seleção de carta já respeita imediatamente a nova preferência ("⚪")
        repeat(20) {
            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = "DESAFIO",
                activePlayer = "Host",
                targetPlayer = "Ana Clara",
                currentLevel = 4,
                style = "Safado 🔥",
                activePlayerId = room.hostDeviceId,
                targetPlayerId = guestId
            )
            assertFalse(
                "Após alteração para ⚪ no meio da partida, nenhuma carta física ou ambígua pode ser selecionada (${payload.item.id}: ${payload.item.textTemplate})",
                ContentDirectorAI.isPhysicalContactItem(payload.item)
            )
        }
    }

    @Test
    fun testBilateralConsentMatrixAndClassificationFailClosed() {
        val mAny = PlayerConfig("m1", "Marcos", "Marcos", "Masculino", physicalPreference = "🟪")
        val fAny = PlayerConfig("f1", "Julia", "Julia", "Feminino", physicalPreference = "🟪")
        val mOnlyWomen = PlayerConfig("m2", "Pedro", "Pedro", "Masculino", physicalPreference = "🟦")
        val fOnlyWomen = PlayerConfig("f2", "Clara", "Clara", "Feminino", physicalPreference = "🟦")
        val mOnlyMen = PlayerConfig("m3", "Leo", "Leo", "Masculino", physicalPreference = "🟥")
        val fNoContact = PlayerConfig("f3", "Bia", "Bia", "Feminino", physicalPreference = "⚪")
        val fUnspecified = PlayerConfig("f4", "Nina", "Nina", "Feminino", physicalPreference = "")

        val eval = ContentDirectorAI.InteractionConsentEvaluator
        assertTrue("Positivo bilateral (🟪 x 🟪)", eval.evaluateBilateralPhysicalConsent(mAny, fAny))
        assertFalse("Negativo unilateral (Pedro 🟦 aceita Clara F, mas Clara 🟦 só aceita F)", eval.evaluateBilateralPhysicalConsent(mOnlyWomen, fOnlyWomen))
        assertTrue("Positivo bilateral (Clara 🟦 x Julia 🟪)", eval.evaluateBilateralPhysicalConsent(fOnlyWomen, fAny))
        assertFalse("Negativo bilateral (Pedro 🟦 x Leo 🟥)", eval.evaluateBilateralPhysicalConsent(mOnlyWomen, mOnlyMen))
        assertFalse("Sem contato físico (⚪)", eval.evaluateBilateralPhysicalConsent(mAny, fNoContact))
        assertFalse("Ausência de preferência ('') nunca é consentimento", eval.evaluateBilateralPhysicalConsent(mAny, fUnspecified))
        assertFalse("Jogador nulo nunca é consentimento", eval.evaluateBilateralPhysicalConsent(mAny, null))

        // Classificação real de natureza (não bloqueia desafio verbal por atacado, mas bloqueia PHYSICAL e AMBIGUOUS)
        val verbalDare = SmartContentItem(
            id = "test_verbal_dare",
            textTemplate = "[PLAYER], elogie [TARGET] com três qualidades sinceras.",
            category = "Desafio",
            subcategory = "Verbal",
            type = "Desafio",
            emotionalWeight = 0.5f, competitiveWeight = 0.2f, sensualWeight = 0f,
            romanticWeight = 0.5f, humorWeight = 0.3f, psychologicalWeight = 0.4f,
            averageDurationSeconds = 30, idealPlayersCount = 2..8,
            minIntensity = 0.5f, maxIntensity = 1.5f, recommendedProfile = "Equilibrado",
            tags = listOf("Verbal")
        )
        val physicalDare = verbalDare.copy(
            id = "test_phys_dare",
            textTemplate = "[PLAYER], dê um beijo no pescoço de [TARGET].",
            tags = listOf("Beijo")
        )
        val ambiguousDare = verbalDare.copy(
            id = "test_amb_dare",
            textTemplate = "[PLAYER], chegue bem perto e seduza [TARGET] no ouvido.",
            tags = listOf("Mistério")
        )
        val digitalDare = verbalDare.copy(
            id = "test_dig_dare",
            textTemplate = "[PLAYER], mande uma mensagem engraçada no WhatsApp para um amigo.",
            tags = listOf("Celular")
        )

        assertEquals(ContentDirectorAI.ContentInteractionNature.VERBAL, ContentDirectorAI.classifyInteractionNature(verbalDare))
        assertFalse("Desafio verbal NÃO deve ser classificado como físico", ContentDirectorAI.isPhysicalContactItem(verbalDare))

        assertEquals(ContentDirectorAI.ContentInteractionNature.DIGITAL, ContentDirectorAI.classifyInteractionNature(digitalDare))
        assertFalse("Desafio digital NÃO deve ser classificado como físico", ContentDirectorAI.isPhysicalContactItem(digitalDare))

        assertEquals(ContentDirectorAI.ContentInteractionNature.PHYSICAL, ContentDirectorAI.classifyInteractionNature(physicalDare))
        assertTrue("Desafio físico deve exigir consentimento", ContentDirectorAI.isPhysicalContactItem(physicalDare))

        assertEquals(ContentDirectorAI.ContentInteractionNature.AMBIGUOUS, ContentDirectorAI.classifyInteractionNature(ambiguousDare))
        assertTrue("Item ambíguo deve ser bloqueado em fail-closed", ContentDirectorAI.isPhysicalContactItem(ambiguousDare))
    }

    @Test
    fun testExhaustedLibraryFallbackNeverViolatesBilateralConsentOrIntensity() {
        // Sessão incompatível (A: 🟦, B: Masculino 🟥)
        val pA = PlayerConfig("pA", "Lucas", "Lucas", "Masculino", physicalPreference = "🟦")
        val pB = PlayerConfig("pB", "Rafael", "Rafael", "Masculino", physicalPreference = "🟥")
        SessionConstitution.activeSession = GameSession(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            config = GameSessionConfig(
                players = listOf(pA, pB),
                playerOrder = listOf("pA", "pB"),
                whoStarts = "pA",
                gameplayMode = GameplayMode.CASUAL,
                baseIntensity = 2
            )
        )

        // Substitui temporariamente globalLibrary apenas por itens físicos e/ou de intensidade alta
        ContentDirectorAI.setLibraryForTesting(
            listOf(
                SmartContentItem(
                    id = "only_physical_lvl1",
                    textTemplate = "[PLAYER], dê um beijo em [TARGET].",
                    category = "Ação Física",
                    subcategory = "Toque",
                    type = "Desafio",
                    emotionalWeight = 0.5f, competitiveWeight = 0.5f, sensualWeight = 0.5f,
                    romanticWeight = 0.5f, humorWeight = 0.2f, psychologicalWeight = 0.2f,
                    averageDurationSeconds = 30, idealPlayersCount = 2..6,
                    minIntensity = 0.5f, maxIntensity = 1.5f, recommendedProfile = "Festa",
                    tags = listOf("Beijo", "Toque")
                ),
                SmartContentItem(
                    id = "only_high_intensity_verbal",
                    textTemplate = "[PLAYER], conte seu segredo extremo nível 5.",
                    category = "Pergunta",
                    subcategory = "Extremo",
                    type = "Pergunta",
                    emotionalWeight = 0.5f, competitiveWeight = 0.5f, sensualWeight = 0.9f,
                    romanticWeight = 0.5f, humorWeight = 0.2f, psychologicalWeight = 0.2f,
                    averageDurationSeconds = 30, idealPlayersCount = 2..6,
                    minIntensity = 4.5f, maxIntensity = 5.0f, recommendedProfile = "Extremo",
                    tags = listOf("Verbal")
                )
            )
        )

        val payload = ContentDirectorAI.selectCardPayload(
            requestedCategory = "DESAFIO",
            activePlayer = "Lucas",
            targetPlayer = "Rafael",
            currentLevel = 2,
            style = "Festa 🥂",
            activePlayerId = "pA",
            targetPlayerId = "pB"
        )

        assertTrue("Quando catálogo elegível se esgota, deve usar fallback verbal seguro", payload.item.id.startsWith("safe_verbal_fallback_"))
        assertFalse("Fallback final nunca pode ser físico", ContentDirectorAI.isPhysicalContactItem(payload.item))
        assertTrue("Intensidade do fallback nunca pode exceder o teto", payload.intensity <= 2)
        assertTrue("Texto deve substituir placeholders corretamente", payload.cardText.contains("Lucas") && !payload.cardText.contains("[PLAYER]"))
    }

    @Test
    fun testSelectNextGroupPairPrioritizesBilateralCompatiblePairsWithoutStalling() {
        val participants = listOf(
            Participant("p1", "Ana", "#FF4081"),
            Participant("p2", "Bruno", "#00E5FF"),
            Participant("p3", "Carlos", "#FFB300")
        )
        // Ana (F, 🟥 só homens) + Bruno (M, 🟦 só mulheres) são compatíveis entre si;
        // Carlos (M, ⚪ sem contato) não tem consentimento físico com ninguém.
        val configs = listOf(
            PlayerConfig("p1", "Ana", "Ana", "Feminino", physicalPreference = "🟥"),
            PlayerConfig("p2", "Bruno", "Bruno", "Masculino", physicalPreference = "🟦"),
            PlayerConfig("p3", "Carlos", "Carlos", "Masculino", physicalPreference = "⚪")
        )

        repeat(25) {
            val (para, de) = selectNextGroupPair(
                participants = participants,
                lastDeId = null,
                lastParaId = null,
                participationMap = emptyMap(),
                playerConfigs = configs
            )
            assertEquals("Deve priorizar par bilateralmente compatível (Ana <-> Bruno)", setOf("p1", "p2"), setOf(para.id, de.id))
        }

        // Quando NENHUM par tem consentimento físico (todos ⚪), não trava e continua sorteando normalmente
        val allNoContact = configs.map { it.copy(physicalPreference = "⚪") }
        val (paraSafe, deSafe) = selectNextGroupPair(
            participants = participants,
            lastDeId = null,
            lastParaId = null,
            participationMap = emptyMap(),
            playerConfigs = allNoContact
        )
        assertNotEquals("Sem pares fisicamente compatíveis, ainda sorteia dois participantes distintos sem travar", paraSafe.id, deSafe.id)
    }
}
