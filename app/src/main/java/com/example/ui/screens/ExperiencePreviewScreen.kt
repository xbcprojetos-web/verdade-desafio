package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.*
import com.example.ui.theme.*

// Data representation for Discovery Steps
enum class DiscoveryStage {
    PARTICIPANTS,
    CLIMATE,
    INTENSITY,
    PACK,
    CONSENT,
    CONCIERGE
}

// Data structures for the Discovery Flow choices
data class ConversationalMode(
    val title: String,
    val icon: String,
    val sessionMode: SessionMode,
    val humanContext: HumanContext,
    val description: String
)

data class ConversationalMood(
    val title: String,
    val icon: String,
    val moodType: MoodType,
    val description: String,
    val experienceDetail: String,
    val situationExample: String,
    val challengeType: String,
    val energyLevel: String
)

data class ConversationalIntensity(
    val title: String,
    val icon: String,
    val levelValue: Int, // 1 to 5
    val description: String,
    val unlockExplain: String
)

data class ConversationalPack(
    val title: String,
    val icon: String,
    val description: String,
    val averageTime: String,
    val gamesCount: Int,
    val recommendedLevel: String,
    val focus: String,
    val challengeExamples: String,
    val cardCount: Int,
    val recommendedFor: String,
    val compatibleClimates: List<MoodType>
)

data class ConversationalTone(
    val title: String,
    val icon: String,
    val subtitle: String,
    val description: String,
    val badgeText: String
)

