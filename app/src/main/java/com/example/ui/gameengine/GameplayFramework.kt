package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

// =========================================================================
// 1. TURN SYSTEM (SISTEMA DE TURNOS)
// =========================================================================
enum class TurnSystemType(val displayName: String, val icon: String) {
    CASAL("Sequencial Casal", "💑"),
    GRUPO("Sequencial Grupo", "👥"),
    ALEATORIO("Aleatório Dinâmico", "🎲")
}

object TurnSystem {
    /**
     * Dynamically computes the turn sequence for a round based on the selected pattern.
     */
    fun computeTurnOrder(
        players: List<PlayerConfig>,
        type: TurnSystemType,
        currentRound: Int,
        random: Random = Random
    ): List<String> {
        if (players.isEmpty()) return emptyList()
        val ids = players.map { it.id }
        return when (type) {
            TurnSystemType.CASAL, TurnSystemType.GRUPO -> {
                // Return sequential list
                ids
            }
            TurnSystemType.ALEATORIO -> {
                // Shuffle differently each round using currentRound as seed
                val shuffled = ids.toMutableList()
                shuffled.shuffle(java.util.Random(currentRound.toLong() + 42L))
                shuffled
            }
        }
    }
}

// =========================================================================
// 2. EVENT SYSTEM (SISTEMA DE EVENTOS)
// =========================================================================
enum class GameplayEventType(val displayName: String, val description: String, val icon: String) {
    RODADA_DUPLA("🔥 Rodada Dupla", "Todos os participantes entram em ação e jogam nesta rodada simultaneamente!", "🔥"),
    DESAFIO_EXTRA("⚡ Desafio Extra", "O desafio atual vale o dobro de XP e bônus de moedas de prestígio!", "⚡"),
    RECOMPENSA("🎁 Recompensa", "Quem responder com maestria ganha o direito de escolher alguém para pagar uma prenda secreta.", "🎁"),
    MORTE_SUBITA("💀 Morte Súbita", "A recusa nesta rodada acarreta eliminação imediata de metade dos pontos acumulados!", "💀")
}

data class GameplayEvent(
    val type: GameplayEventType,
    val multiplier: Float = 1.0f,
    val isActive: Boolean = true
)

object EventSystem {
    /**
     * Determines whether an event is triggered before the turn begins.
     */
    fun rollRandomEvent(
        intensity: Int,
        probability: Float = 0.35f,
        random: Random = Random
    ): GameplayEvent? {
        if (random.nextFloat() > probability) return null
        val types = GameplayEventType.values()
        val rolledType = types.random(random)
        val mult = when (rolledType) {
            GameplayEventType.DESAFIO_EXTRA -> 2.0f
            GameplayEventType.MORTE_SUBITA -> 0.5f
            else -> 1.0f
        }
        return GameplayEvent(type = rolledType, multiplier = mult)
    }
}

// =========================================================================
// 3. SPECIAL CARD SYSTEM (SISTEMA DE CARTAS ESPECIAIS)
// =========================================================================
enum class SpecialCardType(val displayName: String, val colorHex: String, val effect: String) {
    CARTA_OURO("Carta Ouro", "#FFD700", "Garante imunidade total e concede 100 moedas de prestígio instantâneas."),
    CARTA_VERMELHA("Carta Vermelha", "#FF3366", "Obrigatório realizar um desafio de toque físico imediato de 30 segundos."),
    CARTA_PROIBIDA("Carta Proibida", "#9D00FF", "Sussurre um segredo íntimo profundo ou beba uma dose de castigo."),
    CARTA_SECRETA("Carta Secreta", "#00E5FF", "Responda em sigilo via chat flutuante e esconda sua resposta dos demais."),
    CARTA_PREMIUM("Carta Premium", "#FF007F", "Escolha um jogador para ser seu 'mordomo' de toques carinhosos nas próximas 2 rodadas."),
    CARTA_BLACK("Carta Black", "", "Extremo! O casal deve realizar uma fantasia mútua ou perder a vez.")
}

data class SpecialCard(
    val id: String,
    val type: SpecialCardType,
    val description: String,
    val xpReward: Int
)

