package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf

/**
 * Game Blueprint Registry (Etapa 14)
 * Central catalog of all active game definitions.
 * Stores blueprints with strict separation between game mechanics and universal/proprietary content.
 * Includes complete internal auto-documentation for each game.
 */
object GameBlueprintRegistry {

    private val blueprints = mutableStateListOf<GameBlueprint>()

    init {
        registerBuiltInBlueprints()
    }

    /**
     * Registers a new Game Blueprint. Allows dynamic addition of future expansions or downloaded games.
     */
    fun registerBlueprint(blueprint: GameBlueprint) {
        if (blueprints.none { it.identity.id == blueprint.identity.id }) {
            blueprints.add(blueprint)
        }
    }

    /**
     * Retrieves all registered blueprints.
     */
    fun getAllBlueprints(): List<GameBlueprint> = blueprints.toList()

    /**
     * Finds a blueprint by its unique ID.
     */
    fun getBlueprint(id: String): GameBlueprint? = blueprints.find { it.identity.id == id }

    /**
     * Loads the registered built-in blueprints adhering to strict Game Design Bible.
     */
    private fun registerBuiltInBlueprints() {
        
        // =========================================================================
        // 1. TRUTH OR DARE BLUEPRINT (Verdade ou Desafio / Sinceridade)
        // =========================================================================
        registerBlueprint(
            GameBlueprint(
                identity = BlueprintIdentity(
                    id = "truth_or_dare_blueprint",
                    nome = "Verdade ou Desafio Real 🤫",
                    descricao = "O clássico jogo de revelações e testes de coragem, reimaginado sob a curva psicológica e narrativas adaptativas do Mestre de Jogo.",
                    objetivo = "Quebrar barreiras interpessoais e incentivar a cumplicidade através de perguntas sinceras e desafios corporais lúdicos.",
                    publicoAlvo = "Iniciante a Experiente",
                    tempoMedioMinutos = 30,
                    jogadoresMin = 2,
                    jogadoresMax = 12,
                    modosSuportados = listOf("Casal", "Grupo", "Festa", "Swing")
                ),
                psychology = BlueprintPsychology(
                    emocaoInicial = "Tensão Leve (Expectativa)",
                    emocaoFinal = "Cumplicidade Máxima e Risos",
                    curvaEmocionalRecomendada = listOf("Quebra-gelo", "Curiosidade", "Conexão", "Provocação", "Clímax", "Descompressão"),
                    objetivoPsicologico = "Aproximar os participantes e diluir a vergonha gradualmente através do riso compartilhado e vulnerabilidade consentida.",
                    perfilRecomendado = "Tímido, Romântico ou Provocador"
                ),
                gameplay = BlueprintGameplay(
                    loopPrincipalDesc = "Os jogadores alternam turnos escolhendo revelar uma verdade íntima ou cumprir um desafio físico/comportamental, sob as intervenções pontuais de cartas especiais e castigos automáticos do Mestre.",
                    fluxoRodadaEtapas = listOf(
                        "1. Sorteio do Jogador Ativo pelo Mestre",
                        "2. Declaração do Mestre sintonizando o clima",
                        "3. Escolha do Jogador: Verdade ou Desafio",
                        "4. Aplicação do Conteúdo da Universal Content Library",
                        "5. Avaliação do cumprimento pela mesa",
                        "6. Atribuição de XP ou aplicação de Castigo em caso de recusa",
                        "7. Incremento sutil de intensidade para o próximo jogador"
                    ),
                    mecanicasExclusivas = listOf("Escolha Binária (Verdade/Desafio)", "Votação do Grupo", "Barganha por Pontos"),
                    eventosExclusivos = listOf("Verdade Coletiva", "Desafio em Dupla"),
                    cartasExclusivas = listOf("Carta do Sussurro", "Confissão Premiada"),
                    poderesExclusivos = listOf("Desviar Pergunta", "Dobrar Castigo")
                ),
                progression = BlueprintProgression(
                    level1Desc = "Fase Leve: Perguntas divertidas de infância e desafios de mímica bobos.",
                    level2Desc = "Fase Conforto: Descoberta de hábitos engraçados, carinhos inocentes nos ombros.",
                    level3Desc = "Fase Conexão: Declarações e revelações de afinidades profundas, olhares fixos por 30 segundos.",
                    level4Desc = "Fase Sensual: Massagens relaxantes de 45 segundos, segredos sussurrados no ouvido.",
                    level5Desc = "Fase Clímax: Desafios intensos e sussurros quentes para jogar a dois em intimidade."
                ),
                proprietaryLibrary = BlueprintProprietaryLibrary(
                    perguntasTemplates = listOf(
                        "[PLAYER], qual foi o momento em que você percebeu que gostava de verdade de [TARGET]?",
                        "[PLAYER], conte uma travessura boba que você cometeu na escola e ninguém sabe."
                    ),
                    desafiosTemplates = listOf(
                        "[PLAYER], faça um carinho suave no rosto de [TARGET] enquanto diz três coisas fofas sobre ele.",
                        "[PLAYER], imite um comercial romântico exagerado e faça uma jura para [TARGET]."
                    ),
                    frasesMestreTemplates = listOf(
                        "O Mestre do Jogo quer sinceridade total hoje! Quem mentir, o olhar entrega...",
                        "O clima está perfeito para sair da zona de conforto. Preparem os corações!"
                    )
                ),
                statistics = BlueprintStatistics(
                    conquistasDesbloqueaveis = listOf("Sincero Impiedoso", "Corajoso Supremo", "Cupido Sintonizado")
                ),
                endSummary = BlueprintEndSummary(
                    resumoTexto = "Partida concluída! Vocês compartilharam revelações marcantes e demonstraram grande coragem.",
                    rankingDesc = "1º Lugar: Sincero do Ano | Último Lugar: Mestre da Esquiva",
                    perfilPsicologicoResultante = "Grupo Sintonizado e Conectado",
                    recomendacaoAutomatica = "Recomendamos jogar 'Leilão de Desejos' para canalizar a cumplicidade criada.",
                    proximoJogoSugeridoId = "desire_auction_blueprint"
                ),
                dna = listOf(GameDNA.ROMANTICO, GameDNA.SOCIAL, GameDNA.SENSUAL),
                internalDocumentation = """
                    === DOCUMENTAÇÃO INTERNA: VERDADE OU DESAFIO REAL ===
                    
                    1. FLUXO TÉCNICO:
                       - O jogo utiliza a mecânica de turnos circulares com sorteador aleatório que evita repetição do último jogador.
                       - Ao selecionar Verdade ou Desafio, o ContentDirectorAI é acionado requisitando a tag correspondente.
                       - Caso o jogador desista, aciona-se o PunishmentLibrary para gerar uma consequência lúdica.
                       
                    2. REGRAS DE COMPORTAMENTO:
                       - Consentimento em primeiro lugar: Caso um desafio físico seja sorteado, o botão 'Substituir por Segurança' fica disponível.
                       - O Mestre intervém a cada 3 rodadas com comentários bem-humorados e reajuste da curva emocional.
                       
                    3. INTEGRAÇÕES:
                       - Totalmente integrado ao ExperiencePackManager para receber filtros de pacotes ativos (Romance, Festa, Sensual).
                       - Salva estatísticas de XP e moedas acumuladas no ProgressionEngine do app.
                """.trimIndent()
            )
        )

        // =========================================================================
        // 2. NEVER HAVE I EVER BLUEPRINT (Eu Nunca)
        // =========================================================================
        registerBlueprint(
            GameBlueprint(
                identity = BlueprintIdentity(
                    id = "never_have_i_ever_blueprint",
                    nome = "Eu Nunca Supremo 🍷",
                    descricao = "O famoso jogo de revelações coletivas onde quem já cometeu a ação descrita deve assumir a culpa diante de todos.",
                    objetivo = "Descobrir segredos hilários e histórias não contadas dos participantes em uma dinâmica rápida e barulhenta.",
                    publicoAlvo = "Festa e Amigos",
                    tempoMedioMinutos = 20,
                    jogadoresMin = 2,
                    jogadoresMax = 15,
                    modosSuportados = listOf("Grupo", "Festa", "Casal", "Poliamor")
                ),
                psychology = BlueprintPsychology(
                    emocaoInicial = "Curiosidade e Risadinhas",
                    emocaoFinal = "Descontração e zero tabus",
                    curvaEmocionalRecomendada = listOf("Quebra-gelo", "Curiosidade", "Festa", "Descompressão"),
                    objetivoPsicologico = "Eliminar julgamentos sociais e aproximar as pessoas através da identificação mútua de erros e situações embaraçosas.",
                    perfilRecomendado = "Festa, Extrovertido ou Brincalhão"
                ),
                gameplay = BlueprintGameplay(
                    loopPrincipalDesc = "Uma frase de 'Eu Nunca' é sorteada da biblioteca. Todos os jogadores que já realizaram aquela ação precisam interagir (beber, dar um passo à frente, ou pressionar o botão 'Eu Já' na tela).",
                    fluxoRodadaEtapas = listOf(
                        "1. Sorteio de uma carta de Eu Nunca",
                        "2. Leitura solene pelo Mestre de Jogo",
                        "3. Reação simultânea dos participantes",
                        "4. Compartilhamento opcional de histórias marcantes",
                        "5. Penalidades e recompensas por pontuação rápida",
                        "6. Próxima rodada"
                    ),
                    mecanicasExclusivas = listOf("Ação Simultânea", "Sinceridade Coletiva", "História Opcional por XP extra"),
                    eventosExclusivos = listOf("Momento da Verdade", "Quem Bebe Mais"),
                    cartasExclusivas = listOf("Carta da Blindagem", "Inversão de Culpa"),
                    poderesExclusivos = listOf("Intimar Explicação", "Silenciar Próximo")
                ),
                progression = BlueprintProgression(
                    level1Desc = "Leve: Situações de infância, escola e trapalhadas diárias bobas.",
                    level2Desc = "Curiosidade: Mentiras bobas para chefes ou desculpas de trânsito.",
                    level3Desc = "Festa: Confissões de noites selvagens e micos em baladas.",
                    level4Desc = "Sensual: Flertes, aplicativos de namoro e encontros embaraçosos.",
                    level5Desc = "Adulto: Fantasias, encontros inusitados e segredos proibidos."
                ),
                proprietaryLibrary = BlueprintProprietaryLibrary(
                    perguntasTemplates = listOf(
                        "Eu nunca dormi em uma reunião de trabalho importante ou aula chata.",
                        "Eu nunca fingi estar falando ao celular para evitar conversar com alguém na rua."
                    ),
                    frasesMestreTemplates = listOf(
                        "Quem não tem pecado que atire a primeira pedra... ou dê o primeiro gole!",
                        "Eu sei que metade de vocês está mentindo, mas o Mestre perdoa... por enquanto!"
                    )
                ),
                statistics = BlueprintStatistics(
                    conquistasDesbloqueaveis = listOf("Livro Aberto", "Misterioso Intocável", "Baladeiro Oficial")
                ),
                endSummary = BlueprintEndSummary(
                    resumoTexto = "Parabéns por assumirem suas trapalhadas! Agora vocês se conhecem melhor (e talvez tenham medo uns dos outros).",
                    rankingDesc = "Mais Ativo: Historiador Oficial | Menos Ativo: Santo do Grupo",
                    perfilPsicologicoResultante = "Grupo Desinibido e Alegre",
                    recomendacaoAutomatica = "Sugerimos o 'Poder das Fantasias' para esquentar ainda mais a sintonia.",
                    proximoJogoSugeridoId = "fantasy_power_blueprint"
                ),
                dna = listOf(GameDNA.SOCIAL, GameDNA.CAOTICO, GameDNA.COMPETITIVO),
                internalDocumentation = """
                    === DOCUMENTAÇÃO INTERNA: EU NUNCA SUPREMO ===
                    
                    1. FLUXO TÉCNICO:
                       - Jogo totalmente sem turnos individuais fixos, ideal para agitação de grupos e quebra de gelo rápido.
                       - O ContentDirectorAI filtra frases apenas com a tag "Nunca".
                       
                    2. REGRAS DE COMPORTAMENTO:
                       - Ninguém é obrigado a contar os detalhes da história por trás de seu 'Eu Já', mantendo a privacidade.
                       
                    3. INTEGRAÇÕES:
                       - Conectado with o AnalyticsEngine para computar tendências de mentiras vs verdades assumidas.
                """.trimIndent()
            )
        )

        // =========================================================================
        // 3. DESIRE AUCTION BLUEPRINT (Leilão de Desejos)
        // =========================================================================
        registerBlueprint(
            GameBlueprint(
                identity = BlueprintIdentity(
                    id = "desire_auction_blueprint",
                    nome = "Leilão de Desejos 🔨",
                    descricao = "Uma disputa estratégica onde carinhos, massagens, favores e fantasias são leiloados por moedas fictícias de cumplicidade.",
                    objetivo = "Negociar toques físicos e afeto de maneira consentida, transformando cumplicidade amorosa em um divertido jogo de lances e trocas.",
                    publicoAlvo = "Casal e Trisal",
                    tempoMedioMinutos = 25,
                    jogadoresMin = 2,
                    jogadoresMax = 3,
                    modosSuportados = listOf("Casal", "Trisal")
                ),
                psychology = BlueprintPsychology(
                    emocaoInicial = "Disputa Divertida",
                    emocaoFinal = "Tensão Romântica e Intimidade",
                    curvaEmocionalRecomendada = listOf("Curiosidade", "Conexão", "Provocação", "Contato", "Clímax"),
                    objetivoPsicologico = "Introduzir negociação saudável de desejos e limites através de uma mecânica de mercado financeiro lúdica e descontraída.",
                    perfilRecomendado = "Estratégico, Competitivo ou Romântico"
                ),
                gameplay = BlueprintGameplay(
                    loopPrincipalDesc = "O Mestre apresenta uma 'Carta de Desejo' (carinho, massagem, revelação ou promessa). Os parceiros dão lances usando moedas da partida. Quem vencer o leilão leva o direito de receber ou aplicar o desejo.",
                    fluxoRodadaEtapas = listOf(
                        "1. Revelação da Carta de Desejo pelo Leiloeiro (Mestre)",
                        "2. Sorteio de Moedas da Rodada",
                        "3. Lances alternados e blefes de mercado",
                        "4. Martelo batido! O vencedor executa ou recebe a recompensa",
                        "5. Transferência de fundos fictícios",
                        "6. Próximo lote"
                    ),
                    mecanicasExclusivas = listOf("Lances por Turno", "Blefe Financeiro", "Mercado de Favores"),
                    eventosExclusivos = listOf("Lote Duplo", "Crash da Bolsa de Amor"),
                    cartasExclusivas = listOf("Moeda de Ouro", "Carta de Embargo"),
                    poderesExclusivos = listOf("Congelar Lance", "Roubar Lote")
                ),
                progression = BlueprintProgression(
                    level1Desc = "Lote Bronze: Favores domésticos, beijos rápidos, elogios formais.",
                    level2Desc = "Lote Prata: Cafuné de 1 minuto, preparar a bebida favorita do parceiro.",
                    level3Desc = "Lote Ouro: Massagem relaxante nos ombros com óleo perfumado.",
                    level4Desc = "Lote Platina: Sessão de carícias sem interrupções por 2 minutos.",
                    level5Desc = "Lote Diamante: Fantasias ousadas e realização de desejos profundos."
                ),
                proprietaryLibrary = BlueprintProprietaryLibrary(
                    perguntasTemplates = listOf(
                        "Qual o valor que você daria por um abraço apertado de 1 minuto agora?",
                        "Se você pudesse comprar um segredo do parceiro, quanto pagaria?"
                    ),
                    desafiosTemplates = listOf(
                        "LANCE REAL: Massagem suave nas costas usando cremes.",
                        "LANCE REAL: Beijo demorado e carinhoso de cinema."
                    ),
                    frasesMestreTemplates = listOf(
                        "Quem dá mais por esse toque de carinho inesquecível?",
                        "Dou-lhe uma, dou-lhe duas... batido o martelo da sedução!"
                    )
                ),
                statistics = BlueprintStatistics(
                    conquistasDesbloqueaveis = listOf("Magnata do Amor", "Blefador Nato", "Investidor de Carícias")
                ),
                endSummary = BlueprintEndSummary(
                    resumoTexto = "Leilão encerrado! A economia do amor está aquecida e cheia de carinho a ser cobrado.",
                    rankingDesc = "Mais Rico em Afeto: Vencedor do Lote de Ouro",
                    perfilPsicologicoResultante = "Casal em perfeita sintonia financeira e afetiva",
                    recomendacaoAutomatica = "Recomendamos agora o 'Poder das Fantasias' para canalizar a intimidade.",
                    proximoJogoSugeridoId = "fantasy_power_blueprint"
                ),
                dna = listOf(GameDNA.ESTRATEGICO, GameDNA.COMPETITIVO, GameDNA.SENSUAL),
                internalDocumentation = """
                    === DOCUMENTAÇÃO INTERNA: LEILÃO DE DESEJOS ===
                    
                    1. FLUXO TÉCNICO:
                       - Gerencia saldo de carteiras fictícias no ViewModel de gameplay.
                       - A cada lote, lê os lances sequenciais com Timer ativo para evitar travamento.
                       
                    2. REGRAS DE COMPORTAMENTO:
                       - Todo lote arrematado deve ser cumprido de imediato, garantindo o dinamismo da sessão.
                """.trimIndent()
            )
        )

        // =========================================================================
        // 4. FANTASY POWER BLUEPRINT (Poder das Fantasias)
        // =========================================================================
        registerBlueprint(
            GameBlueprint(
                identity = BlueprintIdentity(
                    id = "fantasy_power_blueprint",
                    nome = "Poder das Fantasias ⚡",
                    descricao = "Explore cenários, papéis e fantasias secretas com total conforto, segurança de consentimento e gamificação instigante.",
                    objetivo = "Alcançar a máxima conexão afetiva e desinibição entre casais maduros através de jogos de representação e exploração sensorial.",
                    publicoAlvo = "Adulto / Premium",
                    tempoMedioMinutos = 40,
                    jogadoresMin = 2,
                    jogadoresMax = 2,
                    modosSuportados = listOf("Casal", "Swing")
                ),
                psychology = BlueprintPsychology(
                    emocaoInicial = "Expectativa e Arrepio",
                    emocaoFinal = "Cumplicidade Ardente e Romance",
                    curvaEmocionalRecomendada = listOf("Conexão", "Provocação", "Contato", "Tensão", "Clímax", "Descompressão"),
                    objetivoPsicologico = "Desmistificar medos, fortalecer o consentimento e elevar a intimidade romântica e física a novos patamares.",
                    perfilRecomendado = "Ousado, Sensual ou Romântico"
                ),
                gameplay = BlueprintGameplay(
                    loopPrincipalDesc = "Os parceiros compõem uma 'Fantasia Secreta' escolhendo cartas de Cenário, Atitude, Toque Sensorial e Diálogo. O Mestre avalia a sintonia de vontades e dá XP extra por concordância mútua.",
                    fluxoRodadaEtapas = listOf(
                        "1. Sorteio do Cenário das Fantasias",
                        "2. Escolha Secreta de Toques e Frases Proibidas",
                        "3. Revelação simultânea das preferências",
                        "4. Execução lúdica da cena consentida",
                        "5. Atribuição de pontos de Sedução",
                        "6. Próxima rodada"
                    ),
                    mecanicasExclusivas = listOf("Escolha Secreta Dupla", "Cenário Interativo", "Termômetro de Consentimento"),
                    eventosExclusivos = listOf("Apagão Romântico", "Cenário Surpresa"),
                    cartasExclusivas = listOf("Carta do Desejo Oculto", "Carta da Rendição"),
                    poderesExclusivos = listOf("Veto de Toque", "Intensificar Clima")
                ),
                progression = BlueprintProgression(
                    level1Desc = "Fase 1: Cenários leves, como encontro romântico em Paris ou jantar às cegas.",
                    level2Desc = "Fase 2: Troca de massagens suaves nas costas com olhos vendados.",
                    level3Desc = "Fase 3: Sussurros íntimos sobre toques físicos preferidos.",
                    level4Desc = "Fase 4: Interpretação de papéis charmosos de flerte em bar de hotel.",
                    level5Desc = "Fase 5: Clímax de toques e fantasias com concordância mútua impecável."
                ),
                proprietaryLibrary = BlueprintProprietaryLibrary(
                    perguntasTemplates = listOf(
                        "[PLAYER], qual cenário exótico você mais gostaria de passar uma noite de paixão com [TARGET]?",
                        "[PLAYER], conte qual toque de [TARGET] mais te dá arrepios na nuca."
                    ),
                    desafiosTemplates = listOf(
                        "FANTASIA REAL: Vende os olhos de [TARGET] e faça cócegas leves com as pontas dos dedos por 1 minuto.",
                        "FANTASIA REAL: Sussurre um convite ousado no pescoço de [TARGET] com voz calma."
                    ),
                    frasesMestreTemplates = listOf(
                        "O clima atingiu a temperatura máxima. Deixem os desejos conduzirem os corações.",
                        "O amor não tem segredos quando a sintonia é perfeita."
                    )
                ),
                statistics = BlueprintStatistics(
                    conquistasDesbloqueaveis = listOf("Mestre da Sedução", "Ousado Sem Limites", "Sintonizados na Paixão")
                ),
                endSummary = BlueprintEndSummary(
                    resumoTexto = "Vocês concluíram a sessão de fantasias. A intimidade de vocês atingiu o nível máximo histórico!",
                    rankingDesc = "Compatibilidade de Fantasias: 98% (Sintonia Perfeita)",
                    perfilPsicologicoResultante = "Parceiros íntimos sem barreiras",
                    recomendacaoAutomatica = "Que tal uma massagem relaxante pós-jogo para acalmar os corações?",
                    proximoJogoSugeridoId = "truth_or_dare_blueprint"
                ),
                dna = listOf(GameDNA.SENSUAL, GameDNA.NARRATIVO, GameDNA.ROMANTICO),
                internalDocumentation = """
                    === DOCUMENTAÇÃO INTERNA: PODER DAS FANTASIAS ===
                    
                    1. FLUXO TÉCNICO:
                       - Utiliza o 'Termômetro de Consentimento' com aprovação dupla e instantânea via Jetpack Compose.
                       - Exclusivo para maiores de 18 anos, exigindo confirmação ativa no onboarding do jogo.
                       
                    2. REGRAS DE COMPORTAMENTO:
                       - Qualquer um dos jogadores pode pressionar 'Pausa Conforto' a qualquer segundo para silenciar o jogo e relaxar.
                """.trimIndent()
            )
        )
    }
}
