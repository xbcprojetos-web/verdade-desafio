package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateMapOf
import kotlin.random.Random

/**
 * Níveis de Interação do Adaptive Interaction Engine (Sprint 80 / Reconstrução Editorial)
 */
enum class InteractionLevel(val emoji: String, val displayName: String, val description: String) {
    LIVRE("🤝", "Contato Livre", "Aceita qualquer desafio permitido pelo nível da sessão (físicos, sensuais, etc.)."),
    MODERADO("🙂", "Contato Moderado", "Aceita apenas contato social leve (abraços sociais, selfies, toques no ombro, etc.)."),
    SEM_CONTATO("🚫", "Sem Contato Físico", "Nenhum desafio de contato físico ou toque é permitido.")
}

/**
 * Adaptive Interaction Engine (Motor Inteligente de Interações)
 * Responsável por gerenciar as preferências de interação entre participantes
 * e adaptar de forma dinâmica, variada e sem repetição o conteúdo dos desafios quando necessário.
 *
 * Prioridade no pipeline: o ContentDirectorAI seleciona primeiro cartas nativamente compatíveis
 * no acervo preservando intensidade e objetivo emocional; este motor atua como camada segura
 * de adaptação não repetitiva caso uma carta física chegue à formatação.
 */
object AdaptiveInteractionEngine {

    val matrix = mutableStateMapOf<Pair<String, String>, InteractionLevel>()
    private val recentAdaptedTemplates = ArrayDeque<String>()

    fun clearMatrix() {
        matrix.clear()
        recentAdaptedTemplates.clear()
    }

    fun clearAdaptationHistory() {
        recentAdaptedTemplates.clear()
    }

    fun setInteraction(fromPlayerId: String, toPlayerId: String, level: InteractionLevel) {
        if (fromPlayerId != toPlayerId) {
            matrix[Pair(fromPlayerId, toPlayerId)] = level
        }
    }

    fun getInteraction(fromPlayerId: String, toPlayerId: String): InteractionLevel {
        return matrix[Pair(fromPlayerId, toPlayerId)] ?: InteractionLevel.LIVRE
    }

    fun getEffectiveInteraction(player1Id: String, player2Id: String): InteractionLevel {
        if (player1Id == player2Id) return InteractionLevel.LIVRE
        val level1 = matrix[Pair(player1Id, player2Id)] ?: InteractionLevel.LIVRE
        val level2 = matrix[Pair(player2Id, player1Id)] ?: InteractionLevel.LIVRE

        return when {
            level1 == InteractionLevel.SEM_CONTATO || level2 == InteractionLevel.SEM_CONTATO -> InteractionLevel.SEM_CONTATO
            level1 == InteractionLevel.MODERADO || level2 == InteractionLevel.MODERADO -> InteractionLevel.MODERADO
            else -> InteractionLevel.LIVRE
        }
    }

    private fun pickFreshVariant(variants: List<String>): String {
        val unseen = variants.filter { it !in recentAdaptedTemplates }
        val chosen = if (unseen.isNotEmpty()) {
            unseen[Random.nextInt(unseen.size)]
        } else {
            val notLast = variants.filter { it != recentAdaptedTemplates.lastOrNull() }.ifEmpty { variants }
            notLast[Random.nextInt(notLast.size)]
        }
        recentAdaptedTemplates.addLast(chosen)
        if (recentAdaptedTemplates.size > 16) {
            recentAdaptedTemplates.removeFirst()
        }
        return chosen
    }

