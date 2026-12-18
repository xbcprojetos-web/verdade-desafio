package com.example.ui.components.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.ExperiencePackManager.ExperiencePack
import com.example.ui.gameengine.PackAccessType
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

@Composable
fun PackCardPremium(
    pack: ExperiencePack,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val parseColor = try {
        Color(android.graphics.Color.parseColor(pack.corPredominante))
    } catch (_: Exception) {
        CherryPink
    }

    if (isCompact) {
        // Horizontal Carousel Compact Layout
        Box(
            modifier = modifier
                .width(200.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF130B1E))
                .border(
                    width = 1.dp,
                    color = parseColor.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable { onClick() }
                .padding(14.dp)
                .testTag("pack_card_${pack.id}")
        ) {
            Column {
                // Top Row: Icon + Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(parseColor.copy(alpha = 0.2f))
                            .border(1.dp, parseColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = pack.icone, fontSize = 22.sp)
                    }

                    PackAccessStatusBadge(
                        accessType = pack.accessType,
                        isNew = pack.id.contains("hot") || pack.id.contains("namorados"),
                        isPopular = pack.id.contains("party") || pack.id.contains("classico"),
                        eventName = pack.eventName
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = pack.nome,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = pack.categoria,
                    color = parseColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Stats footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = null,
                            tint = Color.White.copy(0.6f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${getEstimatedCardCount(pack)} cartas",
                            color = Color.White.copy(0.7f),
                            fontSize = 11.sp
                        )
                    }

                    IntensityStars(level = pack.intensidade.maxLevel)
                }
            }
        }
    } else {
        // Standard Full Width Card Layout
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF160B24),
                            Color(0xFF1B0F2E),
                            parseColor.copy(alpha = 0.15f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = parseColor.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(22.dp)
                )
                .clickable { onClick() }
                .padding(16.dp)
                .testTag("pack_card_${pack.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Pack Icon Avatar
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(parseColor.copy(alpha = 0.22f))
                        .border(1.dp, parseColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = pack.icone, fontSize = 28.sp)
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pack.nome,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        PackAccessStatusBadge(
                            accessType = pack.accessType,
                            isNew = pack.id.contains("hot") || pack.id.contains("namorados"),
                            isPopular = pack.id.contains("party") || pack.id.contains("classico"),
                            eventName = pack.eventName
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = pack.descricao,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Atmosphere & Intensity Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "⚡ ${getEstimatedCardCount(pack)} cartas",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = parseColor
                        )

                        val atmosphere = pack.climas.firstOrNull() ?: pack.tema
                        if (atmosphere.isNotEmpty()) {
                            Text(
                                text = "Atmosfera: $atmosphere",
                                fontSize = 11.sp,
                                color = Color.White.copy(0.6f)
                            )
                        }

                        IntensityStars(level = pack.intensidade.maxLevel)
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Ver detalhes",
                    tint = Color.White.copy(0.4f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun IntensityStars(level: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val maxStars = level.coerceIn(1, 5)
        repeat(maxStars) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(10.dp)
            )
        }
    }
}

fun getEstimatedCardCount(pack: ExperiencePack): Int {
    return when (pack.id) {
        "pack_classico" -> 450
        "pack_romantic" -> 380
        "pack_amigos" -> 320
        "pack_party" -> 410
        "pack_hot_extremo" -> 478
        "pack_spicy" -> 350
        "pack_bdsm" -> 220
        "pack_fantasy" -> 260
        "pack_namorados" -> 290
        "pack_halloween" -> 310
        "pack_carnaval" -> 280
        "pack_natal" -> 240
        else -> 250
    }
}
