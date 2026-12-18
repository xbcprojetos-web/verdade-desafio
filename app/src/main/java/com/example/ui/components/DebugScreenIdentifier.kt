package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun formatDebugScreenInfoForCopy(
    fileName: String,
    composableName: String,
    screenInfo: String
): String {
    return buildString {
        appendLine("Arquivo: $fileName")
        appendLine("Composable: $composableName")
        append("Tela / Rota: $screenInfo")
    }
}

/**
 * Componente de inspeção de tela / deploy (DEBUG UI / Assistive Icon).
 * Oculto por padrão. Exibe um ícone discreto na lateral do app (estilo AssistiveTouch do iPhone).
 * As informações de depuração (Arquivo, Composable, Tela) são exibidas SOMENTE ao clicar no ícone.
 */
@Composable
fun DebugScreenIdentifier(
    fileName: String,
    composableName: String,
    screenInfo: String,
    modifier: Modifier = Modifier,
    isDebugBuild: Boolean = com.example.BuildConfig.DEBUG
) {
    if (!isDebugBuild) return

    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var copied by remember(showDialog) { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterEnd
    ) {
        // Ícone flutuante discreto na lateral (Estilo AssistiveTouch do iPhone)
        Box(
            modifier = Modifier
                .padding(end = 4.dp)
                .shadow(elevation = 6.dp, shape = CircleShape)
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f),
                            Color(0xFF1E1B4B).copy(alpha = 0.50f)
                        )
                    )
                )
                .border(
                    BorderStroke(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.25f)
                    ),
                    shape = CircleShape
                )
                .clickable { showDialog = true }
                .testTag("debug_assistive_touch_icon"),
            contentAlignment = Alignment.Center
        ) {
            // Anel interno translúcido estilo AssistiveTouch do iPhone
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f))
                    .border(
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.75f))
                )
            }
        }

        // Modal de Informações de Depuração (Aparece SOMENTE ao clicar)
        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                containerColor = Color(0xFF130E26),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("📱", fontSize = 18.sp)
                            Text(
                                text = "Informações da Tela",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { showDialog = false },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar",
                                tint = Color.LightGray
                            )
                        }
                    }
                },
                text = {
                    SelectionContainer {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF090514), shape = RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(0.1f), shape = RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            DebugItemRow(label = "📄 Arquivo", value = fileName)
                            DebugItemRow(label = "🧩 Composable", value = composableName)
                            DebugItemRow(label = "🧭 Tela / Rota", value = screenInfo)
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val payload = formatDebugScreenInfoForCopy(
                                fileName = fileName,
                                composableName = composableName,
                                screenInfo = screenInfo
                            )
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText("Informações da Tela", payload)
                            )
                            copied = true
                            Toast.makeText(
                                context,
                                "Informações da tela copiadas!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("debug_dialog_copy_button")
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = "Copiar informações da tela",
                            tint = if (copied) Color(0xFF4ADE80) else Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copied) "Copiado!" else "Copiar",
                            color = if (copied) Color(0xFF4ADE80) else Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { showDialog = false },
                        modifier = Modifier.testTag("debug_dialog_close_button")
                    ) {
                        Text("Fechar", color = Color(0xFFEC4899), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

@Composable
private fun DebugItemRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

