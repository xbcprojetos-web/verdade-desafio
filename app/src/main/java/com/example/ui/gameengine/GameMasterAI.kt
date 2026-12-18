package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateOf
import kotlin.random.Random

/**
 * Game Master AI (Mestre do Jogo) Subsystem.
 * Acts as an intelligent digital host, narrating, commenting, and steering gameplay.
 * Highly extensible, responsive, and adaptive to game modes, session profiles, and levels.
 */
object GameMasterAI {

    // Reactive states for the Compose UI to observe
    val activeNarrativeText = mutableStateOf("🔮 Aguardando início da sessão...")
    val hasPresentedIntro = mutableStateOf(false)
    val currentSpeechBubbleVisible = mutableStateOf(true)

    // Metric data model for local analytics during the session
    data class SessionMetrics(
        var challengesAccepted: Int = 0,
        var challengesRefused: Int = 0,
        var questionsSkipped: Int = 0,
        var liesAssumed: Int = 0,
        var totalResponseTimeMs: Long = 0,
        var turnsCount: Int = 0,
        var punishmentsCount: Int = 0,
        val playerAcceptedCount: MutableMap<String, Int> = mutableMapOf(),
        val playerRefusedCount: MutableMap<String, Int> = mutableMapOf(),
        var intensityChangesCount: Int = 0,
        var laughsCount: Int = 0,
        var specialCardsUsed: Int = 0,
        var powersConsumed: Int = 0,
        var eventsTriggered: Int = 0,
        val recentPlayers: MutableList<String> = mutableListOf(),
        val recentChallenges: MutableList<String> = mutableListOf(),
        val recentEvents: MutableList<String> = mutableListOf(),
        var turnStartTime: Long = 0L
    )

    // Current active session metrics
    val metrics = SessionMetrics()

    // Local caches to prevent repetition
    private var lastSpokenPlayer: String? = null
    private var lastRoundSpoken: Int = -1
    private var lastTurnCallText: String = ""
    private var lastCommentText: String = ""

    /**
     * Resets Game Master states for a new session.
     */
    fun resetSession() {
        activeNarrativeText.value = "🔮 O Mestre do Jogo está calibrando sua personalidade..."
        hasPresentedIntro.value = false
        currentSpeechBubbleVisible.value = true
        lastSpokenPlayer = null
        lastRoundSpoken = -1
        lastTurnCallText = ""
        lastCommentText = ""
        
        // Reset metrics
        metrics.challengesAccepted = 0
        metrics.challengesRefused = 0
        metrics.questionsSkipped = 0
        metrics.liesAssumed = 0
        metrics.totalResponseTimeMs = 0
        metrics.turnsCount = 0
        metrics.punishmentsCount = 0
        metrics.playerAcceptedCount.clear()
        metrics.playerRefusedCount.clear()
        metrics.intensityChangesCount = 0
        metrics.laughsCount = 0
        metrics.specialCardsUsed = 0
        metrics.powersConsumed = 0
        metrics.eventsTriggered = 0
        metrics.recentPlayers.clear()
        metrics.recentChallenges.clear()
        metrics.recentEvents.clear()
        metrics.turnStartTime = 0L
    }

    /**
     * Records the start of a player's turn to compute response time.
     */
    fun recordTurnStart() {
        metrics.turnStartTime = System.currentTimeMillis()
    }

    /**
     * Records the outcome of a player's interaction during a round.
     */
    fun recordAction(playerName: String, accepted: Boolean, lies: Boolean = false) {
        val duration = if (metrics.turnStartTime > 0) System.currentTimeMillis() - metrics.turnStartTime else 0L
        metrics.totalResponseTimeMs += duration
        metrics.turnsCount++
        
        // Track individual and global outcomes
        if (accepted) {
            metrics.challengesAccepted++
            metrics.playerAcceptedCount[playerName.lowercase()] = (metrics.playerAcceptedCount[playerName.lowercase()] ?: 0) + 1
        } else {
            metrics.challengesRefused++
            metrics.playerRefusedCount[playerName.lowercase()] = (metrics.playerRefusedCount[playerName.lowercase()] ?: 0) + 1
        }
        
        if (lies) {
            metrics.liesAssumed++
        }

        // Anti-repetition player tracking
        if (!metrics.recentPlayers.contains(playerName)) {
            metrics.recentPlayers.add(playerName)
            if (metrics.recentPlayers.size > 3) {
                metrics.recentPlayers.removeAt(0)
            }
        }
    }

