package com.example.ui.components.profile

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.VDColorPalette
import com.google.firebase.auth.FirebaseUser

const val GOOGLE_PLAY_SUBSCRIPTIONS_URL = "https://play.google.com/store/account/subscriptions"
const val GOOGLE_PLAY_REFUND_WORKFLOW_URL = "https://support.google.com/googleplay/workflow/9813244"

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

/**
 * Clean four-color vector Google "G" emblem.
 */
@Composable
fun GoogleColorMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = GoogleRed,
            startAngle = 215f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = GoogleYellow,
            startAngle = 145f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = GoogleGreen,
            startAngle = 45f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = GoogleBlue,
            startAngle = -10f,
            sweepAngle = 58f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = GoogleBlue,
            start = Offset(size.width * 0.52f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.6f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Formats a button/header string with the word "Google" rendered in the official four Google brand colors.
 */
fun buildGoogleColoredLabel(
    prefix: String,
    suffix: String = "",
    baseColor: Color = Color(0xFF0F172A)
): AnnotatedString = buildAnnotatedString {
    if (prefix.isNotEmpty()) {
        withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
            append(prefix)
        }
    }
    withStyle(SpanStyle(color = GoogleBlue, fontWeight = FontWeight.Black)) { append("G") }
    withStyle(SpanStyle(color = GoogleRed, fontWeight = FontWeight.Black)) { append("o") }
    withStyle(SpanStyle(color = GoogleYellow, fontWeight = FontWeight.Black)) { append("o") }
    withStyle(SpanStyle(color = GoogleBlue, fontWeight = FontWeight.Black)) { append("g") }
    withStyle(SpanStyle(color = GoogleGreen, fontWeight = FontWeight.Black)) { append("l") }
    withStyle(SpanStyle(color = GoogleRed, fontWeight = FontWeight.Black)) { append("e") }
    if (suffix.isNotEmpty()) {
        withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
            append(suffix)
        }
    }
}

fun openExternalPlayUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            "Não foi possível abrir o link da Google Play neste dispositivo.",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
fun GoogleAccountStatusSection(
    firebaseUser: FirebaseUser?,
    isSigningIn: Boolean,
    isSyncingProfile: Boolean,
    authError: String?,
    onConnectGoogleClick: () -> Unit,
    onSyncNowClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onExitGuestClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = buildGoogleColoredLabel(
                prefix = "☁️ Conta ",
                suffix = " & Modo Online",
                baseColor = VDColorPalette.IceWhite
            ),
            style = com.example.ui.theme.VDTypography.SubTitle,
            fontSize = 17.sp
        )

        if (firebaseUser != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_profile_google_connected"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF102229)),
                border = BorderStroke(1.2.dp, Color(0xFF22C55E).copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E).copy(alpha = 0.18f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Conta Google conectada",
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF22C55E).copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "CONTA GOOGLE CONECTADA",
                                    color = Color(0xFF86EFAC),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "Jogador Conectado",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!firebaseUser.email.isNullOrBlank()) {
                                Text(
                                    text = firebaseUser.email.orEmpty(),
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Modo Online liberado · Perfil pronto para sincronizar na nuvem",
                            color = Color(0xFFBAE6FD),
                            fontSize = 11.5.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSyncNowClick,
                            enabled = !isSyncingProfile,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_profile_sync_cloud"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                        ) {
                            if (isSyncingProfile) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF38BDF8)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CloudSync,
                                    contentDescription = "Sincronizar perfil na nuvem",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSyncingProfile) "Salvando..." else "Sincronizar",
                                color = Color(0xFFE0F2FE),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onSignOutClick,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_profile_google_signout"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF8A80).copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sair da conta Google",
                                tint = Color(0xFFFF8A80),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sair da Conta",
                                color = Color(0xFFFFCDD2),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_profile_guest_upgrade"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161028)),
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFF38BDF8), CherryPink)
                    )
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF38BDF8).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "MODO CONVIDADO (LOCAL)",
                                color = Color(0xFF7DD3FC),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = buildGoogleColoredLabel(
                            prefix = "Conecte sua conta ",
                            suffix = " e libere tudo",
                            baseColor = Color.White
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp
                    )

                    Text(
                        text = "• Jogue Online à distância com amigos em qualquer lugar\n" +
                            "• Salve seu perfil na nuvem e recupere em outro celular\n" +
                            "• Vincule sua assinatura VIP com segurança na Google Play\n" +
                            "• Acesso antecipado ao Mascote e recompensas de fidelidade",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )

                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Button(
                        onClick = onConnectGoogleClick,
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("btn_profile_google_signin"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F172A)
                        )
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Conectando...",
                                color = Color(0xFF0F172A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                        } else {
                            GoogleColorMark(modifier = Modifier.size(21.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = buildGoogleColoredLabel(
                                    prefix = "Conectar Conta ",
                                    baseColor = Color(0xFF0F172A)
                                ),
                                fontSize = 15.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onExitGuestClick,
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_profile_exit_guest"),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFE2E8F0)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sair da conta e voltar para tela de login",
                            tint = Color(0xFFE2E8F0),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sair da Conta (Tela de Login)",
                            color = Color(0xFFE2E8F0),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayStoreBillingAndRefundSection(
    onManageSubscriptionsClick: () -> Unit,
    onOpenRefundPolicyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "💳 Assinatura, Cancelamento & Reembolso",
            style = com.example.ui.theme.VDTypography.SubTitle,
            fontSize = 17.sp,
            color = VDColorPalette.IceWhite
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_play_billing_refund_policy"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF140D22)),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pagamentos e assinaturas do Passe VIP são processados oficialmente pela Google Play. Você pode cancelar a renovação a qualquer momento sem multa em Assinaturas da Google Play, mantendo o acesso até o fim do período vigente. Solicitações de reembolso seguem a Política Oficial de Reembolso do Google Play.",
                    fontSize = 12.sp,
                    color = VDColorPalette.SoftTextSlate,
                    lineHeight = 17.5.sp
                )

                OutlinedButton(
                    onClick = onManageSubscriptionsClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_manage_play_subscriptions"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = GoldAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Subscriptions,
                        contentDescription = "Gerenciar ou cancelar assinatura na Google Play",
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Gerenciar / Cancelar Assinatura (Google Play)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = GoldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                OutlinedButton(
                    onClick = onOpenRefundPolicyClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_play_refund_policy"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = VDColorPalette.IceWhite
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = "Política de Reembolso Google Play",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Política de Reembolso (Google Play)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = VDColorPalette.IceWhite
                    )
                }
            }
        }
    }
}

