package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.gameengine.ExperiencePackManager.ExperiencePack
import com.example.ui.theme.GoldAccent

data class MatchSettingsDraft(
    val intensity: Int,
    val style: String,
    val timeLimitSeconds: Int,
    val penaltiesEnabled: Boolean,
    val rewardsEnabled: Boolean,
    val mestre: String,
    val activePackIds: List<String>
)

/**
 * Host-only real-time match rules & packs settings dialog.
 * - Sticky header & sticky Cancel/Save footer (never buried under packs scroll)
 * - Collapsible Experience Packs and AI Master selectors (collapsed by default)
 * - Balanced single-line toggle cards for Penalties & Rewards (emojis never orphan onto line 2)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchSettingsDialog(
    initialDraft: MatchSettingsDraft,
    maxAllowedIntensity: Int,
    allPacks: List<ExperiencePack>,
    themeColor: Color,
    onOpenAudioMixer: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (MatchSettingsDraft) -> Unit
) {
    var tempIntensity by remember(initialDraft) { mutableStateOf(initialDraft.intensity.coerceIn(1, maxAllowedIntensity)) }
    var tempStyle by remember(initialDraft) { mutableStateOf(initialDraft.style) }
    var tempTime by remember(initialDraft) { mutableStateOf(initialDraft.timeLimitSeconds) }
    var tempPenalties by remember(initialDraft) { mutableStateOf(initialDraft.penaltiesEnabled) }
    var tempRewards by remember(initialDraft) { mutableStateOf(initialDraft.rewardsEnabled) }
    var tempMestre by remember(initialDraft) { mutableStateOf(initialDraft.mestre) }
    var tempPacks by remember(initialDraft) { mutableStateOf(initialDraft.activePackIds.toSet()) }

    var isPacksExpanded by remember { mutableStateOf(false) }
    var isMestreExpanded by remember { mutableStateOf(false) }
    val bodyScrollState = rememberScrollState()

    LaunchedEffect(isPacksExpanded) {
        if (isPacksExpanded) {
            bodyScrollState.animateScrollTo(bodyScrollState.maxValue)
        }
    }

    val clampedIntensity = tempIntensity.coerceIn(1, maxAllowedIntensity)
    val enabledPackNames = remember(tempPacks, allPacks) {
        allPacks.filter { tempPacks.contains(it.id) }.map { it.nome }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp)
                .testTag("match_settings_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF140D24),
            border = BorderStroke(1.5.dp, themeColor.copy(alpha = 0.7f)),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF160F28), Color(0xFF0B0716))
                        )
                    )
            ) {
                // ---------------------------------------------------------
                // STICKY HEADER
                // ---------------------------------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = themeColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.match_settings_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontSize = 16.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = GoldAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "👑 ${stringResource(R.string.match_settings_host_badge)}",
                                color = GoldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_settings_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // ---------------------------------------------------------
                // SCROLLABLE BODY
                // ---------------------------------------------------------
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(bodyScrollState)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.match_settings_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.LightGray.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    )

                    // Audio Mixer Row
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenAudioMixer)
                            .testTag("btn_settings_audio_mixer"),
                        color = Color(0x22AB47BC),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🎛️", fontSize = 16.sp)
                                Text(
                                    text = "Mixer de Áudio e Som Ambiente",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = GoldAccent
                            )
                        }
                    }

                    // Intensity Slider
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val intensityLabel = when (clampedIntensity) {
                            1 -> "Nível 1 · Soft & Leve 🍃"
                            2 -> "Nível 2 · Paquera & Flerte 🔥"
                            3 -> "Nível 3 · Intimidade & Atração 🌶️"
                            4 -> "Nível 4 · Apimentado & Ousado 🔞"
                            else -> "Nível 5 · Extremo & Selvagem 💀"
                        }
                        Text(
                            text = "Intensidade: $intensityLabel",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent,
                                fontSize = 13.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Slider(
                            value = clampedIntensity.toFloat(),
                            onValueChange = { tempIntensity = it.toInt().coerceIn(1, maxAllowedIntensity) },
                            valueRange = 1f..maxAllowedIntensity.toFloat(),
                            steps = (maxAllowedIntensity - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = GoldAccent,
                                activeTrackColor = GoldAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }

                    // Atmosphere / Style Chips (FlowRow so labels never get squished)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Atmosfera / Estilo",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        )
                        val styles = listOf("Sensual 😈", "Cômico 🎭", "Romântico 💕", "Apimentado 🌶️", "Pesado 🔞")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            styles.forEach { style ->
                                val isSelected = tempStyle == style
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) themeColor else Color.White.copy(alpha = 0.08f))
                                        .border(
                                            1.dp,
                                            if (isSelected) GoldAccent else Color.White.copy(alpha = 0.12f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { tempStyle = style }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = style,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else Color.LightGray,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Balanced Single-Line Toggle Cards: Castigos & Recompensas (emoji never wraps to line 2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RuleStatusToggleCard(
                            emoji = "⛓️",
                            title = stringResource(R.string.match_settings_penalties_label),
                            statusText = if (tempPenalties) {
                                stringResource(R.string.match_settings_active_m)
                            } else {
                                stringResource(R.string.match_settings_off)
                            },
                            enabled = tempPenalties,
                            accentColor = themeColor,
                            testTag = "toggle_settings_penalties",
                            onClick = { tempPenalties = !tempPenalties },
                            modifier = Modifier.weight(1f)
                        )

                        RuleStatusToggleCard(
                            emoji = "🏆",
                            title = stringResource(R.string.match_settings_rewards_label),
                            statusText = if (tempRewards) {
                                stringResource(R.string.match_settings_active_f)
                            } else {
                                stringResource(R.string.match_settings_off)
                            },
                            enabled = tempRewards,
                            accentColor = themeColor,
                            testTag = "toggle_settings_rewards",
                            onClick = { tempRewards = !tempRewards },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Round Time Limit
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Tempo Limite por Rodada",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0, 15, 30, 45, 60).forEach { secs ->
                                val isSelected = tempTime == secs
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) themeColor else Color.White.copy(alpha = 0.06f))
                                        .border(
                                            1.dp,
                                            if (isSelected) GoldAccent else Color.White.copy(alpha = 0.1f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { tempTime = secs }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (secs == 0) stringResource(R.string.match_settings_no_timer) else "${secs}s",
                                        color = if (isSelected) Color.White else Color.LightGray,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible AI Master Selector (collapsed by default)
                    CollapsibleSettingsSection(
                        title = stringResource(R.string.match_settings_mestre_title),
                        summary = tempMestre,
                        isExpanded = isMestreExpanded,
                        accentColor = themeColor,
                        toggleTestTag = "btn_toggle_mestre_expand",
                        onToggle = { isMestreExpanded = !isMestreExpanded }
                    ) {
                        val masters = listOf(
                            "Mestre Elegante 🎩",
                            "Mestre Sarcástico 🎭",
                            "Mestre Sedutor 💋",
                            "Mestre Malvado 😈",
                            "Mestre Íntimo 💞"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            masters.forEach { name ->
                                val isSelected = tempMestre == name
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) themeColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.04f))
                                        .border(
                                            1.dp,
                                            if (isSelected) themeColor else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { tempMestre = name }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name,
                                        color = if (isSelected) Color.White else Color.LightGray,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected) {
                                        Text("✓", color = GoldAccent, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible Experience Packs Section (collapsed by default — shows active summary)
                    val packsSummary = if (enabledPackNames.isEmpty()) {
                        stringResource(R.string.match_settings_packs_none_active)
                    } else {
                        enabledPackNames.joinToString(" · ")
                    }
                    CollapsibleSettingsSection(
                        title = stringResource(R.string.match_settings_packs_title),
                        badgeText = stringResource(R.string.match_settings_packs_active_count, tempPacks.size),
                        summary = packsSummary,
                        isExpanded = isPacksExpanded,
                        accentColor = themeColor,
                        toggleTestTag = "btn_toggle_packs_expand",
                        onToggle = { isPacksExpanded = !isPacksExpanded }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.testTag("settings_packs_expanded_list")
                        ) {
                            allPacks.forEach { pack ->
                                val isSelected = tempPacks.contains(pack.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) themeColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.03f))
                                        .border(
                                            1.dp,
                                            if (isSelected) themeColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            tempPacks = if (isSelected) {
                                                tempPacks - pack.id
                                            } else {
                                                tempPacks + pack.id
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(pack.icone, fontSize = 15.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = pack.nome,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = pack.categoria,
                                                color = Color.LightGray.copy(alpha = 0.65f),
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isSelected) "✓ ATIVO" else "OFF",
                                        color = if (isSelected) GoldAccent else Color.LightGray.copy(alpha = 0.45f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // ---------------------------------------------------------
                // STICKY FOOTER (Cancel & Save ALWAYS visible)
                // ---------------------------------------------------------
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0E091A))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_settings_cancel")
                    ) {
                        Text(
                            text = stringResource(R.string.match_settings_cancel),
                            color = Color.LightGray,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            onSave(
                                MatchSettingsDraft(
                                    intensity = clampedIntensity,
                                    style = tempStyle,
                                    timeLimitSeconds = tempTime,
                                    penaltiesEnabled = tempPenalties,
                                    rewardsEnabled = tempRewards,
                                    mestre = tempMestre,
                                    activePackIds = tempPacks.toList()
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_settings_save"),
                        colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.match_settings_save),
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleStatusToggleCard(
    emoji: String,
    title: String,
    statusText: String,
    enabled: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) accentColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
            .border(
                width = 1.dp,
                color = if (enabled) accentColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, fontSize = 13.sp)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                color = if (enabled) Color.White else Color.LightGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = statusText,
            color = if (enabled) GoldAccent else Color.LightGray.copy(alpha = 0.55f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    summary: String,
    isExpanded: Boolean,
    accentColor: Color,
    toggleTestTag: String,
    onToggle: () -> Unit,
    badgeText: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag(toggleTestTag),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = badgeText,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = summary,
                    color = Color.LightGray.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isExpanded) {
                        stringResource(R.string.match_settings_collapse)
                    } else {
                        stringResource(R.string.match_settings_expand)
                    },
                    color = GoldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            ) {
                content()
            }
        }
    }
}
