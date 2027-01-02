package com.example.ui.gameengine

import com.example.domain.InteractionPreferenceContract
import kotlin.random.Random

/**
 * Termômetro Inteligente de Clima — Rodada Extra da Mesa.
 *
 * Substitui a antiga carta solta de preferência de rodada (ED_WYR_GP_20) por uma mecânica real
 * de inteligência adaptativa:
 * - Lê o padrão recente de Verdades vs Desafios a cada 3 rodadas (quando há desequilíbrio)
 *   ou a cada 4 rodadas (quando o ritmo está equilibrado).
 * - Propõe uma Rodada Extra da Mesa onde o grupo decide entre:
 *   1) Mais Verdades (mantém o nível atual e já dispara uma Verdade para toda a mesa);
 *   2) Manter Equilíbrio (retorna direto à roleta no mesmo nível);
 *   3) Mais Desafios (sobe +1 nível respeitando o plano Premium/gratuito e já dispara um Desafio para toda a mesa).
 * - Respeita estritamente partidas Online/remotas e preferências de contato físico de todos os participantes.
 */
object TableClimatePulseEngine {

    enum class ClimatePulsePattern {
        HEAVY_TRUTHS,
        HEAVY_DARES,
        BALANCED_RHYTHM
    }

    enum class ClimatePulseChoice {
        MORE_TRUTHS,
        KEEP_BALANCE,
        MORE_DARES_ESCALATE
    }

    data class ClimatePulsePrompt(
        val pattern: ClimatePulsePattern,
        val triggerRound: Int,
        val recentTruthCount: Int,
        val recentDareCount: Int,
        val currentIntensity: Int,
        val nextIntensityIfEscalated: Int,
        val canEscalateIntensity: Boolean,
        val isBlockedByFreePlan: Boolean,
        val badgeText: String,
        val headline: String,
        val question: String,
        val insightSummary: String
    )

    data class ClimatePulseResolution(
        val choice: ClimatePulseChoice,
        val newIntensity: Int,
        val didEscalate: Boolean,
        val immediateGroupCardType: String?,
        val feedbackBanner: String
    )

    data class GroupPulseCard(
        val id: String,
        val type: String, // "truth" or "dare"
        val minIntensity: Int,
        val maxIntensity: Int,
        val text: String,
        val requiresPhysicalContact: Boolean = false,
        val remoteCompatible: Boolean = true
    )

    private const val IMBALANCE_MIN_ROUNDS = 3
    private const val BALANCED_CADENCE_ROUNDS = 4

    private val usedGroupCardIds = mutableSetOf<String>()

    fun clearHistory() {
        usedGroupCardIds.clear()
    }

    /**
     * Teto de intensidade para escalada explicitamente aprovada pelo grupo no Check-in de Clima:
     * - Plano gratuito: até nível 3
     * - Plano Premium (ou modo teste liberado): até nível 5
     */
    fun resolvePulseMaxIntensity(isPremium: Boolean): Int {
        return if (isPremium) 5 else 3
    }

