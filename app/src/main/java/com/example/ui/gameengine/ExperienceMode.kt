package com.example.ui.gameengine

import androidx.compose.ui.graphics.Color

/**
 * SPRINT 48 — EXPERIENCE MODE FRAMEWORK
 * Architecture layer defining the complete identity of a gaming session.
 */
data class ExperienceModeConfig(
    val id: String,
    val name: String,
    val icon: String,
    val themeColor: Color,
    val emotionalIdentity: String,       // identidade emocional
    val narratorPersonality: String,     // personalidade do narrador
    val dramaticCurve: String,           // curva dramática
    val averageActionDuration: String,    // duração média das ações
    val sessionSpeed: String,            // velocidade da sessão
    val predominantCardFamilies: List<String>, // famílias predominantes de cartas
    val enabledCategories: List<String>,  // categorias habilitadas
    val narrativeGoals: List<String>,     // objetivos narrativos
    val exclusiveMechanics: List<String>, // mecânicas exclusivas
    val persistentEffects: List<String>,  // efeitos persistentes
    val editorialLanguage: String,        // linguagem editorial
    val allowedVocabulary: List<String>,  // vocabulário permitido
    val levelProgression: String,         // progressão entre níveis
    val consentRules: List<String>,       // regras de consentimento
    val directorBehavior: String          // comportamento do Experience Director
)

