package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateMapOf
import kotlin.random.Random

/**
 * Níveis de Interação do Adaptive Interaction Engine (Sprint 80)
 */
enum class InteractionLevel(val emoji: String, val displayName: String, val description: String) {
    LIVRE("🤝", "Contato Livre", "Aceita qualquer desafio permitido pelo nível da sessão (físicos, sensuais, etc.)."),
    MODERADO("🙂", "Contato Moderado", "Aceita apenas contato social leve (abraços sociais, selfies, toques no ombro, etc.)."),
    SEM_CONTATO("🚫", "Sem Contato Físico", "Nenhum desafio de contato físico ou toque é permitido.")
}

/**
 * Adaptive Interaction Engine (Motor Inteligente de Interações)
 * Responsável por gerenciar as preferências de interação entre participantes
 * e adaptar de forma dinâmica o conteúdo dos desafios em tempo real.
 */
object AdaptiveInteractionEngine {

    // Matriz de Interação: mapeia de (origemPlayerId, destinoPlayerId) -> Nível de Interação
    // Utiliza IDs ou apelidos para máxima compatibilidade
    val matrix = mutableStateMapOf<Pair<String, String>, InteractionLevel>()

    /**
     * Limpa a matriz de interação (utilizado ao resetar ou iniciar sessões)
     */
    fun clearMatrix() {
        matrix.clear()
    }

    /**
     * Define o nível de interação de um participante para outro
     */
    fun setInteraction(fromPlayerId: String, toPlayerId: String, level: InteractionLevel) {
        if (fromPlayerId != toPlayerId) {
            matrix[Pair(fromPlayerId, toPlayerId)] = level
        }
    }

    /**
     * Obtém o nível de interação configurado de um participante para outro
     */
    fun getInteraction(fromPlayerId: String, toPlayerId: String): InteractionLevel {
        return matrix[Pair(fromPlayerId, toPlayerId)] ?: InteractionLevel.LIVRE
    }

    /**
     * Retorna o nível de interação efetivo (mais restritivo) entre dois participantes
     */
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

    /**
     * Adapta dinamicamente o texto do desafio baseado no nível de interação efetivo da dupla
     */
    fun adaptChallengeText(
        originalText: String,
        activePlayerName: String,
        targetPlayerName: String,
        activePlayerId: String,
        targetPlayerId: String
    ): String {
        val effectiveLevel = getEffectiveInteraction(activePlayerId, targetPlayerId)
        if (effectiveLevel == InteractionLevel.LIVRE) {
            return originalText
        }

        val textLower = originalText.lowercase()

        if (effectiveLevel == InteractionLevel.SEM_CONTATO) {
            // Substituição completa para desafios físicos/de toque sob "Sem Contato"
            return when {
                textLower.contains("beije") || textLower.contains("beijo") -> {
                    "Faça um elogio sincero e profundo para $targetPlayerName, destacando o que você mais admira na personalidade de quem está jogando."
                }
                textLower.contains("abraço") || textLower.contains("abrace") || textLower.contains("colo") -> {
                    "Olhe para $targetPlayerName e conte um detalhe sobre a primeira impressão que você teve dessa amizade."
                }
                textLower.contains("mão") || textLower.contains("mãos") || textLower.contains("segure") || textLower.contains("toque") -> {
                    "Conte uma lembrança hilária ou história engraçada envolvendo você e $targetPlayerName."
                }
                textLower.contains("olhe") || textLower.contains("olhos") || textLower.contains("olhar") -> {
                    "Escolha uma música famosa que defina perfeitamente a amizade de vocês com $targetPlayerName e cantarolem o refrão."
                }
                textLower.contains("massagem") || textLower.contains("massageie") || textLower.contains("carinho") -> {
                    "Compartilhem um desejo positivo para o futuro profissional ou pessoal um do outro de forma sincera."
                }
                textLower.contains("seduz") || textLower.contains("seduza") || textLower.contains("sensual") -> {
                    "Fale uma fantasia criativa ou um sonho de viagem incrível que você gostaria de realizar com todos os presentes."
                }
                else -> {
                    // Substituição genérica segura de contato
                    "Proponha uma pergunta curiosa para $targetPlayerName responder com total sinceridade."
                }
            }
        }

        if (effectiveLevel == InteractionLevel.MODERADO) {
            // Transformação automática para desafios sensuais/íntimos sob "Contato Moderado"
            // Aceita abraços sociais, toques no ombro, olhar nos olhos, etc.
            // NUNCA utilizar beijos, toques sensuais ou provocação física direta.
            return when {
                textLower.contains("beije") || textLower.contains("beijo") -> {
                    "Dê um abraço social de 5 segundos em $targetPlayerName e digam uma palavra que resume a sintonia de vocês."
                }
                textLower.contains("colo") || textLower.contains("massagem") || textLower.contains("massageie") -> {
                    "Dê dois tapinhas amigáveis e respeitosos no ombro de $targetPlayerName em sinal de apoio mútuo."
                }
                textLower.contains("sensual") || textLower.contains("seduza") || textLower.contains("sedução") -> {
                    "Tirem uma foto ou selfie premium e super engraçada juntos, fazendo caretas ou poses táticas de poder."
                }
                else -> {
                    originalText
                }
            }
        }

        return originalText
    }
}