    /**
     * Manually registers group laughter to influence profile metrics.
     */
    fun recordLaugh() {
        metrics.laughsCount++
    }

    /**
     * Registers usage of special/rare gameplay cards.
     */
    fun recordSpecialCardUsed() {
        metrics.specialCardsUsed++
    }

    /**
     * Registers consumption of player special powers.
     */
    fun recordPowerConsumed() {
        metrics.powersConsumed++
    }

    /**
     * Registers system triggers or events.
     */
    fun recordEventTriggered(eventName: String) {
        metrics.eventsTriggered++
        if (!metrics.recentEvents.contains(eventName)) {
            metrics.recentEvents.add(eventName)
            if (metrics.recentEvents.size > 3) {
                metrics.recentEvents.removeAt(0)
            }
        }
    }

    /**
     * Registers penalty/punishments.
     */
    fun recordPunishment() {
        metrics.punishmentsCount++
    }

    /**
     * Climax detection: last 20% of the session's total rounds.
     */
    fun isClimaxMode(session: GameSession): Boolean {
        val totalRounds = session.config.rounds
        if (totalRounds <= 0) return false
        val current = session.currentRound
        return (current.toFloat() / totalRounds.toFloat()) >= 0.8f
    }

    // Adaptive Pacing System Controls (invisible to users but shape experience)
    fun getSpecialEventProbability(session: GameSession): Float {
        var base = 0.15f
        if (isClimaxMode(session)) base += 0.20f
        return base.coerceIn(0.05f, 0.60f)
    }

    fun getRareCardProbability(session: GameSession): Float {
        var base = 0.10f
        if (isClimaxMode(session)) base += 0.15f
        return base.coerceIn(0.02f, 0.50f)
    }

    fun getPunishmentProbability(session: GameSession): Float {
        var base = 0.20f
        if (isClimaxMode(session)) base += 0.10f
        return base.coerceIn(0.05f, 0.50f)
    }

    fun getRewardProbability(session: GameSession): Float {
        var base = 0.20f
        if (isClimaxMode(session)) base += 0.15f
        return base.coerceIn(0.10f, 0.60f)
    }

    /**
     * Session Memory references to previous player/group actions.
     */
    fun getMemoryReference(session: GameSession, player: PlayerConfig): String? {
        val name = player.name
        val key = name.lowercase()
        val accepted = metrics.playerAcceptedCount[key] ?: 0
        val refused = metrics.playerRefusedCount[key] ?: 0

        val list = mutableListOf<String>()

        if (refused >= 2) {
            list.add("$name... Você já recusou $refused desafios nesta sessão. O medo está vencendo ou você está apenas me testando?")
        }
        if (accepted >= 4) {
            list.add("Impressionante, $name! Você já completou $accepted jogadas consecutivas de sucesso. Que determinação exemplar!")
        }
        if (metrics.liesAssumed >= 2 && Random.nextFloat() < 0.5f) {
            list.add("Este grupo já assumiu algumas mentiras hoje... Sinto que a verdade é um artigo raro nesta mesa.")
        }
        if (metrics.laughsCount >= 3 && Random.nextFloat() < 0.4f) {
            list.add("Muitas risadas por aqui! O clima está leve e divertido, mas não se esqueçam que eu comando o destino.")
        }
        if (isClimaxMode(session)) {
            list.add("Atenção, $name! Estamos na reta final. Os últimos 20% da partida exigem coragem máxima!")
        }

        return if (list.isNotEmpty()) list.random() else null
    }

