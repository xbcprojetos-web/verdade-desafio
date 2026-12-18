package com.example.ui.gameengine

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

// Categorization of badges/medals of the platform
data class GameBadge(
    val id: String,
    val title: String,
    val icon: String, // Emoji representation
    val requirement: String,
    val xpValue: Int,
    val category: String // "Social", "Audacioso", "Sensorial", "Poder"
)

// Card textures and frames representation
data class CardTexture(
    val id: String,
    val displayName: String,
    val gradientBrush: Brush,
    val patternType: String, // "circles", "stripes", "cosmic_fog", "gold_ribbon"
    val textColor: Color
)

object AssetEngine {
    // Badges/Medals definition (Progression rewards)
    val badges = listOf(
        GameBadge("b_first_kiss", "Primeira Faísca", "💋", "Concluir 1 rodada de Verdade ou Desafio", 100, "Sensorial"),
        GameBadge("b_never_mind", "Sem Tabus", "🃏", "Responder sim a 3 perguntas de Eu Nunca", 150, "Social"),
        GameBadge("b_monarch", "Rei do Leilão", "🔨", "Arrematar 3 desejos consecutivos no Leilão", 200, "Poder"),
        GameBadge("b_theatre", "Mestre das Fantasias", "🎭", "Completar um cenário de Fantasia & Poder", 250, "Social"),
        GameBadge("b_bold", "Ousadia Extrema", "🔥", "Realizar 5 desafios nível Picante++", 300, "Audacioso"),
        GameBadge("b_constant", "Casal Unido", "🔒", "Jogar juntos por 3 dias seguidos", 500, "Social")
    )

    // Reusable visual card textures
    val cardTextures = listOf(
        CardTexture(
            id = "txt_deep_cosmic",
            displayName = "Deep Cosmic Fog",
            gradientBrush = Brush.verticalGradient(listOf(Color(0xFF140D36), Color(0xFF07031A))),
            patternType = "cosmic_fog",
            textColor = Color.White
        ),
        CardTexture(
            id = "txt_crimson_touch",
            displayName = "Crimson Touch Velvet",
            gradientBrush = Brush.verticalGradient(listOf(Color(0xFF5A0C2D), Color(0xFF1B030D))),
            patternType = "stripes",
            textColor = Color(0xFFFFB2D1)
        ),
        CardTexture(
            id = "txt_cyber_circuit",
            displayName = "Cyber Acid Glow",
            gradientBrush = Brush.verticalGradient(listOf(Color(0xFF031625), Color(0xFF01060D))),
            patternType = "circles",
            textColor = Color(0xFF00FFCC)
        ),
        CardTexture(
            id = "txt_royal_felt",
            displayName = "Imperial Emerald Gold",
            gradientBrush = Brush.verticalGradient(listOf(Color(0xFF0D331B), Color(0xFF04140A))),
            patternType = "gold_ribbon",
            textColor = Color(0xFFD4AF37)
        )
    )

    // Reusable, styled avatar vectors representable with beautiful colors
    val avatarColors = listOf(
        "#FF4081", // Soft Rose
        "#00E5FF", // Cyan Glow
        "#D4AF37", // Gold Metallic
        "#E040FB", // Magenta Glow
        "#00E676", // Electric Green
        "#FF5722", // Neon Orange
        "#9C27B0"  // Mystic Violet
    )

    // List of gorgeous status/mood emojis
    val moodEmojis = listOf("😊", "😏", "🔥", "💖", "😜", "🙈", "🍷", "🍾", "💏", "👑", "🃏", "🎭")

    // Sounds triggered on actions (future integration)
    enum class PlatformSound {
        SPIN_WHEEL,
        CARD_FLIP,
        COIN_WIN,
        LEVEL_UP,
        SUCCESS,
        BUZZER
    }

    /**
     * Helper to retrieve card textures
     */
    fun getTexture(id: String): CardTexture {
        return cardTextures.find { it.id == id } ?: cardTextures.first()
    }

    /**
     * Helper to retrieve badge by ID
     */
    fun getBadge(id: String): GameBadge? {
        return badges.find { it.id == id }
    }
}
