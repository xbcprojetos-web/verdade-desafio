package com.example.ui.gameengine

/**
 * Parses challenge or prompt text to dynamically extract required duration in seconds.
 * Example matches:
 * - "por 15 segundos", "15s", "15 seg" -> 15
 * - "por 30 segundos", "30s" -> 30
 * - "por 1 minuto", "1 min", "1min" -> 60
 * - "por 2 minutos", "2 min" -> 120
 * If no specific time is mentioned in the text, returns defaultSeconds (match setting).
 */
fun parseChallengeDurationSeconds(challengeText: String, defaultSeconds: Int): Int {
    if (defaultSeconds <= 0) return 0
    if (challengeText.isBlank()) return defaultSeconds
    val lower = challengeText.lowercase()

    // 1. Check for explicit minutes first (e.g., "1 minuto", "2 minutos", "1 min", "2 mins", "por 1 minuto")
    val minMatch = Regex("""(\d+)\s*(minuto|minutos|min\b)""").find(lower)
    if (minMatch != null) {
        val mins = minMatch.groupValues[1].toIntOrNull()
        if (mins != null && mins > 0) {
            return mins * 60
        }
    }

    // 2. Check for explicit seconds (e.g., "15 segundos", "30 segundos", "45s", "60s", "15 seg", "30 seg")
    val secMatch = Regex("""(\d+)\s*(segundo|segundos|seg\b|s\b)""").find(lower)
    if (secMatch != null) {
        val secs = secMatch.groupValues[1].toIntOrNull()
        if (secs != null && secs > 0) {
            return secs
        }
    }

    return defaultSeconds.coerceAtLeast(1)
}

// The structure of an individual content element inside a expansion pack
data class ContentItem(
    val id: String,
    val text: String,
    val alternativeText: String? = null,
    val intensityLevel: Int = 1, // 1 (Leve) to 5 (Extremo)
    val genderTarget: String? = null, // "Masculino", "Feminino", "Qualquer"
    val durationSeconds: Int = 0,
    val pointsAwarded: Int = 10,
    val categoryTag: String = "Geral" // e.g., "Toque", "Pergunta", "Fetiche"
)

// Classification type of the content pack
enum class ContentPackType {
    ROMANCE,
    PARTY,
    COUPLE,
    HONEYMOON,
    SPICY,
    EXQUISITE,
    SWING,
    TRISAL,
    BDSM,
    FANTASY,
    BEGINNER,
    HARDCORE
}

// Complete metadata structure for any expandable content pack
data class ContentPack(
    val id: String,
    val name: String,
    val description: String,
    val category: String, // "Romântico", "Festa", "Picante", "Casal", etc.
    val recommendedLevel: String, // "Leve", "Moderado", "Ousado", "Picante", "Extremo"
    val ageRating: String = "18+",
    val requirements: String = "Nenhum",
    val status: String = "Disponível", // "Disponível", "Bloqueado", "Premium"
    val version: String = "1.0.0",
    val author: String = "Plataforma Core",
    val type: ContentPackType,
    val items: List<ContentItem> = emptyList(),
    val weight: Float = 1.0f,
    val tags: List<String> = emptyList()
)

object ContentEngine {
    private val loadedPacks = LinkedHashMap<String, ContentPack>()

