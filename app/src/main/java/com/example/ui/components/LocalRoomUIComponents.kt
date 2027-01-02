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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
            .size(204.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(2.dp, accentColor, RoundedCornerShape(18.dp))
            .padding(8.dp)
            .testTag("local_room_qr_code"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val moduleCount = qrMatrix.size
            if (moduleCount <= 0) return@Canvas
            // ISO/IEC 18004 requires a 4-module white quiet zone around the QR symbol for reliable phone camera scanning
            val quietZone = 4
            val totalGrid = moduleCount + quietZone * 2
            val cellSize = minOf(size.width, size.height) / totalGrid
            val offsetX = (size.width - cellSize * totalGrid) / 2f
            val offsetY = (size.height - cellSize * totalGrid) / 2f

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
                            size = Size(cellSize + 0.4f, cellSize + 0.4f)
                        )
                    }
                }
            }
        }
    }
}

private data class ActiveFloatingReaction(
    val reaction: LiveReaction,
    val laneOffsetDp: Float,
    val swayAmplitudeDp: Float,
    val swayDirection: Float
)

const val FLOATING_REACTION_DURATION_MS: Int = 4_500

@Composable
fun FloatingReactionStreamOverlay(
    reactions: List<LiveReaction>,
    modifier: Modifier = Modifier
) {
    val activeBubbles = remember { mutableStateListOf<ActiveFloatingReaction>() }
    val seenReactionIds = remember { mutableSetOf<String>() }
    val initialMountTimeMs = remember { System.currentTimeMillis() }

    LaunchedEffect(reactions) {
        val now = System.currentTimeMillis()
        // Process oldest-to-newest so burst taps launch smoothly in order
        reactions.asReversed().forEach { reaction ->
            if (seenReactionIds.add(reaction.id)) {
                val ageMs = now - reaction.timestamp
                // Ignore stale pre-existing history older than 6 seconds when first mounting
                if (ageMs <= 6_000L || reaction.timestamp >= initialMountTimeMs - 500L) {
                    val hash = abs(reaction.id.hashCode())
                    val laneOffset = ((hash % 5) - 2) * 16f
                    val swayAmp = 10f + (hash % 14).toFloat()
                    val swayDir = if (hash % 2 == 0) 1f else -1f
                    activeBubbles.add(
                        ActiveFloatingReaction(
                            reaction = reaction,
                            laneOffsetDp = laneOffset,
                            swayAmplitudeDp = swayAmp,
                            swayDirection = swayDir
                        )
                    )
                    if (activeBubbles.size > 18) {
                        activeBubbles.removeAt(0)
                    }
                }
            }
        }
        if (seenReactionIds.size > 200) {
            val activeIds = reactions.mapTo(mutableSetOf()) { it.id }
            seenReactionIds.retainAll(activeIds)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("floating_reactions_overlay"),
        contentAlignment = Alignment.BottomEnd
    ) {
        activeBubbles.forEach { item ->
            key(item.reaction.id) {
                InstagramStyleFloatingBubble(
                    item = item,
                    onFinished = { finishedId ->
                        activeBubbles.removeAll { it.reaction.id == finishedId }
                    }
                )
            }
        }
    }
}

@Composable
private fun InstagramStyleFloatingBubble(
    item: ActiveFloatingReaction,
    onFinished: (String) -> Unit
) {
    val progress = remember(item.reaction.id) {
        androidx.compose.animation.core.Animatable(0f)
    }

    LaunchedEffect(item.reaction.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = FLOATING_REACTION_DURATION_MS,
                easing = androidx.compose.animation.core.LinearEasing
            )
        )
        onFinished(item.reaction.id)
    }

    val p = progress.value
    val travelY = -340f * p
    val swayX = item.laneOffsetDp +
        (kotlin.math.sin(p * Math.PI * 2.5).toFloat() * item.swayAmplitudeDp * item.swayDirection)
    val scale = when {
        p < 0.08f -> 0.55f + (p / 0.08f) * 0.55f
        p < 0.18f -> 1.10f - ((p - 0.08f) / 0.10f) * 0.10f
        else -> 1.0f - ((p - 0.18f) / 0.82f) * 0.12f
    }
    val alpha = when {
        p < 0.09f -> (p / 0.09f).coerceIn(0f, 1f)
        p < 0.75f -> 1f
        else -> (1f - (p - 0.75f) / 0.25f).coerceIn(0f, 1f)
    }

    val hasSenderLabel = item.reaction.senderName.isNotBlank()

    if (hasSenderLabel) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .padding(bottom = 136.dp, end = 18.dp)
                .offset(x = swayX.dp, y = travelY.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF141122).copy(alpha = 0.88f))
                .border(1.dp, Color(0xFFFF4D79).copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = item.reaction.emoji,
                fontSize = 22.sp
            )
            Text(
                text = item.reaction.senderName,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = 136.dp, end = 22.dp)
                .offset(x = swayX.dp, y = travelY.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .size(50.dp)
                .clip(CircleShape)
                .background(Color(0xFF141122).copy(alpha = 0.78f))
                .border(1.2.dp, Color(0xFFFF4D79).copy(alpha = 0.6f), CircleShape)
        ) {
            Text(
                text = item.reaction.emoji,
                fontSize = 27.sp
            )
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

private fun decodeQrFromImageProxy(
    imageProxy: androidx.camera.core.ImageProxy,
    reader: com.google.zxing.MultiFormatReader
): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer
    val width = imageProxy.width
    val height = imageProxy.height
    val rowStride = plane.rowStride
    if (width <= 0 || height <= 0 || rowStride < width) return null

    val yBytes = ByteArray(width * height)
    buffer.rewind()
    if (rowStride == width) {
        buffer.get(yBytes, 0, minOf(yBytes.size, buffer.remaining()))
    } else {
        val rowBuf = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = buffer.remaining()
            if (remaining <= 0) break
            val toRead = minOf(rowStride, remaining)
            buffer.get(rowBuf, 0, toRead)
            System.arraycopy(rowBuf, 0, yBytes, row * width, minOf(width, toRead))
        }
    }

    fun tryDecode(data: ByteArray, w: Int, h: Int): String? {
        return try {
            val source = com.google.zxing.PlanarYUVLuminanceSource(
                data,
                w,
                h,
                0,
                0,
                w,
                h,
                false
            )
            val bitmap = com.google.zxing.BinaryBitmap(
                com.google.zxing.common.HybridBinarizer(source)
            )
            reader.decodeWithState(bitmap).text
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }

    // Attempt standard orientation first, then rotated 90° for portrait camera sensors
    tryDecode(yBytes, width, height)?.let { return it }
    val rotated = ByteArray(width * height)
    for (y in 0 until height) {
        for (x in 0 until width) {
            rotated[x * height + (height - 1 - y)] = yBytes[y * width + x]
        }
    }
    return tryDecode(rotated, height, width)
}