    /**
     * Avalia se deve disparar a Rodada Extra da Mesa (Termômetro Inteligente de Clima)
     * com base nas escolhas recentes e na cadência de 3–4 rodadas.
     */
    fun evaluateTrigger(
        recentTurnChoices: List<String>,
        roundsSinceLastPulse: Int,
        currentRound: Int,
        currentIntensity: Int,
        isPremium: Boolean
    ): ClimatePulsePrompt? {
        if (roundsSinceLastPulse < IMBALANCE_MIN_ROUNDS) return null

        val windowSize = roundsSinceLastPulse.coerceIn(IMBALANCE_MIN_ROUNDS, BALANCED_CADENCE_ROUNDS)
        val recentWindow = recentTurnChoices.takeLast(windowSize)
        val truths = recentWindow.count { it.equals("truth", ignoreCase = true) }
        val dares = recentWindow.count { it.equals("dare", ignoreCase = true) }

        val pattern = when {
            (truths >= 2 && dares == 0) || (truths >= 3 && truths > dares * 2) ->
                ClimatePulsePattern.HEAVY_TRUTHS
            (dares >= 2 && truths == 0) || (dares >= 3 && dares > truths * 2) ->
                ClimatePulsePattern.HEAVY_DARES
            else ->
                ClimatePulsePattern.BALANCED_RHYTHM
        }

        // Em ritmo equilibrado, dispara a cada 4 rodadas; em desequilíbrio claro, já dispara na 3ª rodada
        if (pattern == ClimatePulsePattern.BALANCED_RHYTHM && roundsSinceLastPulse < BALANCED_CADENCE_ROUNDS) {
            return null
        }

        val safeCurrent = currentIntensity.coerceIn(1, 5)
        val planMax = resolvePulseMaxIntensity(isPremium)
        val desiredNext = (safeCurrent + 1).coerceAtMost(5)
        val nextIntensity = desiredNext.coerceAtMost(planMax).coerceAtLeast(safeCurrent)
        val canEscalate = nextIntensity > safeCurrent
        val isBlockedByFreePlan = !isPremium && safeCurrent >= planMax && safeCurrent < 5

        val headline = when (pattern) {
            ClimatePulsePattern.HEAVY_TRUTHS ->
                "A mesa está aquecendo nas Verdades!"
            ClimatePulsePattern.HEAVY_DARES ->
                "A mesa está pegando fogo nos Desafios!"
            ClimatePulsePattern.BALANCED_RHYTHM ->
                "Hora de sentir o clima da mesa!"
        }

        val question = when (pattern) {
            ClimatePulsePattern.HEAVY_TRUTHS ->
                "Vocês preferem continuar nas verdades para aprofundar o papo ou virar o jogo para desafios criativos agora?"
            ClimatePulsePattern.HEAVY_DARES ->
                "Vocês querem acelerar ainda mais nos desafios ou dar uma respirada com verdades sinceras para a mesa?"
            ClimatePulsePattern.BALANCED_RHYTHM ->
                "Vocês preferem focar em mais verdades, manter o equilíbrio ou acelerar o clima com desafios criativos?"
        }

        val insightSummary = when (pattern) {
            ClimatePulsePattern.HEAVY_TRUTHS ->
                "Últimas rodadas: $truths Verdade(s) · $dares Desafio(s) · Nível $safeCurrent"
            ClimatePulsePattern.HEAVY_DARES ->
                "Últimas rodadas: $truths Verdade(s) · $dares Desafio(s) · Nível $safeCurrent"
            ClimatePulsePattern.BALANCED_RHYTHM ->
                "Ritmo da mesa: $truths Verdade(s) · $dares Desafio(s) · Nível $safeCurrent"
        }

        return ClimatePulsePrompt(
            pattern = pattern,
            triggerRound = currentRound,
            recentTruthCount = truths,
            recentDareCount = dares,
            currentIntensity = safeCurrent,
            nextIntensityIfEscalated = nextIntensity,
            canEscalateIntensity = canEscalate,
            isBlockedByFreePlan = isBlockedByFreePlan,
            badgeText = "🌡️ RODADA DA MESA · TERMÔMETRO DE CLIMA",
            headline = headline,
            question = question,
            insightSummary = insightSummary
        )
    }

    /**
     * Resolve a escolha do grupo no Check-in de Clima, calculando a nova intensidade
     * e qual carta coletiva imediata será entregue na Rodada Extra.
     */
    fun resolveChoice(
        prompt: ClimatePulsePrompt,
        choice: ClimatePulseChoice
    ): ClimatePulseResolution {
        return when (choice) {
            ClimatePulseChoice.MORE_TRUTHS -> ClimatePulseResolution(
                choice = choice,
                newIntensity = prompt.currentIntensity,
                didEscalate = false,
                immediateGroupCardType = "truth",
                feedbackBanner = "Clima mantido no Nível ${prompt.currentIntensity} · Verdade para a mesa toda!"
            )

            ClimatePulseChoice.KEEP_BALANCE -> ClimatePulseResolution(
                choice = choice,
                newIntensity = prompt.currentIntensity,
                didEscalate = false,
                immediateGroupCardType = null,
                feedbackBanner = "Equilíbrio mantido no Nível ${prompt.currentIntensity}! Voltando para a roleta."
            )

            ClimatePulseChoice.MORE_DARES_ESCALATE -> {
                val next = prompt.nextIntensityIfEscalated
                val escalated = next > prompt.currentIntensity
                val banner = when {
                    escalated ->
                        "Clima elevado para o Nível $next 🔥 · Desafio para a mesa toda!"
                    prompt.isBlockedByFreePlan ->
                        "Níveis 4 e 5 estão disponíveis no Premium — seguindo com Desafio coletivo no Nível $next!"
                    else ->
                        "Clima no máximo (Nível $next) 🔥 · Desafio para a mesa toda!"
                }
                ClimatePulseResolution(
                    choice = choice,
                    newIntensity = next,
                    didEscalate = escalated,
                    immediateGroupCardType = "dare",
                    feedbackBanner = banner
                )
            }
        }
    }

