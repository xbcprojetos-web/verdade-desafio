package com.example.ui.screens.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.InteractionPreferenceContract
import com.example.domain.LobbyParticipantProfile
import com.example.domain.ParticipationFormat
import com.example.ui.theme.VDColorPalette

/**
 * MICRO-SPRINT 2.3-C — Seção de Participantes Estruturados (Dispositivo Compartilhado & Perfil do Anfitrião LAN).
 *
 * Regras aplicadas:
 * - Nunca usa List<String> como fonte de verdade; cada jogador tem UUID estável.
 * - Nunca pré-seleciona InteractionPreferenceContract.ANY ("🟪") nem infere gênero.
 * - Mantém alvos de toque >= 48.dp em todos os controles interativos.
 */
@Composable
fun LobbyParticipantsSection(
    participationFormat: ParticipationFormat,
    localParticipants: List<LobbyParticipantProfile>,
    newParticipantName: String,
    onNewParticipantNameChange: (String) -> Unit,
    onQuickAddParticipant: () -> Unit,
    onEditLocalParticipant: (LobbyParticipantProfile) -> Unit,
    onRemoveLocalParticipant: (String) -> Unit,
    hostProfile: LobbyParticipantProfile,
    onHostProfileChange: (LobbyParticipantProfile) -> Unit,
    isTvDisplayEnabled: Boolean,
    onTvDisplayToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lobby_participants_section"),
        shape = RoundedCornerShape(20.dp),
        color = VDColorPalette.DarkSlate,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (participationFormat == ParticipationFormat.SHARED_DEVICE) {
                SharedDeviceParticipantsContent(
                    participants = localParticipants,
                    newParticipantName = newParticipantName,
                    onNewParticipantNameChange = onNewParticipantNameChange,
                    onQuickAddParticipant = onQuickAddParticipant,
                    onEditParticipant = onEditLocalParticipant,
                    onRemoveParticipant = onRemoveLocalParticipant
                )
            } else {
                HostLanProfileSetupContent(
                    hostProfile = hostProfile,
                    onHostProfileChange = onHostProfileChange,
                    isTvDisplayEnabled = isTvDisplayEnabled,
                    onTvDisplayToggle = onTvDisplayToggle
                )
            }
        }
    }
}

