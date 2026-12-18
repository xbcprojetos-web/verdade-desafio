package com.example.ui.gameengine

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

// =========================================================================
// 1. DATA MODELS FOR PROGRESSION ENGINE (PEG) & PIP FRAMEWORK
// =========================================================================

data class AttributeProgression(
    val xp: Int = 0,
    val level: Int = 1
)

enum class AttributeType(val displayName: String, val icon: String, val description: String) {
    CONEXAO("Conexão", "💖", "Fortalece os laços afetivos e entendimento mútuo."),
    CORAGEM("Coragem", "⚔️", "Superação de medos e aceitação de desafios extremos."),
    SEDUCAO("Sedução", "🔥", "Aumenta o romance, atração e intimidade física."),
    SOCIAL("Social", "🗣️", "Facilidade de conversa, carisma e quebra-gelo."),
    AVENTURAS("Aventuras", "🗺️", "Participação em eventos, mecânicas táticas e novos modos.")
}

data class AchievementItem(
    val id: String,
    val name: String,
    val description: String,
    val rarity: String, // "Comum", "Rara", "Épica", "Lendária"
    val icon: String,
    val rewardXp: Int,
    val rewardCoins: Int,
    val isUnlocked: Boolean = false,
    val unlockDate: String? = null
)

data class TitleItem(
    val id: String,
    val name: String,
    val requirement: String,
    val isUnlocked: Boolean = false
)

data class CollectionItem(
    val id: String,
    val type: String, // "CARTA", "EVENTO", "PODER", "TROFEU"
    val name: String,
    val icon: String,
    val rarity: String, // "Bronze", "Prata", "Ouro", "Black"
    val description: String,
    val isUnlocked: Boolean = false
)

data class MissionItem(
    val id: String,
    val type: String, // "DIARIA", "SEMANAL", "MENSAL", "ESPECIAL", "PREMIUM"
    val title: String,
    val description: String,
    val progress: Int,
    val required: Int,
    val xpReward: Int,
    val coinReward: Int,
    val isCompleted: Boolean = false
)

data class ProgressionResult(
    val leveledUp: Boolean,
    val attributeType: AttributeType?,
    val activeLevel: Int,
    val xpGained: Int
)

// PIP Framework game-specific progression data (Requirement 3)
data class GameProgressionData(
    val gameId: String,
    val gameName: String,
    val xp: Int = 0,
    val level: Int = 1,
    val matchesPlayed: Int = 0,
    val completionRate: Float = 0f,
    val bestPerformance: Int = 0
)

// PIP Framework timeline event data (Requirement 10)
data class TimelineEvent(
    val id: String,
    val timestamp: String,
    val icon: String,
    val title: String,
    val description: String
)

data class ProgressionState(
    // 2. PROGRESSÃO GLOBAL
    val generalLevel: Int = 1,
    val generalXp: Int = 0,
    val coins: Int = 0,
    
    // Streaks
    val dailyStreak: Int = 0,
    val maxStreak: Int = 0,
    val lastPlayedDate: String = "",

    // Atributos individuais
    val conexao: AttributeProgression = AttributeProgression(xp = 0, level = 1),
    val coragem: AttributeProgression = AttributeProgression(xp = 0, level = 1),
    val seducao: AttributeProgression = AttributeProgression(xp = 0, level = 1),
    val social: AttributeProgression = AttributeProgression(xp = 0, level = 1),
    val aventuras: AttributeProgression = AttributeProgression(xp = 0, level = 1),

    // Stats
    val totalMatchesPlayed: Int = 0,
    val totalTimePlayedSeconds: Long = 0L,

    // Lists
    val achievements: List<AchievementItem> = emptyList(),
    val titles: List<TitleItem> = emptyList(),
    val collections: List<CollectionItem> = emptyList(),
    val missions: List<MissionItem> = emptyList(),

    // =========================================================================
    // PIP FRAMEWORK SPECIFIC INTEGRATED PROPERTIES
    // =========================================================================
    
    // 1. PERFIL GLOBAL DO JOGADOR (Persistent, independent of game)
    val playerName: String = "Jogador",
    val playerAvatar: String = "🔥",
    val playerPhotoUrl: String = "",
    val accountCreationDate: String = "",
    val totalSessions: Int = 0,
    val favoriteGames: List<String> = emptyList(),
    val completedGames: List<String> = emptyList(),
    val lastAccess: String = "",

    // 3. PROGRESSÃO POR JOGO
    val perGameProgression: Map<String, GameProgressionData> = emptyMap(),

    // 4. PERFIL DO CASAL (Independent of individual profile)
    val coupleName: String = "Nosso Amor",
    val coupleCreationDate: String = "",
    val coupleXp: Int = 0,
    val coupleLevel: Int = 1,
    val compatibilityIndex: Int = 0,
    val coupleSessionsCount: Int = 0,

    // 5. DNA COMPORTAMENTAL (Vetor de características)
    val dnaRomantico: Int = 50,
    val dnaSensual: Int = 50,
    val dnaCompetitivo: Int = 50,
    val dnaEstrategico: Int = 50,
    val dnaDivertido: Int = 50,
    val dnaCooperativo: Int = 50,
    val dnaCorajoso: Int = 50,
    val dnaCriativo: Int = 50,
    val dnaCurioso: Int = 50,
    val dnaOusado: Int = 50,

    // 6. ESTATÍSTICAS GLOBAIS AVANÇADAS
    val questionsAnswered: Int = 0,
    val challengesAccepted: Int = 0,
    val challengesRejected: Int = 0,
    val specialEventsCompleted: Int = 0,
    val cardsUsed: Int = 0,
    val powersActivated: Int = 0,
    val maxSessionMinutes: Int = 0,
    val totalWins: Int = 0,
    val totalLosses: Int = 0,

    // 10. LINHA DO TEMPO (Histórico Cronológico)
    val timeline: List<TimelineEvent> = emptyList(),

    // 12. PREPARAÇÃO FASE 19 (Economia, cosméticos, eventos sazonais)
    val cosmeticUnlocks: List<String> = emptyList(),
    val premiumPacksUnlocked: List<String> = emptyList(),
    val rankPoints: Int = 0,
    val currentSeason: String = "Temporada 1"
)

