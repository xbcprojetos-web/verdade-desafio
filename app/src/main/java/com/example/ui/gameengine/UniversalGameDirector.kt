package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlin.random.Random

// =========================================================================
// 1. GAME DIRECTOR FLOW STATES (ETAPA 5)
// =========================================================================
enum class DirectorFlowStep(val displayName: String, val desc: String, val icon: String) {
    ANALYSIS("Análise da Partida", "O Director analisa o comportamento e engajamento dos jogadores.", "📊"),
    CHOOSE_MOMENT("Escolha do Momento", "O Director decide o rumo emocional da rodada.", "🎯"),
    SPECIAL_EVENT("Evento Especial", "Chance de surpresa! Eventos inesperados surgem na mesa.", "⚡"),
    QUESTION("Desafio ou Pergunta", "Execução da pergunta ou desafio tático adaptativo.", "❓"),
    REACTION("Reação do Jogador", "Jogadores respondem, riem, recusam ou jogam rápido.", "🎭"),
    CONSEQUENCE("Consequência", "Punições sociais ou físicas em caso de desistências.", "💀"),
    REWARD("Recompensa", "Recompensas e poderes concedidos por bravura ou conquistas.", "🎁"),
    AI_UPDATE("Atualização de IA", "O cérebro tático do Director aprende e recalcula a intimidade.", "🧠"),
    NEXT_ROUND("Próxima Rodada", "Avanço para a próxima rodada com novo clima narrativo.", "🔄")
}

// =========================================================================
// 2. OBSERVATION SYSTEMS
// =========================================================================
enum class GamePacing(val displayName: String, val desc: String, val icon: String) {
    RINDOPOR_MAIS("Rindo & Falando Muito", "Clima descontraído, jogadores engajados e conversando.", "😂"),
    PULANDO_PERGUNTAS("Pulando Desafios", "Jogadores intimidados ou tensos demais. Hora de aliviar.", "🙈"),
    JOGANDO_RAPIDO("Jogando Muito Rápido", "Foco mecânico. Hora de introduzir eventos para conversarem.", "⚡"),
    SERIOS_E_INTIMOS("Sérios & Conectados", "Clima romântico profundo e troca de olhares.", "❤️"),
    LENTOS_E_REFLEXIVOS("Pensativos / Hesitantes", "Respostas demoradas e profundas. Conversa sincera.", "🕰️")
}

enum class GameMood(val displayName: String, val desc: String, val icon: String) {
    ROMANTICO("Romântico Conectado", "Foco em amor, elogios profundos e intimidade doce.", "💖"),
    ENGARCADO("Engraçado Caótico", "Foco em risadas, micos, revelações engraçadas.", "😂"),
    COMPETITIVO("Competitivo Tático", "Foco em pontos, cartas especiais, roubo de poderes.", "⚔️"),
    SENSUAL("Sensual & Provocativo", "Clima quente, sussurros e pequenos toques físicos.", "🔥"),
    EXTREMO("Quente Sem Limites", "Desafios intensos, fantasias íntimas e adrenalina pura.", "😈")
}

// =========================================================================
// 3. SYSTEM OF MEMORY
// =========================================================================
data class PlayerMemory(
    val playerId: String,
    val name: String,
    var skipsCount: Int = 0,
    var successCount: Int = 0,
    var roundsInARowCompleted: Int = 0,
    var totalXpEarned: Int = 0,
    var lastActionRound: Int = 1,
    var totalLaughtersMade: Int = 0,
    var totalOusadiaPoints: Int = 0
)

// =========================================================================
// 4. SECRET MISSIONS SYSTEM
// =========================================================================
data class SecretMission(
    val id: String,
    val title: String,
    val description: String,
    val xpReward: Int,
    val coinReward: Int,
    var isCompleted: Boolean = false,
    var assignedPlayerName: String = ""
)

// =========================================================================
// 5. LIVE ACHIEVEMENTS SYSTEM
// =========================================================================
data class LiveAchievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    var isUnlocked: Boolean = false,
    var unlockedRound: Int = 0
)

// =========================================================================
// 6. DETAILED STATS
// =========================================================================
data class PostGameStats(
    var timePlayedSeconds: Long = 0,
    var affinityPercentage: Int = 50,
    var maxIntensityReached: Int = 1,
    var challengesAccepted: Int = 0,
    var challengesSkipped: Int = 0,
    var specialEventsTriggered: Int = 0,
    var specialCardsDrawn: Int = 0,
    var mvpName: String = "Ninguém",
    var whoMadeMostLaughter: String = "Ninguém",
    var whoCompliedMost: String = "Ninguém",
    var mostOusadoPlayer: String = "Ninguém"
)

