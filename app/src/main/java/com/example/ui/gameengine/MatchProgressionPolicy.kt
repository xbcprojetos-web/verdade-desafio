package com.example.ui.gameengine

import com.example.domain.premium.PremiumManager

/**
 * MICRO-SPRINT 2.1 — Política de Progressão, Nível da Mesa e Continuidade de Partida.
 *
 * Responsabilidades:
 * 1. Usar o nível dos jogadores (inclusive em mesas mistas com níveis diferentes)
 *    para orientar a experiência de forma suave sem nunca reduzir o acervo disponível.
 * 2. Garantir que a intensidade nunca seja elevada automaticamente acima do teto
 *    autorizado pelos jogadores.
 * 3. Preservar as regras comerciais legítimas do VIP (modos/packs/intensidades 4-5)
 *    sem interromper uma partida ativa por limite artificial de rodadas.
 */
object MatchProgressionPolicy {

    enum class GuidanceTier(val displayName: String) {
        INICIANTE("Iniciante"),
        INTERMEDIARIO("Intermediário"),
        EXPERIENTE("Experiente")
    }

    data class TableLevelProfile(
        val minLevel: Int,
        val maxLevel: Int,
        val averageLevel: Float,
        val activePlayerLevel: Int,
        val isMixedLevelTable: Boolean,
        val guidanceTier: GuidanceTier,
        val recommendedStartingIntensity: Int
    )

    /**
     * Invariante do Micro-Sprint 2.1: nenhuma partida ativa é bloqueada por quantidade de rodadas.
     */
    fun shouldBlockMidMatchForRoundCount(roundNumber: Int): Boolean = false

    /**
     * Retorna o teto de intensidade compatível com o modo e o plano do usuário.
     */
    fun maxAllowedIntensity(
        isPremium: Boolean,
        gameplayMode: GameplayMode,
        totalPlayers: Int = 2
    ): Int {
        val isGroupOrParty = gameplayMode == GameplayMode.FESTA ||
            gameplayMode == GameplayMode.CASUAL ||
            totalPlayers > 2
        val modeMax = if (isGroupOrParty) 3 else 5
        val planMax = if (isPremium) 5 else 3
        return minOf(modeMax, planMax)
    }

    /**
     * Resolve a intensidade efetiva autorizada para seleção de conteúdo.
     * Nunca excede [requestedIntensity] sem autorização explícita ([autoEscalateAuthorized]).
     */
    fun resolveAuthorizedIntensity(
        requestedIntensity: Int,
        gameplayMode: GameplayMode,
        totalPlayers: Int = 2,
        isPremium: Boolean = PremiumManager.isPremiumUser(),
        autoEscalateAuthorized: Boolean = false
    ): Int {
        val safeRequested = requestedIntensity.coerceIn(1, 5)
        val hardCap = maxAllowedIntensity(
            isPremium = isPremium,
            gameplayMode = gameplayMode,
            totalPlayers = totalPlayers
        )
        return if (autoEscalateAuthorized) {
            safeRequested.coerceAtMost(hardCap)
        } else {
            safeRequested.coerceAtMost(hardCap)
        }
    }

    /**
     * Calcula o perfil de progressão da mesa a partir de todos os participantes.
     * Suporta mesas com jogadores de níveis distintos sem quebrar a seleção de conteúdo.
     */
    fun resolveTableLevelProfile(
        players: List<PlayerConfig>,
        activePlayerNameOrId: String? = null,
        fallbackProfileLevel: Int = 1
    ): TableLevelProfile {
        val levels = players.map { it.playerLevel.coerceAtLeast(1) }
            .ifEmpty { listOf(fallbackProfileLevel.coerceAtLeast(1)) }
        val minLvl = levels.minOrNull() ?: 1
        val maxLvl = levels.maxOrNull() ?: 1
        val avgLvl = levels.average().toFloat()

        val activeLvl = if (!activePlayerNameOrId.isNullOrBlank()) {
            players.firstOrNull {
                it.id.equals(activePlayerNameOrId, ignoreCase = true) ||
                    it.nickname.equals(activePlayerNameOrId, ignoreCase = true) ||
                    it.name.equals(activePlayerNameOrId, ignoreCase = true)
            }?.playerLevel?.coerceAtLeast(1) ?: avgLvl.toInt().coerceAtLeast(1)
        } else {
            avgLvl.toInt().coerceAtLeast(1)
        }

        val isMixed = (maxLvl - minLvl) >= 2
        // Em mesas mistas, ancora a orientação suavemente entre o nível do jogador ativo e a média da mesa
        val effectiveGuidance = if (isMixed) {
            ((activeLvl + minLvl + avgLvl) / 3f)
        } else {
            avgLvl
        }

        val tier = when {
            effectiveGuidance < 2.5f -> GuidanceTier.INICIANTE
            effectiveGuidance < 5.0f -> GuidanceTier.INTERMEDIARIO
            else -> GuidanceTier.EXPERIENTE
        }

        // Sugestão inicial conservadora (apenas orientação; nunca eleva intensidade automaticamente)
        val recommendedStart = when (tier) {
            GuidanceTier.INICIANTE -> 1
            GuidanceTier.INTERMEDIARIO -> 2
            GuidanceTier.EXPERIENTE -> 3
        }

        return TableLevelProfile(
            minLevel = minLvl,
            maxLevel = maxLvl,
            averageLevel = avgLvl,
            activePlayerLevel = activeLvl,
            isMixedLevelTable = isMixed,
            guidanceTier = tier,
            recommendedStartingIntensity = recommendedStart
        )
    }

    /**
     * Sinal suave de curadoria por nível do jogador/mesa dentro do pool já autorizado.
     * NUNCA exclui cartas do acervo disponível — apenas ajusta levemente a afinidade.
     */
    fun computeLevelGuidanceScoreDelta(
        itemCategory: String,
        itemIntensity: Int,
        profile: TableLevelProfile,
        authorizedIntensity: Int
    ): Float {
        val clampedItemIntensity = itemIntensity.coerceIn(1, 5)
        val clampedAuth = authorizedIntensity.coerceIn(1, 5)

        return when (profile.guidanceTier) {
            GuidanceTier.INICIANTE -> {
                when {
                    clampedItemIntensity <= minOf(2, clampedAuth) &&
                        itemCategory in setOf("Pergunta", "Você Prefere", "Ação Física", "Ação Romântica") -> 18f
                    clampedItemIntensity == clampedAuth && clampedAuth >= 3 -> -8f
                    else -> 0f
                }
            }
            GuidanceTier.INTERMEDIARIO -> {
                if (clampedItemIntensity in maxOf(1, clampedAuth - 1)..clampedAuth) 12f else 0f
            }
            GuidanceTier.EXPERIENTE -> {
                if (clampedItemIntensity == clampedAuth) 20f
                else if (clampedItemIntensity == (clampedAuth - 1).coerceAtLeast(1)) 8f
                else 0f
            }
        }
    }
}