object SpecialCardSystem {
    fun drawSpecialCard(intensity: Int, random: Random = Random): SpecialCard {
        val filteredTypes = when (intensity) {
            1, 2 -> listOf(SpecialCardType.CARTA_OURO, SpecialCardType.CARTA_SECRETA)
            3 -> listOf(SpecialCardType.CARTA_OURO, SpecialCardType.CARTA_SECRETA, SpecialCardType.CARTA_VERMELHA)
            4 -> listOf(SpecialCardType.CARTA_VERMELHA, SpecialCardType.CARTA_PROIBIDA, SpecialCardType.CARTA_PREMIUM)
            else -> SpecialCardType.values().toList()
        }
        val type = filteredTypes.random(random)
        val desc = when (type) {
            SpecialCardType.CARTA_OURO -> "Você encontrou o bilhete dourado do romance! Pode pular qualquer pergunta se quiser."
            SpecialCardType.CARTA_VERMELHA -> "Fogo no tabuleiro! Segure a mão do parceiro e faça um beijo ardente."
            SpecialCardType.CARTA_PROIBIDA -> "Seja honesto(a): qual fantasia você tem vergonha de contar?"
            SpecialCardType.CARTA_SECRETA -> "Mostre no celular do parceiro uma foto ou mensagem picante secreta."
            SpecialCardType.CARTA_PREMIUM -> "Diga o que mais te atrai fisicamente no outro agora."
            SpecialCardType.CARTA_BLACK -> "Deite no colo do parceiro e deixe-se ser acariciado(a) com os olhos vendados."
        }
        return SpecialCard(
            id = "card_${random.nextInt(10000)}",
            type = type,
            description = desc,
            xpReward = intensity * 40 + 50
        )
    }
}

// =========================================================================
// 4. CONSEQUENCE SYSTEM (SISTEMA DE CONSEQUÊNCIAS)
// =========================================================================
enum class ConsequenceType(val displayName: String, val icon: String) {
    FISICA("Física (Toques)", "💆‍♂️"),
    SOCIAL("Social (Grupo/Mesa)", "🗣️"),
    ROMANTICA("Romântica (Conexão)", "💖"),
    SENSUAL("Sensual (Calor)", "🔥"),
    EXTREMA("Extrema (Sem Limites)", "☠️")
}

object ConsequenceSystem {
    private val consequences = mapOf(
        ConsequenceType.FISICA to listOf(
            "Massageie as costas do parceiro por 1 minuto sem parar.",
            "Faça cafuné suave no pescoço do outro por 30 segundos.",
            "Carregue seu parceiro no colo por 10 segundos pela sala."
        ),
        ConsequenceType.SOCIAL to listOf(
            "Escolha outro jogador para responder uma verdade íntima em seu lugar.",
            "Imite um animal engraçado até que todos adivinhem o que é.",
            "Segure as mãos de todos da roda por 5 segundos olhando nos olhos."
        ),
        ConsequenceType.ROMANTICA to listOf(
            "Fale três coisas que fazem seu coração acelerar ao olhar para o parceiro.",
            "Dê um beijo de 15 segundos na bochecha do outro enquanto o abraça apertado.",
            "Escreva uma mensagem rápida declarando seu amor no Whatsapp do outro."
        ),
        ConsequenceType.SENSUAL to listOf(
            "Fique a 2 centímetros de distância da boca do parceiro por 20 segundos sem beijar.",
            "Sussurre seu maior desejo sexual secreto no ouvido dele(a).",
            "Morda levemente o lábio inferior do parceiro por 5 segundos."
        ),
        ConsequenceType.EXTREMA to listOf(
            "Tire uma peça de roupa de sua escolha ou beba um gole duplo de castigo.",
            "Deixe o parceiro lamber suavemente um pedacinho de chocolate ou bebida de seu pescoço.",
            "Fique no colo do parceiro até que a próxima rodada termine."
        )
    )

    fun drawConsequence(type: ConsequenceType, intensity: Int, random: Random = Random): String {
        // High intensity might override to SENSUAL or EXTREMA
        val actualType = if (intensity >= 4 && random.nextFloat() < 0.6f) {
            if (intensity == 5) ConsequenceType.EXTREMA else ConsequenceType.SENSUAL
        } else type

        val list = consequences[actualType] ?: consequences[ConsequenceType.ROMANTICA]!!
        return list.random(random)
    }
}

// =========================================================================
// 5. REWARDS SYSTEM (SISTEMA DE RECOMPENSAS)
// =========================================================================
enum class RewardType(val displayName: String, val icon: String) {
    XP("XP Extra", "📈"),
    MOEDAS("Moedas de Prestígio", "🪙"),
    TROFEUS("Troféu do Amor", "🏆"),
    CARTAS("Cartas Adicionais", "🃏"),
    PODERES("Poder Especial", "⚡"),
    DESBLOQUEIOS("Desbloqueios de Pack", "🔓")
}

data class GameplayReward(
    val type: RewardType,
    val amount: Int,
    val description: String
)

