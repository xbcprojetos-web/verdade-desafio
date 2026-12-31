package com.example

import com.example.domain.ExperienceBlueprint
import com.example.domain.ExperienceJourneyEngine
import com.example.domain.FatigueEngine
import com.example.domain.HumanContext
import com.example.domain.MoodType
import com.example.domain.RelationshipImpact
import com.example.domain.RelationshipState
import com.example.domain.SessionContext
import com.example.domain.SessionMode
import com.example.domain.SessionPrivacy
import com.example.ui.gameengine.AdaptiveInteractionEngine
import com.example.ui.gameengine.ConsentRequirement
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.ContentTaxonomyClassifier
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.ExperienceFamily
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
import com.example.ui.screens.DesireAuctionDeck
import com.example.ui.screens.DynamicPromptEngine
import com.example.ui.screens.PunishmentSystem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * SPRINT DEFINITIVO — RECONSTRUÇÃO EDITORIAL E INTELIGÊNCIA DA LIVRARIA
 *
 * Suíte automatizada de verificação editorial, taxonômica, semântica, remota,
 * adaptativa de contato, diferenciação de modalidades e simulações de distribuição.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditorialLibraryAndSelectionIntelligenceSprintTest {

    @Before
    fun setUp() {
        SessionConstitution.activeSession = null
        ExperienceJourneyEngine.activeBlueprint = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ExperienceDirectorAI.resetDirector(3f)
        AdaptiveInteractionEngine.clearMatrix()
        AdaptiveInteractionEngine.clearAdaptationHistory()
        DynamicPromptEngine.clearRemoteAdaptationHistory()
        LocalRoomSyncEngine.leaveRoom()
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
        AdaptiveInteractionEngine.clearMatrix()
        AdaptiveInteractionEngine.clearAdaptationHistory()
        DynamicPromptEngine.clearRemoteAdaptationHistory()
        LocalRoomSyncEngine.leaveRoom()
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
        DesireAuctionDeck.clearAllHistory()
        MiniChallengeLibrary.clearAllHistory()
        PunishmentSystem.resetHistory()
        ChaosEventSystem.resetHistory()
    }

    private fun buildRemoteBlueprint(intensity: Int = 3): ExperienceBlueprint {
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
            sessionId = "remote_sim_session",
            relationshipState = RelationshipState.LongDistance,
            relationshipImpact = RelationshipImpact(),
            fatigueAnalysis = FatigueEngine.analyze(emptyList()),
            emotionalProgression = emptyList(),
            allowedCapabilities = emptyMap(),
            activeSessionContext = ctx,
            recommendedMood = MoodType.Romance,
            recommendedDurationMinutes = 30,
            targetObjective = "Conexão à distância",
            narratorStyle = "Intimista",
            atmosphereName = "Romântico",
            activeParticipants = ctx.participants,
            allowedPacks = emptyList(),
            scheduledPacing = emptyList(),
            endPrompt = "Até a próxima chamada!"
        )
    }

    private fun setupSession(
        mode: GameplayMode,
        level: Int,
        profile: String = "Equilibrado",
        players: List<PlayerConfig> = when (mode) {
            GameplayMode.CASAL -> listOf(
                PlayerConfig("p1", "Lucas", "Lucas", "Masculino", "c1", "Jogador", "#FF4081", physicalPreference = "🟪"),
                PlayerConfig("p2", "Mariana", "Mariana", "Feminino", "c1", "Jogador", "#00E5FF", physicalPreference = "🟪")
            )
            else -> listOf(
                PlayerConfig("p1", "Lucas", "Lucas", "Masculino", null, "Jogador", "#FF4081", physicalPreference = "🟪"),
                PlayerConfig("p2", "Mariana", "Mariana", "Feminino", null, "Jogador", "#00E5FF", physicalPreference = "🟪"),
                PlayerConfig("p3", "Rafael", "Rafael", "Masculino", null, "Jogador", "#FFB300", physicalPreference = "🟪"),
                PlayerConfig("p4", "Camila", "Camila", "Feminino", null, "Jogador", "#9C27B0", physicalPreference = "🟪")
            )
        }
    ) {
        SessionConstitution.activeSession = GameSession(
            gameId = "editorial_${mode.name}_L$level",
            config = GameSessionConfig(
                players = players,
                playerOrder = players.map { it.id },
                whoStarts = players.first().id,
                rounds = 30,
                gameplayMode = mode,
                sessionProfile = profile,
                baseIntensity = level,
                activePackIds = emptyList()
            ),
            currentRound = 1,
            activeTurnIndex = 0
        )
    }

    // =========================================================================
    // TESTE 1: Natureza e Intensidade Independentes (createDare / createTruth)
    // =========================================================================
    @Test
    fun testIndependentNatureAndIntensityClassification() {
        val boldSocialDareL4 = UniversalContentLibrary.createDare(
            id = "SYNTH_DARE_L4_SOCIAL",
            text = "Improvise um discurso dramático de 25 segundos defendendo a opinião mais polêmica do grupo sem rir.",
            level = 4,
            casal = false,
            grupo = true,
            festa = true,
            tags = listOf("Humor", "Ousadia", "SemContato", "Festa")
        )
        assertEquals("Desafio L4 não-sensual NÃO deve virar Ação Adulta automaticamente", "Desafio", boldSocialDareL4.categoria)
        assertFalse("Desafio L4 social/humorístico NÃO deve ser marcado nsfw=true", boldSocialDareL4.nsfw)
        assertFalse("Desafio L4 verbal não deve exigir contato físico", boldSocialDareL4.requiresPhysicalContact)
        assertTrue("Desafio L4 verbal deve ser remoteCompatible", boldSocialDareL4.remoteCompatible)

        val deepConfessionTruthL5 = UniversalContentLibrary.createTruth(
            id = "SYNTH_TRUTH_L5_DEEP",
            text = "Qual arrependimento silencioso ou escolha difícil mudou completamente quem você é hoje?",
            level = 5,
            casal = true,
            grupo = true,
            festa = false,
            tags = listOf("Confissão", "Profundo", "Amigos")
        )
        assertEquals("Verdade L5 profunda não-sexual deve permanecer Pergunta", "Pergunta", deepConfessionTruthL5.categoria)
        assertNotEquals("Verdade L5 emocional não deve receber subcategoria 'Adulta'", "Adulta", deepConfessionTruthL5.subcategoria)
        assertFalse("Verdade L5 emocional não deve ser nsfw=true", deepConfessionTruthL5.nsfw)

        val genuineSensualDareL3 = UniversalContentLibrary.createDare(
            id = "SYNTH_DARE_L3_SENSUAL",
            text = "Deslize os dedos lentamente pelo pescoço de [TARGET] e sussurre o que mais te atrai nele(a).",
            level = 3,
            casal = true,
            grupo = false,
            festa = false,
            tags = listOf("Sensual", "Toque", "Pescoço", "Casal")
        )
        assertEquals("Desafio genuinamente sensual deve ser classificado como Ação Sensual", "Ação Sensual", genuineSensualDareL3.categoria)
        assertTrue("Desafio sensual corporal deve exigir contato físico", genuineSensualDareL3.requiresPhysicalContact)
        assertFalse("Desafio sensual corporal não é nativamente remoto", genuineSensualDareL3.remoteCompatible)

        val genuineAdultDareL5 = UniversalContentLibrary.createDare(
            id = "SYNTH_DARE_L5_ADULT",
            text = "Conduza uma provocação íntima intensa com carícias na lingerie de [TARGET] durante 30 segundos.",
            level = 5,
            casal = true,
            grupo = false,
            festa = false,
            tags = listOf("Adulto", "Lingerie", "Sensual", "Casal")
        )
        assertEquals("Desafio genuinamente adulto L5 deve ser Ação Adulta", "Ação Adulta", genuineAdultDareL5.categoria)
        assertTrue("Desafio adulto genuíno deve ser nsfw=true", genuineAdultDareL5.nsfw)
        assertEquals(ConsentRequirement.EXPLICIT_ADULT_CONSENT, genuineAdultDareL5.consentRequirement)
    }

    // =========================================================================
    // TESTE 2: Zero Colisões, Zero Duplicatas Exatas e Resolução dos 10 Casos
    // =========================================================================
    @Test
    fun testZeroDuplicatesAndMandatoryEditorialFixesPreservingIds() {
        val allItems = UniversalContentLibrary.getAllItems()
        val byId = allItems.associateBy { it.id }

        assertEquals(0, UniversalContentLibrary.duplicateIdCollisionsCount)
        assertEquals(0, UniversalContentLibrary.duplicateExactTextCount)
        assertEquals(allItems.size, byId.size)

        // Zero duplicatas exatas após normalização sem acentos/pontuação
        val normalizedMap = allItems.groupBy { ContentTaxonomyClassifier.normalizeTextForDedup(it.textTemplate) }
        val dupes = normalizedMap.filter { it.value.size > 1 }
        assertTrue("Encontradas duplicatas exatas normalizadas: ${dupes.values.map { it.map { i -> i.id } }}", dupes.isEmpty())

        // Todos os IDs obrigatórios auditados preservados e corrigidos
        val mandatoryIds = listOf(
            "BP01_TRUTH_014", "TRUTH_0101", "DARE_0106", "DARE_1004",
            "DARE_3003", "DARE_0308", "DARE_0102", "DARE_0110",
            "DARE_2003", "ROMANTIC_0001", "QUESTION_0001", "TRUTH_3014",
            "TRUTH_3015", "DARE_3001", "DARE_3002", "DARE_3007", "DARE_2011",
            "DARE_0408", "DARE_0524", "DARE_0525", "DARE_0550", "DARE_0564", "DARE_0568",
            "BP03_NEVER_003", "BP03_NEVER_004", "BP03_NEVER_007", "BP03_NEVER_008", "BP03_NEVER_009",
            "BP03_WOULD_001", "TRUTH_0307", "TRUTH_0411", "TRUTH_0525", "DARE_0105",
            "DARE_0303", "DARE_0306", "WOULD_0101", "WOULD_0201", "EVENT_0004", "EVENT_0009",
            "PHYSICAL_0001", "ADULT_0001", "BP01_TRUTH_017"
        )
        mandatoryIds.forEach { id ->
            assertNotNull("ID histórico obrigatório não pode ser removido: $id", byId[id])
        }

        // Pares outrora duplicados agora são semanticamente distintos (Jaccard < 0.35)
        fun assertDistinctPair(idA: String, idB: String) {
            val sim = ContentTaxonomyClassifier.computeJaccardSimilarity(byId[idA]!!.textTemplate, byId[idB]!!.textTemplate)
            assertTrue("Par $idA <-> $idB continua excessivamente similar (sim=$sim)", sim < 0.35)
        }
        assertDistinctPair("BP01_TRUTH_014", "TRUTH_0101")
        assertDistinctPair("DARE_0106", "DARE_1004")
        assertDistinctPair("DARE_3003", "DARE_0308")
        assertDistinctPair("DARE_0102", "DARE_0110")
        assertDistinctPair("DARE_0102", "DARE_2003")
        assertDistinctPair("DARE_0110", "ROMANTIC_0001")

        // Typos & coerência editorial corrigidos
        assertFalse(byId["QUESTION_0001"]!!.textTemplate.contains("Mias"))
        assertFalse(byId["DARE_3001"]!!.textTemplate.contains("sabonetosa", ignoreCase = true))
        assertFalse(byId["DARE_3002"]!!.textTemplate.contains("na lóbulo", ignoreCase = true))
        assertFalse(byId["DARE_3007"]!!.textTemplate.contains("puxes-o", ignoreCase = true))
        assertFalse(byId["TRUTH_3014"]!!.textTemplate.contains("topo ria", ignoreCase = true))
        assertFalse(byId["TRUTH_3015"]!!.textTemplate.contains("deslisando", ignoreCase = true))
        assertFalse(byId["BP03_WOULD_001"]!!.textTemplate.contains("cabanha", ignoreCase = true))
        assertFalse(byId["DARE_0564"]!!.textTemplate.contains(" or ", ignoreCase = false))
        assertFalse(byId["DARE_0568"]!!.textTemplate.contains("applying", ignoreCase = true))
        assertFalse(byId["DARE_0408"]!!.textTemplate.contains("sapato", ignoreCase = true))

        // Recalibrações de intensidade e modalidade
        assertEquals(1, byId["BP03_NEVER_003"]!!.nivelIntensidade)
        assertEquals(2, byId["BP03_NEVER_004"]!!.nivelIntensidade)
        assertEquals(1, byId["BP03_NEVER_007"]!!.nivelIntensidade)
        assertEquals(1, byId["BP03_NEVER_008"]!!.nivelIntensidade)
        assertEquals(1, byId["BP03_NEVER_009"]!!.nivelIntensidade)
        assertFalse("TRUTH_3006 sensual de casal não deve estar em Grupo", byId["TRUTH_3006"]!!.grupo)
        assertFalse("TRUTH_3009 sensual de casal não deve estar em Grupo", byId["TRUTH_3009"]!!.grupo)
        assertEquals(3, byId["DARE_3001"]!!.nivelIntensidade)
        assertEquals(3, byId["DARE_3002"]!!.nivelIntensidade)
    }

    // =========================================================================
    // TESTE 3: Anti-Repetição Semântica, de Família e de Texto Renderizado
    // =========================================================================
    @Test
    fun testSemanticAntiRepetitionAndFamilyDiversity() {
        setupSession(GameplayMode.CASAL, level = 3, profile = "Equilibrado")

        val drawnPayloads = (1..30).map { turn ->
            val fam = if (turn % 2 == 0) "DESAFIO" else "VERDADE"
            ContentDirectorAI.selectCardPayload(fam, "Lucas", "Mariana", currentLevel = 3)
        }

        // Zero IDs repetidos em 30 rodadas
        assertEquals(30, drawnPayloads.map { it.item.id }.toSet().size)

        // Zero repetições consecutivas de grupo semântico não-genérico
        for (i in 1 until drawnPayloads.size) {
            val prevGroup = drawnPayloads[i - 1].item.semanticGroup
            val currGroup = drawnPayloads[i].item.semanticGroup
            if (prevGroup != "general") {
                assertNotEquals(
                    "Grupo semântico '$currGroup' repetido consecutivamente entre turnos ${i - 1} e $i",
                    prevGroup,
                    currGroup
                )
            }
        }

        // Diversidade real de famílias de experiência (ao menos 5 famílias distintas em 30 turnos)
        val distinctFamilies = drawnPayloads.map { it.item.experienceFamily }.toSet()
        assertTrue(
            "Esperado ao menos 5 famílias distintas em 30 rodadas, obteve ${distinctFamilies.size}: $distinctFamilies",
            distinctFamilies.size >= 5
        )

        // Texto renderizado registrado na janela de anti-repetição
        assertTrue(ContentDirectorAI.getRecentRenderedTextsSnapshot().isNotEmpty())
    }

    // =========================================================================
    // TESTE 4: Diferenciação Real entre Casal, Grupo e Festa
    // =========================================================================
    @Test
    fun testModalityCoherenceAndDifferentiationAcrossCasalGrupoFesta() {
        val all = ContentDirectorAI.getLibrarySnapshot()

        val casalOnlyCount = all.count { it.isCasal && !it.isGrupo && !it.isFesta }
        val grupoExclusiveVsFestaCount = all.count { it.isGrupo && !it.isFesta }
        val festaCount = all.count { it.isFesta && it.isGrupo }

        assertTrue("Casal deve ter forte acervo exclusivo (>= 150)", casalOnlyCount >= 150)
        assertTrue("Grupo deve ter cartas exclusivas frente a Festa (>= 35)", grupoExclusiveVsFestaCount >= 35)
        assertTrue("Festa deve ter amplo acervo próprio (>= 120)", festaCount >= 120)

        // Simular 25 rodadas de Grupo vs 25 rodadas de Festa no nível 3
        setupSession(GameplayMode.CASUAL, level = 3, profile = "Equilibrado")
        val grupoDraws = (1..25).map { idx ->
            val fam = if (idx % 2 == 0) "DESAFIO" else "VERDADE"
            ContentDirectorAI.selectCardPayload(fam, "Lucas", "Mariana", currentLevel = 3, style = "Equilibrado")
        }
        assertTrue("Todas as cartas de Grupo devem ter isGrupo=true", grupoDraws.all { it.item.isGrupo })
        assertTrue("Grupo deve puxar cartas exclusivas de Grupo (!isFesta)", grupoDraws.any { !it.item.isFesta })

        ContentDirectorAI.clearAllHistory()
        setupSession(GameplayMode.FESTA, level = 3, profile = "Festa 🥂")
        val festaDraws = (1..25).map { idx ->
            val fam = if (idx % 2 == 0) "DESAFIO" else "VERDADE"
            ContentDirectorAI.selectCardPayload(fam, "Lucas", "Mariana", currentLevel = 3, style = "Festa 🥂")
        }
        assertTrue("Todas as cartas de Festa devem ter isFesta=true && isGrupo=true", festaDraws.all { it.item.isFesta && it.item.isGrupo })

        val overlapRatio = grupoDraws.map { it.item.id }.toSet()
            .intersect(festaDraws.map { it.item.id }.toSet()).size.toDouble() / 25.0
        assertTrue(
            "Grupo e Festa devem oferecer experiências diferenciadas (sobreposição=${"%.2f".format(overlapRatio)})",
            overlapRatio < 0.60
        )
    }

    // =========================================================================
    // TESTE 5: Adaptação por Preferência de Contato (SEM_CONTATO / MODERADO)
    // =========================================================================
    @Test
    fun testContactAdaptiveSelectionAndNonRepeatingAdaptation() {
        val players = listOf(
            PlayerConfig("p1", "Lucas", "Lucas", "Masculino", null, "Jogador", "#FF4081", physicalPreference = "🟪"),
            PlayerConfig("p2", "Camila", "Camila", "Feminino", null, "Jogador", "#00E5FF", physicalPreference = "🟪")
        )
        setupSession(GameplayMode.CASUAL, level = 4, profile = "Ousado", players = players)

        // 5A. SEM_CONTATO: seleção nativa prioriza cartas já não-físicas preservando variedade e intensidade
        AdaptiveInteractionEngine.setInteraction("p1", "p2", InteractionLevel.SEM_CONTATO)
        val noContactDraws = (1..20).map {
            ContentDirectorAI.selectCardPayload(
                requestedCategory = "DESAFIO",
                activePlayer = "Lucas",
                targetPlayer = "Camila",
                currentLevel = 4,
                style = "Ousado",
                activePlayerId = "p1",
                targetPlayerId = "p2"
            )
        }
        assertEquals(20, noContactDraws.map { it.item.id }.toSet().size)
        assertTrue(
            "Nenhuma carta física pode ser selecionada em SEM_CONTATO",
            noContactDraws.none { ContentDirectorAI.isPhysicalContactItem(it.item) }
        )
        assertTrue(
            "Deve preservar acesso a desafios intensos (L3-L4) sem contato",
            noContactDraws.any { it.intensity >= 3 }
        )

        // 5B. MODERADO: seleção nativa evita Ação Sensual / Ação Adulta / contato íntimo bilateral
        ContentDirectorAI.clearAllHistory()
        AdaptiveInteractionEngine.setInteraction("p1", "p2", InteractionLevel.MODERADO)
        val moderateDraws = (1..15).map {
            ContentDirectorAI.selectCardPayload(
                requestedCategory = "DESAFIO",
                activePlayer = "Lucas",
                targetPlayer = "Camila",
                currentLevel = 4,
                style = "Equilibrado",
                activePlayerId = "p1",
                targetPlayerId = "p2"
            )
        }
        assertTrue(
            "MODERADO não deve puxar Ação Sensual ou Ação Adulta",
            moderateDraws.none { it.item.category in setOf("Ação Sensual", "Ação Adulta") }
        )

        // 5C. AdaptiveInteractionEngine direto produz variações distintas e coerentes (sem frase fixa repetida)
        AdaptiveInteractionEngine.setInteraction("p1", "p2", InteractionLevel.SEM_CONTATO)
        val adaptedOutputs = (1..6).map {
            AdaptiveInteractionEngine.adaptChallengeText(
                originalText = "Lucas, beije o pescoço de Camila por 10 segundos.",
                activePlayerName = "Lucas",
                targetPlayerName = "Camila",
                activePlayerId = "p1",
                targetPlayerId = "p2",
                intensityLevel = 4,
                experienceFamily = ExperienceFamily.SEDUCAO
            )
        }
        assertTrue("Adaptação em SEM_CONTATO deve variar sem repetir o mesmo texto (${adaptedOutputs.toSet().size})", adaptedOutputs.toSet().size >= 4)
        assertTrue("Texto adaptado não pode vazar comando de beijo físico", adaptedOutputs.none { it.contains("beije", ignoreCase = true) })
    }

    // =========================================================================
    // TESTE 6: Seleção Remota Prioritária e Tradução Natural Sem Word-Swap
    // =========================================================================
    @Test
    fun testRemoteFirstSelectionAndNaturalTranslationWithoutForcedIntimateMedia() {
        setupSession(GameplayMode.CASAL, level = 3, profile = "Romântico")
        ExperienceJourneyEngine.activeBlueprint = buildRemoteBlueprint(intensity = 3)

        val remoteDraws = (1..20).map { idx ->
            val fam = if (idx % 2 == 0) "DESAFIO" else "VERDADE"
            ContentDirectorAI.selectCardPayload(fam, "Lucas", "Mariana", currentLevel = 3, style = "Romântico")
        }
        assertTrue(
            "Em modo remoto, 100% das cartas selecionadas quando há acervo devem ser remoteCompatible=true",
            remoteDraws.all { it.item.remoteCompatible }
        )
        assertEquals(20, remoteDraws.map { it.item.id }.toSet().size)

        // Tradução remota preserva carta já remota 100% intacta
        val alreadyRemote = "Grave um áudio de 15 segundos contando sua memória favorita de vocês dois."
        assertEquals(alreadyRemote, DynamicPromptEngine.translateChallengeToRemote(alreadyRemote))

        // Tradução de carta física gera texto natural em PT-BR, sem forçar foto/vídeo íntimo e sem trocar palavras mecanicamente
        val translatedSamples = (1..5).map {
            DynamicPromptEngine.translateChallengeToRemote("Dê um beijo demorado no pescoço de Mariana por 15 segundos.")
        }
        assertTrue("Tradução remota deve oferecer variações sem repetição imediata", translatedSamples.toSet().size >= 3)
        translatedSamples.forEach { translated ->
            assertFalse("Não deve gerar troca mecânica 'envie um áudio de beijo'", translated.contains("áudio de beijo", ignoreCase = true))
            assertFalse("Não deve forçar envio de foto íntima", translated.contains("foto íntima", ignoreCase = true))
            assertFalse("Não deve forçar nudez", translated.contains("nude", ignoreCase = true))
            assertFalse("Não deve manter comando físico presencial", translated.contains("beijo demorado no pescoço", ignoreCase = true))
        }
    }

    // =========================================================================
    // TESTE 7: Cobertura das 15 Famílias e Todos os Jogos Independentes
    // =========================================================================
    @Test
    fun testAll15ExperienceFamiliesAndAllIndependentGamesExpanded() {
        val all = UniversalContentLibrary.getAllItems()
        val familyCounts = all.groupingBy { it.experienceFamily }.eachCount()

        ExperienceFamily.values().forEach { family ->
            val count = familyCounts[family] ?: 0
            assertTrue("Família de experiência $family deve possuir cobertura real no acervo (atual=$count)", count > 0)
        }

        // Eu Nunca ampliado (>= 160 cartas)
        val nhieAll = UniversalContentLibrary.getNeverHaveIEverItems(maxIntensity = 5, isCouple = true, isGroup = false, isParty = false)
        assertTrue("Eu Nunca deve ter ao menos 160 cartas no acervo (atual=${nhieAll.size})", nhieAll.size >= 160)

        // Leilão de Desejos ampliado (>= 90 cartas) e todos os 19 IDs originais preservados
        assertTrue("Leilão de Desejos deve ter ao menos 90 cartas (atual=${DEFAULT_AUCTION_CARDS.size})", DEFAULT_AUCTION_CARDS.size >= 90)
        assertEquals("Todos os IDs de Leilão devem ser únicos", DEFAULT_AUCTION_CARDS.size, DEFAULT_AUCTION_CARDS.map { it.id }.toSet().size)
        val originalAuctionIds = listOf(
            "c1", "c2", "c3", "c4",
            "u1", "u2", "u3", "u4",
            "r1", "r2", "r3", "r4",
            "e1", "e2", "e3", "e4",
            "l1", "l2", "l3"
        )
        val auctionIdSet = DEFAULT_AUCTION_CARDS.map { it.id }.toSet()
        originalAuctionIds.forEach { assertTrue("ID original do Leilão preservado: $it", it in auctionIdSet) }

        // Leilão remoto só retorna cartas remoteCompatible
        val remoteAuctionDraws = (1..15).map { DesireAuctionDeck.drawNextCard(selectedLevel = 5, remoteOnly = true) }
        assertTrue("Leilão remoto deve selecionar apenas cartas remoteCompatible", remoteAuctionDraws.all { it.remoteCompatible })

        // Mini-Desafios ampliado (>= 70 cartas) com os 12 IDs originais preservados
        assertTrue("Mini-Desafios deve ter ao menos 70 cartas (atual=${MiniChallengeLibrary.challenges.size})", MiniChallengeLibrary.challenges.size >= 70)
        val miniIds = MiniChallengeLibrary.challenges.map { it.id }.toSet()
        val originalMiniIds = listOf(
            "mc_blink", "mc_laugh", "mc_silence", "mc_jokenpo", "mc_par_impar", "mc_coin",
            "mc_stare", "mc_count10", "mc_no_no", "mc_point", "mc_statue", "mc_secret_shake"
        )
        originalMiniIds.forEach { id -> assertTrue("ID original $id preservado", id in miniIds) }
        val remoteMinis = (1..15).map { MiniChallengeLibrary.getRandomChallenge(remoteOnly = true) }
        assertTrue("Mini-Desafios remotos devem ser remoteCompatible", remoteMinis.all { it.remoteCompatible })

        // Modo Caos ampliado (>= 55 eventos) com suporte remoto/sem contato
        val allChaosEvents = ChaosEventsEditorialCatalog.groupEvents + ChaosEventsEditorialCatalog.coupleEvents
        assertTrue("Catálogo de Caos deve ter >= 55 eventos (atual=${allChaosEvents.size})", allChaosEvents.size >= 55)
        val remoteChaos = (1..15).map { ChaosEventSystem.triggerEvent(isCoupleMode = true, remoteOnly = true) }
        assertTrue("Eventos Caos remotos devem ser remoteCompatible", remoteChaos.all { it.remoteCompatible })
    }

    // =========================================================================
    // TESTE 8: Persistência e Compatibilidade de Retomada de Partida
    // =========================================================================
    @Test
    fun testPersistenceAndResumeCompatibilityWithExpandedLibrary() {
        setupSession(GameplayMode.CASAL, level = 3)
        val drawnBefore = (1..10).map {
            ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 3).item.id
        }
        val snapshot = ContentDirectorAI.exportFullHistoryState()
        val auctionDrawn = (1..5).map { DesireAuctionDeck.drawNextCard(3).id }
        val auctionSnapshot = DesireAuctionDeck.exportHistoryState()

        ContentDirectorAI.clearAllHistory()
        DesireAuctionDeck.clearAllHistory()

        ContentDirectorAI.restoreFullHistoryState(snapshot)
        DesireAuctionDeck.restoreHistoryState(auctionSnapshot)

        val drawnAfter = (1..10).map {
            ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = 3).item.id
        }
        assertTrue(
            "Após restaurar snapshot de partida, nenhuma carta já usada pode repetir no mesmo ciclo",
            drawnBefore.toSet().intersect(drawnAfter.toSet()).isEmpty()
        )

        val auctionAfter = (1..5).map { DesireAuctionDeck.drawNextCard(3).id }
        assertTrue(
            "Após restaurar snapshot do Leilão, nenhuma carta já usada pode repetir no mesmo ciclo",
            auctionDrawn.toSet().intersect(auctionAfter.toSet()).isEmpty()
        )
    }

    // =========================================================================
    // TESTE 9: Simulação Reprodutível e Telemetria Completa do Novo Catálogo
    // =========================================================================
    @Test
    fun testFullCatalogAuditAndDistributionSimulationReport() {
        val all = UniversalContentLibrary.getAllItems()
        val truths = all.filter { it.categoria in setOf("Pergunta", "Você Prefere") }
        val dares = all.filter { it.categoria in setOf("Desafio", "Ação Física", "Ação Romântica", "Ação Sensual", "Ação Adulta") }
        val nhie = all.filter { it.categoria == "Eu Nunca" }
        val events = all.filter { it.categoria in setOf("Evento", "Mini Evento", "Carta Especial", "Power-Up", "Castigo", "Recompensa", "Mini-Game") }

        val kissOrHandHoldGroups = setOf(
            "kiss_neck_clavicle", "kiss_affectionate_face", "kiss_ear",
            "kiss_body_sensual", "kiss_lips_intimate", "kiss_general",
            "hand_hold_declaration", "hand_hold_connection"
        )
        val kissOrHandHoldCount = dares.count { it.semanticGroup in kissOrHandHoldGroups }
        val kissOrHandHoldPct = if (dares.isNotEmpty()) (kissOrHandHoldCount * 100.0 / dares.size) else 0.0

        val nonContactDares = dares.count { !it.requiresPhysicalContact }
        val remoteDares = dares.count { it.remoteCompatible }
        val remoteTruths = truths.count { it.remoteCompatible }

        // Simulações de 40 turnos por cenário (Casal L1-L5, Grupo L3, Festa L3, Remoto L3)
        data class SimMetrics(
            val label: String,
            val turns: Int,
            val uniqueIds: Int,
            val consecutiveSemanticRepeats: Int,
            val distinctFamilies: Int,
            val remoteCompatibleCount: Int,
            val nonContactCount: Int,
            val fallbackCount: Int,
            val kissHandHoldCount: Int,
            val intensityBreakdown: Map<Int, Int>
        )

        fun runSim(label: String, mode: GameplayMode, level: Int, style: String, remote: Boolean = false, noContact: Boolean = false): SimMetrics {
            ContentDirectorAI.clearAllHistory()
            AdaptiveInteractionEngine.clearMatrix()
            ExperienceJourneyEngine.activeBlueprint = if (remote) buildRemoteBlueprint(intensity = level) else null

            setupSession(mode, level, style)
            if (noContact) {
                AdaptiveInteractionEngine.setInteraction("p1", "p2", InteractionLevel.SEM_CONTATO)
            }

            val turns = 40
            val payloads = (1..turns).map { idx ->
                val fam = if (idx % 2 == 0) "DESAFIO" else "VERDADE"
                ContentDirectorAI.selectCardPayload(fam, "Lucas", "Mariana", currentLevel = level, style = style, activePlayerId = "p1", targetPlayerId = "p2")
            }

            var consecutiveSem = 0
            for (i in 1 until payloads.size) {
                val p = payloads[i - 1].item.semanticGroup
                val c = payloads[i].item.semanticGroup
                if (p != "general" && p == c) consecutiveSem++
            }

            return SimMetrics(
                label = label,
                turns = turns,
                uniqueIds = payloads.map { it.item.id }.toSet().size,
                consecutiveSemanticRepeats = consecutiveSem,
                distinctFamilies = payloads.map { it.item.experienceFamily }.toSet().size,
                remoteCompatibleCount = payloads.count { it.item.remoteCompatible },
                nonContactCount = payloads.count { !it.item.requiresPhysicalContact },
                fallbackCount = payloads.count { it.item.id.startsWith("safe_verbal_fallback_") },
                kissHandHoldCount = payloads.count { it.item.semanticGroup in kissOrHandHoldGroups },
                intensityBreakdown = payloads.groupingBy { it.intensity }.eachCount().toSortedMap()
            )
        }

        val sims = listOf(
            runSim("CASAL_L1", GameplayMode.CASAL, 1, "Romântico"),
            runSim("CASAL_L3", GameplayMode.CASAL, 3, "Equilibrado"),
            runSim("CASAL_L5", GameplayMode.CASAL, 5, "Ousado"),
            runSim("GRUPO_L3", GameplayMode.CASUAL, 3, "Equilibrado"),
            runSim("FESTA_L3", GameplayMode.FESTA, 3, "Festa 🥂"),
            runSim("REMOTO_L3", GameplayMode.CASAL, 3, "Romântico", remote = true),
            runSim("SEM_CONTATO_L4", GameplayMode.CASUAL, 4, "Ousado", noContact = true)
        )

        val allChaos = ChaosEventsEditorialCatalog.groupEvents + ChaosEventsEditorialCatalog.coupleEvents
        println("=== EDITORIAL RECONSTRUCTION FINAL METRICS ===")
        println("UCL_TOTAL=${all.size} | TRUTHS_AND_WYR=${truths.size} | DARES=${dares.size} | NHIE=${nhie.size} | EVENTS_SPECIAL=${events.size}")
        println("DARES_NON_CONTACT=$nonContactDares/${dares.size} | DARES_REMOTE=$remoteDares/${dares.size} | TRUTHS_REMOTE=$remoteTruths/${truths.size}")
        println("KISS_OR_HANDHOLD_DARES=$kissOrHandHoldCount/${dares.size} (${"%.1f".format(kissOrHandHoldPct)}%)")
        println("AUCTION_TOTAL=${DEFAULT_AUCTION_CARDS.size} (remote=${DEFAULT_AUCTION_CARDS.count { it.remoteCompatible }})")
        println("MINI_CHALLENGES_TOTAL=${MiniChallengeLibrary.challenges.size} (remote=${MiniChallengeLibrary.challenges.count { it.remoteCompatible }})")
        println("CHAOS_EVENTS_TOTAL=${allChaos.size} (remote=${allChaos.count { it.remoteCompatible }})")
        println("BY_FAMILY=${all.groupingBy { it.experienceFamily.name }.eachCount().toSortedMap()}")
        println("BY_INTENSITY=${all.groupingBy { it.nivelIntensidade }.eachCount().toSortedMap()}")
        println("BY_CATEGORY=${all.groupingBy { it.categoria }.eachCount().toSortedMap()}")
        sims.forEach { s ->
            println("SIM[${s.label}]: unique=${s.uniqueIds}/${s.turns}, consecSem=${s.consecutiveSemanticRepeats}, families=${s.distinctFamilies}, remote=${s.remoteCompatibleCount}/${s.turns}, nonContact=${s.nonContactCount}/${s.turns}, fallback=${s.fallbackCount}, kissHand=${s.kissHandHoldCount}, intensities=${s.intensityBreakdown}")
            assertEquals("Zero repetições exatas em 40 turnos de ${s.label}", s.turns, s.uniqueIds)
            assertEquals("Zero repetições consecutivas de grupo semântico em ${s.label}", 0, s.consecutiveSemanticRepeats)
            assertEquals("Zero fallbacks emergenciais em ${s.label}", 0, s.fallbackCount)
        }
        println("=== END EDITORIAL RECONSTRUCTION FINAL METRICS ===")
    }
}
