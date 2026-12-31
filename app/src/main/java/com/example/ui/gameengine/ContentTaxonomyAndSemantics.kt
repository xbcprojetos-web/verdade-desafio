package com.example.ui.gameengine

import java.text.Normalizer

/**
 * 15 Famílias de Experiência oficiais da reconstrução editorial da livraria.
 * Permite balanceamento de ritmo, diversidade real e anti-repetição semântica.
 */
enum class ExperienceFamily(val id: String, val displayName: String) {
    HUMOR("humor", "Humor e situações engraçadas"),
    CRIATIVIDADE("criatividade", "Criatividade e improvisação"),
    COMPETICAO("competicao", "Competição e habilidade"),
    CONFISSOES("confissoes", "Confissões e descobertas"),
    MEMORIAS_PREFERENCIAS("memorias_preferencias", "Memórias e preferências"),
    CONEXAO_EMOCIONAL("conexao_emocional", "Conexão emocional"),
    ROMANCE_CUMPLICIDADE("romance_cumplicidade", "Romance e cumplicidade"),
    INTERACOES_SOCIAIS("interacoes_sociais", "Interações sociais"),
    EXPERIENCIAS_SENSORIAIS("experiencias_sensoriais", "Experiências sensoriais"),
    SEDUCAO("seducao", "Sedução"),
    OUSADIA("ousadia", "Ousadia"),
    INTIMIDADE_ADULTA("intimidade_adulta", "Intimidade adulta"),
    EXPERIENCIAS_DIGITAIS("experiencias_digitais", "Experiências digitais"),
    ESTRATEGIA_SURPRESA("estrategia_surpresa", "Estratégia e surpresa"),
    ATIVIDADES_COLETIVAS("atividades_coletivas", "Atividades coletivas")
}

/**
 * Nível de consentimento exigido pela carta para filtragem segura e fail-closed.
 */
enum class ConsentRequirement {
    NONE,
    VERBAL_BOUNDARY,
    LIGHT_SOCIAL_CONTACT,
    BILATERAL_PHYSICAL,
    EXPLICIT_ADULT_CONSENT
}

/**
 * Dimensões independentes de intensidade (escala 0 a 5), dissociando nível geral
 * de conteúdo sexual/físico.
 */
data class ContentDimensions(
    val emotional: Int = 1,
    val physical: Int = 0,
    val sensual: Int = 0,
    val boldness: Int = 1,
    val personalExposure: Int = 1
) {
    init {
        require(emotional in 0..5)
        require(physical in 0..5)
        require(sensual in 0..5)
        require(boldness in 0..5)
        require(personalExposure in 0..5)
    }
}

enum class ContentNature {
    ADULT,
    SENSUAL,
    ROMANTIC,
    HUMOR_FUN,
    CREATIVE,
    COMPETITIVE,
    CONFESSION,
    DIGITAL,
    COLLECTIVE,
    SOCIAL
}

/**
 * Classificador determinístico e editorial que deriva família de experiência,
 * grupo semântico, natureza real (independente do nível 1..5), compatibilidade remota,
 * exigência de contato físico e dimensões de intensidade.
 */
object ContentTaxonomyClassifier {

    private val stopwords = setOf(
        "para", "com", "que", "uma", "por", "mais", "seu", "sua", "seus", "suas",
        "voce", "voces", "sobre", "como", "qual", "quais", "entre", "onde", "quando",
        "quem", "isso", "este", "esta", "esse", "essa", "pelo", "pela", "pelos", "pelas",
        "nos", "nas", "dos", "das", "sem", "ate", "ter", "fazer", "faca", "diga", "conte",
        "agora", "aqui", "hoje", "nunca", "sempre", "muito", "pouco", "bem", "mais", "menos",
        "player", "target", "jogador1", "jogador2", "all_players"
    )

    private val adultMarkers = listOf(
        "sexo", "oral", "pênis", "penis", "buceta", "clitóris", "clitoris", "orgasmo",
        "penetração", "penetracao", "masturb", "nudez", "nu ", "nua ", "tirar a roupa",
        "tire a roupa", "tire uma peça", "tire duas peças", "tirem uma peça", "lingerie",
        "cueca", "calcinha", "sutiã", "sutia", "seios", "mamilo", "mamilos", "bunda",
        "nádegas", "nadegas", "bdsm", "algema", "amarr", "submiss", "dominaç", "dominac",
        "tapa", "chicote", "spank", "fetiche", "erótic", "erotic", "transar", "transou",
        "gozar", "tesão", "tesao", "excita", "intimidade dele", "intimidade dela",
        "sexo_alvo", "virilha", "entrepierna", "entre as pernas", "rebol", "lap dance",
        "striptease", "strip", "safad", "selvagem", "proibid"
    )