object RewardSystem {
    fun rollReward(intensity: Int, random: Random = Random): GameplayReward {
        val types = RewardType.values()
        val type = types.random(random)
        val amt = when (type) {
            RewardType.XP -> intensity * 100 + 50
            RewardType.MOEDAS -> intensity * 15 + 10
            RewardType.TROFEUS -> 1
            RewardType.CARTAS -> 1
            RewardType.PODERES -> 1
            RewardType.DESBLOQUEIOS -> 1
        }
        val desc = when (type) {
            RewardType.XP -> "Parabéns! Ganhou $amt XP de intimidade."
            RewardType.MOEDAS -> "Sucesso! Você coletou $amt Moedas de Prestígio."
            RewardType.TROFEUS -> "Vitória! Você destravou 1 Troféu Temático."
            RewardType.CARTAS -> "Bônus! Ganhou uma carta extra em sua pilha."
            RewardType.PODERES -> "Incrível! Você adquiriu 1 Poder Tático de Ação."
            RewardType.DESBLOQUEIOS -> "Estrela! Desbloqueou uma dica secreta do parceiro."
        }
        return GameplayReward(type, amt, desc)
    }
}

// =========================================================================
// 6. POWER SYSTEM (SISTEMA DE PODERES)
// =========================================================================
enum class PowerType(val displayName: String, val icon: String, val description: String) {
    IGNORAR_PERGUNTA("Ignorar Pergunta", "🛡️", "Permite pular a rodada atual sem sofrer penalidades."),
    TROCAR_DESAFIO("Trocar Desafio", "🔄", "Substitui o desafio atual por outro sorteado aleatoriamente."),
    ROUBAR_PONTO("Roubar Ponto", "💰", "Transfere 50 pontos de pontuação de um rival para você."),
    ROUBAR_RODADA("Roubar Rodada", "🎭", "Tome a vez de jogar do parceiro neste exato momento."),
    INVERTER_ORDEM("Inverter Ordem", "🔁", "Inverte imediatamente o sentido de rotação dos turnos."),
    OBRIGAR_RESPONDER("Obrigar Resposta", "⚡", "Força outro participante a responder/cumprir no seu lugar."),
    DUPLICAR_XP("Duplicar XP", "📈", "Dobra todos os ganhos de XP obtidos nesta rodada."),
    CANCELAR_PUNICAO("Cancelar Punição", "❌", "Cancela instantaneamente a consequência ou castigo ativo.")
}

data class PlayerPowerState(
    val playerId: String,
    val activePowers: MutableList<PowerType> = mutableListOf(PowerType.IGNORAR_PERGUNTA, PowerType.TROCAR_DESAFIO)
)

object PowerSystem {
    val livePlayerPowers = mutableMapOf<String, PlayerPowerState>()

    fun getPowersForPlayer(playerId: String): PlayerPowerState {
        return livePlayerPowers.getOrPut(playerId) { PlayerPowerState(playerId) }
    }

    fun usePower(playerId: String, power: PowerType): Boolean {
        val state = getPowersForPlayer(playerId)
        return if (state.activePowers.contains(power)) {
            state.activePowers.remove(power)
            true
        } else false
    }

    fun grantPower(playerId: String, power: PowerType) {
        getPowersForPlayer(playerId).activePowers.add(power)
    }
}

// =========================================================================
// 7. INTENSITY SYSTEM (SISTEMA DE INTENSIDADE)
// =========================================================================
enum class IntensityLevel(val level: Int, val displayName: String, val icon: String, val desc: String) {
    LEVEL_1(1, "Romântico", "🙂", "Momentos doces, conversas afetuosas e cumplicidade suave."),
    LEVEL_2(2, "Provocativo", "😊", "Flertes, provocações, abraços intensos e sorrisos misteriosos."),
    LEVEL_3(3, "Sensual", "😘", "Toques carinhosos, massagens e sussurros arrepiantes."),
    LEVEL_4(4, "Muito Quente", "🔥", "Carícias ousadas, fetiches e revelações de alta temperatura."),
    LEVEL_5(5, "Sem Censura", "☠️", "Intimidade absoluta, fantasias profundas e sedução extrema.")
}

// State object that represents the fully calculated, dynamic universal intensity information.
data class DynamicIntensityState(
    val level: Int,                      // 1 to 5 (dynamic level)
    val language: String,                // Custom tone & language based on intensity
    val challengeType: String,           // Type of challenge dynamically selected ("mental", "social", "físico", "sensual", "adulto")
    val pacing: String,                  // Pace classification ("Suave", "Fluido", "Intenso")
    val climate: String,                 // Described active climate of the match
    val probQuestion: Float,             // Probability of question
    val probChallenge: Float,            // Probability of challenge
    val probEvent: Float,                // Probability of event
    val probSpecialCard: Float           // Probability of special card
)

