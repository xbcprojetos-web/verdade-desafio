package com.example

import com.example.ui.gameengine.ConsentRequirement
import com.example.ui.gameengine.ContentDirectorAI
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.UniversalContentLibrary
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

/**
 * MICRO-SPRINT — LOTE 1:
 * Verificação automatizada de integridade de modalidades, voz editorial [PLAYER]/[TARGET],
 * remoção de mecânicas fictícias e preservação integral de IDs e metadados.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogEditorialBatch1IntegrityTest {

    private val casalOnlyCorrectedIds = setOf(
        // BatchPackEquilibrium.kt (DARE_0113 removido de groupCompatibleIds + verdades/desafios exclusivos de Casal L1-L3)
        "DARE_0113",
        "TRUTH_0205", "TRUTH_0206", "TRUTH_0207", "TRUTH_0208", "TRUTH_0209", "TRUTH_0210", "TRUTH_0211", "TRUTH_0212",
        "TRUTH_0301", "TRUTH_0302", "TRUTH_0303", "TRUTH_0304", "TRUTH_0305", "TRUTH_0306", "TRUTH_0307", "TRUTH_0308",
        "TRUTH_0309", "TRUTH_0310", "TRUTH_0311", "TRUTH_0312", "TRUTH_0313", "TRUTH_0314", "TRUTH_0315", "TRUTH_0316",
        "TRUTH_0317", "TRUTH_0318", "TRUTH_0319",
        "DARE_0105", "DARE_0108", "DARE_0110", "DARE_0111", "DARE_0112", "DARE_0115", "DARE_0116",
        // BatchPackFastGames.kt
        "WOULD_0101", "WOULD_0102", "WOULD_0201", "WOULD_0202", "WOULD_0301", "WOULD_0302",
        // UniversalContentLibrary.kt
        "TRUTH_3001", "TRUTH_3002", "TRUTH_3003", "TRUTH_3004", "TRUTH_3005",
        "REWARD_0001",
        // BatchPack05.kt
        "BP05_PUNISH_001", "BP05_PUNISH_002", "BP05_REWARD_001",
        // BatchPack01.kt
        "BP01_TRUTH_002", "BP01_TRUTH_006"
    )

    private val voiceCorrectedIds = listOf(
        // BatchPackEquilibrium.kt (38 itens)
        "TRUTH_0205", "TRUTH_0207", "TRUTH_0209", "TRUTH_0210", "TRUTH_0211", "TRUTH_0212",
        "TRUTH_0302", "TRUTH_0304", "TRUTH_0306", "TRUTH_0307", "TRUTH_0308", "TRUTH_0309",
        "TRUTH_0310", "TRUTH_0311", "TRUTH_0313", "TRUTH_0314", "TRUTH_0315", "TRUTH_0316",
        "TRUTH_0317", "TRUTH_0318", "TRUTH_0319",
        "TRUTH_0413", "TRUTH_0416", "TRUTH_0417", "TRUTH_0421", "TRUTH_0422", "TRUTH_0425",
        "TRUTH_0426", "TRUTH_0427", "TRUTH_0428",
        "TRUTH_0521", "TRUTH_0522", "TRUTH_0524", "TRUTH_0525", "TRUTH_0526", "TRUTH_0527",
        "TRUTH_0528", "TRUTH_0529",
        // BatchPackExtremeTruths.kt (3 itens)
        "TRUTH_0407", "TRUTH_0503", "TRUTH_0506"
    )

    private val replacedRewardIds = listOf(
        "REWARD_0002", "REWARD_0003", "REWARD_0004", "REWARD_0006",
        "REWARD_0007", "REWARD_0009", "REWARD_0010"
    )

    @Before
    fun setUp() {
        SessionConstitution.activeSession = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ExperienceDirectorAI.resetDirector(3f)
        ContentDirectorAI.populateDefaultLibrary()
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
    }

    @After
    fun tearDown() {
        SessionConstitution.activeSession = null
        ExperiencePackManager.syncActivePacks(emptyList())
        ContentDirectorAI.clearAllHistory()
        UniversalContentLibrary.clearAllCaches()
    }

    private fun setupSession(mode: GameplayMode, level: Int) {
        val players = if (mode == GameplayMode.CASAL) {
            listOf(
                PlayerConfig("p1", "Lucas", "Lucas", "Masculino", "c1", "Jogador", "#FF4081", physicalPreference = "🟪"),
                PlayerConfig("p2", "Mariana", "Mariana", "Feminino", "c1", "Jogador", "#00E5FF", physicalPreference = "🟪")
            )
        } else {
            listOf(
                PlayerConfig("p1", "Lucas", "Lucas", "Masculino", null, "Jogador", "#FF4081", physicalPreference = "🟪"),
                PlayerConfig("p2", "Mariana", "Mariana", "Feminino", null, "Jogador", "#00E5FF", physicalPreference = "🟪"),
                PlayerConfig("p3", "Rafael", "Rafael", "Masculino", null, "Jogador", "#FFB300", physicalPreference = "🟪"),
                PlayerConfig("p4", "Camila", "Camila", "Feminino", null, "Jogador", "#9C27B0", physicalPreference = "🟪")
            )
        }
        SessionConstitution.activeSession = GameSession(
            gameId = "lote1_${mode.name}_L$level",
            config = GameSessionConfig(
                players = players,
                playerOrder = players.map { it.id },
                whoStarts = players.first().id,
                rounds = 40,
                gameplayMode = mode,
                sessionProfile = "Equilibrado",
                baseIntensity = level,
                activePackIds = emptyList()
            ),
            currentRound = 1,
            activeTurnIndex = 0
        )
    }

    @Test
    fun testCasalExclusiveItemsNeverLeakIntoGrupoMode() {
        val byId = UniversalContentLibrary.getAllItems().associateBy { it.id }

        casalOnlyCorrectedIds.forEach { id ->
            val item = byId[id]
            assertNotNull("ID $id deve existir no catálogo", item)
            assertTrue("$id deve permanecer elegível para Casal", item!!.casal)
            assertFalse("$id não deve ter grupo=true", item.grupo)
            assertEquals("$id deve ter modoSuportado restrito a Casal", listOf("Casal"), item.modoSuportado)
            assertEquals("$id deve ter quantidadeMaxima=2", 2, item.quantidadeMaxima)
        }

        for (level in 1..5) {
            setupSession(GameplayMode.CASUAL, level)
            ContentDirectorAI.clearAllHistory()
            UniversalContentLibrary.clearAllCaches()

            val drawnIds = mutableSetOf<String>()
            repeat(35) {
                drawnIds += ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = level).item.id
                drawnIds += ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = level).item.id
            }

            val leaked = drawnIds.intersect(casalOnlyCorrectedIds)
            assertTrue("Nenhum item exclusivo de Casal pode vazar em Grupo (L$level): $leaked", leaked.isEmpty())
        }

        val grupoExtraCategories = listOf("Você Prefere", "Castigo", "Recompensa")
        grupoExtraCategories.forEach { cat ->
            val pool = UniversalContentLibrary.getAllItems().filter {
                it.categoria.equals(cat, ignoreCase = true) && it.grupo
            }
            val leaked = pool.map { it.id }.toSet().intersect(casalOnlyCorrectedIds)
            assertTrue("Pool Grupo para categoria $cat não pode conter itens de Casal: $leaked", leaked.isEmpty())
        }
    }

    @Test
    fun testCasalExclusiveItemsNeverLeakIntoFestaMode() {
        val byId = UniversalContentLibrary.getAllItems().associateBy { it.id }

        casalOnlyCorrectedIds.forEach { id ->
            val item = byId[id]
            assertNotNull("ID $id deve existir no catálogo", item)
            assertFalse("$id não deve ter festa=true", item!!.festa)
        }

        for (level in 1..5) {
            setupSession(GameplayMode.FESTA, level)
            ContentDirectorAI.clearAllHistory()
            UniversalContentLibrary.clearAllCaches()

            val drawnIds = mutableSetOf<String>()
            repeat(35) {
                drawnIds += ContentDirectorAI.selectCardPayload("VERDADE", "Lucas", "Mariana", currentLevel = level).item.id
                drawnIds += ContentDirectorAI.selectCardPayload("DESAFIO", "Lucas", "Mariana", currentLevel = level).item.id
            }

            val leaked = drawnIds.intersect(casalOnlyCorrectedIds)
            assertTrue("Nenhum item exclusivo de Casal pode vazar em Festa (L$level): $leaked", leaked.isEmpty())
        }

        val festaExtraCategories = listOf("Você Prefere", "Castigo", "Recompensa")
        festaExtraCategories.forEach { cat ->
            val pool = UniversalContentLibrary.getAllItems().filter {
                it.categoria.equals(cat, ignoreCase = true) && it.festa
            }
            val leaked = pool.map { it.id }.toSet().intersect(casalOnlyCorrectedIds)
            assertTrue("Pool Festa para categoria $cat não pode conter itens de Casal: $leaked", leaked.isEmpty())
        }
    }

    @Test
    fun testSharedGroupAndPartyCardsRemainAvailable() {
        val byId = UniversalContentLibrary.getAllItems().associateBy { it.id }

        val sharedIds = listOf(
            "DARE_0104", "DARE_0106", "DARE_0107", "DARE_0109", "DARE_0114", "DARE_0117",
            "BP01_TRUTH_001", "BP01_TRUTH_003", "BP01_TRUTH_004", "BP01_TRUTH_005", "BP01_TRUTH_008",
            "BP05_PUNISH_003", "BP05_REWARD_002", "BP05_REWARD_003",
            "REWARD_0006"
        )

        sharedIds.forEach { id ->
            val item = byId[id]
            assertNotNull("Carta compartilhável $id deve existir", item)
            assertTrue("Carta compartilhável $id deve continuar elegível em Grupo", item!!.grupo)
            assertTrue("Carta compartilhável $id deve continuar elegível em Festa", item.festa)
        }

        val editorialGroupCount = UniversalContentLibrary.getAllItems().count { it.grupo && (it.id.startsWith("ED_TG_") || it.id.startsWith("ED_DG_")) }
        val editorialPartyCount = UniversalContentLibrary.getAllItems().count { it.festa && (it.id.startsWith("ED_TF_") || it.id.startsWith("ED_DF_")) }
        assertTrue("Catálogo editorial de Grupo deve permanecer populado (atual=$editorialGroupCount)", editorialGroupCount >= 70)
        assertTrue("Catálogo editorial de Festa deve permanecer populado (atual=$editorialPartyCount)", editorialPartyCount >= 70)
        for (level in 1..5) {
            val groupAtLevel = UniversalContentLibrary.getAllItems().count { it.grupo && it.nivelIntensidade == level }
            val partyAtLevel = UniversalContentLibrary.getAllItems().count { it.festa && it.nivelIntensidade == level }
            assertTrue("Grupo deve manter cartas disponíveis no nível $level (atual=$groupAtLevel)", groupAtLevel >= 10)
            assertTrue("Festa deve manter cartas disponíveis no nível $level (atual=$partyAtLevel)", partyAtLevel >= 10)
        }
    }

    @Test
    fun testVoiceCorrectedCardsUseThirdPersonPlayerAndTargetWithoutFirstPersonLeaks() {
        val byId = UniversalContentLibrary.getAllItems().associateBy { it.id }
        val firstPersonRegex = Regex(
            pattern = """\b(me|meu|minha|meus|minhas|mim|comigo|nosso|nossa|nossos|nossas|eu|estou|estamos|fôssemos|pudéssemos|assistíssemos|recriássemos|passamos|demos|fomos|enviei|sussurro|faço|dormimos|realizamos|sou)\b""",
            option = RegexOption.IGNORE_CASE
        )

        voiceCorrectedIds.forEach { id ->
            val item = byId[id]
            assertNotNull("Carta de voz $id deve existir", item)
            val text = item!!.textTemplate
            assertTrue("$id deve conter [PLAYER]: $text", text.contains("[PLAYER]"))
            assertTrue("$id deve conter [TARGET]: $text", text.contains("[TARGET]"))
            val match = firstPersonRegex.find(text)
            assertTrue(
                "$id não deve conter vazamento de 1ª pessoa (encontrado='${match?.value}' em '$text')",
                match == null
            )
        }

        val truth0417 = byId["TRUTH_0417"]!!
        assertFalse(
            "TRUTH_0417 não deve mencionar 'Nível 5' nem jargão de UI do app",
            truth0417.textTemplate.contains("Nível 5", ignoreCase = true) ||
                truth0417.textTemplate.contains("Nivel 5", ignoreCase = true)
        )
    }

    @Test
    fun testReplacedRewardsEliminateAllFictionalMechanics() {
        val byId = UniversalContentLibrary.getAllItems().associateBy { it.id }
        val forbiddenTerms = listOf(
            "selo virtual", "moedas", "medidor de clímax", "medidor de climax",
            "xp", "cartão virtual", "cartao virtual", "medalha virtual", "sobem de nível", "sobem de nivel"
        )

        replacedRewardIds.forEach { id ->
            val item = byId[id]
            assertNotNull("Recompensa $id deve existir", item)
            val normalized = item!!.textTemplate.lowercase()
            forbiddenTerms.forEach { forbidden ->
                assertFalse(
                    "$id não pode conter mecânica fictícia '$forbidden': ${item.textTemplate}",
                    normalized.contains(forbidden)
                )
            }
            assertTrue("$id deve continuar começando com RECOMPENSA:", item.textTemplate.startsWith("RECOMPENSA:"))
            assertTrue("$id deve referenciar [PLAYER]", item.textTemplate.contains("[PLAYER]"))
        }
    }

    @Test
    fun testCatalogIdsAndMetadataPreservedWithoutDuplicates() {
        val allItems = UniversalContentLibrary.getAllItems()
        val byId = allItems.associateBy { it.id }

        assertEquals("Total de cartas registradas deve ser preservado em 1078", 1078, allItems.size)
        assertEquals("Zero colisões de ID", 0, UniversalContentLibrary.duplicateIdCollisionsCount)
        assertEquals("Zero textos exatos duplicados", 0, UniversalContentLibrary.duplicateExactTextCount)

        // Metadados críticos preservados em TRUTH_0417
        val t0417 = byId["TRUTH_0417"]!!
        assertEquals(4, t0417.nivelIntensidade)
        assertTrue("TRUTH_0417 deve preservar nsfw=true", t0417.nsfw)
        assertTrue("TRUTH_0417 deve preservar premium=true", t0417.premium)
        assertEquals(18, t0417.idadeMinima)
        assertFalse(t0417.adultOnly)
        assertFalse(t0417.isVirtualAdult)
        assertFalse(t0417.requiresPhysicalContact)
        assertTrue(t0417.remoteCompatible)

        // Metadados preservados nas 7 recompensas substituídas
        val r0002 = byId["REWARD_0002"]!!
        assertEquals(1, r0002.nivelIntensidade)
        assertFalse(r0002.nsfw)
        assertFalse(r0002.requiresPhysicalContact)
        assertTrue(r0002.remoteCompatible)
        assertTrue(r0002.casal && !r0002.grupo && !r0002.festa)

        val r0003 = byId["REWARD_0003"]!!
        assertEquals(1, r0003.nivelIntensidade)
        assertFalse(r0003.nsfw)
        assertFalse(r0003.requiresPhysicalContact)
        assertTrue(r0003.remoteCompatible)
        assertTrue(r0003.casal && !r0003.grupo && !r0003.festa)

        val r0004 = byId["REWARD_0004"]!!
        assertEquals(2, r0004.nivelIntensidade)
        assertFalse(r0004.nsfw)
        assertTrue(r0004.requiresPhysicalContact)
        assertFalse(r0004.remoteCompatible)
        assertEquals(ConsentRequirement.LIGHT_SOCIAL_CONTACT, r0004.consentRequirement)
        assertTrue(r0004.casal && !r0004.grupo && !r0004.festa)

        val r0006 = byId["REWARD_0006"]!!
        assertEquals(1, r0006.nivelIntensidade)
        assertFalse(r0006.nsfw)
        assertFalse(r0006.requiresPhysicalContact)
        assertFalse(r0006.remoteCompatible)
        assertTrue(r0006.casal && r0006.grupo && r0006.festa)

        val r0007 = byId["REWARD_0007"]!!
        assertEquals(1, r0007.nivelIntensidade)
        assertFalse(r0007.nsfw)
        assertTrue(r0007.requiresPhysicalContact)
        assertFalse(r0007.remoteCompatible)
        assertEquals(ConsentRequirement.LIGHT_SOCIAL_CONTACT, r0007.consentRequirement)

        val r0009 = byId["REWARD_0009"]!!
        assertEquals(1, r0009.nivelIntensidade)
        assertFalse(r0009.nsfw)
        assertFalse(r0009.requiresPhysicalContact)
        assertTrue(r0009.remoteCompatible)

        val r0010 = byId["REWARD_0010"]!!
        assertEquals(1, r0010.nivelIntensidade)
        assertFalse(r0010.nsfw)
        assertFalse(r0010.requiresPhysicalContact)
        assertTrue(r0010.remoteCompatible)

        // Metadados preservados em TRUTH_3001..3005 (nível 1, nsfw=true, casal=true, grupo=false, festa=false)
        listOf("TRUTH_3001", "TRUTH_3002", "TRUTH_3003", "TRUTH_3004", "TRUTH_3005").forEach { id ->
            val item = byId[id]!!
            assertEquals(1, item.nivelIntensidade)
            assertTrue("$id deve preservar nsfw=true", item.nsfw)
            assertEquals(18, item.idadeMinima)
            assertFalse(item.adultOnly)
            assertFalse(item.isVirtualAdult)
            assertTrue(item.casal && !item.grupo && !item.festa)
        }
    }
}
