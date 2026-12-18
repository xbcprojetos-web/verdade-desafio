package com.example.domain

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.gameengine.*
import java.util.UUID

enum class JourneyCompatibility(val displayName: String, val description: String, val icon: String) {
    CASAL_LOCAL("Casal Local", "Ambos jogando juntos presencialmente no mesmo dispositivo.", "📱"),
    CASAL_REMOTO("Casal Remoto", "Conectados à distância por voz ou vídeo.", "🌐"),
    GRUPO_LOCAL("Grupo Local", "Reunião presencial com múltiplos casais ou amigos.", "🥂"),
    GRUPO_REMOTO("Grupo Remoto", "Amigos reunidos de forma remota online.", "🖥️"),
    HIBRIDO("Híbrido", "Alguns participantes presenciais e outros virtuais.", "📡")
}

enum class JourneyPhase {
    PREPARATION,      // Emotional prep and ambientation checklist
    ACTIVE_CHAPTER,   // Displaying the active game/quiz for the current chapter
    TRANSITION,       // Beautiful overlay/screen between chapters with premium prompt
    FINAL_SUMMARY,    // End summary with statistics (time, activities, questions)
    COMPLETED
}

data class JourneyChapter(
    val title: String,
    val description: String,
    val gameId: String,          // The actual game that runs in this chapter
    val durationMinutes: Int,
    val introMessage: String,
    val transitionMessage: String
)

data class JourneyState(
    val id: String = UUID.randomUUID().toString(),
    val experienceId: String,
    val experienceTitle: String,
    val experienceIcon: String,
    val compatibilityMode: JourneyCompatibility,
    val timeAvailableMinutes: Int,
    val chapters: List<JourneyChapter>,
    var currentChapterIndex: Int = 0,
    var currentPhase: JourneyPhase = JourneyPhase.PREPARATION,
    val startTime: Long = System.currentTimeMillis(),
    var totalQuestionsAnswered: Int = 0,
    var totalChallengesCompleted: Int = 0,
    var xpEarned: Int = 0
)

object ExperienceJourneyEngine {

    var activeJourneyState by mutableStateOf<JourneyState?>(null)
        private set

    var activeBlueprint by mutableStateOf<ExperienceBlueprint?>(null)

    /**
     * SPRINT 73 — Start journey directly from an ExperienceBlueprint
     */
    fun startJourneyFromBlueprint(blueprint: ExperienceBlueprint) {
        activeBlueprint = blueprint
        val compatibility = when (blueprint.sessionContext.sessionMode) {
            SessionMode.LOCAL -> JourneyCompatibility.CASAL_LOCAL
            SessionMode.REMOTE -> JourneyCompatibility.CASAL_REMOTO
            SessionMode.GROUP -> JourneyCompatibility.GRUPO_LOCAL
            SessionMode.HYBRID -> JourneyCompatibility.HIBRIDO
        }

        activeJourneyState = JourneyState(
            id = blueprint.sessionId,
            experienceId = blueprint.sessionId,
            experienceTitle = blueprint.atmosphereName.ifBlank { "Experiência Sintonizada" },
            experienceIcon = if (blueprint.mood == MoodType.Sensual || blueprint.mood == MoodType.BDSM) "🔥" else "✨",
            compatibilityMode = compatibility,
            timeAvailableMinutes = blueprint.estimatedDuration,
            chapters = blueprint.journeyChapters,
            currentChapterIndex = 0,
            currentPhase = JourneyPhase.PREPARATION,
            xpEarned = 150
        )
        configureSessionForActiveChapter()
    }

    /**
     * Build and start a journey based on selection, available time, compatibility, and fatigue indicators.
     */
    fun startJourney(
        experienceId: String,
        compatibility: JourneyCompatibility,
        timeAvailableMinutes: Int,
        userSelectedMood: MoodType = MoodType.Connect
    ) {
        val catalogItem = LivingCatalog.items.find { it.id == experienceId }
        val title = catalogItem?.title ?: "Jornada Personalizada"
        val icon = catalogItem?.icon ?: "❤️"

        // 1. Core integration: Fatigue and Overload checks
        val mockHistory = emptyList<ExperienceHistory>() // In memory or from VM
        val fatigueAnalysis = FatigueEngine.analyze(mockHistory)

        // Adjust mood and duration intelligently based on fatigue
        val finalMood = fatigueAnalysis.suggestedMoodModifier(userSelectedMood)
        val finalDuration = fatigueAnalysis.suggestedDurationModifier(timeAvailableMinutes)

        // 2. Compose chapters dynamically (Tempo Inteligente & Compatibilidade)
        val chapters = generateSmartChapters(experienceId, compatibility, finalDuration, finalMood)

        // 3. Initialize state
        activeJourneyState = JourneyState(
            experienceId = experienceId,
            experienceTitle = title,
            experienceIcon = icon,
            compatibilityMode = compatibility,
            timeAvailableMinutes = finalDuration,
            chapters = chapters,
            currentChapterIndex = 0,
            currentPhase = JourneyPhase.PREPARATION,
            xpEarned = 100 // Starting bonus XP
        )
        configureSessionForActiveChapter()
    }