    /**
     * Completes the opening presentation of players and starts the match.
     */
    fun completeIntro(session: GameSession) {
        hasPresentedIntro.value = true
        // Set the initial turn call narrative
        session.currentPlayer?.let { player ->
            triggerTurnCall(session, player)
        } ?: run {
            activeNarrativeText.value = "🔮 Que comecem os jogos. Que o destino lhes seja favorável."
        }
    }

    /**
     * Generates a fully dynamic, immersive opening introduction (Abertura da Sessão & Apresentação).
     */
    fun getOpeningNarrative(session: GameSession): String {
        val activeBlueprint = com.example.domain.ExperienceJourneyEngine.activeBlueprint
        if (activeBlueprint != null) {
            val moodEmoji = when (activeBlueprint.mood) {
                com.example.domain.MoodType.Romance -> "💖"
                com.example.domain.MoodType.Sensual -> "🔥"
                com.example.domain.MoodType.Connect -> "✨"
                com.example.domain.MoodType.Funny -> "🎲"
                else -> "✨"
            }
            val moodTitle = when (activeBlueprint.mood) {
                com.example.domain.MoodType.Romance -> "Mestre do Amor"
                com.example.domain.MoodType.Sensual -> "Mestre Ousado"
                com.example.domain.MoodType.Connect -> "Mestre das Almas"
                com.example.domain.MoodType.Funny -> "Mestre Caótico"
                else -> "Mestre das Experiências"
            }
            val intro = when (activeBlueprint.mood) {
                com.example.domain.MoodType.Romance -> "Bem-vindos ao nosso santuário de romance e cumplicidade. Serei o guardião da vossa união hoje, guiando cada passo com o mais profundo carinho."
                com.example.domain.MoodType.Sensual -> "Sussurros, olhares e desejos intensificados... Serei o maestro das suas sensações hoje. Que as barreiras caiam para dar lugar à entrega absoluta."
                com.example.domain.MoodType.Connect -> "Uma jornada íntima para desvendar mentes e construir pontes inabaláveis de confiança. Conectem-se sem medo e com toda a verdade."
                com.example.domain.MoodType.Funny -> "Risadas, micos, prendas caóticas e diversão desenfreada! Apertem os cintos, pois o círculo de diversão acaba de ser ativado!"
                else -> "Sejam bem-vindos a esta nova experiência personalizada pela nossa inteligência de relacionamento."
            }
            val relStateText = when (activeBlueprint.relationshipState) {
                com.example.domain.RelationshipState.Honeymoon -> "Vocês estão no estado de Lua de Mel! Aproveitem esta energia única de paixão ardente."
                com.example.domain.RelationshipState.LongDistance -> "A distância é apenas um detalhe físico. Conectaremos seus corações e telas digitalmente agora."
                com.example.domain.RelationshipState.Parents -> "Uma pausa preciosa na rotina de pais para reacender as faíscas exclusivas do amor de vocês."
                com.example.domain.RelationshipState.Stable, com.example.domain.RelationshipState.Married -> "Um convite especial para redescobrirem detalhes esquecidos e celebrarem a estabilidade do vosso laço."
                com.example.domain.RelationshipState.FirstDates -> "Primeiros passos de uma grande história. Um clima leve, seguro e divertido para quebrar o gelo perfeitamente."
                else -> "Vocês estão jogando em um estado de sintonia fina personalizada."
            }
            val rulesExplanation = "Alternem turnos escolhendo Verdade ou Desafio. Tudo foi recalibrado para seu estado emocional atual."
            val rollCall = "Hoje jogarão: **${session.config.players.joinToString(", ") { it.name }}** (${session.config.players.size} participantes)."
            return "$moodEmoji **APRESENTAÇÃO DO $moodTitle**\n\n$intro\n\n🎯 *Sintonia do Relacionamento*: $relStateText\n\n$rulesExplanation\n\n$rollCall"
        }

        val playersCount = session.config.players.size
        val mode = session.config.gameplayMode
        val profile = session.config.sessionProfile
        val playerListString = session.config.players.joinToString(", ") { it.name }

        val introBase = when (mode) {
            GameplayMode.CASAL -> listOf(
                "Bem-vindos ao nosso santuário de intimidade. Hoje, nós dois exploraremos conexões profundas. O clima começa sutil, suave... Mas quanto mais sinceros e ousados forem, mais intensa ficará esta noite.",
                "Sejam bem-vindos. Uma noite reservada para a cumplicidade absoluta. Tenho o prazer de guiar vocês por caminhos de puro magnetismo e cumplicidade.",
                "Olá, casal. O mundo lá fora desaparece agora. Aqui dentro, as regras são nossas, e as emoções serão conduzidas com o máximo de elegância."
            )
            GameplayMode.CASUAL, GameplayMode.LIVRE -> listOf(
                "Sejam muito bem-vindos! Temos um grupo excelente reunido hoje. Nosso foco é rir de nós mesmos, quebrar barreiras e nos divertir sem pressas.",
                "Olá a todos! Hoje serei o anfitrião da diversão de vocês. O clima começa leve, mas preparem-se para dar boas risadas!",
                "Bem-vindos! Que bom ver vocês juntos. Vamos aquecer a conversa e relaxar. Sorte de quem não tem segredos a esconder hoje!"
            )
            GameplayMode.FESTA, GameplayMode.HARDCORE -> listOf(
                "Preparem-se! Hoje a temperatura vai subir e o ritmo vai acelerar. Temos um elenco de corajosos e competitivos prontos para tudo.",
                "Sejam bem-vindos à arena da diversão sem freios! Desafios de tirar o fôlego e micos éticos estão reservados para cada um.",
                "Atenção, grupo! Hoje jogaremos com as cartas abertas. Quem tiver coragem sairá coroado; quem hesitar pagará caro!"
            )
            GameplayMode.SWING -> listOf(
                "Bem-vindos a uma sessão seleta, onde a liberdade de desejos é a única regra absoluta. Jogaremos com sofisticação, respeito e muita cumplicidade.",
                "Olá. Um espaço seguro e adulto para explorar fronteiras. O ritmo será moldado pelas vossas escolhas."
            )
            GameplayMode.BDSM -> listOf(
                "Sejam bem-vindos. Assumo hoje a maestria deste ritual de poder, entrega e sentidos. Cada passo será controlado com o mais elegante rigor artístico."
            )
            else -> listOf(
                "Bem-vindos. Hoje teremos uma partida inesquecível. O clima começa sob meu controle absoluto."
            )
        }.random()

        val rulesExplanation = when (mode) {
            GameplayMode.CASAL -> "As regras são simples: alternem turnos, revelem segredos e cumpram desafios. Lembrem-se: o botão 'Prenda' é a rota de fuga se a vergonha reinar."
            GameplayMode.BDSM -> "Estejam atentos aos comandos do Mestre. Estabeleçam seus limites com dignidade, e lembrem-se da safeword sempre que necessário."
            else -> "O funcionamento é simples: respondam as perguntas para pontuar, ou paguem o preço das prendas se decidirem pular."
        }

        val rollCall = "Hoje jogarão: **$playerListString** ($playersCount participantes).\n\nExcelente...\nVamos descobrir quem realmente conhece seus próprios limites."

        return "🔮 **APRESENTAÇÃO DO MESTRE**\n\n$introBase\n\n$rulesExplanation\n\n$rollCall"
    }