    /**
     * Adapta dinamicamente o texto do desafio baseado no nível de interação efetivo da dupla,
     * preservando intensidade emocional/ousadia verbal sem cair em textos repetitivos.
     *
     * Regras absolutas:
     * 1. Uma VERDADE (Pergunta / Você Prefere / Eu Nunca / Verdade Adulta Virtual) NUNCA é transformada
     *    em desafio físico ou de contato — permanece integralmente verbal.
     * 2. Qualquer atividade que já não exija contato físico é preservada intacta (nunca introduz toque).
     * 3. Em modo remoto (`isRemote == true`), nunca introduz contato físico nem comandos presenciais.
     */
    fun adaptChallengeText(
        originalText: String,
        activePlayerName: String,
        targetPlayerName: String,
        activePlayerId: String,
        targetPlayerId: String,
        intensityLevel: Int = 2,
        experienceFamily: ExperienceFamily? = null,
        itemCategory: String = "Desafio",
        isRemote: Boolean = false
    ): String {
        val catLower = itemCategory.trim().lowercase()
        val isTruthOrVerbalOnlyCategory = catLower in setOf(
            "pergunta",
            "você prefere",
            "eu nunca",
            "verdade",
            "verdade adulta virtual",
            "narrativa",
            "quebra-gelo"
        )
        if (isTruthOrVerbalOnlyCategory) {
            return originalText
        }

        val effectiveLevel = getEffectiveInteraction(activePlayerId, targetPlayerId)
        if (effectiveLevel == InteractionLevel.LIVRE) {
            return originalText
        }

        // Se o texto original já não exige contato físico (em SEM_CONTATO ou MODERADO), preserva-o integralmente!
        val requiresTouch = ContentTaxonomyClassifier.requiresPhysicalContact(
            text = originalText,
            category = itemCategory,
            tags = emptyList()
        )
        if (!requiresTouch) {
            return originalText
        }

        val textLower = originalText.lowercase()
        val target = targetPlayerName.ifBlank { "o outro participante" }
        val player = activePlayerName.ifBlank { "Jogador" }

        if (effectiveLevel == InteractionLevel.SEM_CONTATO || isRemote) {
            val pool = when {
                intensityLevel >= 4 || experienceFamily in setOf(ExperienceFamily.INTIMIDADE_ADULTA, ExperienceFamily.SEDUCAO, ExperienceFamily.OUSADIA) -> listOf(
                    "$player, sem encostar, descreva em 20 segundos a cena mais ousada que você imaginaria num filme estrelado por você e $target.",
                    "$player, faça uma pergunta direta e sem filtro para $target sobre um limite que ele(a) já teve curiosidade de testar.",
                    "$player, usando apenas o tom de voz, diga para $target uma frase de puro flerte digna de cena de cinema.",
                    "$player, revele para $target qual detalhe de atitude ou olhar dele(a) mais gera química imediata em você.",
                    "$player, conte uma confissão ousada que você nunca contou nesta rodada e desafie $target a reagir em apenas uma palavra.",
                    "$player, narre em voz calma um convite criativo e provocante para um encontro perfeito com $target, sem usar clichês."
                )
                textLower.contains("beije") || textLower.contains("beijo") || textLower.contains("sedu") -> listOf(
                    "$player, diga em voz alta o detalhe do jeito ou sorriso de $target que mais chama atenção e explique o porquê.",
                    "$player, crie uma cantada bem-humorada e original sob medida para $target e entregue com total confiança.",
                    "$player, escolha uma música que combine com a energia de $target e conte em que cena ela tocaria.",
                    "$player, faça um discurso de 15 segundos defendendo por que $target seria a melhor dupla para qualquer aventura."
                )
                textLower.contains("abraço") || textLower.contains("abrace") || textLower.contains("colo") || textLower.contains("carinho") -> listOf(
                    "$player, conte uma lembrança real em que $target melhorou o seu dia ou fez você dar boas risadas.",
                    "$player, revele qual foi a primeira impressão marcante que você teve ao conhecer $target e como ela mudou.",
                    "$player, dedique um brinde criativo a $target destacando uma qualidade rara que você admira nele(a).",
                    "$player, descreva em três palavras a melhor energia que $target traz para a convivência."
                )
                textLower.contains("massagem") || textLower.contains("massageie") || textLower.contains("toque") || textLower.contains("mão") -> listOf(
                    "$player, conduza 15 segundos de relaxamento guiado apenas com a voz para $target, como se fosse narrador de um spa de luxo.",
                    "$player, improvise um trailer de cinema de 20 segundos sobre a amizade ou história de vocês com $target.",
                    "$player, invente um desafio mental rápido de 3 perguntas relâmpago para testar o quanto $target te conhece.",
                    "$player, imite a reação clássica de $target diante de uma situação inesperada até arrancar um sorriso."
                )
                else -> listOf(
                    "$player, proponha um dilema criativo de 'Você Prefere' inventado na hora para $target responder sem enrolar.",
                    "$player, crie uma manchete de jornal engraçada resumindo uma aventura fictícia sua com $target.",
                    "$player, faça uma rodada relâmpago de 10 segundos: diga 5 coisas que combinam perfeitamente com a personalidade de $target.",
                    "$player, improvise um conselho dramático de novela para $target como se fossem personagens de TV."
                )
            }
            return pickFreshVariant(pool)
        }

        if (effectiveLevel == InteractionLevel.MODERADO) {
            val needsModeration = textLower.contains("beij") ||
                textLower.contains("colo") ||
                textLower.contains("massag") ||
                textLower.contains("sensual") ||
                textLower.contains("sedu") ||
                textLower.contains("pescoço") ||
                textLower.contains("pescoco") ||
                textLower.contains("coxa") ||
                textLower.contains("cintura") ||
                textLower.contains("mord") ||
                textLower.contains("lamb") ||
                textLower.contains("tapa") ||
                textLower.contains("roupa") ||
                textLower.contains("lingerie")

            if (!needsModeration) {
                return originalText
            }

            val moderatePool = listOf(
                "$player, dê um abraço social animado de 5 segundos em $target e digam ao mesmo tempo uma palavra que define a parceria de vocês.",
                "$player, invente com $target um cumprimento secreto de 3 movimentos com as mãos em até 15 segundos.",
                "$player, faça um 'toca aqui' cinematográfico com $target e façam uma pose de capa de revista juntos.",
                "$player, encoste o ombro com $target em pose de dupla invencível e façam um brinde simbólico à rodada.",
                "$player, faça uma reverência dramática para $target e ofereça a mão para um giro rápido de dança divertida de 10 segundos.",
                "$player, dê dois tapinhas amigáveis no ombro de $target e lance uma frase motivacional exagerada de técnico de futebol."
            )
            return pickFreshVariant(moderatePool)
        }

        return originalText
    }
}
