package com.example.domain

import androidx.compose.runtime.mutableStateListOf
import com.example.ui.gameengine.GameEngine
import com.example.ui.gameengine.GameSessionConfig
import com.example.ui.gameengine.GameSession
import com.example.ui.gameengine.PlayerConfig
import com.example.ui.gameengine.GameplayMode
import com.example.ui.gameengine.SessionConstitution
import com.example.ui.gameengine.ExperiencePackManager
import com.example.ui.gameengine.ExperienceDirectorAI
import com.example.ui.gameengine.ContentDirectorAI

enum class CatalogType {
    JOGO, EXPERIENCIA, PACK, COLECAO
}

data class CatalogItem(
    val id: String,
    val type: CatalogType,
    val title: String,
    val description: String,
    val tag: String,
    val icon: String,
    val category: String, // e.g., "Romance", "Sensual", "Conversas", "Diversão", "Grupo", "Premium"
    val premium: Boolean = false,
    val isNew: Boolean = false,
    val isReady: Boolean = true
) {
    val gameId: String get() = id
}

object LivingCatalog {
    val items = listOf(
        // JOGOS 100% PRONTOS (FULLY FUNCTIONAL GAMES)
        CatalogItem("truth_or_dare_extreme", CatalogType.JOGO, "Verdade ou Desafio", "Gire a roleta tática da paixão e encare perguntas táticas ou desafios de tirar o fôlego.", "Pronto", "🎲", "Diversão", isReady = true),

        // JOGOS EM BREVE / EM DESENVOLVIMENTO (FUTURO)
        CatalogItem("desire_auction", CatalogType.JOGO, "Leilão de Desejos", "Aposte em suas fantasias preferidas usando fichas de consentimento virtual e leiloeiro.", "Em Breve", "⚖️", "Sensual", premium = true, isReady = false),
        CatalogItem("never_have_i_ever", CatalogType.JOGO, "Eu Nunca / Já Fiz", "O clássico jogo de revelações íntimas, punições divertidas e limites corporais.", "Em Breve", "🃏", "Diversão", isReady = false),
        CatalogItem("fantasy_power", CatalogType.JOGO, "Fantasia & Poder", "Teatro sensorial. Assuma papéis sob regras restritas de movimentos.", "Em Breve", "🎭", "Sensual", isReady = false),
        CatalogItem("roda_sintonia", CatalogType.JOGO, "Roda da Sintonia", "Sorteios lúdicos e desafios rápidos focados em cumplicidade refinada.", "Em Breve", "❤️", "Romance", isReady = false),
        CatalogItem("quem_conhece_melhor", CatalogType.JOGO, "Quem Conhece Melhor", "Um quiz inteligente de perguntas mútuas para testar o nível de conexão do casal.", "Em Breve", "🧠", "Conversas", isReady = false),
        CatalogItem("roleta_amor", CatalogType.JOGO, "Roleta do Amor", "Desafios românticos express decididos pela sorte e pelo toque sutil.", "Em Breve", "🎯", "Romance", isReady = false),
        CatalogItem("cartas_secretas", CatalogType.JOGO, "Cartas Secretas", "Sorteie cartas misteriosas com missões especiais e revelações sutis.", "Em Breve", "💌", "Sensual", isReady = false),
        CatalogItem("desejos_ocultos", CatalogType.JOGO, "Desejos Ocultos", "Revele e vote em preferências e fetiches com total segurança e consentimento.", "Em Breve", "✨", "Sensual", isReady = false),
        CatalogItem("entre_nos", CatalogType.JOGO, "Entre Nós", "Perguntas de intimidade profunda para reacender a paixão mútua.", "Em Breve", "❤️", "Romance", isReady = false),
        CatalogItem("capsula_tempo", CatalogType.JOGO, "Cápsula do Tempo", "Guarde memórias ricas e declare promessas para serem abertas no futuro.", "Em Breve", "🎁", "Conversas", isReady = false),
        CatalogItem("future_poker_desejo", CatalogType.JOGO, "Poker do Desejo", "Aposte fichas e cartas especiais em disputas táticas de poker romântico a dois.", "Em Breve", "🎴", "Sensual", isReady = false, isNew = true),
        CatalogItem("future_dados_sensoriais", CatalogType.JOGO, "Dados Sensoriais 3D", "Gire os dados táteis para sortear carícias, toques e locais do corpo.", "Em Breve", "🎲", "Sensual", isReady = false),
        CatalogItem("future_batalha_amor", CatalogType.JOGO, "Batalha dos Apaixonados", "Desafios em turnos e duelo de cartas onde o perdedor cumpre prendas corporais.", "Em Breve", "⚔️", "Diversão", isReady = false),
        CatalogItem("future_cassino_proibido", CatalogType.JOGO, "Cassino Proibido", "Roleta russa de fantasias, apostas secretas e fetiches aleatórios.", "Em Breve", "🎰", "Sensual", premium = true, isReady = false),
        CatalogItem("future_super_trivia", CatalogType.JOGO, "Super Trivia do Casal", "Quiz competitivo de memórias e episódios marcantes da história do casal.", "Em Breve", "🏆", "Conversas", isReady = false),

        // EXPERIENCIAS & JORNADAS (JOURNEYS)
        CatalogItem("exp_reconexao", CatalogType.EXPERIENCIA, "Reconexão", "Jornada para restabelecer o diálogo aberto e a intimidade emocional profunda.", "Jornada", "❤️", "Romance"),
        CatalogItem("exp_esquentar", CatalogType.EXPERIENCIA, "Esquentar a Noite", "Jornada ousada e picante para explorar a atração física com intensidade.", "Jornada", "🔥", "Sensual"),
        CatalogItem("exp_risadas", CatalogType.EXPERIENCIA, "Dar Boas Risadas", "Perguntas leves, desafios descontraídos e momentos hilários para rir a dois.", "Jornada", "😂", "Diversão"),
        CatalogItem("exp_dormir", CatalogType.EXPERIENCIA, "Antes de Dormir", "Sessão tranquila e calma para desacelerar, agradecer e relaxar antes de dormir.", "Jornada", "🌙", "Conversas"),
        CatalogItem("exp_longa_distancia", CatalogType.EXPERIENCIA, "Longa Distância", "Atividades e dinâmicas perfeitamente adaptadas para casais em conexão virtual.", "Jornada", "✈️", "Longa distância"),
        CatalogItem("exp_festa", CatalogType.EXPERIENCIA, "Festa", "Experiência dinâmica e espontânea para animar encontros com grupos de casais.", "Jornada", "🎉", "Grupo"),
        CatalogItem("exp_cafe", CatalogType.EXPERIENCIA, "Café e Conversa", "Diálogos matinais inspiradores e afetuosos para começar o dia bem conectados.", "Jornada", "☕", "Conversas"),
        CatalogItem("exp_romance", CatalogType.EXPERIENCIA, "Romance", "Uma jornada clássica para desfrutar de carinhos físicos, beijos e elogios.", "Jornada", "💌", "Romance"),

        // PACKS (OCULTOS NA UI)
        CatalogItem("pack_romance", CatalogType.PACK, "Pack Romance", "Para criar cumplicidade calorosa, romântica e acolhedora.", "Pack", "❤️", "Romance"),
        CatalogItem("pack_afeto", CatalogType.PACK, "Pack Afeto", "Reforce o carinho recíproco e declare pequenas notas de admiração.", "Pack", "🌸", "Romance"),
        CatalogItem("pack_sensorial", CatalogType.PACK, "Pack Sensorial", "Massagens suaves, toques intencionais e momentos de velas acesas.", "Pack", "🕯️", "Sensual"),
        CatalogItem("pack_bdsm", CatalogType.PACK, "Pack BDSM", "Regras lúdicas e seguras de dominação, submissão e confiança.", "Pack", "⛓️", "Sensual"),

        // COLECOES (OCULTAS NA UI)
        CatalogItem("col_romance", CatalogType.COLECAO, "Romance", "Experiências e jogos focados em afeto e cumplicidade profunda.", "Coleção", "❤️", "Romance"),
        CatalogItem("col_sensual", CatalogType.COLECAO, "Sensual", "Para explorar a intimidade e a atração com provocações quentes.", "Coleção", "🔥", "Sensual")
    )

