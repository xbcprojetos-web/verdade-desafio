package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.*
import com.example.ui.theme.*
import java.time.DayOfWeek
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Persistent session state for the runtime session
private var persistentSessionContext: SessionContext? = null
private var hasDeclinedResume = false

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeV5Screen(
    onNavigateToTab: (String) -> Unit = {},
    onDiscoveryActiveChanged: (Boolean) -> Unit = {},
    vm: com.example.ui.viewmodel.RelationshipViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Sovereign Session Context state
    val currentEngineConfig = com.example.ui.gameengine.ExperienceProfileManager.composeConfigState.value
    var activeSessionContext by remember {
        mutableStateOf<com.example.domain.SessionContext?>(
            persistentSessionContext
                ?: com.example.domain.PlatformOrchestrator.activeSessionContext
        )
    }
    var showResumeDialog by remember { mutableStateOf(false) }

    // Discovery Flow questionnaire state
    var discoveryStep by remember { mutableStateOf(0) } // 0 = main question, 1 = sub-question, 2 = participants input
    var selectedMainMode by remember { mutableStateOf<String?>(null) }
    var selectedSubOption by remember { mutableStateOf<String?>(null) }

    // Onboarding sovereign session state variables
    var onboardingGroupType by remember { mutableStateOf("Casal") } // "Casal" or "Grupo"
    var onboardingStatusType by remember { mutableStateOf("Presencial") } // "Presencial" or "Remoto"
    val onboardingNames = remember { mutableStateListOf<String>() }
    var onboardingNewNameInput by remember { mutableStateOf("") }

    // Premium Onboarding states for Thiago & Larissa and compatibility limits (Sprint 79)
    var partner1Name by remember { mutableStateOf("Thiago") }
    var partner2Name by remember { mutableStateOf("Larissa") }

    var partner1Romantic by remember { mutableStateOf(true) }
    var partner1Physical by remember { mutableStateOf(true) }
    var partner1WithWomenOnly by remember { mutableStateOf(false) }
    var partner1WithAnyone by remember { mutableStateOf(true) }
    var partner1IndividualOnly by remember { mutableStateOf(false) }

    var partner2Romantic by remember { mutableStateOf(true) }
    var partner2Physical by remember { mutableStateOf(true) }
    var partner2WithWomenOnly by remember { mutableStateOf(false) }
    var partner2WithAnyone by remember { mutableStateOf(true) }
    var partner2IndividualOnly by remember { mutableStateOf(false) }

    val currentModeStr = if (activeSessionContext != null) {
        when (activeSessionContext?.sessionMode) {
            SessionMode.LOCAL -> "Casal"
            SessionMode.GROUP -> "Grupo"
            SessionMode.REMOTE -> "Remoto"
            else -> "Casal"
        }
    } else {
        when (selectedMainMode) {
            "❤️ Casal" -> "Casal"
            "👥 Grupo" -> "Grupo"
            "🎉 Festa" -> "Festa"
            "📱 À distância", "🌍 À distância" -> "Remoto"
            "✨ Surpreenda-me" -> "Surpresa"
            else -> "Default"
        }
    }

    val dynamicThemeColor = when (currentModeStr) {
        "Casal" -> Color(0xFFC2185B)      // Rosa vinho
        "Grupo" -> Color(0xFF7B1FA2)      // Roxo
        "Festa" -> Color(0xFFF57C00)      // Laranja
        "Remoto" -> Color(0xFF1976D2)     // Azul
        "Surpresa" -> Color(0xFFFFA000)   // Dourado
        else -> Color(0xFFE91E63)         // Default pink / RichRose
    }

    // Notify parent about discovery flow visibility
    LaunchedEffect(activeSessionContext) {
        onDiscoveryActiveChanged(activeSessionContext == null)
    }

    // -------------------------------------------------------------
    // STATES & SYSTEM MEMORY
    // -------------------------------------------------------------
    var selectedTab by remember { mutableStateOf(0) } // 0 = Experiências (Home), 1 = Nossa História (Álbum)
    
    // Dynamic system stats & Home Viva memory (Etapa 11)
    var totalExperiencesCount by remember { mutableStateOf(12) }
    var lastExperienceName by remember { mutableStateOf("Momento Romântico") }
    var daysSinceLastSession by remember { mutableStateOf(3) }
    var userReturnedRecently by remember { mutableStateOf(true) }

    // Session configurations hidden under personalization (Etapa 3)
    var activeDurationMinutes by remember { mutableStateOf(30) } // Mapped from humanized values
    var humanizedDurationLabel by remember { mutableStateOf("30 minutos") }
    
    // Clock-related state (Inside bottom sheet)
    var activeHour by remember { mutableStateOf(21) }
    var activeDayOfWeek by remember { mutableStateOf(DayOfWeek.FRIDAY) }
    var showClockDialog by remember { mutableStateOf(false) }

    // Human context & privacy settings (Inside bottom sheet)
    var activeHumanContext by remember { mutableStateOf(HumanContext.LOCAL_COUPLE) }
    var activeSessionMode by remember { mutableStateOf(SessionMode.LOCAL) }
    var activePrivacy by remember { mutableStateOf(SessionPrivacy.COUPLE_ONLY) }
    var activeParticipants by remember { mutableStateOf(listOf("Thiago", "Larissa")) }

    // Selected Clima / Vibe (Etapa 1 - Main screen choice)
    var selectedVibeLabel by remember { mutableStateOf("❤️ Nos aproximar") }
    var activeIntent by remember { mutableStateOf(ExperienceIntent.CONNECT) }
    var activeMood by remember { mutableStateOf(MoodType.Connect) }
    var selectedIntensityLevel by remember { mutableIntStateOf(2) }

    // Bottom Sheet Control
    var showPersonalizeSheet by remember { mutableStateOf(false) }
    var showContextSheet by remember { mutableStateOf(false) }
    var showWhyRecommendedSheet by remember { mutableStateOf(false) }
    var isMoreExperiencesExpanded by remember { mutableStateOf(false) }
    var showWhyRecommended by remember { mutableStateOf(false) }

    // Experience Preview Screen / Dialog Control (Etapa 7)
    var showPreviewDialog by remember { mutableStateOf(false) }
    var planToPreview by remember { mutableStateOf<ExperiencePlan?>(null) }

    // Micro Storytelling Loading Control (Etapa 8)
    var showLoadingScreen by remember { mutableStateOf(false) }
    var loadingStepText by remember { mutableStateOf("Preparando a experiência...") }
    var destinationPlan by remember { mutableStateOf<ExperiencePlan?>(null) }

    // Active Experience Gameplay (Etapa 10)
    var activePlayerState by remember { mutableStateOf<ExperiencePlayer?>(null) }
    var playerTrigger by remember { mutableStateOf(0) }
    
    // Cinematic Final Screen / Congratulations Control (Etapa 10)
    var showCinematicFinal by remember { mutableStateOf(false) }
    var lastResultSummary by remember { mutableStateOf<ExperienceResult?>(null) }

    // Couple DNA (Updated dynamically but kept invisible in UI tags to honor Etapa 9/13)
    var currentDna by remember {
        mutableStateOf(
            CoupleExperienceDNA(
                connectionScore = 78f,
                communicationScore = 82f,
                romanceScore = 65f,
                humorScore = 88f,
                adventureScore = 45f,
                sensualityScore = 55f,
                creativityScore = 70f,
                trustScore = 85f
            )
        )
    }

    val planToLaunch by vm.planToLaunchDirectly.collectAsState()
    LaunchedEffect(planToLaunch) {
        val plan = planToLaunch
        if (plan != null) {
            activePlayerState = ExperiencePlayer(plan)
            playerTrigger = 0
            vm.setLaunchPlanDirectly(null)
        }
    }

    // Default History list formatted as nostalgic snapshots (Etapa 12)
    var currentHistory by remember {
        mutableStateOf(
            listOf(
                ExperienceMemory(
                    date = "01/07/2026",
                    gameId = "reconexao_sintonia",
                    gameName = "Momento de Reconexão",
                    mood = MoodType.Connect,
                    goal = ExperienceGoal.Reconnect,
                    participants = listOf("Thiago", "Larissa"),
                    moment = MomentType.DATE_NIGHT,
                    achievements = listOf("Primeira Sintonia"),
                    notes = "Conversas profundas sobre nossos sonhos sob a luz de velas."
                ),
                ExperienceMemory(
                    date = "05/07/2026",
                    gameId = "risos_bobos",
                    gameName = "Sessão de Risadas",
                    mood = MoodType.Funny,
                    goal = ExperienceGoal.Laugh,
                    participants = listOf("Thiago", "Larissa"),
                    moment = MomentType.WEEKEND_FUN,
                    achievements = listOf("Risos Incontroláveis"),
                    notes = "Desafio cômico de mímicas na sala que terminou em cócegas."
                )
            )
        )
    }

    // Sync subordinate states dynamically based on Sovereign Session Context
    LaunchedEffect(activeSessionContext) {
        com.example.domain.PlatformOrchestrator.activeSessionContext = activeSessionContext
        persistentSessionContext = activeSessionContext
        activeSessionContext?.let { ctx ->
            activeHumanContext = ctx.humanContext
            activeSessionMode = ctx.sessionMode
            activePrivacy = ctx.privacyLevel
            activeDurationMinutes = ctx.estimatedDuration
            activeParticipants = ctx.participants
            
            // Map mood/intent based on mode
            if (ctx.sessionMode == SessionMode.GROUP) {
                activeMood = MoodType.Party
                activeIntent = ExperienceIntent.CONNECT
                selectedVibeLabel = "🥂 Receber amigos"
            } else if (ctx.humanContext == HumanContext.REMOTE_COUPLE) {
                activeMood = MoodType.Romance
                activeIntent = ExperienceIntent.CONNECT
                selectedVibeLabel = "✈️ Jogar à distância"
            } else {
                activeMood = MoodType.Connect
                activeIntent = ExperienceIntent.CONNECT
                selectedVibeLabel = "❤️ Nos aproximar"
            }
        }
    }

    // Dynamic Greeting based on time (Etapa 1)
    val greeting = "Seu momento"

    // -------------------------------------------------------------
    // AUTOMATIC INVISIBLE COMPOSER CALCULATIONS (Etapa 14)
    // -------------------------------------------------------------
    val sessionMock = remember(activeIntent, activeMood, activeHumanContext, activeDurationMinutes, activeHour, activeDayOfWeek, activeParticipants) {
        ExperienceSession(
            targetObjective = when (activeIntent) {
                ExperienceIntent.CONNECT -> ExperienceGoal.Reconnect
                ExperienceIntent.SEDUCE -> ExperienceGoal.Seduce
                ExperienceIntent.LAUGH -> ExperienceGoal.Laugh
                ExperienceIntent.DEEP_CONVERSATION -> ExperienceGoal.Talk
                ExperienceIntent.TRY_SOMETHING_NEW -> ExperienceGoal.Discover
                else -> ExperienceGoal.Relax
            },
            selectedMood = activeMood,
            humanContext = activeHumanContext,
            relationshipType = RelationshipType.Married,
            activeParticipants = activeParticipants,
            durationMinutes = activeDurationMinutes,
            intensity = 3,
            consentLevel = "high",
            activePacks = emptyList(),
            climate = "aconchegante",
            sessionType = activeSessionMode
        )
    }

    // Compose primary plan (Hero)
    val primaryPlan = remember(sessionMock, currentDna, activeIntent, activeMood, activeDurationMinutes) {
        ExperienceComposer.compose(
            session = sessionMock,
            dna = currentDna,
            intent = activeIntent,
            mood = activeMood,
            moment = MomentType.DATE_NIGHT,
            durationMinutes = activeDurationMinutes
        )
    }

    // Create 2 unique alternative plans (Etapa 2)
    val alternativePlan1 = remember(primaryPlan) {
        primaryPlan.copy(
            id = "exp_" + primaryPlan.id,
            name = primaryPlan.name + " Expresso",
            durationTotalMinutes = kotlin.math.max(10, primaryPlan.durationTotalMinutes / 2),
            modules = primaryPlan.modules.take(2).map { it.copy(durationMinutes = kotlin.math.max(3, it.durationMinutes / 2)) }
        )
    }

    val alternativePlan2 = remember(primaryPlan) {
        primaryPlan.copy(
            id = "pre_" + primaryPlan.id,
            name = primaryPlan.name + " Completo & Massagem",
            durationTotalMinutes = primaryPlan.durationTotalMinutes + 20,
            modules = primaryPlan.modules.map { it.copy(durationMinutes = it.durationMinutes + 4) } + 
                      ExperienceModule("Nossa Massagem Especial", 12, "Momento de toque calmo e relaxamento mútuo", 2, 3, "Sensação de paz absoluta")
        )
    }

    // -------------------------------------------------------------
    // MAIN CONTAINER
    // -------------------------------------------------------------
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070412)) // Deep space premium dark background
    ) {
        // Underlay Glow Effects (Etapa 11 styling)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2E881337), Color.Transparent), // Rose ambient glow
                    center = Offset(size.width * 0.9f, size.height * 0.1f),
                    radius = size.width * 0.8f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x22312E81), Color.Transparent), // Indigo ambient glow
                    center = Offset(size.width * 0.1f, size.height * 0.9f),
                    radius = size.width * 0.9f
                )
            )
        }

        // CONDITIONAL FLOW CONTROL
        when {
            // CINEMATIC LOADING STATE (Etapa 8)
            showLoadingScreen -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFC070412))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier
                                .size(48.dp)
                                .animateContentSize()
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = loadingStepText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            color = RichRose,
                            trackColor = Color.White.copy(0.08f),
                            modifier = Modifier
                                .width(140.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // CINEMATIC FINAL SCREEN (Etapa 10)
            showCinematicFinal && lastResultSummary != null -> {
                val summary = lastResultSummary!!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                            .testTag("cinematic_final_card"),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
                        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(RichRose, GoldAccent.copy(0.4f))))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(28.dp)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Parabéns ❤️",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = GoldAccent,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Vocês concluíram a experiência e fortaleceram seu laço!",
                                fontSize = 13.sp,
                                color = Color.LightGray,
                                textAlign = TextAlign.Center
                            )
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(0.03f), RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(16.dp))
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Hoje vocês viveram",
                                        fontSize = 12.sp,
                                        color = Color.Gray,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = summary.planName,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "${summary.actualDurationMinutes} minutos",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RichRose
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            // Stats Highlights
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(Color.White.copy(0.03f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("✨", fontSize = 20.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("4 momentos", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("especiais", fontSize = 10.sp, color = Color.LightGray.copy(0.6f))
                                }
                                
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(Color.White.copy(0.03f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("📸", fontSize = 20.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("1 nova", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("lembrança", fontSize = 10.sp, color = Color.LightGray.copy(0.6f))
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(32.dp))
                            
                            Button(
                                onClick = {
                                    // Update memory-based states for Home Viva
                                    totalExperiencesCount++
                                    lastExperienceName = summary.planName
                                    daysSinceLastSession = 0
                                    userReturnedRecently = true
                                    showCinematicFinal = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("cinematic_return_button")
                            ) {
                                Text("Retornar à Home ❤️", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }

            // ACTIVE EXPERIENCE PLAYER LOOP (Etapa 10)
            activePlayerState != null -> {
                val player = activePlayerState!!
                val trigger = playerTrigger // Force recomposition
                val currentMod = player.currentModule
                
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nossa Jornada ❤️",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = player.plan.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            )
                        }
                        
                        Button(
                            onClick = { activePlayerState = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(0.08f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Sair", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    // Progress bar
                    val totalModules = player.plan.modules.size
                    val currentIdx = player.currentModuleIndex
                    val progressVal = if (totalModules > 0) (currentIdx.toFloat() / totalModules) else 0f
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fase ${currentIdx + 1} de $totalModules",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.LightGray
                        )
                        Text(
                            text = "⏱ Tempo Estimado: ${player.plan.durationTotalMinutes} min",
                            fontSize = 11.sp,
                            color = CherryPink,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    LinearProgressIndicator(
                        progress = progressVal,
                        color = RichRose,
                        trackColor = Color.White.copy(0.06f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Gameplay block
                    if (player.isTransitioning && player.activeTransitionPrompt != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, RichRose.copy(0.3f), RoundedCornerShape(20.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B0F2A)),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = player.activeTransitionPrompt!!.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = player.activeTransitionPrompt!!.message,
                                    fontSize = 13.sp,
                                    color = Color.LightGray,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        player.next()
                                        playerTrigger++
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Text(
                                        text = player.activeTransitionPrompt!!.actionText,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    } else if (currentMod != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = currentMod.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .background(RichRose.copy(0.1f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Foco: ${currentMod.objective}",
                                        fontSize = 11.sp,
                                        color = RichRose,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // Instructions Panel
                                Text(
                                    text = "O que fazer:",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(0.2f), RoundedCornerShape(12.dp))
                                        .padding(14.dp)
                                ) {
                                    val isSensual = currentMod.title.contains("Provocação") || currentMod.title.contains("Desejo") || currentMod.title.contains("Picante")
                                    val isSocial = currentMod.title.contains("Social") || currentMod.title.contains("Amigos") || currentMod.title.contains("Grupo")
                                    
                                    val textToShow = when {
                                        activeSessionContext?.sessionMode == SessionMode.REMOTE -> {
                                            when {
                                                isSensual -> "Olhem bem para a câmera e sustentem o olhar por 20 segundos na chamada de vídeo. Aquele que quebrar o contato visual primeiro deve enviar por mensagem privada ou sussurrar na chamada uma fantasia romântica."
                                                isSocial -> "Cada participante na chamada de vídeo deve revelar um segredo ou primeira impressão engraçada. Todos votam por chat em quem contou o melhor relato!"
                                                else -> "Mesmo à distância, olhem fixamente para a tela e compartilhem uma qualidade ou momento do dia a dia recente que fez você sentir admiração profunda pelo outro."
                                            }
                                        }
                                        else -> {
                                            when {
                                                isSensual -> "Fiquem próximos e deem as mãos por 20 segundos. Aquele que quebrar o contato visual primeiro deve sussurrar uma fantasia romântica para o outro de maneira leve e misteriosa."
                                                isSocial -> "Cada participante deve revelar uma primeira impressão divertida sobre quem está à direita. O grupo decide quem contou o relato mais memorável!"
                                                else -> "Olhem-se nos olhos e compartilhem uma qualidade ou momento do dia a dia recente que fez você sentir admiração profunda pelo outro."
                                            }
                                        }
                                    }
                                    
                                    Text(
                                        text = textToShow,
                                        fontSize = 13.sp,
                                        color = Color.LightGray,
                                        lineHeight = 18.sp
                                    )
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Duração da etapa: ${currentMod.durationMinutes} min • Condição para avançar: ${currentMod.exitCondition}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                
                                Spacer(modifier = Modifier.height(24.dp))
                                
                                val isLast = currentIdx == totalModules - 1
                                Button(
                                    onClick = {
                                        if (isLast) {
                                            // Finish experience player cleanly
                                            val result = player.finish(
                                                funRating = 5,
                                                connectionRating = 5,
                                                favoriteMoments = listOf(player.plan.modules.firstOrNull()?.title ?: "Jornada")
                                            )
                                            
                                            // Auto Save into history (Etapa 10)
                                            val newMemory = ExperienceMemory(
                                                date = "Hoje ❤️",
                                                gameId = "played_${player.plan.id}",
                                                gameName = player.plan.name,
                                                mood = activeMood,
                                                goal = ExperienceGoal.Reconnect,
                                                participants = listOf("Thiago", "Larissa"),
                                                moment = MomentType.DATE_NIGHT,
                                                achievements = listOf("Sintonia Infinita"),
                                                notes = "Jornada '${player.plan.name}' maravilhosa! Criamos uma noite inesquecível de cumplicidade."
                                            )
                                            
                                            currentHistory = listOf(newMemory) + currentHistory
                                            
                                            // Show Cinematic congratulations screen
                                            lastResultSummary = result
                                            showCinematicFinal = true
                                            activePlayerState = null
                                        } else {
                                            player.next()
                                            playerTrigger++
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isLast) GoldAccent else RichRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = if (isLast) "Finalizar Noite ❤️" else "Concluir Etapa",
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLast) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PRIMARY FLOWS
            showResumeDialog && (persistentSessionContext != null || activeSessionContext != null) -> {
                // Resume / Exit session overlay dialog
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, dynamicThemeColor, RoundedCornerShape(24.dp)),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = null,
                                tint = dynamicThemeColor,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Desejam encerrar o momento?",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Ao encerrar, vocês retornarão à tela inicial de configuração do app.",
                                fontSize = 12.sp,
                                color = Color.LightGray.copy(0.7f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        hasDeclinedResume = true
                                        persistentSessionContext = null
                                        activeSessionContext = null
                                        discoveryStep = 0
                                        selectedMainMode = null
                                        selectedSubOption = null
                                        showResumeDialog = false
                                    },
                                    border = BorderStroke(1.dp, Color.Red.copy(0.4f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252)),
                                    modifier = Modifier.weight(1.2f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Encerrar / Sair", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        if (activeSessionContext == null && persistentSessionContext != null) {
                                            activeSessionContext = persistentSessionContext
                                        }
                                        showResumeDialog = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = dynamicThemeColor),
                                    modifier = Modifier.weight(1.8f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Continuar Momento", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
            activeSessionContext == null -> {
                GameHomeScreen(
                    onNavigateToTab = onNavigateToTab,
                    onStartGameMode = { modeName, names ->
                        val isGroup = modeName == "Grupo" || modeName == "Festa"
                        val newCtx = SessionContext(
                            sessionMode = if (isGroup) SessionMode.GROUP else SessionMode.LOCAL,
                            humanContext = if (isGroup) HumanContext.LOCAL_GROUP else HumanContext.LOCAL_COUPLE,
                            participants = names.ifEmpty { listOf("Jogador 1", "Jogador 2") },
                            relationshipContext = modeName,
                            privacyLevel = SessionPrivacy.COUPLE_ONLY,
                            estimatedDuration = 30,
                            activeExperienceMode = modeName
                        )
                        activeSessionContext = newCtx
                        persistentSessionContext = newCtx
                        com.example.domain.PlatformOrchestrator.activeSessionContext = newCtx
                    },
                    onResumeSession = {
                        val sessionToResume = persistentSessionContext ?: com.example.domain.PlatformOrchestrator.activeSessionContext
                        if (sessionToResume != null) {
                            activeSessionContext = sessionToResume
                        }
                    },
                    activeSessionContext = activeSessionContext ?: persistentSessionContext ?: com.example.domain.PlatformOrchestrator.activeSessionContext,
                    vm = vm
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp)
                        .testTag("home_v5_main_column")
                ) {
                    // -------------------------------------------------------------
                    // TOP HEADER BAR (Conversational & Settings)
                    // -------------------------------------------------------------
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Engine Profile Badge (Sprint 5.0)
                        val globalEngineConfig = com.example.ui.gameengine.ExperienceProfileManager.composeConfigState.value
                        Surface(
                            color = Color(0xFF1E1133),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CherryPink.copy(0.4f)),
                            modifier = Modifier
                                .clickable { vm.navigateTo("INITIAL_SETUP") }
                                .testTag("home_v5_reconfigure_profile_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${globalEngineConfig.selectedProfile.emoji} ${globalEngineConfig.selectedProfile.title}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Alterar Perfil",
                                    tint = CherryPink,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        
                        // Memory-Rich Dynamic Heading (Etapa 1 & 11)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .clickable { showContextSheet = true }
                                .testTag("home_v5_context_heading"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val adaptiveHeaderTitle = when (activeSessionContext?.sessionMode) {
                                SessionMode.GROUP -> "🎉 Festa com amigos"
                                SessionMode.REMOTE -> "📱 Conectados à distância"
                                else -> "❤️ Seu Momento"
                            }
                            Text(
                                text = adaptiveHeaderTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            
                            val adaptiveHeaderSubtitle = when (activeSessionContext?.sessionMode) {
                                SessionMode.GROUP -> "Modo Grupo • ${activeSessionContext?.participants?.size ?: 3} integrantes"
                                SessionMode.REMOTE -> "Modo Remoto • Conexão Virtual"
                                else -> {
                                    val names = activeSessionContext?.participants?.joinToString(" & ") ?: "Thiago & Larissa"
                                    "Modo Casal • $names"
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = adaptiveHeaderSubtitle,
                                    fontSize = 11.sp,
                                    color = CherryPink,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Ver contexto",
                                    tint = CherryPink.copy(0.7f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(2.dp))
                            
                            Text(
                                text = "Último: $lastExperienceName",
                                fontSize = 9.sp,
                                color = Color.LightGray.copy(0.6f),
                                fontWeight = FontWeight.Normal,
                                textAlign = TextAlign.Center
                            )
                        }
                        
                        // Personalizar Action Cog (Etapa 3)
                        IconButton(
                            onClick = { showPersonalizeSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_v5_settings_cog")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Personalizar",
                                tint = Color.White
                            )
                        }
                    }

                    // -------------------------------------------------------------
                    // NAVIGATION TAB SELECTOR
                    // -------------------------------------------------------------
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        indicator = { tabPositions ->
                            TabRowDefaults.Indicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = RichRose,
                                height = 3.dp
                            )
                        },
                        modifier = Modifier
                            .padding(bottom = 20.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F0924))
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.testTag("home_v5_tab_play")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = null,
                                    tint = if (selectedTab == 0) RichRose else Color.LightGray.copy(0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Seu Momento",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (selectedTab == 0) Color.White else Color.LightGray.copy(0.6f)
                                )
                            }
                        }
                        
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.testTag("home_v5_tab_history")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoAlbum,
                                    contentDescription = null,
                                    tint = if (selectedTab == 1) RichRose else Color.LightGray.copy(0.6f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Nossa História",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (selectedTab == 1) Color.White else Color.LightGray.copy(0.6f)
                                )
                            }
                        }
                    }

                    // TAB RENDERING
                    if (selectedTab == 0) {
                        // -------------------------------------------------------------
                        // TAB 1: EXPERIÊNCIAS (OUR NIGHT)
                        // -------------------------------------------------------------

                        // Active Session Resume Banner (1 Hour Cache Log)
                        var activeSessionLogState by remember { mutableStateOf(com.example.data.PlayerCacheManager.getActiveSessionLog(context)) }
                        val activeConstitutionSession = com.example.ui.gameengine.SessionConstitution.activeSession

                        if (activeSessionLogState != null || activeConstitutionSession != null) {
                            val displayGameTitle = activeSessionLogState?.gameTitle ?: "Sessão em Aberto"
                            val displayParticipantsList = activeSessionLogState?.participants ?: activeSessionContext?.participants ?: emptyList()
                            val displayParticipantsStr = displayParticipantsList.joinToString(", ")
                            val logTime = activeSessionLogState?.timestampMillis ?: System.currentTimeMillis()
                            val elapsedMins = ((System.currentTimeMillis() - logTime) / 60000L).coerceAtLeast(0L)
                            val remainingMins = (60L - elapsedMins).coerceAtLeast(1L)

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E0F2B)),
                                border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .testTag("active_session_resume_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(Color(0xFF00E5FF), CircleShape)
                                            )
                                            Text(
                                                text = "VOLTAR À SESSÃO EM ABERTO",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF00E5FF),
                                                    letterSpacing = 0.5.sp
                                                )
                                            )
                                        }

                                        Text(
                                            text = "Expira em ${remainingMins}min",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color.Gray,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = displayGameTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        )
                                        if (displayParticipantsStr.isNotBlank()) {
                                            Text(
                                                text = "Participantes: $displayParticipantsStr",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = Color.LightGray,
                                                    fontSize = 12.sp
                                                )
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (com.example.domain.PlatformOrchestrator.activeSessionContext == null && activeSessionContext != null) {
                                                    com.example.domain.PlatformOrchestrator.activeSessionContext = activeSessionContext
                                                }
                                                onNavigateToTab("EXPLORAR")
                                            },
                                            modifier = Modifier.weight(1f).height(46.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                                Text("Continuar Jogo", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                com.example.data.PlayerCacheManager.clearActiveSessionLog(context)
                                                com.example.ui.gameengine.SessionConstitution.activeSession = null
                                                com.example.domain.PlatformOrchestrator.activeSessionContext = null
                                                activeSessionContext = null
                                                activeSessionLogState = null
                                                Toast.makeText(context, "Sessão em aberto encerrada.", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.height(46.dp),
                                            border = BorderStroke(1.dp, Color.Red.copy(0.5f)),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Encerrar", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // ETAPA 1 & ETAPA 7: Feed Carousel containing "Vibe Conect Personalizado" & "Último Jogo Executado"
                        val feedPagerState = rememberPagerState(pageCount = { 2 })
                        val hintTranslationX = remember { Animatable(0f) }

                        // Animated nudge/swipe preview when screen loads or session starts
                        LaunchedEffect(Unit) {
                            delay(500)
                            hintTranslationX.animateTo(
                                targetValue = -75f,
                                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                            )
                            hintTranslationX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            // Header row with swipe cue & dot indicator
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (feedPagerState.currentPage == 0) "SUGESTÃO PERSONALIZADA" else "CONTINUAR SESSÃO",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        color = CherryPink,
                                        letterSpacing = 1.sp
                                    )
                                }

                                // Dot indicator & hint text
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (feedPagerState.currentPage == 0) "Arraste para o lado ➔" else "◀ Voltar",
                                        fontSize = 10.sp,
                                        color = Color.LightGray.copy(0.7f),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        repeat(2) { pageIndex ->
                                            val isSelected = feedPagerState.currentPage == pageIndex
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isSelected) 8.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) RichRose else Color.White.copy(0.2f))
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalPager(
                                state = feedPagerState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationX = hintTranslationX.value
                                    },
                                pageSpacing = 12.dp
                            ) { page ->
                                if (page == 0) {
                                    // Card 1: Vibe Conect Personalizado (Hero Recommendation)
                                    AnimatedContent(
                                        targetState = primaryPlan,
                                        transitionSpec = {
                                            (fadeIn(animationSpec = tween(400)) + slideInVertically(animationSpec = tween(400), initialOffsetY = { it / 3 }))
                                                .togetherWith(fadeOut(animationSpec = tween(300)) + slideOutVertically(animationSpec = tween(300), targetOffsetY = { -it / 3 }))
                                        },
                                        label = "HeroCardTransition"
                                    ) { currentPlan ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(350.dp)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(
                                                    when (activeMood) {
                                                        MoodType.Sensual, MoodType.Fantasy -> Brush.verticalGradient(
                                                            colors = listOf(Color(0xFF3B0712), Color(0xFF1F0307), Color(0xFF090002))
                                                        )
                                                        MoodType.Funny, MoodType.Party -> Brush.verticalGradient(
                                                            colors = listOf(Color(0xFF1E1B4B), Color(0xFF111827), Color(0xFF030712))
                                                        )
                                                        else -> Brush.verticalGradient(
                                                            colors = listOf(Color(0xFF1E0B36), Color(0xFF0F051D), Color(0xFF05010B))
                                                        )
                                                    }
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    brush = Brush.linearGradient(
                                                        listOf(
                                                            RichRose.copy(0.4f),
                                                            GoldAccent.copy(0.2f),
                                                            Color.Transparent
                                                        )
                                                    ),
                                                    shape = RoundedCornerShape(24.dp)
                                                )
                                                .testTag("hero_recommendation_card")
                                        ) {
                                            // Canvas glow background
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawCircle(
                                                    color = when (activeMood) {
                                                        MoodType.Sensual, MoodType.Fantasy -> Color(0xFF991B1B).copy(0.25f)
                                                        MoodType.Funny, MoodType.Party -> Color(0xFFD97706).copy(0.15f)
                                                        else -> RichRose.copy(0.25f)
                                                    },
                                                    radius = size.width * 0.45f,
                                                    center = Offset(size.width * 0.85f, size.height * 0.2f)
                                                )
                                                drawCircle(
                                                    color = when (activeMood) {
                                                        MoodType.Sensual, MoodType.Fantasy -> Color(0xFF701A75).copy(0.2f)
                                                        MoodType.Funny, MoodType.Party -> Color(0xFF4F46E5).copy(0.25f)
                                                        else -> Color(0xFF312E81).copy(0.3f)
                                                    },
                                                    radius = size.width * 0.5f,
                                                    center = Offset(size.width * 0.15f, size.height * 0.8f)
                                                )
                                            }

                                            // Overlay
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(
                                                                Color.Black.copy(0.2f),
                                                                Color.Black.copy(0.5f),
                                                                Color.Black.copy(0.85f)
                                                            )
                                                        )
                                                    )
                                            )

                                            // Card Content
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(22.dp),
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "Hoje temos uma ideia perfeita para vocês.",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Color.LightGray.copy(0.6f)
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        val emojiIcon = when (activeMood) {
                                                            MoodType.Sensual -> "🔥"
                                                            MoodType.Fantasy -> "🎭"
                                                            MoodType.Funny -> "😂"
                                                            MoodType.Party -> "🥂"
                                                            MoodType.DeepTalk -> "🧠"
                                                            MoodType.Romance -> "✈️"
                                                            else -> "❤️"
                                                        }
                                                        Text(
                                                            text = "$emojiIcon ${currentPlan.name}",
                                                            fontSize = 22.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = Color.White
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(10.dp))
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val moodTags = when (activeMood) {
                                                            MoodType.Sensual -> listOf("🔥 Sensual", "❤️ Intimidade", "🌙 Provocante")
                                                            MoodType.Fantasy -> listOf("🎭 Fantasia", "✨ Descoberta", "🔥 Ousado")
                                                            MoodType.Funny -> listOf("😂 Risadas", "🎲 Diversão", "⚡ Leve")
                                                            MoodType.Party -> listOf("🥂 Social", "🎉 Amigos", "✨ Conectados")
                                                            MoodType.DeepTalk -> listOf("🧠 Conversar", "💬 Profundo", "✨ Sintonia")
                                                            MoodType.Romance -> listOf("✈️ À Distância", "❤️ Romance", "🌹 Saudade")
                                                            else -> listOf("✨ Conversa", "❤️ Romance", "🌙 Relaxante")
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .background(RichRose.copy(0.2f), RoundedCornerShape(8.dp))
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = "$activeDurationMinutes min",
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = RichRose
                                                            )
                                                        }
                                                        moodTags.forEach { tag ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .background(Color.White.copy(0.06f), RoundedCornerShape(8.dp))
                                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                            ) {
                                                                Text(
                                                                    text = tag,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = Color.LightGray
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Column {
                                                    val shortExplanation = when {
                                                        activeMood == MoodType.Sensual -> "Ideal para um momento intenso de conexão física e cumplicidade."
                                                        activeMood == MoodType.Funny -> "Ideal para descontrair, rir juntos e esquecer a rotina."
                                                        daysSinceLastSession > 2 -> "Ideal para hoje porque faz $daysSinceLastSession dias desde a sua última sessão."
                                                        else -> "Ideal para um momento tranquilo de conexão e intimidade."
                                                    }
                                                    Text(
                                                        text = shortExplanation,
                                                        fontSize = 12.sp,
                                                        color = Color.LightGray.copy(0.85f),
                                                        lineHeight = 16.sp
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .clickable { showWhyRecommendedSheet = true }
                                                            .padding(vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = "Por que recomendamos isso?",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = GoldAccent
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.Info,
                                                            contentDescription = "Por que recomendamos",
                                                            tint = GoldAccent,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    if (showWhyRecommended) {
                                                        Column(
                                                            modifier = Modifier.padding(bottom = 8.dp),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Text("• ❤️ Vocês estão juntos no momento", fontSize = 11.sp, color = Color.LightGray.copy(0.7f))
                                                            Text("• ✨ Clima perfeito sintonizado para o seu encontro", fontSize = 11.sp, color = Color.LightGray.copy(0.7f))
                                                            Text("• ⚡ Faz $daysSinceLastSession dias desde a última sessão", fontSize = 11.sp, color = Color.LightGray.copy(0.7f))
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(12.dp))
                                                    Button(
                                                        onClick = {
                                                            planToPreview = currentPlan
                                                            showPreviewDialog = true
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(48.dp)
                                                            .testTag("hero_start_button")
                                                    ) {
                                                        Text(
                                                            text = "Começar Agora ❤️",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Card 2: Último Jogo Executado / Continue sua Experiência
                                    val activeSession = com.example.ui.gameengine.SessionConstitution.activeSession
                                    val lastPlayedId = activeSession?.gameId ?: LivingCatalog.recentIds.firstOrNull() ?: "truth_or_dare_extreme"
                                    val lastPlayedItem = LivingCatalog.items.find { it.id == lastPlayedId } ?: LivingCatalog.items.first()

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(350.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color(0xFF281343), Color(0xFF190B2E), Color(0xFF090314))
                                                )
                                            )
                                            .border(
                                                width = 1.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(
                                                        CherryPink.copy(0.4f),
                                                        RichRose.copy(0.3f),
                                                        Color.Transparent
                                                    )
                                                ),
                                                shape = RoundedCornerShape(24.dp)
                                            )
                                            .clickable {
                                                val p1 = partner1Name.ifBlank { "Jogador 1" }
                                                val p2 = partner2Name.ifBlank { "Jogador 2" }
                                                val config = com.example.ui.gameengine.GameSessionConfig(
                                                    players = listOf(
                                                        com.example.ui.gameengine.PlayerConfig("1", p1, p1, "Masculino"),
                                                        com.example.ui.gameengine.PlayerConfig("2", p2, p2, "Feminino")
                                                    ),
                                                    playerOrder = listOf("1", "2"),
                                                    whoStarts = "1"
                                                )
                                                com.example.ui.gameengine.SessionConstitution.activeSession = com.example.ui.gameengine.GameSession(
                                                    gameId = lastPlayedItem.id,
                                                    config = config
                                                )
                                                onNavigateToTab("JOGOS")
                                            }
                                            .testTag("home_last_played_card")
                                    ) {
                                        // Background Glow
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                color = RichRose.copy(0.28f),
                                                radius = size.width * 0.5f,
                                                center = Offset(size.width * 0.85f, size.height * 0.3f)
                                            )
                                            drawCircle(
                                                color = GoldAccent.copy(0.15f),
                                                radius = size.width * 0.4f,
                                                center = Offset(size.width * 0.15f, size.height * 0.8f)
                                            )
                                        }

                                        // Dark Translucent overlay
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color.Black.copy(0.2f),
                                                            Color.Black.copy(0.5f),
                                                            Color.Black.copy(0.85f)
                                                        )
                                                    )
                                                )
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(22.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(40.dp)
                                                                .clip(CircleShape)
                                                                .background(RichRose.copy(0.25f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(lastPlayedItem.icon, fontSize = 22.sp)
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column {
                                                            Text(
                                                                text = if (activeSession != null) "SESSÃO EM ANDAMENTO" else "ÚLTIMO JOGO EXECUTADO",
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 11.sp,
                                                                color = CherryPink,
                                                                letterSpacing = 1.sp
                                                            )
                                                            Text(
                                                                text = "Continue de onde parou",
                                                                fontSize = 11.sp,
                                                                color = Color.LightGray.copy(0.7f)
                                                            )
                                                        }
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(GoldAccent.copy(0.18f))
                                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = if (activeSession != null) "Rodada ${activeSession.currentRound}" else "Recente",
                                                            fontSize = 10.sp,
                                                            color = GoldAccent,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(16.dp))

                                                Text(
                                                    text = lastPlayedItem.title,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 22.sp,
                                                    color = Color.White
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = lastPlayedItem.description,
                                                    fontSize = 13.sp,
                                                    color = Color.LightGray.copy(0.85f),
                                                    lineHeight = 18.sp,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Column {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color.White.copy(0.08f))
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = "${lastPlayedItem.tag} • ${lastPlayedItem.category}",
                                                        fontSize = 11.sp,
                                                        color = Color.White.copy(0.9f),
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(14.dp))

                                                Button(
                                                    onClick = {
                                                        val p1 = partner1Name.ifBlank { "Jogador 1" }
                                                        val p2 = partner2Name.ifBlank { "Jogador 2" }
                                                        val config = com.example.ui.gameengine.GameSessionConfig(
                                                            players = listOf(
                                                                com.example.ui.gameengine.PlayerConfig("1", p1, p1, "Masculino"),
                                                                com.example.ui.gameengine.PlayerConfig("2", p2, p2, "Feminino")
                                                            ),
                                                            playerOrder = listOf("1", "2"),
                                                            whoStarts = "1"
                                                        )
                                                        com.example.ui.gameengine.SessionConstitution.activeSession = com.example.ui.gameengine.GameSession(
                                                            gameId = lastPlayedItem.id,
                                                            config = config
                                                        )
                                                        onNavigateToTab("JOGOS")
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(48.dp)
                                                        .testTag("last_played_continue_button")
                                                ) {
                                                    Text("Continuar Jogo ▶", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ETAPA 2: Expandable "Mais experiências ▾" discrete trigger button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isMoreExperiencesExpanded = !isMoreExperiencesExpanded }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMoreExperiencesExpanded) "Ocultar outras experiências ▲" else "Mais experiências ▾",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.LightGray
                            )
                        }

                        // -------------------------------------------------------------
                        // RECOMENDAÇÃO 2: ATALHOS RÁPIDOS PARA JOGOS E DINÂMICAS
                        // -------------------------------------------------------------
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Jogos & Dinâmicas Rápidas",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "Explorar Todos →",
                                    fontSize = 11.sp,
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onNavigateToTab("EXPLORAR") }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val quickGames = listOf(
                                Triple("💬 Verdade ou Desafio", "Perguntas marcantes e desafios de tirar o fôlego", "truth_or_dare_extreme"),
                                Triple("💎 Leilão de Desejos", "Aposte fichas nos seus desejos", "desire_auction"),
                                Triple("🌶️ Eu Nunca...", "Segredos e confissões reveladas", "never_have_i_ever"),
                                Triple("🎭 Fantasia & Poder", "Cartas de papéis e fantasias", "fantasy_power"),
                                Triple("❤️ Roda da Sintonia", "Sorteios lúdicos e desafios rápidos", "roda_sintonia")
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(quickGames) { (gameTitle, gameDesc, gameId) ->
                                    Card(
                                        modifier = Modifier
                                            .width(170.dp)
                                            .height(115.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                val p1 = partner1Name.ifBlank { "Jogador 1" }
                                                val p2 = partner2Name.ifBlank { "Jogador 2" }
                                                val config = com.example.ui.gameengine.GameSessionConfig(
                                                    players = listOf(
                                                        com.example.ui.gameengine.PlayerConfig("1", p1, p1, "Masculino"),
                                                        com.example.ui.gameengine.PlayerConfig("2", p2, p2, "Feminino")
                                                    ),
                                                    playerOrder = listOf("1", "2"),
                                                    whoStarts = "1"
                                                )
                                                com.example.ui.gameengine.SessionConstitution.activeSession = com.example.ui.gameengine.GameSession(
                                                    gameId = gameId,
                                                    config = config
                                                )
                                                onNavigateToTab("JOGOS")
                                            }
                                            .testTag("quick_game_$gameId"),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF160F30)),
                                        border = BorderStroke(1.dp, Color.White.copy(0.12f)),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = gameTitle,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = gameDesc,
                                                    fontSize = 10.sp,
                                                    color = Color.LightGray.copy(0.7f),
                                                    lineHeight = 13.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Jogar ▶",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RichRose
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // -------------------------------------------------------------
                        // RECOMENDAÇÃO 4: PAINEL DE SINTONIA E CONEXÃO DO CASAL
                        // -------------------------------------------------------------
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .testTag("couple_sintonia_panel"),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0A2A)),
                            border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(RichRose, GoldAccent))),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = RichRose,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Sintonia do Casal",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(RichRose.copy(0.2f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "🔥 Level 4",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CherryPink
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "Índice de Conexão",
                                            fontSize = 11.sp,
                                            color = Color.LightGray.copy(0.7f)
                                        )
                                        Text(
                                            text = "88% Em Sintonia Perfect",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldAccent
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "Momentos Vividos",
                                            fontSize = 11.sp,
                                            color = Color.LightGray.copy(0.7f)
                                        )
                                        Text(
                                            text = "12 Sessões",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Barra de Progresso de Sintonia
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.White.copy(0.1f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.88f)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Brush.horizontalGradient(listOf(RichRose, GoldAccent)))
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    OutlinedButton(
                                        onClick = { selectedTab = 1 },
                                        border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhotoAlbum,
                                            contentDescription = null,
                                            tint = Color.LightGray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Nossa História", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Button(
                                        onClick = { onNavigateToTab("SINTONIA") },
                                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Ver Testes", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }

                        // Animated Expanded choices
                        AnimatedVisibility(
                            visible = isMoreExperiencesExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Escolha outra atmosfera:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                val allChoices = listOf(
                                    Triple("❤️ Nos aproximar", ExperienceIntent.CONNECT, MoodType.Connect),
                                    Triple("🔥 Esquentar o clima", ExperienceIntent.SEDUCE, MoodType.Sensual),
                                    Triple("😂 Dar boas risadas", ExperienceIntent.LAUGH, MoodType.Funny),
                                    Triple("🧠 Conversar", ExperienceIntent.DEEP_CONVERSATION, MoodType.DeepTalk),
                                    Triple("🎭 Experimentar algo novo", ExperienceIntent.TRY_SOMETHING_NEW, MoodType.Fantasy),
                                    Triple("🥂 Receber amigos", ExperienceIntent.CONNECT, MoodType.Party),
                                    Triple("✈️ Jogar à distância", ExperienceIntent.CONNECT, MoodType.Romance)
                                )
                                val choices = allChoices.filter { (label, _, _) ->
                                    when (activeSessionContext?.sessionMode) {
                                        SessionMode.GROUP -> {
                                            label == "😂 Dar boas risadas" || label == "🥂 Receber amigos"
                                        }
                                        SessionMode.REMOTE -> {
                                            label == "😂 Dar boas risadas" || label == "🧠 Conversar" || label == "✈️ Jogar à distância"
                                        }
                                        else -> {
                                            // Casal presencial: hide group-specific and remote-specific tags
                                            label != "🥂 Receber amigos" && label != "✈️ Jogar à distância"
                                        }
                                    }
                                }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(bottom = 16.dp)
                                ) {
                                    choices.forEach { (label, intentVal, moodVal) ->
                                        val isSelected = selectedVibeLabel == label
                                        val cardBorder = if (isSelected) {
                                            BorderStroke(1.5.dp, RichRose)
                                        } else {
                                            BorderStroke(1.dp, Color.White.copy(0.06f))
                                        }
                                        
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedVibeLabel = label
                                                    activeIntent = intentVal
                                                    activeMood = moodVal
                                                    
                                                    // Handle automatic context mapping based on selected vibe
                                                    activeHumanContext = when (label) {
                                                        "🥂 Receber amigos" -> HumanContext.LOCAL_GROUP
                                                        "✈️ Jogar à distância" -> HumanContext.REMOTE_COUPLE
                                                        else -> HumanContext.LOCAL_COUPLE
                                                    }
                                                },
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) Color(0xFF210E34) else Color(0xFF0F0924)
                                            ),
                                            border = cardBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = if (isSelected) Color.White else Color.LightGray
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.CheckCircle,
                                                        contentDescription = null,
                                                        tint = RichRose,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Alternativas de Ritmo:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                listOf(alternativePlan1, alternativePlan2).forEachIndexed { index, alternativePlan ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                            .clickable {
                                                planToPreview = alternativePlan
                                                showPreviewDialog = true
                                            }
                                            .testTag("alternative_experience_card_$index"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0924)),
                                        border = BorderStroke(1.dp, Color.White.copy(0.06f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = alternativePlan.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "Foco: ${alternativePlan.objective}",
                                                    fontSize = 11.sp,
                                                    color = Color.LightGray.copy(0.6f)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(Color.White.copy(0.04f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "⏱ ${alternativePlan.durationTotalMinutes}m",
                                                    fontSize = 11.sp,
                                                    color = GoldAccent,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }


                    } else {
                        // -------------------------------------------------------------
                        // TAB 2: NOSSO ESPAÇO - ÁLBUM / NOSSA HISTÓRIA (Etapa 12)
                        // -------------------------------------------------------------
                        Text(
                            text = "Nossa História",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            ),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        Text(
                            text = "Coleção de lembranças, conquistas e momentos eternizados pelo casal.",
                            fontSize = 12.sp,
                            color = Color.LightGray.copy(0.6f),
                            modifier = Modifier.padding(bottom = 20.dp)
                        )
                        
                        // Beautiful Polaroid Memory Grid (Grid format using standard Rows/Columns)
                        val polaroids = listOf(
                            Triple("❤️ Primeiro jogo", "Início de tudo", "01/06/2026"),
                            Triple("🔥 Primeiro momento intenso", "Conexão quente", "15/06/2026"),
                            Triple("💬 Melhor conversa", "Sintonia de alma", "20/06/2026"),
                            Triple("🎉 30 dias juntos", "Comemoração especial", "01/07/2026"),
                            Triple("📸 Nossa lembrança favorita", "Fugindo da rotina", "05/07/2026"),
                            Triple("🏆 $totalExperiencesCount experiências", "Dupla de mestre", "Sincronizado")
                        )
                        
                        Column(
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(bottom = 32.dp)
                        ) {
                            // Render in pairs
                            polaroids.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    pair.forEach { (title, subtitle, dateStr) ->
                                        // Polaroid container card
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(1.dp, Color.White.copy(0.04f), RoundedCornerShape(12.dp))
                                                .testTag("polaroid_${title.replace(" ", "_")}"),
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFF161224)),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                // Photo Box simulation
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(
                                                            Brush.verticalGradient(
                                                                listOf(Color(0xFF261836), Color(0xFF0F0B18))
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val emoji = title.split(" ").firstOrNull() ?: "⭐"
                                                    Text(text = emoji, fontSize = 42.sp)
                                                }
                                                
                                                Spacer(modifier = Modifier.height(10.dp))
                                                
                                                // Handwriting style typography
                                                Text(
                                                    text = title.substringAfter(" "),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = subtitle,
                                                    fontSize = 10.sp,
                                                    color = Color.LightGray.copy(0.7f),
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = dateStr,
                                                    fontSize = 9.sp,
                                                    color = CherryPink,
                                                    fontWeight = FontWeight.Bold
                                                )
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

        // -------------------------------------------------------------
        // BOTTOM SHEET: PERSONALIZAR (Etapa 3, 4, 5) - Full Screen Overlay
        // -------------------------------------------------------------
        if (showPersonalizeSheet) {
            val personalizeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showPersonalizeSheet = false },
                sheetState = personalizeSheetState,
                containerColor = Color(0xFF130E26),
                contentColor = Color.White,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = RichRose,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ajustes de Sintonia",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        fontSize = 18.sp
                                    )
                                )
                            }
                            Text(
                                text = "Personalize o clima, intensidade e contexto da sua sessão.",
                                fontSize = 11.sp,
                                color = Color.LightGray.copy(0.7f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        IconButton(onClick = { showPersonalizeSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.LightGray)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // LIVE DYNAMIC SINTONIA PREVIEW BANNER
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, RichRose.copy(0.35f), RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF22133D)
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SINTONIA CALCULADA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = CherryPink,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val moodLabel = when (activeMood) {
                                    MoodType.Sensual -> "Clima Sensual"
                                    MoodType.Funny -> "Clima Divertido"
                                    MoodType.Fantasy -> "Fantasia & Ousadia"
                                    MoodType.DeepTalk -> "Conexão Profunda"
                                    else -> "Conexão Romântica"
                                }
                                val intensityText = when(selectedIntensityLevel) {
                                    1 -> "Leve"
                                    2 -> "Moderado"
                                    else -> "Picante"
                                }
                                Text(
                                    text = "$moodLabel • $intensityText",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .background(RichRose.copy(0.2f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("${activeDurationMinutes} min", fontSize = 10.sp, color = RichRose, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(Color.White.copy(0.08f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(if (activeSessionMode == SessionMode.REMOTE) "📱 Remoto" else "👥 Presencial", fontSize = 10.sp, color = Color.LightGray)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(Color.White.copy(0.08f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("${activeParticipants.size} Pessoas", fontSize = 10.sp, color = Color.LightGray)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(RichRose)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val score = when (selectedIntensityLevel) {
                                    1 -> "93%"
                                    2 -> "97%"
                                    else -> "99%"
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("⚡ $score", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Text("Sintonia", fontSize = 8.sp, color = Color.White.copy(0.8f))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 1. Clima & Vibe
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RichRose, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Clima do Momento",
                            fontSize = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val moodOptions = listOf(
                        Triple("🔥 Sensual", MoodType.Sensual, ExperienceIntent.SEDUCE),
                        Triple("😂 Divertido", MoodType.Funny, ExperienceIntent.LAUGH),
                        Triple("❤️ Romântico", MoodType.Connect, ExperienceIntent.CONNECT),
                        Triple("🎭 Fantasia", MoodType.Fantasy, ExperienceIntent.TRY_SOMETHING_NEW),
                        Triple("🧠 Conversa", MoodType.DeepTalk, ExperienceIntent.DEEP_CONVERSATION)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(moodOptions) { (label, moodVal, intentVal) ->
                            val isSelected = activeMood == moodVal
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) RichRose else Color.White.copy(0.06f))
                                    .border(
                                        1.dp,
                                        if (isSelected) Color.White.copy(0.5f) else Color.White.copy(0.1f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        activeMood = moodVal
                                        activeIntent = intentVal
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color.LightGray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 2. Nível de Intensidade
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Whatshot, contentDescription = null, tint = RichRose, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Nível de Intensidade",
                            fontSize = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val intensityLevels = listOf(
                            Pair(1, "🟢 Leve"),
                            Pair(2, "🟡 Moderado"),
                            Pair(3, "🔴 Picante")
                        )
                        intensityLevels.forEach { (level, title) ->
                            val isSel = selectedIntensityLevel == level
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) Color(0xFF33133D) else Color.White.copy(0.04f))
                                    .border(
                                        1.dp,
                                        if (isSel) RichRose else Color.White.copy(0.08f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedIntensityLevel = level }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) Color.White else Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // 3. Tempo disponível
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tempo disponível",
                            fontSize = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    val durationChoices = listOf(
                        "5 min" to 5,
                        "15 min" to 15,
                        "30 min" to 30,
                        "1 hora" to 60,
                        "Sem pressa" to 90
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        durationChoices.forEach { (label, minutes) ->
                            val isSelected = activeDurationMinutes == minutes
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) RichRose else Color.White.copy(0.04f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) RichRose else Color.White.copy(0.08f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        activeDurationMinutes = minutes
                                        humanizedDurationLabel = label
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color.LightGray
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // 4. Modo de Conexão & Estrutura
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = RichRose, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Modo de Conexão",
                            fontSize = 13.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Pair(SessionMode.LOCAL, "👥 Presencial"),
                            Pair(SessionMode.REMOTE, "📱 Remoto")
                        ).forEach { (mode, label) ->
                            val isSelected = activeSessionMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) RichRose else Color.White.copy(0.04f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) Color.White.copy(0.4f) else Color.White.copy(0.08f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { activeSessionMode = mode }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color.LightGray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Group vs Couple Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("❤️ Casal", "🎉 Grupo").forEach { type ->
                            val isSelected = if (type.contains("Casal")) {
                                activeHumanContext != HumanContext.LOCAL_GROUP && activeHumanContext != HumanContext.REMOTE_GROUP
                            } else {
                                activeHumanContext == HumanContext.LOCAL_GROUP || activeHumanContext == HumanContext.REMOTE_GROUP
                            }
                            
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) Color(0xFF2E1338) else Color.White.copy(0.04f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) RichRose else Color.White.copy(0.08f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (type.contains("Casal")) {
                                            activeHumanContext = if (activeSessionMode == SessionMode.REMOTE) {
                                                HumanContext.REMOTE_COUPLE
                                            } else {
                                                HumanContext.LOCAL_COUPLE
                                            }
                                            if (activeParticipants.size > 2) {
                                                activeParticipants = activeParticipants.take(2)
                                            } else if (activeParticipants.size < 2) {
                                                activeParticipants = listOf("Thiago", "Larissa")
                                            }
                                        } else {
                                            activeHumanContext = if (activeSessionMode == SessionMode.REMOTE) {
                                                HumanContext.REMOTE_GROUP
                                            } else {
                                                HumanContext.LOCAL_GROUP
                                            }
                                            if (activeParticipants.size < 3) {
                                                activeParticipants = activeParticipants + "Convidado 1"
                                            }
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else Color.LightGray
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // 5. Participantes do Jogo
                    Text(
                        text = "Participantes da Sessão",
                        fontSize = 13.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeParticipants.forEachIndexed { index, participant ->
                            Box(
                                modifier = Modifier
                                    .background(Color.White.copy(0.08f), RoundedCornerShape(16.dp))
                                    .border(1.dp, Color.White.copy(0.12f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(RichRose),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = participant.take(1).uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    Text(
                                        text = participant,
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (activeParticipants.size > 1) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remover $participant",
                                            tint = Color.LightGray.copy(0.8f),
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable {
                                                    val newList = activeParticipants.toMutableList()
                                                    newList.removeAt(index)
                                                    activeParticipants = newList
                                                    if (newList.size <= 2 && (activeHumanContext == HumanContext.LOCAL_GROUP || activeHumanContext == HumanContext.REMOTE_GROUP)) {
                                                        activeHumanContext = if (activeSessionMode == SessionMode.REMOTE) {
                                                            HumanContext.REMOTE_COUPLE
                                                        } else {
                                                            HumanContext.LOCAL_COUPLE
                                                        }
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    var newParticipantName by remember { mutableStateOf("") }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newParticipantName,
                            onValueChange = { newParticipantName = it },
                            placeholder = { Text("Nome do participante...", color = Color.Gray, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = RichRose,
                                unfocusedBorderColor = Color.White.copy(0.12f),
                                focusedContainerColor = Color.White.copy(0.04f),
                                unfocusedContainerColor = Color.White.copy(0.04f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontSize = 12.sp)
                        )
                        Button(
                            onClick = {
                                if (newParticipantName.isNotBlank()) {
                                    activeParticipants = activeParticipants + newParticipantName.trim()
                                    newParticipantName = ""
                                    if (activeParticipants.size > 2 && activeHumanContext != HumanContext.LOCAL_GROUP && activeHumanContext != HumanContext.REMOTE_GROUP) {
                                        activeHumanContext = if (activeSessionMode == SessionMode.REMOTE) {
                                            HumanContext.REMOTE_GROUP
                                        } else {
                                            HumanContext.LOCAL_GROUP
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Adicionar", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // 6. Horário da Sessão
                    Text(
                        text = "Horário Programado",
                        fontSize = 13.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(0.04f))
                            .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(12.dp))
                            .clickable { showClockDialog = true }
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Horário: ${String.format("%02d:00", activeHour)}",
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text("Alterar ⏱", fontSize = 11.sp, color = CherryPink, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(26.dp))
                    
                    Button(
                        onClick = {
                            activeSessionContext = activeSessionContext?.copy(
                                estimatedDuration = activeDurationMinutes,
                                humanContext = activeHumanContext,
                                sessionMode = if (activeHumanContext == HumanContext.LOCAL_GROUP || activeHumanContext == HumanContext.REMOTE_GROUP) SessionMode.GROUP else activeSessionMode,
                                privacyLevel = activePrivacy,
                                participants = activeParticipants
                            )?.also {
                                persistentSessionContext = it
                            }
                            showPersonalizeSheet = false
                            Toast.makeText(context, "Ajustes de Sintonia atualizados! ✨", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Salvar Ajustes de Sintonia ✨", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // -------------------------------------------------------------
        // BOTTOM SHEET: CONTEXTO SOBERANO DE SESSÃO
        // -------------------------------------------------------------
        if (showContextSheet) {
            ModalBottomSheet(
                onDismissRequest = { showContextSheet = false },
                containerColor = Color(0xFF130E26),
                contentColor = Color.White,
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎯 Contexto Ativo da Sessão",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        IconButton(onClick = { showContextSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar")
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "As diretrizes abaixo regulam a intensidade, atmosfera e o fluxo de recomendações da plataforma neste momento.",
                        fontSize = 12.sp,
                        color = Color.LightGray.copy(0.7f)
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Detail list
                    val details = listOf(
                        Triple(
                            Icons.Default.SportsEsports, 
                            "Modo Ativo", 
                            activeSessionContext?.activeExperienceMode ?: "Seu Momento"
                        ),
                        Triple(
                            Icons.Default.People, 
                            "Participantes", 
                            activeSessionContext?.participants?.joinToString(", ") ?: "Thiago, Larissa"
                        ),
                        Triple(
                            Icons.Default.HourglassEmpty, 
                            "Duração Estimada", 
                            "${activeSessionContext?.estimatedDuration ?: 30} minutos"
                        ),
                        Triple(
                            Icons.Default.Lock, 
                            "Privacidade", 
                            if (activeSessionContext?.privacyLevel == SessionPrivacy.COUPLE_ONLY || activeSessionContext?.privacyLevel == SessionPrivacy.PRIVATE) 
                                "Altamente Privado (Apenas Casal)" 
                            else 
                                "Festa / Público (Grupo)"
                        )
                    )
                    
                    details.forEach { (icon, title, desc) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .background(Color.White.copy(0.04f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = RichRose,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = title,
                                        fontSize = 11.sp,
                                        color = Color.Gray,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = desc,
                                        fontSize = 14.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showContextSheet = false },
                            border = BorderStroke(1.dp, Color.White.copy(0.12f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Fechar", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { 
                                showContextSheet = false
                                showPersonalizeSheet = true 
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.5f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajustar Sessão", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // BOTTOM SHEET: SINTONIA DE RECOMENDAÇÃO
        // -------------------------------------------------------------
        if (showWhyRecommendedSheet) {
            ModalBottomSheet(
                onDismissRequest = { showWhyRecommendedSheet = false },
                containerColor = Color(0xFF130E26),
                contentColor = Color.White,
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✨ Sintonia de Recomendação",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        )
                        IconButton(onClick = { showWhyRecommendedSheet = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar")
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Esta experiência foi sintonizada e selecionada de forma inteligente com base nas seguintes regras soberanas e dados de conexão:",
                        fontSize = 12.sp,
                        color = Color.LightGray.copy(0.7f)
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Why items
                    val reasons = listOf(
                        Triple(
                            Icons.Default.AccessTime,
                            "Horário Perfeito",
                            "Sintonizado para ${String.format("%02d:00", activeHour)}h. Clima ideal para uma atmosfera mais ${if (activeHour in 18..23 || activeHour in 0..5) "íntima e relaxante" else "leve e descontraída"}."
                        ),
                        Triple(
                            Icons.Default.CalendarToday,
                            "Ritmo de Conexão",
                            "Faz $daysSinceLastSession dias desde a última sessão de vocês. Recomendações focadas em reacender a cumplicidade."
                        ),
                        Triple(
                            Icons.Default.Favorite,
                            "Alinhamento de Vibe",
                            "Foco atual em $selectedVibeLabel. Priorizando dinâmicas que ajudam a atingir este objetivo mútuo."
                        ),
                        Triple(
                            Icons.Default.Lock,
                            "Ambiente Seguro",
                            "Sua privacidade está 100% protegida. Todo o processamento foi executado localmente em seu dispositivo."
                        )
                    )
                    
                    reasons.forEach { (icon, title, desc) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .background(Color.White.copy(0.04f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(GoldAccent.copy(0.12f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = title,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = desc,
                                        fontSize = 11.sp,
                                        color = Color.LightGray.copy(0.8f),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = { showWhyRecommendedSheet = false },
                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Entendido", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // DIALOG: EXPERIENCE PREVIEW (Etapa 7)
        // -------------------------------------------------------------
        if (showPreviewDialog && planToPreview != null) {
            val previewPlan = planToPreview!!
            
            androidx.compose.ui.window.Dialog(onDismissRequest = { showPreviewDialog = false }) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .testTag("experience_preview_dialog"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
                    border = BorderStroke(1.dp, RichRose.copy(0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = previewPlan.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${previewPlan.durationTotalMinutes} minutos",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RichRose
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Human Preview flow without spoilers
                        Text(
                            text = "Hoje vocês irão viver:",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "❤️ Diálogo & Sintonia",
                                "🎲 Jogo de Intimidade",
                                "✨ Momento de Carinho",
                                "🌙 Conexão Final"
                            ).forEach { item ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.White.copy(0.03f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = item,
                                        fontSize = 12.sp,
                                        color = Color.LightGray,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Button(
                            onClick = {
                                showPreviewDialog = false
                                vm.loadingBlueprint.value = null
                                vm.loadingPlan.value = previewPlan
                                vm.navigateTo("LOADING")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("preview_confirm_button")
                        ) {
                            Text("Confirmar & Começar ❤️", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        OutlinedButton(
                            onClick = { showPreviewDialog = false },
                            border = BorderStroke(1.dp, Color.White.copy(0.1f)),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Voltar", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // ANALOG CLOCK DIALOG
        // -------------------------------------------------------------
        if (showClockDialog) {
            ClockDialog(
                initialHour = activeHour,
                onDismiss = { showClockDialog = false },
                onConfirm = { hour ->
                    activeHour = hour
                    showClockDialog = false
                }
            )
        }
    }
}

data class ExperienceMemory(
    val date: String,
    val gameId: String,
    val gameName: String,
    val mood: MoodType,
    val goal: ExperienceGoal,
    val participants: List<String>,
    val moment: MomentType,
    val achievements: List<String>,
    val notes: String
)

@Composable
fun ClockDialog(
    initialHour: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedHour12 by remember { mutableStateOf(if (initialHour % 12 == 0) 12 else initialHour % 12) }
    var isPm by remember { mutableStateOf(initialHour >= 12) }

    val computed24Hour = when {
        isPm -> if (selectedHour12 == 12) 12 else selectedHour12 + 12
        else -> if (selectedHour12 == 12) 0 else selectedHour12
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF130E26)),
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(RichRose, GoldAccent.copy(0.4f))))
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Title
                Text(
                    text = "Definir Horário",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Digital Clock Display
                Text(
                    text = String.format("%02d:00", computed24Hour),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    color = RichRose,
                    letterSpacing = 2.sp
                )
                
                Spacer(modifier = Modifier.height(20.dp))
                
                // Analog Clock Face Container
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .background(Color.White.copy(0.04f), CircleShape)
                        .border(1.dp, Color.White.copy(0.08f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Draw Hand with Canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2, size.height / 2)
                        val angleRad = (selectedHour12 - 3) * (Math.PI / 6)
                        val handLength = size.width * 0.35f
                        val endOffset = Offset(
                            x = center.x + cos(angleRad).toFloat() * handLength,
                            y = center.y + sin(angleRad).toFloat() * handLength
                        )
                        
                        // Clock hand line
                        drawLine(
                            color = RichRose,
                            start = center,
                            end = endOffset,
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Clock center pin
                        drawCircle(
                            color = RichRose,
                            radius = 6.dp.toPx(),
                            center = center
                        )
                    }
                    
                    // Position click targets for the 12 hours
                    (1..12).forEach { hour ->
                        val angleRad = (hour - 3) * (Math.PI / 6)
                        val radiusPx = 72.dp // distance from center of clock face
                        
                        val isSelected = selectedHour12 == hour
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(
                                        x = (cos(angleRad) * radiusPx.value).dp,
                                        y = (sin(angleRad) * radiusPx.value).dp
                                    )
                                    .size(32.dp)
                                    .background(
                                        if (isSelected) RichRose else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable {
                                        selectedHour12 = hour
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = hour.toString(),
                                    color = if (isSelected) Color.White else Color.LightGray,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                // Period Selector (AM/PM equivalent in PT-BR)
                Row(
                    modifier = Modifier
                        .background(Color.White.copy(0.05f), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val periodButtonModifier = @Composable { active: Boolean ->
                        Modifier
                            .weight(1f)
                            .background(
                                if (active) RichRose else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(vertical = 8.dp)
                    }
                    
                    Box(
                        modifier = periodButtonModifier(!isPm).clickable { isPm = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Manhã / Tarde",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isPm) Color.White else Color.Gray
                        )
                    }
                    Box(
                        modifier = periodButtonModifier(isPm).clickable { isPm = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Noite / Madrugada",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPm) Color.White else Color.Gray
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Dialog Actions (Confirm/Cancel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color.White.copy(0.12f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { onConfirm(computed24Hour) },
                        colors = ButtonDefaults.buttonColors(containerColor = RichRose),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Confirmar", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePacksTeaserBlock(
    onNavigateToLibrary: () -> Unit
) {
    val featuredPacks = remember {
        com.example.ui.gameengine.ExperiencePackManager.getAllPacks().take(3)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🎁", fontSize = 18.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Novos Packs em Destaque",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            TextButton(onClick = onNavigateToLibrary) {
                Text(
                    text = "Ver Todos →",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CherryPink
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            featuredPacks.forEach { pack ->
                val parseColor = try {
                    Color(android.graphics.Color.parseColor(pack.corPredominante))
                } catch (_: Exception) {
                    CherryPink
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF140C24))
                        .border(1.dp, parseColor.copy(0.35f), RoundedCornerShape(16.dp))
                        .clickable { onNavigateToLibrary() }
                        .padding(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = pack.icone, fontSize = 24.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = pack.nome,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = pack.categoria,
                            fontSize = 10.sp,
                            color = parseColor,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

