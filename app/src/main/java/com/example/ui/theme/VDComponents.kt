package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VDAnimations.vdGlowBorder

/**
 * Sprint 6.0 — ETAPA 3 & 8: Design System Definitivo Verdade ou Desafio
 * Componentes Premium Reutilizáveis
 */

enum class VDButtonVariant {
    PRIMARY, SECONDARY, OUTLINE, GLOW
}

@Composable
fun VDButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String,
    icon: ImageVector? = null,
    emoji: String? = null,
    variant: VDButtonVariant = VDButtonVariant.PRIMARY,
    state: VDBadgeState? = null,
    enabled: Boolean = true
) {
    val atmosphere = LocalGameAtmosphere.current

    val backgroundBrush = when (variant) {
        VDButtonVariant.PRIMARY -> Brush.horizontalGradient(
            listOf(atmosphere.primaryColor, atmosphere.secondaryColor)
        )
        VDButtonVariant.SECONDARY -> Brush.horizontalGradient(
            listOf(VDColorPalette.DarkSlateLight, VDColorPalette.DarkSlate)
        )
        VDButtonVariant.OUTLINE -> Brush.horizontalGradient(
            listOf(Color.Transparent, Color.Transparent)
        )
        VDButtonVariant.GLOW -> Brush.horizontalGradient(
            listOf(VDColorPalette.NeonPurple, atmosphere.primaryColor)
        )
    }

    val borderColor = when (variant) {
        VDButtonVariant.OUTLINE -> atmosphere.primaryColor
        VDButtonVariant.GLOW -> VDColorPalette.GoldYellowBright
        else -> Color.White.copy(alpha = 0.2f)
    }

    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundBrush)
            .border(1.2.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp)
            .testTag("vd_button_${text.lowercase().replace(" ", "_")}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            emoji?.let {
                Text(text = it, fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
            }

            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = text,
                style = VDTypography.ButtonText,
                color = Color.White
            )

            state?.let {
                Spacer(modifier = Modifier.width(10.dp))
                VDBadge(state = it)
            }
        }
    }
}

@Composable
fun VDCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    glowEffect: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val atmosphere = LocalGameAtmosphere.current

    val borderColor by animateColorAsState(
        if (selected) atmosphere.primaryColor else Color.White.copy(alpha = 0.08f),
        label = "card_border"
    )

    val cardBg = if (selected) VDColorPalette.DarkSlateLight else VDColorPalette.DarkSlate

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .vdGlowBorder(enabled = glowEffect, colors = listOf(atmosphere.primaryColor, atmosphere.secondaryColor))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(18.dp)
    ) {
        Column {
            content()
        }
    }
}

@Composable
fun VDHeroCard(
    title: String,
    subtitle: String,
    emoji: String,
    modifier: Modifier = Modifier,
    badgeState: VDBadgeState? = null,
    onClick: (() -> Unit)? = null
) {
    val atmosphere = LocalGameAtmosphere.current

    VDCard(
        modifier = modifier,
        onClick = onClick,
        glowEffect = true
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(atmosphere.primaryColor.copy(alpha = 0.25f))
                    .border(2.dp, atmosphere.primaryColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = VDTypography.SubTitle,
                        fontWeight = FontWeight.ExtraBold
                    )

                    badgeState?.let {
                        VDBadge(state = it)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = VDTypography.BodyDescription,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun VDHeader(
    title: String,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            onBackClick?.let {
                IconButton(
                    onClick = it,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(0.08f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column {
                Text(
                    text = title,
                    style = VDTypography.HeadlineTitle,
                    fontSize = 20.sp
                )

                subtitle?.let {
                    Text(
                        text = it,
                        style = VDTypography.MicroText
                    )
                }
            }
        }

        trailingAction?.invoke()
    }
}

@Composable
fun VDProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val atmosphere = LocalGameAtmosphere.current

    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2)),
        color = atmosphere.primaryColor,
        trackColor = Color.White.copy(alpha = 0.1f)
    )
}

@Composable
fun VDChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    emoji: String? = null,
    modifier: Modifier = Modifier
) {
    val atmosphere = LocalGameAtmosphere.current
    val bg = if (selected) atmosphere.primaryColor else Color.White.copy(0.06f)
    val textCol = if (selected) Color.White else VDColorPalette.SoftTextSlate

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, if (selected) atmosphere.accentColor else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            emoji?.let {
                Text(text = it, fontSize = 14.sp)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textCol
            )
        }
    }
}

@Composable
fun VDDialog(
    title: String,
    description: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = "Confirmar",
    dismissText: String = "Cancelar"
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VDColorPalette.DarkSlate,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(text = title, style = VDTypography.SubTitle)
        },
        text = {
            Text(text = description, style = VDTypography.BodyDescription)
        },
        confirmButton = {
            VDButton(
                onClick = onConfirm,
                text = confirmText,
                modifier = Modifier.height(44.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText, color = VDColorPalette.SoftTextSlate)
            }
        }
    )
}