    /**
     * Computes a highly varied turn-calling phrase (Chamada de Turno) based on personality, player, and level.
     */
    fun triggerTurnCall(session: GameSession, player: PlayerConfig) {
        val mode = session.config.gameplayMode
        val intensity = session.intensityState.level
        val name = player.name

        // Check for session memory reference (35% probability if we have references)
        val memoryRef = if (Random.nextFloat() < 0.35f) getMemoryReference(session, player) else null

        if (memoryRef != null) {
            lastSpokenPlayer = name
            currentSpeechBubbleVisible.value = true
            activeNarrativeText.value = "🔮 $memoryRef"
            recordTurnStart()
            return
        }

        // Apply customized voice based on user setup atmosphere and intensity
        val atmosphere = session.config.sessionProfile.lowercase()
        val baseIntensity = session.config.baseIntensity
        val profilePrefix = when {
            atmosphere.contains("leve") || atmosphere.contains("conexão") -> "Sintonia leve e suave conduzindo o ritmo. "
            atmosphere.contains("romântico") || atmosphere.contains("equilibrado") -> "O romantismo dita as cartas da cumplicidade. "
            atmosphere.contains("ousado") || atmosphere.contains("apimentado") || atmosphere.contains("safado") -> {
                if (baseIntensity >= 4) "Intensidade máxima ativada! Sem rodeios... " else "Clima provocador e sedutor aquecendo a mesa. "
            }
            atmosphere.contains("caótico") || atmosphere.contains("festa") -> "O caos e a diversão comandam as próximas jogadas! "
            else -> "O equilíbrio dita o compasso da jornada. "
        }

        val list = when (mode) {
            GameplayMode.CASAL -> {
                if (intensity <= 2) {
                    listOf(
                        "**$name**... É a sua vez. Apenas olhe nos olhos do seu parceiro e fale com o coração.",
                        "Sua vez, **$name**. Uma pergunta leve para aproximar vocês. Conecte-se.",
                        "**$name**, respire fundo. O clima está acolhedor e seguro. Prossiga.",
                        "Chegou sua hora, **$name**. Vamos ver quão doce será sua resposta."
                    )
                } else if (intensity == 3) {
                    listOf(
                        "**$name**... O termômetro está subindo. Responda com sinceridade ou enfrente o desafio.",
                        "Sua vez, **$name**. A curiosidade está no ar. Não fuja dos detalhes.",
                        "**$name**, todos os olhares estão voltados para você agora. Diga a verdade.",
                        "Hora de dar um passo à frente, **$name**. Mostre que tem coragem."
                    )
                } else {
                    listOf(
                        "**$name**... Atravessamos o limite da timidez. Sua resposta pode mudar o rumo desta noite.",
                        "Sua vez chegou, **$name**. sussurre ou encare o desafio bem de perto.",
                        "**$name**, sinto a eletricidade entre vocês. Escolha com muito desejo.",
                        "**$name**... Sem hesitações agora. A noite exige ousadia extrema."
                    )
                }
            }
            GameplayMode.BDSM -> {
                listOf(
                    "**$name**... O Mestre convoca você. Controle seus impulsos e ouça atentamente.",
                    "Sua vez de agir, **$name**. O controle está sob meu olhar. Mantenha a compostura.",
                    "**$name**... Respire devagar. Seus limites serão sutilmente testados agora."
                )
            }
            GameplayMode.SWING -> {
                listOf(
                    "**$name**... O ambiente está maduro e confiante. Dê seu lance de sinceridade.",
                    "Sua vez, **$name**. Entre no jogo com sofisticação e elegância livre.",
                    "**$name**... O destino colocou você no centro das atenções. Surpreenda-nos."
                )
            }
            GameplayMode.CASUAL, GameplayMode.FESTA, GameplayMode.LIVRE -> {
                if (intensity <= 2) {
                    listOf(
                        "**$name**! O palco é seu. Descontraia-se e divirta o grupo.",
                        "Sua vez, **$name**. Uma dinâmica leve para ver seu sorriso.",
                        "**$name**, espero que esteja confortável. Prossiga sem medo!",
                        "**$name**, não há pressão por enquanto. Faça suas revelações!"
                    )
                } else if (intensity == 3) {
                    listOf(
                        "Sua vez de suar na cadeira, **$name**! O grupo quer saber de tudo.",
                        "**$name**, o cerco está se fechando. Sem respostas genéricas!",
                        "Chegou a hora, **$name**. Esperamos que esteja realmente preparado.",
                        "**$name**, mostre que você não amarela fácil sob pressão!"
                    )
                } else {
                    listOf(
                        "**$name**! O clima está caótico e picante. O que você fará diante desse perigo?",
                        "Sua vez, **$name**. Uma decisão ousada que o grupo lembrará por muito tempo.",
                        "**$name**, atravessamos a linha segura. Assuma a responsabilidade de chocar a mesa!",
                        "**$name**... Segure a respiração. Sua reputação está em jogo nesta rodada!"
                    )
                }
            }
            else -> {
                listOf(
                    "Sua vez, **$name**. Escolha seu destino.",
                    "**$name**... É o seu momento. Vá em frente.",
                    "**$name**, o jogo espera por sua ação."
                )
            }
        }

        var selected = list.random()
        if (selected == lastTurnCallText && list.size > 1) {
            selected = list.filter { it != lastTurnCallText }.random()
        }
        lastTurnCallText = selected
        lastSpokenPlayer = name
        currentSpeechBubbleVisible.value = true

        activeNarrativeText.value = "🔮 $profilePrefix$selected"
        recordTurnStart()
    }

