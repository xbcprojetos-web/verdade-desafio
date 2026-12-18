package com.example.ui.gameengine

import kotlin.random.Random

// Represents the universal rule types available in the platform
enum class RuleType {
    TURN_BASED,
    ROUND_LIMIT,
    ELIMINATION,
    COUPLE_COOPERATIVE,
    TEAM_BATTLE,
    SURVIVAL,
    CHALLENGE_STREAK,
    ESC_INTENSITY // Escalating Intensity
}

// Special transient events during a session
enum class GameRuleEvent {
    SURPRISE_ROUND,
    PENALTY_TRIGGERED,
    REWARD_TRIGGERED,
    DOUBLE_POINTS,
    COUPLE_SWAP,
    EXTRA_CHALLENGE,
    BONUS_TURN,
    SAFE_ZONE
}

// Condition parameters for rules
data class RuleCondition(
    val triggerRound: Int = -1,
    val minScore: Int = 0,
    val intensityThreshold: Int = 1,
    val probability: Float = 0.2f
)

// Dynamic structure for penalty/reward instances
data class GameSanction(
    val id: String,
    val title: String,
    val description: String,
    val intensityLevel: Int, // 1 to 5
    val xpCostOrReward: Int
)

object RuleEngine {
    // Shared list of generic, reusable penalties
    val basePenalties = listOf(
        GameSanction("p_1", "Beijo de Castigo", "Dê um selinho de 5 segundos no parceiro.", 1, -10),
        GameSanction("p_2", "Massagem Rápida", "Faça uma massagem de 30 segundos nos ombros do parceiro.", 2, -15),
        GameSanction("p_3", "Segredo Revelado", "Conte um segredo engraçado ou pague uma rodada de bebida.", 2, -15),
        GameSanction("p_4", "Olhar Magnético", "Fique 1 minuto olhando nos olhos do parceiro sem rir.", 3, -20),
        GameSanction("p_5", "Sussurro Ousado", "Sussurre uma fantasia picante no ouvido do parceiro.", 4, -30),
        GameSanction("p_6", "Desafio de Toque", "Passe a mão levemente no pescoço do parceiro por 15 segundos.", 4, -30),
        GameSanction("p_7", "Intimidade Total", "Faça uma carícia ousada no parceiro ou retire uma peça de roupa.", 5, -50)
    )

    // Shared list of generic, reusable rewards
    val baseRewards = listOf(
        GameSanction("r_1", "Vantagem do Toque", "Ganhe o direito de receber um cafuné de 1 minuto.", 1, 15),
        GameSanction("r_2", "Carta do Poder", "Você pode pular o próximo desafio sem penalidades.", 2, 25),
        GameSanction("r_3", "Multiplicador Ativo", "Seus pontos da próxima rodada são dobrados.", 2, 30),
        GameSanction("r_4", "Abraço Caloroso", "Receba um abraço apertado de 30 segundos.", 3, 35),
        GameSanction("r_5", "Massagem Completa", "Arrematou o direito de receber uma massagem relaxante pós-jogo.", 4, 50),
        GameSanction("r_6", "Desejo Realizado", "Escolha um desejo leve para seu parceiro realizar agora.", 4, 60),
        GameSanction("r_7", "Comando Supremo", "Seu parceiro deve obedecer a uma ordem íntima moderada.", 5, 80)
    )

    /**
     * Evaluates active rules and decides if a surprise event or sanction is triggered
     */
    fun evaluateTurn(
        currentRound: Int,
        playerStreak: Int,
        config: GameSessionConfig,
        randomSeed: Random = Random
    ): List<GameRuleEvent> {
        val events = mutableListOf<GameRuleEvent>()

        // 1. Check Surprise Round probability
        if (currentRound > 1 && randomSeed.nextFloat() < 0.25f) {
            events.add(GameRuleEvent.SURPRISE_ROUND)
        }

        // 2. Multipliers on high streak
        if (playerStreak >= 3) {
            events.add(GameRuleEvent.DOUBLE_POINTS)
        }

        // 3. Couple swap / dynamic position swapping
        if (config.players.size >= 4 && randomSeed.nextFloat() < 0.15f) {
            events.add(GameRuleEvent.COUPLE_SWAP)
        }

        // 4. Random bonus turn
        if (randomSeed.nextFloat() < 0.08f) {
            events.add(GameRuleEvent.BONUS_TURN)
        }

        return events
    }

    /**
     * Obtains a penalty appropriate for the session settings and active intensity level
     */
    fun getRandomPenalty(intensity: Int, randomSeed: Random = Random): GameSanction {
        val options = basePenalties.filter { it.intensityLevel == intensity }
        if (options.isEmpty()) return basePenalties.random(randomSeed)
        return options.random(randomSeed)
    }

    /**
     * Obtains a reward appropriate for the session settings and active intensity level
     */
    fun getRandomReward(intensity: Int, randomSeed: Random = Random): GameSanction {
        val options = baseRewards.filter { it.intensityLevel == intensity }
        if (options.isEmpty()) return baseRewards.random(randomSeed)
        return options.random(randomSeed)
    }

    /**
     * Calculates score with custom multipliers based on streak and rules
     */
    fun calculateScore(
        basePoints: Int,
        streak: Int,
        hasDoublePointsEvent: Boolean,
        hasPenaltiesEnabled: Boolean
    ): Int {
        var multiplier = 1.0f
        if (streak >= 3) multiplier += 0.5f
        if (streak >= 5) multiplier += 1.0f
        if (hasDoublePointsEvent) multiplier *= 2.0f
        
        val penaltyReduction = if (hasPenaltiesEnabled) 1.0f else 0.8f // Less reward if penalties are off
        
        return (basePoints * multiplier * penaltyReduction).toInt()
    }
}