object ExperienceModeRegistry {
    val modes = listOf(
        // 1. Romance & Sintonia
        ExperienceModeConfig(
            id = "pack_romantic",
            name = "Romance & Sintonia",
            icon = "💖",
            themeColor = Color(0xFFF43F5E),
            emotionalIdentity = "Conexão profunda, afeto mútuo, toque físico dócil e fofo.",
            narratorPersonality = "Acolhedor, sensível, protetor e poético.",
            dramaticCurve = "Construção de intimidade lenta e linear, sem picos abruptos.",
            averageActionDuration = "1 a 2 minutos por ação.",
            sessionSpeed = "Lenta e contemplativa, estimulando conversas profundas.",
            predominantCardFamilies = listOf("Sintonia Amorosa", "Carícias Doces", "Conexões Poéticas"),
            enabledCategories = listOf("Pergunta", "Desafio", "Você Prefere", "Ação Romântica", "Ação Física", "Narrativa"),
            narrativeGoals = listOf("Aprofundar o conhecimento mútuo", "Fortalecer a cumplicidade", "Criar memórias afetivas"),
            exclusiveMechanics = listOf("Elo de Olhares (jogadores mantêm contato visual por 10s)", "Sussurro do Coração"),
            persistentEffects = listOf("Toque de Mãos (jogadores mantêm as mãos dadas pelas próximas 2 rodadas)"),
            editorialLanguage = "Sensível, lírica, calorosa e delicada.",
            allowedVocabulary = listOf("amor", "carinho", "sintonia", "abraço", "cumplicidade", "olhar", "sorriso", "conexão", "afeto"),
            levelProgression = "Escalada suave baseada no conforto mútuo.",
            consentRules = listOf("Apenas toques leves e carinhosos", "Respeito total ao tempo do outro"),
            directorBehavior = "Prioriza perguntas reflexivas de conexão e mútua valorização, desestimula competitividade."
        ),

        // 2. Lua de Mel
        ExperienceModeConfig(
            id = "pack_honeymoon",
            name = "Lua de Mel",
            icon = "🍯",
            themeColor = Color(0xFFFBBF24),
            emotionalIdentity = "Efervescência amorosa, paixão intensa e celebração de união.",
            narratorPersonality = "Envolvente, íntimo, entusiasta e apaixonado.",
            dramaticCurve = "Crescendo contínuo com picos de romance ardente e carinho concentrado.",
            averageActionDuration = "1 a 3 minutos por ação.",
            sessionSpeed = "Moderada e fluida, misturando intimidade física e verbal.",
            predominantCardFamilies = listOf("Juramentos de Paixão", "Toques de Ouro", "Desafios Apaixonados"),
            enabledCategories = listOf("Pergunta", "Desafio", "Ação Romântica", "Ação Física", "Narrativa", "Descoberta"),
            narrativeGoals = listOf("Celebrar a atração mútua", "Despertar borboletas no estômago", "Consolidar a paixão ativa"),
            exclusiveMechanics = listOf("Brinde dos Apaixonados (beber juntos cruzando os braços)", "Confissão Sob a Luz"),
            persistentEffects = listOf("Sopro de Calor (um parceiro encostado no ombro do outro por 1 rodada)"),
            editorialLanguage = "Calorosa, romântica, intensa e festiva.",
            allowedVocabulary = listOf("paixão", "desejo", "eterno", "beijo", "abraço ardente", "doce", "pele", "mel", "brilho"),
            levelProgression = "Escalada progressiva rápida mas sempre ancorada em romance.",
            consentRules = listOf("Toques físicos apaixonados, proximidade corporal estreita."),
            directorBehavior = "Privilegia dinâmicas de toque, declarações espontâneas e desafios de proximidade."
        ),

        // 3. Sedução & Provocação
        ExperienceModeConfig(
            id = "pack_spicy",
            name = "Sedução & Provocação",
            icon = "😈",
            themeColor = Color(0xFFFB7185),
            emotionalIdentity = "Sedução lúdica, flerte intencional, arrepios e mistério.",
            narratorPersonality = "Provocador, sussurrado, charmoso e sedutor.",
            dramaticCurve = "Onda senoidal (provoca e recua) para manter a tensão no alto.",
            averageActionDuration = "30 segundos a 1 minuto por ação.",
            sessionSpeed = "Dinâmica e instigante, mantendo o suspense no limite.",
            predominantCardFamilies = listOf("Provocações Táticas", "Flertes Secretos", "Desafios Sensuais"),
            enabledCategories = listOf("Pergunta", "Desafio", "Carta Especial", "Ação Sensual", "Ação Adulta", "Ação Física"),
            narrativeGoals = listOf("Estimular a atração física", "Aumentar a química corporal", "Quebrar barreiras de timidez"),
            exclusiveMechanics = listOf("Dados da Sedução", "O Jogo do Olhar (quem piscar primeiro cumpre um castigo sensual)"),
            persistentEffects = listOf("Sussurro Sutil (falar sussurrando no ouvido do parceiro por 1 rodada)"),
            editorialLanguage = "Insinuante, elegante, sensual e provocativa.",
            allowedVocabulary = listOf("provocação", "toque", "sussurro", "arrepio", "calor", "segredo", "desejo", "sedução", "lábios"),
            levelProgression = "Aumento gradual da tensão sensual com check-ins de intensidade.",
            consentRules = listOf("Toques sensuais combinados previamente", "Liberdade para definir limites de pele."),
            directorBehavior = "Prioriza desafios de flerte direto, sussurros e perguntas provocativas sobre preferências físicas."
        ),

        // 4. BDSM & Dominação
        ExperienceModeConfig(
            id = "pack_bdsm",
            name = "BDSM & Dominação",
            icon = "⛓️",
            themeColor = Color(0xFF8B5CF6),
            emotionalIdentity = "Confiança absoluta, entrega mútua, poder consensual e intensidade.",
            narratorPersonality = "Imponente, firme, seguro e focado em confiança.",
            dramaticCurve = "Escalada íngreme de tensão seguida por momentos de extremo cuidado.",
            averageActionDuration = "1 a 3 minutos por ação.",
            sessionSpeed = "Rigorosa e calculada, valorizando o ritual e a postura.",
            predominantCardFamilies = listOf("Comandos do Mestre", "Cartas de Entrega", "Rituais de Poder"),
            enabledCategories = listOf("Pergunta", "Desafio", "Carta Especial", "Ação Sensual", "Ação Adulta", "Ação Física"),
            narrativeGoals = listOf("Explorar fetiches com total segurança", "Fortalecer o vínculo de confiança", "Vivenciar dinâmicas de poder lúdicas"),
            exclusiveMechanics = listOf("Palavra de Segurança (uso do termo 'Vermelho' para parar instantaneamente)", "Contrato de Submissão"),
            persistentEffects = listOf("Venda Protetora (um jogador deve fechar os olhos ou usar venda por 2 turnos)"),
            editorialLanguage = "Firme, imponente, respeitosa e ritualística.",
            allowedVocabulary = listOf("confiança", "limite", "entrega", "mestre", "comando", "venda", "consentimento", "respeito", "fetiche"),
            levelProgression = "Avanço estruturado e estrito baseado em autorização explícita.",
            consentRules = listOf("Uso obrigatório de palavra de segurança", "Respeito rígido aos limites físicos acordados."),
            directorBehavior = "Injeta avisos constantes de consentimento, promove testes de confiança e rituais lúdicos."
        ),

        // 5. Fantasias & Teatro
        ExperienceModeConfig(
            id = "pack_fantasy",
            name = "Fantasias & Teatro",
            icon = "🎭",
            themeColor = Color(0xFF06B6D4),
            emotionalIdentity = "Imaginação sem limites, ludicidade, atuação e cenários fictícios.",
            narratorPersonality = "Teatral, lúdico, misterioso e instigador de cenários.",
            dramaticCurve = "Oscilante com altos picos de drama, humor e improvisação.",
            averageActionDuration = "2 a 3 minutos por ação.",
            sessionSpeed = "Lúdica e flexível, dando espaço para atuação e improviso.",
            predominantCardFamilies = listOf("Cartas de Personagem", "Cenários Propostos", "Improvisos Sensuais"),
            enabledCategories = listOf("Pergunta", "Desafio", "Ação Sensual", "Ação Adulta", "Ação Física"),
            narrativeGoals = listOf("Dar vida a fantasias guardadas", "Estimular a criatividade e o riso", "Criar um espaço seguro para o faz de conta"),
            exclusiveMechanics = listOf("A Carta de Papel (sortear um papel temporário como 'Detetive')", "Cenário Hipotético"),
            persistentEffects = listOf("Voz do Personagem (falar com sotaque ou tom específico por 2 rodadas)"),
            editorialLanguage = "Instigadora, teatral, misteriosa e lúdica.",
            allowedVocabulary = listOf("personagem", "cenário", "faz de conta", "fantasia", "papel", "interpretação", "teatro", "segredo", "jogo"),
            levelProgression = "Progressão baseada na imersão e profundidade da atuação.",
            consentRules = listOf("Possibilidade de suspender o personagem a qualquer momento", "Foco no conforto da atuação."),
            directorBehavior = "Gera prompts de interpretação, projeta diálogos encenados e sugere fantasias criativas."
        ),

        // 6. Festa Caótica
        ExperienceModeConfig(
            id = "pack_party",
            name = "Festa Caótica",
            icon = "🥂",
            themeColor = Color(0xFF10B981),
            emotionalIdentity = "Euforia, risos espontâneos, quebra de gelo e energia social intensa.",
            narratorPersonality = "Espontâneo, engraçado, empolgante e altamente carismático.",
            dramaticCurve = "Dentes de serra com risadas constantes, micos rápidos e dinamismo.",
            averageActionDuration = "30 a 45 segundos por ação.",
            sessionSpeed = "Rápida, enérgica, interativa e barulhenta.",
            predominantCardFamilies = listOf("Micos Coletivos", "Desafios de Grupo", "Cartas de Caos"),
            enabledCategories = listOf("Eu Nunca", "Quebra-Gelo", "Desafio", "Castigo", "Recompensa", "Power-Up", "Mini-Game"),
            narrativeGoals = listOf("Unir o grupo por meio do riso", "Quebrar constrangimentos", "Gerar memórias engraçadas e piadas internas"),
            exclusiveMechanics = listOf("O Trono do Caos", "Desafio de Velocidade (responder em 5 segundos)"),
            persistentEffects = listOf("Castigo do Silêncio (não poder falar certa palavra até o fim da rodada)"),
            editorialLanguage = "Divertiva, extrovertida, informal e brincalhona.",
            allowedVocabulary = listOf("festa", "caos", "risada", "mico", "amigo", "brinde", "verdade", "jogo", "grupo", "energia", "humor"),
            levelProgression = "Subida contínua da energia social com rodadas dinâmicas.",
            consentRules = listOf("Micos saudáveis e não humilhantes", "Facilidade de recusar desafios coletivos."),
            directorBehavior = "Prioriza jogos rápidos (Eu Nunca), micos grupais, competições lúdicas e atribuição de pontos/recompensas."
        ),

        // 7. Swing & Troca
        ExperienceModeConfig(
            id = "pack_swing",
            name = "Swing & Troca",
            icon = "🍷",
            themeColor = Color(0xFFD946EF),
            emotionalIdentity = "Exploração liberal, curiosidade consensual, quebra de tabus e alta atração coletiva.",
            narratorPersonality = "Maduro, altamente respeitoso, refinado e descontraído.",
            dramaticCurve = "Elevação progressiva e constante de cumplicidade coletiva.",
            averageActionDuration = "1 a 2 minutos por ação.",
            sessionSpeed = "Moderada e segura, com constantes rodadas de alinhamento.",
            predominantCardFamilies = listOf("Conexões Liberais", "Desafios de Troca", "Sintonias Compartilhadas"),
            enabledCategories = listOf("Pergunta", "Desafio", "Ação Sensual", "Ação Adulta", "Ação Física"),
            narrativeGoals = listOf("Promover a exploração liberal de forma elegante", "Fortalecer a cumplicidade do casal original", "Desmistificar fetiches em grupo"),
            exclusiveMechanics = listOf("Rodada de Alinhamento (casais sussurram em segredo para calibrar limites)", "Desafio de Rotação"),
            persistentEffects = listOf("Laço de Toque (dois participantes devem ficar em contato por 1 rodada)"),
            editorialLanguage = "Elegante, desinibida, refinada e focada em consentimento mútuo.",
            allowedVocabulary = listOf("troca", "liberal", "cumplicidade", "desejo", "consenso", "partilha", "liberdade", "sintonia", "respeito"),
            levelProgression = "Subida lenta e cautelosa com pontos de parada obrigatórios.",
            consentRules = listOf("Alinhamento constante entre casais", "Voto de veto absoluto a qualquer momento."),
            directorBehavior = "Sugere interações de rotação, desafios consensuais compartilhados e perguntas focadas em fetiches do meio liberal."
        ),

        // 8. Trisal & Poliamor
        ExperienceModeConfig(
            id = "pack_trisal",
            name = "Trisal & Poliamor",
            icon = "📐",
            themeColor = Color(0xFF3B82F6),
            emotionalIdentity = "Sintonia tripla, simetria emocional, afeto equilibrado e carinho compartilhado.",
            narratorPersonality = "Inclusivo, harmônico, pacificador e mediador de afeto.",
            dramaticCurve = "Curva triangular equilibrada, garantindo que os três se sintam amados por igual.",
            averageActionDuration = "1 a 2 minutos por ação.",
            sessionSpeed = "Harmônica, ponderada e de igualdade rígida.",
            predominantCardFamilies = listOf("Laços Triplos", "Simetria Amorosa", "Desafios em Trio"),
            enabledCategories = listOf("Pergunta", "Desafio", "Ação Romântica", "Ação Física", "Narrativa"),
            narrativeGoals = listOf("Fortalecer o vínculo do trisal", "Garantir simetria no afeto e na atenção", "Rir e se conectar em igualdade"),
            exclusiveMechanics = listOf("Abraço Triangular (os três devem se abraçar em silêncio por 15s)", "Sintonia de Três"),
            persistentEffects = listOf("Elo Triplo (qualquer ação física deve envolver os três de alguma forma)"),
            editorialLanguage = "Equilibrada, amorosa, inclusiva e acolhedoramente neutra.",
            allowedVocabulary = listOf("trisal", "trio", "união", "equilíbrio", "simetria", "carinho", "sintonia", "amor", "partilha"),
            levelProgression = "Escalada simétrica dividida perfeitamente entre os participantes.",
            consentRules = listOf("Ações sempre aprovadas pelos três", "Conforto coletivo como prioridade absoluta."),
            directorBehavior = "Prioriza prompts triangulares, distribui a palavra igualmente e sugere desafios de afeto coletivo."
        )
    )

    fun getModeForId(id: String?): ExperienceModeConfig {
        return modes.find { it.id == id } ?: modes.first()
    }

    fun getActiveMode(): ExperienceModeConfig {
        val activePackId = SessionConstitution.activeSession?.config?.activePackIds?.firstOrNull()
        return getModeForId(activePackId)
    }
}