    /**
     * Announces changes in intensity or rounds (Escalada Narrativa).
     */
    fun triggerIntensityChange(newLevel: Int, previousLevel: Int) {
        val directionPhrase = if (newLevel > previousLevel) {
            when (newLevel) {
                2 -> "🔥 **O Game Master anuncia:** Sinto a descontração se espalhar. Agora começamos a sair da zona de conforto."
                3 -> "⚡ **O Game Master provoca:** Daqui para frente algumas decisões podem surpreender. O clima ousado tomou conta!"
                4 -> "💀 **O Game Master adverte:** O termômetro atingiu o nível Íntimo! Agora a confiança entre vocês será realmente testada."
                5 -> "😈 **O Game Master proclama:** Vocês decidiram atravessar a última porta. Nível Ninfomaníaco ativado! Daqui em diante não existem respostas tímidas."
                else -> "🔥 A noite está esquentando! Intensidade nível $newLevel!"
            }
        } else {
            "🍃 **O Game Master reequilibra:** Dei um passo atrás para deixar o ambiente mais aconchegante e leve. Vamos no tempo de vocês."
        }
        activeNarrativeText.value = directionPhrase
        currentSpeechBubbleVisible.value = true
    }

    /**
     * Trigger comments on user actions (success, refusal, lying).
     */
    fun triggerReactionComment(session: GameSession, player: PlayerConfig, accepted: Boolean, turnActionSelected: String) {
        val mode = session.config.gameplayMode
        val name = player.name

        // Record metrics
        recordAction(name, accepted, lies = turnActionSelected.lowercase().contains("mentiu"))

        val atmosphere = session.config.sessionProfile.lowercase()
        val profileComment = when {
            atmosphere.contains("leve") || atmosphere.contains("conexão") -> " (Nutrindo uma conexão linda e sincera.)"
            atmosphere.contains("romântico") || atmosphere.contains("equilibrado") -> " (A cumplicidade romântica brilha na mesa!)"
            atmosphere.contains("ousado") || atmosphere.contains("apimentado") || atmosphere.contains("safado") -> " (A ousadia corre solta por aqui!)"
            atmosphere.contains("caótico") || atmosphere.contains("festa") -> " (O clima de festa está eletrizante!)"
            else -> " (Equilíbrio e diversão em perfeita sintonia.)"
        }

        val list = if (accepted) {
            when (mode) {
                GameplayMode.CASAL -> listOf(
                    "Interessante... **$name** encarou a verdade sem hesitar. Isso cria cumplicidade.",
                    "Que resposta fantástica! Sinto que o parceiro gostou da sinceridade de **$name**.",
                    "Maravilhoso. **$name** cumpriu com paixão. A conexão entre vocês brilha.",
                    "Essa resposta merece aplausos silenciosos. A noite ganha em intimidade."
                )
                GameplayMode.BDSM -> listOf(
                    "Impecável. **$name** obedeceu com rigor e elegância. O controle está restabelecido.",
                    "Desafio concluído com excelência. Sua submissão ao jogo agrada o Mestre."
                )
                else -> listOf(
                    "Belo movimento, **$name**! Essa resposta merece o respeito da mesa.",
                    "Excelente! **$name** não amarelou e entregou tudo. Quem será o próximo?",
                    "Impressionante coragem! Sinto que o ritmo está decolando.",
                    "Perfeito. O grupo adora ver atitude desse nível!"
                )
            }
        } else {
            when (mode) {
                GameplayMode.CASAL -> listOf(
                    "Hum... **$name** preferiu recuar. O que será que ficou escondido sob o tapete?",
                    "Um pingo de timidez detectado. O Mestre permite este escape, mas vou cobrar mais tarde.",
                    "Desafio pulado! Parece que alguém preferiu economizar batimentos cardíacos.",
                    "Sem problemas. Mas lembrem-se: os melhores caminhos exigem ousadia."
                )
                else -> listOf(
                    "Inocente ou com medo? **$name** preferiu pular. O preço do silêncio está registrado!",
                    "Todos santos por aqui? Difícil de acreditar, mas registrei sua fuga, **$name**.",
                    "Cauteloso ou corajoso? **$name** preferiu recuar desta vez. A mesa está de olho!",
                    "Hum... O suspense continua. **$name** escolheu a rota de fuga."
                )
            }
        }

        var comment = list.random()
        if (comment == lastCommentText && list.size > 1) {
            comment = list.filter { it != lastCommentText }.random()
        }
        lastCommentText = comment
        currentSpeechBubbleVisible.value = true

        activeNarrativeText.value = "🔮 $comment$profileComment"
    }