    // In-memory Favorites & Recently Used
    val favoriteIds = mutableStateListOf<String>("truth_or_dare_extreme", "exp_reconexao")
    val recentIds = mutableStateListOf<String>("never_have_i_ever", "exp_esquentar")

    fun toggleFavorite(id: String) {
        if (favoriteIds.contains(id)) {
            favoriteIds.remove(id)
        } else {
            favoriteIds.add(id)
        }
    }

    fun addRecent(id: String) {
        recentIds.remove(id)
        recentIds.add(0, id)
        if (recentIds.size > 8) {
            recentIds.removeAt(recentIds.size - 1)
        }
    }

    fun launchGameDirectly(gameId: String, onNavigate: () -> Unit) {
        // Resolve target plugin ID to real plugin
        val resolvedId = when (gameId) {
            "never_have_i_ever" -> "never_have_i_ever"
            "fantasy_power" -> "fantasy_power"
            "desire_auction" -> "desire_auction"
            else -> "truth_or_dare_extreme"
        }

        val defaultPlayers = listOf(
            PlayerConfig("thiago", "Thiago", "Thiago", "Masculino", avatarColor = "#EC4899"),
            PlayerConfig("larissa", "Larissa", "Larissa", "Feminino", avatarColor = "#FBBF24")
        )
        
        val sessionConfig = GameSessionConfig(
            players = defaultPlayers,
            playerOrder = defaultPlayers.map { it.id },
            whoStarts = "thiago",
            rounds = 10,
            timeLimitSeconds = 30,
            penaltiesEnabled = true,
            rewardsEnabled = true,
            gameplayMode = GameplayMode.CASAL,
            sessionProfile = "Equilibrado",
            baseIntensity = 3,
            activePackIds = listOf("pack_romantic")
        )
        val newSession = GameSession(
            gameId = resolvedId,
            config = sessionConfig,
            currentRound = 1,
            activeTurnIndex = 0
        )
        
        SessionConstitution.activeSession = newSession
        ExperiencePackManager.syncActivePacks(listOf("pack_romantic"))
        ExperienceDirectorAI.resetDirector(3f)
        ContentDirectorAI.resetDirector()
        
        addRecent(gameId)
        onNavigate()
    }

