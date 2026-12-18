package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.GameEngineTarget
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.SessionPersistence
import com.example.domain.TruthOrDareModeId
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.ExperiencePackResolver
import com.example.ui.gameengine.GameExperienceController
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.viewmodel.RelationshipViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * MICRO-SPRINT 2.2 — Suíte de Identidade Canônica, Roteamento de Motores, Estado e Persistência.
 *
 * Cobre integralmente:
 * 1. Fluxo completo Home -> Lobby -> Partida -> Resumo para os 3 jogos oficiais.
 * 2. Todos os 4 modos oficiais de Verdade ou Desafio (Casal, Grupo, Festa, Hot).
 * 3. Eliminação definitiva da colisão entre Festa (Party) e Hot.
 * 4. Isolamento e roteamento direto de Eu Nunca no NeverHaveIEverEngine (sem modeId inventado e sem sequestro).
 * 5. Isolamento e roteamento direto de Leilão de Desejos no DesireAuctionEngine (sem modeId inventado e sem sequestro).
 * 6. Retorno do Lobby (Voltar) e troca de jogo limpando rascunho anterior sem vazamento de estado.
 * 7. Preservação de contexto ao pausar, fechar e retomar sessão ativa para os 3 jogos e 4 modos.
 * 8. Compatibilidade retroativa com sessões salvas no formato do Micro-Sprint 2.1.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameIdentityNavigationSprint22Test {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var vm: RelationshipViewModel

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        PremiumManager.init(context)
        PremiumManager.setPremiumStatus(true)
        SessionConstitution.activeSession = null
        SessionPersistence.clearActiveGameSession(context)
        ContentDirectorAI.clearAllHistory()
        com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
        viewModelStore = ViewModelStore()
        vm = ViewModelProvider(
            viewModelStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[RelationshipViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        SessionConstitution.activeSession = null
        SessionPersistence.clearActiveGameSession(context)
        PremiumManager.setPremiumStatus(false)
        ContentDirectorAI.clearAllHistory()
        com.example.ui.gameengine.LocalRoomSyncEngine.leaveRoom()
        org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle()
        Snapshot.sendApplyNotifications()
        org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle()
    }

    // =========================================================================
    // 1. FLUXO COMPLETO HOME -> LOBBY -> PARTIDA -> RESUMO (3 JOGOS OFICIAIS)
    // =========================================================================
    @Test
    fun fullFlow_homeToLobbyToMatchToSummary_preservesIdentityForAllThreeGames() {
        data class GameScenario(
            val gameId: String,
            val modeId: String?,
            val expectedTarget: GameEngineTarget,
            val expectedTitle: String,
            val expectedModeName: String?
        )

        val scenarios = listOf(
            GameScenario(
                gameId = CanonicalGameId.TRUTH_OR_DARE,
                modeId = TruthOrDareModeId.FESTA,
                expectedTarget = GameEngineTarget.MECHANICS_TRUTH_OR_DARE,
                expectedTitle = "Verdade ou Desafio — Festa",
                expectedModeName = "Festa"
            ),
            GameScenario(
                gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
                modeId = null,
                expectedTarget = GameEngineTarget.NEVER_HAVE_I_EVER,
                expectedTitle = "Eu Nunca",
                expectedModeName = null
            ),
            GameScenario(
                gameId = CanonicalGameId.DESIRE_AUCTION,
                modeId = null,
                expectedTarget = GameEngineTarget.DESIRE_AUCTION,
                expectedTitle = "Leilão de Desejos",
                expectedModeName = null
            )
        )

        scenarios.forEach { scenario ->
            vm.selectGameForLobby(scenario.gameId, scenario.modeId)
            vm.navigateTo("LOBBY")
            assertEquals(scenario.gameId, vm.selectedGameId.value)
            assertEquals(scenario.modeId, vm.selectedModeId.value)

            val contract = MatchNavigationContract(
                gameId = vm.selectedGameId.value,
                modeId = vm.selectedModeId.value,
                packId = GameIdentityContract.defaultPackIdFor(scenario.gameId, scenario.modeId),
                authorizedIntensity = 3,
                participants = listOf("Ana", "Bruno", "Carla"),
                atmosphere = "🎉 Festa"
            )
            assertEquals(scenario.expectedTarget, contract.engineTarget)

            val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
            SessionConstitution.activeSession = session
            SessionPersistence.saveActiveGameSession(context, session)
            vm.commitMatchLaunch(contract)
            vm.navigateTo("LOADING")
            vm.navigateTo("JOGOS")

            assertEquals(scenario.gameId, session.canonicalGameId)
            assertEquals(scenario.modeId, session.canonicalModeId)
            assertEquals(scenario.expectedTarget, GameIdentityContract.resolveEngineTarget(session.canonicalGameId))
            session.currentRound = 6
            session.historyAcceptedCount = 5
            session.historySkippedCount = 1

            val summary = GameIdentityContract.buildCompletedSummary(
                session = session,
                stats = GameStats(wins = 6, timePlayedSeconds = 720),
                fallbackContract = vm.activeNavigationContract.value
            )
            vm.recordCompletedMatchSummary(summary)
            SessionPersistence.clearActiveGameSession(context)
            SessionConstitution.activeSession = null
            vm.navigateTo("SUMMARY")

            val recorded = vm.lastCompletedSummary.value
            assertNotNull(recorded)
            assertEquals(scenario.gameId, recorded!!.gameId)
            assertEquals(scenario.modeId, recorded.modeId)
            assertEquals(scenario.expectedTitle, recorded.fullTitle)
            assertEquals(scenario.expectedModeName, recorded.modeDisplayName)
            assertEquals(6, recorded.roundsPlayed)
            assertEquals("SUMMARY", vm.currentScreen.value)
        }
    }

    // =========================================================================
    // 2. TODOS OS 4 MODOS OFICIAIS DE VERDADE OU DESAFIO
    // =========================================================================
    @Test
    fun truthOrDare_allFourOfficialModes_keepDistinctCanonicalIdentity() {
        val expectedConfigs = mapOf(
            TruthOrDareModeId.CASAL to Triple(GameplayMode.CASAL, CanonicalPackId.CASAL, "Verdade ou Desafio — Casal"),
            TruthOrDareModeId.GRUPO to Triple(GameplayMode.CASUAL, CanonicalPackId.AMIGOS, "Verdade ou Desafio — Grupo"),
            TruthOrDareModeId.FESTA to Triple(GameplayMode.FESTA, CanonicalPackId.FESTA, "Verdade ou Desafio — Festa"),
            TruthOrDareModeId.HOT to Triple(GameplayMode.CASAL, CanonicalPackId.HOT, "Verdade ou Desafio — Hot")
        )

        expectedConfigs.forEach { (modeId, expected) ->
            val (expectedGameplayMode, expectedPackId, expectedFullTitle) = expected
            vm.selectGameForLobby(CanonicalGameId.TRUTH_OR_DARE, modeId)
            assertEquals(CanonicalGameId.TRUTH_OR_DARE, vm.selectedGameId.value)
            assertEquals(modeId, vm.selectedModeId.value)

            val contract = MatchNavigationContract(
                gameId = vm.selectedGameId.value,
                modeId = vm.selectedModeId.value,
                packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.TRUTH_OR_DARE, modeId),
                authorizedIntensity = if (modeId == TruthOrDareModeId.HOT) 4 else 3,
                participants = listOf("Lucas", "Marina")
            )
            val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)

            assertEquals(CanonicalGameId.TRUTH_OR_DARE, session.canonicalGameId)
            assertEquals(modeId, session.canonicalModeId)
            assertEquals(expectedGameplayMode, session.config.gameplayMode)
            assertEquals(listOf(expectedPackId), session.config.activePackIds)
            assertEquals(GameEngineTarget.MECHANICS_TRUTH_OR_DARE, GameIdentityContract.resolveEngineTarget(session.canonicalGameId))

            val summary = GameIdentityContract.buildCompletedSummary(session)
            assertEquals(expectedFullTitle, summary.fullTitle)
            assertEquals(modeId, summary.modeId)
        }
    }

    // =========================================================================
    // 3. ZERO COLISÃO ENTRE FESTA (PARTY) E HOT
    // =========================================================================
    @Test
    fun partyAndHotModes_neverCollideAcrossContractSessionExperienceOrSummary() {
        val festaContract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.FESTA,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.FESTA),
            authorizedIntensity = 3,
            participants = listOf("P1", "P2", "P3", "P4"),
            atmosphere = "🎉 Festa"
        )
        val hotContract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.HOT,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.HOT),
            authorizedIntensity = 4,
            participants = listOf("P1", "P2"),
            atmosphere = "🔥 Sensual"
        )

        val festaSession = GameIdentityContract.createSessionFromContract(festaContract, isPremium = true)
        val hotSession = GameIdentityContract.createSessionFromContract(hotContract, isPremium = true)

        assertNotEquals(festaSession.canonicalModeId, hotSession.canonicalModeId)
        assertEquals(TruthOrDareModeId.FESTA, festaSession.canonicalModeId)
        assertEquals(TruthOrDareModeId.HOT, hotSession.canonicalModeId)
        assertEquals(GameplayMode.FESTA, festaSession.config.gameplayMode)
        assertEquals(GameplayMode.CASAL, hotSession.config.gameplayMode)
        assertEquals(listOf(CanonicalPackId.FESTA), festaSession.config.activePackIds)
        assertEquals(listOf(CanonicalPackId.HOT), hotSession.config.activePackIds)

        val festaExp = ExperiencePackResolver.resolve(
            GameIdentityContract.experienceResolverKey(festaContract.gameId, festaContract.modeId),
            "🎉 Festa"
        )
        val hotExp = ExperiencePackResolver.resolve(
            GameIdentityContract.experienceResolverKey(hotContract.gameId, hotContract.modeId),
            "🔥 Hot"
        )
        assertNotEquals(festaExp.blueprint.id, hotExp.blueprint.id)
        assertEquals("exp_party_energy", festaExp.blueprint.id)
        assertEquals("exp_hot_pimenta", hotExp.blueprint.id)

        val festaSummary = GameIdentityContract.buildCompletedSummary(festaSession)
        val hotSummary = GameIdentityContract.buildCompletedSummary(hotSession)
        assertEquals("Verdade ou Desafio — Festa", festaSummary.fullTitle)
        assertEquals("Verdade ou Desafio — Hot", hotSummary.fullTitle)
        assertNotEquals(festaSummary.fullTitle, hotSummary.fullTitle)
    }

    // =========================================================================
    // 4. EU NUNCA — MOTOR INDEPENDENTE SEM MODEID E SEM SEQUESTRO
    // =========================================================================
    @Test
    fun neverHaveIEver_alwaysRoutesToOwnEngine_forbidsModeId_andSurvivesPackChangesAndReplay() {
        vm.selectGameForLobby(CanonicalGameId.NEVER_HAVE_I_EVER, TruthOrDareModeId.CASAL)
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, vm.selectedGameId.value)
        assertNull(vm.selectedModeId.value)
        assertFalse(GameIdentityContract.supportsModeSelection(CanonicalGameId.NEVER_HAVE_I_EVER))

        val contractWithCustomPack = MatchNavigationContract(
            gameId = vm.selectedGameId.value,
            modeId = TruthOrDareModeId.HOT,
            packId = CanonicalPackId.FESTA,
            authorizedIntensity = 3,
            participants = listOf("João", "Maria", "Pedro"),
            atmosphere = "🎉 Festa"
        )
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, contractWithCustomPack.canonicalGameId)
        assertNull(contractWithCustomPack.canonicalModeId)
        assertEquals(GameEngineTarget.NEVER_HAVE_I_EVER, contractWithCustomPack.engineTarget)

        val exp = GameExperienceController.prepareExperience(
            GameIdentityContract.experienceResolverKey(contractWithCustomPack.canonicalGameId, null),
            "🎉 Festa"
        )
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, exp.blueprint.id)
        assertEquals("Eu Nunca", exp.blueprint.title)

        val session = GameIdentityContract.createSessionFromContract(contractWithCustomPack, isPremium = true)
        vm.commitMatchLaunch(contractWithCustomPack)
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, session.canonicalGameId)
        assertNull(session.canonicalModeId)

        val summary = GameIdentityContract.buildCompletedSummary(session, GameStats(wins = 9), vm.activeNavigationContract.value)
        vm.recordCompletedMatchSummary(summary)
        assertEquals("Eu Nunca", summary.fullTitle)
        assertNull(summary.modeId)
        assertNull(summary.modeDisplayName)

        val replayContract = vm.activeNavigationContract.value!!
        val replaySession = GameIdentityContract.createSessionFromContract(replayContract, isPremium = true)
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, replaySession.canonicalGameId)
        assertNull(replaySession.canonicalModeId)
        assertEquals(GameEngineTarget.NEVER_HAVE_I_EVER, GameIdentityContract.resolveEngineTarget(replaySession.canonicalGameId))
    }

    // =========================================================================
    // 5. LEILÃO DE DESEJOS — MOTOR INDEPENDENTE SEM MODEID E SEM SEQUESTRO
    // =========================================================================
    @Test
    fun desireAuction_alwaysRoutesToOwnEngine_forbidsModeId_andSurvivesPackChangesAndReplay() {
        vm.selectGameForLobby(CanonicalGameId.DESIRE_AUCTION, TruthOrDareModeId.HOT)
        assertEquals(CanonicalGameId.DESIRE_AUCTION, vm.selectedGameId.value)
        assertNull(vm.selectedModeId.value)
        assertFalse(GameIdentityContract.supportsModeSelection(CanonicalGameId.DESIRE_AUCTION))

        val contract = MatchNavigationContract(
            gameId = vm.selectedGameId.value,
            modeId = TruthOrDareModeId.GRUPO,
            packId = CanonicalPackId.HOT,
            authorizedIntensity = 4,
            participants = listOf("Rafael", "Camila"),
            atmosphere = "🔥 Sensual"
        )
        assertEquals(CanonicalGameId.DESIRE_AUCTION, contract.canonicalGameId)
        assertNull(contract.canonicalModeId)
        assertEquals(GameEngineTarget.DESIRE_AUCTION, contract.engineTarget)

        val exp = GameExperienceController.prepareExperience(
            GameIdentityContract.experienceResolverKey(contract.canonicalGameId, null),
            "🔥 Hot"
        )
        assertEquals(CanonicalGameId.DESIRE_AUCTION, exp.blueprint.id)
        assertEquals("Leilão de Desejos", exp.blueprint.title)

        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        vm.commitMatchLaunch(contract)
        assertEquals(CanonicalGameId.DESIRE_AUCTION, session.canonicalGameId)
        assertNull(session.canonicalModeId)

        val summary = GameIdentityContract.buildCompletedSummary(session, GameStats(wins = 7), vm.activeNavigationContract.value)
        vm.recordCompletedMatchSummary(summary)
        assertEquals("Leilão de Desejos", summary.fullTitle)
        assertNull(summary.modeId)
        assertNull(summary.modeDisplayName)

        val replaySession = GameIdentityContract.createSessionFromContract(vm.activeNavigationContract.value!!, isPremium = true)
        assertEquals(CanonicalGameId.DESIRE_AUCTION, replaySession.canonicalGameId)
        assertNull(replaySession.canonicalModeId)
        assertEquals(GameEngineTarget.DESIRE_AUCTION, GameIdentityContract.resolveEngineTarget(replaySession.canonicalGameId))
    }

    // =========================================================================
    // 6. VOLTAR DO LOBBY E TROCA DE JOGO SEM VAZAMENTO DE ESTADO
    // =========================================================================
    @Test
    fun backFromLobbyAndSwitchingGames_clearsStaleDraftAndPreventsStateLeak() {
        vm.selectGameForLobby(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.HOT,
            initialPackId = CanonicalPackId.HOT
        )
        val firstNonce = vm.lobbySessionNonce.value
        assertEquals(CanonicalGameId.TRUTH_OR_DARE, vm.selectedGameId.value)
        assertEquals(TruthOrDareModeId.HOT, vm.selectedModeId.value)
        assertEquals(CanonicalPackId.HOT, vm.selectedInitialPackId.value)

        vm.clearLobbyDraft()
        vm.navigateTo("HOME")
        val afterBackNonce = vm.lobbySessionNonce.value
        assertTrue(afterBackNonce > firstNonce)
        assertNull(vm.selectedInitialPackId.value)

        vm.selectGameForLobby(CanonicalGameId.NEVER_HAVE_I_EVER, null)
        vm.navigateTo("LOBBY")
        assertTrue(vm.lobbySessionNonce.value > afterBackNonce)
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, vm.selectedGameId.value)
        assertNull(vm.selectedModeId.value)
        assertNull(vm.selectedInitialPackId.value)
        assertNull(vm.activeNavigationContract.value)

        vm.clearLobbyDraft()
        vm.selectGameForLobby(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.FESTA)
        assertEquals(CanonicalGameId.TRUTH_OR_DARE, vm.selectedGameId.value)
        assertEquals(TruthOrDareModeId.FESTA, vm.selectedModeId.value)
        assertNotEquals(TruthOrDareModeId.HOT, vm.selectedModeId.value)
    }

    // =========================================================================
    // 7. PRESERVAÇÃO DE CONTEXTO EM SALVAMENTO E RETOMADA DE SESSÃO
    // =========================================================================
    @Test
    fun persistenceAndResume_preservesExactGameModeAndContextForAllGamesAndModes() {
        val cases = listOf(
            Triple(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.CASAL, "Verdade ou Desafio • Casal • Rodada 4"),
            Triple(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.GRUPO, "Verdade ou Desafio • Grupo • Rodada 4"),
            Triple(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.FESTA, "Verdade ou Desafio • Festa • Rodada 4"),
            Triple(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.HOT, "Verdade ou Desafio • Hot • Rodada 4"),
            Triple(CanonicalGameId.NEVER_HAVE_I_EVER, null, "Eu Nunca • Rodada 4"),
            Triple(CanonicalGameId.DESIRE_AUCTION, null, "Leilão de Desejos • Rodada 4")
        )

        cases.forEach { (gameId, modeId, expectedContextText) ->
            val contract = MatchNavigationContract(
                gameId = gameId,
                modeId = modeId,
                packId = GameIdentityContract.defaultPackIdFor(gameId, modeId),
                authorizedIntensity = if (modeId == TruthOrDareModeId.HOT) 4 else 3,
                participants = listOf("Alice", "Beto", "Caio"),
                atmosphere = "🎉 Festa"
            )
            val original = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
            original.currentRound = 4
            original.activeTurnIndex = 2
            original.historyAcceptedCount = 3

            SessionPersistence.saveActiveGameSession(context, original)
            val restored = SessionPersistence.loadActiveGameSession(context)
            assertNotNull("Sessão deveria ser restaurada para $gameId/$modeId", restored)
            assertEquals(gameId, restored!!.canonicalGameId)
            assertEquals(modeId, restored.canonicalModeId)
            assertEquals(4, restored.currentRound)
            assertEquals(2, restored.activeTurnIndex)
            assertEquals(3, restored.historyAcceptedCount)
            assertEquals(listOf("Alice", "Beto", "Caio"), restored.config.players.map { it.nickname })

            val summaryCtx = SessionPersistence.buildSessionContextSummary(restored)
            assertEquals(expectedContextText, summaryCtx.relationshipContext)

            vm.syncFromActiveSession(restored)
            assertEquals(gameId, vm.selectedGameId.value)
            assertEquals(modeId, vm.selectedModeId.value)
            assertEquals(
                GameIdentityContract.resolveEngineTarget(gameId),
                vm.activeNavigationContract.value!!.engineTarget
            )
        }
    }

    // =========================================================================
    // 8. COMPATIBILIDADE RETROATIVA COM SESSÕES SALVAS DO MICRO-SPRINT 2.1
    // =========================================================================
    @Test
    fun legacySprint21PersistedSessions_restoreCleanlyWithCanonicalIdentityAndNoCrash() {
        val prefs = context.applicationContext.getSharedPreferences("vd_active_match_persistence_v1", Context.MODE_PRIVATE)

        val legacyFestaJson = """
            {
              "gameId": "truth_or_dare_extreme",
              "currentRound": 14,
              "activeTurnIndex": 1,
              "historyAcceptedCount": 12,
              "historySkippedCount": 2,
              "config": {
                "whoStarts": "p1",
                "rounds": 0,
                "timeLimitSeconds": 45,
                "penaltiesEnabled": true,
                "rewardsEnabled": true,
                "gameplayMode": "FESTA",
                "sessionProfile": "🎉 Festa",
                "baseIntensity": 3,
                "mestre": "Mestre Elegante",
                "autoEscalateAuthorized": false,
                "playerOrder": ["p1", "p2"],
                "activePackIds": ["pack_party"],
                "players": [
                  {"id":"p1","name":"Ana","nickname":"Ana","gender":"Feminino","photoUri":"","coupleId":"","avatarColor":"#FF4081","physicalPreference":"🟪","playerLevel":2},
                  {"id":"p2","name":"João","nickname":"João","gender":"Masculino","photoUri":"","coupleId":"","avatarColor":"#00E5FF","physicalPreference":"🟪","playerLevel":1}
                ]
              },
              "sessionCardHistory": ["card_01", "card_02"],
              "crossMatchCardHistory": ["card_01"]
            }
        """.trimIndent()

        prefs.edit().putString("active_match_json", legacyFestaJson).commit()
        val restoredFesta = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(restoredFesta)
        assertEquals(CanonicalGameId.TRUTH_OR_DARE, restoredFesta!!.canonicalGameId)
        assertEquals(TruthOrDareModeId.FESTA, restoredFesta.canonicalModeId)
        assertEquals(14, restoredFesta.currentRound)
        assertEquals(GameEngineTarget.MECHANICS_TRUTH_OR_DARE, GameIdentityContract.resolveEngineTarget(restoredFesta.canonicalGameId))

        val legacyHotJson = legacyFestaJson
            .replace("\"FESTA\"", "\"CASAL\"")
            .replace("\"baseIntensity\": 3", "\"baseIntensity\": 4")
            .replace("\"pack_party\"", "\"pack_hot_extremo\"")

        prefs.edit().putString("active_match_json", legacyHotJson).commit()
        val restoredHot = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(restoredHot)
        assertEquals(CanonicalGameId.TRUTH_OR_DARE, restoredHot!!.canonicalGameId)
        assertEquals(TruthOrDareModeId.HOT, restoredHot.canonicalModeId)

        val legacyEuNuncaJson = legacyFestaJson.replace("\"truth_or_dare_extreme\"", "\"never_have_i_ever\"")
        prefs.edit().putString("active_match_json", legacyEuNuncaJson).commit()
        val restoredEuNunca = SessionPersistence.loadActiveGameSession(context)
        assertNotNull(restoredEuNunca)
        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, restoredEuNunca!!.canonicalGameId)
        assertNull(restoredEuNunca.canonicalModeId)
        assertEquals(GameEngineTarget.NEVER_HAVE_I_EVER, GameIdentityContract.resolveEngineTarget(restoredEuNunca.canonicalGameId))
    }
}
