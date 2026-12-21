package com.example

import com.example.domain.CanonicalGameId
import com.example.domain.CanonicalPackId
import com.example.domain.GameIdentityContract
import com.example.domain.MatchNavigationContract
import com.example.domain.TruthOrDareModeId
import com.example.ui.gameengine.DesireAuctionMatchStats
import com.example.ui.gameengine.GameStats
import com.example.ui.gameengine.NeverHaveIEverMatchStats
import com.example.ui.gameengine.PlayerMatchStanding
import com.example.ui.gameengine.TruthOrDareMatchStats
import com.example.ui.screens.AuctionItemCard
import com.example.ui.screens.AuctionPlayer
import com.example.ui.screens.AuctionRarity
import com.example.ui.sharing.SocialShareManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes de domínio do Micro-Sprint 2.2.4 — Estatísticas Reais e Resumo Consistente.
 */
class MatchStatsSummarySprint224Test {

    // -------------------------------------------------------------------------
    // 1. Partida com zero ações: zero cartas, zero rodadas, zero XP, duração real, sem MVP nem conquistas
    // -------------------------------------------------------------------------
    @Test
    fun zeroActionsMatch_neverFabricatesCardsRoundsXpMvpDurationOrAchievements() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        session.markMatchStarted(nowMillis = 1_000_000L)

