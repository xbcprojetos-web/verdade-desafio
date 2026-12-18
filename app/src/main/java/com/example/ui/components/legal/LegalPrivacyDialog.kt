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

enum class LegalDialogSection(val title: String, val icon: String) {
    PRIVACY("Privacidade", "🔒"),
    TERMS("Termos de Uso", "📜"),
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
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${section.icon} ${section.title}",
                                    fontSize = 11.sp,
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
            title = "1. Arquitetura 100% Offline e Local",
            icon = "📱",
            text = "O aplicativo 'Verdade ou Desafio' adota o modelo Offline-First. Suas preferências, apelidos, histórico de jogatinas, pontuações de XP e conquistas são salvos estritamente no armazenamento local do seu smartphone (memória do aplicativo) e nunca são transmitidos para servidores externos ou bancos de dados remotos."
        )

        LegalSectionCard(
            title = "2. Permissões de Dispositivo e Uso Estrito",
            icon = "🛡️",
            text = "Declaramos total transparência sobre as permissões solicitadas:\n\n" +
                    "• Câmera: Solicitada exclusivamente no momento em que você decide ler um QR Code para entrar na sala local de um amigo. Nenhuma foto ou gravação de vídeo é capturada, armazenada ou compartilhada.\n" +
                    "• Vibração: Utilizada estritamente para retorno háptico (sensorial) durante o giro de roletas e revelação de cartas.\n" +
                    "• Wi-Fi / Rede Local: Utilizada apenas para descoberta de salas de jogo locais entre amigos conectados na mesma rede sem fio (P2P Local).\n" +
                    "• Áudio: O aplicativo apenas emite sons sintéticos de jogo. Não acessamos e não gravamos seu microfone."
        )

        LegalSectionCard(
            title = "3. Não Compartilhamento com Terceiros",
            icon = "🚫",
            text = "Não coletamos dados pessoais para venda, análise de comportamento de terceiros, anunciantes ou plataformas de marketing. Não exibimos anúncios de redes de terceiros que rastreiem seu dispositivo."
        )

        LegalSectionCard(
            title = "4. Direito de Exclusão (LGPD / GDPR)",
            icon = "🗑️",
            text = "Você possui o controle absoluto dos seus dados. A qualquer momento, você pode apagar todo o seu histórico, conquistas e perfil selecionando a opção 'Excluir Todos os Dados Locais' na tela de Perfil. Isso limpará imediatamente todas as informações gravadas no dispositivo."
        )

        LegalSectionCard(
            title = "5. Contato para Dúvidas",
            icon = "✉️",
            text = "Em caso de dúvidas sobre nossa política de privacidade e boas práticas de segurança, entre em contato através do canal de suporte informado na página oficial do aplicativo na Google Play Store."
        )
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
