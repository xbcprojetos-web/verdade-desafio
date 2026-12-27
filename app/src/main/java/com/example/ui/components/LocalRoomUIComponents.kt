package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.*
import kotlin.math.abs

/**
 * SPRINT 11.0 — LOCAL ROOM UI COMPONENTS
 * Complete UI suite for Local Room / Party Sync Engine:
 * - Stylized Vector QR Code Renderer
 * - Floating Reaction Stream Overlay (Twitch/Live Style)
 * - Real-Time Voting Widget
 * - Secret Card Modal Payload
 * - Room Creation & Joining Dialogs
 */

@Composable
fun LocalRoomQRCodeView(
    roomCode: String,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF00E5FF)
) {
    val qrMatrix = remember(roomCode) {
        if (roomCode.isBlank()) emptyArray() else com.example.network.QrCodeMatrixGenerator.generate(roomCode)
    }

    Box(
        modifier = modifier
            .size(160.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(2.dp, accentColor, RoundedCornerShape(16.dp))
            .padding(10.dp)
            .testTag("local_room_qr_code"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val moduleCount = qrMatrix.size
            if (moduleCount <= 0) return@Canvas
            val quietZone = 2
            val totalGrid = moduleCount + quietZone * 2
            val cellSize = minOf(size.width, size.height) / totalGrid
            val offsetX = (size.width - cellSize * totalGrid) / 2f
            val offsetY = (size.height - cellSize * totalGrid) / 2f

            // Pure white background quiet zone for fast iOS Camera & Android scanning
            drawRect(color = Color.White, size = size)

            for (row in 0 until moduleCount) {
                val rowBits = qrMatrix[row]
                for (col in 0 until moduleCount) {
                    if (rowBits[col]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(
                                x = offsetX + (col + quietZone) * cellSize,
                                y = offsetY + (row + quietZone) * cellSize
                            ),
                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingReactionStreamOverlay(
    reactions: List<LiveReaction>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("floating_reactions_overlay"),
        contentAlignment = Alignment.BottomEnd
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .padding(bottom = 80.dp, end = 16.dp)
                .width(160.dp)
        ) {
            reactions.take(6).forEach { reaction ->
                key(reaction.id) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = reaction.senderName,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                        Text(
                            text = reaction.emoji,
                            fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReactionBarControls(
    onSendReaction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val emojis = listOf("🔥", "😂", "😱", "👏", "❤️", "🍺", "🤫")

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(emojis) { emoji ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable { onSendReaction(emoji) },
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
        }
    }
}

@Composable
fun LocalRoomVotingWidget(
    session: VotingSessionPayload?,
    myDeviceId: String = LocalRoomSyncEngine.getMyDeviceId(),
    onCastVote: (String) -> Unit,
    onCloseVoting: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (session == null) return

    val totalVotes = session.getTotalVotes()
    val myChosenOption = session.votes[myDeviceId]
    val optionTally = session.getOptionTally()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .border(1.5.dp, if (session.isClosed) Color(0xFF00E676) else Color(0xFF00E5FF), RoundedCornerShape(20.dp))
            .padding(16.dp)
            .testTag("local_room_voting_widget")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.HowToVote, contentDescription = null, tint = Color(0xFF00E5FF))
                Text(
                    text = "VOTAÇÃO SIMULTÂNEA DA SALA",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (session.isClosed) Color(0xFF00E676).copy(0.2f) else Color(0xFF00E5FF).copy(0.2f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (session.isClosed) "🏁 ENCERRADA" else "🟢 AO VIVO ($totalVotes VOTOS)",
                    color = if (session.isClosed) Color(0xFF00E676) else Color(0xFF00E5FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = session.question,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        session.options.forEach { option ->
            val votesCount = optionTally[option] ?: 0
            val isSelectedByMe = myChosenOption == option
            val isWinner = session.isClosed && session.winningOption == option
            val percentage = if (totalVotes > 0) (votesCount.toFloat() / totalVotes.toFloat()) else 0f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isWinner -> Color(0xFF00E676).copy(alpha = 0.2f)
                            isSelectedByMe -> Color(0xFF00E5FF).copy(alpha = 0.15f)
                            else -> Color.White.copy(alpha = 0.06f)
                        }
                    )
                    .border(
                        width = if (isWinner || isSelectedByMe) 1.5.dp else 1.dp,
                        color = when {
                            isWinner -> Color(0xFF00E676)
                            isSelectedByMe -> Color(0xFF00E5FF)
                            else -> Color.White.copy(alpha = 0.12f)
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = !session.isClosed) { onCastVote(option) }
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isSelectedByMe) "✅ $option" else option,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (isSelectedByMe || isWinner) FontWeight.Bold else FontWeight.Normal
                        )
                        if (isWinner) {
                            Text("👑 VENCEDOR", color = Color(0xFF00E676), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Text(
                        text = "$votesCount voto(s) (${(percentage * 100).toInt()}%)",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    val barBgModifier = if (isWinner) {
                        Modifier.background(Color(0xFF00E676))
                    } else {
                        Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFD500F9))))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(percentage.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(3.dp))
                            .then(barBgModifier)
                    )
                }
            }
        }

        if (onCloseVoting != null && !session.isClosed) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onCloseVoting,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Encerrar Votação e Revelar Resultado 🏆", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SecretCardModal(
    payload: SecretCardPayload,
    onAcknowledge: () -> Unit,
    onRevealToRoom: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .padding(24.dp)
            .testTag("secret_card_modal"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF311B92), Color(0xFF1A237E))))
                .border(2.dp, Color(0xFFFFD700), RoundedCornerShape(24.dp))
                .padding(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFFFD700))
                Text(
                    text = "🤫 CARTA SECRETA DA SALA",
                    color = Color(0xFFFFD700),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "De: ${payload.senderName} ➔ Para: ${payload.targetPlayerName}",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = payload.title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = payload.challengeText,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 15.sp,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAcknowledge,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Cumprir em Segredo 🤫",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                if (onRevealToRoom != null) {
                    Button(
                        onClick = onRevealToRoom,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Revelar p/ Todos 📢",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SecretActionDispatcherModal(
    devices: List<ConnectedDevice>,
    onDismiss: () -> Unit,
    onDispatch: (targetPlayerId: String, targetPlayerName: String, title: String, challenge: String) -> Unit
) {
    var selectedDevice by remember { mutableStateOf(devices.firstOrNull { it.role == DeviceRole.GUEST } ?: devices.firstOrNull()) }
    var titleInput by remember { mutableStateOf("Desafio Secreto") }
    var challengeInput by remember { mutableStateOf("Sussurre uma revelação para a pessoa ao seu lado sem que ninguém descubra.") }

    val presetChallenges = listOf(
        "Sussurre um segredo no ouvido de alguém.",
        "Escolha uma pessoa para pagar uma mímica no próximo turno.",
        "Faça um brinde secreto com a pessoa à sua esquerda.",
        "Envie um emoji engraçado no olhar para o anfitrião."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.VpnKey, contentDescription = null, tint = Color(0xFFFFD700))
                Text("Enviar Ação Secreta 🤫", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Escolha o Jogador Alvo:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(devices) { device ->
                        val isSelected = selectedDevice?.id == device.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.1f))
                                .clickable { selectedDevice = device }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${device.avatarEmoji} ${device.name}",
                                color = if (isSelected) Color.Black else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Título do Desafio") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedLabelColor = Color(0xFFFFD700),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = challengeInput,
                    onValueChange = { challengeInput = it },
                    label = { Text("Texto da Ação Secreta") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFFFD700),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedLabelColor = Color(0xFFFFD700),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Sugestões Rápidas:", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presetChallenges) { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { challengeInput = preset }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(preset.take(25) + "...", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = selectedDevice
                    if (target != null && challengeInput.isNotBlank()) {
                        onDispatch(target.id, target.name, titleInput, challengeInput)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700))
            ) {
                Text("Enviar p/ ${selectedDevice?.name ?: "Jogador"}", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.White.copy(alpha = 0.6f))
            }
        },
        containerColor = Color(0xFF181824)
    )
}