    /**
     * Verifica se todos os participantes da sessão autorizam explicitamente contato físico.
     * Preferência desconhecida ou ausente NUNCA presume autorização.
     */
    fun doAllParticipantsAllowPhysicalContact(players: List<PlayerConfig>): Boolean {
        if (players.isEmpty()) return false
        return players.all { player ->
            val pref = InteractionPreferenceContract.normalize(player.physicalPreference)
            pref != InteractionPreferenceContract.NO_PHYSICAL_CONTACT &&
                pref != InteractionPreferenceContract.UNSPECIFIED
        }
    }

    /**
     * Seleciona uma carta coletiva da Rodada Extra da Mesa compatível com o nível,
     * formato presencial/online e restrições de contato físico de TODOS os jogadores.
     */
    fun selectGroupPulseCard(
        cardType: String,
        intensity: Int,
        isRemoteSession: Boolean,
        allAllowPhysicalContact: Boolean,
        random: Random = Random.Default
    ): GroupPulseCard {
        val safeIntensity = intensity.coerceIn(1, 5)
        val pool = if (cardType.equals("truth", ignoreCase = true)) {
            GROUP_TRUTH_CARDS
        } else {
            GROUP_DARE_CARDS
        }

        val safePool = pool.filter { card ->
            val remoteOk = !isRemoteSession || card.remoteCompatible
            val physicalOk = !card.requiresPhysicalContact || (!isRemoteSession && allAllowPhysicalContact)
            remoteOk && physicalOk
        }.ifEmpty {
            pool.filter { it.remoteCompatible && !it.requiresPhysicalContact }
        }

        val intensityMatched = safePool.filter { safeIntensity in it.minIntensity..it.maxIntensity }
            .ifEmpty {
                safePool.filter { it.minIntensity <= safeIntensity }.ifEmpty { safePool }
            }

        val unseen = intensityMatched.filter { it.id !in usedGroupCardIds }
        val candidates = if (unseen.isNotEmpty()) {
            unseen
        } else {
            usedGroupCardIds.removeAll(intensityMatched.map { it.id }.toSet())
            intensityMatched
        }

        val chosen = candidates[random.nextInt(candidates.size)]
        usedGroupCardIds.add(chosen.id)
        return chosen
    }

    private val GROUP_TRUTH_CARDS: List<GroupPulseCard> = listOf(
        GroupPulseCard(
            id = "PULSE_TRUTH_01",
            type = "truth",
            minIntensity = 1,
            maxIntensity = 2,
            text = "RODADA DA MESA (TODOS RESPONDEM): Em uma frase rápida, qual foi o momento mais inesperado ou engraçado que vocês viveram recentemente?"
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_02",
            type = "truth",
            minIntensity = 1,
            maxIntensity = 2,
            text = "RODADA DA MESA (TODOS RESPONDEM): Se pudessem revelar uma mania secreta que quase ninguém percebe, qual cada pessoa confessaria agora?"
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_03",
            type = "truth",
            minIntensity = 1,
            maxIntensity = 3,
            text = "RODADA DA MESA (TODOS RESPONDEM): Qual primeira impressão errada vocês já tiveram de alguém da roda — e como essa impressão mudou?"
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_04",
            type = "truth",
            minIntensity = 2,
            maxIntensity = 3,
            text = "RODADA DA MESA (TODOS RESPONDEM): Qual pergunta você sempre teve vontade de fazer nesta roda, mas nunca encontrou a abertura certa? Cada pessoa diz a sua!"
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_05",
            type = "truth",
            minIntensity = 2,
            maxIntensity = 4,
            text = "RODADA DA MESA (TODOS RESPONDEM): Qual elogio sincero vocês acham que a mesa precisa ouvir hoje? Cada pessoa dedica uma frase para quem quiser."
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_06",
            type = "truth",
            minIntensity = 3,
            maxIntensity = 4,
            text = "RODADA DA MESA (TODOS RESPONDEM): Qual limite pessoal ou regra de ouro vocês nunca abrem mão em uma conexão ou amizade?"
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_07",
            type = "truth",
            minIntensity = 4,
            maxIntensity = 5,
            text = "RODADA DA MESA (TODOS RESPONDEM): Em um tom sincero e adulto, qual detalhe de atitude, voz ou presença mais desperta interesse em você na hora da conquista?"
        ),
        GroupPulseCard(
            id = "PULSE_TRUTH_08",
            type = "truth",
            minIntensity = 4,
            maxIntensity = 5,
            text = "RODADA DA MESA (TODOS RESPONDEM): Qual foi a situação mais ousada que você já imaginou viver em uma noite especial, mas ainda não tirou do papel?"
        )
    )