// =========================================================================
// 2. MAIN MODULAR COUPLING-FREE ENGINE (PEG) WITH OFFLINE PIP PERSISTENCE
// =========================================================================
object ProgressionEngine {

    // Main Reactive State
    val state = mutableStateOf(ProgressionState())
    val activeLogs = mutableStateListOf<String>()
    
    // Backwards compatibility bridge state
    val globalState = mutableStateOf(GlobalProgressionState())

    // Application context reference for SharedPreferences offline storage
    private var appContext: android.content.Context? = null

    init {
        resetProgression()
    }

    /**
     * Initializes the ProgressionEngine with the App Context and restores saved offline-first state.
     */
    fun init(context: android.content.Context) {
        appContext = context.applicationContext
        loadState()
    }

    /**
     * Resets/Initializes the PEG State with premium-looking default data
     */
    fun resetProgression() {
        activeLogs.clear()
        activeLogs.add("Progression Engine (PEG) inicializada com sucesso.")

        val defaultAchievements = listOf(
            AchievementItem("ac1", "Primeira Partida", "Complete seu primeiro jogo na plataforma Verdade ou Desafio.", "Comum", "🎮", 100, 15),
            AchievementItem("ac2", "Alquimista do Amor", "Complete 5 desafios com afinidade acima de 80%.", "Rara", "💖", 250, 40),
            AchievementItem("ac3", "Muralha de Coragem", "Aceite um desafio nível 5 sem hesitar.", "Rara", "🛡️", 250, 40),
            AchievementItem("ac4", "Sedução Suprema", "Atinja o nível de intimidade máximo em uma partida.", "Épica", "🔥", 500, 80),
            AchievementItem("ac5", "Rei do Carisma", "Realize 3 missões de quebra-gelo na mesma sessão.", "Comum", "🗣️", 120, 20),
            AchievementItem("ac6", "Primeiro Beijo de Ouro", "Ative uma carta Black de romance em público.", "Épica", "💋", 400, 60),
            AchievementItem("ac7", "Lenda Verdade ou Desafio", "Atinja o Nível Geral 10 e complete todas as coleções.", "Lendária", "👑", 1000, 200)
        )

        val defaultTitles = listOf(
            TitleItem("t1", "Explorador Iniciante", "Primeira partida finalizada na plataforma.", false),
            TitleItem("t2", "Cupido Tático", "Atinja nível 3 em Conexão.", false),
            TitleItem("t3", "Sedutor Supremo", "Atinja nível 3 em Sedução.", false),
            TitleItem("t4", "Mestre da Conexão", "Atinja nível 5 em Conexão.", false),
            TitleItem("t5", "Desafiador Audaz", "Ganhe 5 rodadas seguidas de Ousadia.", false),
            TitleItem("t6", "Casal Lendário", "Atinja Nível Geral 10 juntos.", false)
        )

        // 9. COLEÇÕES (6 official thematic collections structured)
        val defaultCollections = listOf(
            // Coleção Romance
            CollectionItem("c1", "ROMANCE", "Sussurro do Crepúsculo", "🃏", "Prata", "Carta de sussurros íntimos para criar clima."),
            CollectionItem("c2", "ROMANCE", "Toque de Ouro", "🃏", "Ouro", "Desafio de contato físico tático com bônus de XP."),
            CollectionItem("c3", "ROMANCE", "Segredo Black", "🃏", "Black", "Confissão profunda e ousada sem limites."),
            // Coleção Festa
            CollectionItem("c4", "FESTA", "Hora da Verdade", "⚡", "Bronze", "A mesa inteira deve responder honestamente."),
            CollectionItem("c5", "FESTA", "Bebida do Desejo", "🍹", "Prata", "Desafio divertido de copo cruzado."),
            // Coleção Halloween
            CollectionItem("c6", "HALLOWEEN", "Eclipse Sensual", "😈", "Ouro", "Luzes apagadas por 1 rodada inteira."),
            // Coleção Carnaval
            CollectionItem("c7", "CARNAVAL", "Confete e Sedução", "🎭", "Prata", "Desafio de fantasia ou máscara improvisada."),
            // Coleção Premium
            CollectionItem("c8", "PREMIUM", "Escudo de Cupido", "🛡️", "Prata", "Evita uma consequência ou punição na rodada."),
            CollectionItem("c9", "PREMIUM", "Espelho do Desejo", "🔄", "Ouro", "Reflete o desafio de volta para quem mandou."),
            // Coleção Verão
            CollectionItem("c10", "VERAO", "Taça da Afinidade", "🏆", "Black", "Troféu obtido por sintonia em dias quentes.")
        )

        val defaultMissions = listOf(
            MissionItem("m1", "DIARIA", "Beijo de Bom Dia", "Complete 1 desafio de Sedução hoje.", 0, 1, 80, 10),
            MissionItem("m2", "SEMANAL", "Laço Inquebrável", "Atinja 90% de afinidade em 3 partidas.", 0, 3, 350, 50),
            MissionItem("m3", "MENSAL", "Maratona do Prazer", "Jogue a plataforma por 5 dias diferentes.", 0, 5, 800, 120),
            MissionItem("m4", "ESPECIAL", "Desafio do Mestre", "Sobreviva a um evento surpresa do Game Director.", 0, 1, 400, 60),
            MissionItem("m5", "PREMIUM", "VIP Ousadia", "Compre ou ganhe 3 cartas de raridade Black.", 0, 3, 1200, 250)
        )

        // Pre-populate per-game progression data (Requirement 3)
        val defaultPerGame = mapOf(
            "verdadou_desafio" to GameProgressionData("verdadou_desafio", "Verdade ou Desafio", xp = 0, level = 1, matchesPlayed = 0, completionRate = 0f, bestPerformance = 0),
            "eu_nunca" to GameProgressionData("eu_nunca", "Eu Nunca", xp = 0, level = 1, matchesPlayed = 0, completionRate = 0f, bestPerformance = 0),
            "leilao_desejo" to GameProgressionData("leilao_desejo", "Leilão do Desejo", xp = 0, level = 1, matchesPlayed = 0, completionRate = 0f, bestPerformance = 0),
            "roleta_seducao" to GameProgressionData("roleta_seducao", "Roleta da Sedução", xp = 0, level = 1, matchesPlayed = 0, completionRate = 0f, bestPerformance = 0)
        )

        // Default Timeline events (Requirement 10)
        val defaultTimeline = emptyList<TimelineEvent>()

        state.value = ProgressionState(
            achievements = defaultAchievements,
            titles = defaultTitles,
            collections = defaultCollections,
            missions = defaultMissions,
            perGameProgression = defaultPerGame,
            timeline = defaultTimeline,
            playerName = "Jogador",
            playerAvatar = "🔥",
            accountCreationDate = "",
            coupleName = "Nosso Amor",
            coupleLevel = 1,
            coupleXp = 0,
            compatibilityIndex = 0
        )

        recalculateGeneralLevel()
        
        globalState.value = GlobalProgressionState(
            coupleXp = state.value.generalXp,
            coupleLevel = state.value.generalLevel,
            totalTimePlayedSeconds = state.value.totalTimePlayedSeconds,
            matchesFinishedCount = state.value.totalMatchesPlayed,
            dailyStreak = state.value.dailyStreak,
            unlockedBadgeIds = emptyList()
        )
        
        saveState()
    }