    /**
     * Transitions from emotional preparation into Chapter 1.
     */
    fun startFirstChapter() {
        val state = activeJourneyState ?: return
        state.currentPhase = JourneyPhase.ACTIVE_CHAPTER
        state.currentChapterIndex = 0
        configureSessionForActiveChapter()
    }

    /**
     * Registers questions/challenges dynamically in session
     */
    fun recordActivityProgress(questions: Int, challenges: Int, xp: Int) {
        val state = activeJourneyState ?: return
        state.totalQuestionsAnswered += questions
        state.totalChallengesCompleted += challenges
        state.xpEarned += xp
    }

    /**
     * Proceeds from current active chapter game.
     * Transitions to either TRANSITION screen or FINAL_SUMMARY.
     */
    fun advanceChapter() {
        val state = activeJourneyState ?: return
        if (state.currentChapterIndex < state.chapters.size - 1) {
            state.currentPhase = JourneyPhase.TRANSITION
        } else {
            state.currentPhase = JourneyPhase.FINAL_SUMMARY
        }
    }

    /**
     * Proceeds past transition screen to the next active chapter.
     */
    fun proceedToNextChapter() {
        val state = activeJourneyState ?: return
        if (state.currentChapterIndex < state.chapters.size - 1) {
            state.currentChapterIndex++
            state.currentPhase = JourneyPhase.ACTIVE_CHAPTER
            configureSessionForActiveChapter()
        } else {
            state.currentPhase = JourneyPhase.FINAL_SUMMARY
        }
    }

    /**
     * Finishes and clears active journey state.
     */
    fun finishJourney() {
        activeJourneyState = null
        activeBlueprint = null
        SessionConstitution.activeSession = null
    }

    /**
     * Internal method to synchronize the existing standard game states with the active Journey Chapter.
     * This keeps the standard game system working flawlessly and natively without modifying code.
     */
    private fun configureSessionForActiveChapter() {
        val state = activeJourneyState ?: return
        val currentChapter = state.chapters.getOrNull(state.currentChapterIndex) ?: return

        val sessionConfig = if (activeBlueprint != null) {
            GameConfigAdapter.translate(activeBlueprint!!)
        } else {
            val defaultPlayers = when (state.compatibilityMode) {
                JourneyCompatibility.CASAL_LOCAL, JourneyCompatibility.CASAL_REMOTO -> listOf(
                    PlayerConfig("thiago", "Thiago", "Thiago", "Masculino", avatarColor = "#EC4899"),
                    PlayerConfig("larissa", "Larissa", "Larissa", "Feminino", avatarColor = "#FBBF24")
                )
                else -> listOf(
                    PlayerConfig("thiago", "Thiago", "Thiago", "Masculino", avatarColor = "#EC4899"),
                    PlayerConfig("larissa", "Larissa", "Larissa", "Feminino", avatarColor = "#FBBF24"),
                    PlayerConfig("felipe", "Felipe", "Felipe", "Masculino", avatarColor = "#3B82F6"),
                    PlayerConfig("amanda", "Amanda", "Amanda", "Feminino", avatarColor = "#10B981")
                )
            }
            GameSessionConfig(
                players = defaultPlayers,
                playerOrder = defaultPlayers.map { it.id },
                whoStarts = "thiago",
                rounds = 0,
                timeLimitSeconds = 30,
                penaltiesEnabled = true,
                rewardsEnabled = true,
                gameplayMode = if (defaultPlayers.size > 2) GameplayMode.FESTA else GameplayMode.CASAL,
                sessionProfile = "Jornada " + state.experienceTitle,
                baseIntensity = 3,
                activePackIds = listOf("pack_romantic", "pack_sensorial")
            )
        }

        val gameSession = GameSession(
            gameId = currentChapter.gameId,
            config = sessionConfig,
            currentRound = 1,
            activeTurnIndex = 0
        )

        // Establish active session so the UI displays it
        SessionConstitution.activeSession = gameSession
        ExperiencePackManager.syncActivePacks(sessionConfig.activePackIds)
        ExperienceDirectorAI.resetDirector(sessionConfig.baseIntensity.toFloat())
        ContentDirectorAI.resetDirector()
    }

