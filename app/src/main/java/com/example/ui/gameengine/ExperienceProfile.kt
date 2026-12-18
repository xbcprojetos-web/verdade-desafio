package com.example.ui.gameengine

/**
 * Game Experience Profile types.
 * Supports active profiles (CASAL, GRUPO) and future profiles for seamless architecture expansion.
 */
enum class ExperienceProfileType(
    val title: String,
    val description: String,
    val emoji: String,
    val isSupportedInCurrentVersion: Boolean = true,
    val defaultPlayerCount: Int = 2
) {
    CASAL(
        title = "Casal",
        description = "Experiência otimizada para duas pessoas. Foco em conexão, romance e cumplicidade.",
        emoji = "❤️",
        isSupportedInCurrentVersion = true,
        defaultPlayerCount = 2
    ),
    GRUPO(
        title = "Grupo",
        description = "Experiência para amigos, festas e reuniões. Foco em micos, mentes abertas e risadas.",
        emoji = "👥",
        isSupportedInCurrentVersion = true,
        defaultPlayerCount = 4
    ),
    FAMILIA(
        title = "Família",
        description = "Conteúdo leve, divertido e seguro para todas as idades.",
        emoji = "👨‍👩‍👧‍👦",
        isSupportedInCurrentVersion = false,
        defaultPlayerCount = 4
    ),
    ADOLESCENTES(
        title = "Adolescentes",
        description = "Desafios divertidos e dinâmicas de grupo descontraídas.",
        emoji = "🎒",
        isSupportedInCurrentVersion = false,
        defaultPlayerCount = 4
    ),
    EMPRESA(
        title = "Empresa",
        description = "Dinâmicas corporativas de integração e quebra-gelo profissional.",
        emoji = "🏢",
        isSupportedInCurrentVersion = false,
        defaultPlayerCount = 6
    ),
    ESCOLA(
        title = "Escola",
        description = "Atividades pedagógicas, brincadeiras e recreação escolar.",
        emoji = "🏫",
        isSupportedInCurrentVersion = false,
        defaultPlayerCount = 6
    ),
    IGREJA(
        title = "Igreja",
        description = "Dinâmicas para grupos de jovens, encontros e comunhão.",
        emoji = "⛪",
        isSupportedInCurrentVersion = false,
        defaultPlayerCount = 6
    ),
    EVENTO(
        title = "Evento",
        description = "Modo especial para festas de aniversário, casamentos e comemorações.",
        emoji = "🎉",
        isSupportedInCurrentVersion = false,
        defaultPlayerCount = 8
    )
}

/**
 * Global Engine Experience Configuration object.
 */
data class ExperienceConfiguration(
    val selectedProfile: ExperienceProfileType = ExperienceProfileType.CASAL,
    val configuredAtTimestamp: Long = System.currentTimeMillis(),
    val configurationVersion: Int = 1,
    val playersCount: Int = 2,
    val isInitialSetupCompleted: Boolean = false
)