    /**
     * Calculates required XP for a given level
     * Evolutionary curve escalável para centenas de níveis (Requirement 2)
     */
    fun xpNeededForLevel(level: Int): Int {
        return level * 1000 + 500
    }

    // =========================================================================
    // 3. XP ADDITION & AUTOMATIC LEVEL UPDATING
    // =========================================================================

    /**
     * Adds XP to a specific attribute, triggering level ups and recalculating General Level
     */
    fun addAttributeXp(type: AttributeType, amount: Int): ProgressionResult {
        val s = state.value
        var leveledUp = false

        val currentAttr = when (type) {
            AttributeType.CONEXAO -> s.conexao
            AttributeType.CORAGEM -> s.coragem
            AttributeType.SEDUCAO -> s.seducao
            AttributeType.SOCIAL -> s.social
            AttributeType.AVENTURAS -> s.aventuras
        }

        var newXp = currentAttr.xp + amount
        var newLevel = currentAttr.level

        while (newXp >= xpNeededForLevel(newLevel)) {
            newXp -= xpNeededForLevel(newLevel)
            newLevel++
            leveledUp = true
        }

        val updatedAttr = AttributeProgression(xp = newXp, level = newLevel)

        // Dynamically feed/recalculate Behavioral DNA based on the XP earned! (Requirement 5)
        var newDnaRomantico = s.dnaRomantico
        var newDnaSensual = s.dnaSensual
        var newDnaCorajoso = s.dnaCorajoso
        var newDnaDivertido = s.dnaDivertido
        var newDnaCooperativo = s.dnaCooperativo
        var newDnaOusado = s.dnaOusado

        when (type) {
            AttributeType.CONEXAO -> {
                newDnaRomantico = (newDnaRomantico + (amount / 20)).coerceIn(0, 100)
                newDnaCooperativo = (newDnaCooperativo + (amount / 20)).coerceIn(0, 100)
            }
            AttributeType.SEDUCAO -> {
                newDnaSensual = (newDnaSensual + (amount / 15)).coerceIn(0, 100)
                newDnaOusado = (newDnaOusado + (amount / 20)).coerceIn(0, 100)
            }
            AttributeType.CORAGEM -> {
                newDnaCorajoso = (newDnaCorajoso + (amount / 15)).coerceIn(0, 100)
                newDnaOusado = (newDnaOusado + (amount / 25)).coerceIn(0, 100)
            }
            AttributeType.SOCIAL -> {
                newDnaDivertido = (newDnaDivertido + (amount / 20)).coerceIn(0, 100)
            }
            AttributeType.AVENTURAS -> {
                newDnaDivertido = (newDnaDivertido + (amount / 25)).coerceIn(0, 100)
                newDnaRomantico = (newDnaRomantico + (amount / 30)).coerceIn(0, 100)
            }
        }

        val tempState = when (type) {
            AttributeType.CONEXAO -> s.copy(conexao = updatedAttr, dnaRomantico = newDnaRomantico, dnaCooperativo = newDnaCooperativo)
            AttributeType.CORAGEM -> s.copy(coragem = updatedAttr, dnaCorajoso = newDnaCorajoso, dnaOusado = newDnaOusado)
            AttributeType.SEDUCAO -> s.copy(seducao = updatedAttr, dnaSensual = newDnaSensual, dnaOusado = newDnaOusado)
            AttributeType.SOCIAL -> s.copy(social = updatedAttr, dnaDivertido = newDnaDivertido)
            AttributeType.AVENTURAS -> s.copy(aventuras = updatedAttr, dnaDivertido = newDnaDivertido, dnaRomantico = newDnaRomantico)
        }

        state.value = tempState
        
        activeLogs.add(0, "Ganhos: +$amount XP em ${type.displayName}. (Lvl $newLevel)")
        
        if (leveledUp) {
            activeLogs.add(0, "🎉 EVOLUÇÃO! Atributo ${type.displayName} atingiu o Nível $newLevel!")
            addTimelineEvent("📈", "Evolução do Atributo ${type.displayName}", "Seu desenvolvimento em ${type.displayName} subiu para o nível $newLevel!")
            checkTitleUnlocks()
        }

        recalculateGeneralLevel()
        return ProgressionResult(
            leveledUp = leveledUp,
            attributeType = type,
            activeLevel = newLevel,
            xpGained = amount
        )
    }