    /**
     * Generates a smart sequence of chapters matching available time and compatibility mode.
     */
    private fun generateSmartChapters(
        experienceId: String,
        compatibility: JourneyCompatibility,
        durationMinutes: Int,
        mood: MoodType
    ): List<JourneyChapter> {
        val chapterCount = when {
            durationMinutes <= 15 -> 2
            durationMinutes <= 30 -> 3
            else -> 4
        }

        return when (compatibility) {
            JourneyCompatibility.CASAL_LOCAL -> generateCasalLocalChapters(experienceId, chapterCount)
            JourneyCompatibility.CASAL_REMOTO -> generateCasalRemotoChapters(experienceId, chapterCount)
            JourneyCompatibility.GRUPO_LOCAL -> generateGrupoLocalChapters(experienceId, chapterCount)
            JourneyCompatibility.GRUPO_REMOTO -> generateGrupoRemotoChapters(experienceId, chapterCount)
            JourneyCompatibility.HIBRIDO -> generateHibridoChapters(experienceId, chapterCount)
        }
    }

    // --- CHAPTER GENERATION PER COMPATIBILITY ---

    private fun generateCasalLocalChapters(expId: String, count: Int): List<JourneyChapter> {
        val pool = listOf(
            JourneyChapter(
                "Capítulo 1: Recepção",
                "Acolhimento suave para conectar os olhares.",
                "roda_sintonia",
                5,
                "Sejam bem-vindos à jornada da noite. Desliguem as distrações e foquem apenas em vocês.",
                "Sintonia inicial concluída. Agora vamos começar um diálogo mais próximo."
            ),
            JourneyChapter(
                "Capítulo 2: Conversa",
                "Perguntas de intimidade profunda para sintonizar a mente.",
                "quem_conhece_melhor",
                10,
                "Explore pensamentos e confidências. É hora de abrir os corações com total sinceridade.",
                "Que conexão linda! Vocês estão em total sintonia mental. Vamos esquentar o clima?"
            ),
            JourneyChapter(
                "Capítulo 3: Desafio",
                "Evolução tática corporal e carinho.",
                "truth_or_dare_extreme",
                12,
                "Aceitem pequenos desafios e toques lúdicos. Deixem a diversão fluir.",
                "Maravilhoso. Conexão física ativada. Vamos celebrar este momento especial."
            ),
            JourneyChapter(
                "Capítulo 4: Reflexão",
                "Fixar sentimentos e gratidão profunda.",
                "capsula_tempo",
                8,
                "Para fechar, escrevam um bilhete especial. O amor é construído de pequenos detalhes.",
                "Jornada finalizada! Parabéns pelo tempo dedicado à relação."
            )
        )
        return pool.take(count)
    }

    private fun generateCasalRemotoChapters(expId: String, count: Int): List<JourneyChapter> {
        val pool = listOf(
            JourneyChapter(
                "Capítulo 1: Conexão Virtual",
                "Sincronização de telas e energia.",
                "roda_sintonia",
                5,
                "Mesmo à distância, seus corações estão sintonizados. Olhem fixamente para a câmera.",
                "Distância encurtada. Vamos revelar alguns segredos e quebrar barreiras."
            ),
            JourneyChapter(
                "Capítulo 2: Confissões na Tela",
                "Revelações íntimas e brincadeiras sinceras.",
                "never_have_i_ever",
                10,
                "Sinceridade virtual sem julgamentos. Use este espaço seguro para revelar seus lados engraçados.",
                "Belo compartilhamento! Hora de testar se a distância prejudica o conhecimento mútuo."
            ),
            JourneyChapter(
                "Capítulo 3: Quiz de Afinidade",
                "Descobrindo o quanto sabem um sobre o outro.",
                "quem_conhece_melhor",
                12,
                "Quem sabe mais sobre os planos do parceiro? Vamos descobrir nas perguntas do aplicativo.",
                "Vocês se conhecem muito bem! Vamos escrever uma promessa especial de encontro físico."
            ),
            JourneyChapter(
                "Capítulo 4: Promessas Virtuais",
                "Previsões e desejos para o reencontro físico.",
                "capsula_tempo",
                8,
                "Deixem uma mensagem que será aberta somente no próximo encontro presencial de vocês.",
                "Tudo pronto. O reencontro de vocês será mágico!"
            )
        )
        return pool.take(count)
    }

