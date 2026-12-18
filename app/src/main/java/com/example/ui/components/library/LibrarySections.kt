package com.example.ui.components.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.ExperiencePackManager.ExperiencePack
import com.example.ui.theme.CherryPink
import com.example.ui.theme.GoldAccent

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconTint: Color = CherryPink,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(0.15f))
                .border(1.dp, iconTint.copy(0.3f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = Color.White.copy(0.6f)
                )
            }
        }
    }
}

@Composable
fun DestaquesSection(
    packs: List<ExperiencePack>,
    onPackClick: (ExperiencePack) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Destaques & Recomendados",
            subtitle = "Packs mais jogados e novidades da semana",
            icon = Icons.Default.Star,
            iconTint = GoldAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(packs) { pack ->
                PackCardPremium(
                    pack = pack,
                    onClick = { onPackClick(pack) },
                    isCompact = true
                )
            }
        }
    }
}

@Composable
fun GratuitosSection(
    packs: List<ExperiencePack>,
    onPackClick: (ExperiencePack) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Packs Gratuitos 🎁",
            subtitle = "Acesse agora sem custo adicional",
            icon = Icons.Default.CardGiftcard,
            iconTint = Color(0xFF4ADE80)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            packs.forEach { pack ->
                PackCardPremium(
                    pack = pack,
                    onClick = { onPackClick(pack) }
                )
            }
        }
    }
}

@Composable
fun PremiumSection(
    packs: List<ExperiencePack>,
    onPackClick: (ExperiencePack) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Coleção Premium 👑",
            subtitle = "Conteúdo exclusivo, apimentado e temático",
            icon = Icons.Default.WorkspacePremium,
            iconTint = GoldAccent
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            packs.forEach { pack ->
                PackCardPremium(
                    pack = pack,
                    onClick = { onPackClick(pack) }
                )
            }
        }
    }
}

@Composable
fun EventosSection(
    packs: List<ExperiencePack>,
    onPackClick: (ExperiencePack) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Eventos Sazonais 🎃",
            subtitle = "Datas especiais e celebrações comemorativas",
            icon = Icons.Default.Event,
            iconTint = Color(0xFFFB923C)
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (packs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(0.03f))
                    .border(1.dp, Color.White.copy(0.06f), RoundedCornerShape(16.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhum evento ativo no momento. Fique atento às novidades!",
                    fontSize = 13.sp,
                    color = Color.White.copy(0.5f)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                packs.forEach { pack ->
                    PackCardPremium(
                        pack = pack,
                        onClick = { onPackClick(pack) }
                    )
                }
            }
        }
    }
}

@Composable
fun TemporariosSection(
    packs: List<ExperiencePack>,
    onPackClick: (ExperiencePack) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Período Limitado ⏳",
            subtitle = "Aproveite antes que o tempo acabe",
            icon = Icons.Default.HourglassTop,
            iconTint = Color(0xFFFACC15)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            packs.forEach { pack ->
                Box {
                    PackCardPremium(
                        pack = pack,
                        onClick = { onPackClick(pack) }
                    )
                }
            }
        }
    }
}

@Composable
fun EmBreveSection(
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(
            title = "Em Breve 🚀",
            subtitle = "Próximas expansões em desenvolvimento",
            icon = Icons.Default.RocketLaunch,
            iconTint = Color(0xFFA855F7)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FutureTeaserCard(
                icon = "🍷",
                title = "Pack Noite de Degustação",
                category = "Casal & Vinhos",
                modifier = Modifier.weight(1f)
            )
            FutureTeaserCard(
                icon = "✈️",
                title = "Pack Viagem dos Sonhos",
                category = "Aventura",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FutureTeaserCard(
    icon: String,
    title: String,
    category: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(0.03f))
            .border(1.dp, Color.White.copy(0.07f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = icon, fontSize = 24.sp)
                PackStatusBadge(badgeType = BadgeType.COMING_SOON)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = category,
                fontSize = 11.sp,
                color = Color.White.copy(0.5f)
            )
        }
    }
}