    /**
     * Calculates the overall General Level based on the sum of all attribute levels
     */
    private fun recalculateGeneralLevel() {
        val s = state.value
        val sumLevels = s.conexao.level + s.coragem.level + s.seducao.level + s.social.level + s.aventuras.level
        val newGeneralLevel = (sumLevels / 5).coerceAtLeast(1)
        val sumXp = s.conexao.xp + s.coragem.xp + s.seducao.xp + s.social.xp + s.aventuras.xp
        
        val oldLevel = s.generalLevel
        
        // Match Couple levels with individual evolution (Requirement 4)
        val newCoupleLevel = (newGeneralLevel).coerceAtLeast(1)
        val newCoupleXp = sumXp + s.coupleXp % 1000

        state.value = s.copy(
            generalLevel = newGeneralLevel,
            generalXp = sumXp,
            coupleLevel = newCoupleLevel,
            coupleXp = newCoupleXp
        )

        if (newGeneralLevel > oldLevel) {
            addTimelineEvent("⭐", "Novo Nível Geral!", "Parabéns! Você alcançou o Nível Geral $newGeneralLevel no Verdade ou Desafio!")
        }

        saveState()
    }

    // =========================================================================
    // 4. ACHIEVEMENT UNLOCK SYSTEM (Requirement 7)
    // =========================================================================

    fun unlockAchievement(id: String) {
        val s = state.value
        var triggeredAch: AchievementItem? = null
        val list = s.achievements.map { ach ->
            if (ach.id == id && !ach.isUnlocked) {
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                val nowStr = dateFormat.format(Date())
                activeLogs.add(0, "🏆 CONQUISTA DESBLOQUEADA: ${ach.icon} ${ach.name}! (+${ach.rewardXp} XP, +${ach.rewardCoins} Moedas)")
                
                // Award coins and general experience
                addAttributeXp(AttributeType.AVENTURAS, ach.rewardXp / 2)
                addAttributeXp(AttributeType.CONEXAO, ach.rewardXp / 2)
                
                triggeredAch = ach
                ach.copy(isUnlocked = true, unlockDate = nowStr)
            } else {
                ach
            }
        }

        if (triggeredAch != null) {
            val unlockedAch = triggeredAch!!
            state.value = s.copy(
                achievements = list,
                coins = s.coins + unlockedAch.rewardCoins
            )
            addTimelineEvent("🏆", "Conquista: ${unlockedAch.name}", unlockedAch.description)
            saveState()
        }
    }

    // =========================================================================
    // 5. TITLE UNLOCK SYSTEM (Requirement 8)
    // =========================================================================

    fun unlockTitle(id: String) {
        val s = state.value
        var unlockedTitle: TitleItem? = null
        val list = s.titles.map { title ->
            if (title.id == id && !title.isUnlocked) {
                activeLogs.add(0, "🎖️ NOVO TÍTULO DESBLOQUEADO: '${title.name}'!")
                unlockedTitle = title
                title.copy(isUnlocked = true)
            } else {
                title
            }
        }
        if (unlockedTitle != null) {
            state.value = s.copy(titles = list)
            addTimelineEvent("🎖️", "Título Desbloqueado: ${unlockedTitle!!.name}", "Você ganhou o título honorário de '${unlockedTitle!!.name}'!")
            saveState()
        }
    }

    private fun checkTitleUnlocks() {
        val s = state.value
        if (s.conexao.level >= 3) unlockTitle("t2")
        if (s.seducao.level >= 3) unlockTitle("t3")
        if (s.conexao.level >= 5) unlockTitle("t4")
        if (s.coragem.level >= 3) unlockTitle("t5")
        if (s.generalLevel >= 10) unlockTitle("t6")
    }

    // =========================================================================
    // 6. COLLECTIONS UNLOCK SYSTEM (Requirement 9)
    // =========================================================================

    fun unlockCollectionItem(id: String) {
        val s = state.value
        var unlockedCol: CollectionItem? = null
        val list = s.collections.map { col ->
            if (col.id == id && !col.isUnlocked) {
                activeLogs.add(0, "🃏 ITEM COLECIONÁVEL DESBLOQUEADO: ${col.icon} ${col.name} (${col.rarity})")
                unlockedCol = col
                col.copy(isUnlocked = true)
            } else {
                col
            }
        }
        if (unlockedCol != null) {
            state.value = s.copy(collections = list)
            addTimelineEvent("🃏", "Colecionável Adicionado", "Você destravou '${unlockedCol!!.name}' da Coleção ${unlockedCol!!.type}!")
            saveState()
        }
    }

    // =========================================================================
    // 7. MISSIONS SYSTEM
    // =========================================================================

    fun advanceMissionProgress(id: String, amount: Int) {
        val s = state.value
        var completedMission: MissionItem? = null
        val list = s.missions.map { mission ->
            if (mission.id == id && !mission.isCompleted) {
                val newProgress = (mission.progress + amount).coerceAtMost(mission.required)
                val isDone = newProgress >= mission.required
                
                if (isDone) {
                    activeLogs.add(0, "🎯 MISSÃO COMPLETA: ${mission.title}! (+${mission.xpReward} XP, +${mission.coinReward} Moedas)")
                    // Grant Rewards
                    addAttributeXp(AttributeType.AVENTURAS, mission.xpReward)
                    completedMission = mission
                }
                
                mission.copy(progress = newProgress, isCompleted = isDone)
            } else {
                mission
            }
        }
        if (completedMission != null) {
            val mission = completedMission!!
            state.value = state.value.copy(
                missions = list,
                coins = state.value.coins + mission.coinReward
            )
            addTimelineEvent("🎯", "Missão Completa", "Missão concluída com sucesso: '${mission.title}'!")
            saveState()
        } else {
            state.value = state.value.copy(missions = list)
            saveState()
        }
    }

    // =========================================================================
    // 8. STREAKS & AUTOMATIC REWARDS
    // =========================================================================

    fun processDailyStreak() {
        val s = state.value
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = dateFormat.format(Date())

        if (s.lastPlayedDate == today) return // Already processed today

        var newStreak = s.dailyStreak
        if (s.lastPlayedDate.isNotEmpty()) {
            newStreak = s.dailyStreak + 1
        } else {
            newStreak = 1
        }
        val newMax = if (newStreak > s.maxStreak) newStreak else s.maxStreak

        // Grant daily streak XP & Coins!
        val bonusCoins = newStreak * 10
        val bonusXp = newStreak * 25
        activeLogs.add(0, "🔥 DIAS CONSECUTIVOS: Sequência de $newStreak dias! Recompensa de hoje: +$bonusCoins moedas, +$bonusXp XP de Aventuras")
        addTimelineEvent("🔥", "Sequência Diária!", "Você manteve sua sintonia diária por $newStreak dias seguidos!")

        state.value = s.copy(
            dailyStreak = newStreak,
            maxStreak = newMax,
            lastPlayedDate = today,
            coins = s.coins + bonusCoins
        )
        
        addAttributeXp(AttributeType.AVENTURAS, bonusXp)
        saveState()
    }

