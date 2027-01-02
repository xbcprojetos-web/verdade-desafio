package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.gameengine.TableClimatePulseEngine
import com.example.ui.theme.VDColorPalette

/**
 * Card interativo da Rodada Extra da Mesa — Termômetro Inteligente de Clima.
 * Permite ao grupo decidir coletivamente entre Mais Verdades, Mais Desafios (+1 Nível) ou Equilíbrio.
 */
@Composable
fun TableClimatePulseCard(
    prompt: TableClimatePulseEngine.ClimatePulsePrompt,
    themeColor: Color,
    onSelectChoice: (TableClimatePulseEngine.ClimatePulseChoice) -> Unit,
    modifier: Modifier = Modifier
) {
    val daresTitle = if (prompt.canEscalateIntensity) {
        stringResource(R.string.climate_pulse_choice_dares_escalate_title, prompt.nextIntensityIfEscalated)
    } else {
        stringResource(R.string.climate_pulse_choice_dares_keep_title, prompt.currentIntensity)
    }

    val daresSubtitle = when {
        prompt.canEscalateIntensity -> stringResource(R.string.climate_pulse_choice_dares_escalate_subtitle)
        prompt.isBlockedByFreePlan -> stringResource(R.string.climate_pulse_choice_dares_free_cap_subtitle)
        else -> stringResource(R.string.climate_pulse_choice_dares_max_subtitle)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("table_climate_pulse_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = VDColorPalette.DarkSlate,
            border = BorderStroke(1.5.dp, themeColor.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                themeColor.copy(alpha = 0.18f),
                                VDColorPalette.CarbonBlackSecondary.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = VDColorPalette.GoldYellow.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, VDColorPalette.GoldYellowBright.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = prompt.badgeText,
                            color = VDColorPalette.GoldYellowBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = prompt.headline,
                        color = VDColorPalette.IceWhite,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("climate_pulse_headline")
                    )

                    Text(
                        text = prompt.question,
                        color = VDColorPalette.IceWhiteSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("climate_pulse_question")
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VDColorPalette.CarbonBlack.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                    ) {
                        Text(
                            text = prompt.insightSummary,
                            color = VDColorPalette.NeonPurpleGlow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("climate_pulse_insight")
                        )
                    }
                }
            }
        }

        ClimatePulseOptionButton(
            title = daresTitle,
            subtitle = daresSubtitle,
            icon = Icons.Default.LocalFireDepartment,
            accentColor = VDColorPalette.VibrantRedGlow,
            containerColor = VDColorPalette.VibrantRed.copy(alpha = 0.18f),
            badge = if (prompt.canEscalateIntensity) "+1 NÍVEL" else if (prompt.isBlockedByFreePlan) "👑 PREMIUM" else null,
            onClick = { onSelectChoice(TableClimatePulseEngine.ClimatePulseChoice.MORE_DARES_ESCALATE) },
            testTag = "climate_pulse_choice_dares"
        )

        ClimatePulseOptionButton(
            title = stringResource(R.string.climate_pulse_choice_truths_title, prompt.currentIntensity),
            subtitle = stringResource(R.string.climate_pulse_choice_truths_subtitle),
            icon = Icons.Default.Forum,
            accentColor = Color(0xFF38BDF8),
            containerColor = Color(0xFF0284C7).copy(alpha = 0.18f),
            badge = "VERDADE COLETIVA",
            onClick = { onSelectChoice(TableClimatePulseEngine.ClimatePulseChoice.MORE_TRUTHS) },
            testTag = "climate_pulse_choice_truths"
        )

        ClimatePulseOptionButton(
            title = stringResource(R.string.climate_pulse_choice_balance_title),
            subtitle = stringResource(R.string.climate_pulse_choice_balance_subtitle),
            icon = Icons.Default.Balance,
            accentColor = VDColorPalette.SoftTextSlate,
            containerColor = VDColorPalette.DarkSlate,
            badge = null,
            onClick = { onSelectChoice(TableClimatePulseEngine.ClimatePulseChoice.KEEP_BALANCE) },
            testTag = "climate_pulse_choice_balance"
        )

        Text(
            text = stringResource(R.string.climate_pulse_everyone_answers_hint),
            color = VDColorPalette.SoftTextSlate,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ClimatePulseOptionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    badge: String?,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.20f)
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = VDColorPalette.IceWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.24f)
                        ) {
                            Text(
                                text = badge,
                                color = accentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    color = VDColorPalette.IceWhiteSecondary.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