    private val sensualMarkers = listOf(
        "sensual", "seduç", "seduc", "seduza", "provoc", "pescoço", "pescoco", "orelha",
        "lóbulo", "lobulo", "clavícula", "clavicula", "coxa", "coxas", "cintura", "colo",
        "mordidinha", "mordisc", "beijo intenso", "beijo lento", "beijo demorado",
        "beijo apaixonado", "beije os lábios", "beije o pescoço", "beije a", "beije o",
        "beijo de língua", "lábios", "labios", "arrepio", "arrepiar", "sussurr",
        "respiração", "respiracao", "gelo", "vendad", "venda ", "olhos vendados",
        "massagem", "massageie", "carícia", "caricia", "pele", "deslize", "suave pelo corpo",
        "fantasia", "fetiche", "desejo", "química", "quimica", "clima quente", "picante",
        "tensão", "tensao", "atração", "atracao", "olhar provocante"
    )

    private val romanticMarkers = listOf(
        "romântic", "romantic", "amor", "apaixon", "declaraç", "declarac", "cumplicidade",
        "carinho", "cafuné", "cafune", "testa", "mãos dadas", "segure as mãos", "segure a mão",
        "abraço", "abrace", "elogio", "admira", "admiração", "saudade", "futuro juntos",
        "encontro perfeito", "primeiro encontro", "coração", "coracao", "beijo na bochecha",
        "beijo na testa", "dança lenta", "dançar", "dancar", "poema", "carta de amor",
        "promessa", "sonho juntos", "voto", "gratidão", "gratidao", "especial para você"
    )

    private val physicalContactMarkers = listOf(
        "beije", "beijo", "beijar", "abrace", "abraço", "abracar", "toque", "tocar",
        "massageie", "massagem", "cafuné", "cafune", "carícia", "caricia", "carícias",
        "segure a mão", "segure as mãos", "mãos dadas", "de mãos dadas", "colo",
        "pescoço", "pescoco", "ombro", "ombros", "costas", "coxa", "coxas", "cintura",
        "rosto", "testa", "lábios", "labios", "orelha", "lóbulo", "clavícula", "clavicula",
        "mordidinha", "mordisc", "lamba", "lamber", "chupe", "chupar", "tapa", "bunda",
        "seios", "mamilos", "pele", "corpo", "encoste", "encostar", "aproxime o corpo",
        "puxe pela cintura", "puxe para perto", "deite", "sente no colo", "rebole",
        "aperto de mão", "toca aqui", "high five", "dança", "dance", "dancem", "venda os olhos",
        "passe gelo", "gelo pelo", "retire uma peça", "tire uma peça", "tire a blusa",
        "tire a camisa", "desabotoe", "deslize os dedos", "deslize a mão", "passar a mão",
        "acaricie", "afague", "esfregue", "encoste a testa", "nariz com nariz", "mão na",
        "mãos na", "mãos no", "toque físico", "toque mutuo", "toque mútuo"
    )

    private val digitalRemoteMarkers = listOf(
        "áudio", "audio", "mensagem", "celular", "whatsapp", "chamada", "vídeo", "video",
        "foto", "selfie", "emoji", "emojis", "playlist", "música", "musica", "link",
        "tela", "chat", "digitando", "digite", "envie", "mande", "status", "redes sociais",
        "instagram", "tiktok", "spotify", "youtube", "meme", "figurinha", "sticker",
        "nota de voz", "microfone", "câmera", "camera", "distância", "distancia", "online",
        "remoto", "virtual"
    )

    private val humorMarkers = listOf(
        "engraçad", "engracad", "hilári", "hilari", "mico", "vergonha", "gafe", "rindo",
        "risada", "rir", "piada", "careta", "imite", "imitar", "imitação", "imitacao",
        "sotaque", "bizarro", "absurdo", "estranho", "trote", "comédia", "comedia",
        "meme", "zoeira", "bobeira", "palhaçada", "estabanad"
    )

    private val creativeMarkers = listOf(
        "improvis", "invente", "crie uma história", "crie um", "poema", "rima", "rap",
        "cante", "cantar", "refrão", "refrao", "desenhe", "mímica", "mimica", "atue",
        "encene", "teatro", "dublagem", "narre", "comercial", "discurso", "oscar",
        "personagem", "roteiro", "trilha sonora", "novela", "filme", "fictício", "ficticio",
        "metáfora", "metafora", "apelido criativo", "slogan", "propaganda"
    )