object UniversalIntensitySystem {
    fun calculateIntensityState(
        currentRound: Int,
        totalPlayers: Int,
        gameplayMode: GameplayMode,
        sessionProfile: String,
        historyAcceptedCount: Int,
        historySkippedCount: Int,
        playerXp: Int,
        progressionLevel: Int,
        climatePhase: ClimatePhase,
        baseIntensity: Int = 5, // Sovereign session ceiling chosen by the user in setup
        allowAutoEscalation: Boolean = false // Micro-Sprint 2.1: never escalate above authorized intensity without opt-in
    ): DynamicIntensityState {
        // Base intensity from session profile config
        val profileBase = when (sessionProfile.lowercase()) {
            "conversa", "leve" -> 1
            "ação", "divertido" -> 2
            "picante", "quente" -> 3
            else -> 2 // Equilibrado
        }

        // Mode adjustments
        val modeAdjustment = when (gameplayMode) {
            GameplayMode.HARDCORE -> 2
            GameplayMode.CASUAL -> -1
            GameplayMode.LIVRE -> 0
            GameplayMode.BDSM -> 2
            else -> 0
        }

        // Group sessions cap intensity at level 3 (social challenges, selinhos, beijo de língua, colo, olhar nos olhos)
        val isGroupMode = gameplayMode == GameplayMode.FESTA || gameplayMode == GameplayMode.CASUAL || totalPlayers > 2
        val maxAllowedLevel = if (isGroupMode) 3 else 5
        val authorizedCeiling = baseIntensity.coerceIn(1, maxAllowedLevel)

        // Progressive escalation only applies above baseIntensity if players explicitly authorized auto-escalation
        val calculatedLevel = if (allowAutoEscalation) {
            val roundBonus = (currentRound - 1) / 3
            val totalInteractions = historyAcceptedCount + historySkippedCount
            val historyBonus = if (totalInteractions > 0) {
                val ratio = historyAcceptedCount.toFloat() / totalInteractions
                if (ratio >= 0.8f) 1 else if (ratio < 0.4f) -1 else 0
            } else {
                0
            }
            val progressionBonus = if (progressionLevel >= 4) 1 else 0
            (baseIntensity + roundBonus + historyBonus + progressionBonus).coerceIn(1, maxAllowedLevel)
        } else {
            authorizedCeiling
        }

        // Language based on intensity level and session mode
        val language = if (isGroupMode) {
            when (calculatedLevel) {
                1 -> "Leve & Divertida (Perguntas casuais, piadas e quebra-gelo para a galera)"
                2 -> "Social & Dinâmica (Olhar nos olhos, dancinhas, imitações e abraços em grupo)"
                3 -> "Provocação de Grupo (Selinhos, beijo de língua, sentar no colo e desafios de coragem)"
                else -> "Divertida"
            }
        } else {
            when (calculatedLevel) {
                1 -> "Suave & Romântica (Conversas profundas, elogios carinhosos e toque de cumplicidade)"
                2 -> "Descontraída & Curiosa (Perguntas divertidas, flertes leves e quebra de barreiras)"
                3 -> "Provocativa & Instigante (Toques sensoriais, desafios de conexão e risadas cúmplices)"
                4 -> "Ousada & Magnética (Carícias intensas, segredos provocativos e fetiches divertidos)"
                5 -> "Livre & Sensual (Intimidade plena, fantasias profundas e sedução sem censura)"
                else -> "Romântica"
            }
        }

        // Challenge type based on intensity level, players count and active mode
        val challengeType = when {
            totalPlayers > 3 -> {
                if (calculatedLevel <= 2) "social" else if (calculatedLevel == 3) "mental" else "físico"
            }
            gameplayMode == GameplayMode.BDSM -> "adulto"
            else -> {
                when (calculatedLevel) {
                    1 -> "mental"
                    2 -> "social"
                    3 -> "físico"
                    4 -> "sensual"
                    5 -> "adulto"
                    else -> "mental"
                }
            }
        }

        // Pacing (ritmo) of the session
        val pacing = when {
            calculatedLevel <= 2 -> "Suave (Ritmo relaxado para conversas e conexões calmas)"
            calculatedLevel == 3 -> "Fluido (Ritmo dinâmico com desafios interativos)"
            else -> "Intenso (Ação contínua e escalada de temperatura física)"
        }

        // Display climate
        val climate = "${climatePhase.icon} ${climatePhase.displayName}"

        // Probabilities for questions, challenges, events, special cards
        val probQuestion: Float
        val probChallenge: Float
        val probEvent: Float
        val probSpecialCard: Float

        when (calculatedLevel) {
            1 -> {
                probQuestion = 0.60f
                probChallenge = 0.25f
                probEvent = 0.10f
                probSpecialCard = 0.05f
            }
            2 -> {
                probQuestion = 0.50f
                probChallenge = 0.30f
                probEvent = 0.12f
                probSpecialCard = 0.08f
            }
            3 -> {
                probQuestion = 0.40f
                probChallenge = 0.35f
                probEvent = 0.15f
                probSpecialCard = 0.10f
            }
            4 -> {
                probQuestion = 0.30f
                probChallenge = 0.40f
                probEvent = 0.15f
                probSpecialCard = 0.15f
            }
            else -> { // Level 5
                probQuestion = 0.20f
                probChallenge = 0.40f
                probEvent = 0.20f
                probSpecialCard = 0.20f
            }
        }

        return DynamicIntensityState(
            level = calculatedLevel,
            language = language,
            challengeType = challengeType,
            pacing = pacing,
            climate = climate,
            probQuestion = probQuestion,
            probChallenge = probChallenge,
            probEvent = probEvent,
            probSpecialCard = probSpecialCard
        )
    }
}