@Composable
fun AccountDeletionSection(
    isGoogleSignedIn: Boolean,
    onRequestDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isGoogleSignedIn) "🛡️ Exclusão de Conta & Seus Dados" else "🛡️ Seus Dados & Privacidade",
            style = com.example.ui.theme.VDTypography.SubTitle,
            fontSize = 17.sp,
            color = VDColorPalette.IceWhite
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF140D22)),
            border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.28f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isGoogleSignedIn) {
                        "Você tem controle total sobre sua conta (Google Play & LGPD). Ao solicitar a exclusão da conta, apagamos permanentemente seu perfil na nuvem (Firestore), encerramos suas salas online ativas, removemos seu acesso no Firebase e limpamos todos os dados salvos neste dispositivo."
                    } else {
                        "No modo convidado, seu perfil, conquistas, histórico e preferências ficam salvos somente na memória local deste celular. Você pode apagar tudo permanentemente a qualquer momento."
                    },
                    fontSize = 12.sp,
                    color = VDColorPalette.SoftTextSlate,
                    lineHeight = 17.sp
                )

                OutlinedButton(
                    onClick = onRequestDeleteAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(if (isGoogleSignedIn) "btn_delete_account" else "btn_delete_local_data"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFF5252)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGoogleSignedIn) "Excluir Minha Conta e Todos os Dados" else "Excluir Todos os Dados Locais",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFFFF5252)
                    )
                }
            }
        }
    }
}

@Composable
fun AccountDeletionConfirmationDialog(
    isOpen: Boolean,
    isGoogleSignedIn: Boolean,
    isDeleting: Boolean,
    errorMessage: String?,
    onOpenSubscriptions: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        containerColor = Color(0xFF1F1214),
        modifier = Modifier.testTag("dialog_confirm_account_deletion"),
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFFF5252),
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isGoogleSignedIn) "Excluir Conta Permanentemente?" else "Excluir Todos os Dados?",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isGoogleSignedIn) {
                        "Esta ação é irreversível e excluirá permanentemente:\n" +
                            "• Seu perfil sincronizado na nuvem (Firestore)\n" +
                            "• Salas online ativas criadas por você\n" +
                            "• Sua conta de autenticação neste aplicativo\n" +
                            "• Perfil local, histórico e configurações deste celular"
                    } else {
                        "Esta ação apagará permanentemente todo o seu perfil, histórico de partidas, conquistas e configurações salvas neste smartphone. Essa operação não pode ser desfeita."
                    },
                    color = Color.LightGray,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF2B1A10),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Aviso sobre assinaturas Google Play:",
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Excluir sua conta do app não cancela automaticamente assinaturas ativas. Se você possui um plano VIP recorrente, cancele-o antes na Google Play.",
                            color = Color(0xFFFDE68A),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                        TextButton(
                            onClick = onOpenSubscriptions,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("btn_dialog_open_play_subscriptions")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Gerenciar Assinaturas Google Play",
                                color = GoldAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_confirm_delete_all_data")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Excluindo...", fontWeight = FontWeight.Bold, color = Color.White)
                } else {
                    Text(
                        text = if (isGoogleSignedIn) "Excluir Conta" else "Sim, Excluir Tudo",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_cancel_delete_data")
            ) {
                Text("Cancelar", color = Color.LightGray)
            }
        }
    )
}