    init {
        // Pre-register official, beautiful Expansion Packs metadata
        registerPack(
            ContentPack(
                id = "pack_romantic",
                name = "Pack Romântico & Sintonia",
                description = "Fortaleça a cumplicidade e a intimidade emocional do casal através de diálogos doces e carinhos leves.",
                category = "Casais",
                recommendedLevel = "Leve",
                type = ContentPackType.ROMANCE,
                tags = listOf("Romance", "Conversa", "Intimidade"),
                items = listOf(
                    ContentItem("ri_1", "Qual é a sua lembrança favorita de quando nos conhecemos?", categoryTag = "Conversa"),
                    ContentItem("ri_2", "Diga três coisas que você mais admira na personalidade do outro.", categoryTag = "Conversa"),
                    ContentItem("ri_3", "Dê um abraço apertado e sincero por 15 segundos inteiros.", categoryTag = "Toque", durationSeconds = 15)
                )
            )
        )

        registerPack(
            ContentPack(
                id = "pack_party",
                name = "Pack Festa & Quebra-Gelo",
                description = "Ideal para reuniões de amigos ou casais liberais. Perguntas divertidas e desafios coletivos dinâmicos.",
                category = "Grupo",
                recommendedLevel = "Moderado",
                type = ContentPackType.PARTY,
                tags = listOf("Festa", "Diversão", "Grupo"),
                items = listOf(
                    ContentItem("pi_1", "Quem aqui é mais provável de esquecer a carteira num encontro?", categoryTag = "Votação"),
                    ContentItem("pi_2", "Imite uma celebridade famosa e deixe os outros adivinharem.", categoryTag = "Desafio")
                )
            )
        )

        registerPack(
            ContentPack(
                id = "pack_spicy",
                name = "Pack Sensual & Ousado",
                description = "Suba a temperatura lentamente. Explora o contato físico tátil moderado e provocações instigantes.",
                category = "Picante",
                recommendedLevel = "Picante",
                type = ContentPackType.SPICY,
                tags = listOf("Sensual", "Toque", "Provocação"),
                items = listOf(
                    ContentItem("si_1", "Faça uma carícia carinhosa no pescoço do parceiro.", categoryTag = "Toque", durationSeconds = 20),
                    ContentItem("si_2", "Sussurre um apelido carinhoso bem ousado que gostaria de usar.", categoryTag = "Conversa")
                )
            )
        )

        registerPack(
            ContentPack(
                id = "pack_bdsm",
                name = "Pack BDSM & Dominação",
                description = "Introdução tática ao universo do consentimento, cordas, vendas e jogos de poder amigáveis.",
                category = "Especial",
                recommendedLevel = "Extremo",
                type = ContentPackType.BDSM,
                tags = listOf("Fetiche", "Poder", "BDSM"),
                items = listOf(
                    ContentItem("bi_1", "Amarre levemente os pulsos do parceiro com um lenço.", categoryTag = "Dominação"),
                    ContentItem("bi_2", "Vende os olhos do parceiro e passe a ponta dos dedos em sua pele.", categoryTag = "Sensorial", durationSeconds = 30)
                )
            )
        )

        registerPack(
            ContentPack(
                id = "pack_fantasy",
                name = "Pack Fantasias & Teatro",
                description = "Interprete cenários ousados, adote papéis teatrais e experimente novas dinâmicas sensoriais.",
                category = "Especial",
                recommendedLevel = "Picante++",
                type = ContentPackType.FANTASY,
                tags = listOf("Teatro", "Fetiche", "Cenário"),
                items = listOf(
                    ContentItem("fi_1", "Fingir ser um massagista profissional e o parceiro um cliente exigente.", categoryTag = "Teatro")
                )
            )
        )

        registerPack(
            ContentPack(
                id = "pack_honeymoon",
                name = "Pack Lua de Mel",
                description = "Focado em romance de alta intensidade e toques apaixonados. Ideal para viagens ou noites românticas.",
                category = "Casal",
                recommendedLevel = "Moderado",
                type = ContentPackType.HONEYMOON,
                tags = listOf("Lua de Mel", "Romance", "Paixão"),
                items = listOf(
                    ContentItem("hi_1", "Escreva uma declaração apaixonada curta no celular do outro.", categoryTag = "Texto")
                )
            )
        )

        registerPack(
            ContentPack(
                id = "pack_swing",
                name = "Pack Swing & Troca",
                description = "Configuração avançada para encontros de casais liberais com mecânicas de rotação e desafios compartilhados.",
                category = "Swing",
                recommendedLevel = "Extremo",
                type = ContentPackType.SWING,
                tags = listOf("Liberal", "Swing", "Compartilhado"),
                items = emptyList() // Ready to be loaded dynamically
            )
        )

        registerPack(
            ContentPack(
                id = "pack_trisal",
                name = "Pack Trisal & Poliamor",
                description = "Mecânicas de turnos triangulares e desafios simétricos para três participantes se conectarem simultaneamente.",
                category = "Trisal",
                recommendedLevel = "Picante",
                type = ContentPackType.TRISAL,
                tags = listOf("Trisal", "Poliamor", "Conexão"),
                items = emptyList()
            )
        )
    }

    fun registerPack(pack: ContentPack) {
        loadedPacks[pack.id] = pack
    }

    fun getPack(packId: String): ContentPack? {
        return loadedPacks[packId]
    }

    fun getAllPacks(): List<ContentPack> {
        return loadedPacks.values.toList()
    }

    fun getPacksByCategory(category: String): List<ContentPack> {
        return loadedPacks.values.filter { it.category.lowercase() == category.lowercase() }
    }

    fun getPacksByType(type: ContentPackType): List<ContentPack> {
        return loadedPacks.values.filter { it.type == type }
    }

    /**
     * Dynamically filters items from selected packs matching active intensity and category.
     */
    fun selectContentForMatch(
        selectedPackIds: List<String>,
        intensityLimit: Int,
        categoryFilter: String? = null
    ): List<ContentItem> {
        val allItems = mutableListOf<ContentItem>()
        selectedPackIds.forEach { id ->
            val pack = loadedPacks[id]
            if (pack != null) {
                val filtered = pack.items.filter { item ->
                    item.intensityLevel <= intensityLimit && 
                    (categoryFilter == null || item.categoryTag.lowercase() == categoryFilter.lowercase())
                }
                allItems.addAll(filtered)
            }
        }
        return allItems
    }
}
