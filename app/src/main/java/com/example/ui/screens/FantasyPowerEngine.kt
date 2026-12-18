package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoupleGame
import com.example.data.model.Participant
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ============================================================================
// FANTASIA & PODER REGISTRY & MODELS
// ============================================================================

data class FantasyScenario(
    val title: String,
    val baseDescription: String,
    val iconEmoji: String,
    val atmosphereSnippet: List<String>
)

object FantasyUniverseData {
    // Extensive list of premium scenario concepts
    val scenarios = listOf(
        FantasyScenario(
            title = "Desconhecidos no Bar",
            baseDescription = "Vozes abafadas de fundo, copos tinindo. Vocês sentam lado a lado e trocam um olhar magnético. Estão prestes a iniciar uma conversa como se fosse a primeiríssima vez.",
            iconEmoji = "🍷",
            atmosphereSnippet = listOf(
                "O barman limpa um copo ao longe. O perfume cítrico embriaga o ar.",
                "A luz indireta do balcão reflete sutilmente no contorno dos seus ombros.",
                "Uma risada irrompe no outro canto da sala, mas vossos olhares ignoram todo o resto."
            )
        ),
        FantasyScenario(
            title = "Chefe & Funcionário",
            baseDescription = "A mesa do escritório particular está cheia de relatórios. A sós para debater uma 'pauta urgente' de carreira e limites profissionais após o expediente.",
            iconEmoji = "💼",
            atmosphereSnippet = listOf(
                "O silêncio do escritório vazio à noite é quase ensurdecedor.",
                "O ar condicionado sussurra nas sombras. A folha do documento balança de leve.",
                "Passos abafados no corredor pararam. O controle total agora está nesta sala."
            )
        ),
        FantasyScenario(
            title = "Massagista Particular",
            baseDescription = "Deitado para acalmar a musculatura tensionada. O aroma relaxante de lavanda e o som de chuva fina se misturam à expectativa de toques localizados.",
            iconEmoji = "🧴",
            atmosphereSnippet = listOf(
                "O creme desliza morno entre os dedos experientes e a pele macia.",
                "Cada pressão tátil prolongada parece afundar as barreiras do corpo.",
                "A respiração se unifica ao ritmo cadenciado e terno das carícias."
            )
        ),
        FantasyScenario(
            title = "Casal Proibido",
            baseDescription = "Em uma recepção solene cheia de olhares espiando por todos os lados. Seus dedos se tocam secretamente por baixo da toalha de mesa de renda.",
            iconEmoji = "🤫",
            atmosphereSnippet = listOf(
                "Conversas casuais e aplausos enchem a grande mesa de jantar.",
                "Qualquer deslize na postura denunciará a corrente elétrica que corre por baixo.",
                "O par de olhos no final do salão parece desconfiar, injetando adrenalina pura."
            )
        ),
        FantasyScenario(
            title = "Festa Privada no Camarim",
            baseDescription = "Escondidos no reservado VIP de um festival agitado. Paredes escuras de veludo cortando a batida pesada que range nos subwoofers fora da porta.",
            iconEmoji = "🎸",
            atmosphereSnippet = listOf(
                "Luzes estroboscópicas roxas filtram sob a fresta de entrada.",
                "A fumaça cênica de gelo seco cria uma névoa densa e irresistível.",
                "Com as respirações aquecidas pelo som, a proximidade é a única lei."
            )
        ),
        FantasyScenario(
            title = "Influencer & Fã VIP",
            baseDescription = "Após o show ao vivo terminar, um encontro exclusivo de bastidores reservado apenas para responder perguntas muito íntimas do fã clube oficial.",
            iconEmoji = "📸",
            atmosphereSnippet = listOf(
                "O flash da câmera desligada reflete nos acessórios brilhantes.",
                "A sensação de estar perto do seu ídolo reduz a distância ética a pó.",
                "Um sussurro de privilégio exclusivo preenche o espaço silencioso."
            )
        ),
        FantasyScenario(
            title = "Médico & Paciente",
            baseDescription = "Uma consulta clínica particular sobre batimentos cardíacos acelerados. O jaleco branco contrasta com a temperatura em elevação na sala de exames.",
            iconEmoji = "🩺",
            atmosphereSnippet = listOf(
                "O estetoscópio está frio, mas a pele sob ele queima rapidamente.",
                "O ritmo cardíaco medido no pulso revela a verdade sem dizer uma palavra.",
                "A prescrição prescrita exige toque frequente e respiração conectada."
            )
        ),
        FantasyScenario(
            title = "Policial & Motorista Fora da Lei",
            baseDescription = "Parado na acostamento da estrada deserta à luz de giroscópios azuis e vermelhos. É hora de decidir se haverá multa rigorosa ou um acordo travesso.",
            iconEmoji = "🚨",
            atmosphereSnippet = listOf(
                "O giro dos faróis joga raios de luz dramáticos no painel do carro.",
                "A lanterna tática foca nos lábios entreabertos num silêncio tenso.",
                "Ser apreendido nunca pareceu uma consequência tão provocante e desejada."
            )
        ),
        FantasyScenario(
            title = "Estranhos no Elevador",
            baseDescription = "O elevador de metal escovado para repentinamente entre dois andares. Uma pane total nas luzes deixa apenas a iluminação de emergência âmbar ativa.",
            iconEmoji = "🛗",
            atmosphereSnippet = listOf(
                "O espaço reduzido obriga os corpos a partilharem a respiração.",
                "O calor do metal reflete a temperatura que sobe a cada solavanco suave.",
                "Sem rumo ou saída, as formalidades caem por terra com o passar dos segundos."
            )
        ),
        FantasyScenario(
            title = "Reencontro Casual no Hotel",
            baseDescription = "Dois ex-amantes se cruzam inesperadamente na sacada aberta da recepção do hotel em uma noite quente de verão. Muitas memórias do passado à solta.",
            iconEmoji = "🏨",
            atmosphereSnippet = listOf(
                "A brisa costeira balança levemente as palmeiras decorativas.",
                "A lembrança vívida de toques passados assombra cada troca de olhares.",
                "O copo de espumante nas mãos transpira sob o suspense do toque."
            )
        ),
        FantasyScenario(
            title = "Rivalidade Sexual de Negócios",
            baseDescription = "Dois competidores ferozes travam uma batalha silenciosa de controle na sala de reuniões. Quem ceder primeiro às regras de sedução perde o negócio lendário.",
            iconEmoji = "⚔️",
            atmosphereSnippet = listOf(
                "A postura formal de ternos luxuosos esconde o desespero por proximidade.",
                "As falas profissionais ganham duplo sentido ardente à queima-roupa.",
                "A mesa de jacarandá serve tanto de abrigo quanto de palco de provocação."
            )
        ),
        FantasyScenario(
            title = "Dominante & Submisso",
            baseDescription = "O espaço de repouso definitivo. Toques lúdicos controlados por regras restritas. Um dita o tom e a direção, o outro acolhe com volúpia o mistério.",
            iconEmoji = "👑",
            atmosphereSnippet = listOf(
                "Vendas prontas e contatos sensoriais de tirar o fôlego.",
                "Silêncio absoluto quebrado apenas pelo estalar suave dos comandos táteis.",
                "A entrega irrestrita eleva a vibração do ambiente a níveis absolutos."
            )
        )
    )

