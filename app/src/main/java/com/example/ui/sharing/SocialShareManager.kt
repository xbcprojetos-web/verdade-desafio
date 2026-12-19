package com.example.ui.sharing

import android.content.Context
import android.content.Intent

/**
 * Gerenciador de compartilhamento social, Stories e Cupons (Sprint 85 - Viralidade)
 */
object SocialShareManager {

    /**
     * Compartilha uma verdade ou desafio como texto formatado para redes sociais / WhatsApp
     */
    fun shareCardText(
        context: Context,
        type: String, // "Verdade" ou "Desafio"
        content: String,
        targetPlayer: String? = null,
        intensity: Int = 1
    ) {
        val intensityEmojis = "🔥".repeat(intensity.coerceIn(1, 5))
        val playerGreeting = if (!targetPlayer.isNullOrBlank()) "👉 Para: *$targetPlayer*\n\n" else ""
        val cardHeader = if (type.equals("Verdade", ignoreCase = true)) "🔮 *VERDADE:* " else "🎯 *DESAFIO:* "

        val shareMessage = buildString {
            append("✨ *Verdade ou Desafio Premium* $intensityEmojis\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append(playerGreeting)
            append(cardHeader)
            append("\"$content\"\n\n")
            append("E aí, você responderia ou cumpriria o desafio? 👀\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("Baixe e jogue com a gente no *Verdade ou Desafio*! 🥂")
        }

        dispatchShareIntent(context, shareMessage, "Compartilhar $type")
    }

    /**
     * Formata o texto de compartilhamento usando exclusivamente as métricas e rótulos reais de CompletedMatchSummary.
     */
    fun formatSessionSummaryText(summary: com.example.domain.CompletedMatchSummary): String {
        val intensityFire = "🔥".repeat(summary.intensityLevel.coerceIn(1, 5))
        val durationText = summary.formattedDuration
        val roundsLabel = if (summary.roundsPlayed == 1) "1 rodada concluída" else "${summary.roundsPlayed} rodadas concluídas"
        val highlightLine = when {
            !summary.mvpName.isNullOrBlank() -> {
                val scoreSuffix = summary.mvpScoreLabel?.let { " ($it)" }.orEmpty()
                "👑 ${summary.mvpLabel}: *${summary.mvpName}*$scoreSuffix\n"
            }
            summary.isMvpTie && summary.tiedMvpNames.isNotEmpty() -> {
                val scoreSuffix = summary.mvpScoreLabel?.let { " ($it)" }.orEmpty()
                "🤝 Empate (${summary.mvpLabel}): *${summary.tiedMvpNames.joinToString(", ")}*$scoreSuffix\n"
            }
            else -> ""
        }
        val gameHashtag = when (summary.gameId) {
            com.example.domain.CanonicalGameId.NEVER_HAVE_I_EVER -> "#EuNunca"
            com.example.domain.CanonicalGameId.DESIRE_AUCTION -> "#LeilaoDeDesejos"
            else -> "#VerdadeOuDesafio"
        }

        return buildString {
            append("${summary.icon} *RESUMO DA PARTIDA* ${summary.icon}\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("🎮 Jogo: *${summary.fullTitle}*\n")
            append("⏱ Duração: *$durationText*\n")
            append("⚡ Rodadas: *$roundsLabel*\n")
            append("🃏 ${summary.cardsLabel}: *${summary.cardsValueText}*\n")
            append("✨ ${summary.primaryMetricLabel}: *${summary.primaryMetricValueText}*\n")
            append("📌 ${summary.secondaryMetricLabel}: *${summary.secondaryMetricValueText}*\n")
            summary.detailMetrics.forEach { metric ->
                append("${metric.icon} ${metric.label}: *${metric.value}*\n")
            }
            if (highlightLine.isNotEmpty()) {
                append(highlightLine)
            }
            append("⭐ XP da Partida: *+${summary.xpEarned} XP*\n")
            append("🔥 Intensidade: $intensityFire\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("$gameHashtag #JogosEmGrupo")
        }
    }

    /**
     * Compartilha o resumo fiel da partida para Stories ou mensagens.
     */
    fun shareSessionSummary(
        context: Context,
        summary: com.example.domain.CompletedMatchSummary
    ) {
        val shareMessage = formatSessionSummaryText(summary)
        dispatchShareIntent(context, shareMessage, "Compartilhar Resumo da Sessão")
    }

    /**
     * Sobrecarga legada preservada para compatibilidade retroativa (sem confundir recusas com desafios).
     */
    fun shareSessionSummary(
        context: Context,
        title: String,
        durationMinutes: Int,
        totalCards: Int,
        truthsCount: Int,
        challengesCount: Int,
        peakIntensity: Int = 4
    ) {
        val intensityFire = "🔥".repeat(peakIntensity.coerceIn(1, 5))
        val durationText = com.example.domain.GameIdentityContract.formatDurationLabel(durationMinutes * 60L)
        val shareMessage = buildString {
            append("🏆 *RESUMO DA PARTIDA* 🏆\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("🎴 Experiência: *$title*\n")
            append("⏱ Tempo de Jogo: *$durationText*\n")
            append("🃏 Total de Ações: *$totalCards*\n")
            append("💬 Verdades Concluídas: *$truthsCount*\n")
            append("🎯 Desafios Concluídos: *$challengesCount*\n")
            append("🔥 Nível de Intensidade: $intensityFire\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("#VerdadeOuDesafio")
        }

        dispatchShareIntent(context, shareMessage, "Compartilhar Resumo da Sessão")
    }

    /**
     * Gera e compartilha um "Cupom do Desafio / Vale Amor" oficial
     */
    fun shareChallengeCoupon(
        context: Context,
        giverName: String,
        receiverName: String,
        challengeText: String,
        validityDays: Int = 7
    ) {
        val shareMessage = buildString {
            append("🎟️ *CUPOM OFICIAL DE DESAFIO / VALE ESPECIAL* 🎟️\n")
            append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
            append("📜 *Concedido por:* $giverName\n")
            append("👑 *Beneficiário:* $receiverName\n\n")
            append("🎯 *AÇÃO / DESAFIO A CUMPRIR:*\n")
            append("👉 \"$challengeText\"\n\n")
            append("⏳ *Validade:* $validityDays dias a partir de hoje\n")
            append("🔒 *Termos:* Este cupom é irrevogável e deve ser cumprido com carinho e bom humor!\n")
            append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
            append("✨ Emitido via app *Verdade ou Desafio*")
        }

        dispatchShareIntent(context, shareMessage, "Compartilhar Cupom do Desafio")
    }

    private fun dispatchShareIntent(context: Context, message: String, chooserTitle: String) {
        try {
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, message)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
