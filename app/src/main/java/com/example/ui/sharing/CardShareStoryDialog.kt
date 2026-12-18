package com.example.ui.sharing

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

/**
 * Modal estilizado para exportar cartões com visual de Story / Cartão Postal
 */
@Composable
fun CardShareStoryDialog(
    type: String,
    content: String,
    targetPlayer: String? = null,
    intensity: Int = 2,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTruth = type.equals("Verdade", ignoreCase = true)
    val cardColor = if (isTruth) Color(0xFF1E88E5) else CherryPink
    val iconEmoji = if (isTruth) "🔮" else "🎯"

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF120E24)),
            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("card_share_story_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("✨", fontSize = 18.sp)
                        Text(
                            text = "Compartilhar Cartão",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.LightGray)
                    }
                }

                // Visual Preview Card (Estilo Stories)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF231444),
                                    Color(0xFF130926),
                                    Color(0xFF0A0414)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(listOf(cardColor, GoldAccent)),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Badge do topo
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cardColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, cardColor.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(iconEmoji, fontSize = 14.sp)
                                Text(
                                    text = if (isTruth) "VERDADE REVELADA" else "DESAFIO CORAGEM",
                                    color = cardColor,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.sp
                                )
                                Text("🔥".repeat(intensity.coerceIn(1, 5)), fontSize = 11.sp)
                            }
                        }

                        if (!targetPlayer.isNullOrBlank()) {
                            Text(
                                text = "Para: $targetPlayer",
                                color = GoldAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Texto da Pergunta
                        Text(
                            text = "\"$content\"",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 24.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        // Rodapé do Story
                        Divider(color = Color.White.copy(alpha = 0.1f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Verdade ou Desafio 🥂",
                                color = Color.LightGray.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Você toparia? 👀",
                                color = GoldAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Ações
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            SocialShareManager.shareCardText(
                                context = context,
                                type = type,
                                content = content,
                                targetPlayer = targetPlayer,
                                intensity = intensity
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CherryPink),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_share_card_intent")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = Color.White)
                            Text("Compartilhar no WhatsApp / Stories", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Verdade ou Desafio", "\"$content\" - Verdade ou Desafio")
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Texto copiado para a área de transferência! 📋", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, Color.White.copy(0.2f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Copiar Texto", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal para criar e compartilhar "Cupom de Desafio / Vale do Amor"
 */
@Composable
fun ChallengeCouponDialog(
    giverName: String,
    receiverName: String,
    challengeText: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var validityDays by remember { mutableIntStateOf(7) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF160D2E)),
            border = BorderStroke(1.5.dp, GoldAccent),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("challenge_coupon_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("🎟️", fontSize = 20.sp)
                        Text(
                            text = "Cupom Oficial de Desafio",
                            color = GoldAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.LightGray)
                    }
                }

                // Estilo do Cupom com Picote
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF28144D), Color(0xFF190938))
                            )
                        )
                        .border(1.dp, GoldAccent.copy(0.6f), RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("VALE OFICIAL", color = GoldAccent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                            Text("VÁLIDO POR $validityDays DIAS", color = CherryPink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        Divider(color = GoldAccent.copy(alpha = 0.3f), thickness = 1.dp)

                        Text(
                            text = "De: $giverName",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Para: $receiverName",
                            color = GoldAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Surface(
                            color = Color(0xFF0F0720),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "\"$challengeText\"",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        Text(
                            text = "🔒 Este cupom é um compromisso de carinho e diversão irrevogável.",
                            color = Color.LightGray.copy(alpha = 0.6f),
                            fontSize = 10.sp
                        )
                    }
                }

                // Opções de Validade
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Validade:", color = Color.LightGray, fontSize = 12.sp)
                    listOf(1, 3, 7, 30).forEach { days ->
                        FilterChip(
                            selected = validityDays == days,
                            onClick = { validityDays = days },
                            label = { Text("${days}d") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CherryPink,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Button(
                    onClick = {
                        SocialShareManager.shareChallengeCoupon(
                            context = context,
                            giverName = giverName,
                            receiverName = receiverName,
                            challengeText = challengeText,
                            validityDays = validityDays
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_send_coupon")
                ) {
                    Text("Entregar Cupom ao Parceiro(a) 🎁", color = Color(0xFF120E24), fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