    // Dynamic Role sets based on player count
    val roleTemplates = mapOf(
        2 to listOf("Dominante 👑", "Submisso 🎭"),
        3 to listOf("Dominante 👑", "Submisso 🎭", "Observador/Instigador 👀"),
        4 to listOf("Mentor Dominante 👑", "Alvo Principal ❤️", "Dupla Provocativa 🥂", "Cúmplice Oculto 🕵️"),
        5 to listOf("Líder de Jogo 👑", "Par Ousado 1 🌶️", "Par Ousado 2 🔥", "Observador Crítico 👁️", "Árbitro de Consequências ⚖️"),
        6 to listOf("Diretor Cênico 👑", "Ator Protagonista 🎭", "Co-Protagonista ❤️", "Juiz de Consequências ⚖️", "Espectador Ativo 🍿", "Guardião de Regras 🛡️")
    )

    // Restrictive Rules depending on Active Level
    val rulesByLevel = mapOf(
        1 to listOf(
            "Não pode rir de jeito nenhum. Quem rir primeiro perde.",
            "Devem manter contato visual ininterrupto a cada diálogo.",
            "Proibido usar gírias ou palavras modernas.",
            "Responder às perguntas imitando um sotaque charmoso."
        ),
        2 to listOf(
            "Falar apenas sussurrando bem rente ao ouvido.",
            "Proibido cometer toques físicos diretos até o comando do moderador.",
            "Mantenham-se a exatamente 5 centímetros de distância de rostos.",
            "Apenas respostas sim ou não podem ser ditas com piscadelas."
        ),
        3 to listOf(
            "Quem domina só pode se comunicar através de ordens curtas.",
            "O submisso deve fechar os olhos de forma constante durando o diálogo.",
            "Proibido beijar os lábios. Apenas toques no pescoço e queixo.",
            "Fiquem com as mãos dadas firmemente sem soltá-las por 1 minuto."
        ),
        4 to listOf(
            "Retirar uma peça acessória de roupa para continuar o diálogo.",
            "Cada resposta deve vir acompanhada de um toque lento na perna do outro.",
            "O alvo deve deitar a cabeça no colo de quem domina e olhar para cima.",
            "O provocador dita com os dentes uma instrução tátil sensual para o alvo."
        ),
        5 to listOf(
            "Ficar com as mãos unidas confortavelmente como se estivesse amarrado.",
            "Toques de corpo inteiro permitidos apenas sob ordens estritas do líder.",
            "Quem provocar deve soprar a nuca e morder levemente o lobo de orelha de quem resiste.",
            "Realizar striptease parcial lúdico imediato de 2 itens de roupa."
        )
    )