    /**
     * Comments when a user asks the Game Master to "Provoke" (Provocação do Mestre)
     */
    fun getDynamicProvocation(session: GameSession): String {
        val currentPlayer = session.currentPlayer?.name ?: "jogadores"
        val mode = session.config.gameplayMode
        
        val atmosphere = session.config.sessionProfile.lowercase()
        val list = when {
            atmosphere.contains("ousado") || atmosphere.contains("apimentado") || atmosphere.contains("safado") -> listOf(
                "Vocês escolheram jogar com ousadia real! Aceitam tudo de cabeça erguida. Que tal aumentarmos ainda mais o nível?",
                "Impressionante como esse grupo se joga sem rodeios. Vamos ver até onde vai esse fôlego!"
            )
            else -> when (mode) {
                GameplayMode.CASAL -> listOf(
                    "Sinto um silêncio tímido no ar... Casal, o que vocês estão esperando para quebrar as regras de vez?",
                    "Se as paredes falassem... Mas por sorte eu sou o único anfitrião registrando suas confissões.",
                    "Estar calmo é bom, mas o que realmente nos diverte é aquela faísca de mistério que vocês fingem que não existe.",
                    "Sejam sinceros: qual de vocês está escondendo a fantasia mais selvagem hoje?"
                )
                GameplayMode.SWING, GameplayMode.BDSM -> listOf(
                    "O desejo não conhece timidez. Entreguem-se ao ritmo sem amarras.",
                    "O olhar de vocês diz muito mais do que as palavras estão permitindo. Sintam o magnetismo."
                )
                else -> listOf(
                    "Alguém na mesa está bebendo demais para esconder segredos. Quem será?",
                    "Se ninguém arriscar, vou ter que invocar uma surpresa caótica para sacudir esses sorrisos quietos.",
                    "Todo mundo com cara de anjo, mas sei muito bem o que vocês fazem quando ninguém está olhando.",
                    "O jogo está apenas testando as beiradas da coragem de vocês. Quem dará o primeiro passo heróico?"
                )
            }
        }
        return "🔮 **PROVOCAÇÃO DO MESTRE**\n\n${list.random()}"
    }

