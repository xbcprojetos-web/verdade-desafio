package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import com.example.BuildConfig
import com.example.R
import com.example.data.model.CoupleAchievement
import com.example.data.model.CoupleProfile
import com.example.data.model.RelationshipStats
import com.example.data.model.UserProfile
import com.example.domain.profile.*
import com.example.domain.premium.PremiumManager
import com.example.ui.components.premium.PremiumPaywallDialog
import com.example.ui.components.DateMaskTransformation
import com.example.ui.components.formatRawDigitsToDate
import com.example.firebase.AccountAccessPrefs
import com.example.firebase.AccountDeletionResult
import com.example.firebase.FirestoreOnlineRoomRepository
import com.example.firebase.currentFirebaseUserSafe
import com.example.firebase.deleteGoogleAccountCompletely
import com.example.firebase.observeFirebaseAuthStateSafe
import com.example.firebase.onGoogleSignInClicked
import com.example.firebase.signOutGoogleAccount
import com.example.firebase.syncLocalProfileWithCloud
import com.example.ui.components.legal.LegalDialogSection
import com.example.ui.components.legal.LegalPrivacyDialog
import com.example.ui.components.profile.AccountDeletionConfirmationDialog
import com.example.ui.components.profile.AccountDeletionSection
import com.example.ui.components.profile.GOOGLE_PLAY_SUBSCRIPTIONS_URL
import com.example.ui.components.profile.GoogleAccountStatusSection
import com.example.ui.components.profile.PlayStoreBillingAndRefundSection
import com.example.ui.components.profile.openExternalPlayUrl
import com.example.ui.gameengine.LocalRoomSyncEngine
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * SPRINT 5.5 — Tela de Perfil Oficial do Jogador (Meu Perfil)
 * Centrada exclusivamente no jogador (XP, Nível, Conquistas, Partidas, Sequência, Preferências).
 * Removidos completamente: Casal, Grupo, Perfil da Experiência, Motor Global, Relacionamento.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: UserProfile? = null,
    partner: UserProfile? = null,
    stats: RelationshipStats? = null,
    coupleProfile: CoupleProfile? = null,
    achievements: List<CoupleAchievement> = emptyList(),
    onUpdateProfile: (
        userName: String, userNickname: String, userLoveLanguage: String, userPersonality: String,
        userInterests: String, userHobbies: String, timeTogether: String,
        partnerName: String, partnerNickname: String, partnerLanguage: String, partnerPersonality: String,
        partnerInterests: String, partnerHobbies: String, isSimulated: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onSaveCoupleConfig: (
        coupleName: String, anniversaryDate: String, relationshipStyle: String,
        intimacyLevel: Int, emotionalProfile: String, interactionStyle: String, preferredMechanics: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddMemory: (title: String, description: String, iconName: String, date: String) -> Unit = { _, _, _, _ -> },
    onEditMemory: (id: Int, title: String, description: String, iconName: String, date: String) -> Unit = { _, _, _, _, _ -> },
    onDeleteMemory: (id: Int) -> Unit = { _ -> },
    exportedSyncCode: String = "",
    syncStatusSuccess: String? = null,
    syncStatusError: String? = null,
    syncLoading: Boolean = false,
    onExportSyncData: () -> Unit = {},
    onImportSyncData: (String) -> Unit = {},
    onNavigateToSetup: () -> Unit = {},
    onAccountDeletedNavigateWelcome: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    isDebugBuild: Boolean = BuildConfig.DEBUG
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        PlayerProfileManager.init(context)
    }

    val firebaseUser by remember(context) { observeFirebaseAuthStateSafe(context) }
        .collectAsState(initial = currentFirebaseUserSafe(context))
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var isSyncingProfile by remember { mutableStateOf(false) }
    var googleAuthError by remember { mutableStateOf<String?>(null) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deletionError by remember { mutableStateOf<String?>(null) }

    val playerProfile by PlayerProfileManager.playerProfile.collectAsState()
    val statistics by PlayerProfileManager.statistics.collectAsState()
    val preferences by PlayerProfileManager.preferences.collectAsState()
    val playerAchievements by PlayerProfileManager.achievements.collectAsState()
    val isPremium by PremiumManager.isPremium.collectAsState()
    val isTestModeEnabled by PremiumManager.isTestModeEnabled.collectAsState()
    val selectedPlan by PremiumManager.selectedPlan.collectAsState()
    var showPaywallDialog by remember { mutableStateOf(false) }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var legalDialogSection by remember { mutableStateOf(LegalDialogSection.PRIVACY) }
    var showDeleteDataConfirmationDialog by remember { mutableStateOf(false) }

    // Edit form states
    var editName by remember { mutableStateOf(playerProfile?.displayName ?: "Jogador") }
    var editNickname by remember { mutableStateOf(playerProfile?.nickname ?: "") }
    var editAvatar by remember { mutableStateOf(playerProfile?.avatar ?: "🔥") }
    var editBirthDateDigits by remember { mutableStateOf(playerProfile?.birthDate?.filter { it.isDigit() }?.take(8) ?: "") }
    var editGender by remember { mutableStateOf(playerProfile?.gender ?: "Masculino") }
    var editCity by remember { mutableStateOf(playerProfile?.city ?: "") }

    LaunchedEffect(playerProfile) {
        playerProfile?.let {
            editName = it.displayName
            editNickname = it.nickname
            editAvatar = it.avatar
            editBirthDateDigits = it.birthDate.filter { char -> char.isDigit() }.take(8)
            editGender = it.gender
            editCity = it.city
        }
    }

    VerdadeDesafioTheme(atmosphere = GameThemeEngine.currentAtmosphere) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Meu Perfil",
                                color = VDColorPalette.IceWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            Text(
                                text = "Identidade e Progresso do Jogador",
                                color = VDColorPalette.SoftTextSlate,
                                fontSize = 11.sp
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("btn_profile_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = VDColorPalette.IceWhite
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("btn_edit_profile_action")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Editar Perfil",
                                tint = CherryPink
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = VDColorPalette.CarbonBlack)
                )
            },
            containerColor = VDColorPalette.CarbonBlack,
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // =============================================================
                // CARTÃO PRINCIPAL DO JOGADOR
                // =============================================================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF160F24)),
                    border = BorderStroke(1.dp, CherryPink.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Avatar com Glow
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            DeepViolet.copy(alpha = 0.9f),
                                            MidnightPurple
                                        )
                                    )
                                )
                                .border(3.dp, CherryPink, CircleShape)
                        ) {
                            Text(
                                text = playerProfile?.avatar ?: "🔥",
                                fontSize = 42.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Nome & Apelido
                        Text(
                            text = playerProfile?.displayName ?: "Jogador",
                            style = VDTypography.HeadlineTitle.copy(fontSize = 22.sp),
                            fontWeight = FontWeight.Bold,
                            color = VDColorPalette.IceWhite
                        )

                        if (!playerProfile?.nickname.isNullOrBlank()) {
                            Text(
                                text = "@${playerProfile?.nickname}",
                                color = CherryPink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Badges: Gênero, Cidade, Idade/Nascimento
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            // Gênero
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CherryPink.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, CherryPink.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = if (playerProfile?.gender == "Feminino") "👩 Feminino" else "👨 Masculino",
                                    color = CherryPink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            // Data de Nascimento / Idade
                            if (!playerProfile?.birthDate.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DateRange,
                                            contentDescription = null,
                                            tint = VDColorPalette.SoftTextSlate,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = playerProfile?.birthDate ?: "",
                                            color = VDColorPalette.SoftTextSlate,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            // Cidade
                            if (!playerProfile?.city.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = VDColorPalette.SoftTextSlate,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = playerProfile?.city ?: "",
                                        color = VDColorPalette.SoftTextSlate,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Barra de Progresso do Nível & XP
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F0A1A))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nível ${statistics.level}",
                                    color = GoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "${statistics.xp} XP",
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            val currentLevelXpBase = statistics.level * 100
                            val nextLevelXp = (statistics.level + 1) * 100
                            val progress = ((statistics.xp % 100) / 100f).coerceIn(0.1f, 1f)

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = CherryPink,
                                trackColor = Color.White.copy(alpha = 0.1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Botão Editar Perfil
                        OutlinedButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_edit_profile"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = VDColorPalette.IceWhite
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = CherryPink
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Editar Perfil", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // =============================================================
                // CONTA GOOGLE, MODO ONLINE & SINCRONIZAÇÃO NA NUVEM
                // =============================================================
                GoogleAccountStatusSection(
                    firebaseUser = firebaseUser,
                    isSigningIn = isGoogleSigningIn,
                    isSyncingProfile = isSyncingProfile,
                    authError = googleAuthError,
                    onConnectGoogleClick = {
                        googleAuthError = null
                        isGoogleSigningIn = true
                        scope.launch {
                            val signedInUser = onGoogleSignInClicked(
                                context = context,
                                onError = { msg -> googleAuthError = msg }
                            )
                            if (signedInUser != null) {
                                syncLocalProfileWithCloud(context, signedInUser)
                                Toast.makeText(
                                    context,
                                    "Conta Google conectada! Modo Online liberado.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            isGoogleSigningIn = false
                        }
                    },
                    onSyncNowClick = {
                        val currentProfile = playerProfile ?: return@GoogleAccountStatusSection
                        isSyncingProfile = true
                        scope.launch {
                            val res = runCatching {
                                FirestoreOnlineRoomRepository(context).saveUserProfile(
                                    displayName = currentProfile.displayName,
                                    avatarEmoji = currentProfile.avatar,
                                    gender = currentProfile.gender,
                                    physicalPreference = ""
                                )
                            }.getOrElse { Result.failure(it) }
                            isSyncingProfile = false
                            Toast.makeText(
                                context,
                                if (res.isSuccess) "Perfil sincronizado com a nuvem!" else "Não foi possível sincronizar agora.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onSignOutClick = {
                        scope.launch {
                            signOutGoogleAccount(
                                context = context,
                                onBeforeSignOut = {
                                    if (LocalRoomSyncEngine.currentRoom.value != null) {
                                        LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
                                    }
                                }
                            )
                            AccountAccessPrefs.clearAccessChoice(context)
                            Toast.makeText(
                                context,
                                "Você saiu da conta Google.",
                                Toast.LENGTH_SHORT
                            ).show()
                            onAccountDeletedNavigateWelcome()
                        }
                    },
                    onExitGuestClick = {
                        AccountAccessPrefs.clearAccessChoice(context)
                        onAccountDeletedNavigateWelcome()
                    }
                )

                // =============================================================
                // CARTÃO DE ASSINATURA VIP (FREEMIUM / PREMIUM)
                // =============================================================
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPremium) Color(0xFF1E170A) else Color(0xFF1B112B)
                    ),
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(
                            if (isPremium) listOf(GoldAccent, Color(0xFFFFA000))
                            else listOf(VDColorPalette.VibrantRed, VDColorPalette.NeonPurple)
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val isTestModeOnly = isDebugBuild && isTestModeEnabled && !PremiumManager.hasActiveRealSubscription()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(if (isPremium) "👑" else "✨", fontSize = 22.sp)
                                Column {
                                    Text(
                                        text = when {
                                            isTestModeOnly -> stringResource(R.string.premium_debug_test_mode_active_title)
                                            isPremium -> "Membro VIP Ativo"
                                            else -> "Plano Gratuito"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = if (isPremium) GoldAccent else Color.White
                                    )
                                    Text(
                                        text = if (isPremium) "Plano: ${PremiumManager.getPlanDisplayName(selectedPlan)}" else "Acesso limitado a modos básicos",
                                        fontSize = 12.sp,
                                        color = VDColorPalette.SoftTextSlate
                                    )
                                }
                            }
                            if (isPremium) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldAccent.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, GoldAccent)
                                ) {
                                    Text(
                                        text = if (isTestModeOnly) {
                                            stringResource(R.string.premium_debug_test_mode_badge)
                                        } else {
                                            "VIP ATIVO"
                                        },
                                        color = GoldAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isPremium)
                                "Você tem acesso ilimitado a todas as mais de 1.000 cartas, modos apimentados (Hot & Eventos), intensidades 4 e 5 sem travas e partidas infinitas!"
                            else
                                "Desbloqueie agora todos os modos exclusivos, packs quentes, intensidades máximas e jogue quantas rodadas quiser sem limites.",
                            fontSize = 13.sp,
                            color = Color.LightGray.copy(alpha = 0.85f),
                            lineHeight = 18.sp
                        )

                        if (!isPremium || (isDebugBuild && isTestModeEnabled && !PremiumManager.hasActiveRealSubscription())) {
                            Button(
                                onClick = { showPaywallDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_upgrade_vip_profile"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldAccent
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isPremium) {
                                        stringResource(R.string.premium_view_plans_button)
                                    } else {
                                        "👑 ASSINAR PLANO VIP"
                                    },
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (isDebugBuild) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("row_debug_premium_test_mode"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.premium_debug_test_mode_title),
                                        color = GoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = stringResource(R.string.premium_debug_test_mode_subtitle),
                                        color = VDColorPalette.SoftTextSlate,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                                Switch(
                                    checked = isTestModeEnabled,
                                    onCheckedChange = { enabled ->
                                        PremiumManager.setTestModeEnabled(enabled, isDebugBuild = isDebugBuild)
                                        Toast.makeText(
                                            context,
                                            context.getString(
                                                if (enabled) R.string.premium_debug_test_mode_activated_toast
                                                else R.string.premium_debug_test_mode_deactivated_toast
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.testTag("switch_debug_premium_test_mode"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.Black,
                                        checkedTrackColor = GoldAccent
                                    )
                                )
                            }
                        }
                    }
                }

                // =============================================================
                // CARDS DE ESTATÍSTICAS E PROGRESSÃO
                // =============================================================
                Text(
                    text = "📊 Estatísticas do Jogador",
                    style = VDTypography.SubTitle,
                    fontSize = 17.sp,
                    color = VDColorPalette.IceWhite
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Sequência",
                        value = "${statistics.currentStreak} dias",
                        icon = "🔥",
                        color = Color(0xFFF97316),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Partidas",
                        value = "${statistics.totalMatches}",
                        icon = "🎮",
                        color = Color(0xFF3B82F6),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Conquistas",
                        value = "${statistics.achievementsUnlocked}/6",
                        icon = "🏆",
                        color = GoldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                // =============================================================
                // CONQUISTAS DO JOGADOR
                // =============================================================
                Text(
                    text = "🏆 Conquistas Desbloqueadas",
                    style = VDTypography.SubTitle,
                    fontSize = 17.sp,
                    color = VDColorPalette.IceWhite
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    playerAchievements.forEach { ach ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (ach.isUnlocked) Color(0xFF1A1229) else Color(0xFF110C1B)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (ach.isUnlocked) GoldAccent.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.05f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (ach.isUnlocked) GoldAccent.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                                ) {
                                    Text(text = ach.icon, fontSize = 22.sp)
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = ach.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (ach.isUnlocked) VDColorPalette.IceWhite else Color.Gray
                                        )
                                        if (ach.isUnlocked) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = GoldAccent.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "+${ach.xpReward} XP",
                                                    color = GoldAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = ach.description,
                                        fontSize = 12.sp,
                                        color = VDColorPalette.SoftTextSlate
                                    )
                                }

                                Icon(
                                    imageVector = if (ach.isUnlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (ach.isUnlocked) Color(0xFF10B981) else Color.Gray,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // =============================================================
                // PREFERÊNCIAS DO JOGADOR
                // =============================================================
                Text(
                    text = "⚙️ Preferências",
                    style = VDTypography.SubTitle,
                    fontSize = 17.sp,
                    color = VDColorPalette.IceWhite
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF140D22)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PreferenceToggleRow(
                            icon = Icons.Default.VolumeUp,
                            title = "Efeitos Sonoros",
                            subtitle = "Tocar sons durante o jogo e desafios",
                            checked = preferences.soundEffects,
                            onCheckedChange = {
                                val updated = preferences.copy(soundEffects = it)
                                PlayerProfileManager.updatePreferences(updated)
                                com.example.ui.audio.AudioMixer.applyPlayerPreferences(
                                    soundEffectsEnabled = updated.soundEffects,
                                    volume = updated.volume,
                                    vibrationEnabled = updated.vibration
                                )
                                com.example.ui.immersion.AmbientSoundEngine.applyPlayerPreferences(
                                    soundEffectsEnabled = updated.soundEffects,
                                    volume = updated.volume
                                )
                            }
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        PreferenceToggleRow(
                            icon = Icons.Default.Vibration,
                            title = "Vibração Háptica",
                            subtitle = "Feedback tátil ao girar e sortear cartas",
                            checked = preferences.vibration,
                            onCheckedChange = {
                                val updated = preferences.copy(vibration = it)
                                PlayerProfileManager.updatePreferences(updated)
                                com.example.ui.audio.AudioMixer.applyPlayerPreferences(
                                    soundEffectsEnabled = updated.soundEffects,
                                    volume = updated.volume,
                                    vibrationEnabled = updated.vibration
                                )
                            }
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        PreferenceToggleRow(
                            icon = Icons.Default.Animation,
                            title = "Animações Fluídas",
                            subtitle = "Efeitos visuais e transições dinâmicas",
                            checked = preferences.animations,
                            onCheckedChange = {
                                val updated = preferences.copy(animations = it)
                                PlayerProfileManager.updatePreferences(updated)
                            }
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        PreferenceToggleRow(
                            icon = Icons.Default.DarkMode,
                            title = "Modo Escuro / Neon",
                            subtitle = "Tema escuro imersivo otimizado",
                            checked = preferences.darkMode,
                            onCheckedChange = {
                                val updated = preferences.copy(darkMode = it)
                                PlayerProfileManager.updatePreferences(updated)
                            }
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        PreferenceToggleRow(
                            icon = Icons.Default.Notifications,
                            title = "Notificações de Desafios",
                            subtitle = "Lembrete do Desafio Diário",
                            checked = preferences.notifications,
                            onCheckedChange = {
                                val updated = preferences.copy(notifications = it)
                                PlayerProfileManager.updatePreferences(updated)
                            }
                        )
                    }
                }

                // =============================================================
                // ASSINATURA, CANCELAMENTO & POLÍTICA DE REEMBOLSO (GOOGLE PLAY)
                // =============================================================
                PlayStoreBillingAndRefundSection(
                    onManageSubscriptionsClick = {
                        openExternalPlayUrl(context, GOOGLE_PLAY_SUBSCRIPTIONS_URL)
                    },
                    onOpenRefundPolicyClick = {
                        legalDialogSection = LegalDialogSection.REFUND
                        showLegalDialog = true
                    }
                )

                // =============================================================
                // POLÍTICAS & TRANSPARÊNCIA (GOOGLE PLAY & LGPD COMPLIANT)
                // =============================================================
                Text(
                    text = "⚖️ Políticas & Transparência",
                    style = VDTypography.SubTitle,
                    fontSize = 17.sp,
                    color = VDColorPalette.IceWhite
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF140D22)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegalActionRow(
                            icon = "🔒",
                            title = "Política de Privacidade",
                            subtitle = "Modo local, conta Google opcional e LGPD",
                            onClick = {
                                legalDialogSection = LegalDialogSection.PRIVACY
                                showLegalDialog = true
                            },
                            testTag = "btn_open_privacy_policy"
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        LegalActionRow(
                            icon = "📜",
                            title = "Termos de Uso do Jogo",
                            subtitle = "Regras de uso, limites e isenção de responsabilidade",
                            onClick = {
                                legalDialogSection = LegalDialogSection.TERMS
                                showLegalDialog = true
                            },
                            testTag = "btn_open_terms_of_service"
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        LegalActionRow(
                            icon = "💳",
                            title = "Política de Reembolso & Cancelamento",
                            subtitle = "Padrão oficial Google Play Store",
                            onClick = {
                                legalDialogSection = LegalDialogSection.REFUND
                                showLegalDialog = true
                            },
                            testTag = "btn_open_refund_policy"
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                        LegalActionRow(
                            icon = "🔞",
                            title = "Aviso +18 & Consentimento Mútuo",
                            subtitle = "Diretrizes de segurança e respeito na mesa",
                            onClick = {
                                legalDialogSection = LegalDialogSection.SAFETY
                                showLegalDialog = true
                            },
                            testTag = "btn_open_safety_guidelines"
                        )
                    }
                }

                // =============================================================
                // EXCLUSÃO DE CONTA E DADOS (GOOGLE PLAY DATA SAFETY & LGPD)
                // =============================================================
                AccountDeletionSection(
                    isGoogleSignedIn = firebaseUser != null,
                    onRequestDeleteAccount = {
                        deletionError = null
                        showDeleteDataConfirmationDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Versão 2.2.1 (Build 6) • Oficial Google Play",
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.35f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                )
            }
        }
    }

    // =========================================================================
    // DIALOG EDITAR PERFIL
    // =========================================================================
    if (showEditProfileDialog) {
        val defaultAvatars = listOf("🔥", "👑", "🎭", "🦁", "🐺", "⚡", "💎", "🎲", "🚀", "🦄")

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = Color(0xFF1A1229),
            title = {
                Text(
                    text = "Editar Meu Perfil",
                    fontWeight = FontWeight.Bold,
                    color = VDColorPalette.IceWhite,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Escolha o Avatar",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(defaultAvatars) { emoji ->
                            val isSel = emoji == editAvatar
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) CherryPink.copy(0.3f) else Color(0xFF241838))
                                    .border(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) CherryPink else Color.White.copy(0.1f),
                                        shape = CircleShape
                                    )
                                    .clickable { editAvatar = emoji }
                            ) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Nome Completo *") },
                        singleLine = true,
                        colors = editTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                    )

                    OutlinedTextField(
                        value = editNickname,
                        onValueChange = { editNickname = it },
                        label = { Text("Apelido") },
                        singleLine = true,
                        colors = editTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_nickname_input")
                    )

                    // GÊNERO (MASCULINO / FEMININO)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Gênero",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val genders = listOf(
                                Pair("Masculino", "👨 Masculino"),
                                Pair("Feminino", "👩 Feminino")
                            )
                            genders.forEach { (gKey, gLabel) ->
                                val isSel = editGender == gKey
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { editGender = gKey }
                                        .testTag("edit_gender_$gKey"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) CherryPink.copy(alpha = 0.25f) else Color(0xFF130B20),
                                    border = BorderStroke(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) CherryPink else Color.White.copy(alpha = 0.12f)
                                    )
                                ) {
                                    Text(
                                        text = gLabel,
                                        color = if (isSel) Color.White else Color.White.copy(alpha = 0.7f),
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // DATA DE NASCIMENTO / IDADE COM MÁSCARA 00/00/0000
                    OutlinedTextField(
                        value = editBirthDateDigits,
                        onValueChange = { editBirthDateDigits = it.filter { char -> char.isDigit() }.take(8) },
                        label = { Text("Data de Nascimento (00/00/0000)") },
                        placeholder = { Text("00/00/0000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = DateMaskTransformation(),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                tint = CherryPink
                            )
                        },
                        singleLine = true,
                        colors = editTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_birthdate_input")
                    )

                    OutlinedTextField(
                        value = editCity,
                        onValueChange = { editCity = it },
                        label = { Text("Cidade") },
                        singleLine = true,
                        colors = editTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_city_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isNotBlank()) {
                            PlayerProfileManager.updateProfile(
                                displayName = editName,
                                nickname = editNickname,
                                avatar = editAvatar,
                                birthDate = formatRawDigitsToDate(editBirthDateDigits),
                                gender = editGender,
                                city = editCity
                            )
                            if (firebaseUser != null) {
                                scope.launch {
                                    runCatching {
                                        FirestoreOnlineRoomRepository(context).saveUserProfile(
                                            displayName = editName,
                                            avatarEmoji = editAvatar,
                                            gender = editGender,
                                            physicalPreference = ""
                                        )
                                    }
                                }
                            }
                            Toast.makeText(context, "Perfil atualizado com sucesso!", Toast.LENGTH_SHORT).show()
                            showEditProfileDialog = false
                        } else {
                            Toast.makeText(context, "Nome não pode ficar vazio.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                    modifier = Modifier.testTag("btn_save_edited_profile")
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            }
        )
    }

    PremiumPaywallDialog(
        isOpen = showPaywallDialog,
        onDismiss = { showPaywallDialog = false },
        reason = "Desbloqueie o Passe VIP e tenha acesso ilimitado a todas as cartas, modos e recursos do aplicativo!",
        onUnlocked = {
            showPaywallDialog = false
        },
        isDebugBuild = isDebugBuild
    )

    // Diálogo de Políticas de Privacidade e Termos
    LegalPrivacyDialog(
        isOpen = showLegalDialog,
        onDismiss = { showLegalDialog = false },
        initialSection = legalDialogSection
    )

    // Diálogo de Confirmação de Exclusão de Conta e Dados (Google Play Compliant)
    AccountDeletionConfirmationDialog(
        isOpen = showDeleteDataConfirmationDialog,
        isGoogleSignedIn = firebaseUser != null,
        isDeleting = isDeletingAccount,
        errorMessage = deletionError,
        onOpenSubscriptions = {
            openExternalPlayUrl(context, GOOGLE_PLAY_SUBSCRIPTIONS_URL)
        },
        onConfirmDelete = {
            deletionError = null
            if (firebaseUser != null) {
                isDeletingAccount = true
                scope.launch {
                    val result = deleteGoogleAccountCompletely(
                        context = context,
                        onBeforeAuthDelete = {
                            if (LocalRoomSyncEngine.currentRoom.value != null) {
                                LocalRoomSyncEngine.leaveRoomAndAwaitOnlineTeardown()
                            }
                        },
                        onAfterSuccess = {
                            PlayerProfileManager.clearProfile()
                        }
                    )
                    isDeletingAccount = false
                    when (result) {
                        AccountDeletionResult.Success -> {
                            showDeleteDataConfirmationDialog = false
                            Toast.makeText(
                                context,
                                "Sua conta e todos os seus dados foram excluídos permanentemente.",
                                Toast.LENGTH_LONG
                            ).show()
                            onAccountDeletedNavigateWelcome()
                        }
                        AccountDeletionResult.Cancelled -> {
                            deletionError = "Confirmação Google cancelada. Sua conta não foi excluída."
                        }
                        is AccountDeletionResult.Error -> {
                            deletionError = result.message
                        }
                    }
                }
            } else {
                PlayerProfileManager.clearProfile()
                AccountAccessPrefs.clearAccessChoice(context)
                showDeleteDataConfirmationDialog = false
                Toast.makeText(
                    context,
                    "Todos os dados locais foram excluídos com sucesso.",
                    Toast.LENGTH_LONG
                ).show()
                onAccountDeletedNavigateWelcome()
            }
        },
        onDismiss = {
            showDeleteDataConfirmationDialog = false
            deletionError = null
        }
    )
}

@Composable
private fun LegalActionRow(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            ) {
                Text(text = icon, fontSize = 16.sp)
            }
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = VDColorPalette.IceWhite
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = VDColorPalette.SoftTextSlate
                )
            }
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF140D22)),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = icon, fontSize = 22.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Color.White
            )
            Text(
                text = title,
                fontSize = 11.sp,
                color = VDColorPalette.SoftTextSlate
            )
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(CherryPink.copy(alpha = 0.15f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CherryPink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = VDColorPalette.IceWhite
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = VDColorPalette.SoftTextSlate
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = CherryPink,
                uncheckedThumbColor = Color.LightGray,
                uncheckedTrackColor = Color(0xFF221735)
            )
        )
    }
}

@Composable
private fun editTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CherryPink,
    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = CherryPink,
    unfocusedLabelColor = Color.Gray,
    focusedContainerColor = Color(0xFF100A1C),
    unfocusedContainerColor = Color(0xFF100A1C)
)