    private val competitiveMarkers = listOf(
        "duelo", "quem piscar", "quem rir", "sem piscar", "sem rir", "desafio de",
        "cronômetro", "cronometro", "em 10 segundos", "em 15 segundos", "em 20 segundos",
        "em 30 segundos", "sem errar", "trava-língua", "trava-lingua", "adivinhe",
        "acerte", "pontua", "pontos", "vence", "perde", "competição", "competicao",
        "disputa", "aposta", "jokenpô", "par ou ímpar", "cara ou coroa", "estátua",
        "equilíbrio", "equilibrio", "memória", "memoria", "rápido", "rapido", "velocidade"
    )

    fun stripAccents(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    /**
     * Normalização robusta para deduplicação exata (ignora maiúsculas, acentos, pontuação e espaços).
     */
    fun normalizeTextForDedup(text: String): String {
        return stripAccents(text)
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun tokenizeMeaningful(text: String): Set<String> {
        return normalizeTextForDedup(text)
            .split(" ")
            .filter { it.length > 2 && it !in stopwords }
            .toSet()
    }

    fun computeJaccardSimilarity(a: String, b: String): Double {
        val tokensA = tokenizeMeaningful(a)
        val tokensB = tokenizeMeaningful(b)
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0
        val intersection = tokensA.intersect(tokensB).size.toDouble()
        val union = tokensA.union(tokensB).size.toDouble()
        return if (union == 0.0) 0.0 else intersection / union
    }

    fun requiresPhysicalContact(
        text: String,
        category: String,
        tags: List<String>
    ): Boolean {
        val catLower = category.trim().lowercase()
        if (catLower in setOf("pergunta", "você prefere", "eu nunca", "narrativa", "quebra-gelo")) {
            return false
        }
        val textLower = text.lowercase()
        val tagsLower = tags.map { it.lowercase() }

        if (tagsLower.any { it == "semcontato" || it == "sem contato" || it == "remoto" || it == "digital" || it == "verbal" }) {
            // Ainda valida marcadores explícitos de contato físico para permanecer fail-closed
            val explicitTouch = physicalContactMarkers.any { marker -> textLower.contains(marker) }
            return explicitTouch
        }

        if (catLower in setOf("ação sensual", "ação adulta", "interação física")) {
            // Só é não-físico se for claramente verbal/digital sem toque
            val isExplicitlyNonPhysical = (textLower.contains("descreva") || textLower.contains("conte") ||
                textLower.contains("confesse") || textLower.contains("diga") || textLower.contains("envie um áudio") ||
                textLower.contains("mande uma mensagem")) &&
                physicalContactMarkers.none { textLower.contains(it) }
            return !isExplicitlyNonPhysical
        }

        if (physicalContactMarkers.any { textLower.contains(it) }) return true

        val physicalTags = setOf(
            "beijo", "toque", "contato", "abraço", "abraco", "massagem", "carícias", "caricias",
            "pescoço", "pescoco", "colo", "mãos", "maos", "lábios", "labios", "oral", "sexo",
            "bdsm", "seios", "pele", "corpo", "cafuné", "cafune", "dança", "danca", "striptease"
        )
        return tagsLower.any { tag -> physicalTags.any { pt -> tag.contains(pt) } }
    }

    fun isRemoteCompatible(
        text: String,
        category: String,
        tags: List<String>,
        requiresPhysical: Boolean = requiresPhysicalContact(text, category, tags)
    ): Boolean {
        if (requiresPhysical) return false
        val textLower = text.lowercase()
        val tagsLower = tags.map { it.lowercase() }
        if (tagsLower.any { it == "remoto" || it == "distancia" || it == "distância" || it == "digital" || it == "online" }) {
            return true
        }
        // In-person spatial cues that don't make sense remotely even without direct touch
        val spatialInPersonCues = listOf(
            "levante-se e dê uma volta na sala",
            "saia do cômodo",
            "outro cômodo",
            "na mesa",
            "da mesa",
            "pessoa à sua esquerda",
            "pessoa à sua direita",
            "ao seu lado",
            "do seu lado",
            "passe o celular para",
            "troque de lugar",
            "gire a garrafa",
            "olhando de perto",
            "a poucos centímetros",
            "bem perto do rosto",
            "na frente de todos na sala",
            "encoste na parede"
        )
        if (spatialInPersonCues.any { textLower.contains(it) }) return false
        return true
    }

    fun inferContentNature(
        text: String,
        tags: List<String>,
        categoryHint: String = ""
    ): ContentNature {
        val textLower = text.lowercase()
        val tagsLower = tags.map { it.lowercase() }
        val catLower = categoryHint.lowercase()

        val adultTags = setOf("sexo", "bdsm", "oral", "erótico", "erotico", "erotização", "adulto", "adulta", "extremo", "explícito", "explicito", "striptease", "lingerie", "fetiche", "dominação", "submissão", "safado", "selvagem", "nudismo", "strip")
        if (catLower == "ação adulta" ||
            tagsLower.any { t -> adultTags.any { a -> t.contains(a) } } ||
            adultMarkers.any { textLower.contains(it) }
        ) {
            return ContentNature.ADULT
        }

        val sensualTags = setOf("sensual", "picante", "sedução", "seducao", "provocação", "provocacao", "beijo", "pescoço", "pescoco", "massagem", "fantasia", "desejo", "química", "quimica", "tentação", "tentacao")
        if (catLower == "ação sensual" ||
            tagsLower.any { t -> sensualTags.any { s -> t.contains(s) } } ||
            sensualMarkers.any { textLower.contains(it) }
        ) {
            return ContentNature.SENSUAL
        }

        val romanticTags = setOf("romântico", "romantico", "romance", "amor", "carinho", "cumplicidade", "afeto", "cafuné", "cafune", "declaração", "declaracao")
        if (catLower == "ação romântica" ||
            tagsLower.any { t -> romanticTags.any { r -> t.contains(r) } } ||
            romanticMarkers.any { textLower.contains(it) }
        ) {
            return ContentNature.ROMANTIC
        }

        if (tagsLower.any { it.contains("digital") || it.contains("remoto") || it.contains("celular") || it.contains("áudio") || it.contains("audio") } ||
            digitalRemoteMarkers.count { textLower.contains(it) } >= 2
        ) {
            return ContentNature.DIGITAL
        }

        if (tagsLower.any { it.contains("competição") || it.contains("competicao") || it.contains("duelo") || it.contains("habilidade") } ||
            competitiveMarkers.any { textLower.contains(it) }
        ) {
            return ContentNature.COMPETITIVE
        }

        if (tagsLower.any { it.contains("criativ") || it.contains("improvis") || it.contains("atuação") || it.contains("atuacao") || it.contains("música") || it.contains("musica") } ||
            creativeMarkers.any { textLower.contains(it) }
        ) {
            return ContentNature.CREATIVE
        }

        if (tagsLower.any { it.contains("humor") || it.contains("engraçad") || it.contains("engracad") || it.contains("mico") || it.contains("comédia") || it.contains("zoeira") } ||
            humorMarkers.any { textLower.contains(it) }
        ) {
            return ContentNature.HUMOR_FUN
        }

        if (tagsLower.any { it.contains("coletiv") || it.contains("festa") || it.contains("votação") || it.contains("votacao") }) {
            return ContentNature.COLLECTIVE
        }

        if (catLower in setOf("pergunta", "você prefere", "eu nunca")) {
            return ContentNature.CONFESSION
        }

        return ContentNature.SOCIAL
    }

    /**
     * Resolve categoria de um desafio com base na NATUREZA real do conteúdo,
     * nunca apenas pelo nível 1..5.
     */
    fun resolveDareCategoryByNature(
        text: String,
        tags: List<String>,
        requiresPhysical: Boolean,
        explicitCategory: String? = null
    ): String {
        if (!explicitCategory.isNullOrBlank()) return explicitCategory
        return when (inferContentNature(text, tags)) {
            ContentNature.ADULT -> "Ação Adulta"
            ContentNature.SENSUAL -> "Ação Sensual"
            ContentNature.ROMANTIC -> if (requiresPhysical) "Ação Romântica" else "Desafio"
            else -> if (requiresPhysical) "Ação Física" else "Desafio"
        }
    }

    fun resolveTruthSubcategoryByNature(
        text: String,
        tags: List<String>,
        explicitSubcategory: String? = null
    ): String {
        if (!explicitSubcategory.isNullOrBlank()) return explicitSubcategory
        return when (inferContentNature(text, tags, "Pergunta")) {
            ContentNature.ADULT -> "Intimidade"
            ContentNature.SENSUAL -> "Sedução"
            ContentNature.ROMANTIC -> "Romance"
            ContentNature.HUMOR_FUN -> "Humor"
            ContentNature.CREATIVE -> "Criatividade"
            ContentNature.COMPETITIVE -> "Desafio Mental"
            ContentNature.DIGITAL -> "Digital"
            ContentNature.CONFESSION -> "Confissões"
            else -> "Curiosidades"
        }
    }

    fun isNsfwByNature(text: String, category: String, tags: List<String>): Boolean {
        val nature = inferContentNature(text, tags, category)
        return nature == ContentNature.ADULT || nature == ContentNature.SENSUAL
    }

    fun inferExperienceFamily(
        text: String,
        category: String,
        subcategory: String,
        tags: List<String>,
        isGroupOnly: Boolean = false,
        remoteCompatible: Boolean = false
    ): ExperienceFamily {
        val catLower = category.trim().lowercase()
        val subLower = subcategory.trim().lowercase()
        val textLower = text.lowercase()
        val tagsLower = tags.map { it.lowercase() }

        // 1. Estratégia e surpresa (eventos, cartas especiais, power-ups, castigos, recompensas)
        if (catLower in setOf("carta especial", "power-up", "recompensa", "castigo", "aposta") ||
            tagsLower.any { it.contains("estratégia") || it.contains("estrategia") || it.contains("surpresa") || it.contains("poder") || it.contains("blefe") }
        ) {
            return ExperienceFamily.ESTRATEGIA_SURPRESA
        }

        // 2. Atividades coletivas
        if (catLower in setOf("evento", "mini evento") ||
            textLower.contains("[all_players]") || textLower.contains("{grupo}") || textLower.contains("{todos}") ||
            textLower.contains("todos ") || textLower.contains("votação") || textLower.contains("votacao") ||
            tagsLower.any { it == "coletivo" || it == "coletiva" || it == "votação" || it == "votacao" || it == "brinde" }
        ) {
            return ExperienceFamily.ATIVIDADES_COLETIVAS
        }

        // 3. Experiências digitais (quando o mecanismo central é digital/remoto)
        if (tagsLower.any { it == "digital" || it == "remoto" || it == "online" || it == "áudio" || it == "audio" || it == "whatsapp" } ||
            digitalRemoteMarkers.any { textLower.contains(it) } && (
                textLower.contains("envie") || textLower.contains("grave") || textLower.contains("mande") ||
                    textLower.contains("áudio") || textLower.contains("audio") || textLower.contains("playlist") ||
                    textLower.contains("emoji") || textLower.contains("mensagem") || textLower.contains("chamada")
                )
        ) {
            return ExperienceFamily.EXPERIENCIAS_DIGITAIS
        }

        // 4. Intimidade adulta
        val nature = inferContentNature(text, tags, category)
        if (nature == ContentNature.ADULT) {
            return ExperienceFamily.INTIMIDADE_ADULTA
        }

        // 5. Experiências sensoriais (gelo, venda, sussurro, respiração, toque nos sentidos, aroma)
        val sensoryCues = listOf("venda", "olhos fechados", "olhos vendados", "gelo", "aroma", "perfume", "sussurr", "respiração", "respiracao", "textura", "sensorial", "arrepio", "ouvido", "temperatura", "paladar", "tato")
        if (tagsLower.any { it.contains("sensorial") || it.contains("temperatura") || it.contains("sussurro") } ||
            sensoryCues.any { textLower.contains(it) }
        ) {
            return ExperienceFamily.EXPERIENCIAS_SENSORIAIS
        }

        // 6. Sedução vs Ousadia
        if (nature == ContentNature.SENSUAL) {
            val isDaringChallenge = tagsLower.any { it.contains("ousad") || it.contains("coragem") || it.contains("risco") || it.contains("provoc") } &&
                !textLower.contains("beij") && !textLower.contains("sedu")
            return if (isDaringChallenge) ExperienceFamily.OUSADIA else ExperienceFamily.SEDUCAO
        }

        if (tagsLower.any { it.contains("ousad") || it.contains("coragem") || it.contains("sem filtro") || it.contains("adrenalina") } ||
            textLower.contains("coragem") || textLower.contains("ousar") || textLower.contains("arriscar")
        ) {
            return ExperienceFamily.OUSADIA
        }

        // 7. Competição e habilidade
        if (catLower == "mini-game" || nature == ContentNature.COMPETITIVE) {
            return ExperienceFamily.COMPETICAO
        }

        // 8. Criatividade e improvisação
        if (nature == ContentNature.CREATIVE) {
            return ExperienceFamily.CRIATIVIDADE
        }

        // 9. Humor e situações engraçadas
        if (nature == ContentNature.HUMOR_FUN) {
            return ExperienceFamily.HUMOR
        }

        // 10. Memórias e preferências
        val memoryPreferenceCues = listOf(
            "você prefere", "voce prefere", "prefere", "lembrança", "lembranca", "memória", "memoria",
            "primeira vez", "primeiro encontro", "infância", "infancia", "nostalg", "favorit",
            "viagem", "filme", "música", "musica", "comida", "sonho", "hábito", "habito", "mania"
        )
        if (catLower == "você prefere" || subLower.contains("prefer") || subLower.contains("memór") ||
            tagsLower.any { it.contains("memór") || it.contains("memor") || it.contains("prefer") || it.contains("nostalg") || it.contains("dilema") } ||
            memoryPreferenceCues.any { textLower.contains(it) }
        ) {
            return ExperienceFamily.MEMORIAS_PREFERENCIAS
        }

        // 11. Conexão emocional vs Romance e cumplicidade
        val deepEmotionalCues = listOf(
            "medo", "inseguran", "vulnerab", "orgulho", "gratidão", "gratidao", "aprendeu",
            "mudou sua vida", "sentimento", "confiança", "confianca", "apoio", "perdão", "perdao",
            "conselho", "valoriza", "conexão", "conexao", "emocional", "profund"
        )
        if (tagsLower.any { it.contains("profund") || it.contains("vulnerab") || it.contains("emoç") || it.contains("emoc") || it.contains("vínculo") || it.contains("vinculo") } ||
            deepEmotionalCues.any { textLower.contains(it) }
        ) {
            return ExperienceFamily.CONEXAO_EMOCIONAL
        }

        if (nature == ContentNature.ROMANTIC) {
            return ExperienceFamily.ROMANCE_CUMPLICIDADE
        }

        // 12. Confissões e descobertas
        if (catLower in setOf("pergunta", "eu nunca") ||
            textLower.contains("segredo") || textLower.contains("confess") || textLower.contains("mentiu") ||
            textLower.contains("escondeu") || textLower.contains("nunca contou") ||
            tagsLower.any { it.contains("segredo") || it.contains("confiss") || it.contains("sinceridade") || it.contains("verdade") }
        ) {
            return ExperienceFamily.CONFISSOES
        }

        // 13. Interações sociais (fallback limpo para desafios sociais/grupo)
        if (isGroupOnly || tagsLower.any { it.contains("social") || it.contains("amizade") || it.contains("amigos") || it.contains("quebra-gelo") }) {
            return ExperienceFamily.INTERACOES_SOCIAIS
        }

        return if (remoteCompatible) ExperienceFamily.CONFISSOES else ExperienceFamily.INTERACOES_SOCIAIS
    }

    /**
     * Agrupa cartas com o mesmo núcleo conceitual para evitar repetição semântica consecutiva
     * (ex: dois beijos no pescoço seguidos, dois desafios de segurar mãos e declarar amor, etc.).
     */
    fun inferSemanticGroup(text: String, category: String, tags: List<String>): String {
        val t = stripAccents(text).lowercase()
        val cat = stripAccents(category).lowercase()
        val tagSet = tags.map { stripAccents(it).lowercase() }

        return when {
            // Clusters de beijo específicos
            (t.contains("beij") && (t.contains("pescoco") || t.contains("clavicula") || t.contains("nuca"))) -> "kiss_neck_clavicle"
            (t.contains("beij") && (t.contains("testa") || t.contains("bochecha") || t.contains("mao") || t.contains("nariz"))) -> "kiss_affectionate_face"
            (t.contains("beij") && (t.contains("orelha") || t.contains("lobulo"))) -> "kiss_ear"
            (t.contains("beij") && (t.contains("coxa") || t.contains("barriga") || t.contains("cintura") || t.contains("costas"))) -> "kiss_body_sensual"
            (t.contains("beij") && (t.contains("lingua") || t.contains("labios") || t.contains("boca") || t.contains("apaixonado") || t.contains("lento") || t.contains("intenso"))) -> "kiss_lips_intimate"
            t.contains("beij") -> "kiss_general"

            // Clusters de toque/carinho específicos
            (t.contains("segure") && (t.contains("mao") || t.contains("maos")) && (t.contains("olh") || t.contains("elog") || t.contains("amo") || t.contains("declar") || t.contains("especial"))) -> "hand_hold_declaration"
            (t.contains("mao") && t.contains("dadas")) || (t.contains("segure") && t.contains("mao")) -> "hand_hold_connection"
            (t.contains("olh") && (t.contains("silencio") || t.contains("sem piscar") || t.contains("sem desviar") || t.contains("encar"))) -> "eye_stare_silence"
            (t.contains("massag") && (t.contains("ombro") || t.contains("costas") || t.contains("pescoco"))) -> "massage_upper_body"
            (t.contains("massag") && (t.contains("pe") || t.contains("mao") || t.contains("coxa") || t.contains("perna"))) -> "massage_limbs"
            t.contains("massag") -> "massage_general"
            t.contains("cafune") || (t.contains("cabelo") && (t.contains("carinho") || t.contains("dedos"))) -> "cafune_hair"
            (t.contains("cintura") && (t.contains("pux") || t.contains("perto") || t.contains("abrac"))) -> "waist_pull_embrace"
            t.contains("abrac") -> "hug_embrace"
            t.contains("sussurr") || (t.contains("ouvido") && (t.contains("fale") || t.contains("diga") || t.contains("conte"))) -> "whisper_ear"
            t.contains("colo") || t.contains("rebol") || t.contains("lap dance") -> "lap_body_dance"
            t.contains("danc") -> "dance_movement"

            // Clusters sensoriais e adultos específicos
            t.contains("gelo") || t.contains("quente e frio") -> "sensory_temperature"
            t.contains("vendad") || t.contains("olhos vendados") || t.contains("venda ") -> "sensory_blindfold"
            t.contains("tire uma peca") || t.contains("tirar uma peca") || t.contains("strip") || t.contains("desaboto") || t.contains("lingerie") -> "adult_undress_strip"
            t.contains("tapa") || t.contains("spank") || t.contains("mordid") -> "adult_impact_bite"
            t.contains("bdsm") || t.contains("algema") || t.contains("amarr") || t.contains("domin") || t.contains("submiss") -> "adult_power_play"
            t.contains("oral") || t.contains("sexo_alvo") || t.contains("buceta") || t.contains("penis") || t.contains("clitoris") -> "adult_oral_intimate"
            t.contains("seios") || t.contains("mamilo") || t.contains("coxa") || t.contains("virilha") -> "adult_body_touch"

            // Clusters criativos, humor, competição e digitais
            t.contains("cant") || t.contains("refrao") || t.contains("musica") && t.contains("voz") -> "creative_singing"
            t.contains("imit") || t.contains("sotaque") || t.contains("personagem") || t.contains("dubl") -> "creative_imitation_acting"
            t.contains("mimica") || t.contains("sem falar") || t.contains("gestos") -> "creative_mime"
            t.contains("poema") || t.contains("rima") || t.contains("rap") || t.contains("discurso") || t.contains("comercial") -> "creative_improv_speech"
            t.contains("audio") || t.contains("nota de voz") -> "digital_voice_audio"
            t.contains("foto") || t.contains("selfie") || t.contains("galeria") -> "digital_photo_gallery"
            t.contains("emoji") || t.contains("figurinha") || t.contains("meme") -> "digital_emoji_meme"
            t.contains("playlist") || t.contains("musica") -> "music_preference_playlist"
            t.contains("mensagem") || t.contains("whatsapp") || t.contains("chat") || t.contains("status") -> "digital_messaging"
            t.contains("duelo") || t.contains("jokenpo") || t.contains("par ou impar") || t.contains("cara ou coroa") || t.contains("quem rir") -> "competition_quick_duel"
            t.contains("trava-lingua") || t.contains("soletr") || t.contains("segundos") && (t.contains("liste") || t.contains("cite") || t.contains("conte")) -> "competition_speed_skill"

            // Clusters de perguntas, confissões e dilemas
            cat == "voce prefere" || t.contains("voce prefere") -> {
                when {
                    t.contains("viag") || t.contains("morar") || t.contains("lugar") -> "wyr_lifestyle_travel"
                    t.contains("sexo") || t.contains("beij") || t.contains("noite") || t.contains("sensual") -> "wyr_romance_intimacy"
                    t.contains("dinheiro") || t.contains("famos") || t.contains("poder") || t.contains("tempo") -> "wyr_power_future"
                    else -> "wyr_dilemma"
                }
            }
            cat == "eu nunca" || t.startsWith("eu nunca") -> {
                when {
                    t.contains("ex") || t.contains("stalk") || t.contains("crush") || t.contains("paquer") -> "nhie_dating_crush"
                    t.contains("bebid") || t.contains("festa") || t.contains("balada") || t.contains("ressaca") -> "nhie_party_night"
                    t.contains("trabalh") || t.contains("chefe") || t.contains("aula") || t.contains("reuniao") -> "nhie_work_study"
                    t.contains("mensagem") || t.contains("audio") || t.contains("celular") || t.contains("print") || t.contains("instagram") -> "nhie_digital_blunder"
                    t.contains("viag") || t.contains("aviao") || t.contains("hotel") || t.contains("praia") -> "nhie_travel_adventure"
                    t.contains("beij") || t.contains("fantasia") || t.contains("sexo") || t.contains("foto sensual") || t.contains("motel") -> "nhie_spicy_intimacy"
                    t.contains("menti") || t.contains("fingi") || t.contains("escond") || t.contains("segredo") -> "nhie_secret_fib"
                    else -> "nhie_everyday_life"
                }
            }
            t.contains("primeira impressao") || t.contains("quando me viu") || t.contains("nos conhecemos") -> "confession_first_impression"
            t.contains("fantasia") || t.contains("fetiche") || t.contains("vontade secreta") -> "confession_fantasy"
            t.contains("ex ") || t.contains("ex-") || t.contains("ciume") -> "confession_past_jealousy"
            t.contains("mico") || t.contains("vergonha") || t.contains("gafe") -> "confession_embarrassing"
            t.contains("medo") || t.contains("insegur") || t.contains("arrepend") -> "confession_vulnerability"
            t.contains("elogio") || t.contains("admira") || t.contains("qualidade") || t.contains("gratid") -> "connection_appreciation"
            t.contains("futuro") || t.contains("sonho") || t.contains("plano") || t.contains("viag") -> "connection_future_dreams"
            t.contains("segredo") || t.contains("nunca contou") || t.contains("esconde") -> "confession_secret"
            t.contains("vot") || t.contains("quem aqui") || t.contains("aponte") -> "social_group_vote"
            tagSet.any { it.contains("castigo") || it.contains("punicao") } -> "mechanic_punishment"
            tagSet.any { it.contains("recompensa") || it.contains("premio") } -> "mechanic_reward"
            else -> "general_${cat.replace(" ", "_")}"
        }
    }

    fun inferDimensions(
        level: Int,
        nature: ContentNature,
        requiresPhysical: Boolean,
        family: ExperienceFamily
    ): ContentDimensions {
        val lvl = level.coerceIn(1, 5)
        val emotional = when (family) {
            ExperienceFamily.CONEXAO_EMOCIONAL -> (lvl + 1).coerceIn(2, 5)
            ExperienceFamily.ROMANCE_CUMPLICIDADE -> (lvl).coerceIn(2, 5)
            ExperienceFamily.CONFISSOES -> lvl.coerceIn(1, 5)
            ExperienceFamily.MEMORIAS_PREFERENCIAS -> (lvl).coerceIn(1, 4)
            else -> (lvl - 1).coerceIn(1, 4)
        }
        val physical = when {
            !requiresPhysical -> 0
            nature == ContentNature.ADULT -> lvl.coerceIn(3, 5)
            nature == ContentNature.SENSUAL -> lvl.coerceIn(2, 5)
            nature == ContentNature.ROMANTIC -> lvl.coerceIn(1, 3)
            else -> lvl.coerceIn(1, 3)
        }
        val sensual = when (nature) {
            ContentNature.ADULT -> lvl.coerceIn(4, 5)
            ContentNature.SENSUAL -> lvl.coerceIn(3, 5)
            ContentNature.ROMANTIC -> (lvl - 1).coerceIn(1, 3)
            else -> 0
        }
        val boldness = when (family) {
            ExperienceFamily.OUSADIA, ExperienceFamily.INTIMIDADE_ADULTA -> lvl.coerceIn(3, 5)
            ExperienceFamily.SEDUCAO, ExperienceFamily.COMPETICAO, ExperienceFamily.ATIVIDADES_COLETIVAS -> lvl.coerceIn(2, 5)
            else -> lvl.coerceIn(1, 5)
        }
        val personalExposure = when (family) {
            ExperienceFamily.CONFISSOES, ExperienceFamily.CONEXAO_EMOCIONAL -> lvl.coerceIn(2, 5)
            ExperienceFamily.INTIMIDADE_ADULTA, ExperienceFamily.OUSADIA -> lvl.coerceIn(3, 5)
            ExperienceFamily.HUMOR, ExperienceFamily.CRIATIVIDADE -> lvl.coerceIn(1, 4)
            else -> lvl.coerceIn(1, 4)
        }
        return ContentDimensions(
            emotional = emotional,
            physical = physical,
            sensual = sensual,
            boldness = boldness,
            personalExposure = personalExposure
        )
    }

    fun inferConsentRequirement(
        nature: ContentNature,
        requiresPhysical: Boolean,
        level: Int,
        family: ExperienceFamily
    ): ConsentRequirement {
        return when {
            nature == ContentNature.ADULT && requiresPhysical -> ConsentRequirement.EXPLICIT_ADULT_CONSENT
            nature == ContentNature.ADULT -> ConsentRequirement.VERBAL_BOUNDARY
            requiresPhysical && (nature == ContentNature.SENSUAL || level >= 3) -> ConsentRequirement.BILATERAL_PHYSICAL
            requiresPhysical -> ConsentRequirement.LIGHT_SOCIAL_CONTACT
            family in setOf(ExperienceFamily.CONFISSOES, ExperienceFamily.CONEXAO_EMOCIONAL, ExperienceFamily.OUSADIA) && level >= 3 -> ConsentRequirement.VERBAL_BOUNDARY
            else -> ConsentRequirement.NONE
        }
    }
}