@Composable
private fun SharedDeviceParticipantsContent(
    participants: List<LobbyParticipantProfile>,
    newParticipantName: String,
    onNewParticipantNameChange: (String) -> Unit,
    onQuickAddParticipant: () -> Unit,
    onEditParticipant: (LobbyParticipantProfile) -> Unit,
    onRemoveParticipant: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "2. Participantes",
                color = VDColorPalette.IceWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Adicione quem vai jogar neste celular e configure preferências individuais.",
                color = VDColorPalette.SoftTextSlate,
                fontSize = 12.sp
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (participants.size >= 2) {
                VDColorPalette.SuccessGreen.copy(alpha = 0.16f)
            } else {
                VDColorPalette.GoldYellow.copy(alpha = 0.16f)
            }
        ) {
            Text(
                text = "${participants.size} ${if (participants.size == 1) "pessoa" else "pessoas"}",
                color = if (participants.size >= 2) VDColorPalette.SuccessGreen else VDColorPalette.GoldYellowBright,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }

    // Quick add input row (preserves lobby_participant_input & lobby_add_participant_button testTags)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = newParticipantName,
            onValueChange = { if (it.length <= 24) onNewParticipantNameChange(it) },
            placeholder = {
                Text(
                    text = "Nome do participante...",
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VDColorPalette.VibrantRed,
                unfocusedBorderColor = VDColorPalette.DarkSlateLight,
                focusedContainerColor = VDColorPalette.CarbonBlackSecondary,
                unfocusedContainerColor = VDColorPalette.CarbonBlackSecondary,
                focusedTextColor = VDColorPalette.IceWhite,
                unfocusedTextColor = VDColorPalette.IceWhite
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("lobby_participant_input")
        )

        FilledIconButton(
            onClick = onQuickAddParticipant,
            enabled = newParticipantName.trim().isNotBlank(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = VDColorPalette.VibrantRed,
                contentColor = VDColorPalette.IceWhite,
                disabledContainerColor = VDColorPalette.DarkSlateLight,
                disabledContentColor = VDColorPalette.SoftTextSlate
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag("lobby_add_participant_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Adicionar participante",
                modifier = Modifier.size(22.dp)
            )
        }
    }

    if (participants.isEmpty()) {
        Text(
            text = "Cadastre pelo menos 2 participantes para iniciar a partida.",
            color = VDColorPalette.GoldYellowBright,
            fontSize = 12.sp
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            participants.forEachIndexed { index, profile ->
                StructuredParticipantRow(
                    profile = profile,
                    index = index,
                    onEdit = { onEditParticipant(profile) },
                    onRemove = { onRemoveParticipant(profile.participantId) }
                )
            }
        }

        val unspecifiedCount = participants.count { !it.isProfileComplete() }
        if (unspecifiedCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VDColorPalette.GoldYellow.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, VDColorPalette.GoldYellow.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = VDColorPalette.GoldYellowBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$unspecifiedCount participante(s) sem preferência de interação definida. Toque em editar para escolher; sem definição, cartas com contato físico ficam bloqueadas.",
                        color = VDColorPalette.IceWhiteSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StructuredParticipantRow(
    profile: LobbyParticipantProfile,
    index: Int,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VDColorPalette.CarbonBlackSecondary,
        border = BorderStroke(
            width = 1.dp,
            color = if (profile.isProfileComplete()) {
                Color.White.copy(alpha = 0.08f)
            } else {
                VDColorPalette.GoldYellow.copy(alpha = 0.3f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lobby_participant_card_${profile.participantId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(VDColorPalette.DarkSlateLight),
                contentAlignment = Alignment.Center
            ) {
                Text(text = profile.avatarId, fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.displayName,
                    color = VDColorPalette.IceWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${profile.gender} · ${InteractionPreferenceContract.shortLabel(profile.interactionPreference)}",
                    color = if (profile.isProfileComplete()) {
                        VDColorPalette.SoftTextSlate
                    } else {
                        VDColorPalette.GoldYellowBright
                    },
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("lobby_edit_participant_$index")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar perfil de ${profile.displayName}",
                    tint = VDColorPalette.NeonPurpleGlow,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("lobby_remove_participant_$index")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remover ${profile.displayName}",
                    tint = VDColorPalette.VibrantRedGlow,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HostLanProfileSetupContent(
    hostProfile: LobbyParticipantProfile,
    onHostProfileChange: (LobbyParticipantProfile) -> Unit,
    isTvDisplayEnabled: Boolean,
    onTvDisplayToggle: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "2. Seu Perfil de Anfitrião",
                    color = VDColorPalette.IceWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Cada convidado cadastrará seu próprio perfil e preferências no próprio celular ao entrar na sala.",
                    color = VDColorPalette.SoftTextSlate,
                    fontSize = 12.sp
                )
            }
        }

        OutlinedTextField(
            value = hostProfile.displayName,
            onValueChange = { next ->
                if (next.length <= 24) {
                    onHostProfileChange(hostProfile.copy(displayName = next))
                }
            },
            label = { Text("Seu Nome na Sala") },
            placeholder = { Text("Como os convidados vão ver você") },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = VDColorPalette.NeonPurpleGlow
                )
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VDColorPalette.NeonPurple,
                unfocusedBorderColor = VDColorPalette.DarkSlateLight,
                focusedContainerColor = VDColorPalette.CarbonBlackSecondary,
                unfocusedContainerColor = VDColorPalette.CarbonBlackSecondary,
                focusedTextColor = VDColorPalette.IceWhite,
                unfocusedTextColor = VDColorPalette.IceWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lobby_host_name_input")
        )

        // Avatar selection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Seu Avatar",
                color = VDColorPalette.IceWhiteSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LobbyDomainRules.AVATAR_OPTIONS) { emoji ->
                    val selected = hostProfile.avatarId == emoji
                    Surface(
                        onClick = { onHostProfileChange(hostProfile.copy(avatarId = emoji)) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            VDColorPalette.NeonPurple.copy(alpha = 0.25f)
                        } else {
                            VDColorPalette.CarbonBlackSecondary
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) VDColorPalette.NeonPurpleGlow else Color.White.copy(alpha = 0.08f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lobby_host_avatar_$emoji")
                    ) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
        }

        // Gender selection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Seu Gênero",
                color = VDColorPalette.IceWhiteSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InteractionPreferenceContract.ALL_GENDERS) { gender ->
                    FilterChip(
                        selected = hostProfile.gender == gender,
                        onClick = { onHostProfileChange(hostProfile.copy(gender = gender)) },
                        label = { Text(gender, fontSize = 12.sp) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("lobby_host_gender_$gender")
                    )
                }
            }
        }

        // Required explicit interaction preference for Host
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val isExplicit = InteractionPreferenceContract.isExplicitlySpecified(hostProfile.interactionPreference)
            Text(
                text = "Sua Preferência de Interação Física (obrigatória)",
                color = if (isExplicit) VDColorPalette.IceWhiteSecondary else VDColorPalette.GoldYellowBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            InteractionPreferenceContract.ALL_EXPLICIT_ORDERED.forEach { pref ->
                val selected = hostProfile.interactionPreference == pref
                Surface(
                    onClick = { onHostProfileChange(hostProfile.copy(interactionPreference = pref)) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        VDColorPalette.VibrantRed.copy(alpha = 0.2f)
                    } else {
                        VDColorPalette.CarbonBlackSecondary
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) VDColorPalette.VibrantRedGlow else Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lobby_host_pref_$pref")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = InteractionPreferenceContract.displayLabel(pref),
                            color = VDColorPalette.IceWhite,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Selecionado",
                                tint = VDColorPalette.SuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Optional TV / Big Screen display mode — clearly separated from participation format
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VDColorPalette.CarbonBlackSecondary,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📺 Exibição em Tela Principal (TV / Tablet)",
                        color = VDColorPalette.IceWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Opcional: usa este dispositivo como tela compartilhada da sala.",
                        color = VDColorPalette.SoftTextSlate,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = isTvDisplayEnabled,
                    onCheckedChange = onTvDisplayToggle,
                    modifier = Modifier.testTag("lobby_tv_display_switch")
                )
            }
        }
    }
}

/**
 * Dialog reutilizável para editar um perfil estruturado (participante local ou próprio perfil do convidado/anfitrião).
 */
@Composable
fun ParticipantProfileEditorDialog(
    initialProfile: LobbyParticipantProfile,
    title: String = "Editar Participante",
    requireExplicitPreference: Boolean = false,
    helperNotice: String? = null,
    onDismiss: () -> Unit,
    onSave: (LobbyParticipantProfile) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ParticipantProfileEditorCard(
            initialProfile = initialProfile,
            title = title,
            requireExplicitPreference = requireExplicitPreference,
            helperNotice = helperNotice,
            onDismiss = onDismiss,
            onSave = onSave,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ParticipantProfileEditorCard(
    initialProfile: LobbyParticipantProfile,
    title: String = "Editar Participante",
    requireExplicitPreference: Boolean = false,
    helperNotice: String? = null,
    onDismiss: () -> Unit,
    onSave: (LobbyParticipantProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(initialProfile.participantId) { mutableStateOf(initialProfile.displayName) }
    var avatar by remember(initialProfile.participantId) { mutableStateOf(initialProfile.avatarId) }
    var gender by remember(initialProfile.participantId) { mutableStateOf(initialProfile.gender) }
    var preference by remember(initialProfile.participantId) { mutableStateOf(initialProfile.interactionPreference) }

    val canSave = name.trim().isNotBlank() &&
        (!requireExplicitPreference || InteractionPreferenceContract.isExplicitlySpecified(preference))

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = VDColorPalette.DarkSlate,
        border = BorderStroke(1.dp, VDColorPalette.NeonPurple.copy(alpha = 0.35f)),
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
                Text(
                    text = title,
                    color = VDColorPalette.IceWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar",
                        tint = VDColorPalette.SoftTextSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!helperNotice.isNullOrBlank()) {
                    Text(
                        text = helperNotice,
                        color = VDColorPalette.GoldYellowBright,
                        fontSize = 12.sp
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Apelido") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_editor_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VDColorPalette.NeonPurple,
                        unfocusedBorderColor = VDColorPalette.DarkSlateLight,
                        focusedTextColor = VDColorPalette.IceWhite,
                        unfocusedTextColor = VDColorPalette.IceWhite
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Avatar", color = VDColorPalette.IceWhiteSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LobbyDomainRules.AVATAR_OPTIONS.forEach { emoji ->
                            val selected = avatar == emoji
                            Surface(
                                onClick = { avatar = emoji },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) VDColorPalette.NeonPurple.copy(alpha = 0.28f) else VDColorPalette.CarbonBlackSecondary,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) VDColorPalette.NeonPurpleGlow else Color.White.copy(alpha = 0.1f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_editor_avatar_$emoji")
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Text(emoji, fontSize = 20.sp)
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gênero", color = VDColorPalette.IceWhiteSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InteractionPreferenceContract.ALL_GENDERS.forEach { item ->
                            FilterChip(
                                selected = gender == item,
                                onClick = { gender = item },
                                label = { Text(item, fontSize = 12.sp) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_editor_gender_$item")
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (requireExplicitPreference) {
                            "Preferência de Interação Física (obrigatória)"
                        } else {
                            "Preferência de Interação Física"
                        },
                        color = VDColorPalette.IceWhiteSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    InteractionPreferenceContract.ALL_EXPLICIT_ORDERED.forEach { pref ->
                        val selected = preference == pref
                        Surface(
                            onClick = { preference = pref },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VDColorPalette.VibrantRed.copy(alpha = 0.22f) else VDColorPalette.CarbonBlackSecondary,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VDColorPalette.VibrantRedGlow else Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("profile_editor_pref_$pref")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = InteractionPreferenceContract.displayLabel(pref),
                                    color = VDColorPalette.IceWhite,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selecionado",
                                        tint = VDColorPalette.SuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancelar", color = VDColorPalette.SoftTextSlate)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (canSave) {
                            onSave(
                                initialProfile.copy(
                                    displayName = name.trim().take(24),
                                    avatarId = avatar,
                                    gender = InteractionPreferenceContract.normalizeGender(gender),
                                    interactionPreference = InteractionPreferenceContract.normalize(preference)
                                )
                            )
                        }
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VDColorPalette.VibrantRed,
                        contentColor = VDColorPalette.IceWhite
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("profile_editor_save_button")
                ) {
                    Text("Salvar Perfil", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