// =========================================================================
// UNIVERSAL GAME DIRECTOR ENGINE (UGD)
// =========================================================================
object UniversalGameDirector {
    
    // Live UI Observables
    val currentStep = mutableStateOf(DirectorFlowStep.ANALYSIS)
    val pacing = mutableStateOf(GamePacing.RINDOPOR_MAIS)
    val mood = mutableStateOf(GameMood.ROMANTICO)
    val intensityLevel = mutableStateOf(3) // 1 a 5
    val narratorText = mutableStateOf("👑 O Game Director assumiu o comando da partida!")
    
    // Lists and collections
    val playerMemories = mutableMapOf<String, PlayerMemory>()
    val secretMissions = mutableStateListOf<SecretMission>()
    val liveAchievements = mutableStateListOf<LiveAchievement>()
    val activeLogs = mutableStateListOf<String>()
    
    // Game Stats
    val sessionStats = mutableStateOf(PostGameStats())

    init {
        resetDirector()
    }

    fun resetDirector() {
        currentStep.value = DirectorFlowStep.ANALYSIS
        pacing.value = GamePacing.RINDOPOR_MAIS
        mood.value = GameMood.ROMANTICO
        intensityLevel.value = 3
        narratorText.value = "👑 O Game Director assumiu o controle. Preparem-se para as emoções."
        
        playerMemories.clear()
        
        // Populate sample players to keep memory ready
        playerMemories["p1"] = PlayerMemory("p1", "João")
        playerMemories["p2"] = PlayerMemory("p2", "Maria")
        playerMemories["p3"] = PlayerMemory("p3", "Pedro")
        playerMemories["p4"] = PlayerMemory("p4", "Ana")

        // Secret Missions Pool
        secretMissions.clear()
        secretMissions.addAll(
            listOf(
                SecretMission("m1", "Faz de Conta", "Faça alguém rir genuinamente nos próximos 3 minutos.", 150, 20, assignedPlayerName = "João"),
                SecretMission("m2", "Blindado", "Não pule nenhum desafio nas próximas 3 rodadas.", 200, 30, assignedPlayerName = "Maria"),
                SecretMission("m3", "Ladrão de Vez", "Use um poder de roubo ou mude um desafio.", 180, 25, assignedPlayerName = "Pedro"),
                SecretMission("m4", "Toque Carinhoso", "Inicie um contato físico sutil (mão, cafuné) sem que achem forçado.", 250, 40, assignedPlayerName = "Ana"),
                SecretMission("m5", "Coração Aberto", "Revele um segredo sobre você voluntariamente.", 190, 30, assignedPlayerName = "João")
            )
        )

        // Live Achievements
        liveAchievements.clear()
        liveAchievements.addAll(
            listOf(
                LiveAchievement("a1", "Primeiro Beijo", "O primeiro contato físico de romance do casal na partida.", "💋"),
                LiveAchievement("a2", "Sobrevivente do Nível 5", "Concluiu um desafio sem censura com maestria.", "💀"),
                LiveAchievement("a3", "Rei da Coragem", "Aceitou 5 desafios intensos seguidos.", "👑"),
                LiveAchievement("a4", "Casal Sincronizado", "Afinidade atingiu a marca de 90%.", "💖"),
                LiveAchievement("a5", "Grupo Caótico", "Mais de 3 punições foram pagas na mesma rodada.", "☠️"),
                LiveAchievement("a6", "Imunidade Máxima", "Usou duas cartas Ouro seguidas com inteligência.", "🛡️")
            )
        )

        activeLogs.clear()
        activeLogs.add("Director iniciado: Monitorando sentimentos e engajamento.")

        sessionStats.value = PostGameStats()
    }