    /**
     * Record game/match stats directly linked with PEG and per-game evolution
     */
    fun recordMatchStats(conexaoXp: Int, coragemXp: Int, seducaoXp: Int, durationSeconds: Long) {
        val s = state.value
        
        val newMatchesCount = s.totalMatchesPlayed + 1
        val newTimePlayed = s.totalTimePlayedSeconds + durationSeconds

        // Increment specific stats
        val currentQuestions = s.questionsAnswered + Random.nextInt(3, 7)
        val currentAccepted = s.challengesAccepted + Random.nextInt(1, 3)

        // Update timeline
        addTimelineEvent("🎮", "Partida Concluída", "Uma nova partida de casal foi registrada na engine. (+XP distribuído)")

        state.value = s.copy(
            totalMatchesPlayed = newMatchesCount,
            totalTimePlayedSeconds = newTimePlayed,
            questionsAnswered = currentQuestions,
            challengesAccepted = currentAccepted
        )

        // Grant XP types
        if (conexaoXp > 0) addAttributeXp(AttributeType.CONEXAO, conexaoXp)
        if (coragemXp > 0) addAttributeXp(AttributeType.CORAGEM, coragemXp)
        if (seducaoXp > 0) addAttributeXp(AttributeType.SEDUCAO, seducaoXp)

        activeLogs.add(0, "Partida gravada na Progression Engine! Total de partidas: ${state.value.totalMatchesPlayed}")
        
        // Automatic unlocks based on stats
        if (state.value.totalMatchesPlayed >= 1) unlockTitle("t1")
        if (state.value.totalMatchesPlayed >= 15) unlockAchievement("ac7")
        
        // Sync & Save
        syncGlobalState()
        saveState()
    }

    /**
     * Backwards compatibility bridge for recording matches from old screens
     */
    fun recordMatchFinished(gameId: String, durationSeconds: Long, xpEarned: Int) {
        // Record per-game progress
        val s = state.value
        val perGame = s.perGameProgression.toMutableMap()
        val currentData = perGame[gameId] ?: GameProgressionData(gameId, gameId.replace("_", " ").uppercase())
        
        val updatedXp = currentData.xp + xpEarned
        var updatedLevel = currentData.level
        val levelXpNeeded = updatedLevel * 500 + 100
        if (updatedXp >= levelXpNeeded) {
            updatedLevel++
        }

        perGame[gameId] = currentData.copy(
            xp = updatedXp % (updatedLevel * 500 + 100),
            level = updatedLevel,
            matchesPlayed = currentData.matchesPlayed + 1,
            completionRate = (currentData.completionRate + 1f).coerceIn(0f, 1f),
            bestPerformance = (currentData.bestPerformance + Random.nextInt(5, 10)).coerceAtMost(100)
        )

        state.value = s.copy(perGameProgression = perGame)

        recordMatchStats(
            conexaoXp = xpEarned / 3,
            coragemXp = xpEarned / 3,
            seducaoXp = xpEarned / 3,
            durationSeconds = durationSeconds
        )
    }

    /**
     * Backwards compatibility bridge for unlocking badges
     */
    fun unlockBadge(badgeId: String) {
        val currentGlobal = globalState.value
        if (!currentGlobal.unlockedBadgeIds.contains(badgeId)) {
            val updated = currentGlobal.unlockedBadgeIds.toMutableList().apply { add(badgeId) }
            globalState.value = currentGlobal.copy(unlockedBadgeIds = updated)
            activeLogs.add(0, "🏅 Distintivo desbloqueado via bridge: $badgeId")
        }
    }

    /**
     * Chronological Timeline logging function (Requirement 10)
     */
    fun addTimelineEvent(icon: String, title: String, description: String) {
        val s = state.value
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val timestamp = dateFormat.format(Date())
        val newEvent = TimelineEvent(
            id = "evt_${System.currentTimeMillis()}",
            timestamp = timestamp,
            icon = icon,
            title = title,
            description = description
        )
        state.value = s.copy(timeline = listOf(newEvent) + s.timeline)
        saveState()
    }

    /**
     * Synchronizes the legacy globalState with the new State
     */
    fun syncGlobalState() {
        val s = state.value
        val currentGlobal = globalState.value
        val updatedBadges = currentGlobal.unlockedBadgeIds.toMutableList()
        
        // Automatically unlock legacy badges based on games played
        if (s.totalMatchesPlayed >= 1 && !updatedBadges.contains("b1")) updatedBadges.add("b1")
        if (s.totalMatchesPlayed >= 5 && !updatedBadges.contains("b2")) updatedBadges.add("b2")
        if (s.totalMatchesPlayed >= 10 && !updatedBadges.contains("b3")) updatedBadges.add("b3")

        globalState.value = currentGlobal.copy(
            coupleXp = s.generalXp,
            coupleLevel = s.generalLevel,
            totalTimePlayedSeconds = s.totalTimePlayedSeconds,
            matchesFinishedCount = s.totalMatchesPlayed,
            dailyStreak = s.dailyStreak
        )
    }

    // =========================================================================
    // PERSISTENCE IMPLEMENTATION: OFFLINE SHAREDPREFERENCES SERIALIZATION
    // =========================================================================
    
