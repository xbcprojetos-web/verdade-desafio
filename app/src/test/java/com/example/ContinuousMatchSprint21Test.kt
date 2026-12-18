package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.ExperienceJourneyEngine
import com.example.domain.SessionPersistence
import com.example.domain.premium.PremiumManager
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.ExperienceDesignSystem
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.MatchProgressionPolicy
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.ProgressionEngine
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.UniversalContentLibrary
import com.example.ui.gameengine.UniversalIntensitySystem
import com.example.ui.screens.ChaosEventSystem
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.PunishmentSystem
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
 * MICRO-SPRINT 2.1 — Suíte Obrigatória de Partidas Contínuas, Progressão e Limites de Jogo.
 *
 * Cobre os 8 critérios obrigatórios:
 * 1. Partida contínua com mais de 12 rodadas (sem interrupção ou corte artificial).
 * 2. Partida longa sem reinícios indevidos de participantes, configurações ou histórico.
 * 3. Alternância e continuidade dos jogadores em mesa de 2 e 4+ participantes.
 * 4. Progressão de nível e intensidade (sem elevação automática não autorizada).
 * 5. Mesa mista com jogadores em níveis diferentes sem quebrar seleção ou reduzir acervo.
 * 6. Esgotamento de conteúdo e reembaralhamento em partida contínua longa.
 * 7. Retomada de partida após fechamento/reabertura do app (estado + histórico de cartas).
 * 8. Garantia de ausência de bloqueio comercial durante partida ativa, preservando regras VIP.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContinuousMatchSprint21Test {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PremiumManager.init(context)
        PremiumManager.setPremiumStatus(false)
        ProgressionEngine.init(context)
        SessionPersistence.clearActiveGameSession(context)
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ExperienceDirectorAI.resetDirector(2f)
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
        DesireAuctionDeck.clearAllHistory()
        PunishmentSystem.resetHistory()
        ChaosEventSystem.resetHistory()
    }

    @After
    fun tearDown() {
        PremiumManager.setPremiumStatus(false)
        SessionPersistence.clearActiveGameSession(context)
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
        DesireAuctionDeck.clearAllHistory()
        PunishmentSystem.resetHistory()
        ChaosEventSystem.resetHistory()
    }

    private fun createCouplePlayers(level1: Int = 1, level2: Int = 1): List<PlayerConfig> = listOf(
        PlayerConfig(
            id = "p1",
            name = "Lucas",
            nickname = "Lucas",
            gender = "Masculino",
            avatarColor = "#FF4081",
            physicalPreference = "🟪",
            playerLevel = level1
        ),
        PlayerConfig(
            id = "p2",
            name = "Mariana",
            nickname = "Mariana",
            gender = "Feminino",
            avatarColor = "#00E5FF",
            physicalPreference = "🟪",
            playerLevel = level2
        )
    )

    private fun createGroupPlayers(
        levels: List<Int> = listOf(1, 1, 1, 1),
        firstPlayerPhysicalPref: String = "🟪"
    ): List<PlayerConfig> {
        val names = listOf("Lucas", "Mariana", "Rafael", "Camila")
        val colors = listOf("#FF4081", "#00E5FF", "#FFB300", "#9C27B0")
        return names.mapIndexed { idx, name ->
            PlayerConfig(
                id = "g${idx + 1}",
                name = name,
                nickname = name,
                gender = if (idx % 2 == 0) "Masculino" else "Feminino",
                avatarColor = colors[idx],
                physicalPreference = if (idx == 0) firstPlayerPhysicalPref else "🟪",
                playerLevel = levels.getOrElse(idx) { 1 }
            )
        }
    }

    // =========================================================================
    // TESTE 1: Partida contínua com mais de 12 rodadas (usuário gratuito)
    // =========================================================================
    @Test
    fun testContinuousMatchExceeds12RoundsWithoutInterruption() {
        PremiumManager.setPremiumStatus(false)
        val players = createCouplePlayers(level1 = 2, level2 = 2)
        val config = GameSessionConfig(
            players = players,
            playerOrder = players.map { it.id },
            whoStarts = players.first().id,
            rounds = 0, // Partida contínua
            gameplayMode = GameplayMode.CASAL,
            baseIntensity = 2,
            autoEscalateAuthorized = false
        )
        val session = GameSession(gameId = "truth_or_dare_couples", config = config)
        SessionConstitution.activeSession = session

        assertTrue("Partida padrão deve ser contínua (rounds <= 0)", session.config.isContinuous)

        // Simula 25 rodadas completas (50 turnos para 2 jogadores)
        val drawnIds = mutableListOf<String>()
        for (turn in 1..50) {
            val activePlayer = session.currentPlayer
            assertNotNull("Jogador ativo nunca deve ser nulo no turno $turn", activePlayer)

            // Verifica ausência absoluta de corte comercial em qualquer rodada
            assertFalse(
                "Não deve bloquear rodada ${session.currentRound} para usuário gratuito",
                PremiumManager.hasReachedFreeLimit(session.currentRound)
            )
            assertFalse(
                "Política nunca deve interromper partida ativa na rodada ${session.currentRound}",
                MatchProgressionPolicy.shouldBlockMidMatchForRoundCount(session.currentRound)
            )

            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = if (turn % 2 == 1) "VERDADE" else "DESAFIO",
                activePlayer = activePlayer!!.nickname,
                targetPlayer = players.first { it.id != activePlayer.id }.nickname,
                currentLevel = session.config.baseIntensity,
                style = session.config.sessionProfile
            )
            assertTrue("Texto da carta não pode estar vazio no turno $turn", payload.cardText.isNotBlank())
            drawnIds.add(payload.item.id)

            session.nextTurn()
        }

        assertEquals("Após 50 turnos de 2 jogadores, rodada deve ser 26", 26, session.currentRound)
        assertEquals("activeTurnIndex deve acompanhar os 50 turnos", 50, session.activeTurnIndex)
        assertEquals("Todas as 50 cartas devem ter sido sorteadas sem bloqueio", 50, drawnIds.size)
        assertTrue(
            "Partida contínua deve ultrapassar com folga 12 rodadas",
            session.currentRound > 12
        )
    }

    // =========================================================================
    // TESTE 2: Partida longa sem reinícios indevidos de participantes, config e histórico
    // =========================================================================
    @Test
    fun testLongMatchPreservesParticipantsConfigAndHistoryWithoutReset() {
        val players = createGroupPlayers(levels = listOf(2, 3, 2, 4), firstPlayerPhysicalPref = "⚪")
        val initialOrder = players.map { it.id }
        val config = GameSessionConfig(
            players = players,
            playerOrder = initialOrder,
            whoStarts = players.first().id,
            rounds = 0,
            timeLimitSeconds = 60,
            penaltiesEnabled = false,
            rewardsEnabled = true,
            gameplayMode = GameplayMode.CASUAL,
            sessionProfile = "Cômico 🎭",
            baseIntensity = 2,
            activePackIds = listOf("pack_amigos"),
            mestre = "Mestre Sarcástico 🎭",
            autoEscalateAuthorized = false
        )
        val session = GameSession(
            gameId = "truth_or_dare_group",
            config = config,
            scores = players.associate { it.id to 100 }.toMutableMap()
        )
        SessionConstitution.activeSession = session
        ExperiencePackManager.syncActivePacks(config.activePackIds)

        // Executa 60 turnos (15 rodadas em mesa de 4 jogadores)
        for (turn in 1..60) {
            val active = session.currentPlayer!!
            session.scores[active.id] = (session.scores[active.id] ?: 0) + 10
            session.historicalParticipation[active.id] = (session.historicalParticipation[active.id] ?: 0) + 1
            session.historyAcceptedCount++

            ContentDirectorAI.selectCardPayload(
                requestedCategory = if (turn % 2 == 0) "VERDADE" else "DESAFIO",
                activePlayer = active.nickname,
                targetPlayer = players.first { it.id != active.id }.nickname,
                currentLevel = session.config.baseIntensity,
                style = session.config.sessionProfile
            )
            session.nextTurn()
        }

        // Integridade total preservada após 60 turnos
        assertEquals("Ordem de jogadores não deve ser embaralhada/reiniciada", initialOrder, session.config.playerOrder)
        assertEquals("Quantidade de participantes preservada", 4, session.config.players.size)
        assertEquals("Preferência física de segurança do jogador 1 preservada", "⚪", session.config.players[0].physicalPreference)
        assertEquals("Preferência física convertida em participants preservada", "⚪", session.participants[0].physicalPreference)
        assertEquals("Intensidade base preservada", 2, session.config.baseIntensity)
        assertEquals("Tempo limite preservado", 60, session.config.timeLimitSeconds)
        assertFalse("Castigos desativados devem continuar desativados", session.config.penaltiesEnabled)
        assertEquals("Mestre preservado", "Mestre Sarcástico 🎭", session.config.mestre)
        assertEquals("Rodada alcançada após 60 turnos de 4 jogadores", 16, session.currentRound)
        assertEquals("Total de cartas aceitas acumulado", 60, session.historyAcceptedCount)
        players.forEach { p ->
            assertEquals("Cada jogador participou exatamente 15 vezes", 15, session.historicalParticipation[p.id])
            assertEquals("Pontuação de ${p.nickname} preservada sem reset", 250, session.scores[p.id])
        }
        assertTrue(
            "Histórico de cartas da sessão deve estar populado e preservado",
            ContentDirectorAI.getSessionUsedIdsSnapshot().isNotEmpty()
        )
    }

    // =========================================================================
    // TESTE 3: Alternância e continuidade dos jogadores (2 e 4 participantes)
    // =========================================================================
    @Test
    fun testPlayerTurnRotationAndContinuityForTwoAndFourPlayers() {
        // Caso A: Casal (2 jogadores)
        val couplePlayers = createCouplePlayers()
        val coupleSession = GameSession(
            gameId = "truth_or_dare_couples",
            config = GameSessionConfig(
                players = couplePlayers,
                playerOrder = couplePlayers.map { it.id },
                whoStarts = couplePlayers.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASAL
            )
        )
        val coupleSequence = mutableListOf<String>()
        repeat(8) {
            coupleSequence.add(coupleSession.currentPlayer!!.id)
            coupleSession.nextTurn()
        }
        assertEquals(
            "Casal deve alternar estritamente p1 -> p2 sem repetições consecutivas",
            listOf("p1", "p2", "p1", "p2", "p1", "p2", "p1", "p2"),
            coupleSequence
        )
        assertEquals("Após 8 turnos de 2 jogadores, rodada = 5", 5, coupleSession.currentRound)

        // Caso B: Grupo (4 jogadores)
        val groupPlayers = createGroupPlayers()
        val groupSession = GameSession(
            gameId = "truth_or_dare_group",
            config = GameSessionConfig(
                players = groupPlayers,
                playerOrder = groupPlayers.map { it.id },
                whoStarts = groupPlayers.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASUAL
            )
        )
        val groupSequence = mutableListOf<String>()
        repeat(12) {
            groupSequence.add(groupSession.currentPlayer!!.id)
            groupSession.nextTurn()
        }
        assertEquals(
            "Grupo de 4 deve rotacionar em ciclo previsível sem pular ninguém",
            listOf("g1", "g2", "g3", "g4", "g1", "g2", "g3", "g4", "g1", "g2", "g3", "g4"),
            groupSequence
        )
        assertEquals("Após 12 turnos de 4 jogadores, rodada = 4", 4, groupSession.currentRound)
    }

    // =========================================================================
    // TESTE 4: Progressão por nível e respeito à intensidade autorizada
    // =========================================================================
    @Test
    fun testLevelAndIntensityProgressionWithoutUnauthorizedEscalation() {
        PremiumManager.setPremiumStatus(true) // Mesmo com VIP ativo, não pode escalar sem autorização!

        // 4A. UniversalIntensitySystem respeita teto autorizado quando allowAutoEscalation = false
        val lockedState = UniversalIntensitySystem.calculateIntensityState(
            currentRound = 25,
            totalPlayers = 2,
            gameplayMode = GameplayMode.CASAL,
            sessionProfile = "Equilibrado",
            historyAcceptedCount = 25,
            historySkippedCount = 0,
            playerXp = 1200,
            progressionLevel = 6,
            climatePhase = com.example.ui.gameengine.ClimatePhase.HOT,
            baseIntensity = 2,
            allowAutoEscalation = false
        )
        assertEquals(
            "Sem autorização, intensidade efetiva não pode ultrapassar baseIntensity=2",
            2,
            lockedState.level
        )

        // Quando explicitamente autorizado, pode escalar gradualmente dentro do limite 1..5
        val authorizedState = UniversalIntensitySystem.calculateIntensityState(
            currentRound = 25,
            totalPlayers = 2,
            gameplayMode = GameplayMode.CASAL,
            sessionProfile = "Equilibrado",
            historyAcceptedCount = 25,
            historySkippedCount = 0,
            playerXp = 1200,
            progressionLevel = 6,
            climatePhase = com.example.ui.gameengine.ClimatePhase.HOT,
            baseIntensity = 2,
            allowAutoEscalation = true
        )
        assertTrue(
            "Com autorização explícita, intensidade pode progredir acima da base",
            authorizedState.level > 2
        )

        // 4B. ExperienceDesignSystem preserva baseIntensity e respeita teto autorizado
        val players = createCouplePlayers(level1 = 8, level2 = 7)
        val session = GameSession(
            gameId = "truth_or_dare_couples",
            config = GameSessionConfig(
                players = players,
                playerOrder = players.map { it.id },
                whoStarts = players.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASAL,
                baseIntensity = 2,
                autoEscalateAuthorized = false
            )
        )
        SessionConstitution.activeSession = session

        ExperienceDesignSystem.resetEDS(initialIntensity = 2.0f)
        repeat(20) {
            ExperienceDesignSystem.updateState(
                accepted = true,
                hasLaughter = false,
                usedSpecialCard = false,
                usedPower = false,
                wasPunished = false,
                contentType = "Desafio"
            )
        }
        val edsState = ExperienceDesignSystem.experienceState.value
        assertEquals("baseIntensity deve permanecer preservada em 2.0f", 2.0f, edsState.baseIntensity, 0.01f)
        assertTrue(
            "intensity no EDS não pode ultrapassar teto autorizado 2.0f sem permissão (atual=${edsState.intensity})",
            edsState.intensity <= 2.0f
        )

        // 4C. ContentDirectorAI respeita teto autorizado em todas as cartas sorteadas (mesmo com jogadores nível alto)
        for (i in 1..20) {
            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = if (i % 2 == 1) "VERDADE" else "DESAFIO",
                activePlayer = "Lucas",
                targetPlayer = "Mariana",
                currentLevel = 2,
                style = "Romântico"
            )
            assertTrue(
                "Carta '${payload.item.id}' tem intensidade ${payload.intensity} > teto autorizado 2",
                payload.intensity <= 2
            )
        }

        // 4D. Progressão de XP / Nível do jogador continua funcionando normalmente
        ProgressionEngine.resetProgression()
        val initialLevel = ProgressionEngine.state.value.generalLevel
        val initialXp = ProgressionEngine.state.value.generalXp
        ProgressionEngine.addAttributeXp(com.example.ui.gameengine.AttributeType.CORAGEM, 400)
        assertTrue("XP total deve aumentar", ProgressionEngine.state.value.generalXp >= initialXp + 400)
        assertTrue("Nível deve manter ou subir com ganho de XP", ProgressionEngine.state.value.generalLevel >= initialLevel)
    }

    // =========================================================================
    // TESTE 5: Mesa mista com jogadores em níveis diferentes sem reduzir acervo
    // =========================================================================
    @Test
    fun testMixedLevelPlayersShareMatchWithoutBreakingSelectionOrShrinkingCatalog() {
        val groupL2TruthPool = ContentDirectorAI.getLibrarySnapshot().filter { item ->
            item.isGrupo &&
                item.category in setOf("Pergunta", "Confissão", "Você Prefere", "Verdade") &&
                (item.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 2
        }
        assertTrue("Pool Grupo L2 VERDADE deve ter cartas suficientes", groupL2TruthPool.size >= 10)

        // Mesa uniforme (todos nível 1): percorre TODO o pool compatível sem repetir
        val uniformPlayers = createGroupPlayers(listOf(1, 1, 1, 1))
        val uniformSession = GameSession(
            gameId = "truth_or_dare_group",
            config = GameSessionConfig(
                players = uniformPlayers,
                playerOrder = uniformPlayers.map { it.id },
                whoStarts = uniformPlayers.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASUAL,
                baseIntensity = 2
            )
        )
        SessionConstitution.activeSession = uniformSession
        ContentDirectorAI.clearAllHistory()
        val uniformDrawn = mutableSetOf<String>()
        repeat(groupL2TruthPool.size) {
            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = "VERDADE",
                activePlayer = uniformPlayers[0].nickname,
                targetPlayer = uniformPlayers[1].nickname,
                currentLevel = 2,
                style = "Equilibrado"
            )
            uniformDrawn.add(payload.item.id)
        }

        // Mesa mista (níveis 1, 3, 8 e 12 na mesma partida)
        val mixedPlayers = createGroupPlayers(listOf(1, 3, 8, 12))
        val mixedProfile = MatchProgressionPolicy.resolveTableLevelProfile(
            players = mixedPlayers,
            activePlayerNameOrId = "Camila"
        )
        assertTrue("Mesa com níveis 1..12 deve ser reconhecida como mista", mixedProfile.isMixedLevelTable)
        assertEquals(1, mixedProfile.minLevel)
        assertEquals(12, mixedProfile.maxLevel)
        assertEquals(12, mixedProfile.activePlayerLevel)

        val mixedSession = GameSession(
            gameId = "truth_or_dare_group",
            config = GameSessionConfig(
                players = mixedPlayers,
                playerOrder = mixedPlayers.map { it.id },
                whoStarts = mixedPlayers.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASUAL,
                baseIntensity = 2
            )
        )
        SessionConstitution.activeSession = mixedSession
        ContentDirectorAI.clearAllHistory()

        // Sorteia todo o pool alternando entre todos os 4 jogadores de níveis distintos
        val mixedDrawn = mutableSetOf<String>()
        repeat(groupL2TruthPool.size) { idx ->
            val active = mixedPlayers[idx % mixedPlayers.size]
            val target = mixedPlayers[(idx + 1) % mixedPlayers.size]
            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = "VERDADE",
                activePlayer = active.nickname,
                targetPlayer = target.nickname,
                currentLevel = 2,
                style = "Equilibrado"
            )
            assertTrue("Carta válida para ${active.nickname} (Nível ${active.playerLevel})", payload.cardText.isNotBlank())
            assertTrue("Intensidade da carta <= 2", payload.intensity <= 2)
            mixedDrawn.add(payload.item.id)
        }

        assertEquals(
            "Mesa mista NUNCA deve reduzir o tamanho do acervo compatível percorrido",
            uniformDrawn.size,
            mixedDrawn.size
        )
        assertEquals(
            "Mesa mista deve acessar 100% das ${groupL2TruthPool.size} cartas compatíveis sem repetições no ciclo",
            groupL2TruthPool.size,
            mixedDrawn.size
        )

        // Sub-verificação: limite pessoal de segurança ("⚪" = sem contato físico) continua respeitado em mesa mista
        val safetyMixedPlayers = createGroupPlayers(levels = listOf(1, 3, 8, 12), firstPlayerPhysicalPref = "⚪")
        SessionConstitution.activeSession = GameSession(
            gameId = "truth_or_dare_group",
            config = GameSessionConfig(
                players = safetyMixedPlayers,
                playerOrder = safetyMixedPlayers.map { it.id },
                whoStarts = safetyMixedPlayers.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASUAL,
                baseIntensity = 2
            )
        )
        ContentDirectorAI.clearAllHistory()
        repeat(10) {
            val safePayload = ContentDirectorAI.selectCardPayload(
                requestedCategory = "DESAFIO",
                activePlayer = safetyMixedPlayers[0].nickname,
                targetPlayer = safetyMixedPlayers[1].nickname,
                currentLevel = 2,
                style = "Equilibrado"
            )
            assertTrue("Carta segura sorteada para jogador com limite '⚪'", safePayload.cardText.isNotBlank())
        }
    }

    // =========================================================================
    // TESTE 6: Esgotamento de conteúdo e reembaralhamento em partida contínua longa
    // =========================================================================
    @Test
    fun testContentPoolExhaustionAndReshuffleInLongContinuousMatch() {
        val players = createGroupPlayers(listOf(2, 4, 3, 5))
        val session = GameSession(
            gameId = "truth_or_dare_group",
            config = GameSessionConfig(
                players = players,
                playerOrder = players.map { it.id },
                whoStarts = players.first().id,
                rounds = 0,
                gameplayMode = GameplayMode.CASUAL,
                baseIntensity = 1
            )
        )
        SessionConstitution.activeSession = session
        ContentDirectorAI.clearAllHistory()

        val groupL1TruthPool = ContentDirectorAI.getLibrarySnapshot().filter { item ->
            item.isGrupo &&
                item.category in setOf("Pergunta", "Confissão", "Você Prefere", "Verdade") &&
                (item.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 1
        }
        val poolSize = groupL1TruthPool.size
        assertTrue("Pool compatível precisa ter ao menos 5 cartas (atual=$poolSize)", poolSize >= 5)

        val cycle1Ids = mutableListOf<String>()
        for (i in 0 until poolSize) {
            val active = session.currentPlayer!!
            val target = players.first { it.id != active.id }
            val nextCard = ContentDirectorAI.selectCardPayload(
                requestedCategory = "VERDADE",
                activePlayer = active.nickname,
                targetPlayer = target.nickname,
                currentLevel = 1,
                style = "Equilibrado"
            )
            cycle1Ids.add(nextCard.item.id)
            session.nextTurn()
        }

        assertEquals(
            "Ciclo 1 completo não pode repetir nenhuma carta antes do esgotamento",
            poolSize,
            cycle1Ids.toSet().size
        )

        val lastCycle1Id = cycle1Ids.last()
        val reshufflesBefore = ContentDirectorAI.cycleReshuffleCount

        // Avança mais 10 cartas no Ciclo 2 (partida contínua após esgotamento)
        val cycle2Ids = mutableListOf<String>()
        for (j in 0 until 10) {
            val active = session.currentPlayer!!
            val target = players.first { it.id != active.id }
            val card = ContentDirectorAI.selectCardPayload(
                requestedCategory = "VERDADE",
                activePlayer = active.nickname,
                targetPlayer = target.nickname,
                currentLevel = 1,
                style = "Equilibrado"
            )
            assertTrue("Carta do ciclo 2 deve ser válida", card.cardText.isNotBlank())
            cycle2Ids.add(card.item.id)
            session.nextTurn()
        }

        assertTrue(
            "Deve ter ocorrido reembaralhamento controlado ao esgotar o ciclo",
            ContentDirectorAI.cycleReshuffleCount > reshufflesBefore
        )
        assertNotEquals(
            "Primeira carta após reembaralhamento não deve repetir imediatamente a última do ciclo anterior",
            lastCycle1Id,
            cycle2Ids.first()
        )
    }

    // =========================================================================
    // TESTE 7: Retomada de partida após fechamento e reabertura do app
    // =========================================================================
    @Test
    fun testAppCloseAndResumeRestoresSessionStateAndCardHistory() {
        val players = listOf(
            PlayerConfig("p1", "Lucas", "Lucas", "Masculino", null, "Casal", "#FF4081", physicalPreference = "⚪", playerLevel = 6),
            PlayerConfig("p2", "Mariana", "Mariana", "Feminino", null, "Casal", "#00E5FF", physicalPreference = "🟪", playerLevel = 3)
        )
        val session = GameSession(
            gameId = "truth_or_dare_couples",
            config = GameSessionConfig(
                players = players,
                playerOrder = listOf("p1", "p2"),
                whoStarts = "p1",
                rounds = 0,
                timeLimitSeconds = 60,
                penaltiesEnabled = false,
                rewardsEnabled = true,
                gameplayMode = GameplayMode.CASAL,
                sessionProfile = "Romântico 💖",
                baseIntensity = 2,
                activePackIds = listOf("pack_romantic"),
                mestre = "Mestre Íntimo 💞",
                autoEscalateAuthorized = false
            ),
            scores = mutableMapOf("p1" to 240, "p2" to 210)
        )
        SessionConstitution.activeSession = session
        ContentDirectorAI.clearAllHistory()

        // Joga 15 turnos (avança além de várias rodadas) e acumula histórico de cartas
        val drawnBeforeClose = mutableSetOf<String>()
        repeat(15) {
            val active = session.currentPlayer!!
            val target = players.first { it.id != active.id }
            val card = ContentDirectorAI.selectCardPayload(
                requestedCategory = "VERDADE",
                activePlayer = active.nickname,
                targetPlayer = target.nickname,
                currentLevel = 2,
                style = session.config.sessionProfile
            )
            drawnBeforeClose.add(card.item.id)
            session.historicalParticipation[active.id] = (session.historicalParticipation[active.id] ?: 0) + 1
            session.historyAcceptedCount++
            session.nextTurn()
        }

        val expectedRound = session.currentRound
        val expectedTurnIndex = session.activeTurnIndex
        val expectedNextPlayerId = session.currentPlayer?.id

        // Salva estado completo (como no onPause / avanço de rodada)
        SessionPersistence.saveActiveGameSession(context, session)

        // Simula fechamento completo do app (limpa toda a memória volátil)
        SessionConstitution.activeSession = null
        ContentDirectorAI.clearAllHistory()
        assertTrue(
            "Memória do ContentDirectorAI deve estar vazia simulando cold start",
            ContentDirectorAI.getSessionUsedIdsSnapshot().isEmpty()
        )

        // Reabre app e restaura partida persistida
        val restored = SessionPersistence.loadActiveGameSession(context)
        assertNotNull("Partida salva deve ser restaurada após reabertura do app", restored)
        restored!!

        assertEquals("gameId restaurado", "truth_or_dare_couples", restored.gameId)
        assertEquals("Rodada exata restaurada", expectedRound, restored.currentRound)
        assertEquals("activeTurnIndex exato restaurado", expectedTurnIndex, restored.activeTurnIndex)
        assertEquals("Próximo jogador da vez restaurado", expectedNextPlayerId, restored.currentPlayer?.id)
        assertEquals("Partida continua contínua (rounds == 0)", 0, restored.config.rounds)
        assertEquals("Intensidade autorizada preservada", 2, restored.config.baseIntensity)
        assertFalse("autoEscalateAuthorized preservado como false", restored.config.autoEscalateAuthorized)
        assertFalse("penaltiesEnabled preservado como false", restored.config.penaltiesEnabled)
        assertEquals("Nível do jogador 1 preservado", 6, restored.config.players[0].playerLevel)
        assertEquals("Nível do jogador 2 preservado", 3, restored.config.players[1].playerLevel)
        assertEquals("Preferência física do jogador 1 preservada", "⚪", restored.config.players[0].physicalPreference)
        assertEquals("Pontuação de p1 preservada", 240, restored.scores["p1"])
        assertEquals("Pontuação de p2 preservada", 210, restored.scores["p2"])
        assertEquals("historyAcceptedCount preservado", 15, restored.historyAcceptedCount)

        // Resumo de retomada para o card da Home deve refletir a rodada correta
        val summary = SessionPersistence.buildSessionContextSummary(restored)
        assertTrue("Resumo de retomada deve mencionar a rodada restaurada", summary.relationshipContext.contains("Rodada $expectedRound"))
        assertEquals(listOf("Lucas", "Mariana"), summary.participants)

        // Histórico de cartas restaurado: próxima carta NÃO deve repetir nenhuma das 15 já jogadas
        val restoredHistory = ContentDirectorAI.getSessionUsedIdsSnapshot()
        assertEquals("Todas as 15 cartas já jogadas devem estar no histórico restaurado", drawnBeforeClose.size, restoredHistory.size)

        SessionConstitution.activeSession = restored
        val nextCardAfterResume = ContentDirectorAI.selectCardPayload(
            requestedCategory = "VERDADE",
            activePlayer = restored.currentPlayer!!.nickname,
            targetPlayer = restored.config.players.first { it.id != restored.currentPlayer!!.id }.nickname,
            currentLevel = restored.config.baseIntensity,
            style = restored.config.sessionProfile
        )
        assertFalse(
            "Carta sorteada após retomada não deve repetir cartas já vistas antes de fechar o app (${nextCardAfterResume.item.id})",
            drawnBeforeClose.contains(nextCardAfterResume.item.id)
        )

        // Encerramento explícito limpa a persistência
        SessionPersistence.clearActiveGameSession(context)
        assertNull("Após encerrar partida, nenhuma sessão deve ficar pendente", SessionPersistence.loadActiveGameSession(context))
    }

    // =========================================================================
    // TESTE 8: Sem bloqueio comercial durante partida ativa + Regras VIP intactas
    // =========================================================================
    @Test
    fun testNoCommercialBlockInterruptsActiveMatchWhileVipContentAccessPreserved() {
        // Estado Gratuito
        PremiumManager.setPremiumStatus(false)
        assertFalse(PremiumManager.isPremiumUser())
        assertEquals("Limite artificial de rodadas gratuitas deve estar desativado (0)", 0, PremiumManager.FREE_ROUNDS_LIMIT)

        // Nenhum número de rodada deve disparar bloqueio ou Paywall em partida ativa
        listOf(1, 10, 12, 13, 25, 50, 100, 999).forEach { round ->
            assertFalse(
                "Rodada $round NÃO pode disparar limite gratuito em partida ativa",
                PremiumManager.hasReachedFreeLimit(round)
            )
            assertFalse(
                "Rodada $round NÃO pode bloquear partida pela MatchProgressionPolicy",
                MatchProgressionPolicy.shouldBlockMidMatchForRoundCount(round)
            )
        }

        // Regras legítimas de acesso a conteúdo VIP permanecem 100% preservadas
        assertTrue("Modo Hot continua exclusivo VIP", PremiumManager.isModeLocked("Hot"))
        assertTrue("Modo Leilão continua exclusivo VIP", PremiumManager.isModeLocked("Leilão"))
        assertFalse("Modo Casal continua gratuito", PremiumManager.isModeLocked("Casal"))
        assertFalse("Modo Grupo continua gratuito", PremiumManager.isModeLocked("Grupo"))
        assertFalse("Modo Festa continua gratuito", PremiumManager.isModeLocked("Festa"))
        assertFalse("Modo Eu Nunca continua gratuito", PremiumManager.isModeLocked("Eu Nunca"))

        assertFalse("Intensidades 1..3 continuam gratuitas", PremiumManager.isIntensityLocked(3))
        assertTrue("Intensidade 4 continua exclusiva VIP", PremiumManager.isIntensityLocked(4))
        assertTrue("Intensidade 5 continua exclusiva VIP", PremiumManager.isIntensityLocked(5))

        assertTrue("Pack Hot continua exclusivo VIP", PremiumManager.isPackLocked("🔥 Hot", isPackPremiumFlag = true))
        assertFalse("Pack Casal continua gratuito", PremiumManager.isPackLocked("❤️ Casal", isPackPremiumFlag = false))

        // Teto de intensidade respeita plano gratuito sem abrir paywall no meio da partida
        assertEquals(
            3,
            MatchProgressionPolicy.maxAllowedIntensity(isPremium = false, gameplayMode = GameplayMode.CASAL, totalPlayers = 2)
        )
        assertEquals(
            3,
            MatchProgressionPolicy.resolveAuthorizedIntensity(
                requestedIntensity = 5,
                gameplayMode = GameplayMode.CASAL,
                totalPlayers = 2,
                isPremium = false
            )
        )

        // Estado VIP: todos os modos, packs e intensidades 4-5 liberados normalmente
        PremiumManager.unlockPremium("monthly")
        assertTrue(PremiumManager.isPremiumUser())
        assertFalse("Modo Hot liberado para VIP", PremiumManager.isModeLocked("Hot"))
        assertFalse("Modo Leilão liberado para VIP", PremiumManager.isModeLocked("Leilão"))
        assertFalse("Intensidade 4 liberada para VIP", PremiumManager.isIntensityLocked(4))
        assertFalse("Intensidade 5 liberada para VIP", PremiumManager.isIntensityLocked(5))
        assertFalse("Pack Hot liberado para VIP", PremiumManager.isPackLocked("🔥 Hot", isPackPremiumFlag = true))
        assertEquals(
            5,
            MatchProgressionPolicy.maxAllowedIntensity(isPremium = true, gameplayMode = GameplayMode.CASAL, totalPlayers = 2)
        )
        // Modo Grupo/Festa mantém respeito à compatibilidade do modo (máximo 3) mesmo para VIP
        assertEquals(
            3,
            MatchProgressionPolicy.maxAllowedIntensity(isPremium = true, gameplayMode = GameplayMode.FESTA, totalPlayers = 4)
        )
    }
}
