package com.example.ui.components.legal

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.VDColorPalette

import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.profile.GOOGLE_PLAY_REFUND_WORKFLOW_URL
import com.example.ui.components.profile.GOOGLE_PLAY_SUBSCRIPTIONS_URL
import com.example.ui.components.profile.openExternalPlayUrl

enum class LegalDialogSection(val title: String, val icon: String) {
    PRIVACY("Privacidade", "🔒"),
    TERMS("Termos", "📜"),
    REFUND("Reembolso", "💳"),
    SAFETY("Aviso +18", "🔞")
}

/**
 * Diálogo Oficial de Políticas de Privacidade, Termos de Uso e Diretrizes de Segurança.
 * Em total conformidade com os requisitos da Google Play Store (Data Safety & Play Policy)
 * e leis de privacidade (LGPD/GDPR).
 */
@Composable
fun LegalPrivacyDialog(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    initialSection: LegalDialogSection = LegalDialogSection.PRIVACY
) {
    if (!isOpen) return

    var currentSection by remember(initialSection) { mutableStateOf(initialSection) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .testTag("dialog_legal_privacy"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF130D20),
            border = BorderStroke(1.dp, Color(0xFFD500F9).copy(alpha = 0.35f)),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header com Título e Fechar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = currentSection.icon, fontSize = 24.sp)
                        Column {
                            Text(
                                text = "Políticas & Transparência",
                                fontWeight = FontWeight.Black,
                                fontSize = 17.sp,
                                color = VDColorPalette.IceWhite
                            )
                            Text(
                                text = "Conformidade Google Play & LGPD",
                                fontSize = 11.sp,
                                color = GoldAccent
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_close_legal_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = Color.LightGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Seletor de Abas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E152F), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegalDialogSection.values().forEach { section ->
                        val isSelected = currentSection == section
                        Surface(
                            onClick = { currentSection = section },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) CherryPink else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${section.icon}\n${section.title}",
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Conteúdo Rolável
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (currentSection) {
                        LegalDialogSection.PRIVACY -> PrivacyPolicyContent()
                        LegalDialogSection.TERMS -> TermsOfServiceContent()
                        LegalDialogSection.REFUND -> RefundPolicyContent()
                        LegalDialogSection.SAFETY -> SafetyDisclaimerContent()
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Botão de Entendido
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_confirm_legal")
                ) {
                    Text(
                        text = "Entendido e Ciente",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyPolicyContent() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LegalSectionCard(
            title = "1. Modo Convidado Local & Conta Google Opcional",
            icon = "📱",
            text = "Você pode usar o 'Verdade ou Desafio' no Modo Convidado (100% local, sem envio de dados para servidores) ou conectar sua Conta Google para liberar o Modo Online à distância e salvar seu perfil básico na nuvem (Firebase Auth e Cloud Firestore)."
        )

        LegalSectionCard(
            title = "2. Permissões de Dispositivo e Uso Estrito",
            icon = "🛡️",
            text = "Declaramos total transparência sobre as permissões solicitadas:\n\n" +
                    "• Câmera: Solicitada exclusivamente no momento em que você decide ler um QR Code para entrar na sala local de um amigo. Nenhuma foto ou gravação de vídeo é capturada, armazenada ou compartilhada.\n" +
                    "• Vibração: Utilizada estritamente para retorno háptico (sensorial) durante o giro de roletas e revelação de cartas.\n" +
                    "• Wi-Fi / Internet: Utilizada para salas locais na mesma rede (P2P Local) e, quando você opta pelo Modo Online, para sincronizar rodadas em tempo real via Firebase.\n" +
                    "• Áudio: O aplicativo apenas emite sons sintéticos de jogo. Não acessamos e não gravamos seu microfone."
        )

        LegalSectionCard(
            title = "3. Não Compartilhamento com Terceiros",
            icon = "🚫",
            text = "Não vendemos dados pessoais nem compartilhamos informações com anunciantes ou redes de rastreamento. Quando conectado com sua Conta Google, armazenamos somente seu identificador de usuário, nome/apelido, avatar, gênero e estado temporário da sala online ativa."
        )

        LegalSectionCard(
            title = "4. Direito de Exclusão de Conta e Dados (Google Play & LGPD)",
            icon = "🗑️",
            text = "Você possui controle absoluto sobre sua conta e dados. A qualquer momento, acesse Perfil > 'Excluir Minha Conta e Todos os Dados' para apagar permanentemente seu perfil no Firestore, encerrar salas online ativas, remover sua conta de acesso Firebase e limpar todos os dados locais do aparelho."
        )

        LegalSectionCard(
            title = "5. Contato para Dúvidas",
            icon = "✉️",
            text = "Em caso de dúvidas sobre nossa política de privacidade e boas práticas de segurança, entre em contato através do canal de suporte informado na página oficial do aplicativo na Google Play Store."
        )
    }
}

@Composable
private fun RefundPolicyContent() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LegalSectionCard(
            title = "1. Cobrança Oficial via Google Play",
            icon = "💳",
            text = "Todas as assinaturas e compras do Passe VIP são processadas exclusivamente pelo Google Play Billing e vinculadas à sua conta Google. Não armazenamos dados de cartão de crédito ou bancários no aplicativo."
        )

        LegalSectionCard(
            title = "2. Cancelamento Sem Multa a Qualquer Momento",
            icon = "🔄",
            text = "Você pode cancelar a renovação automática da sua assinatura quando quiser diretamente em Google Play > Pagamentos e assinaturas > Assinaturas. Após o cancelamento, você continua aproveitando os benefícios VIP até o término do período já pago."
        )

        LegalSectionCard(
            title = "3. Política de Reembolso Padrão do Google Play",
            icon = "✅",
            text = "Solicitações de reembolso seguem integralmente a Política Oficial de Reembolso da Google Play Store:\n\n" +
                    "• Em até 48 horas após a compra ou renovação: você pode solicitar reembolso diretamente pelo fluxo oficial de suporte do Google Play.\n" +
                    "• Direito de Arrependimento (Brasil - CDC): pedidos elegíveis dentro do prazo legal também podem ser analisados conforme as diretrizes da Google Play e legislação aplicável.\n" +
                    "• A exclusão da conta no aplicativo não cancela assinaturas automaticamente; lembre-se de cancelar na Google Play."
        )

        Button(
            onClick = { openExternalPlayUrl(context, GOOGLE_PLAY_SUBSCRIPTIONS_URL) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A1D0A)),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_legal_manage_subscriptions")
        ) {
            Text(
                text = "Abrir Assinaturas na Google Play",
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        OutlinedButton(
            onClick = { openExternalPlayUrl(context, GOOGLE_PLAY_REFUND_WORKFLOW_URL) },
            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_legal_request_refund")
        ) {
            Text(
                text = "Solicitar Reembolso no Google Play",
                color = Color(0xFF7DD3FC),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun TermsOfServiceContent() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LegalSectionCard(
            title = "1. Elegibilidade e Classificação Etária",
            icon = "🔞",
            text = "O aplicativo 'Verdade ou Desafio' contém modos de festa, perguntas provocativas e desafios para casais e grupos adultos. O uso é recomendado estritamente para maiores de 18 anos (ou a maioridade legal estabelecida no seu país de residência)."
        )

        LegalSectionCard(
            title = "2. Regra Fundamental: Consentimento Mútuo",
            icon = "🤝",
            text = "O propósito do aplicativo é o entretenimento saudável, conexão e diversão mútua. Todos os jogadores devem consentir livremente com as dinâmicas. Qualquer jogador tem o direito irrevogável de PASSAR A VEZ, RECUSAR UM DESAFIO ou ABANDONAR A RODADA a qualquer instante, sem nenhum tipo de coerção, pressão social ou constrangimento."
        )

        LegalSectionCard(
            title = "3. Bebidas Alcoólicas e Consumo Responsável",
            icon = "🍷",
            text = "Se os participantes optarem por associar desafios a bebidas alcoólicas, o aplicativo desencoraja veementemente o consumo abusivo. O consumo de álcool é expressamente proibido para menores de idade. NUNCA dirija ou opere veículos ou máquinas após consumir bebidas alcoólicas."
        )

        LegalSectionCard(
            title = "4. Isenção de Responsabilidade",
            icon = "⚖️",
            text = "Os desenvolvedores não se responsabilizam por ações, condutas, danos materiais, físicos ou morais decorrentes de atos praticados pelos participantes fora do ambiente digital do aplicativo. O bom senso e o respeito à integridade alheia são de inteira responsabilidade dos usuários."
        )

        LegalSectionCard(
            title = "5. Assinaturas e Compras Digitais",
            icon = "💎",
            text = "As compras e assinaturas do Passe VIP são processadas diretamente pelo ecossistema oficial do Google Play Billing, estando sujeitas aos termos de cancelamento e reembolso da Google Play Store."
        )
    }
}

@Composable
private fun SafetyDisclaimerContent() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF241315)),
            border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("⚠️", fontSize = 20.sp)
                    Text(
                        text = "Diretrizes de Convivência e Segurança",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF5252),
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = "Para garantir uma experiência incrível para todos os participantes, siga estas três regras de ouro da mesa:",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        LegalSectionCard(
            title = "1. 'Não' Significa 'Não'",
            icon = "🛑",
            text = "Se alguém disser que não quer cumprir uma prenda ou responder a uma pergunta íntima, a rodada passa imediatamente. O respeito aos limites físicos e emocionais de cada pessoa vem sempre em primeiro lugar."
        )

        LegalSectionCard(
            title = "2. Privacidade da Mesa",
            icon = "🤐",
            text = "Segredos, revelações e intimidades compartilhadas durante o jogo devem permanecer entre as pessoas presentes na roda, salvo consentimento explícito dos envolvidos."
        )

        LegalSectionCard(
            title = "3. Sem Atividades Perigosas",
            icon = "🛡️",
            text = "Nunca realize atos que coloquem em risco sua integridade física, saúde ou a de terceiros. Nenhum jogo vale sua segurança."
        )
    }
}

@Composable
private fun LegalSectionCard(
    title: String,
    icon: String,
    text: String
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF181024)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = icon, fontSize = 16.sp)
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = VDColorPalette.IceWhite
                )
            }
            Text(
                text = text,
                fontSize = 12.sp,
                color = Color.LightGray.copy(alpha = 0.85f),
                lineHeight = 17.sp
            )
        }
    }
}
