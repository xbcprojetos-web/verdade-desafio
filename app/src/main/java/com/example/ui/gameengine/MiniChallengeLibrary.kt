package com.example.ui.gameengine

/**
 * SPRINT 9.0 — MINI DESAFIOS (BIBLIOTECA)
 * Desafios rápidos de apenas uma rodada, independentes do banco principal.
 */
data class MiniChallenge(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val durationSeconds: Int = 30,
    val xpReward: Int = 50,
    val category: String = "Rápido"
)

object MiniChallengeLibrary {
    val challenges = listOf(
        MiniChallenge(
            id = "mc_blink",
            title = "Duelo de Piscadelas",
            description = "👀 Quem piscar primeiro perde!",
            icon = "👀",
            durationSeconds = 30,
            xpReward = 40
        ),
        MiniChallenge(
            id = "mc_laugh",
            title = "Desafio do Riso",
            description = "😂 Quem fizer o outro rir primeiro vence!",
            icon = "😂",
            durationSeconds = 40,
            xpReward = 50
        ),
        MiniChallenge(
            id = "mc_silence",
            title = "Silêncio Absoluto",
            description = "🤫 Fiquem 30 segundos em silêncio olhando um para o outro.",
            icon = "🤫",
            durationSeconds = 30,
            xpReward = 40
        ),
        MiniChallenge(
            id = "mc_jokenpo",
            title = "Jokenpô Rápido",
            description = "✋ Pedra, Papel e Tesoura! Quem perder cumpre um microrritual.",
            icon = "✋",
            durationSeconds = 15,
            xpReward = 30
        ),
        MiniChallenge(
            id = "mc_par_impar",
            title = "Par ou Ímpar",
            description = "🎲 Quem ganhar escolhe uma prenda leve para o outro.",
            icon = "🎲",
            durationSeconds = 15,
            xpReward = 30
        ),
        MiniChallenge(
            id = "mc_coin",
            title = "Cara ou Coroa",
            description = "🪙 Sorteie na moeda virtual! Cara dá +30 XP, Coroa cumpre desafio.",
            icon = "🪙",
            durationSeconds = 15,
            xpReward = 35
        ),
        MiniChallenge(
            id = "mc_stare",
            title = "Duelo de Olhares",
            description = "👁 Sustentem o olho no olho sem desviar o olhar por 20 segundos.",
            icon = "👁",
            durationSeconds = 20,
            xpReward = 45
        ),
        MiniChallenge(
            id = "mc_count10",
            title = "Contagem Cega",
            description = "⏱ Conte exatamente 10 segundos mentalmente de olhos fechados e diga 'Já!'.",
            icon = "⏱",
            durationSeconds = 15,
            xpReward = 40
        ),
        MiniChallenge(
            id = "mc_no_no",
            title = "Proibido Dizer 'Não'",
            description = "🤐 Não fale a palavra 'não' durante a próxima rodada inteira!",
            icon = "🤐",
            durationSeconds = 60,
            xpReward = 60
        ),
        MiniChallenge(
            id = "mc_point",
            title = "Apontamento Coletivo",
            description = "🎯 Aponte para alguém ao mesmo tempo no 3, 2, 1! Quem receber mais apontamentos perde.",
            icon = "🎯",
            durationSeconds = 15,
            xpReward = 40
        ),
        MiniChallenge(
            id = "mc_statue",
            title = "Estátua Humana",
            description = "💃 Fiquem totalmente imóveis na posição atual por 20 segundos sem mexer um músculo.",
            icon = "💃",
            durationSeconds = 20,
            xpReward = 45
        ),
        MiniChallenge(
            id = "mc_secret_shake",
            title = "Aperto de Mão Secreto",
            description = "🤝 Inventem um aperto de mão secreto de 3 movimentos em 15 segundos.",
            icon = "🤝",
            durationSeconds = 20,
            xpReward = 50
        )
    )

    private val sessionUsedIds = mutableSetOf<String>()
    private val crossMatchUsedIds = LinkedHashSet<String>()
    private var lastDrawnId: String? = null
    var reshuffleCount: Int = 0
        private set

    fun resetCycle() {
        sessionUsedIds.clear()
        // Preserva histórico entre partidas
    }

    fun clearAllHistory() {
        sessionUsedIds.clear()
        crossMatchUsedIds.clear()
        lastDrawnId = null
        reshuffleCount = 0
    }

    fun getRandomChallenge(): MiniChallenge {
        val poolIds = challenges.map { it.id }.toSet()
        var cyclePool = challenges.filter { it.id !in sessionUsedIds }
        if (cyclePool.isEmpty()) {
            sessionUsedIds.removeAll(poolIds)
            reshuffleCount++
            cyclePool = challenges.filter { it.id != lastDrawnId }.ifEmpty { challenges }.shuffled()
        }

        val unseenAcrossMatches = cyclePool.filter { it.id !in crossMatchUsedIds }
        val eligible = if (unseenAcrossMatches.isNotEmpty()) {
            unseenAcrossMatches
        } else {
            crossMatchUsedIds.removeAll(poolIds)
            cyclePool
        }

        val chosen = eligible.random()
        sessionUsedIds.add(chosen.id)
        crossMatchUsedIds.add(chosen.id)
        lastDrawnId = chosen.id
        return chosen
    }
}