// Dynamic helper function to generate compatible premium packs conform selected Mood
fun getPacksForMood(mood: MoodType, isFamilyMode: Boolean = false): List<ConversationalPack> {
    val rawList = when (mood) {
        MoodType.Romance -> listOf(
            ConversationalPack("Reconexão", "❤️", "Restabelecer conexão emocional profunda", "30 min", 3, "Leve", "Intimidade emocional e diálogo sincero", "Compartilhe uma virtude que você admira no outro.", 45, "Casais sintonizando sentimentos", listOf(MoodType.Romance)),
            ConversationalPack("Lua de Mel", "💕", "Atmosfera de viagem a dois, romance puro", "40 min", 4, "Moderado", "Paixão e sintonia", "Qual a primeira lembrança marcante que você tem de nós?", 50, "Para reviver o início de tudo", listOf(MoodType.Romance)),
            ConversationalPack("Carinho", "🌸", "Toques sutis e declarações afetuosas", "20 min", 2, "Leve", "Afeto e cuidado mútuo", "Fazer um carinho no rosto do outro por 30 segundos.", 30, "Momentos de aconchego", listOf(MoodType.Romance)),
            ConversationalPack("Conversas Profundas", "💬", "Diálogos significativos e reveladores", "35 min", 3, "Leve", "Escuta ativa e reflexão", "Se você pudesse mudar algo no nosso início, o que mudaria?", 40, "Para conversar a noite toda", listOf(MoodType.Romance)),
            ConversationalPack("Memórias", "📸", "Relembrar momentos marcantes e risos do passado", "25 min", 2, "Leve", "Nostalgia afetiva", "Conte a história do nosso primeiro beijo na sua perspectiva.", 35, "Para nostálgicos e apaixonados", listOf(MoodType.Romance)),
            ConversationalPack("Massagem", "💆", "Relaxamento e intimidade através do toque", "30 min", 3, "Moderado", "Toque físico e relaxamento", "Dê uma massagem suave de 1 minuto nos ombros do parceiro.", 35, "Para descontrair o corpo", listOf(MoodType.Romance))
        )
        MoodType.Funny -> listOf(
            ConversationalPack("Festa", "🎉", "Jogar com piadas e desafios dinâmicos", "40 min", 4, "Leve", "Integração social ativa e risos", "Realizem um brinde criativo juntos agora.", 60, "Amigos e casais reunidos", listOf(MoodType.Funny)),
            ConversationalPack("Caos", "🌀", "Imprevisibilidade extrema e gargalhadas", "20 min", 3, "Moderado", "Rir de si mesmo e descontração", "Fale o alfabeto de trás para frente em 15 segundos.", 45, "Para quem ama uma bagunça", listOf(MoodType.Funny)),
            ConversationalPack("Quem conhece melhor", "🧐", "Quiz rápido sobre detalhes do outro", "25 min", 2, "Leve", "Afinidade e conhecimento mútuo", "Quem é mais provável de esquecer onde estacionou o carro?", 40, "Para testar a sintonia do casal", listOf(MoodType.Funny)),
            ConversationalPack("Micos", "🙈", "Desafios engraçados e situações hilárias", "20 min", 3, "Moderado", "Descontração absoluta e micos divertidos", "Faça uma imitação dramática de um cantor famoso.", 35, "Para perder a vergonha de vez", listOf(MoodType.Funny)),
            ConversationalPack("Desafios engraçados", "🤪", "Dinâmicas com o corpo e palavras", "30 min", 3, "Leve", "Diversão ativa", "Tente falar sem mover os lábios até a sua próxima rodada.", 50, "Para descontrair o ambiente", listOf(MoodType.Funny)),
            ConversationalPack("Drinks", "🍹", "Brincadeiras leves acompanhadas de goles", "35 min", 4, "Moderado", "Clima descontraído de bar", "Quem for mais ciumento bebe um gole.", 40, "Noites de brinde e comemoração", listOf(MoodType.Funny))
        )
        MoodType.Sensual, MoodType.BDSM, MoodType.Fantasy -> listOf(
            ConversationalPack("Experiência Picante Completa", "🔥", "Unificação total: Sedução, Toques, Fantasias, Strip, Fetiches e Dominação em um só jogo", "50 min", 5, "Sem Filtros", "Atração física, provocação, toques e prazer completo", "Sussurre um desejo secreto, faça carícias guiadas e explore o ápice do prazer sem restrições.", 110, "Casais querendo uma noite inesquecível e prazerosa sem barreiras", listOf(MoodType.Sensual, MoodType.BDSM, MoodType.Fantasy)),
            ConversationalPack("Sedução & Toques", "🖐️", "Foco em flerte tátil, carícias profundas e preliminares envolventes", "35 min", 3, "Intenso", "Sensibilidade corporal e proximidade", "Passe a ponta dos dedos delicadamente pelo pescoço e coluna do outro.", 45, "Casais em fase de aquecimento tátil", listOf(MoodType.Sensual)),
            ConversationalPack("Fantasias & Fetiches", "🔑", "Foco em revelações íntimas, desejos secretos e jogos de controle", "40 min", 4, "Muito Íntimo", "Curiosidades eróticas e cumplicidade", "Confesse um fetiche adulto ou desejo que quer realizar a sós.", 40, "Para explorar novos caminhos de prazer", listOf(MoodType.Sensual))
        )
        MoodType.Connect, MoodType.DeepTalk -> listOf(
            ConversationalPack("Conversas Profundas", "💬", "Diálogos significativos e reveladores", "35 min", 3, "Leve", "Escuta ativa e partilha sincera", "Se você pudesse mudar algo no nosso início, o que mudaria?", 40, "Para conversar a noite toda", listOf(MoodType.Connect)),
            ConversationalPack("Reconexão", "❤️", "Restabelecer conexão emocional profunda", "30 min", 3, "Leve", "Intimidade emocional", "Compartilhe uma virtude que você admira no outro.", 45, "Casais sintonizando sentimentos", listOf(MoodType.Connect)),
            ConversationalPack("Memórias", "📸", "Relembrar momentos marcantes e risos do passado", "25 min", 2, "Leve", "Nostalgia afetiva", "Conte a história do nosso primeiro beijo na sua perspectiva.", 35, "Para nostálgicos e apaixonados", listOf(MoodType.Connect)),
            ConversationalPack("Afinidade", "🔮", "Testar se vocês estão na mesma página na vida", "30 min", 3, "Leve", "Sintonia de planos e futuro", "Qual o nosso maior sonho compartilhado para os próximos 5 anos?", 40, "Planejar e sonhar juntos", listOf(MoodType.Connect))
        )
        else -> listOf(
            ConversationalPack("Reconexão", "❤️", "Restabelecer conexão emocional profunda", "30 min", 3, "Leve", "Intimidade emocional", "Compartilhe uma virtude que você admira no outro.", 45, "Casais sintonizando sentimentos", listOf(MoodType.Polyamory)),
            ConversationalPack("Festa", "🎉", "Jogar com piadas e desafios dinâmicos", "40 min", 4, "Leve", "Integração social ativa e risos", "Realizem um brinde criativo juntos agora.", 60, "Amigos e casais reunidos", listOf(MoodType.Polyamory)),
            ConversationalPack("Sedução", "🔥", "Despertar o desejo através de olhares e sussurros", "45 min", 4, "Intenso", "Atração física e flerte", "Sussurre um desejo secreto no ouvido do parceiro.", 40, "Casais esquentando a noite", listOf(MoodType.Polyamory)),
            ConversationalPack("Caos", "🤪", "Imprevisibilidade extrema e gargalhadas", "20 min", 3, "Moderado", "Rir de si mesmo", "Fale o alfabeto de trás para frente em 15 segundos.", 45, "Para quem ama uma bagunça", listOf(MoodType.Polyamory)),
            ConversationalPack("Fantasias", "🎭", "Explorar desejos e segredos mais íntimos", "50 min", 3, "Muito Íntimo", "Fantasias", "Descreva um cenário ousado onde gostaria de ir comigo.", 42, "Casais sintonizados e ousados", listOf(MoodType.Polyamory)),
            ConversationalPack("Conversas Profundas", "💬", "Diálogos significativos e reveladores", "35 min", 3, "Leve", "Escuta ativa", "Se você pudesse mudar algo no nosso início, o que mudaria?", 40, "Para conversar a noite toda", listOf(MoodType.Polyamory))
        )
    }

    if (isFamilyMode) {
        val filtered = rawList.filter { pack ->
            val titleLower = pack.title.lowercase()
            !titleLower.contains("strip") &&
            !titleLower.contains("fetiche") &&
            !titleLower.contains("bdsm") &&
            !titleLower.contains("dominação") &&
            !titleLower.contains("sedução") &&
            !titleLower.contains("fantasias") &&
            !titleLower.contains("toques")
        }
        if (filtered.isNotEmpty()) return filtered
        return listOf(
            ConversationalPack("Festa em Família", "🎉", "Desafios divertidos e integração de todas as idades", "30 min", 3, "Leve", "Alegria e união familiar", "Contem juntos uma história engraçada de família.", 40, "Para reuniões familiares", listOf(MoodType.Funny)),
            ConversationalPack("Histórias & Memórias", "📸", "Relembrar momentos marcantes da família", "25 min", 2, "Leve", "Carinho e nostalgia", "Qual é a lembrança familiar mais bonita que você guarda?", 35, "Para aproximar gerações", listOf(MoodType.Connect))
        )
    }
    return rawList
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperiencePreviewScreen(
    selectedExperienceId: String?,
    onStartExperience: (ExperienceBlueprint) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStage by remember { mutableStateOf(DiscoveryStage.PARTICIPANTS) }

    val modes = remember {
        listOf(
            ConversationalMode("Casal", "❤️", SessionMode.LOCAL, HumanContext.LOCAL_COUPLE, "Você e seu par no mesmo dispositivo"),
            ConversationalMode("Família", "👨‍👩‍👧", SessionMode.LOCAL, HumanContext.LOCAL_COUPLE, "Dinâmicas com toda a família"),
            ConversationalMode("Grupo", "🥂", SessionMode.GROUP, HumanContext.LOCAL_GROUP, "Amigos reunidos presencialmente"),
            ConversationalMode("Online", "🌎", SessionMode.REMOTE, HumanContext.REMOTE_GROUP, "Sintonizados online via rede")
        )
    }
    var selectedModeOption by remember { mutableStateOf(modes[0]) }

    val participantNames = remember { mutableStateListOf("Thiago", "Larissa") }
    val participantGenders = remember {
        mutableStateMapOf<String, String>(
            "Thiago" to "Masculino",
            "Larissa" to "Feminino"
        )
    }
    var isEditingParticipants by remember { mutableStateOf(com.example.domain.PlatformOrchestrator.activeSessionContext == null) }

    LaunchedEffect(Unit) {
        com.example.domain.PlatformOrchestrator.activeSessionContext?.let { ctx ->
            participantNames.clear()
            participantNames.addAll(ctx.participants)
            val modeOpt = modes.find { it.sessionMode == ctx.sessionMode }
            if (modeOpt != null) {
                selectedModeOption = modeOpt
            }
        }
    }
    var newParticipantName by remember { mutableStateOf("") }
    var editingParticipantIndex by remember { mutableStateOf<Int?>(null) }
    var editingParticipantName by remember { mutableStateOf("") }

    val moods = remember {
        listOf(
            ConversationalMood(
                title = "Diversão",
                icon = "😂",
                moodType = MoodType.Funny,
                description = "Rir muito e descontrair com dinâmicas leves e micos",
                experienceDetail = "Clima extremamente alegre focado em mímicas, brincadeiras interativas, testes divertidos e risos livres sem pressão.",
                situationExample = "Fazer uma imitação engraçada ou contar um segredo inofensivo de infância.",
                challengeType = "Desafios divertidos, testes de afinidade rápidos e risos livres.",
                energyLevel = "⚡ Alta Energia e Descontração"
            ),
            ConversationalMood(
                title = "Romance & Conexão",
                icon = "❤️",
                moodType = MoodType.Romance,
                description = "Toques de carinho, cumplicidade e conversas profundas",
                experienceDetail = "Uma atmosfera acolhedora e intimista reunindo carinho tátil leve, reconexão emocional, declarações sinceras e diálogos marcantes.",
                situationExample = "Olhar nos olhos por 1 minuto sem desviar, ou partilhar um sonho precioso de vocês.",
                challengeType = "Perguntas emotivas, revelações de sentimentos e toques afetuosos.",
                energyLevel = "✨ Suave e Emocional"
            ),
            ConversationalMood(
                title = "Picante",
                icon = "🔥",
                moodType = MoodType.Sensual,
                description = "Esquentar o clima com provocações, fetiches e prazer",
                experienceDetail = "Atmosfera intensa e sem filtros que explora sedução, atração física, fantasias, preliminares e momentos inesquecíveis.",
                situationExample = "Sussurrar um desejo secreto no ouvido ou realizar uma carícia provocante guiada.",
                challengeType = "Revelações picantes, toques corporais diretos e jogos de provocação.",
                energyLevel = "🔥 Intensa e Provocante"
            ),
            ConversationalMood(
                title = "Aleatório",
                icon = "🎲",
                moodType = MoodType.Polyamory,
                description = "Sorteios imprevisíveis para surpreender vocês a cada rodada",
                experienceDetail = "Deixe a inteligência artificial escolher dinâmicas variadas para surpreender o casal.",
                situationExample = "Um mix surpresa que pode alternar entre gargalhadas, carinhos e revelações.",
                challengeType = "Sorteios da roleta com surpresas integradas.",
                energyLevel = "🌀 Imprevisível e Dinâmica"
            )
        )
    }
    var selectedMoodOption by remember { mutableStateOf(moods[0]) }

    val intensities = remember {
        listOf(
            ConversationalIntensity(
                title = "Leve (Tímido)",
                icon = "🍃",
                levelValue = 1,
                description = "100% confortável, romântico e sem pressão tátil",
                unlockExplain = "Ideal para casais mais tímidos ou início de namoro. Desbloqueia perguntas leves, curiosidades divertidas e conversas afetuosas sem toque corporal direto."
            ),
            ConversationalIntensity(
                title = "Moderado (Clássico)",
                icon = "🌿",
                levelValue = 2,
                description = "Intimidade equilibrada com toques carinhosos leves",
                unlockExplain = "Desbloqueia abraços aconchegantes, carinho nas mãos, olhadas nos olhos e diálogos sinceros de cumplicidade."
            ),
            ConversationalIntensity(
                title = "Intenso (Provocante)",
                icon = "🔥",
                levelValue = 3,
                description = "Atmosfera quente com flertes e sussurros",
                unlockExplain = "Desbloqueia massagens relaxantes, toques guiados, revelações de desejos e sussurros íntimos no ouvido."
            ),
            ConversationalIntensity(
                title = "Muito Íntimo (Ousado)",
                icon = "❤️",
                levelValue = 4,
                description = "Provocações adultas, fantasias e fetiches",
                unlockExplain = "Desbloqueia segredos profundos, revelações de fantasias sexuais e intimidade tátil mais provocante."
            ),
            ConversationalIntensity(
                title = "Sem Limites (Extremo)",
                icon = "👑",
                levelValue = 5,
                description = "Liberdade total sem tabus para quem quer ir longe",
                unlockExplain = "Desbloqueia o nível máximo de ousadia! Desafios picantes diretos, jogos de dominação e experiências sem filtros."
            )
        )
    }
    var selectedIntensityOption by remember { mutableStateOf(intensities[1]) }

    val toneOptions = remember {
        listOf(
            ConversationalTone(
                title = "Clássico / Discreto",
                icon = "🕊️",
                subtitle = "Linguagem Elegante & Poética",
                description = "Perfeito para tímidos, românticos ou casais em início de relação. Palavras doces sem termos explícitos.",
                badgeText = "Tímido & Leve"
            ),
            ConversationalTone(
                title = "Sensual / Provocante",
                icon = "💋",
                subtitle = "Flertes Instigantes & Charme",
                description = "Insinuações sutis, elogios sensuais e carícias no ritmo certo para esquentar o clima.",
                badgeText = "Equilibrado"
            ),
            ConversationalTone(
                title = "Ousado / Sem Filtro",
                icon = "👑",
                subtitle = "Linguagem Adulta & Direta",
                description = "Termos explícitos, quentes e diretos para quem quer desafios picantes e libertadores sem tabus.",
                badgeText = "Extremo / Adulto"
            )
        )
    }
    var selectedToneOption by remember { mutableStateOf(toneOptions[0]) }

    val availableMoods = remember(selectedModeOption) {
        if (selectedModeOption.title == "Família") {
            moods.filter { 
                it.moodType != MoodType.Sensual && 
                it.moodType != MoodType.BDSM && 
                it.moodType != MoodType.Polyamory && 
                it.moodType != MoodType.Romance 
            }
        } else {
            moods
        }
    }

    val availableTones = remember(selectedModeOption, selectedMoodOption) {
        if (selectedModeOption.title == "Família" || selectedMoodOption.moodType != MoodType.Sensual) {
            toneOptions.filter { !it.title.contains("Ousado", ignoreCase = true) }
        } else {
            toneOptions
        }
    }

    val availableIntensities = remember(selectedMoodOption, selectedModeOption) {
        if (selectedMoodOption.moodType != MoodType.Sensual || selectedModeOption.title == "Família") {
            intensities.filter { it.levelValue <= 3 }
        } else {
            intensities
        }
    }

    LaunchedEffect(selectedMoodOption) {
        if (selectedMoodOption.moodType != MoodType.Sensual) {
            if (selectedIntensityOption.levelValue >= 4) {
                selectedIntensityOption = intensities[2]
            }
            if (selectedToneOption.title.contains("Ousado", ignoreCase = true)) {
                selectedToneOption = toneOptions[0]
            }
        }
    }

    LaunchedEffect(selectedModeOption) {
        if (selectedModeOption.title == "Família") {
            if (selectedMoodOption.moodType == MoodType.Sensual || 
                selectedMoodOption.moodType == MoodType.BDSM || 
                selectedMoodOption.moodType == MoodType.Polyamory || 
                selectedMoodOption.moodType == MoodType.Romance) {
                selectedMoodOption = availableMoods.firstOrNull { it.moodType == MoodType.Funny } ?: availableMoods[0]
            }
            if (selectedToneOption.title.contains("Ousado", ignoreCase = true)) {
                selectedToneOption = availableTones[0]
            }
        }
    }

    LaunchedEffect(selectedIntensityOption) {
        if (selectedIntensityOption.levelValue >= 4 && selectedToneOption != toneOptions[2] && selectedModeOption.title != "Família" && selectedMoodOption.moodType == MoodType.Sensual) {
            selectedToneOption = toneOptions[2]
        } else if (selectedIntensityOption.levelValue == 1 && selectedToneOption != toneOptions[0]) {
            selectedToneOption = toneOptions[0]
        }
    }

    val filteredPacks = remember(selectedMoodOption, selectedModeOption) {
        getPacksForMood(selectedMoodOption.moodType, selectedModeOption.title == "Família")
    }
    var selectedPackOption by remember { mutableStateOf(filteredPacks[0]) }

    LaunchedEffect(selectedMoodOption, selectedModeOption) {
        if (filteredPacks.isNotEmpty()) {
            selectedPackOption = filteredPacks[0]
        }
    }

    val isGroupMode = selectedModeOption.sessionMode == SessionMode.GROUP || participantNames.size > 2 || selectedModeOption.title == "Grupo"

    LaunchedEffect(isGroupMode, selectedIntensityOption) {
        if (isGroupMode && selectedIntensityOption.levelValue > 3) {
            selectedIntensityOption = intensities[2]
        }
    }

    var consent1 by remember { mutableStateOf(true) }
    var consent2 by remember { mutableStateOf(true) }
    var consent3 by remember { mutableStateOf(true) }
    var consent4 by remember { mutableStateOf(true) }
    var consent5 by remember { mutableStateOf(true) }

    var lockedMessageToast by remember { mutableStateOf<String?>(null) }

    val companionController = rememberCompanionController(
        initialEmotion = CompanionEmotion.Happy,
        initialMessage = "Boa noite! Vamos preparar uma nova experiência?"
    )

    LaunchedEffect(currentStage, selectedModeOption, selectedMoodOption, selectedIntensityOption, selectedPackOption) {
        when (currentStage) {
            DiscoveryStage.PARTICIPANTS -> {
                companionController.setEmotion(CompanionEmotion.Happy)
                companionController.setMessage("Boa noite! Vamos preparar uma nova experiência?")
            }
            DiscoveryStage.CLIMATE -> {
                companionController.setEmotion(CompanionEmotion.Love)
                companionController.setMessage("${selectedModeOption.title}... Excelente escolha.")
            }
            DiscoveryStage.INTENSITY -> {
                companionController.setEmotion(CompanionEmotion.Love)
                companionController.setMessage("Gostei desse clima...")
            }
            DiscoveryStage.PACK -> {
                companionController.setEmotion(CompanionEmotion.Spicy)
                companionController.setMessage("Parece que hoje promete...")
            }
            DiscoveryStage.CONSENT -> {
                companionController.setEmotion(CompanionEmotion.Thinking)
                companionController.setMessage("Esse baralho costuma render boas histórias.")
            }
            DiscoveryStage.CONCIERGE -> {
                companionController.setEmotion(CompanionEmotion.Party)
                companionController.setMessage("Está quase tudo pronto.")
            }
        }
    }

    val isGroupSelected = selectedModeOption.title != "Casal"
    val selectedMoodColor = when (selectedMoodOption.moodType) {
        MoodType.Romance -> CherryPink
        MoodType.Sensual, MoodType.BDSM -> RichRose
        MoodType.Connect, MoodType.DeepTalk -> Color(0xFF009688)
        MoodType.Funny -> Color(0xFFFF9800)
        else -> GoldAccent
    }

    val showBottomContinueBar = currentStage != DiscoveryStage.CONCIERGE && 
        (currentStage != DiscoveryStage.CONSENT || (consent1 && consent2 && consent3 && consent4 && consent5))

    val bottomBarText = when (currentStage) {
        DiscoveryStage.PARTICIPANTS -> "✓ Modo ${selectedModeOption.title} ativo"
        DiscoveryStage.CLIMATE -> "✓ Clima ${selectedMoodOption.icon} ${selectedMoodOption.title} selecionado"
        DiscoveryStage.INTENSITY -> "✓ Intensidade ${selectedIntensityOption.icon} ${selectedIntensityOption.title} selecionada"
        DiscoveryStage.PACK -> "✓ Pacote ${selectedPackOption.icon} ${selectedPackOption.title} selecionado"
        DiscoveryStage.CONSENT -> "✓ Diretrizes aceitas"
        DiscoveryStage.CONCIERGE -> ""
    }

    val bottomBarSubtext = when (currentStage) {
        DiscoveryStage.PARTICIPANTS -> "${participantNames.size} participantes ativos"
        DiscoveryStage.CLIMATE -> "Linguagem e atmosfera ajustadas para ${selectedMoodOption.title}"
        DiscoveryStage.INTENSITY -> selectedIntensityOption.description
        DiscoveryStage.PACK -> "Duração estimada: ${selectedPackOption.averageTime}"
        DiscoveryStage.CONSENT -> "Tudo pronto para começar!"
        DiscoveryStage.CONCIERGE -> ""
    }

    val onBottomBarClick: () -> Unit = {
        when (currentStage) {
            DiscoveryStage.PARTICIPANTS -> {
                val isCasal = selectedModeOption.title == "Casal"
                val minPlayers = if (selectedModeOption.title == "Grupo" || selectedModeOption.title == "Família") 3 else 2
                if (isCasal && participantNames.size > 2) {
                    lockedMessageToast = "O modo Casal aceita no máximo 2 participantes! Para jogar com mais pessoas, escolha Grupo ou Família."
                } else if (participantNames.size < minPlayers) {
                    lockedMessageToast = "O modo ${selectedModeOption.title} exige no mínimo $minPlayers participantes!"
                } else {
                    com.example.domain.PlatformOrchestrator.activeSessionContext?.let { ctx ->
                        com.example.domain.PlatformOrchestrator.activeSessionContext = ctx.copy(
                            participants = participantNames.toList(),
                            sessionMode = selectedModeOption.sessionMode,
                            humanContext = selectedModeOption.humanContext
                        )
                    }
                    isEditingParticipants = false
                    currentStage = DiscoveryStage.CLIMATE
                }
            }
            DiscoveryStage.CLIMATE -> currentStage = DiscoveryStage.INTENSITY
            DiscoveryStage.INTENSITY -> currentStage = DiscoveryStage.PACK
            DiscoveryStage.PACK -> currentStage = DiscoveryStage.CONSENT
            DiscoveryStage.CONSENT -> currentStage = DiscoveryStage.CONCIERGE
            DiscoveryStage.CONCIERGE -> {}
        }
    }

    // Dynamic background brush mapping per mood
    val dynamicBackgroundBrush = remember(selectedMoodOption) {
        Brush.verticalGradient(
            colors = when (selectedMoodOption.moodType) {
                MoodType.Romance -> listOf(Color(0xFF2C1020), MidnightPurple, Color(0xFF190B1E))
                MoodType.Sensual -> listOf(Color(0xFF380B1E), MidnightPurple, Color(0xFF18030E))
                MoodType.Funny -> listOf(Color(0xFF2E1B05), MidnightPurple, Color(0xFF120B02))
                MoodType.Connect -> listOf(Color(0xFF042023), MidnightPurple, Color(0xFF021113))
                else -> listOf(Color(0xFF261C08), MidnightPurple, Color(0xFF130E03))
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(dynamicBackgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Back arrow & Progress Dots
            val headingTitle = when (currentStage) {
                DiscoveryStage.PARTICIPANTS -> "VERDADE OU DESAFIO"
                DiscoveryStage.CLIMATE -> "Escolha a Atmosfera"
                DiscoveryStage.INTENSITY -> "Até onde vocês gostariam de ir nesta experiência?"
                DiscoveryStage.PACK -> "Escolha o tipo de experiência que vocês desejam viver hoje."
                DiscoveryStage.CONSENT -> "Tudo combinado entre vocês?"
                DiscoveryStage.CONCIERGE -> "Tudo pronto. O ritual vai começar."
            }

            val subheadingText = when (currentStage) {
                DiscoveryStage.PARTICIPANTS -> "Uma nova experiência começa agora. Escolha o modo e os participantes da rodada."
                DiscoveryStage.CLIMATE -> "Sua escolha transforma a iluminação, linguagem e os desafios sorteados no jogo."
                DiscoveryStage.INTENSITY -> "Respeitamos o seu tempo e privacidade. Escolha a profundidade das conexões."
                DiscoveryStage.PACK -> "Baralhos temáticos criados exclusivamente para a sua atmosfera."
                DiscoveryStage.CONSENT -> "Diretrizes de respeito e liberdade para garantir a melhor energia da sessão."
                DiscoveryStage.CONCIERGE -> "Seu Itinerário Emocional Premium está configurado!"
            }

            PremiumHeader(
                currentStage = currentStage,
                onBack = {
                    when (currentStage) {
                        DiscoveryStage.PARTICIPANTS -> onBack()
                        DiscoveryStage.CLIMATE -> currentStage = DiscoveryStage.PARTICIPANTS
                        DiscoveryStage.INTENSITY -> currentStage = DiscoveryStage.CLIMATE
                        DiscoveryStage.PACK -> currentStage = DiscoveryStage.INTENSITY
                        DiscoveryStage.CONSENT -> currentStage = DiscoveryStage.PACK
                        DiscoveryStage.CONCIERGE -> currentStage = DiscoveryStage.CONSENT
                    }
                },
                modeTitle = selectedModeOption.title,
                modeIcon = selectedModeOption.icon,
                modeColor = selectedMoodColor,
                headingTitle = headingTitle,
                subheadingText = subheadingText
            )

            // Barra de Jornada Stepper
            JourneyStepperBar(
                currentStage = currentStage,
                accentColor = selectedMoodColor
            )

            // HUD Superior Permanente
            PermanentCompactHUD(
                modeTitle = selectedModeOption.title,
                modeIcon = selectedModeOption.icon,
                moodTitle = selectedMoodOption.title,
                moodIcon = selectedMoodOption.icon,
                intensityLevel = selectedIntensityOption.levelValue,
                packTitle = selectedPackOption.title,
                packIcon = selectedPackOption.icon
            )

            // Companion Host Narrator
            CompanionHost(controller = companionController)

            // Educational feedback toast on locked items
            AnimatedVisibility(
                visible = lockedMessageToast != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                lockedMessageToast?.let { msg ->
                    Surface(
                        color = Color(0xFF3B1C4A),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, RichRose),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🔒", fontSize = 20.sp)
                                Text(
                                    msg,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            IconButton(
                                onClick = { lockedMessageToast = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Fechar",
                                    tint = Color.White.copy(0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Stage Renderers
            when (currentStage) {
                // ETAPA 1: LOBBY & MODO DE JOGO
                DiscoveryStage.PARTICIPANTS -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Modes 1x2 Grid: Casal and Grupo
                        val mCasal = remember(modes) { modes.first { it.title == "Casal" } }
                        val mGrupo = remember(modes) { modes.first { it.title == "Grupo" } }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Card 1: Casal
                            val isSelectedCasal = selectedModeOption == mCasal
                            PremiumCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(115.dp)
                                    .testTag("mode_casal"),
                                isSelected = isSelectedCasal,
                                selectedColor = selectedMoodColor,
                                onClick = { 
                                    selectedModeOption = mCasal
                                    if (participantNames.size > 2) {
                                        lockedMessageToast = "Atenção: O modo Casal é para até 2 pessoas. Remova participantes para jogar neste modo."
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(mCasal.icon, fontSize = 28.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(mCasal.title, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color.White)
                                    Text(mCasal.description, fontSize = 9.sp, color = SoftText, textAlign = TextAlign.Center, maxLines = 1)
                                }
                            }

                            // Card 2: Grupo
                            val isSelectedGrupo = selectedModeOption == mGrupo
                            PremiumCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(115.dp)
                                    .testTag("mode_grupo"),
                                isSelected = isSelectedGrupo,
                                selectedColor = selectedMoodColor,
                                onClick = { selectedModeOption = mGrupo }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(mGrupo.icon, fontSize = 28.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(mGrupo.title, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color.White)
                                    Text(mGrupo.description, fontSize = 9.sp, color = SoftText, textAlign = TextAlign.Center, maxLines = 1)
                                }
                            }
                        }

                        // Participants Section Card
                        PremiumCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_session_participants_view")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "👥 Jogadores (${participantNames.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )

                                    if (!isEditingParticipants) {
                                        TextButton(
                                            onClick = { isEditingParticipants = true },
                                            modifier = Modifier.testTag("alter_participants_button")
                                        ) {
                                            Text("✏️ Editar", fontSize = 12.sp, color = selectedMoodColor, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(0.08f))

                                if (participantNames.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("👤", fontSize = 28.sp)
                                        Text("Ainda não há ninguém aqui.", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                        Text("Adicione o primeiro participante.", color = SoftText, fontSize = 11.sp)
                                    }
                                }

                                // Players Chips Display
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    participantNames.forEachIndexed { index, name ->
                                        val currentGender = participantGenders[name] ?: if (name.equals("Thiago", true) || name.endsWith("o", true)) "Masculino" else "Feminino"
                                        
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(0.05f))
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = selectedMoodColor.copy(0.2f),
                                                    border = BorderStroke(1.dp, selectedMoodColor)
                                                ) {
                                                    Text(
                                                        text = name.take(1).uppercase(),
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 11.sp,
                                                        color = selectedMoodColor,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }

                                                if (editingParticipantIndex == index) {
                                                    OutlinedTextField(
                                                        value = editingParticipantName,
                                                        onValueChange = { editingParticipantName = it },
                                                        modifier = Modifier.weight(1f),
                                                        singleLine = true,
                                                        textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 13.sp),
                                                        trailingIcon = {
                                                            IconButton(onClick = {
                                                                if (editingParticipantName.isNotBlank()) {
                                                                    val oldName = participantNames[index]
                                                                    val newName = editingParticipantName.trim()
                                                                    participantNames[index] = newName
                                                                    val oldG = participantGenders.remove(oldName) ?: "Feminino"
                                                                    participantGenders[newName] = oldG
                                                                }
                                                                editingParticipantIndex = null
                                                            }) {
                                                                Icon(Icons.Default.Check, contentDescription = "Salvar", tint = selectedMoodColor)
                                                            }
                                                        }
                                                    )
                                                } else {
                                                    Text(
                                                        text = name,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                // Gender Toggles
                                                Surface(
                                                    onClick = { participantGenders[name] = "Masculino" },
                                                    color = if (currentGender == "Masculino") selectedMoodColor.copy(0.35f) else Color.White.copy(0.06f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(0.8.dp, if (currentGender == "Masculino") selectedMoodColor else Color.White.copy(0.15f))
                                                ) {
                                                    Text("👨 Ele", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                                }

                                                Surface(
                                                    onClick = { participantGenders[name] = "Feminino" },
                                                    color = if (currentGender == "Feminino") selectedMoodColor.copy(0.35f) else Color.White.copy(0.06f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(0.8.dp, if (currentGender == "Feminino") selectedMoodColor else Color.White.copy(0.15f))
                                                ) {
                                                    Text("👩 Ela", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                                                }

                                                if (isEditingParticipants) {
                                                    IconButton(
                                                        onClick = {
                                                            editingParticipantIndex = index
                                                            editingParticipantName = name
                                                        },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = Color.White.copy(0.6f), modifier = Modifier.size(16.dp))
                                                    }

                                                    if (participantNames.size > 2) {
                                                        IconButton(
                                                            onClick = {
                                                                participantGenders.remove(name)
                                                                participantNames.removeAt(index)
                                                            },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Delete, contentDescription = "Remover", tint = Color.Red.copy(0.7f), modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Add new participant input
                                if (isEditingParticipants) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = newParticipantName,
                                            onValueChange = { newParticipantName = it },
                                            placeholder = { Text("Nome do novo jogador...", fontSize = 12.sp, color = SoftText) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 13.sp)
                                        )

                                        Button(
                                            onClick = {
                                                if (newParticipantName.isNotBlank()) {
                                                    participantNames.add(newParticipantName.trim())
                                                    newParticipantName = ""
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = selectedMoodColor),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("+ Adicionar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Button(
                                        onClick = { isEditingParticipants = false },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.1f)),
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Concluir Lista de Jogadores", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // ETAPA 2: ESCOLHA A ATMOSFERA (CLIMATE) - GRADE 2x2
                DiscoveryStage.CLIMATE -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Escolha o clima da sua noite (Toque para girar o card e ver detalhes):",
                            fontSize = 12.sp,
                            color = SoftText,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )

                        // Chunk into rows of 2 cards each for 2x2 Instagram-style grid
                        val rows = availableMoods.chunked(2)

                        rows.forEach { rowMoods ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowMoods.forEach { m ->
                                    val isSelected = selectedMoodOption == m
                                    var isFlipped by remember { mutableStateOf(false) }

                                    val cardAccentColor = when (m.moodType) {
                                        MoodType.Funny -> Color(0xFFFF9800)
                                        MoodType.Romance, MoodType.Connect -> CherryPink
                                        MoodType.Sensual, MoodType.BDSM -> RichRose
                                        else -> GoldAccent
                                    }

                                    val rotation by animateFloatAsState(
                                        targetValue = if (isFlipped) 180f else 0f,
                                        animationSpec = tween(400, easing = FastOutSlowInEasing),
                                        label = "CardFlipRotation"
                                    )

                                    PremiumCard(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(175.dp)
                                            .graphicsLayer {
                                                rotationY = rotation
                                                cameraDistance = 12f * density
                                            }
                                            .testTag("mood_${m.title.lowercase()}"),
                                        isSelected = isSelected,
                                        selectedColor = cardAccentColor,
                                        onClick = {
                                            selectedMoodOption = m
                                            isFlipped = !isFlipped
                                        }
                                    ) {
                                        if (rotation <= 90f) {
                                            // Front side content
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                if (isSelected) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = cardAccentColor,
                                                        modifier = Modifier.align(Alignment.TopEnd)
                                                    ) {
                                                        Text(
                                                            text = "✓ ATIVO",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }

                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.SpaceBetween,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.padding(top = 4.dp)
                                                    ) {
                                                        Text(m.icon, fontSize = 36.sp)
                                                        Text(
                                                            text = m.title,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 14.sp,
                                                            color = Color.White,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = m.description,
                                                            fontSize = 10.sp,
                                                            color = SoftText,
                                                            textAlign = TextAlign.Center,
                                                            lineHeight = 13.sp,
                                                            maxLines = 2
                                                        )
                                                    }

                                                    Surface(
                                                        color = Color.White.copy(alpha = 0.08f),
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(0.8.dp, cardAccentColor.copy(alpha = 0.6f)),
                                                        modifier = Modifier.padding(bottom = 2.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text("🔄", fontSize = 10.sp)
                                                            Text("Detalhes", fontSize = 9.sp, color = cardAccentColor, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            // Back side content
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer { rotationY = 180f },
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(
                                                        text = "${m.icon} ${m.title}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = m.energyLevel,
                                                        fontSize = 9.sp,
                                                        color = cardAccentColor,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = m.experienceDetail,
                                                        fontSize = 9.sp,
                                                        color = SoftText,
                                                        lineHeight = 12.sp,
                                                        maxLines = 3
                                                    )
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { isFlipped = false },
                                                        border = BorderStroke(0.8.dp, Color.White.copy(0.2f)),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.weight(1f).height(28.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text("← Voltar", fontSize = 9.sp, color = Color.White)
                                                    }

                                                    Button(
                                                        onClick = {
                                                            selectedMoodOption = m
                                                            isFlipped = false
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = cardAccentColor),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.weight(1.1f).height(28.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text("Ativar ✨", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ETAPA 3: ENERGIA DA EXPERIÊNCIA (INTENSITY)
                DiscoveryStage.INTENSITY -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Dynamic voltage selector bar
                        PremiumEnergySelector(
                            currentLevel = selectedIntensityOption.levelValue,
                            onSelectLevel = { level ->
                                val intensityMatch = intensities.find { it.levelValue == level } ?: intensities[0]
                                if (selectedMoodOption.moodType != MoodType.Sensual && level > 3) {
                                    lockedMessageToast = "🔒 Os Níveis 4 e 5 (Ousado e Extremo) só estão disponíveis na atmosfera Picante!"
                                } else if (isGroupMode && level > 3) {
                                    lockedMessageToast = "🔒 Apenas o Modo Casal possui os níveis 4 e 5 ativados para manter o clima da galera leve e divertido!"
                                } else {
                                    selectedIntensityOption = intensityMatch
                                }
                            },
                            lockedLevelStart = if (selectedMoodOption.moodType != MoodType.Sensual || isGroupMode) 4 else 6,
                            accentColor = selectedMoodColor
                        )

                        // 🗣️ Tom da Linguagem & Estilo de Expressão
                        PremiumCard(
                            modifier = Modifier.fillMaxWidth().testTag("tone_selector_card"),
                            isSelected = true,
                            selectedColor = selectedMoodColor
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text("🗣️", fontSize = 18.sp)
                                        Text(
                                            "Tom da Linguagem & Expressão",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color.White
                                        )
                                    }
                                    PremiumBadge(
                                        text = selectedToneOption.badgeText,
                                        color = selectedMoodColor
                                    )
                                }

                                Text(
                                    "Escolha como o jogo conversará com vocês. Altera a audácia e o estilo das perguntas:",
                                    fontSize = 11.sp,
                                    color = SoftText
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableTones.forEach { tone ->
                                        val isToneSelected = selectedToneOption == tone
                                        Surface(
                                            onClick = { selectedToneOption = tone },
                                            color = if (isToneSelected) selectedMoodColor.copy(alpha = 0.25f) else Color.White.copy(0.05f),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                width = if (isToneSelected) 1.5.dp else 0.8.dp,
                                                color = if (isToneSelected) selectedMoodColor else Color.White.copy(0.15f)
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(tone.icon, fontSize = 20.sp)
                                                Text(
                                                    tone.title,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isToneSelected) Color.White else SoftText,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live preview box showing real-time question transformation
                                val p1 = participantNames.getOrNull(0) ?: "Thiago"
                                val p2 = participantNames.getOrNull(1) ?: "Larissa"
                                val sampleQuestion = when {
                                    selectedIntensityOption.levelValue == 5 && selectedToneOption.title.contains("Ousado") ->
                                        "🔥 EXTREMO & SEM FILTRO: \"$p1, olhe nos olhos da $p2 e confesse sem pudores qual fetiche adulto ou desejo erótico você quer realizar hoje à noite!\""
                                    selectedIntensityOption.levelValue == 5 ->
                                        "👑 NÍVEL 5 (EXTREMO): \"$p1, descreva em detalhes sensoriais o momento de entrega íntima sem barreiras que você deseja viver com a $p2.\""
                                    selectedIntensityOption.levelValue == 4 ->
                                        "🔥 NÍVEL 4 (OUSADO): \"$p1, sussurre bem perto do ouvido da $p2 uma provocação picante e o que ela faz que faz você perder o controle.\""
                                    selectedIntensityOption.levelValue == 3 ->
                                        "🌿 NÍVEL 3 (INTENSO): \"$p1, dê uma massagem suave de 1 minuto nos ombros da $p2 enquanto conta um desejo que você ainda quer realizar com ela.\""
                                    selectedIntensityOption.levelValue == 2 ->
                                        "🍃 NÍVEL 2 (MODERADO): \"$p1, segure as mãos da $p2 por 30 segundos e diga o que ela faz no dia a dia que mais apaixona você.\""
                                    else ->
                                        "🕊️ NÍVEL 1 (LEVE): \"$p1, qual foi a primeira impressão mais carinhosa que você teve da $p2 no início do relacionamento de vocês?\""
                                }

                                Surface(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.8.dp, selectedMoodColor.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "👁️ PRÉVIA DA LINGUAGEM EM TEMPO REAL:",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = selectedMoodColor
                                        )
                                        Text(
                                            sampleQuestion,
                                            fontSize = 11.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }

                        val intensityRows = availableIntensities.chunked(2)
                        intensityRows.forEach { rowIntensities ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowIntensities.forEach { intensity ->
                                    val isLocked = isGroupMode && intensity.levelValue > 3
                                    val isSelected = selectedIntensityOption == intensity
                                    var isFlipped by remember { mutableStateOf(false) }

                                    val levelColor = when (intensity.levelValue) {
                                        1 -> Color(0xFF81C784)
                                        2 -> Color(0xFF4FC3F7)
                                        3 -> Color(0xFFFFB74D)
                                        4 -> Color(0xFFFF7043)
                                        else -> Color(0xFFE91E63)
                                    }

                                    val rotation by animateFloatAsState(
                                        targetValue = if (isFlipped) 180f else 0f,
                                        animationSpec = tween(400, easing = FastOutSlowInEasing),
                                        label = "IntensityFlip"
                                    )

                                    PremiumCard(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(175.dp)
                                            .graphicsLayer {
                                                rotationY = rotation
                                                cameraDistance = 12f * density
                                            }
                                            .testTag("intensity_level_${intensity.levelValue}"),
                                        isSelected = isSelected && !isLocked,
                                        selectedColor = selectedMoodColor,
                                        onClick = {
                                            if (isLocked) {
                                                lockedMessageToast = "🔒 Apenas o Modo Casal possui os níveis 4 e 5 ativados para manter o clima da galera leve e divertido!"
                                            } else {
                                                selectedIntensityOption = intensity
                                                isFlipped = !isFlipped
                                            }
                                        }
                                    ) {
                                        if (rotation <= 90f) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                if (isSelected && !isLocked) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = selectedMoodColor,
                                                        modifier = Modifier.align(Alignment.TopEnd)
                                                    ) {
                                                        Text(
                                                            text = "✓ ATIVO",
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }

                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.SpaceBetween,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    ) {
                                                        Text(if (isLocked) "🔒" else intensity.icon, fontSize = 32.sp)
                                                        Text(
                                                            text = "Nível ${intensity.levelValue}: ${intensity.title}",
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 13.sp,
                                                            color = if (isLocked) Color.White.copy(0.4f) else Color.White,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (isLocked) "Restrito ao Modo Casal" else intensity.description,
                                                            fontSize = 10.sp,
                                                            color = if (isLocked) Color.White.copy(0.3f) else SoftText,
                                                            textAlign = TextAlign.Center,
                                                            lineHeight = 13.sp,
                                                            maxLines = 2
                                                        )
                                                    }

                                                    if (!isLocked) {
                                                        Surface(
                                                            color = Color.White.copy(alpha = 0.08f),
                                                            shape = RoundedCornerShape(12.dp),
                                                            border = BorderStroke(0.8.dp, selectedMoodColor.copy(alpha = 0.5f)),
                                                            modifier = Modifier.padding(bottom = 2.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Text("🔄", fontSize = 10.sp)
                                                                Text("O Que Libera", fontSize = 9.sp, color = selectedMoodColor, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "🔒 Bloqueado no Grupo",
                                                            fontSize = 9.sp,
                                                            color = Color.White.copy(0.3f),
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(bottom = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer { rotationY = 180f },
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Text(
                                                        text = "⚡ Nível ${intensity.levelValue}: ${intensity.title}",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = levelColor,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "🔓 O que este nível libera:",
                                                        fontSize = 9.sp,
                                                        color = selectedMoodColor,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = intensity.unlockExplain,
                                                        fontSize = 9.sp,
                                                        color = SoftText,
                                                        lineHeight = 12.sp,
                                                        maxLines = 3
                                                    )
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { isFlipped = false },
                                                        border = BorderStroke(0.8.dp, Color.White.copy(0.2f)),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.weight(1f).height(28.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text("← Voltar", fontSize = 9.sp, color = Color.White)
                                                    }

                                                    Button(
                                                        onClick = {
                                                            selectedIntensityOption = intensity
                                                            isFlipped = false
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = selectedMoodColor),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.weight(1.1f).height(28.dp),
                                                        contentPadding = PaddingValues(0.dp)
                                                    ) {
                                                        Text("Ativar ✨", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (rowIntensities.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // ETAPA 4: ESCOLHA DOS DECKS (PACK)
                DiscoveryStage.PACK -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (filteredPacks.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("🃏", fontSize = 42.sp)
                                Text(
                                    "Escolha uma experiência para continuar.",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val recommendedPack = filteredPacks.first()

                            // Featured Deck Card (Recommended)
                            Text(
                                text = "⭐ BARALHO RECOMENDADO DA ATMOSFERA",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = GoldAccent,
                                letterSpacing = 0.5.sp
                            )

                            val isRecommendedSelected = selectedPackOption == recommendedPack
                            PremiumCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .testTag("pack_card_recommended"),
                                isSelected = isRecommendedSelected,
                                selectedColor = selectedMoodColor,
                                onClick = { selectedPackOption = recommendedPack }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PremiumBadge(text = "Recomendado ✨", color = GoldAccent)
                                        if (isRecommendedSelected) {
                                            PremiumBadge(text = "SELECIONADO", color = selectedMoodColor)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(recommendedPack.icon, fontSize = 34.sp)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(recommendedPack.title, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color.White)
                                            Text(recommendedPack.description, fontSize = 11.sp, color = SoftText, maxLines = 2, lineHeight = 14.sp)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("🃏 ~${recommendedPack.cardCount} cartas", fontSize = 10.sp, color = Color.White.copy(0.8f))
                                        Text("⏱️ ${recommendedPack.averageTime}", fontSize = 10.sp, color = selectedMoodColor, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Feed de Opções em Grade 2 Colunas
                            val otherPacks = if (filteredPacks.size > 1) filteredPacks.drop(1) else filteredPacks
                            if (otherPacks.isNotEmpty()) {
                                Text(
                                    text = "🃏 FEED DE BARALHOS DISPONÍVEIS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )

                                val packRows = otherPacks.chunked(2)
                                packRows.forEach { rowPacks ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowPacks.forEach { pack ->
                                            val isSelected = selectedPackOption == pack
                                            PremiumCard(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(160.dp)
                                                    .testTag("pack_card_${filteredPacks.indexOf(pack)}"),
                                                isSelected = isSelected,
                                                selectedColor = selectedMoodColor,
                                                onClick = { selectedPackOption = pack }
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.SpaceBetween,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(pack.icon, fontSize = 28.sp)
                                                        if (isSelected) {
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = selectedMoodColor
                                                            ) {
                                                                Text(
                                                                    text = "✓ ATIVO",
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = Color.White,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = pack.title,
                                                            fontWeight = FontWeight.Black,
                                                            fontSize = 13.sp,
                                                            color = Color.White,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = pack.description,
                                                            fontSize = 10.sp,
                                                            color = SoftText,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 2,
                                                            lineHeight = 13.sp
                                                        )
                                                    }

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("⏱️ ${pack.averageTime}", fontSize = 9.sp, color = SoftText)
                                                        Text("🃏 ${pack.cardCount}", fontSize = 9.sp, color = selectedMoodColor, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                        if (rowPacks.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ETAPA 5: CONTRATO DE CONSENTIMENTO
                DiscoveryStage.CONSENT -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PremiumCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("consent_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("🛡️", fontSize = 24.sp)
                                    Text(
                                        text = "Diretrizes de Respeito Mútuo",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color.White
                                    )
                                }

                                HorizontalDivider(color = Color.White.copy(0.08f))

                                // Checkbox 1
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { consent1 = !consent1 },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Checkbox(
                                        checked = consent1,
                                        onCheckedChange = { consent1 = it },
                                        colors = CheckboxDefaults.colors(checkedColor = selectedMoodColor)
                                    )
                                    Text("Podemos pular qualquer desafio sem julgamentos.", fontSize = 12.sp, color = Color.White.copy(0.9f))
                                }

                                // Checkbox 2
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { consent2 = !consent2 },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Checkbox(
                                        checked = consent2,
                                        onCheckedChange = { consent2 = it },
                                        colors = CheckboxDefaults.colors(checkedColor = selectedMoodColor)
                                    )
                                    Text("Nenhuma atividade é obrigatória para nenhum participante.", fontSize = 12.sp, color = Color.White.copy(0.9f))
                                }

                                // Checkbox 3
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { consent3 = !consent3 },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Checkbox(
                                        checked = consent3,
                                        onCheckedChange = { consent3 = it },
                                        colors = CheckboxDefaults.colors(checkedColor = selectedMoodColor)
                                    )
                                    Text("Ambos podem interromper a experiência a qualquer momento.", fontSize = 12.sp, color = Color.White.copy(0.9f))
                                }

                                // Checkbox 4
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { consent4 = !consent4 },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Checkbox(
                                        checked = consent4,
                                        onCheckedChange = { consent4 = it },
                                        colors = CheckboxDefaults.colors(checkedColor = selectedMoodColor)
                                    )
                                    Text("O respeito e escuta vêm sempre em primeiro lugar.", fontSize = 12.sp, color = Color.White.copy(0.9f))
                                }

                                // Checkbox 5
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { consent5 = !consent5 },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Checkbox(
                                        checked = consent5,
                                        onCheckedChange = { consent5 = it },
                                        colors = CheckboxDefaults.colors(checkedColor = selectedMoodColor)
                                    )
                                    Text("A experiência será adaptada automaticamente aos limites.", fontSize = 12.sp, color = Color.White.copy(0.9f))
                                }
                            }
                        }
                    }
                }

                // ETAPA 6: RESUMO DA JORNADA & RITUAL DE INÍCIO
                DiscoveryStage.CONCIERGE -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "✨ RESUMO DA SUA JORNADA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = GoldAccent,
                            letterSpacing = 1.sp
                        )

                        // 2x2 Feed Grid of Selected Items
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Card 1: Baralho
                            PremiumCard(
                                modifier = Modifier.weight(1f).height(120.dp),
                                isSelected = true,
                                selectedColor = selectedMoodColor
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("📦 BARALHO", fontSize = 8.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Text(selectedPackOption.icon, fontSize = 18.sp)
                                    }
                                    Text(
                                        text = selectedPackOption.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "⏱️ ${selectedPackOption.averageTime} • ~${selectedPackOption.cardCount} cartas",
                                        fontSize = 9.sp,
                                        color = selectedMoodColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Card 2: Atmosfera / Clima
                            PremiumCard(
                                modifier = Modifier.weight(1f).height(120.dp),
                                isSelected = true,
                                selectedColor = selectedMoodColor
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("🌤️ ATMOSFERA", fontSize = 8.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Text(selectedMoodOption.icon, fontSize = 18.sp)
                                    }
                                    Text(
                                        text = selectedMoodOption.title,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = selectedMoodOption.energyLevel,
                                        fontSize = 9.sp,
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Card 3: Energia / Nível
                            PremiumCard(
                                modifier = Modifier.weight(1f).height(120.dp),
                                isSelected = true,
                                selectedColor = selectedMoodColor
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("⚡ ENERGIA", fontSize = 8.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Text(selectedIntensityOption.icon, fontSize = 18.sp)
                                    }
                                    Text(
                                        text = "Nível ${selectedIntensityOption.levelValue}: ${selectedIntensityOption.title}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Linguagem Adaptada ✓",
                                        fontSize = 9.sp,
                                        color = selectedMoodColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Card 4: Jogadores & Diretrizes
                            PremiumCard(
                                modifier = Modifier.weight(1f).height(120.dp),
                                isSelected = true,
                                selectedColor = GoldAccent
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("👥 JOGADORES", fontSize = 8.sp, color = SoftText, fontWeight = FontWeight.Bold)
                                        Text("🤝", fontSize = 18.sp)
                                    }
                                    Text(
                                        text = participantNames.joinToString(", "),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Diretrizes 100% Aceitas",
                                        fontSize = 9.sp,
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Start Ritual CTA Button
                        Button(
                            onClick = {
                                com.example.ui.gameengine.ContentDirectorAI.resetDirector()
                                com.example.ui.gameengine.ExperiencePackManager.syncActivePacks(listOf(selectedPackOption.title))

                                val playerConfigs = participantNames.mapIndexed { idx, name ->
                                    val g = participantGenders[name] ?: if (name.equals("Thiago", true) || name.endsWith("o", true)) "Masculino" else "Feminino"
                                    com.example.ui.gameengine.PlayerConfig(
                                        id = (idx + 1).toString(),
                                        name = name,
                                        nickname = name,
                                        gender = g,
                                        avatarColor = if (idx % 2 == 0) "#FF4081" else "#00E5FF"
                                    )
                                }

                                val gameConfig = com.example.ui.gameengine.GameSessionConfig(
                                    players = playerConfigs,
                                    playerOrder = playerConfigs.map { it.id },
                                    whoStarts = playerConfigs.firstOrNull()?.id ?: "1",
                                    rounds = 10,
                                    timeLimitSeconds = 45,
                                    gameplayMode = if (isGroupSelected) com.example.ui.gameengine.GameplayMode.CASUAL else com.example.ui.gameengine.GameplayMode.CASAL,
                                    sessionProfile = "${selectedMoodOption.title} (${selectedToneOption.title})",
                                    baseIntensity = selectedIntensityOption.levelValue,
                                    activePackIds = listOf(selectedPackOption.title)
                                )

                                com.example.ui.gameengine.SessionConstitution.activeSession = com.example.ui.gameengine.GameSession(
                                    gameId = "blueprint_game_id",
                                    config = gameConfig,
                                    currentRound = 1,
                                    activeTurnIndex = 0
                                )

                                val sessionContext = SessionContext(
                                    sessionMode = selectedModeOption.sessionMode,
                                    humanContext = selectedModeOption.humanContext,
                                    participants = participantNames.toList(),
                                    relationshipContext = "${selectedModeOption.title} (${selectedToneOption.title})",
                                    privacyLevel = if (isGroupSelected) SessionPrivacy.PARTY_PUBLIC else SessionPrivacy.COUPLE_ONLY,
                                    estimatedDuration = selectedPackOption.averageTime.replace(" min", "").trim().toIntOrNull() ?: 30,
                                    activeExperienceMode = "${selectedMoodOption.title} (${selectedToneOption.title})",
                                    intensity = selectedIntensityOption.levelValue
                                )

                                val blueprint = PlatformOrchestrator.orchestrate(
                                    sessionContext = sessionContext,
                                    relationshipState = RelationshipState.Stable,
                                    history = emptyList(),
                                    dna = CoupleExperienceDNA(80f, 80f, 0.8f, 0.8f, 0.8f, 0.8f, 80f)
                                )

                                onStartExperience(blueprint)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .testTag("connect_now_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = selectedMoodColor),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                Text(
                                    text = "🚀 INICIAR JOGO AGORA",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(110.dp))
        }

        // Floating Bottom Continue Bar
        AnimatedVisibility(
            visible = showBottomContinueBar,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PremiumBottomBar(
                text = bottomBarText,
                subtext = bottomBarSubtext,
                onClick = onBottomBarClick,
                accentColor = selectedMoodColor
            )
        }
    }
}