    private fun saveState() {
        val context = appContext ?: return
        try {
            val prefs = context.getSharedPreferences("duo_connect_progression", android.content.Context.MODE_PRIVATE)
            val editor = prefs.edit()
            
            val s = state.value
            editor.putInt("generalLevel", s.generalLevel)
            editor.putInt("generalXp", s.generalXp)
            editor.putInt("coins", s.coins)
            editor.putInt("dailyStreak", s.dailyStreak)
            editor.putInt("maxStreak", s.maxStreak)
            editor.putString("lastPlayedDate", s.lastPlayedDate)
            editor.putLong("totalTimePlayedSeconds", s.totalTimePlayedSeconds)
            editor.putInt("totalMatchesPlayed", s.totalMatchesPlayed)
            
            // Player Profile
            editor.putString("playerName", s.playerName)
            editor.putString("playerAvatar", s.playerAvatar)
            editor.putString("playerPhotoUrl", s.playerPhotoUrl)
            editor.putString("accountCreationDate", s.accountCreationDate)
            editor.putInt("totalSessions", s.totalSessions)
            editor.putString("lastAccess", s.lastAccess)
            
            // Couple Profile
            editor.putString("coupleName", s.coupleName)
            editor.putString("coupleCreationDate", s.coupleCreationDate)
            editor.putInt("coupleXp", s.coupleXp)
            editor.putInt("coupleLevel", s.coupleLevel)
            editor.putInt("compatibilityIndex", s.compatibilityIndex)
            editor.putInt("coupleSessionsCount", s.coupleSessionsCount)
            
            // DNA
            editor.putInt("dnaRomantico", s.dnaRomantico)
            editor.putInt("dnaSensual", s.dnaSensual)
            editor.putInt("dnaCompetitivo", s.dnaCompetitivo)
            editor.putInt("dnaEstrategico", s.dnaEstrategico)
            editor.putInt("dnaDivertido", s.dnaDivertido)
            editor.putInt("dnaCooperativo", s.dnaCooperativo)
            editor.putInt("dnaCorajoso", s.dnaCorajoso)
            editor.putInt("dnaCriativo", s.dnaCriativo)
            editor.putInt("dnaCurioso", s.dnaCurioso)
            editor.putInt("dnaOusado", s.dnaOusado)
            
            // Stats
            editor.putInt("questionsAnswered", s.questionsAnswered)
            editor.putInt("challengesAccepted", s.challengesAccepted)
            editor.putInt("challengesRejected", s.challengesRejected)
            editor.putInt("specialEventsCompleted", s.specialEventsCompleted)
            editor.putInt("cardsUsed", s.cardsUsed)
            editor.putInt("powersActivated", s.powersActivated)
            editor.putInt("maxSessionMinutes", s.maxSessionMinutes)
            editor.putInt("totalWins", s.totalWins)
            editor.putInt("totalLosses", s.totalLosses)
            
            // Individual attributes
            editor.putInt("attr_conexao_xp", s.conexao.xp)
            editor.putInt("attr_conexao_lvl", s.conexao.level)
            editor.putInt("attr_coragem_xp", s.coragem.xp)
            editor.putInt("attr_coragem_lvl", s.coragem.level)
            editor.putInt("attr_seducao_xp", s.seducao.xp)
            editor.putInt("attr_seducao_lvl", s.seducao.level)
            editor.putInt("attr_social_xp", s.social.xp)
            editor.putInt("attr_social_lvl", s.social.level)
            editor.putInt("attr_aventuras_xp", s.aventuras.xp)
            editor.putInt("attr_aventuras_lvl", s.aventuras.level)
            
            // Achievements unlocked IDs
            val unlockedAchIds = s.achievements.filter { it.isUnlocked }.map { it.id }.joinToString(",")
            editor.putString("unlockedAchievements", unlockedAchIds)
            
            // Achievements unlock dates Map as ID:Date
            val achDates = s.achievements.filter { it.isUnlocked && it.unlockDate != null }
                .joinToString(",") { "${it.id}|${it.unlockDate}" }
            editor.putString("achievementDates", achDates)
            
            // Titles unlocked IDs
            val unlockedTitleIds = s.titles.filter { it.isUnlocked }.map { it.id }.joinToString(",")
            editor.putString("unlockedTitles", unlockedTitleIds)
            
            // Collections unlocked IDs
            val unlockedColIds = s.collections.filter { it.isUnlocked }.map { it.id }.joinToString(",")
            editor.putString("unlockedCollections", unlockedColIds)
            
            // Missions progress as ID|progress|isCompleted
            val missionsStr = s.missions.joinToString(",") { "${it.id}|${it.progress}|${it.isCompleted}" }
            editor.putString("missionsProgress", missionsStr)
            
            // Timeline events as JSON Array
            val timelineArr = org.json.JSONArray()
            s.timeline.forEach { event ->
                val obj = org.json.JSONObject()
                obj.put("id", event.id)
                obj.put("timestamp", event.timestamp)
                obj.put("icon", event.icon)
                obj.put("title", event.title)
                obj.put("description", event.description)
                timelineArr.put(obj)
            }
            editor.putString("timeline", timelineArr.toString())
            
            // Games progression
            val gamesArr = org.json.JSONArray()
            s.perGameProgression.forEach { (_, data) ->
                val obj = org.json.JSONObject()
                obj.put("gameId", data.gameId)
                obj.put("gameName", data.gameName)
                obj.put("xp", data.xp)
                obj.put("level", data.level)
                obj.put("matchesPlayed", data.matchesPlayed)
                obj.put("completionRate", data.completionRate.toDouble())
                obj.put("bestPerformance", data.bestPerformance)
                gamesArr.put(obj)
            }
            editor.putString("perGameProgression", gamesArr.toString())
            
            // Lists of favorite / completed
            editor.putString("favoriteGames", s.favoriteGames.joinToString(","))
            editor.putString("completedGames", s.completedGames.joinToString(","))
            
            editor.apply()
        } catch (e: Exception) {
            e.printStackTrace()
            activeLogs.add(0, "⚠️ Erro ao salvar progresso offline: ${e.message}")
        }
    }

