package com.example.ui.components.premium

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.example.BuildConfig
import com.example.R
import com.example.domain.billing.PlayBillingManager
import com.example.domain.billing.ProductCatalogState
import com.example.domain.premium.PremiumManager
import com.example.ui.components.legal.LegalPrivacyDialog
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.VDColorPalette
import com.example.ui.theme.VDTypography
import androidx.compose.ui.res.stringResource

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

data class SubscriptionPlan(
    val id: String,
    val title: String,
    val price: String,
    val billingPeriod: String,
    val equivalentMonthly: String? = null,
    val badge: String? = null,
    val savingsTag: String? = null
)

@Composable
fun PremiumPaywallDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    reason: String = "Desbloqueie todos os modos e jogue sem limites!",
    onUnlocked: () -> Unit = {},
    isDebugBuild: Boolean = BuildConfig.DEBUG
) {
    if (!isOpen) return

    val context = LocalContext.current
    var selectedPlanId by remember { mutableStateOf("annual") }
    var showLegalDialogInPaywall by remember { mutableStateOf(false) }
    val isPremium by PremiumManager.isPremium.collectAsState()
    val isTestModeEnabled by PremiumManager.isTestModeEnabled.collectAsState()
    val formattedPrices by PlayBillingManager.formattedPrices.collectAsState()
    val catalogState by PlayBillingManager.catalogState.collectAsState()
    val initiallyPremium = remember { PremiumManager.isPremiumUser() }
    var hasNotifiedUnlock by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (formattedPrices.isEmpty() && PlayBillingManager.isBillingReady()) {
            PlayBillingManager.querySubscriptions()
        }
    }

    LaunchedEffect(isPremium) {
        if (isPremium && !initiallyPremium && !hasNotifiedUnlock) {
            hasNotifiedUnlock = true
            val toastMsg = if (PremiumManager.isTestModeActive()) {
                context.getString(R.string.premium_debug_test_mode_activated_toast)
            } else {
                context.getString(R.string.premium_vip_activated_toast)
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_LONG).show()
            onUnlocked()
            onDismiss()
        }
    }

    fun resolvePlanPrice(productId: String, periodLabel: String): Pair<String, String> {
        val officialPrice = formattedPrices[productId]?.takeIf { it.isNotBlank() }
        return if (officialPrice != null) {
            officialPrice to periodLabel
        } else if (catalogState == ProductCatalogState.LOADING) {
            "Carregando..." to "Google Play"
        } else {
            "Indisponível" to "Google Play"
        }
    }

    val (weeklyPrice, weeklyPeriod) = resolvePlanPrice(PlayBillingManager.PRODUCT_WEEKLY, "/semana")
    val (monthlyPrice, monthlyPeriod) = resolvePlanPrice(PlayBillingManager.PRODUCT_MONTHLY, "/mês")
    val (annualPrice, annualPeriod) = resolvePlanPrice(PlayBillingManager.PRODUCT_ANNUAL, "/ano")

    val plans = listOf(
        SubscriptionPlan(
            id = "weekly",
            title = "Plano Semanal",
            price = weeklyPrice,
            billingPeriod = weeklyPeriod,
            equivalentMonthly = null,
            badge = null,
            savingsTag = null
        ),
        SubscriptionPlan(
            id = "monthly",
            title = "Plano Mensal",
            price = monthlyPrice,
            billingPeriod = monthlyPeriod,
            equivalentMonthly = null,
            badge = "POPULAR ⭐",
            savingsTag = null
        ),
        SubscriptionPlan(
            id = "annual",
            title = "Plano Anual",
            price = annualPrice,
            billingPeriod = annualPeriod,
            equivalentMonthly = null,
            badge = "MELHOR VALOR 👑",
            savingsTag = null
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(VDColorPalette.CarbonBlack)
                .border(
                    BorderStroke(
                        1.5.dp,
                        Brush.verticalGradient(
                            listOf(
                                GoldAccent,
                                VDColorPalette.VibrantRed.copy(alpha = 0.5f),
                                Color(0xFF9333EA).copy(alpha = 0.3f)
                            )
                        )
                    ),
                    RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header com Botão Fechar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldAccent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = "👑", fontSize = 14.sp)
                            Text(
                                text = "ACESSO VIP",
                                color = GoldAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(0.08f))
                            .testTag("btn_close_paywall")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = Color.White.copy(0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Ícone Grande de Coroa
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    GoldAccent.copy(0.3f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "👑", fontSize = 34.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Desbloqueie o Máximo do Jogo",
                    style = VDTypography.HeadlineTitle.copy(fontSize = 20.sp),
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = reason,
                    style = VDTypography.BodyDescription.copy(fontSize = 12.5.sp),
                    textAlign = TextAlign.Center,
                    color = Color.LightGray.copy(0.85f),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // LISTA DE BENEFÍCIOS
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VDColorPalette.DarkSlate.copy(alpha = 0.5f))
                        .border(1.dp, Color.White.copy(0.08f), RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BenefitRow(emoji = "🔥", title = "Modo Hot & Apimentado Liberado", desc = "Acesso a todas as verdades e desafios sem censura.")
                    BenefitRow(emoji = "♾️", title = "Rodadas & Cartas Ilimitadas", desc = "Jogue a noite toda sem limite de cartas por sessão.")
                    BenefitRow(emoji = "🌶️", title = "Níveis de Intensidade 4 e 5", desc = "Desbloqueio de tarefas picantes e extremas.")
                    BenefitRow(emoji = "💰", title = "Modo Leilão do Desejo", desc = "Apostas ousadas com cartelas exclusivas.")
                    BenefitRow(emoji = "✨", title = "Sem Anúncios e 100% Offline", desc = "Diversão garantida onde você estiver.")
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Escolha seu plano:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // LISTA DE PLANOS RESPONSIVOS
                plans.forEach { plan ->
                    val isSelected = plan.id == selectedPlanId
                    PlanSelectionCard(
                        plan = plan,
                        isSelected = isSelected,
                        onClick = { selectedPlanId = plan.id }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Spacer(modifier = Modifier.height(12.dp))

                // BOTÃO DE ASSINATURA / COMPRA
                Button(
                    onClick = {
                        val activity = context.findActivity()
                        if (activity != null) {
                            PlayBillingManager.launchPurchaseFlow(
                                activity = activity,
                                selectedPlanId = selectedPlanId,
                                onError = { errorMessage ->
                                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                                }
                            )
                        } else {
                            Toast.makeText(
                                context,
                                "Não foi possível abrir o pagamento da Google Play nesta tela. Tente novamente.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_subscribe_confirm"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldAccent
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "👑", fontSize = 18.sp)
                        Text(
                            text = "DESBLOQUEAR VIP AGORA",
                            color = Color(0xFF1E1B18),
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Opções Secundárias (Restaurar Compras e Termos)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Restaurar Compras",
                        color = Color.White.copy(0.75f),
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .clickable {
                                Toast.makeText(context, "Consultando compras na Google Play...", Toast.LENGTH_SHORT).show()
                                PlayBillingManager.restorePurchases { found ->
                                    if (found) {
                                        if (!hasNotifiedUnlock) {
                                            hasNotifiedUnlock = true
                                            Toast.makeText(context, "Assinatura VIP ativa e restaurada!", Toast.LENGTH_SHORT).show()
                                            onUnlocked()
                                            onDismiss()
                                        }
                                    } else {
                                        val msg = if (PlayBillingManager.isBillingReady()) {
                                            "Nenhuma assinatura ativa encontrada nesta conta Google."
                                        } else {
                                            "Google Play indisponível no momento. Verifique sua conexão e tente novamente."
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                            .padding(4.dp)
                            .testTag("btn_restore_purchases")
                    )

                    Text(
                        text = "Termos & Privacidade",
                        color = GoldAccent.copy(alpha = 0.9f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable {
                                showLegalDialogInPaywall = true
                            }
                            .padding(4.dp)
                            .testTag("btn_paywall_terms_privacy")
                    )
                }

                if (isDebugBuild) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_debug_vip_test_mode_paywall"),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1F2937).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.premium_debug_test_mode_title),
                                color = GoldAccent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.premium_debug_test_mode_subtitle),
                                color = Color.LightGray.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                            val showingDisable = isTestModeEnabled && !PremiumManager.hasActiveRealSubscription()
                            OutlinedButton(
                                onClick = {
                                    if (showingDisable) {
                                        PremiumManager.setTestModeEnabled(false, isDebugBuild = isDebugBuild)
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.premium_debug_test_mode_deactivated_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        PremiumManager.setTestModeEnabled(true, isDebugBuild = isDebugBuild)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag(
                                        if (showingDisable) "btn_debug_disable_vip_test"
                                        else "btn_debug_enable_vip_test"
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (showingDisable) R.string.premium_debug_test_mode_disable_button
                                        else R.string.premium_debug_test_mode_enable_button
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    LegalPrivacyDialog(
        isOpen = showLegalDialogInPaywall,
        onDismiss = { showLegalDialogInPaywall = false }
    )
}

@Composable
private fun BenefitRow(
    emoji: String,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = emoji, fontSize = 16.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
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

@Composable
private fun PlanSelectionCard(
    plan: SubscriptionPlan,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) GoldAccent else Color.White.copy(0.12f)
    val bgColor = if (isSelected) GoldAccent.copy(0.12f) else VDColorPalette.DarkSlate.copy(0.4f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = true)
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = onClick,
                    modifier = Modifier.size(24.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = GoldAccent,
                        unselectedColor = Color.White.copy(0.4f)
                    )
                )

                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = plan.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (plan.badge != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GoldAccent,
                                contentColor = Color.Black
                            ) {
                                Text(
                                    text = plan.badge,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (plan.savingsTag != null) {
                        Text(
                            text = plan.savingsTag,
                            color = GoldAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (plan.equivalentMonthly != null) {
                        Text(
                            text = plan.equivalentMonthly,
                            color = Color.LightGray.copy(0.75f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = plan.price,
                    color = if (isSelected) GoldAccent else Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    maxLines = 1,
                    modifier = Modifier.testTag("plan_price_${plan.id}")
                )
                Text(
                    text = plan.billingPeriod,
                    color = Color.White.copy(0.5f),
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}