    private fun generateGrupoLocalChapters(expId: String, count: Int): List<JourneyChapter> {
        val pool = listOf(
            JourneyChapter(
                "Capítulo 1: Quebra-Gelo",
                "Descontração rápida para soltar o riso.",
                "never_have_i_ever",
                8,
                "Bem-vindos ao encontro do grupo! Vamos tirar o peso da rotina e rir juntos.",
                "O clima está super alegre. Hora da competição amigável de casais!"
            ),
            JourneyChapter(
                "Capítulo 2: Batalha de Casais",
                "Quem conhece melhor o seu par perante o grupo?",
                "quem_conhece_melhor",
                12,
                "Casais competem de forma leve! Quem errar paga uma prenda divertida.",
                "Incrível competição! Para descontrair ainda mais, vamos encarar desafios caóticos."
            ),
            JourneyChapter(
                "Capítulo 3: Desafios Coletivos",
                "Prendas de mímica, riso e diversão ativa na sala.",
                "truth_or_dare_extreme",
                15,
                "Eis a hora de testar os limites do riso e cumprir desafios engraçados propostos.",
                "Que noite inesquecível! Vamos fechar com um brinde e comemoração de grupo."
            ),
            JourneyChapter(
                "Capítulo 4: Brinde da Amizade",
                "Compartilhar sorrisos e agradecimento.",
                "roda_sintonia",
                5,
                "Um brinde à união de todos! Celebrem as grandes conexões e o riso solto.",
                "Festa de grupo concluída! Obrigado por jogarem juntos."
            )
        )
        return pool.take(count)
    }

    private fun generateGrupoRemotoChapters(expId: String, count: Int): List<JourneyChapter> {
        val pool = listOf(
            JourneyChapter(
                "Capítulo 1: Conexão Coletiva",
                "Sintonizar os amigos de vários locais.",
                "roda_sintonia",
                8,
                "Amigos distantes reunidos na mesma sala digital. Sejam todos bem-vindos!",
                "Sintonia estabelecida. Vamos abrir segredos coletivos de forma divertida!"
            ),
            JourneyChapter(
                "Capítulo 2: Verdades Virtuais",
                "Perguntas cômicas de revelação.",
                "never_have_i_ever",
                12,
                "Quem na chamada seria mais provável de... Respondam com toda a honestidade!",
                "Risadas garantidas. Vamos fazer alguns desafios em vídeo."
            ),
            JourneyChapter(
                "Capítulo 3: Desafios de Vídeo",
                "Mímicas ou brincadeiras dinâmicas na câmera.",
                "truth_or_dare_extreme",
                15,
                "Cumpram os desafios perante as câmeras dos amigos! Diversão virtual extrema.",
                "Divertido demais! Fechando nossa noite conectada."
            ),
            JourneyChapter(
                "Capítulo 4: Encerramento do Grupo",
                "Comentários e registro de grupo.",
                "capsula_tempo",
                5,
                "Compartilhem a melhor piada ou momento da chamada de hoje.",
                "Conexão remota de amigos concluída!"
            )
        )
        return pool.take(count)
    }

    private fun generateHibridoChapters(expId: String, count: Int): List<JourneyChapter> {
        val pool = listOf(
            JourneyChapter(
                "Capítulo 1: Integração Híbrida",
                "Sincronização entre presencial e online.",
                "roda_sintonia",
                8,
                "Integração perfeita! Vamos garantir que os amigos na sala e na tela se sintam juntos.",
                "União física e digital consolidada. Vamos a um divertido quiz interativo."
            ),
            JourneyChapter(
                "Capítulo 2: Batalha de Afinidades",
                "Desafios rápidos de adivinhação mútua.",
                "quem_conhece_melhor",
                12,
                "Perguntas rápidas alternando entre participantes locais e remotos.",
                "Excelente conexão. Que tal aumentarmos a temperatura e a ousadia?"
            ),
            JourneyChapter(
                "Capítulo 3: Desafios Cruzados",
                "Ações propostas conectando pessoas na sala aos amigos na chamada.",
                "truth_or_dare_extreme",
                15,
                "Desafie um amigo remoto ou presencial para provar que a amizade ultrapassa limites.",
                "Incrível dinamismo! Vamos fechar nossa experiência integrada."
            ),
            JourneyChapter(
                "Capítulo 4: Conclusão Unificada",
                "Memórias híbridas unidas.",
                "capsula_tempo",
                5,
                "Para fechar, compartilhem uma mensagem no aplicativo que une todos os presentes.",
                "Experiência híbrida concluída com total sucesso!"
            )
        )
        return pool.take(count)
    }
}