        val stats = GameStats(
            timePlayedSeconds = 18L,
            hasExplicitMetrics = true,
            roundsCompleted = 0,
            actionsCompleted = 0,
            primaryPositiveCount = 0,
            secondaryCount = 0,
            xpEarned = 0,
            truthOrDareStats = TruthOrDareMatchStats()
        )

        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = stats,
            fallbackContract = contract,
            nowMillis = 1_018_000L
        )

        assertEquals(0, summary.cardsPlayed)
        assertEquals(0, summary.roundsPlayed)
        assertEquals(0, summary.acceptedCount)
        assertEquals(0, summary.skippedCount)
        assertEquals(0, summary.xpEarned)
        assertEquals(0, summary.durationMinutes)
        assertEquals(18L, summary.durationSeconds)
        assertEquals("Menos de 1 min (18s)", summary.formattedDuration)
        assertNull(summary.mvpName)
        assertFalse(summary.isMvpTie)
        assertTrue(summary.tiedMvpNames.isEmpty())
        assertTrue(summary.playerStandings.isEmpty())
        assertTrue(summary.unlockedAchievements.isEmpty())
    }

    @Test
    fun durationFormatting_distinguishesZeroUnderOneMinuteOneMinuteAndPluralMinutes() {
        assertEquals("Menos de 1 min", GameIdentityContract.formatDurationLabel(0L))
        assertEquals("Menos de 1 min (42s)", GameIdentityContract.formatDurationLabel(42L))
        assertEquals("1 minuto", GameIdentityContract.formatDurationLabel(60L))
        assertEquals("1 minuto", GameIdentityContract.formatDurationLabel(119L))
        assertEquals("2 minutos", GameIdentityContract.formatDurationLabel(120L))
        assertEquals("14 minutos", GameIdentityContract.formatDurationLabel(840L))
    }

    // -------------------------------------------------------------------------
    // 2. Verdade ou Desafio: verdades, desafios, caos, recusas, XP real e duração real
    // -------------------------------------------------------------------------
    @Test
    fun truthOrDareSummary_preservesTruthsDaresChaosRefusalsRealXpAndDuration() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.FESTA,
            packId = CanonicalPackId.FESTA,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno", "Carla")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        val p2 = session.orderedPlayers()[2]

        session.markMatchStarted(nowMillis = 10_000L)
        session.scores[p0.id] = 45
        session.scores[p1.id] = 95
        session.scores[p2.id] = 30
        session.recordXpEarned(170)

        val stats = GameStats(
            timePlayedSeconds = 60L,
            wins = 4,
            hasExplicitMetrics = true,
            roundsCompleted = 2,
            actionsCompleted = 5,
            primaryPositiveCount = 4,
            secondaryCount = 1,
            xpEarned = 170,
            playerStandings = listOf(
                PlayerMatchStanding(p1.id, p1.nickname, 95, "95 pts · 2 aceitas · 0 recusas", 2, 0),
                PlayerMatchStanding(p0.id, p0.nickname, 45, "45 pts · 1 aceitas · 1 recusas", 1, 1),
                PlayerMatchStanding(p2.id, p2.nickname, 30, "30 pts · 1 aceitas · 0 recusas", 1, 0)
            ),
            truthOrDareStats = TruthOrDareMatchStats(
                truthsCompleted = 2,
                daresCompleted = 1,
                chaosCompleted = 1,
                acceptedCount = 4,
                refusedCount = 1
            )
        )

        val summary = GameIdentityContract.buildCompletedSummary(session, stats, contract)

        assertEquals(CanonicalGameId.TRUTH_OR_DARE, summary.gameId)
        assertEquals(TruthOrDareModeId.FESTA, summary.modeId)
        assertEquals(5, summary.cardsPlayed)
        assertEquals(2, summary.roundsPlayed)
        assertEquals(4, summary.acceptedCount)
        assertEquals(1, summary.skippedCount)
        assertEquals(170, summary.xpEarned)
        assertEquals(1, summary.durationMinutes)
        assertEquals("1 minuto", summary.formattedDuration)
        assertEquals("Bruno", summary.mvpName)
        assertFalse(summary.isMvpTie)
        assertEquals(2, summary.truthOrDareStats?.truthsCompleted)
        assertEquals(1, summary.truthOrDareStats?.daresCompleted)
        assertEquals(1, summary.truthOrDareStats?.chaosCompleted)
        assertEquals("ACEITAS", summary.primaryMetricLabel)
        assertEquals("RECUSADAS / PULADAS", summary.secondaryMetricLabel)
        assertTrue(summary.unlockedAchievements.any { it.title == "Sobrevivente do Caos" })
        assertFalse(summary.unlockedAchievements.any { it.title == "10 Ações Aceitas" })
    }

    // -------------------------------------------------------------------------
    // 3. MVP real, empate explícito e ausência de vencedor
    // -------------------------------------------------------------------------
    @Test
    fun mvpResolution_handlesClearWinnerTieAndNoWinnerExplicitly() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.GRUPO,
            packId = CanonicalPackId.AMIGOS,
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno", "Carla")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val players = session.orderedPlayers()

        // Caso A: Empate no topo entre Ana e Carla
        val tieStats = GameStats(
            timePlayedSeconds = 180L,
            hasExplicitMetrics = true,
            roundsCompleted = 2,
            actionsCompleted = 4,
            primaryPositiveCount = 4,
            secondaryCount = 0,
            xpEarned = 140,
            playerStandings = listOf(
                PlayerMatchStanding(players[0].id, "Ana", 60),
                PlayerMatchStanding(players[2].id, "Carla", 60),
                PlayerMatchStanding(players[1].id, "Bruno", 20)
            )
        )
        val tieSummary = GameIdentityContract.buildCompletedSummary(session, tieStats, contract)
        assertNull(tieSummary.mvpName)
        assertTrue(tieSummary.isMvpTie)
        assertEquals(listOf("Ana", "Carla"), tieSummary.tiedMvpNames)

        // Caso B: Ações concluídas apenas com recusas (pontuação 0 para todos) -> sem vencedor
        val zeroScoreStats = GameStats(
            timePlayedSeconds = 90L,
            hasExplicitMetrics = true,
            roundsCompleted = 1,
            actionsCompleted = 2,
            primaryPositiveCount = 0,
            secondaryCount = 2,
            xpEarned = 0,
            playerStandings = listOf(
                PlayerMatchStanding(players[0].id, "Ana", 0),
                PlayerMatchStanding(players[1].id, "Bruno", 0),
                PlayerMatchStanding(players[2].id, "Carla", 0)
            )
        )
        val noWinnerSummary = GameIdentityContract.buildCompletedSummary(session, zeroScoreStats, contract)
        assertNull(noWinnerSummary.mvpName)
        assertFalse(noWinnerSummary.isMvpTie)
        assertTrue(noWinnerSummary.tiedMvpNames.isEmpty())
    }

    // -------------------------------------------------------------------------
    // 4. Eu Nunca: Já fiz, Nunca fiz, doses e pulos separados + chaveamento por playerId
    // -------------------------------------------------------------------------
    @Test
    fun neverHaveIEverSummary_separatesConfessionsNeverDoneDrinksAndSkipsByPlayerId() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.NEVER_HAVE_I_EVER, null),
            authorizedIntensity = 3,
            participants = listOf("Alex", "Alex", "Bia") // Nickname repetido para provar chaveamento por playerId
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        val p2 = session.orderedPlayers()[2]

        session.neverHaveIEverConfessions[p0.id] = 1
        session.neverHaveIEverConfessions[p1.id] = 3
        session.neverHaveIEverConfessions[p2.id] = 0
        session.neverHaveIEverDrinks[p0.id] = 1
        session.neverHaveIEverDrinks[p1.id] = 3
        session.neverHaveIEverNeverDone[p2.id] = 2
        session.neverHaveIEverSkips[p0.id] = 1

        val stats = GameStats(
            timePlayedSeconds = 240L,
            wins = 4,
            hasExplicitMetrics = true,
            roundsCompleted = 3,
            actionsCompleted = 7,
            primaryPositiveCount = 4,
            secondaryCount = 1,
            xpEarned = 60,
            playerStandings = listOf(
                PlayerMatchStanding(p1.id, "Alex", 3, "3 confissões · 3 doses · 0 nunca · 0 pulos", 3, 0),
                PlayerMatchStanding(p0.id, "Alex", 1, "1 confissões · 1 doses · 0 nunca · 1 pulos", 1, 1),
                PlayerMatchStanding(p2.id, "Bia", 0, "0 confissões · 0 doses · 2 nunca · 0 pulos", 0, 0)
            ),
            neverHaveIEverStats = NeverHaveIEverMatchStats(
                confessionsCount = 4,
                neverDoneCount = 2,
                drinksCount = 4,
                skippedCount = 1
            )
        )

        val summary = GameIdentityContract.buildCompletedSummary(session, stats, contract)

        assertEquals(CanonicalGameId.NEVER_HAVE_I_EVER, summary.gameId)
        assertNull(summary.modeId)
        assertEquals(7, summary.cardsPlayed)
        assertEquals(3, summary.roundsPlayed)
        assertEquals(60, summary.xpEarned)
        assertEquals(4, summary.durationMinutes)
        assertEquals("4 minutos", summary.formattedDuration)
        assertEquals("CONFISSÕES (JÁ FIZ)", summary.primaryMetricLabel)
        assertEquals("NUNCA FIZ", summary.secondaryMetricLabel)
        assertEquals("PERGUNTAS", summary.cardsLabel)
        assertEquals(4, summary.neverHaveIEverStats?.confessionsCount)
        assertEquals(2, summary.neverHaveIEverStats?.neverDoneCount)
        assertEquals(4, summary.neverHaveIEverStats?.drinksCount)
        assertEquals(1, summary.neverHaveIEverStats?.skippedCount)
        assertEquals(p1.id, summary.playerStandings.first().playerId)
        assertEquals(3, summary.playerStandings.first().score)
        assertEquals("Alex", summary.mvpName)
        assertEquals("Mais Confissões", summary.mvpLabel)
    }

    // -------------------------------------------------------------------------
    // 5. Leilão de Desejos: arremates, blefes, moedas, itens e campeão por calculateTotalValue()
    // -------------------------------------------------------------------------
    @Test
    fun desireAuctionSummary_ranksChampionByCalculateTotalValueAndTracksLotsAndBluffs() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.DESIRE_AUCTION, null),
            authorizedIntensity = 3,
            participants = listOf("Rafael", "Camila")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]

        val epicCard = AuctionItemCard(
            id = "c_epic",
            title = "Desejo Épico",
            description = "Teste",
            rarity = AuctionRarity.EPICA, // baseValuePoints = 80
            level = 3
        )
        val playerRafael = AuctionPlayer(id = p0.id, nickname = "Rafael", avatarColor = "#FF4081", coins = 85)
        val playerCamila = AuctionPlayer(
            id = p1.id,
            nickname = "Camila",
            avatarColor = "#00E5FF",
            coins = 70,
            conqueredItems = mutableListOf(epicCard)
        )
        // Rafael: 85 pts (0 itens + 85 moedas após blefe); Camila: 80 + 70 = 150 pts
        assertEquals(85, playerRafael.calculateTotalValue())
        assertEquals(150, playerCamila.calculateTotalValue())

        val stats = GameStats(
            timePlayedSeconds = 305L,
            wins = 1,
            maxScore = 150,
            hasExplicitMetrics = true,
            roundsCompleted = 2,
            actionsCompleted = 2,
            primaryPositiveCount = 1,
            secondaryCount = 1,
            xpEarned = 120,
            playerStandings = listOf(
                PlayerMatchStanding(p1.id, "Camila", playerCamila.calculateTotalValue(), "150 pts · 1 itens · 70 moedas", 1, 0),
                PlayerMatchStanding(p0.id, "Rafael", playerRafael.calculateTotalValue(), "85 pts · 0 itens · 85 moedas", 0, 1)
            ),
            desireAuctionStats = DesireAuctionMatchStats(
                lotsWonCount = 1,
                bluffsForfeitedCount = 1,
                totalCoinsRemaining = 155,
                itemsConqueredTotal = 1
            )
        )

        val summary = GameIdentityContract.buildCompletedSummary(session, stats, contract)

        assertEquals(CanonicalGameId.DESIRE_AUCTION, summary.gameId)
        assertEquals("Camila", summary.mvpName)
        assertEquals("Campeão do Leilão", summary.mvpLabel)
        assertEquals("150 pts", summary.mvpScoreLabel)
        assertEquals(2, summary.cardsPlayed)
        assertEquals(2, summary.roundsPlayed)
        assertEquals(120, summary.xpEarned)
        assertEquals("5 minutos", summary.formattedDuration)
        assertEquals("ARREMATADOS", summary.primaryMetricLabel)
        assertEquals("BLEFES / DESISTÊNCIAS", summary.secondaryMetricLabel)
        assertEquals(1, summary.desireAuctionStats?.lotsWonCount)
        assertEquals(1, summary.desireAuctionStats?.bluffsForfeitedCount)
        assertEquals(155, summary.desireAuctionStats?.totalCoinsRemaining)
        assertEquals(1, summary.desireAuctionStats?.itemsConqueredTotal)
    }

    // -------------------------------------------------------------------------
    // 6. Compatibilidade retroativa com chamadas legadas de buildCompletedSummary()
    // -------------------------------------------------------------------------
    @Test
    fun legacyBuildCompletedSummaryCall_preservesRoundsPlayedAndDurationWithoutFakeXp() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        session.currentRound = 6
        session.historyAcceptedCount = 5
        session.historySkippedCount = 1

        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(wins = 6, timePlayedSeconds = 720),
            fallbackContract = contract
        )

        assertEquals(6, summary.roundsPlayed)
        assertEquals(6, summary.cardsPlayed)
        assertEquals(5, summary.acceptedCount)
        assertEquals(1, summary.skippedCount)
        assertEquals(12, summary.durationMinutes)
        assertEquals("12 minutos", summary.formattedDuration)
        assertEquals(0, summary.xpEarned)
    }

    // -------------------------------------------------------------------------
    // 7. Compartilhamento coerente nos três jogos (nunca skippedCount como Desafios Cumpridos)
    // -------------------------------------------------------------------------
    @Test
    fun socialShareText_usesGameSpecificRealMetricsAcrossAllThreeGames() {
        // Verdade ou Desafio: 2 verdades, 1 desafio, 3 recusadas -> jamais publicar "Desafios Cumpridos: 3"
        val todSummary = GameIdentityContract.buildCompletedSummary(
            session = GameIdentityContract.createSessionFromContract(
                MatchNavigationContract(CanonicalGameId.TRUTH_OR_DARE, TruthOrDareModeId.GRUPO, participants = listOf("Ana", "Bia"))
            ),
            stats = GameStats(
                timePlayedSeconds = 180L,
                hasExplicitMetrics = true,
                roundsCompleted = 3,
                actionsCompleted = 6,
                primaryPositiveCount = 3,
                secondaryCount = 3,
                xpEarned = 105,
                truthOrDareStats = TruthOrDareMatchStats(truthsCompleted = 2, daresCompleted = 1, chaosCompleted = 0, acceptedCount = 3, refusedCount = 3)
            )
        )
        val todShare = SocialShareManager.formatSessionSummaryText(todSummary)
        assertTrue(todShare.contains("Verdade ou Desafio — Grupo"))
        assertTrue(todShare.contains("3 minutos"))
        assertTrue(todShare.contains("ACEITAS: *3 concluídas*"))
        assertTrue(todShare.contains("RECUSADAS / PULADAS: *3 recusadas*"))
        assertTrue(todShare.contains("VERDADES: *2*"))
        assertTrue(todShare.contains("DESAFIOS: *1*"))
        assertFalse(todShare.contains("Desafios Cumpridos: *3*"))

        // Eu Nunca: confissões e doses nunca são chamadas de "Desafios" ou "ACEITAS"
        val nhieSummary = GameIdentityContract.buildCompletedSummary(
            session = GameIdentityContract.createSessionFromContract(
                MatchNavigationContract(CanonicalGameId.NEVER_HAVE_I_EVER, null, participants = listOf("Ana", "Bia"))
            ),
            stats = GameStats(
                timePlayedSeconds = 65L,
                hasExplicitMetrics = true,
                roundsCompleted = 2,
                actionsCompleted = 3,
                primaryPositiveCount = 2,
                secondaryCount = 0,
                xpEarned = 30,
                neverHaveIEverStats = NeverHaveIEverMatchStats(confessionsCount = 2, neverDoneCount = 1, drinksCount = 2, skippedCount = 0)
            )
        )
        val nhieShare = SocialShareManager.formatSessionSummaryText(nhieSummary)
        assertTrue(nhieShare.contains("Eu Nunca"))
        assertTrue(nhieShare.contains("1 minuto"))
        assertTrue(nhieShare.contains("CONFISSÕES (JÁ FIZ): *2 confissões*"))
        assertTrue(nhieShare.contains("NUNCA FIZ: *1 vez*"))
        assertTrue(nhieShare.contains("DOSES: *2 doses*"))
        assertFalse(nhieShare.contains("Desafios Cumpridos"))
        assertFalse(nhieShare.contains("ACEITAS"))

        // Leilão de Desejos: arremates e blefes nunca são chamados de "Respostas aceitas" ou "Verdades"
        val auctionSummary = GameIdentityContract.buildCompletedSummary(
            session = GameIdentityContract.createSessionFromContract(
                MatchNavigationContract(CanonicalGameId.DESIRE_AUCTION, null, participants = listOf("Ana", "Bia"))
            ),
            stats = GameStats(
                timePlayedSeconds = 35L,
                hasExplicitMetrics = true,
                roundsCompleted = 2,
                actionsCompleted = 2,
                primaryPositiveCount = 1,
                secondaryCount = 1,
                xpEarned = 80,
                desireAuctionStats = DesireAuctionMatchStats(lotsWonCount = 1, bluffsForfeitedCount = 1, totalCoinsRemaining = 160, itemsConqueredTotal = 1)
            )
        )
        val auctionShare = SocialShareManager.formatSessionSummaryText(auctionSummary)
        assertTrue(auctionShare.contains("Leilão de Desejos"))
        assertTrue(auctionShare.contains("Menos de 1 min (35s)"))
        assertTrue(auctionShare.contains("ARREMATADOS: *1 lote*"))
        assertTrue(auctionShare.contains("BLEFES / DESISTÊNCIAS: *1 blefe*"))
        assertTrue(auctionShare.contains("MOEDAS RESTANTES: *160 moedas*"))
        assertFalse(auctionShare.contains("Verdades"))
        assertFalse(auctionShare.contains("ACEITAS"))
    }

    // -------------------------------------------------------------------------
    // 8. Regressão 2.2.4: sessões legadas com scores positivos e XP zero jamais inferem XP de scores
    // -------------------------------------------------------------------------
    @Test
    fun legacyNeverHaveIEverSession_withPositiveScoresAndZeroXp_neverInfersXpFromScoresInSummaryOrShare() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.NEVER_HAVE_I_EVER,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.NEVER_HAVE_I_EVER, null),
            authorizedIntensity = 2,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        // syncNhieStatsToSession grava confissões em scores; sem XP registrado, XP deve ser 0
        session.scores[p0.id] = 4
        session.scores[p1.id] = 2
        session.neverHaveIEverConfessions[p0.id] = 4
        session.neverHaveIEverConfessions[p1.id] = 2
        session.neverHaveIEverDrinks[p0.id] = 4
        session.neverHaveIEverDrinks[p1.id] = 2
        session.historyAcceptedCount = 6
        session.completedRoundsCount = 3
        session.sessionXpEarned = 0

        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(timePlayedSeconds = 125L, hasExplicitMetrics = false, xpEarned = 0),
            fallbackContract = contract
        )

        assertEquals("Scores de confissões no Eu Nunca não podem virar XP", 0, summary.xpEarned)
        assertEquals("Ana", summary.mvpName)
        assertEquals(6, summary.cardsPlayed)

        val sharedText = SocialShareManager.formatSessionSummaryText(summary)
        assertTrue(sharedText.contains("⭐ XP da Partida: *+0 XP*"))
        assertFalse(sharedText.contains("+6 XP"))

        // Quando sessionXpEarned for efetivamente registrado, deve refletir o valor real
        session.recordXpEarned(45)
        val summaryWithSessionXp = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(timePlayedSeconds = 125L, hasExplicitMetrics = false, xpEarned = 0),
            fallbackContract = contract
        )
        assertEquals(45, summaryWithSessionXp.xpEarned)
        assertTrue(SocialShareManager.formatSessionSummaryText(summaryWithSessionXp).contains("⭐ XP da Partida: *+45 XP*"))
    }

    @Test
    fun legacyDesireAuctionSession_withPositiveScoresAndZeroXp_neverInfersXpFromScoresInSummaryOrShare() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.DESIRE_AUCTION,
            modeId = null,
            packId = GameIdentityContract.defaultPackIdFor(CanonicalGameId.DESIRE_AUCTION, null),
            authorizedIntensity = 3,
            participants = listOf("Rafael", "Camila")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        // syncAuctionStatsToSession grava valor total (itens + moedas) em scores; jamais pode virar XP
        session.scores[p0.id] = 85
        session.scores[p1.id] = 150
        session.auctionLotsWon[p1.id] = 1
        session.auctionCoinsRemaining[p0.id] = 85
        session.auctionCoinsRemaining[p1.id] = 70
        session.historyAcceptedCount = 1
        session.completedRoundsCount = 1
        session.sessionXpEarned = 0

        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(timePlayedSeconds = 240L, hasExplicitMetrics = false, xpEarned = 0),
            fallbackContract = contract
        )

        assertEquals("Pontuação patrimonial do Leilão (85 + 150 = 235) não pode virar XP", 0, summary.xpEarned)
        assertEquals("Camila", summary.mvpName)
        assertEquals("150 pts", summary.mvpScoreLabel)

        val sharedText = SocialShareManager.formatSessionSummaryText(summary)
        assertTrue(sharedText.contains("⭐ XP da Partida: *+0 XP*"))
        assertFalse(sharedText.contains("+235 XP"))

        // Quando stats.xpEarned for explicitamente informado em chamada legada, respeita o valor real
        val summaryWithStatsXp = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(timePlayedSeconds = 240L, hasExplicitMetrics = false, xpEarned = 90),
            fallbackContract = contract
        )
        assertEquals(90, summaryWithStatsXp.xpEarned)
        assertTrue(SocialShareManager.formatSessionSummaryText(summaryWithStatsXp).contains("⭐ XP da Partida: *+90 XP*"))
    }

    @Test
    fun legacyTruthOrDareSession_withPositiveScoresAndZeroXp_neverInfersXpFromScoresInSummaryOrShare() {
        val contract = MatchNavigationContract(
            gameId = CanonicalGameId.TRUTH_OR_DARE,
            modeId = TruthOrDareModeId.CASAL,
            packId = CanonicalPackId.CASAL,
            authorizedIntensity = 3,
            participants = listOf("Ana", "Bruno")
        )
        val session = GameIdentityContract.createSessionFromContract(contract, isPremium = true)
        val p0 = session.orderedPlayers()[0]
        val p1 = session.orderedPlayers()[1]
        session.scores[p0.id] = 120
        session.scores[p1.id] = 60
        session.historyAcceptedCount = 2
        session.completedRoundsCount = 1
        session.sessionXpEarned = 0

        val summary = GameIdentityContract.buildCompletedSummary(
            session = session,
            stats = GameStats(timePlayedSeconds = 180L, hasExplicitMetrics = false, xpEarned = 0),
            fallbackContract = contract
        )

        assertEquals("Scores em sessão legada sem XP registrado não podem ser convertidos em XP", 0, summary.xpEarned)
        val sharedText = SocialShareManager.formatSessionSummaryText(summary)
        assertTrue(sharedText.contains("⭐ XP da Partida: *+0 XP*"))
        assertFalse(sharedText.contains("+180 XP"))
    }
}