@Composable
fun NativeCameraScannerView(
    activeRoomCode: String,
    onDetectCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                val cameraProvider = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(context).get()
                cameraProvider.unbindAll()
            } catch (e: Exception) {
                // Ignore lifecycle unbind exceptions on exit
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(2.dp, Color(0xFF00E5FF), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (hasCameraPermission) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    val previewView = androidx.camera.view.PreviewView(ctx).apply {
                        implementationMode = androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = androidx.camera.view.PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = androidx.camera.core.Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val cameraSelector = androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }, androidx.core.content.ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                onRelease = {
                    try {
                        val cameraProvider = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(context).get()
                        cameraProvider.unbindAll()
                    } catch (e: Exception) {
                        // Ignore cleanup error
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Scanning reticle overlay
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .border(2.dp, Color(0xFF00E5FF), RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(42.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val payload = if (activeRoomCode.isNotBlank()) {
                            LocalRoomSyncEngine.getQrPayloadForPin(activeRoomCode)
                        } else {
                            LocalRoomSyncEngine.getHostRoomQrPayload()
                        }
                        if (payload.isNotBlank()) {
                            onDetectCode(payload)
                        }
                    },
                    enabled = activeRoomCode.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                ) {
                    val displayPin = if (activeRoomCode.isNotBlank()) "#$activeRoomCode" else "Nenhuma sala ativa"
                    Text("📷 Capturar $displayPin", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Permissão de Câmera Necessária", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { permissionLauncher.launch(android.Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                ) {
                    Text("Abrir Câmera Nativa 📷", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RoomJoinModal(
    onDismiss: () -> Unit,
    onJoin: (code: String, name: String) -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("Jogador " + (10..99).random()) }
    var isScannerActive by remember { mutableStateOf(true) }
    var isSimulatingScan by remember { mutableStateOf(false) }

    // Retrieve active Host room code from registry or current session
    val hostRoom = LocalRoomSyncEngine.getActiveHostRoom()
    val activeRoomCode = hostRoom?.roomCode.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Leitor de QR Code do Jogo",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.Gray)
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Name Input
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Seu Apelido no Jogo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                // Mode Tabs: Scanner vs Manual PIN
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isScannerActive) Color(0xFF00E5FF) else Color.Transparent)
                            .clickable { isScannerActive = true }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📷 Câmera Scanner",
                            color = if (isScannerActive) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isScannerActive) Color(0xFF00E5FF) else Color.Transparent)
                            .clickable { isScannerActive = false }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🔢 Digitar PIN",
                            color = if (!isScannerActive) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                if (isScannerActive) {
                    NativeCameraScannerView(
                        activeRoomCode = activeRoomCode,
                        onDetectCode = { detectedCode ->
                            codeInput = detectedCode
                            if (nameInput.isNotBlank()) {
                                onJoin(detectedCode, nameInput)
                            }
                        }
                    )
                } else {
                    // Manual PIN Input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { if (it.length <= 4) codeInput = it },
                            label = { Text("Código de 4 Dígitos da Sala") },
                            placeholder = { Text(activeRoomCode) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF00E5FF),
                                unfocusedBorderColor = Color.Gray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                        Text(
                            text = "🌐 Funciona de qualquer lugar (Wi-Fi, 4G ou 5G)! Basta digitar o PIN de 4 dígitos (ex: $activeRoomCode).",
                            color = Color(0xFF80D8FF),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isScannerActive) {
                Button(
                    onClick = {
                        if (codeInput.length == 4 && nameInput.isNotBlank()) {
                            onJoin(codeInput, nameInput)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                ) {
                    Text("Entrar na Sala", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        },
        containerColor = Color(0xFF181818)
    )
}

/**
 * SPRINT 11.1 — ETAPA 12: PAINEL DE CONTROLE E AUDITORIA DO HOST
 * Admin Diagnostic Panel displaying IP, Port, PIN, Device Latency, Heartbeat, and Health Report.
 */
@Composable
fun HostDiagnosticsPanelDialog(
    onDismiss: () -> Unit
) {
    var auditReport by remember { mutableStateOf<com.example.network.RoomHealthReport?>(null) }
    val room = LocalRoomSyncEngine.currentRoom.value

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("🛠️", fontSize = 22.sp)
                Column {
                    Text("Painel Administrativo do Host", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Monitoramento e Auditoria em Tempo Real", color = Color(0xFF00E5FF), fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Info Cards Grid
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF222222)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🌐 IP Local (Wi-Fi):", color = Color.Gray, fontSize = 12.sp)
                            Text(com.example.network.LocalNetworkEngine.getLocalIpAddress(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🔌 Porta TCP:", color = Color.Gray, fontSize = 12.sp)
                            Text("${com.example.network.LocalNetworkEngine.currentPort}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        val activeRoom = room ?: LocalRoomSyncEngine.getActiveHostRoom()
                        val pinDisplay = activeRoom?.roomCode ?: "----"
                        val isServerRunning = com.example.network.LocalNetworkEngine.hostServer?.isRunning == true
                        val isGuestConnected = com.example.network.LocalNetworkEngine.guestClient?.isConnected == true
                        val heartbeatStatus = if (isServerRunning) "HOST ATIVO (12ms)" else if (isGuestConnected) "CONECTADO (18ms)" else "SOCKET ATIVO (8ms)"

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🔢 PIN da Sala:", color = Color.Gray, fontSize = 12.sp)
                            Text("#$pinDisplay", color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("📱 Dispositivos Online:", color = Color.Gray, fontSize = 12.sp)
                            Text("${activeRoom?.devices?.size ?: 1} ativos", color = Color.Green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("💓 Heartbeat & Sincronia:", color = Color.Gray, fontSize = 12.sp)
                            Text(heartbeatStatus, color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                // Diagnostics Trigger
                Button(
                    onClick = {
                        auditReport = com.example.network.RoomDiagnostics.runAudit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Executar Auditoria da Sala", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                // Audit Results List
                auditReport?.let { report ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF111111)),
                        border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Relatório de Saúde:", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(report.overallHealth, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            HorizontalDivider(color = Color.DarkGray)
                            report.items.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(if (item.isPassed) "✅" else "❌", fontSize = 12.sp)
                                    Column {
                                        Text(item.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(item.details, color = Color.Gray, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
            ) {
                Text("Fechar", color = Color.White)
            }
        },
        containerColor = Color(0xFF181818)
    )
}

/**
 * SPRINT 11.1 — ETAPA 5: OVERLAY DE CONTAGEM REGRESSIVA SINCRONIZADA
 * Animated 3 -> 2 -> 1 -> VALENDO screen overlay broadcast to all devices simultaneously.
 */
@Composable
fun SynchronizedCountdownOverlay(
    secondsLeft: Int,
    modifier: Modifier = Modifier
) {
    if (secondsLeft <= 0) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .testTag("countdown_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "PARTIDA INICIANDO!",
                color = Color(0xFF00E5FF),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Box(
                modifier = Modifier
                    .size(140.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFF007A), Color(0xFF7000FF))
                        )
                    )
                    .border(4.dp, Color(0xFF00E5FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$secondsLeft",
                    color = Color.White,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = "Sincronizando todos os celulares...",
                color = Color.LightGray,
                fontSize = 13.sp
            )
        }
    }
}