    // Dynamic interactive consequences
    val consequences = listOf(
        "Tirar uma peça secundária de roupa (relógio, anel, meias, casaco).",
        "Pagar prenda quente rápida: dar um beijo molhado de 10 segundos no pescoço do líder.",
        "Beber um gole generoso de sua dose favorita.",
        "Sofrer cócegas leves e risonhas na cintura feitas por outro jogador por 15 segundos.",
        "Deixar que o parceiro faça um desenho temporário com os lábios no seu colo.",
        "Revelar o segredo mais bem guardado sobre seus pensamentos mais quentes nas últimas 48 horas.",
        "Fazer uma rápida declaração poética extremamente melosa e embaraçosa imitando um poeta francês de época."
    )
}

// ============================================================================
// MAIN COMPOSABLE ENGINE FOR "FANTASIA & PODER"
// ============================================================================

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FantasyPowerGameScreen(
    game: CoupleGame,
    themeColor: Color,
    themeBrush: Brush,
    onAdvanceGameProgress: (String, Int) -> Unit,
    onAddXp: (Int) -> Unit,
    onSetSuccessMessage: (String) -> Unit,
    userProfile: UserProfile? = null,
    partnerProfile: UserProfile? = null,
    session: com.example.ui.gameengine.GameSession? = null,
    onFinishGame: ((com.example.ui.gameengine.GameStats) -> Unit)? = null
) {
    val coroutineScope = rememberCoroutineScope()

    // -------------------------------------------------------------
    // ENGINE STATE ENGINE
    // -------------------------------------------------------------
    var currentScreen by remember { mutableStateOf(if (session != null) "play" else "setup") } // "setup", "play", "summary"
    var setupStep by remember { mutableStateOf("players_config") } // "players_config", "vibe_config"

    // Multi-player storage (Modo Grupo)
    val localParticipants = remember {
        val list = androidx.compose.runtime.mutableStateListOf<Participant>()
        val sovereign = com.example.domain.PlatformOrchestrator.activeSessionContext
        if (sovereign != null) {
            sovereign.participants.forEachIndexed { idx, name ->
                list.add(Participant((idx + 1).toString(), name, if (idx % 2 == 0) "#FF4081" else "#00E5FF", "Masculino", "Jogador"))
            }
        } else if (session != null) {
            session.config.players.forEach { p ->
                list.add(Participant(p.id, p.nickname, p.avatarColor, p.gender, p.coupleId ?: "Jogador"))
            }
        } else {
            val p1Name = "Lucas"
            val p2Name = "Amanda"
            list.add(Participant("1", p1Name, "#FF4081", "Masculino", "Jogador"))
            list.add(Participant("2", p2Name, "#00E5FF", "Feminino", "Jogador"))
        }
        list
    }

    var inputParticipantName by remember { mutableStateOf("") }
    var selectedPlayerColorIndex by remember { mutableIntStateOf(2) }
    val avatarColors = listOf("#FF4081", "#00E5FF", "#FFB300", "#9C27B0", "#00E676", "#FF5722", "#E91E63", "#3F51B5")

    // Active configuration
    var selectedLevelIndex by remember { mutableIntStateOf(3) } // 1 to 5 levels of progressive tension
    
    LaunchedEffect(session?.intensityState?.level) {
        session?.intensityState?.level?.let {
            selectedLevelIndex = it
        }
    }
    
    var secretModeActive by remember { mutableStateOf(false) } // Modo Segredo: suspense!

    // Safeword system
    var showSafewordDialog by remember { mutableStateOf(false) }

    // Active round variables
    var activeScenario by remember { mutableStateOf<FantasyScenario?>(null) }
    val assignedRoles = remember { mutableStateMapOf<String, String>() } // ParticipantID to Role
    var activeRule by remember { mutableStateOf("") }
    var activeConsequence by remember { mutableStateOf("") }
    var aiAtmosphereText by remember { mutableStateOf("") }
    
    // Timer state for active enactment
    var timerSecondsRemaining by remember { mutableIntStateOf(120) }
    var isTimerActive by remember { mutableStateOf(false) }

    // Scoring statistics for session
    val playerSuccessCount = remember { mutableStateMapOf<String, Int>() }
    val playerForfeitsCount = remember { mutableStateMapOf<String, Int>() }
    var elapsedRoundsInSession by remember { mutableIntStateOf(0) }

    // Dopamine score points accumulated this round
    var currentXpBounty by remember { mutableIntStateOf(40) }
    var displayXpPopup by remember { mutableStateOf(false) }

    // Dynamic procedural narration generator ("IA de Cenários")
    fun rollTheatricalScenario() {
        // 1. Roll Scenario
        val pool = FantasyUniverseData.scenarios
        val scene = pool.random()
        activeScenario = scene

        // 2. Assign Roles dynamically based on headcount
        assignedRoles.clear()
        val numPlayers = localParticipants.size
        // Fetch matching role templates (coerce level)
        val templateKey = if (numPlayers >= 6) 6 else if (numPlayers >= 5) 5 else if (numPlayers >= 4) 4 else if (numPlayers >= 3) 3 else 2
        val rolesPool = FantasyUniverseData.roleTemplates[templateKey]?.shuffled() ?: listOf("Líder", "Alvo")
        
        localParticipants.forEachIndexed { idx, p ->
            val role = rolesPool.getOrNull(idx % rolesPool.size) ?: "Ator"
            assignedRoles[p.id] = role
        }

        // 3. Select active Rule & Consequence based on active level
        val rulesPool = FantasyUniverseData.rulesByLevel[selectedLevelIndex] ?: listOf("Cochichar no ouvido somente.")
        activeRule = rulesPool.random()
        activeConsequence = FantasyUniverseData.consequences.random()

        // 4. Generate Procedural Sound/Narrative Atmosphere (Simulating AI Engine)
        val randomSnippet1 = scene.atmosphereSnippet.random()
        val intensityTerm = when (selectedLevelIndex) {
            1 -> "Leve & Divertida"
            2 -> "Flertante & Sutil"
            3 -> "Tensa & Controladora"
            4 -> "Provocativa & Corporal"
            else -> "Extremamente Perversa e Dominadora"
        }
        aiAtmosphereText = "✨ [IA Atmosfera $intensityTerm]: $randomSnippet1 Siga o fluxo desse universo lúdico interpretando vossos papéis. O ambiente brilha sob uma fumaça de mistério."

        // Reset timer dynamically based on prompt text duration or default level timer
        val defaultTimer = if (selectedLevelIndex >= 4) 150 else 120
        val fullScenarioText = "${scene.title} $aiAtmosphereText $activeRule"
        timerSecondsRemaining = com.example.ui.gameengine.parseChallengeDurationSeconds(fullScenarioText, defaultTimer)
        isTimerActive = false
        elapsedRoundsInSession++
        
        // Intensity scaling bounty
        currentXpBounty = 30 + (selectedLevelIndex * 15) + (if (secretModeActive) 20 else 0)
    }

    // Timer countdown coroutine
    LaunchedEffect(isTimerActive) {
        if (isTimerActive) {
            while (timerSecondsRemaining > 0) {
                delay(1000)
                timerSecondsRemaining--
            }
            isTimerActive = false
        }
    }

    // Dopamine Pulsing setup glow
    val infiniteTransition = rememberInfiniteTransition(label = "Neon_Atmo")
    val ambientBorderAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulsing_Border"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F071D), Color(0xFF07020E))
                )
            )
            .border(
                BorderStroke(
                    1.5.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFE040FB).copy(alpha = ambientBorderAlpha),
                            Color(0xFF673AB7).copy(alpha = 0.4f)
                        )
                    )
                ),
                RoundedCornerShape(24.dp)
            )
            .padding(16.dp)
    ) {
        // UPPER BRAND BAR & ACTIVE STATE INDICATORS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentScreen != "setup") {
                IconButton(
                    onClick = { 
                        if (onFinishGame != null) {
                            onFinishGame.invoke(com.example.ui.gameengine.GameStats())
                        } else {
                            currentScreen = "setup" 
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "🎭 FANTASIA & PODER",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (currentScreen == "play") {
                    Badge(containerColor = Color(0x2eff0055)) {
                        Text(
                            text = "🌡️ NÍV $selectedLevelIndex",
                            color = Color(0xffff2d55),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // SAFEWORD ACTION BUTTON
            IconButton(
                onClick = { showSafewordDialog = true },
                modifier = Modifier.testTag("safeword_trigger_fantasy")
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Safeword",
                    tint = Color(0xFFFF5252)
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(0.06f), modifier = Modifier.padding(bottom = 12.dp))

        // DOCK NAVIGATION CONTENT
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(250))
            },
            label = "Screen_Transition"
        ) { screenState ->
            when (screenState) {
                "setup" -> {
                    // ==========================================
                    // 1. SETUP STAGE - MULTIPLAYER REGISTRY
                    // ==========================================
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (setupStep) {
                            "players_config" -> {
                                val sovereign = com.example.domain.PlatformOrchestrator.activeSessionContext
                                if (sovereign != null) {
                                    val isCoupleSession = sovereign.humanContext == com.example.domain.HumanContext.LOCAL_COUPLE || 
                                                          sovereign.humanContext == com.example.domain.HumanContext.REMOTE_COUPLE ||
                                                          sovereign.relationshipContext == "Casal" ||
                                                          sovereign.participants.size == 2
                                    if (isCoupleSession) {
                                        var isEditingNames by remember { mutableStateOf(false) }
                                        var partner1Name by remember { mutableStateOf(sovereign.participants.getOrNull(0) ?: "Lucas") }
                                        var partner2Name by remember { mutableStateOf(sovereign.participants.getOrNull(1) ?: "Amanda") }

                                        if (!isEditingNames) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text(
                                                    text = "Participantes desta partida:",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceEvenly
                                                ) {
                                                    Card(
                                                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                                                        border = BorderStroke(1.dp, RichRose.copy(0.3f)),
                                                        modifier = Modifier.weight(1f).padding(4.dp)
                                                    ) {
                                                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("❤️", fontSize = 24.sp)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(partner1Name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                                        }
                                                    }
                                                    Card(
                                                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                                                        border = BorderStroke(1.dp, RichRose.copy(0.3f)),
                                                        modifier = Modifier.weight(1f).padding(4.dp)
                                                    ) {
                                                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text("❤️", fontSize = 24.sp)
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(partner2Name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { isEditingNames = true },
                                                        border = BorderStroke(1.dp, Color.White.copy(0.15f)),
                                                        modifier = Modifier.weight(1.2f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        Text("Alterar participantes", color = Color.White, fontSize = 12.sp)
                                                    }
                                                    Button(
                                                        onClick = { setupStep = "vibe_config" },
                                                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    ) {
                                                        Text("Continuar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Text("Alterar nomes da partida:", fontWeight = FontWeight.Bold, color = Color.White)
                                                OutlinedTextField(
                                                    value = partner1Name,
                                                    onValueChange = { partner1Name = it },
                                                    label = { Text("Nome 1") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedTextColor = Color.White,
                                                        unfocusedTextColor = Color.White,
                                                        focusedBorderColor = RichRose,
                                                        unfocusedBorderColor = Color.White.copy(0.15f)
                                                    )
                                                )
                                                OutlinedTextField(
                                                    value = partner2Name,
                                                    onValueChange = { partner2Name = it },
                                                    label = { Text("Nome 2") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedTextColor = Color.White,
                                                        unfocusedTextColor = Color.White,
                                                        focusedBorderColor = RichRose,
                                                        unfocusedBorderColor = Color.White.copy(0.15f)
                                                    )
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { isEditingNames = false },
                                                        border = BorderStroke(1.dp, Color.White.copy(0.12f)),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text("Cancelar", color = Color.White)
                                                    }
                                                    Button(
                                                        onClick = {
                                                            if (partner1Name.isNotBlank() && partner2Name.isNotBlank()) {
                                                                com.example.domain.PlatformOrchestrator.activeSessionContext = sovereign.copy(participants = listOf(partner1Name.trim(), partner2Name.trim()))
                                                                localParticipants.clear()
                                                                localParticipants.add(Participant("1", partner1Name.trim(), "#FF4081", "Masculino", "Jogador"))
                                                                localParticipants.add(Participant("2", partner2Name.trim(), "#00E5FF", "Feminino", "Jogador"))
                                                                isEditingNames = false
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text("Salvar", color = Color.White, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "Selecione quem vai participar desta partida:",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = "Desmarque quem não for jogar esta rodada.",
                                                fontSize = 11.sp,
                                                color = Color.LightGray
                                            )

                                            sovereign.participants.forEachIndexed { idx, name ->
                                                val isChecked = localParticipants.any { it.nickname == name }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.White.copy(0.04f))
                                                        .border(0.5.dp, Color.White.copy(0.08f), RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            if (isChecked) {
                                                                if (localParticipants.size > 2) {
                                                                    localParticipants.removeAll { it.nickname == name }
                                                                }
                                                            } else {
                                                                localParticipants.add(Participant((idx + 1).toString(), name, if (idx % 2 == 0) "#FF4081" else "#00E5FF"))
                                                            }
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Checkbox(
                                                            checked = isChecked,
                                                            onCheckedChange = { checked ->
                                                                if (checked) {
                                                                    localParticipants.add(Participant((idx + 1).toString(), name, if (idx % 2 == 0) "#FF4081" else "#00E5FF"))
                                                                } else {
                                                                    if (localParticipants.size > 2) {
                                                                        localParticipants.removeAll { it.nickname == name }
                                                                    }
                                                                }
                                                            },
                                                            colors = CheckboxDefaults.colors(checkedColor = RichRose)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Button(
                                                onClick = { setupStep = "vibe_config" },
                                                colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text("Confirmar Jogadores (${localParticipants.size})", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "👥 MODO GRUPO: CADASTRE O CÍRCULO",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFFE040FB),
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = "Adicione casais, solteiros ou cúmplices que entrarão no teatro de sensações.",
                                            style = MaterialTheme.typography.bodySmall.copy(color = SoftText)
                                        )

                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = Color(0x0CFFFFFF)),
                                            border = BorderStroke(1.dp, Color(0x0EFFFFFF)),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    val pickerColor = try { Color(android.graphics.Color.parseColor(avatarColors[selectedPlayerColorIndex])) } catch (e: Exception) { Color.Magenta }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(pickerColor)
                                                            .clickable {
                                                                selectedPlayerColorIndex = (selectedPlayerColorIndex + 1) % avatarColors.size
                                                            }
                                                            .border(1.dp, Color.White.copy(0.3f), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("🎨", fontSize = 10.sp)
                                                    }

                                                    OutlinedTextField(
                                                        value = inputParticipantName,
                                                        onValueChange = { inputParticipantName = it },
                                                        placeholder = { Text("Apelido do participante...", fontSize = 12.sp, color = Color.Gray) },
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedBorderColor = Color(0xFFE040FB),
                                                            unfocusedBorderColor = Color(0x1AFFFFFF),
                                                            focusedContainerColor = Color(0x33000000),
                                                            unfocusedContainerColor = Color(0x13000000)
                                                        ),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("fantasy_player_name_input")
                                                    )

                                                    Button(
                                                        onClick = {
                                                            if (inputParticipantName.isNotBlank() && localParticipants.size < 8) {
                                                                val uniqueId = "user_${Random.nextInt(100000)}"
                                                                localParticipants.add(
                                                                    Participant(
                                                                        id = uniqueId,
                                                                        nickname = inputParticipantName.trim(),
                                                                        avatarColor = avatarColors[selectedPlayerColorIndex],
                                                                        genderOptional = "Secreto",
                                                                        relationshipRoleOptional = "Cúmplice"
                                                                    )
                                                                )
                                                                inputParticipantName = ""
                                                                selectedPlayerColorIndex = (selectedPlayerColorIndex + 1) % avatarColors.size
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
                                                        shape = RoundedCornerShape(10.dp),
                                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                                        modifier = Modifier.height(44.dp)
                                                    ) {
                                                        Icon(Icons.Default.Add, contentDescription = "Incluir", modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("ADD", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(localParticipants) { item ->
                                                val itemColor = item.avatarColor
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color(0x08FFFFFF))
                                                        .border(1.dp, Color(0x06FFFFFF), RoundedCornerShape(12.dp))
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(24.dp)
                                                                .clip(CircleShape)
                                                                .background(itemColor)
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = item.nickname,
                                                            color = Color.White,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }

                                                    if (localParticipants.size > 2) {
                                                        IconButton(
                                                            onClick = { localParticipants.remove(item) },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(Icons.Default.Delete, contentDescription = "Apagar", tint = Color.Gray, modifier = Modifier.size(14.dp))
                                                        }
                                                    } else {
                                                        Badge(containerColor = Color.White.copy(0.04f)) {
                                                            Text("MÍNIMO DE 2", color = Color.Gray, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { setupStep = "vibe_config" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB)),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("advance_to_vibe_btn")
                                        ) {
                                            Text("Configurar Clima & Temperatura", fontWeight = FontWeight.Bold, color = Color.White)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(Icons.Default.ArrowForward, "Avançar", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            "vibe_config" -> {
                                Text(
                                    text = "🌡️ SELECIONE A INTENSIDADE DO AMBIENTE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFFE040FB),
                                    letterSpacing = 1.sp
                                )

                                // ATMOSPHERE STEP SELECTOR
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val levels = listOf(
                                        "Nível 1 - 🌸 FLERTE" to "Ambiência cômica, leve com cantadas ruins e dinâmicas leves de quebrar o gelo.",
                                        "Nível 2 - 🍷 TENSÃO" to "Aproximação sem contato direto, sussurros e jogos reflexivos.",
                                        "Nível 3 - 👑 DOMÍNIO" to "Comandos de poder lúdico, liderança de rodada e vendas de olhos.",
                                        "Nível 4 - 🌶️ SEXUAL" to "Toques guiados sob as roupas, striptease de itens e extrema provocação corporal.",
                                        "Nível 5 - 😈 PERVERSO" to "Fantasias adultas polêmicas, intimidade extrema e total submissão consensual."
                                    )

                                    levels.forEachIndexed { idx, (title, desc) ->
                                        val numLvl = idx + 1
                                        val isSelected = selectedLevelIndex == numLvl
                                        val lvlColor = when (numLvl) {
                                            1 -> Color(0xFF4CAF50)
                                            2 -> Color(0xFF00E5FF)
                                            3 -> Color(0xFFFFB300)
                                            4 -> Color(0xFFE91E63)
                                            else -> Color(0xFF9C27B0)
                                        }

                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedLevelIndex = numLvl }
                                                .border(
                                                    1.dp,
                                                    if (isSelected) lvlColor else Color.Transparent,
                                                    RoundedCornerShape(12.dp)
                                                ),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) lvlColor.copy(0.1f) else Color(0x08FFFFFF)
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { selectedLevelIndex = numLvl },
                                                    colors = RadioButtonDefaults.colors(selectedColor = lvlColor, unselectedColor = Color.DarkGray)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(title, color = if (isSelected) lvlColor else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    Text(desc, color = SoftText, fontSize = 9.5.sp, lineHeight = 13.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                // SUSPENSE OPT-IN TOGGLE
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x06FFFFFF))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.VisibilityOff, contentDescription = "Segredo", tint = Color(0xFFE040FB))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Modo Segredo Ativo?", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("Deixa as regras ocultas até os atores entrarem em palco.", color = Color.Gray, fontSize = 9.sp)
                                        }
                                    }
                                    Switch(
                                        checked = secretModeActive,
                                        onCheckedChange = { secretModeActive = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFE040FB))
                                    )
                                }

                                // Control Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { setupStep = "players_config" },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Voltar", fontSize = 12.sp)
                                    }

                                    Button(
                                        onClick = {
                                            rollTheatricalScenario()
                                            currentScreen = "play"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1.8f)
                                            .testTag("start_fantasy_game_btn")
                                    ) {
                                        Icon(Icons.Default.SportsEsports, "Jogar", tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ENTRAR NA VIBE 🪐", fontWeight = FontWeight.Black, color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                "play" -> {
                    // ==========================================
                    // 2. ACTIVE GAMES GAMEPLAY THEATER (HIGH DOPAMINE)
                    // ==========================================
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // SCENARIO DESCRIPTION CARD
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0x13FFFFFF)),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, Color(0x0FFFFFFF))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(0x12FFFFFF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(activeScenario?.iconEmoji ?: "🎬", fontSize = 20.sp)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = activeScenario?.title ?: "Cenário Sorteado",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Black,
                                                color = Color.White
                                            )
                                        )
                                    }
                                    
                                    Badge(containerColor = Color(0xFFE040FB).copy(0.12f)) {
                                        Text(
                                            "CENA #${elapsedRoundsInSession}",
                                            color = Color(0xFFE040FB),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = activeScenario?.baseDescription ?: "Histórico de cenário lúdico carinhoso.",
                                    style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                                    lineHeight = 17.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // IA Narrativa / Ambientação
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF140D26).copy(0.6f),
                                    border = BorderStroke(1.dp, Color(0xFFE040FB).copy(0.2f))
                                ) {
                                    Text(
                                        text = aiAtmosphereText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.LightGray,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        // ATTRIBUTED ROLES SECTION (SISTEMA DE ESCOLHA AUTOMÁTICA)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0x07FFFFFF)),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0x06FFFFFF))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "🎭 ATRIBUIÇÃO DE PAPÉIS DA DIREÇÃO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF00E5FF),
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    localParticipants.forEach { p ->
                                        val role = assignedRoles[p.id] ?: "Ator Secundário"
                                        val itemColor = p.avatarColor
                                        
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White.copy(0.02f))
                                                .padding(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(itemColor))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(p.nickname, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Badge(containerColor = itemColor.copy(0.12f)) {
                                                Text(role, color = itemColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // THE MAIN RESTRICTIVE RULE OF THE ROUND
                        if (!secretModeActive) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1405)),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFFFF9800).copy(0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = "Regra", tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "REGRA RESTRITIVA DA RODADA",
                                            color = Color(0xFFFF9800),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = activeRule,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        } else {
                            // SUSPENSE SECRETO ACTIVED
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF140D26))
                                    .border(1.dp, Color(0xFFE040FB), RoundedCornerShape(16.dp))
                                    .clickable { secretModeActive = false }
                                    .padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFE040FB), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "🔒 REGRA OCULTA: Toque para relevar sob risco!",
                                        color = Color(0xFFE040FB),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // COUNTDOWN ENCOUNTER TIMER
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0x0A00FF00)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isTimerActive) Color.Green.copy(0.4f) else Color.White.copy(0.08f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.HourglassEmpty, contentDescription = "Timer", tint = if (isTimerActive) Color.Green else Color.LightGray)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("TEMPO DE CENA RECOMENDADO", color = Color.Gray, fontSize = 8.5.sp)
                                        Text(
                                            text = "${timerSecondsRemaining / 60}:${String.format("%02d", timerSecondsRemaining % 60)}",
                                            fontWeight = FontWeight.Black,
                                            color = if (isTimerActive) Color.Green else Color.White,
                                            fontSize = 14.sp
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { isTimerActive = !isTimerActive },
                                        modifier = Modifier.background(Color.White.copy(0.04f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = if (isTimerActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Trigger Timer",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            timerSecondsRemaining = if (selectedLevelIndex >= 4) 150 else 120
                                            isTimerActive = false
                                        },
                                        modifier = Modifier.background(Color.White.copy(0.04f), CircleShape)
                                    ) {
                                        Icon(Icons.Default.Refresh, "Reiniciar Timer", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        // ACTION DECISION BUTTONS
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // CUMPRIU BUTTON
                            Button(
                                onClick = {
                                    isTimerActive = false
                                    displayXpPopup = true
                                    onAddXp(currentXpBounty)
                                    onAdvanceGameProgress(game.title, 100)
                                    onSetSuccessMessage("Conexão e fantasias estimuladas! +$currentXpBounty XP Sinergia de Casal.")
                                    
                                    coroutineScope.launch {
                                        delay(1800)
                                        displayXpPopup = false
                                        rollTheatricalScenario()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.5f)
                                    .height(46.dp)
                                    .testTag("cenario_concluido_btn")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Completar")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("CONCLUÍMOS! 🎭", fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                                }
                            }

                            // ARREGOU CONSEQUENCE DRAW BUTTON
                            Button(
                                onClick = {
                                    isTimerActive = false
                                    // Trigger consequence in popup
                                    timerSecondsRemaining = 0
                                    onAddXp(5) // Minimal compensation points
                                    onSetSuccessMessage("Pânico do Desafio! Deve cumprir a consequência.")
                                    coroutineScope.launch {
                                        // Auto re-roll after some dialog delay if desired
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE91E63)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("cenario_arregou_btn")
                            ) {
                                Text("ARREGAR 🫣", fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }
                        }

                        // CONSEQUENCE OUTLINE CARD
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0x05FF0055)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE91E63).copy(0.2f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    "CONSEQUÊNCIA DE FUGA (SE ARREGAR):",
                                    color = Color(0xFFA52758),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeConsequence,
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                TextButton(
                                    onClick = { activeConsequence = FantasyUniverseData.consequences.random() },
                                    modifier = Modifier.align(Alignment.End).height(30.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Trocar Consequência 🔄", color = Color(0xFFE91E63), fontSize = 10.sp)
                                }
                            }
                        }

                        // ROTATE / RE-ROLL NEXT ROUND BUTTON
                        Button(
                            onClick = { rollTheatricalScenario() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.04f)),
                            border = BorderStroke(1.dp, Color.White.copy(0.12f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Autorenew, "Re-roll", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SORTEAR OUTRO CENÁRIO 🎡", color = Color.LightGray, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }

                        // END ROUNDS SUMMARY ROUTE
                        TextButton(
                            onClick = { 
                                if (onFinishGame != null) {
                                    onFinishGame.invoke(com.example.ui.gameengine.GameStats())
                                } else {
                                    currentScreen = "summary" 
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Fechar Rodadas & Ver Balanço final 📊", color = Color.Gray, fontSize = 11.sp)
                        }
                    }
                }

                "summary" -> {
                    // ==========================================
                    // 3. COMPLETE REWARDS SUMMARY SCREEN
                    // ==========================================
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0x1F4CAF50)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = "XP", tint = GoldAccent, modifier = Modifier.size(36.dp))
                        }

                        Text(
                            text = "SUCESSO DE IMPROVISAÇÃO",
                            fontWeight = FontWeight.Black,
                            style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                        )

                        Text(
                            text = "Parabéns! Vocês conseguiram atuar em ${elapsedRoundsInSession} mini universos de sedução e poder sintonizado! Os limites corporais foram expandidas com responsabilidade e total erotismo consensual.",
                            style = MaterialTheme.typography.bodySmall.copy(color = SoftText),
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )

                        // RETORT DOCK LOBBY OUTLET
                        Button(
                            onClick = {
                                currentScreen = "setup"
                                setupStep = "players_config"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Jogar Novamente / Trocar Jogadores 🔄", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // ==========================================
        // OVERLAYS & POPUPS (DOPAMINE CHIMES)
        // ==========================================
        if (displayXpPopup) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.7f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF140D26)),
                    border = BorderStroke(1.5.dp, GoldAccent),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.scale(1.05f)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("🚀 DOPAMINA ATIVADA!", fontWeight = FontWeight.Black, color = GoldAccent, fontSize = 16.sp)
                        Text(
                            text = "🎭 Vocês dominaram a cena! O clima está subindo no termômetro e a conexão total aumentou.",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp
                        )
                        Box(
                            modifier = Modifier
                                .background(Color(0x3FFFB300), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text("+$currentXpBounty XP SINERGIA", color = GoldAccent, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        if (showSafewordDialog) {
            AlertDialog(
                onDismissRequest = { showSafewordDialog = false },
                title = { Text("⚠️ ATIVAR SAFEWORD (PANIC BUTTON)", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        text = "Precisa dar uma pausa ou desacelerar o clima imediatamente? Ao confirmar, o jogo de atuação é pausado com segurança absoluta, redefinindo o nível para Flerte leve ou voltando ao Lounge.",
                        color = Color.LightGray
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSafewordDialog = false
                            selectedLevelIndex = 1
                            currentScreen = "setup"
                            setupStep = "players_config"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252))
                    ) {
                        Text("Sim, Desacelerar clima 🚨", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSafewordDialog = false }) {
                        Text("Continuar atuando", color = Color.Gray)
                    }
                },
                containerColor = Color(0xFF1A122C),
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}