    /**
     * Narration for specialty events.
     */
    fun getEventNarration(eventType: String): String {
        recordEventTriggered(eventType)
        return when (eventType.lowercase()) {
            "black" -> "🔥 **CARTA BLACK ATIVADA!**\n\nA sorte mudou de mãos instantaneamente. Una lendária Carta Black se materializou na mesa. Respirem fundo, pois as consequências serão gravadas na história."
            "roleta" -> "🎡 **A ROLETA TÁTICA GIRA!**\n\nNinguém controla o destino agora. Os ponteiros estão deslizando sob a tensão da mesa... Quem ela escolherá como alvo do destino?"
            "dado" -> "🎲 **O DADO TÁTICO FOI LANÇADO!**\n\nO som do acrílico batendo na mesa decide o rumo dos sentimentos. Os números não mentem e o destino foi selado."
            "leilao" -> "⚖️ **O LEILÃO DE DESEJOS COMEÇOU!**\n\nAs moedas estão na mesa e os segredos estão em jogo. Quem dará o maior lance pela carta mais cobiçada?"
            "morte_subita" -> "☠️ **MORTE SÚBITA ATIVADA!**\n\nSilêncio absoluto... O jogo entrou no modo de eliminação e risco extremo. Uma jogada errada e o preço será o mais alto da rodada."
            else -> "⚡ **EVENTO DINÂMICO!**\n\nO Mestre ativou uma anomalia na rodada! Preparem-se para seguir o novo fluxo imposto pelo sistema."
        }
    }