    // =========================================================================
    // NARRATOR LINE SELECTOR
    // =========================================================================
    fun getNarratorSentence(step: DirectorFlowStep, mood: GameMood, pacing: GamePacing): String {
        return when (step) {
            DirectorFlowStep.ANALYSIS -> {
                when (pacing) {
                    GamePacing.RINDOPOR_MAIS -> "😂 O Director nota gargalhadas e boa energia! O ritmo está incrível."
                    GamePacing.PULANDO_PERGUNTAS -> "🙈 Hum... Alguém está amarelando por aqui. Vou ter que intervir sutilmente."
                    GamePacing.JOGANDO_RAPIDO -> "⚡ Vocês estão jogando em alta velocidade! Vamos desacelerar e focar na conexão."
                    GamePacing.SERIOS_E_INTIMOS -> "❤️ Olha os olhares... O Director percebe que a sintonia está profunda."
                    GamePacing.LENTOS_E_REFLEXIVOS -> "🕰️ Respostas profundas... A honestidade está reinando nesta rodada."
                }
            }
            DirectorFlowStep.CHOOSE_MOMENT -> {
                when (mood) {
                    GameMood.ROMANTICO -> "💖 É hora de dar um toque de carinho e afeto. Vamos unir corações."
                    GameMood.ENGARCADO -> "😂 O Director planeja uma surpresa cômica para descontrair a mesa."
                    GameMood.COMPETITIVO -> "⚔️ Sinto o cheiro de rivalidade no ar! Vamos apimentar com disputas."
                    GameMood.SENSUAL -> "🔥 O termômetro subiu. Preparem-se para sussurros e provocações."
                    GameMood.EXTREMO -> "😈 Cuidado: o Director ativou o modo picante sem limites. Segurem-se!"
                }
            }
            DirectorFlowStep.SPECIAL_EVENT -> "⚡ SURPRESA! O Director interceptou a rodada e lançou um Evento Especial!"
            DirectorFlowStep.QUESTION -> "❓ O desafio ideal foi selecionado sob medida para o momento atual."
            DirectorFlowStep.REACTION -> "🎭 Como a mesa reage a este desafio? O Director está de olho em cada gesto."
            DirectorFlowStep.CONSEQUENCE -> "💀 Desistência detectada! O Director ativou a Consequência Inevitável."
            DirectorFlowStep.REWARD -> "🎁 Rodada de Sucesso! O Director abriu o baú de recompensas e poderes."
            DirectorFlowStep.AI_UPDATE -> "🧠 Inteligência Artificial atualizada com sucesso. Aprendendo seus limites."
            DirectorFlowStep.NEXT_ROUND -> "🔄 Iniciando próxima rodada com nova atmosfera tática."
        }
    }

    // =========================================================================
    // STATE MACHINE TRANSITION ENGINE (UGD GAMEPLAY FLOW)
    // =========================================================================
    fun advanceFlow(players: List<PlayerConfig>) {
        val steps = DirectorFlowStep.values()
        val nextIdx = (currentStep.value.ordinal + 1) % steps.size
        val nextStep = steps[nextIdx]
        
        currentStep.value = nextStep
        
        // Execute UGD intelligence for each step
        when (nextStep) {
            DirectorFlowStep.ANALYSIS -> {
                // Randomly adapt pacing based on current session trends
                val pacings = GamePacing.values()
                if (Random.nextFloat() < 0.4f) {
                    pacing.value = pacings.random()
                    activeLogs.add(0, "Director detectou mudança de ritmo: ${pacing.value.displayName}")
                }
                
                // Track stats time
                val stats = sessionStats.value
                stats.timePlayedSeconds += Random.nextLong(15, 45)
                sessionStats.value = stats
            }
            DirectorFlowStep.CHOOSE_MOMENT -> {
                // Automatically adjust mood according to pacing and intensity
                if (pacing.value == GamePacing.SERIOS_E_INTIMOS) {
                    mood.value = GameMood.ROMANTICO
                } else if (pacing.value == GamePacing.PULANDO_PERGUNTAS) {
                    mood.value = GameMood.ENGARCADO
                } else if (intensityLevel.value >= 4) {
                    mood.value = if (Random.nextBoolean()) GameMood.SENSUAL else GameMood.EXTREMO
                } else {
                    mood.value = listOf(GameMood.ROMANTICO, GameMood.ENGARCADO, GameMood.COMPETITIVO).random()
                }
                activeLogs.add(0, "Director escolheu clima emocional: ${mood.value.displayName}")
            }
            DirectorFlowStep.SPECIAL_EVENT -> {
                // Determine surprise chance
                val stats = sessionStats.value
                if (Random.nextFloat() < 0.5f) {
                    stats.specialEventsTriggered++
                    activeLogs.add(0, "Director ativou surpresa: Evento tático disparado!")
                }
                sessionStats.value = stats
            }
            DirectorFlowStep.QUESTION -> {
                // Game Director selects appropriate question level based on behavior
                activeLogs.add(0, "Desafio gerado com intensidade nível ${intensityLevel.value}")
            }
            DirectorFlowStep.REACTION -> {
                // Prompt user input/reaction
            }
            DirectorFlowStep.CONSEQUENCE -> {
                // Only triggered if skipped, handled in triggerReaction
            }
            DirectorFlowStep.REWARD -> {
                // Distribute reward
            }
            DirectorFlowStep.AI_UPDATE -> {
                // Recalculate parameters
                activeLogs.add(0, "Director recalculou afinidade e engajamento.")
            }
            DirectorFlowStep.NEXT_ROUND -> {
                // Next player turn sequence
            }
        }

        narratorText.value = getNarratorSentence(currentStep.value, mood.value, pacing.value)
    }