    fun loadState() {
        val context = appContext ?: return
        try {
            val prefs = context.getSharedPreferences("duo_connect_progression", android.content.Context.MODE_PRIVATE)
            if (!prefs.contains("generalLevel")) {
                // No saved data, just use default initialized state
                return
            }
            
            val savedGeneralLevel = prefs.getInt("generalLevel", 1)
            val savedGeneralXp = prefs.getInt("generalXp", 0)
            val savedCoins = prefs.getInt("coins", 0)
            val savedDailyStreak = prefs.getInt("dailyStreak", 0)
            val savedMaxStreak = prefs.getInt("maxStreak", 0)
            val savedLastPlayedDate = prefs.getString("lastPlayedDate", "") ?: ""
            val savedTimePlayed = prefs.getLong("totalTimePlayedSeconds", 0L)
            val savedMatchesPlayed = prefs.getInt("totalMatchesPlayed", 0)
            
            val savedPlayerName = prefs.getString("playerName", "Jogador") ?: "Jogador"
            val savedPlayerAvatar = prefs.getString("playerAvatar", "🔥") ?: "🔥"
            val savedPlayerPhotoUrl = prefs.getString("playerPhotoUrl", "") ?: ""
            val savedAccountCreationDate = prefs.getString("accountCreationDate", "") ?: ""
            val savedTotalSessions = prefs.getInt("totalSessions", 0)
            val savedLastAccess = prefs.getString("lastAccess", "") ?: ""
            
            val savedCoupleName = prefs.getString("coupleName", "Nosso Amor") ?: "Nosso Amor"
            val savedCoupleCreationDate = prefs.getString("coupleCreationDate", "") ?: ""
            val savedCoupleXp = prefs.getInt("coupleXp", 0)
            val savedCoupleLevel = prefs.getInt("coupleLevel", 1)
            val savedCompatibilityIndex = prefs.getInt("compatibilityIndex", 0)
            val savedCoupleSessionsCount = prefs.getInt("coupleSessionsCount", 0)
            
            val savedDnaRomantico = prefs.getInt("dnaRomantico", 50)
            val savedDnaSensual = prefs.getInt("dnaSensual", 50)
            val savedDnaCompetitivo = prefs.getInt("dnaCompetitivo", 50)
            val savedDnaEstrategico = prefs.getInt("dnaEstrategico", 50)
            val savedDnaDivertido = prefs.getInt("dnaDivertido", 50)
            val savedDnaCooperativo = prefs.getInt("dnaCooperativo", 50)
            val savedDnaCorajoso = prefs.getInt("dnaCorajoso", 50)
            val savedDnaCriativo = prefs.getInt("dnaCriativo", 50)
            val savedDnaCurioso = prefs.getInt("dnaCurioso", 50)
            val savedDnaOusado = prefs.getInt("dnaOusado", 50)
            
            val savedQuestionsAnswered = prefs.getInt("questionsAnswered", 0)
            val savedChallengesAccepted = prefs.getInt("challengesAccepted", 0)
            val savedChallengesRejected = prefs.getInt("challengesRejected", 0)
            val savedSpecialEventsCompleted = prefs.getInt("specialEventsCompleted", 0)
            val savedCardsUsed = prefs.getInt("cardsUsed", 0)
            val savedPowersActivated = prefs.getInt("powersActivated", 0)
            val savedMaxSessionMinutes = prefs.getInt("maxSessionMinutes", 0)
            val savedTotalWins = prefs.getInt("totalWins", 0)
            val savedTotalLosses = prefs.getInt("totalLosses", 0)
            
            val cxXp = prefs.getInt("attr_conexao_xp", 0)
            val cxLvl = prefs.getInt("attr_conexao_lvl", 1)
            val crXp = prefs.getInt("attr_coragem_xp", 0)
            val crLvl = prefs.getInt("attr_coragem_lvl", 1)
            val sdXp = prefs.getInt("attr_seducao_xp", 0)
            val sdLvl = prefs.getInt("attr_seducao_lvl", 1)
            val scXp = prefs.getInt("attr_social_xp", 0)
            val scLvl = prefs.getInt("attr_social_lvl", 1)
            val avXp = prefs.getInt("attr_aventuras_xp", 0)
            val avLvl = prefs.getInt("attr_aventuras_lvl", 1)
            
            // Re-create default lists and apply saved unlock states
            val unlockedAchIds = prefs.getString("unlockedAchievements", "")?.split(",")?.toSet() ?: emptySet()
            val achDatesStr = prefs.getString("achievementDates", "") ?: ""
            val achDatesMap = achDatesStr.split(",").filter { it.contains("|") }.associate {
                val parts = it.split("|")
                parts[0] to parts[1]
            }
            
            val baseState = state.value
            val loadedAchievements = baseState.achievements.map { ach ->
                val isUnlocked = unlockedAchIds.contains(ach.id)
                ach.copy(
                    isUnlocked = isUnlocked,
                    unlockDate = if (isUnlocked) achDatesMap[ach.id] ?: ach.unlockDate ?: "2026-06-30" else null
                )
            }
            
            val unlockedTitleIds = prefs.getString("unlockedTitles", "t1")?.split(",")?.toSet() ?: setOf("t1")
            val loadedTitles = baseState.titles.map { title ->
                title.copy(isUnlocked = unlockedTitleIds.contains(title.id))
            }
            
            val unlockedColIds = prefs.getString("unlockedCollections", "")?.split(",")?.toSet() ?: emptySet()
            val loadedCollections = baseState.collections.map { col ->
                col.copy(isUnlocked = unlockedColIds.contains(col.id))
            }
            
            val missionsStr = prefs.getString("missionsProgress", "") ?: ""
            val missionsMap = missionsStr.split(",").filter { it.contains("|") }.associate {
                val parts = it.split("|")
                parts[0] to Pair(parts[1].toIntOrNull() ?: 0, parts[2].toBoolean())
            }
            val loadedMissions = baseState.missions.map { mission ->
                val savedProgress = missionsMap[mission.id]
                if (savedProgress != null) {
                    mission.copy(progress = savedProgress.first, isCompleted = savedProgress.second)
                } else {
                    mission
                }
            }
            
            // Deserializing Timeline JSON Array
            val loadedTimeline = mutableListOf<TimelineEvent>()
            val timelineStr = prefs.getString("timeline", "[]") ?: "[]"
            val timelineArr = org.json.JSONArray(timelineStr)
            for (i in 0 until timelineArr.length()) {
                val obj = timelineArr.getJSONObject(i)
                loadedTimeline.add(
                    TimelineEvent(
                        id = obj.getString("id"),
                        timestamp = obj.getString("timestamp"),
                        icon = obj.getString("icon"),
                        title = obj.getString("title"),
                        description = obj.getString("description")
                    )
                )
            }
            if (loadedTimeline.isEmpty()) {
                loadedTimeline.add(
                    TimelineEvent(
                        id = "start",
                        timestamp = savedAccountCreationDate,
                        icon = "🎉",
                        title = "Início da Jornada",
                        description = "Sua conta do Verdade ou Desafio foi criada. Que o jogo comece!"
                    )
                )
            }
            
            // Deserializing Games progression
            val loadedPerGame = mutableMapOf<String, GameProgressionData>()
            val gamesStr = prefs.getString("perGameProgression", "[]") ?: "[]"
            val gamesArr = org.json.JSONArray(gamesStr)
            for (i in 0 until gamesArr.length()) {
                val obj = gamesArr.getJSONObject(i)
                val gameId = obj.getString("gameId")
                loadedPerGame[gameId] = GameProgressionData(
                    gameId = gameId,
                    gameName = obj.getString("gameName"),
                    xp = obj.getInt("xp"),
                    level = obj.getInt("level"),
                    matchesPlayed = obj.getInt("matchesPlayed"),
                    completionRate = obj.getDouble("completionRate").toFloat(),
                    bestPerformance = obj.getInt("bestPerformance")
                )
            }
            
            // Default games if not saved
            val defaultGames = listOf(
                GameProgressionData("verdadou_desafio", "Verdade ou Desafio", level = 1, matchesPlayed = 4, completionRate = 0.85f),
                GameProgressionData("eu_nunca", "Eu Nunca", level = 1, matchesPlayed = 3, completionRate = 0.90f),
                GameProgressionData("leilao_desejo", "Leilão do Desejo", level = 1, matchesPlayed = 2, completionRate = 0.75f),
                GameProgressionData("roleta_seducao", "Roleta da Sedução", level = 1, matchesPlayed = 3, completionRate = 0.80f)
            )
            defaultGames.forEach { g ->
                if (!loadedPerGame.containsKey(g.gameId)) {
                    loadedPerGame[g.gameId] = g
                }
            }
            
            val favGamesStr = prefs.getString("favoriteGames", "Verdade ou Desafio,Eu Nunca") ?: "Verdade ou Desafio,Eu Nunca"
            val favGames = favGamesStr.split(",").filter { it.isNotEmpty() }
            
            val compGamesStr = prefs.getString("completedGames", "Verdade ou Desafio") ?: "Verdade ou Desafio"
            val compGames = compGamesStr.split(",").filter { it.isNotEmpty() }
            
            state.value = ProgressionState(
                generalLevel = savedGeneralLevel,
                generalXp = savedGeneralXp,
                coins = savedCoins,
                dailyStreak = savedDailyStreak,
                maxStreak = savedMaxStreak,
                lastPlayedDate = savedLastPlayedDate,
                totalTimePlayedSeconds = savedTimePlayed,
                totalMatchesPlayed = savedMatchesPlayed,
                
                playerName = savedPlayerName,
                playerAvatar = savedPlayerAvatar,
                playerPhotoUrl = savedPlayerPhotoUrl,
                accountCreationDate = savedAccountCreationDate,
                totalSessions = savedTotalSessions,
                lastAccess = savedLastAccess,
                
                coupleName = savedCoupleName,
                coupleCreationDate = savedCoupleCreationDate,
                coupleXp = savedCoupleXp,
                coupleLevel = savedCoupleLevel,
                compatibilityIndex = savedCompatibilityIndex,
                coupleSessionsCount = savedCoupleSessionsCount,
                
                dnaRomantico = savedDnaRomantico,
                dnaSensual = savedDnaSensual,
                dnaCompetitivo = savedDnaCompetitivo,
                dnaEstrategico = savedDnaEstrategico,
                dnaDivertido = savedDnaDivertido,
                dnaCooperativo = savedDnaCooperativo,
                dnaCorajoso = savedDnaCorajoso,
                dnaCriativo = savedDnaCriativo,
                dnaCurioso = savedDnaCurioso,
                dnaOusado = savedDnaOusado,
                
                questionsAnswered = savedQuestionsAnswered,
                challengesAccepted = savedChallengesAccepted,
                challengesRejected = savedChallengesRejected,
                specialEventsCompleted = savedSpecialEventsCompleted,
                cardsUsed = savedCardsUsed,
                powersActivated = savedPowersActivated,
                maxSessionMinutes = savedMaxSessionMinutes,
                totalWins = savedTotalWins,
                totalLosses = savedTotalLosses,
                
                conexao = AttributeProgression(xp = cxXp, level = cxLvl),
                coragem = AttributeProgression(xp = crXp, level = crLvl),
                seducao = AttributeProgression(xp = sdXp, level = sdLvl),
                social = AttributeProgression(xp = scXp, level = scLvl),
                aventuras = AttributeProgression(xp = avXp, level = avLvl),
                
                achievements = loadedAchievements,
                titles = loadedTitles,
                collections = loadedCollections,
                missions = loadedMissions,
                
                timeline = loadedTimeline,
                perGameProgression = loadedPerGame,
                favoriteGames = favGames,
                completedGames = compGames
            )
            
            syncGlobalState()
            activeLogs.add(0, "💾 Progresso recuperado com SharedPreferences local!")
        } catch (e: Exception) {
            e.printStackTrace()
            activeLogs.add(0, "⚠️ Falha ao carregar progresso salvo: ${e.message}")
        }
    }
}

// =========================================================================
// BACKWARDS-COMPATIBILITY MODEL FOR LEGACY COMPONENT INTERFACING
// =========================================================================
data class GlobalProgressionState(
    val coupleXp: Int = 0,
    val coupleLevel: Int = 1,
    val totalTimePlayedSeconds: Long = 0,
    val matchesFinishedCount: Int = 0,
    val dailyStreak: Int = 1,
    val lastPlayedDate: String = "",
    val unlockedBadgeIds: List<String> = emptyList(),
    val unlockedGameLevelIds: Map<String, Int> = emptyMap()
)