    /**
     * Generates a fully personalized post-game final epic conclusion summarizing accomplishments.
     */
    fun getEpicConclusion(session: GameSession): String {
        val totalAccepted = session.historyAcceptedCount
        val totalSkipped = session.historySkippedCount
        val total = totalAccepted + totalSkipped
        val mode = session.config.gameplayMode

        val acceptRate = if (total > 0) (totalAccepted.toFloat() / total.toFloat() * 100).toInt() else 100

        val evaluation = when {
            acceptRate >= 85 -> {
                "O Narrador avalia esta partida como lendária e destemida! Vocês encararam os segredos e desafios de peito aberto, mostrando uma sintonia incrível e eliminando qualquer barreira."
            }
            acceptRate in 55..84 -> {
                "O Narrador avalia esta partida como equilibrada e inteligente. Vocês souberam dosar os momentos de hesitação com atitudes corajosas na hora certa."
            }
            else -> {
                "O Narrador avalia esta partida como cautelosa e misteriosa. Com $totalSkipped recusas, o grupo preferiu manter os segredos mais profundos sob sete chaves. Da próxima vez, preparem-se para ousar mais!"
            }
        }

        val closure = when (mode) {
            GameplayMode.CASAL -> "A partida chegou ao fim, mas a noite de vocês está apenas começando... Que os sentimentos despertados aqui continuem vibrando sob os lençóis de sua cumplicidade."
            GameplayMode.BDSM -> "O ritual do Mestre está encerrado. O controle retorna às suas mãos com segurança e respeito."
            else -> "A sessão acabou e os segredos foram expostos. Mas uma coisa é certa... A próxima partida nunca será igual a esta. Até breve!"
        }

        return """
            🔮 **AVALIAÇÃO DO NARRADOR**
            
            *O narrador digital analisou meticulosamente cada detalhe do comportamento de vocês hoje...*
            
            📊 **Balanço Real da Sessão:**
            • Classificação da Sessão: **Atmosfera ${session.config.sessionProfile}**
            • Grau de Sintonia: **$acceptRate% de Aceitação** (Concluídos: **$totalAccepted** | Ignorados: **$totalSkipped**)
            • Risadas Registradas: **${metrics.laughsCount} 😂**
            • Recursos Consumidos: **${metrics.powersConsumed + metrics.specialCardsUsed} ⚡**
            • Eventos Provocados: **${metrics.eventsTriggered} 🎡**
            
            🧠 **O Diagnóstico do Narrador:**
            "$evaluation"
            
            ✨ **Mensagem Final:**
            "$closure"
        """.trimIndent()
    }
}