// =========================================================================
// 8. MOOD/CLIMATE SYSTEM (SISTEMA DE CLIMA)
// =========================================================================
enum class ClimatePhase(val minutesMin: Int, val minutesMax: Int, val displayName: String, val icon: String) {
    LEVE(0, 10, "Gelo Quebrado & Leveza", "🧊"),
    OUSADO(10, 20, "Flerte & Provocação", "😏"),
    FISICO(20, 30, "Aproximação Física", "💆‍♂️"),
    INTIMO(30, 45, "Intimidade & Sedução", "💖"),
    HOT(45, 999, "Modo Hot Absoluto", "🔥")
}

object ClimateSystem {
    fun getClimate(sessionMinutes: Int): ClimatePhase {
        return ClimatePhase.values().find { sessionMinutes in it.minutesMin..it.minutesMax } ?: ClimatePhase.HOT
    }
}

// =========================================================================
// 9. GAME PLAY MODE SYSTEM (SISTEMA DE MODOS)
// =========================================================================
enum class GameplayMode(val displayName: String, val icon: String, val description: String) {
    CASUAL("Modo Casual", "🎈", "Focado em quebrar o gelo e diversão sem pressa."),
    FESTA("Modo Festa", "🎉", "Desafios em grupo, risadas e interações sociais."),
    CASAL("Modo Casal", "💑", "Cumplicidade, intimidade emocional e física para dois."),
    TRISAL("Modo Trisal", "📐", "Ações triangulares balanceadas para três participantes."),
    SWING("Modo Swing", "🍷", "Regras e dinâmicas avançadas para casais liberais."),
    BDSM("Modo BDSM (Premium)", "⛓️", "Foco em jogos de poder, amarras gentis e sensorial."),
    LIVRE("Modo Livre", "🍃", "Sem regras estritas, jogue no seu próprio ritmo."),
    HARDCORE("Modo Hardcore", "😈", "Intensidade máxima em todas as rodadas.")
}

// =========================================================================
// 10. AI SELECTION SYSTEM (SISTEMA DE IA DE SELEÇÃO)
// =========================================================================
data class AiLearningState(
    var skipsCount: Int = 0,
    var favoritePenaltyCount: Int = 0,
    var groupPlayFrequency: Int = 0,
    var hotModeEscalationSpeed: Float = 1.0f // 1.0x standard
) {
    fun updateFromUserAction(action: String) {
        when (action) {
            "skip" -> skipsCount++
            "like_penalty" -> favoritePenaltyCount++
            "group_play" -> groupPlayFrequency++
            "hot_action" -> hotModeEscalationSpeed += 0.1f
        }
    }

    fun computeSmartIntensity(baseIntensity: Int): Int {
        var adjusted = baseIntensity
        if (skipsCount > 3) {
            adjusted = (adjusted - 1).coerceAtLeast(1)
        }
        if (favoritePenaltyCount > 2) {
            adjusted = (adjusted + 1).coerceIn(1, 5)
        }
        return adjusted
    }
}

object AiSelectionEngine {
    val liveLearningState = mutableStateOf(AiLearningState())

    fun trackAction(action: String) {
        val state = liveLearningState.value
        state.updateFromUserAction(action)
        liveLearningState.value = state
    }
}
