package com.example.ui.gameengine

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import com.example.data.model.CoupleGame
import com.example.ui.screens.MechanicsEngine

class TruthOrDareGamePlugin : GamePlugin {
    override val identity = GameIdentity(
        id = "truth_or_dare_extreme",
        name = "Verdade ou Desafio",
        icon = "🎡",
        coverImage = "radial-violet",
        category = "Roleta",
        description = "Gire a roleta tática e enfrente perguntas íntimas de quebrar barreiras ou desafios de tirar o fôlego.",
        objective = "Acumular pontos e XP completando as dinâmicas de revelação ou contato físico sorteados pela roleta.",
        minPlayers = 2,
        maxPlayers = 8,
        averageTime = 20,
        recommendedLevel = "Picante",
        minLevelUnlocked = 1,
        supportedModes = listOf(GameModeType.CASAL, GameModeType.GRUPO, GameModeType.TRISAL)
    )

    @Composable
    override fun RenderGamePlay(
        session: GameSession,
        onAddXp: (Int) -> Unit,
        onUpdateProgress: (level: Int, xp: Int) -> Unit,
        onUnlockAchievement: (title: String, desc: String) -> Unit,
        onFinishGame: (GameStats) -> Unit
    ) {
        val gameDataModel = CoupleGame(
            id = identity.id,
            title = identity.name,
            description = identity.description,
            category = identity.category,
            intensityLevel = 5,
            estimatedMinutes = identity.averageTime
        )
        MechanicsEngine(
            game = gameDataModel,
            themeColor = Color(0xFF9C27B0),
            themeBrush = Brush.verticalGradient(listOf(Color(0xFF9C27B0), Color(0xFFE040FB))),
            onAdvanceGameProgress = { title, xp -> 
                onUpdateProgress(5, xp) 
            },
            onAddXp = onAddXp,
            onSetSuccessMessage = { },
            gameSession = session
        )
    }
}

class NeverHaveIEverGamePlugin : GamePlugin {
    override val identity = GameIdentity(
        id = "never_have_i_ever",
        name = "Eu Nunca / Já Fiz",
        icon = "🃏",
        coverImage = "radial-magenta",
        category = "Cartas",
        description = "O clássico jogo de revelações íntimas, com limites configuráveis, cartas de punição e cartas especiais.",
        objective = "Descobrir as experiências secretas de seus parceiros e resistir às prendas.",
        minPlayers = 2,
        maxPlayers = 8,
        averageTime = 15,
        recommendedLevel = "Moderado",
        minLevelUnlocked = 1,
        supportedModes = listOf(GameModeType.CASAL, GameModeType.GRUPO, GameModeType.TRISAL, GameModeType.SWING)
    )

    @Composable
    override fun RenderGamePlay(
        session: GameSession,
        onAddXp: (Int) -> Unit,
        onUpdateProgress: (level: Int, xp: Int) -> Unit,
        onUnlockAchievement: (title: String, desc: String) -> Unit,
        onFinishGame: (GameStats) -> Unit
    ) {
        val gameDataModel = CoupleGame(
            id = identity.id,
            title = identity.name,
            description = identity.description,
            category = identity.category,
            intensityLevel = 4,
            estimatedMinutes = identity.averageTime
        )
        MechanicsEngine(
            game = gameDataModel,
            themeColor = Color(0xFF9C27B0),
            themeBrush = Brush.verticalGradient(listOf(Color(0xFF9C27B0), Color(0xFFE040FB))),
            onAdvanceGameProgress = { title, xp -> 
                onUpdateProgress(4, xp) 
            },
            onAddXp = onAddXp,
            onSetSuccessMessage = { },
            gameSession = session
        )
    }
}

class FantasyPowerGamePlugin : GamePlugin {
    override val identity = GameIdentity(
        id = "fantasy_power",
        name = "Fantasia & Poder",
        icon = "🎭",
        coverImage = "radial-cyber",
        category = "Especial",
        description = "Teatro sensorial íntimo. Assuma papéis audaciosos sob regras restritas.",
        objective = "Vivenciar cenários simulados táticos seguindo regras que elevam o magnetismo do jogo.",
        minPlayers = 2,
        maxPlayers = 6,
        averageTime = 30,
        recommendedLevel = "Picante++",
        minLevelUnlocked = 1,
        supportedModes = listOf(GameModeType.CASAL, GameModeType.TRISAL, GameModeType.SWING)
    )

    @Composable
    override fun RenderGamePlay(
        session: GameSession,
        onAddXp: (Int) -> Unit,
        onUpdateProgress: (level: Int, xp: Int) -> Unit,
        onUnlockAchievement: (title: String, desc: String) -> Unit,
        onFinishGame: (GameStats) -> Unit
    ) {
        val gameDataModel = CoupleGame(
            id = identity.id,
            title = identity.name,
            description = identity.description,
            category = identity.category,
            intensityLevel = 5,
            estimatedMinutes = identity.averageTime
        )
        MechanicsEngine(
            game = gameDataModel,
            themeColor = Color(0xFFE040FB),
            themeBrush = Brush.verticalGradient(listOf(Color(0xFFE040FB), Color(0xFF00E5FF))),
            onAdvanceGameProgress = { title, xp -> 
                onUpdateProgress(5, xp) 
            },
            onAddXp = onAddXp,
            onSetSuccessMessage = { },
            gameSession = session
        )
    }
}

class DesireAuctionGamePlugin : GamePlugin {
    override val identity = GameIdentity(
        id = "desire_auction",
        name = "Leilão do Desejo",
        icon = "🔨",
        coverImage = "radial-gold",
        category = "Especial",
        description = "Um cassino íntimo onde fantasias e prendas são leiloadas. Lance suas moedas.",
        objective = "Arrematar os melhores cartões de desejo usando estratégia e blefes.",
        minPlayers = 2,
        maxPlayers = 8,
        averageTime = 25,
        recommendedLevel = "Picante",
        minLevelUnlocked = 1,
        supportedModes = listOf(GameModeType.CASAL, GameModeType.GRUPO, GameModeType.CASAL_VS_CASAL)
    )

    @Composable
    override fun RenderGamePlay(
        session: GameSession,
        onAddXp: (Int) -> Unit,
        onUpdateProgress: (level: Int, xp: Int) -> Unit,
        onUnlockAchievement: (title: String, desc: String) -> Unit,
        onFinishGame: (GameStats) -> Unit
    ) {
        val gameDataModel = CoupleGame(
            id = identity.id,
            title = identity.name,
            description = identity.description,
            category = identity.category,
            intensityLevel = 4,
            estimatedMinutes = identity.averageTime
        )
        MechanicsEngine(
            game = gameDataModel,
            themeColor = Color(0xFFFBBF24),
            themeBrush = Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFFF9800))),
            onAdvanceGameProgress = { title, xp -> 
                onUpdateProgress(4, xp) 
            },
            onAddXp = onAddXp,
            onSetSuccessMessage = { },
            gameSession = session
        )
    }
}

fun initializePlugins() {
    GameEngine.registerPlugin(TruthOrDareGamePlugin())
    GameEngine.registerPlugin(NeverHaveIEverGamePlugin())
    GameEngine.registerPlugin(FantasyPowerGamePlugin())
    GameEngine.registerPlugin(DesireAuctionGamePlugin())
}