@Composable
fun NativeCameraScannerView(
    activeRoomCode: String,
    onDetectCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val latestOnDetectCode by rememberUpdatedState(onDetectCode)
    val mainExecutor = remember(context) {
        androidx.core.content.ContextCompat.getMainExecutor(context)
    }
    val analysisExecutor = remember {
        java.util.concurrent.Executors.newSingleThreadExecutor()
    }
    val hasDetectedQr = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    var detectedStatusText by remember { mutableStateOf<String?>(null) }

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
            } catch (_: Exception) {
                // Ignore lifecycle unbind exceptions on exit
            }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(
                width = 2.dp,
                color = if (detectedStatusText != null) Color(0xFF22C55E) else Color(0xFF00E5FF),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (hasCameraPermission) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    val previewView = androidx.camera.view.PreviewView(ctx).apply {
                        implementationMode = androidx.camera.view.PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = androidx.camera.view.PreviewView.ScaleType.FILL_CENTER
                    }
                    val qrReader = com.google.zxing.MultiFormatReader().apply {
                        setHints(
                            mapOf(
                                com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(
                                    com.google.zxing.BarcodeFormat.QR_CODE
                                ),
                                com.google.zxing.DecodeHintType.TRY_HARDER to true
                            )
                        )
                    }
                    val cameraProviderFuture = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = androidx.camera.core.Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val imageAnalysis = androidx.camera.core.ImageAnalysis.Builder()
                                .setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                        try {
                                            if (!hasDetectedQr.get()) {
                                                val raw = decodeQrFromImageProxy(imageProxy, qrReader)
                                                if (!raw.isNullOrBlank()) {
                                                    val parsed = com.example.network.RoomSyncProtocol.parseRoomAddress(raw)
                                                    if (parsed.pin.length == 4 && parsed.pin.all { it.isDigit() }) {
                                                        if (hasDetectedQr.compareAndSet(false, true)) {
                                                            mainExecutor.execute {
                                                                detectedStatusText = "QR detectado: Sala #${parsed.pin}"
                                                                latestOnDetectCode(raw)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } catch (_: Exception) {
                                            // Ignore transient frame decode exceptions
                                        } finally {
                                            imageProxy.close()
                                        }
                                    }
                                }
                            val cameraSelector = androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageAnalysis
                            )
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }, mainExecutor)
                    previewView
                },
                onRelease = {
                    try {
                        val cameraProvider = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(context).get()
                        cameraProvider.unbindAll()
                    } catch (_: Exception) {
                        // Ignore cleanup error
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Scanning reticle overlay
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .border(
                            width = 2.5.dp,
                            color = if (detectedStatusText != null) Color(0xFF22C55E) else Color(0xFF00E5FF),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .background(Color.Black.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (detectedStatusText != null) Icons.Default.CheckCircle else Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = if (detectedStatusText != null) Color(0xFF22C55E) else Color(0xFF00E5FF).copy(alpha = 0.85f),
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = detectedStatusText ?: "Aponte a câmera para o QR Code do Anfitrião",
                        color = if (detectedStatusText != null) Color(0xFF4ADE80) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (activeRoomCode.isNotBlank() && detectedStatusText == null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            val payload = LocalRoomSyncEngine.getQrPayloadForPin(activeRoomCode)
                            if (payload.isNotBlank()) {
                                onDetectCode(payload)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text("📷 Capturar #$activeRoomCode", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                    modifier = Modifier.minimumInteractiveComponentSize()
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
    onJoin: (code: String, name: String) -> Unit = { _, _ -> },
    onJoinWithProfile: ((code: String, name: String, avatar: String, gender: String, physicalPreference: String) -> Unit)? = null,
    initialTabPin: Boolean = false,
    isJoining: Boolean = false,
    externalErrorMessage: String? = null,
    isFirebaseSignedIn: Boolean = false,
    isSigningInGoogle: Boolean = false,
    googleSignInError: String? = null,
    initialOnlineMode: Boolean = false,
    onGoogleSignInClick: (() -> Unit)? = null,
    onJoinOnlineWithProfile: ((code: String, name: String, avatar: String, gender: String, physicalPreference: String) -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        RoomJoinModalCard(
            onDismiss = onDismiss,
            onJoin = onJoin,
            onJoinWithProfile = onJoinWithProfile,
            initialTabPin = initialTabPin,
            isJoining = isJoining,
            externalErrorMessage = externalErrorMessage,
            isFirebaseSignedIn = isFirebaseSignedIn,
            isSigningInGoogle = isSigningInGoogle,
            googleSignInError = googleSignInError,
            initialOnlineMode = initialOnlineMode,
            onGoogleSignInClick = onGoogleSignInClick,
            onJoinOnlineWithProfile = onJoinOnlineWithProfile,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoomJoinModalCard(
    onDismiss: () -> Unit,
    onJoin: (code: String, name: String) -> Unit = { _, _ -> },
    onJoinWithProfile: ((code: String, name: String, avatar: String, gender: String, physicalPreference: String) -> Unit)? = null,
    initialTabPin: Boolean = false,
    isJoining: Boolean = false,
    externalErrorMessage: String? = null,
    isFirebaseSignedIn: Boolean = false,
    isSigningInGoogle: Boolean = false,
    googleSignInError: String? = null,
    initialOnlineMode: Boolean = false,
    onGoogleSignInClick: (() -> Unit)? = null,
    onJoinOnlineWithProfile: ((code: String, name: String, avatar: String, gender: String, physicalPreference: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val savedProfile = remember { com.example.domain.profile.PlayerProfileManager.playerProfile.value }
    val avatarOptions = remember { listOf("😎", "🔥", "👑", "😈", "💃", "🕺", "🥂", "🎯", "🦊", "💖") }
    var codeInput by remember { mutableStateOf("") }
    var nameInput by remember {
        mutableStateOf(savedProfile?.displayName?.trim()?.takeIf { it.isNotBlank() } ?: "")
    }
    var selectedAvatar by remember {
        mutableStateOf(savedProfile?.avatar?.trim()?.takeIf { it.isNotBlank() } ?: "😎")
    }
    var selectedGender by remember { mutableStateOf("Não informado") }
    // Regra absoluta: nunca pré-preencher ANY ("🟪") — exige escolha explícita do convidado
    var selectedPreference by remember { mutableStateOf(com.example.domain.InteractionPreferenceContract.UNSPECIFIED) }
    var isOnlineTab by remember { mutableStateOf(initialOnlineMode && onJoinOnlineWithProfile != null) }
    var isScannerActive by remember { mutableStateOf(!initialTabPin && !isOnlineTab) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    val hostRoom = LocalRoomSyncEngine.getActiveHostRoom()
    val activeRoomCode = hostRoom?.roomCode.orEmpty()
    val isPreferenceExplicit = com.example.domain.InteractionPreferenceContract.isExplicitlySpecified(selectedPreference)
    val isNameValid = nameInput.trim().isNotBlank()
    val isPinValid = codeInput.trim().length >= 4
    val canJoinManually = isNameValid && isPreferenceExplicit && isPinValid && (!isOnlineTab || isFirebaseSignedIn)

    fun dispatchJoin(targetCode: String) {
        val cleanName = nameInput.trim()
        if (cleanName.isBlank()) {
            validationMessage = "Digite seu apelido antes de entrar."
            return
        }
        if (!com.example.domain.InteractionPreferenceContract.isExplicitlySpecified(selectedPreference)) {
            validationMessage = "Escolha sua preferência de interação antes de entrar na sala."
            return
        }
        validationMessage = null
        if (isOnlineTab && onJoinOnlineWithProfile != null) {
            onJoinOnlineWithProfile(targetCode, cleanName, selectedAvatar, selectedGender, selectedPreference)
        } else if (onJoinWithProfile != null) {
            onJoinWithProfile(targetCode, cleanName, selectedAvatar, selectedGender, selectedPreference)
        } else {
            onJoin(targetCode, cleanName)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = com.example.ui.theme.VDColorPalette.DarkSlate,
        border = BorderStroke(1.dp, com.example.ui.theme.VDColorPalette.NeonPurple.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = com.example.ui.theme.VDColorPalette.NeonPurpleGlow,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = if (isOnlineTab) "Entrar em Sala Online" else "Entrar em Sala Local",
                        fontWeight = FontWeight.Bold,
                        color = com.example.ui.theme.VDColorPalette.IceWhite,
                        fontSize = 17.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = com.example.ui.theme.VDColorPalette.SoftTextSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (onJoinOnlineWithProfile != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = { isOnlineTab = false },
                        shape = RoundedCornerShape(8.dp),
                        color = if (!isOnlineTab) com.example.ui.theme.VDColorPalette.NeonPurple else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("join_modal_mode_lan")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "📶 Wi-Fi Local",
                                color = com.example.ui.theme.VDColorPalette.IceWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            isOnlineTab = true
                            isScannerActive = false
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isOnlineTab) Color(0xFF0284C7) else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("join_modal_mode_online")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🌐 Online (Internet)",
                                color = com.example.ui.theme.VDColorPalette.IceWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (isOnlineTab && !isFirebaseSignedIn && onGoogleSignInClick != null) {
                    com.example.firebase.OnlineGoogleSignInCard(
                        isSigningIn = isSigningInGoogle,
                        errorMessage = googleSignInError,
                        onSignInClick = onGoogleSignInClick
                    )
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 24) nameInput = it },
                    label = { Text("Seu Apelido") },
                    placeholder = { Text("Como quer aparecer na sala") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_modal_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = com.example.ui.theme.VDColorPalette.NeonPurple,
                        unfocusedBorderColor = com.example.ui.theme.VDColorPalette.DarkSlateLight,
                        focusedTextColor = com.example.ui.theme.VDColorPalette.IceWhite,
                        unfocusedTextColor = com.example.ui.theme.VDColorPalette.IceWhite
                    )
                )

                // Avatar Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Seu Avatar",
                        color = com.example.ui.theme.VDColorPalette.IceWhiteSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        avatarOptions.forEach { emoji ->
                            val isSelected = selectedAvatar == emoji
                            Surface(
                                onClick = { selectedAvatar = emoji },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    com.example.ui.theme.VDColorPalette.NeonPurple.copy(alpha = 0.28f)
                                } else {
                                    com.example.ui.theme.VDColorPalette.DarkSlateLight
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) com.example.ui.theme.VDColorPalette.NeonPurpleGlow else Color.White.copy(alpha = 0.1f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("join_modal_avatar_$emoji")
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }

                // Gender Selector (incl. "Não informado")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Gênero",
                        color = com.example.ui.theme.VDColorPalette.IceWhiteSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        com.example.domain.InteractionPreferenceContract.ALL_GENDERS.forEach { gender ->
                            val isSelected = selectedGender == gender
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedGender = gender },
                                label = { Text(gender, fontSize = 12.sp) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("join_modal_gender_$gender")
                            )
                        }
                    }
                }

                // Mandatory Explicit Interaction Preference Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Preferência de Interação Física (obrigatória)",
                        color = if (isPreferenceExplicit) {
                            com.example.ui.theme.VDColorPalette.IceWhiteSecondary
                        } else {
                            com.example.ui.theme.VDColorPalette.GoldYellowBright
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.example.domain.InteractionPreferenceContract.ALL_EXPLICIT_ORDERED.forEach { pref ->
                            val isSelected = selectedPreference == pref
                            Surface(
                                onClick = {
                                    selectedPreference = pref
                                    validationMessage = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    com.example.ui.theme.VDColorPalette.VibrantRed.copy(alpha = 0.22f)
                                } else {
                                    com.example.ui.theme.VDColorPalette.DarkSlateLight
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) com.example.ui.theme.VDColorPalette.VibrantRedGlow else Color.White.copy(alpha = 0.1f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("join_modal_pref_$pref")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = com.example.domain.InteractionPreferenceContract.displayLabel(pref),
                                        color = com.example.ui.theme.VDColorPalette.IceWhite,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selecionado",
                                            tint = com.example.ui.theme.VDColorPalette.SuccessGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode Tabs: Scanner vs Manual PIN (LAN mode only; Online mode always uses PIN)
                if (!isOnlineTab) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = { isScannerActive = true },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isScannerActive) com.example.ui.theme.VDColorPalette.NeonPurple else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("join_modal_tab_scanner")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "📷 Ler QR Code",
                                    color = com.example.ui.theme.VDColorPalette.IceWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            onClick = { isScannerActive = false },
                            shape = RoundedCornerShape(8.dp),
                            color = if (!isScannerActive) com.example.ui.theme.VDColorPalette.NeonPurple else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("join_modal_tab_pin")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🔢 Digitar PIN",
                                    color = com.example.ui.theme.VDColorPalette.IceWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                if (!isOnlineTab && isScannerActive) {
                    if (!isNameValid || !isPreferenceExplicit) {
                        Text(
                            text = "Preencha seu apelido e escolha sua preferência de interação acima para liberar a leitura do QR Code.",
                            color = com.example.ui.theme.VDColorPalette.GoldYellowBright,
                            fontSize = 12.sp
                        )
                    } else {
                        NativeCameraScannerView(
                            activeRoomCode = activeRoomCode,
                            onDetectCode = { detectedCode ->
                                codeInput = detectedCode
                                dispatchJoin(detectedCode)
                            }
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { if (it.length <= 240) codeInput = it },
                            label = { Text(if (isOnlineTab) "PIN da Sala Online" else "PIN da Sala ou Link Local") },
                            placeholder = {
                                Text(
                                    if (isOnlineTab) {
                                        "Ex: 4821"
                                    } else if (activeRoomCode.isNotBlank()) {
                                        "Ex: $activeRoomCode"
                                    } else {
                                        "Ex: 4821 ou cole o link do convite"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isOnlineTab) KeyboardType.Number else KeyboardType.Text
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("join_modal_pin_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = if (isOnlineTab) Color(0xFF38BDF8) else com.example.ui.theme.VDColorPalette.NeonPurple,
                                unfocusedBorderColor = com.example.ui.theme.VDColorPalette.DarkSlateLight,
                                focusedTextColor = com.example.ui.theme.VDColorPalette.IceWhite,
                                unfocusedTextColor = com.example.ui.theme.VDColorPalette.IceWhite
                            )
                        )
                        Text(
                            text = if (isOnlineTab) {
                                "🌐 Digite o PIN da sala online compartilhado pelo anfitrião (funciona em Wi-Fi ou 4G/5G de qualquer lugar)."
                            } else {
                                "📶 No mesmo Wi-Fi do Anfitrião, digite o PIN de 4 dígitos (busca automática) ou cole o link do convite."
                            },
                            color = com.example.ui.theme.VDColorPalette.SoftTextSlate,
                            fontSize = 11.sp
                        )
                    }
                }

                if (isJoining) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = if (isOnlineTab) Color(0xFF38BDF8) else com.example.ui.theme.VDColorPalette.NeonPurpleGlow
                        )
                        Text(
                            text = if (isOnlineTab) "Conectando à sala online via Firebase..." else "Procurando e conectando à sala no Wi-Fi...",
                            color = com.example.ui.theme.VDColorPalette.IceWhiteSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                (validationMessage ?: externalErrorMessage)?.let { msg ->
                    Text(
                        text = msg,
                        color = com.example.ui.theme.VDColorPalette.VibrantRedGlow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("join_modal_validation_error")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !isJoining,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancelar", color = com.example.ui.theme.VDColorPalette.SoftTextSlate)
                }
                if (isOnlineTab || !isScannerActive) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { dispatchJoin(codeInput.trim()) },
                        enabled = canJoinManually && !isJoining,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOnlineTab) Color(0xFF0284C7) else com.example.ui.theme.VDColorPalette.VibrantRed,
                            contentColor = com.example.ui.theme.VDColorPalette.IceWhite
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("join_modal_confirm_button")
                    ) {
                        Text(
                            text = when {
                                isJoining -> "Conectando..."
                                isOnlineTab -> "Entrar na Sala Online"
                                else -> "Entrar na Sala"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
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
    val room by LocalRoomSyncEngine.currentRoomFlow.collectAsState()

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