    private val GROUP_DARE_CARDS: List<GroupPulseCard> = listOf(
        GroupPulseCard(
            id = "PULSE_DARE_01",
            type = "dare",
            minIntensity = 1,
            maxIntensity = 2,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Em 3, 2, 1, cada pessoa precisa fazer sua melhor expressão de 'segredo descoberto' — quem segurar o riso por último vence a rodada!"
        ),
        GroupPulseCard(
            id = "PULSE_DARE_02",
            type = "dare",
            minIntensity = 1,
            maxIntensity = 2,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Improvisem juntos uma história absurda em sequência — cada pessoa fala exatamente uma frase para continuar a anterior até completar a roda!"
        ),
        GroupPulseCard(
            id = "PULSE_DARE_03",
            type = "dare",
            minIntensity = 2,
            maxIntensity = 3,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Cada pessoa tem 10 segundos para criar um apelido criativo e marcante para o próximo jogador da roda e explicar o motivo sem rir."
        ),
        GroupPulseCard(
            id = "PULSE_DARE_04",
            type = "dare",
            minIntensity = 2,
            maxIntensity = 3,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Na contagem de 3, todo mundo aponta (ou cita em voz alta) quem da mesa tem mais cara de aprontar hoje — o mais votado faz um brinde dramático!"
        ),
        GroupPulseCard(
            id = "PULSE_DARE_05",
            type = "dare",
            minIntensity = 3,
            maxIntensity = 4,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Cada pessoa faz uma declaração provocante ou elogio ousado em apenas 5 palavras olhando firme (ou falando direto na câmera/voz) para alguém da mesa."
        ),
        GroupPulseCard(
            id = "PULSE_DARE_06",
            type = "dare",
            minIntensity = 3,
            maxIntensity = 4,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Troquem de estilo por 1 rodada inteira — cada participante precisa falar com voz de locutor sedutor ou de suspense dramático até a próxima escolha!"
        ),
        GroupPulseCard(
            id = "PULSE_DARE_07",
            type = "dare",
            minIntensity = 4,
            maxIntensity = 5,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Em sequência rápida, cada pessoa lança um convite criativo e envolvente em uma única frase para aquecer o clima da noite — sem repetir palavras-chave!"
        ),
        GroupPulseCard(
            id = "PULSE_DARE_08",
            type = "dare",
            minIntensity = 4,
            maxIntensity = 5,
            text = "DESAFIO DA MESA (TODOS PARTICIPAM): Façam uma rodada relâmpago de olhar fixo (ou tom de voz hipnótico à distância) de 10 segundos: quem desviar ou rir primeiro paga um elogio ousado para a mesa!"
        ),
        GroupPulseCard(
            id = "PULSE_DARE_PHYS_01",
            type = "dare",
            minIntensity = 3,
            maxIntensity = 5,
            text = "DESAFIO DA MESA (PRESENCIAL): Todos fazem um brinde coletivo cruzando os braços ou dando um toque de mãos sincronizado enquanto cada pessoa escolhe uma palavra que define o clima da noite!",
            requiresPhysicalContact = true,
            remoteCompatible = false
        )
    )
}
