package com.example

import com.example.domain.ExperienceJourneyEngine
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.MiniChallengeLibrary
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.UniversalContentLibrary
import com.example.ui.screens.ChaosEventSystem
import com.example.ui.screens.DEFAULT_AUCTION_CARDS
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.DynamicPromptEngine
import com.example.ui.screens.PunishmentSystem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * MICRO-SPRINT 2.0 — Suíte Obrigatória de Integridade do Conteúdo e Motor de Distribuição.
 *
 * Cobre integralmente os 8 critérios obrigatórios:
 * 1. Apresentação exata da carta conforme cadastrada.
 * 2. Direcionamento de nome somente quando previsto pela estrutura, sem contaminar o texto.
 * 3. Ausência de prefixos automáticos indevidos ("É verdade que...").
 * 4. Ausência de colisões de IDs + inventário real e detecção de semelhantes (sem exclusão).
 * 5. Sorteio sem repetição ao longo de todo o pool compatível.
 * 6. Reinício de rodada/partida preservando histórico entre partidas.
 * 7. Filtros por jogo, modo, família e intensidade.
 * 8. Reembaralhamento e reutilização após esgotamento do pool sem repetição imediata.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContentDistributionSprint2Test {

    @Before
    fun setUp() {
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ExperienceDirectorAI.resetDirector(3f)
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
        DesireAuctionDeck.clearAllHistory()
        MiniChallengeLibrary.clearAllHistory()
        PunishmentSystem.resetHistory()
        ChaosEventSystem.resetHistory()
    }

    @After
    fun tearDown() {
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
        DesireAuctionDeck.clearAllHistory()
        MiniChallengeLibrary.clearAllHistory()
        PunishmentSystem.resetHistory()
        ChaosEventSystem.resetHistory()
    }

    private fun setupSession(
        mode: GameplayMode,
        level: Int,
        packIds: List<String> = emptyList(),
        players: List<PlayerConfig> = when (mode) {
            GameplayMode.CASAL -> listOf(
                PlayerConfig("1", "Lucas", "Lucas", "Masculino", "c1", "Jogador", "#FF4081"),
                PlayerConfig("2", "Mariana", "Mariana", "Feminino", "c1", "Jogador", "#00E5FF")
            )
            else -> listOf(
                PlayerConfig("1", "Lucas", "Lucas", "Masculino", null, "Jogador", "#FF4081"),
                PlayerConfig("2", "Mariana", "Mariana", "Feminino", null, "Jogador", "#00E5FF"),
                PlayerConfig("3", "Rafael", "Rafael", "Masculino", null, "Jogador", "#FFB300"),
                PlayerConfig("4", "Camila", "Camila", "Feminino", null, "Jogador", "#9C27B0")
            )
        }
    ) {
        val session = GameSession(
            gameId = "sprint2_${mode.name}_L$level",
            config = GameSessionConfig(
                players = players,
                playerOrder = players.map { it.id },
                whoStarts = players.first().id,
                rounds = 20,
                gameplayMode = mode,
                sessionProfile = "Equilibrado",
                baseIntensity = level,
                activePackIds = packIds
            ),
            currentRound = 1,
            activeTurnIndex = 0
        )
        SessionConstitution.activeSession = session
        ExperiencePackManager.syncActivePacks(packIds)
    }

    // =========================================================================
    // TESTE 1: Zero colisões de ID + Inventário Real & Detecção de Semelhantes
    // =========================================================================
    @Test
    fun testZeroIdCollisionsAndExactInventoryAudit() {
        val allItems = UniversalContentLibrary.getAllItems()
        val directorItems = ContentDirectorAI.getLibrarySnapshot()

        // 1. Nenhuma colisão de ID registrada na inicialização
        assertEquals(
            "Colisões de ID detectadas em UniversalContentLibrary!",
            0,
            UniversalContentLibrary.duplicateIdCollisionsCount
        )
        assertEquals(
            "Todos os IDs em UniversalContentLibrary devem ser únicos",
            allItems.size,
            allItems.map { it.id }.toSet().size
        )
        assertEquals(
            "ContentDirectorAI deve carregar 100% dos itens registrados em UniversalContentLibrary",
            allItems.size,
            directorItems.size
        )
        assertEquals(
            "Nenhuma carta válida deve ser perdida no registro",
            UniversalContentLibrary.totalDeclaredRegistrations,
            allItems.size + UniversalContentLibrary.duplicateExactTextCount
        )

        // 2. Verificar duplicações exatas de texto após normalização
        val textGroups = allItems.groupBy {
            it.textTemplate.replace(Regex("\\s+"), " ").trim().lowercase()
        }
        val exactTextDupes = textGroups.filter { it.value.size > 1 }
        assertEquals(
            "Não deve haver textos duplicados exatos no registro ativo",
            0,
            exactTextDupes.size
        )

        // 3. Classificar conteúdos semelhantes (Jaccard >= 0.55) SEM excluir cartas válidas
        val stopWords = setOf(
            "de", "da", "do", "das", "dos", "a", "o", "as", "os", "e", "em", "no", "na",
            "um", "uma", "para", "com", "por", "que", "se", "ou", "seu", "sua", "mais",
            "qual", "foi", "já", "eu", "nunca", "você", "voce", "player", "target"
        )
        fun tokenize(text: String): Set<String> = text
            .lowercase()
            .replace(Regex("[^a-zà-ú0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 3 && it !in stopWords }
            .toSet()

        val tokenized = allItems.map { it to tokenize(it.textTemplate) }
        val nearDuplicates = mutableListOf<Triple<String, String, Double>>()
        for (i in tokenized.indices) {
            val (itemA, tokensA) = tokenized[i]
            if (tokensA.size < 3) continue
            for (j in i + 1 until tokenized.size) {
                val (itemB, tokensB) = tokenized[j]
                if (tokensB.size < 3) continue
                val inter = tokensA.intersect(tokensB).size
                if (inter == 0) continue
                val union = tokensA.union(tokensB).size
                val jaccard = inter.toDouble() / union.toDouble()
                if (jaccard >= 0.55) {
                    nearDuplicates.add(Triple(itemA.id, itemB.id, jaccard))
                }
            }
        }

        // 4. Impressão de auditoria real (para relatório técnico sem números fabricados)
        println("=== SPRINT 2.0 INVENTORY AUDIT ===")
        println("TOTAL_DECLARED=${UniversalContentLibrary.totalDeclaredRegistrations}")
        println("TOTAL_REGISTERED_UNIQUE_IDS=${allItems.size}")
        println("ID_COLLISIONS=${UniversalContentLibrary.duplicateIdCollisionsCount}")
        println("EXACT_TEXT_DUPLICATES_SKIPPED=${UniversalContentLibrary.duplicateExactTextCount}")
        println("NEAR_DUPLICATE_PAIRS_GE_055=${nearDuplicates.size}")
        nearDuplicates.sortedByDescending { it.third }.forEach { (a, b, sim) ->
            val tA = allItems.first { it.id == a }.textTemplate.take(70)
            val tB = allItems.first { it.id == b }.textTemplate.take(70)
            println("  SIMILAR [${"%.2f".format(sim)}]: $a ('$tA') <-> $b ('$tB')")
        }

        val byCategory = allItems.groupingBy { it.categoria }.eachCount().toSortedMap()
        println("BY_CATEGORY=$byCategory")
        val byIntensity = allItems.groupingBy { it.nivelIntensidade }.eachCount().toSortedMap()
        println("BY_INTENSITY=$byIntensity")

        // Contagem real utilizável por modo e intensidade (VERDADE, DESAFIO, CAOS, EU_NUNCA)
        fun countUsable(mode: String, family: String, maxLvl: Int): Int {
            return directorItems.count { item ->
                val modeOk = when (mode) {
                    "CASAL" -> item.isCasal && !ContentDirectorAI.hasGroupReference(item)
                    "GRUPO" -> item.isGrupo
                    "FESTA" -> item.isFesta && item.isGrupo
                    else -> true
                }
                val famOk = when (family) {
                    "VERDADE" -> item.category in setOf("Pergunta", "Você Prefere")
                    "DESAFIO" -> item.category in setOf("Desafio", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Mini-Game", "MiniGame")
                    "CAOS" -> item.category in setOf("Evento", "Mini Evento", "Carta Especial", "Castigo", "Punição", "Power-Up", "Recompensa", "Desafio", "Ação Física", "Ação Sensual", "Ação Adulta")
                    "EU_NUNCA" -> item.category == "Eu Nunca"
                    else -> true
                }
                val rawLvl = (item.minIntensity + 0.5f).toInt().coerceAtLeast(1)
                val safetyOk = !(item.category == "Ação Sensual" && maxLvl < 3) && !(item.category == "Ação Adulta" && maxLvl < 4)
                modeOk && famOk && rawLvl <= maxLvl && safetyOk
            }
        }

        for (mode in listOf("CASAL", "GRUPO", "FESTA")) {
            for (fam in listOf("VERDADE", "DESAFIO", "CAOS", "EU_NUNCA")) {
                val counts = (1..5).joinToString(",") { lvl -> "L$lvl=${countUsable(mode, fam, lvl)}" }
                println("USABLE[$mode][$fam]: $counts")
            }
        }
        println("STANDALONE_AUCTION_TOTAL=${DEFAULT_AUCTION_CARDS.size}")
        println("STANDALONE_MINI_CHALLENGES=${MiniChallengeLibrary.challenges.size}")
        println("=== END SPRINT 2.0 INVENTORY AUDIT ===")

        assertTrue("Biblioteca principal deve possuir ao menos 500 itens únicos", allItems.size >= 500)
    }

    // =========================================================================
    // TESTE 2: Apresentação Exata da Carta & Ausência de Prefixos Indevidos
    // =========================================================================
    @Test
    fun testExactCardPresentationWithoutUnwantedAutoPrefix() {
        setupSession(GameplayMode.CASAL, level = 2)

        // Registrar cartas controladas em nível 2 para testar preservação integral
        val truthWithoutPlaceholder = ContentDirectorAI.SmartContentItem(
            id = "TEST_TRUTH_NO_PLACEHOLDER",
            textTemplate = "Qual foi a maior loucura que você já fez por amor?",
            category = "Pergunta",
            minIntensity = 1.5f,
            maxIntensity = 2.5f,
            isCasal = true,
            isGrupo = true,
            isFesta = true
        )
        val truthWithPlaceholder = ContentDirectorAI.SmartContentItem(
            id = "TEST_TRUTH_WITH_PLACEHOLDER",
            textTemplate = "[PLAYER], qual segredo você nunca contou em voz alta?",
            category = "Pergunta",
            minIntensity = 1.5f,
            maxIntensity = 2.5f,
            isCasal = true,
            isGrupo = true,
            isFesta = true
        )
        val dareImperative = ContentDirectorAI.SmartContentItem(
            id = "TEST_DARE_IMPERATIVE",
            textTemplate = "Olhe nos olhos de [TARGET] por 20 segundos em silêncio absoluto.",
            category = "Ação Romântica",
            minIntensity = 1.5f,
            maxIntensity = 2.5f,
            isCasal = true,
            isGrupo = false,
            isFesta = false
        )

        // Validar em 100 sorteios reais da biblioteca que "é verdade que" NUNCA é injetado artificialmente
        repeat(60) {
            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = "VERDADE",
                activePlayer = "Lucas",
                targetPlayer = "Mariana",
                currentLevel = 3
            )
            if (!payload.rawTemplate.contains("é verdade que", ignoreCase = true)) {
                assertFalse(
                    "Prefixo automático indevido 'é verdade que' foi injetado na carta ${payload.item.id}: ${payload.cardText}",
                    payload.cardText.contains("é verdade que", ignoreCase = true)
                )
            }
            // Se o template original não tem placeholder de jogador, o nome do jogador NÃO pode ser prefixado
            val hadPlaceholder = payload.playerTargetedInTemplate
            if (!hadPlaceholder) {
                assertFalse(
                    "Nome do jogador contaminou texto sem placeholder (${payload.item.id}): ${payload.cardText}",
                    payload.cardText.startsWith("Lucas,", ignoreCase = true)
                )
            }
        }

        // Validar em 60 sorteios reais de DESAFIO que nenhum desafio imperativo vira pergunta
        repeat(60) {
            val payload = ContentDirectorAI.selectCardPayload(
                requestedCategory = "DESAFIO",
                activePlayer = "Lucas",
                targetPlayer = "Mariana",
                currentLevel = 4
            )
            if (!payload.rawTemplate.trim().endsWith("?")) {
                assertFalse(
                    "Desafio imperativo foi transformado em pergunta (${payload.item.id}): ${payload.cardText}",
                    payload.cardText.trim().endsWith("?")
                )
            }
            assertFalse(
                "Desafio recebeu prefixo 'é verdade que' (${payload.item.id}): ${payload.cardText}",
                payload.cardText.contains("é verdade que", ignoreCase = true)
            )
        }

        // Validar via registro isolado: cartas exatas com e sem placeholder
        ContentDirectorAI.registerContent(truthWithoutPlaceholder)
        ContentDirectorAI.registerContent(truthWithPlaceholder)
        ContentDirectorAI.registerContent(dareImperative)

        // Consumir até encontrar as cartas de teste e checar texto exato
        ContentDirectorAI.clearAllHistory()
        var foundNoPh: ContentDirectorAI.SelectedCardPayload? = null
        var foundWithPh: ContentDirectorAI.SelectedCardPayload? = null
        val totalTruthPool = ContentDirectorAI.getLibrarySnapshot().count {
            it.isCasal && !ContentDirectorAI.hasGroupReference(it) &&
                it.category in setOf("Pergunta", "Você Prefere") &&
                (it.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 2
        }
        repeat(totalTruthPool) {
            val p = ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 2)
            if (p.item.id == truthWithoutPlaceholder.id) foundNoPh = p
            if (p.item.id == truthWithPlaceholder.id) foundWithPh = p
        }

        assertEquals(
            "Carta sem placeholder deve preservar redação 100% literal",
            "Qual foi a maior loucura que você já fez por amor?",
            foundNoPh?.cardText
        )
        assertEquals(false, foundNoPh?.playerTargetedInTemplate)
        assertEquals("Lucas", foundNoPh?.activePlayer)
        assertEquals("VERDADE", foundNoPh?.family)
        assertEquals("Casal", foundNoPh?.mode)
        assertEquals(2, foundNoPh?.intensity)

        assertEquals(
            "Carta com [PLAYER] deve interpolar o nome exatamente na posição prevista",
            "Lucas, qual segredo você nunca contou em voz alta?",
            foundWithPh?.cardText
        )
        assertEquals(true, foundWithPh?.playerTargetedInTemplate)
    }

    // =========================================================================
    // TESTE 3: Metadados Separados no DynamicPromptEngine
    // =========================================================================
    @Test
    fun testPlayerTargetingAndMetadataSeparationInDynamicPromptEngine() {
        setupSession(
            mode = GameplayMode.CASAL,
            level = 3,
            players = listOf(
                PlayerConfig("1", "Ana", "Ana", "Feminino", "c1", "Jogador", "#FF4081", physicalPreference = "🟪"),
                PlayerConfig("2", "Bruno", "Bruno", "Masculino", "c1", "Jogador", "#00E5FF", physicalPreference = "🟪")
            )
        )

        val truthPayload = DynamicPromptEngine.generateTruthPayload("Equilibrado", 3, "Ana", "Bruno")
        assertEquals("Ana", truthPayload.activePlayer)
        assertEquals("Bruno", truthPayload.targetPlayer)
        assertEquals("VERDADE", truthPayload.family)
        assertEquals("Casal", truthPayload.mode)
        assertEquals(3, truthPayload.intensity)
        assertTrue(truthPayload.category in setOf("Pergunta", "Você Prefere"))
        assertFalse(truthPayload.cardText.contains("[PLAYER]"))
        assertFalse(truthPayload.cardText.contains("[TARGET]"))

        val darePayload = DynamicPromptEngine.generateDarePayload("Equilibrado", 3, "Ana", "Bruno")
        assertEquals("Ana", darePayload.activePlayer)
        assertEquals("Bruno", darePayload.targetPlayer)
        assertEquals("DESAFIO", darePayload.family)
        assertEquals("Casal", darePayload.mode)
        assertEquals(3, darePayload.intensity)
        assertFalse(darePayload.cardText.contains("[PLAYER]"))
        assertFalse(darePayload.cardText.contains("[TARGET]"))
    }

    // =========================================================================
    // TESTE 4: Sorteio Sem Repetição ao Longo de Todo o Pool Compatível
    // =========================================================================
    @Test
    fun testNoRepetitionAcrossEntireCompatiblePoolInSingleMatch() {
        // Caso A: Modo Grupo, Nível 1, VERDADE
        setupSession(GameplayMode.CASUAL, level = 1)
        val groupL1TruthPool = ContentDirectorAI.getLibrarySnapshot().filter { item ->
            item.isGrupo &&
                item.category in setOf("Pergunta", "Você Prefere") &&
                (item.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 1
        }
        assertTrue("Pool Grupo L1 VERDADE deve ter cartas suficientes", groupL1TruthPool.size >= 10)

        val drawnTruthIds = mutableListOf<String>()
        repeat(groupL1TruthPool.size) {
            val payload = ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 1)
            drawnTruthIds.add(payload.item.id)
        }
        assertEquals(
            "Nenhuma carta pode se repetir antes de esgotar o pool Grupo L1 VERDADE (${groupL1TruthPool.size})",
            groupL1TruthPool.size,
            drawnTruthIds.toSet().size
        )
        assertEquals(0, ContentDirectorAI.cycleReshuffleCount)

        // Caso B: Modo Casal, Nível 5, DESAFIO (deve percorrer todos os desafios compatíveis sem repetir)
        ContentDirectorAI.clearAllHistory()
        setupSession(GameplayMode.CASAL, level = 5)
        val coupleL5DarePool = ContentDirectorAI.getLibrarySnapshot().filter { item ->
            item.isCasal &&
                !ContentDirectorAI.hasGroupReference(item) &&
                item.category in setOf("Desafio", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta", "Mini-Game", "MiniGame") &&
                (item.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 5
        }
        assertTrue("Pool Casal L5 DESAFIO deve ser amplo", coupleL5DarePool.size >= 150)

        val drawnDareIds = mutableListOf<String>()
        repeat(coupleL5DarePool.size) {
            val payload = ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = 5)
            drawnDareIds.add(payload.item.id)
        }
        assertEquals(
            "Nenhuma carta pode se repetir antes de esgotar o pool Casal L5 DESAFIO (${coupleL5DarePool.size})",
            coupleL5DarePool.size,
            drawnDareIds.toSet().size
        )
        assertEquals(0, ContentDirectorAI.cycleReshuffleCount)

        // Caso C: Eu Nunca (biblioteca universal + curadoria)
        ContentDirectorAI.clearAllHistory()
        val nhieLibrary = UniversalContentLibrary.getNeverHaveIEverItems(
            maxIntensity = 5,
            isCouple = true,
            isGroup = false,
            isParty = false
        )
        assertTrue("Eu Nunca deve puxar toda a biblioteca compatível (> 15 cartas)", nhieLibrary.size >= 20)
        val drawnNhieIds = mutableListOf<String>()
        repeat(nhieLibrary.size) {
            val (id, _) = ContentDirectorAI.selectNeverHaveIEverCard(
                maxIntensity = 5,
                isCouple = true,
                isGroup = false,
                isParty = false
            )
            drawnNhieIds.add(id)
        }
        assertEquals(
            "Eu Nunca não pode repetir antes de esgotar todas as ${nhieLibrary.size} cartas",
            nhieLibrary.size,
            drawnNhieIds.toSet().size
        )

        // Caso D: Leilão de Desejos (DesireAuctionDeck)
        val auctionL3Pool = DEFAULT_AUCTION_CARDS.filter { it.level <= 3 }
        val drawnAuctionIds = (1..auctionL3Pool.size).map { DesireAuctionDeck.drawNextCard(3).id }
        assertEquals(auctionL3Pool.size, drawnAuctionIds.toSet().size)
        assertEquals(0, DesireAuctionDeck.reshuffleCount)

        // Caso E: MiniChallengeLibrary
        val miniTotal = MiniChallengeLibrary.challenges.size
        val drawnMiniIds = (1..miniTotal).map { MiniChallengeLibrary.getRandomChallenge().id }
        assertEquals(miniTotal, drawnMiniIds.toSet().size)
        assertEquals(0, MiniChallengeLibrary.reshuffleCount)
    }

    // =========================================================================
    // TESTE 5: Reembaralhamento e Reutilização Após Esgotamento do Pool
    // =========================================================================
    @Test
    fun testExhaustionReshufflesCleanlyWithoutImmediateBackToBackRepeat() {
        setupSession(GameplayMode.FESTA, level = 1)
        val poolSize = ContentDirectorAI.getLibrarySnapshot().count { item ->
            item.isFesta && item.isGrupo &&
                item.category in setOf("Pergunta", "Você Prefere") &&
                (item.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 1
        }
        assertTrue("Pool Festa L1 VERDADE deve ter ao menos 5 cartas", poolSize >= 5)

        val cycle1 = (1..poolSize).map {
            ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 1).item.id
        }
        assertEquals(poolSize, cycle1.toSet().size)
        assertEquals(0, ContentDirectorAI.cycleReshuffleCount)

        // Próximo sorteio deve esgotar o ciclo 1, reembaralhar e NÃO repetir imediatamente a última carta
        val firstOfCycle2 = ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 1).item.id
        assertEquals(1, ContentDirectorAI.cycleReshuffleCount)
        assertNotEquals(
            "Primeira carta do novo ciclo não pode repetir imediatamente a última carta do ciclo anterior",
            cycle1.last(),
            firstOfCycle2
        )

        // Completar o ciclo 2 inteiro sem repetições internas
        val restOfCycle2 = (2..poolSize).map {
            ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 1).item.id
        }
        val fullCycle2 = listOf(firstOfCycle2) + restOfCycle2
        assertEquals(poolSize, fullCycle2.toSet().size)

        // Validar também no DesireAuctionDeck (pool nível 1 dinâmico)
        val auctionL1Size = DEFAULT_AUCTION_CARDS.count { it.level <= 1 }
        val aCycle1 = (1..auctionL1Size).map { DesireAuctionDeck.drawNextCard(1).id }
        assertEquals(auctionL1Size, aCycle1.toSet().size)
        val aFirstCycle2 = DesireAuctionDeck.drawNextCard(1).id
        assertEquals(1, DesireAuctionDeck.reshuffleCount)
        assertNotEquals(aCycle1.last(), aFirstCycle2)

        // Validar também no MiniChallengeLibrary
        val mTotal = MiniChallengeLibrary.challenges.size
        val mCycle1 = (1..mTotal).map { MiniChallengeLibrary.getRandomChallenge().id }
        val mFirstCycle2 = MiniChallengeLibrary.getRandomChallenge().id
        assertEquals(1, MiniChallengeLibrary.reshuffleCount)
        assertNotEquals(mCycle1.last(), mFirstCycle2)
    }

    // =========================================================================
    // TESTE 6: Reinício de Rodada/Partida Preserva Histórico Entre Partidas
    // =========================================================================
    @Test
    fun testMatchRestartPreservesCrossMatchHistory() {
        setupSession(GameplayMode.CASAL, level = 2)
        val poolSize = ContentDirectorAI.getLibrarySnapshot().count { item ->
            item.isCasal && !ContentDirectorAI.hasGroupReference(item) &&
                item.category in setOf("Pergunta", "Você Prefere") &&
                (item.minIntensity + 0.5f).toInt().coerceAtLeast(1) <= 2
        }
        assertTrue("Pool Casal L2 VERDADE deve ter ao menos 12 cartas", poolSize >= 12)

        // Partida 1 sorteia 8 cartas
        val match1Count = 8
        val match1Ids = (1..match1Count).map {
            ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 2).item.id
        }.toSet()
        assertEquals(match1Count, match1Ids.size)

        // Simula fim de partida / reinício de rodada
        ContentDirectorAI.resetDirector()
        assertTrue(
            "Histórico entre partidas deve ser preservado após resetDirector()",
            ContentDirectorAI.getCrossMatchHistorySnapshot().containsAll(match1Ids)
        )

        // Partida 2 sorteia as (poolSize - match1Count) cartas restantes -> 0 sobreposição com Partida 1!
        val remainingCount = poolSize - match1Count
        val match2Ids = (1..remainingCount).map {
            ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 2).item.id
        }.toSet()
        assertEquals(remainingCount, match2Ids.size)
        assertTrue(
            "Partida 2 repetiu cartas da Partida 1 antes de esgotar cartas inéditas! Interseção: ${match1Ids.intersect(match2Ids)}",
            match1Ids.intersect(match2Ids).isEmpty()
        )

        // Validar também preservação no DesireAuctionDeck entre reinícios
        val auctionM1 = (1..4).map { DesireAuctionDeck.drawNextCard(2).id }.toSet() // L2 pool has 8 cards
        DesireAuctionDeck.resetSessionCycle()
        val auctionM2 = (1..4).map { DesireAuctionDeck.drawNextCard(2).id }.toSet()
        assertTrue(
            "Leilão deve priorizar cartas inéditas na nova partida antes de repetir",
            auctionM1.intersect(auctionM2).isEmpty()
        )
    }

    // =========================================================================
    // TESTE 7: Filtros Precisos por Jogo, Modo, Família, Pack e Intensidade
    // =========================================================================
    @Test
    fun testStrictFilteringByGameModeFamilyPackAndIntensity() {
        // 7A. Modo Casal + Nível 1: zero cartas de grupo/coletivas e zero sensuais/adultas
        setupSession(GameplayMode.CASAL, level = 1, packIds = listOf("pack_classico"))
        repeat(25) {
            val t = ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 1)
            assertTrue("Casal L1 VERDADE deve ser compatível com casal: ${t.item.id}", t.item.isCasal)
            assertFalse("Casal não pode receber carta coletiva: ${t.item.id}", ContentDirectorAI.hasGroupReference(t.item))
            assertTrue("Intensidade excedida: ${t.item.id}", (t.item.minIntensity + 0.5f).toInt() <= 1)

            val d = ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = 1)
            assertTrue("Casal L1 DESAFIO deve ser compatível com casal: ${d.item.id}", d.item.isCasal)
            assertFalse("Casal não pode receber carta coletiva: ${d.item.id}", ContentDirectorAI.hasGroupReference(d.item))
            assertNotEquals("Ação Sensual", d.item.category)
            assertNotEquals("Ação Adulta", d.item.category)
        }

        // 7B. Modo Grupo + pack_amigos: zero vazamento de cartas casal-only (BatchPackExtremeDares/Truths)
        ContentDirectorAI.clearAllHistory()
        setupSession(GameplayMode.CASUAL, level = 5, packIds = listOf("pack_amigos"))
        repeat(40) {
            val d = ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = 5)
            assertTrue("Modo Grupo não pode sortear carta exclusiva de casal (${d.item.id})", d.item.isGrupo)
            assertFalse("Extreme Dare exclusivo de casal vazou para Grupo: ${d.item.id}", d.item.id.startsWith("EXTREME_DARE_"))
            val t = ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 5)
            assertTrue("Modo Grupo não pode sortear verdade exclusiva de casal (${t.item.id})", t.item.isGrupo)
            assertFalse("Extreme Truth exclusiva de casal vazou para Grupo: ${t.item.id}", t.item.id.startsWith("EXTREME_TRUTH_"))
        }

        // 7C. Modo Festa + pack_party: respeita festa=true && grupo=true e encontra Pergunta e Ação Física!
        ContentDirectorAI.clearAllHistory()
        setupSession(GameplayMode.FESTA, level = 3, packIds = listOf("pack_party"))
        repeat(20) {
            val t = ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 3)
            assertTrue("Modo Festa requer festa=true (${t.item.id})", t.item.isFesta && t.item.isGrupo)
            assertTrue("Pack party deve aceitar Pergunta/Você Prefere (${t.item.category})", t.item.category in setOf("Pergunta", "Você Prefere"))

            val d = ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = 3)
            assertTrue("Modo Festa requer festa=true (${d.item.id})", d.item.isFesta && d.item.isGrupo)
            assertTrue("Intensidade máxima 3 excedida (${d.item.id})", (d.item.minIntensity + 0.5f).toInt() <= 3)
        }

        // 7D. Modo Casal + Nível 5 + pack_hot_extremo: acessa Ação Adulta / Sensual nível 4-5
        ContentDirectorAI.clearAllHistory()
        setupSession(GameplayMode.CASAL, level = 5, packIds = listOf("pack_hot_extremo"))
        val hotCategories = mutableSetOf<String>()
        var highIntensityCount = 0
        repeat(30) {
            val d = ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = 5)
            hotCategories.add(d.item.category)
            if ((d.item.minIntensity + 0.5f).toInt() >= 4) highIntensityCount++
        }
        assertTrue(
            "pack_hot_extremo no nível 5 deve liberar desafios de alta intensidade (>=4), obteve $highIntensityCount",
            highIntensityCount >= 15
        )
        assertTrue(
            "pack_hot_extremo deve incluir Ação Adulta ou Ação Sensual, obteve $hotCategories",
            hotCategories.any { it == "Ação Adulta" || it == "Ação Sensual" }
        )

        // 7E. Eu Nunca filtra por intensidade e modo (Festa L1 não vaza L4-L5 nem casal-only)
        ContentDirectorAI.clearAllHistory()
        val partyNhieL1 = UniversalContentLibrary.getNeverHaveIEverItems(
            maxIntensity = 1,
            isCouple = false,
            isGroup = true,
            isParty = true
        )
        assertTrue("Eu Nunca Festa L1 deve possuir cartas", partyNhieL1.isNotEmpty())
        assertTrue(partyNhieL1.all { it.nivelIntensidade <= 1 && it.festa && it.grupo })
    }

    // =========================================================================
    // TESTE 8: UniversalContentLibrary.queryContent Sem Repetição + Reembaralhamento
    // =========================================================================
    @Test
    fun testUniversalContentLibraryQueryStrictCycleAndReshuffle() {
        val pool = UniversalContentLibrary.getAllItems().filter {
            UniversalContentLibrary.isCategoryMatch(it.categoria, it.subcategoria, "Eu Nunca") &&
                it.nivelIntensidade in 1..2 &&
                it.casal
        }
        assertTrue("Pool Eu Nunca L1-L2 deve ter ao menos 8 cartas", pool.size >= 8)

        val drawn = (1..pool.size).map {
            UniversalContentLibrary.queryContent(
                categoryFilter = "Eu Nunca",
                intensityLevel = 2,
                isCouple = true,
                isGroup = false
            ).first.id
        }
        assertEquals(pool.size, drawn.toSet().size)
        assertEquals(0, UniversalContentLibrary.queryReshuffleCount)

        val nextAfterExhaust = UniversalContentLibrary.queryContent(
            categoryFilter = "Eu Nunca",
            intensityLevel = 2,
            isCouple = true,
            isGroup = false
        ).first
        assertEquals(1, UniversalContentLibrary.queryReshuffleCount)
        assertNotEquals(drawn.last(), nextAfterExhaust.id)
    }
}