    fun launchExperienceDirectly(experienceId: String, onNavigate: () -> Unit) {
        val packs = when (experienceId) {
            "exp_reconexao" -> listOf("pack_romantic")
            "exp_esquentar" -> listOf("pack_spicy", "pack_bdsm")
            "exp_risadas" -> listOf("pack_party")
            "exp_dormir" -> listOf("pack_perguntas_profundas")
            "exp_longa_distancia" -> listOf("pack_party")
            "exp_festa" -> listOf("pack_festa")
            "exp_cafe" -> listOf("pack_perguntas_profundas")
            "exp_romance" -> listOf("pack_romance", "pack_afeto")
            else -> listOf("pack_romantic")
        }

        val mappedGameId = when (experienceId) {
            "exp_esquentar" -> "desire_auction"
            "exp_risadas" -> "never_have_i_ever"
            "exp_reconexao" -> "truth_or_dare_extreme"
            "exp_dormir" -> "truth_or_dare_extreme"
            "exp_longa_distancia" -> "never_have_i_ever"
            "exp_festa" -> "truth_or_dare_extreme"
            "exp_cafe" -> "truth_or_dare_extreme"
            "exp_romance" -> "truth_or_dare_extreme"
            else -> "truth_or_dare_extreme"
        }

        val intensity = when (experienceId) {
            "exp_reconexao" -> 2
            "exp_esquentar" -> 4
            "exp_risadas" -> 2
            "exp_dormir" -> 1
            "exp_longa_distancia" -> 3
            "exp_festa" -> 3
            "exp_cafe" -> 1
            "exp_romance" -> 3
            else -> 3
        }

        val profile = when (experienceId) {
            "exp_reconexao" -> "Romântico"
            "exp_esquentar" -> "Picante"
            "exp_risadas" -> "Divertido"
            "exp_dormir" -> "Aconchegante"
            "exp_longa_distancia" -> "Moderado"
            "exp_festa" -> "Festa"
            "exp_cafe" -> "Diálogo"
            "exp_romance" -> "Romântico"
            else -> "Equilibrado"
        }

        val defaultPlayers = listOf(
            PlayerConfig("thiago", "Thiago", "Thiago", "Masculino", avatarColor = "#EC4899"),
            PlayerConfig("larissa", "Larissa", "Larissa", "Feminino", avatarColor = "#FBBF24")
        )
        
        val sessionConfig = GameSessionConfig(
            players = defaultPlayers,
            playerOrder = defaultPlayers.map { it.id },
            whoStarts = "thiago",
            rounds = 12,
            timeLimitSeconds = 30,
            penaltiesEnabled = true,
            rewardsEnabled = true,
            gameplayMode = GameplayMode.CASAL,
            sessionProfile = profile,
            baseIntensity = intensity,
            activePackIds = packs
        )
        val newSession = GameSession(
            gameId = mappedGameId,
            config = sessionConfig,
            currentRound = 1,
            activeTurnIndex = 0
        )
        
        SessionConstitution.activeSession = newSession
        ExperiencePackManager.syncActivePacks(packs)
        ExperienceDirectorAI.resetDirector(intensity.toFloat())
        ContentDirectorAI.resetDirector()
        
        addRecent(experienceId)
        onNavigate()
    }
}