    // =========================================================================
    // REACTION TRACKING & BEHAVIORAL LEARNING
    // =========================================================================
    fun triggerPlayerReaction(playerId: String, accepted: Boolean, delaySeconds: Int, madeLaughter: Boolean = false) {
        val memory = playerMemories.getOrPut(playerId) { PlayerMemory(playerId, "Jogador") }
        
        // 1. Analyze and Update Memory
        if (accepted) {
            memory.successCount++
            memory.roundsInARowCompleted++
            memory.totalXpEarned += intensityLevel.value * 50 + 20
            memory.totalOusadiaPoints += intensityLevel.value
            
            // Live Achievement Check (Rei da Coragem)
            if (memory.roundsInARowCompleted >= 5) {
                unlockAchievement("a3", 1)
            }
            
            // Dynamic Intensity Scale Up
            if (memory.roundsInARowCompleted >= 3) {
                intensityLevel.value = (intensityLevel.value + 1).coerceAtMost(5)
                activeLogs.add(0, "Director: Escalando intensidade para Lvl ${intensityLevel.value} devido ao sucesso de ${memory.name}!")
            }
        } else {
            memory.skipsCount++
            memory.roundsInARowCompleted = 0
            
            // Memory Check & Callout Event (João acertando contas)
            if (memory.skipsCount >= 2) {
                activeLogs.add(0, "Director: Memorizado! ${memory.name} pulou várias vezes. Hora de acertar as contas!")
            }

            // Dynamic Intensity Scale Down
            intensityLevel.value = (intensityLevel.value - 1).coerceAtLeast(1)
            activeLogs.add(0, "Director: Diminuindo intensidade para Lvl ${intensityLevel.value} para deixar a mesa confortável.")
        }

        if (madeLaughter) {
            memory.totalLaughtersMade++
        }

        playerMemories[playerId] = memory

        // 2. Secret Mission Checks
        secretMissions.forEach { mission ->
            if (mission.assignedPlayerName == memory.name && !mission.isCompleted) {
                val matches = when (mission.id) {
                    "m1" -> madeLaughter
                    "m2" -> accepted && memory.roundsInARowCompleted >= 3
                    "m3" -> accepted && Random.nextFloat() < 0.5f // Simulates tactical moves
                    "m4" -> accepted && intensityLevel.value >= 3
                    "m5" -> accepted && mood.value == GameMood.ROMANTICO
                    else -> false
                }
                if (matches) {
                    mission.isCompleted = true
                    activeLogs.add(0, "🎯 MISSÃO SECRETA CONCLUÍDA! ${memory.name} completou: ${mission.title} (+${mission.xpReward} XP)")
                }
            }
        }

        // 3. Update Stats
        val stats = sessionStats.value
        if (accepted) stats.challengesAccepted++ else stats.challengesSkipped++
        if (intensityLevel.value > stats.maxIntensityReached) {
            stats.maxIntensityReached = intensityLevel.value
        }
        
        // Recalculate Affinity based on acceptance rate
        val total = stats.challengesAccepted + stats.challengesSkipped
        if (total > 0) {
            stats.affinityPercentage = ((stats.challengesAccepted.toFloat() / total.toFloat()) * 100).toInt()
        }
        
        // Unlocking Casal Sincronizado
        if (stats.affinityPercentage >= 90 && total >= 4) {
            unlockAchievement("a4", 1)
        }

        // Determine MVP and key roles dynamically
        stats.mvpName = playerMemories.values.maxByOrNull { it.successCount }?.name ?: "Ninguém"
        stats.whoMadeMostLaughter = playerMemories.values.maxByOrNull { it.totalLaughtersMade }?.name ?: "Ninguém"
        stats.whoCompliedMost = playerMemories.values.maxByOrNull { it.successCount }?.name ?: "Ninguém"
        stats.mostOusadoPlayer = playerMemories.values.maxByOrNull { it.totalOusadiaPoints }?.name ?: "Ninguém"

        sessionStats.value = stats
    }

    // =========================================================================
    // ACHIEVEMENT UNLOCK ENGINE
    // =========================================================================
    fun unlockAchievement(id: String, round: Int) {
        val ach = liveAchievements.find { it.id == id }
        if (ach != null && !ach.isUnlocked) {
            ach.isUnlocked = true
            ach.unlockedRound = round
            activeLogs.add(0, "🏆 CONQUISTA DESBLOQUEADA: ${ach.icon} ${ach.title}! (${ach.description})")
        }
    }
}
