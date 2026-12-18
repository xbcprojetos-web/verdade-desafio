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
     * Compartilha o resumo da sessão para Stories ou status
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
        val intensityFire = "🔥".repeat(peakIntensity)
        val shareMessage = buildString {
            append("🏆 *SOBREVIVEMOS À SESSÃO!* 🏆\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("🎴 Experiência: *$title*\n")
            append("⏱ Tempo de Jogo: *$durationMinutes minutos*\n")
            append("🃏 Total de Rodadas: *$totalCards cartas*\n")
            append("💬 Verdades Reveladas: *$truthsCount*\n")
            append("🎯 Desafios Cumpridos: *$challengesCount*\n")
            append("🔥 Nível de Intensidade Máximo: $intensityFire\n")
            append("━━━━━━━━━━━━━━━━━━━━\n")
            append("Nossa sintonia foi ao nível máximo hoje! ✨🥂\n")
            append("#VerdadeOuDesafio #Casal #Festa")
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
