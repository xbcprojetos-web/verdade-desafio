package com.example.ui.components.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.gameengine.PackAccessType

enum class BadgeType(
    val label: String,
    val backgroundColor: Color,
    val textColor: Color,
    val borderColor: Color
) {
    FREE("GRÁTIS", Color(0xFF052E16), Color(0xFF4ADE80), Color(0xFF166534)),
    PREMIUM("PREMIUM", Color(0xFF2E1B00), Color(0xFFFFD700), Color(0xFF854D0E)),
    NEW("NOVO", Color(0xFF2E004F), Color(0xFFC084FC), Color(0xFF6B21A8)),
    POPULAR("POPULAR", Color(0xFF3F0015), Color(0xFFFB7185), Color(0xFF9F1239)),
    EVENT("EVENTO", Color(0xFF2E1000), Color(0xFFFB923C), Color(0xFF9A3412)),
    LIMITED("LIMITADO", Color(0xFF3B2F00), Color(0xFFFACC15), Color(0xFF854D0E)),
    COMING_SOON("EM BREVE", Color(0xFF18181B), Color(0xFFA1A1AA), Color(0xFF3F3F46))
}

@Composable
fun PackStatusBadge(
    badgeType: BadgeType,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(badgeType.backgroundColor, shape = RoundedCornerShape(8.dp))
            .border(1.dp, badgeType.borderColor, shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = badgeType.label,
            color = badgeType.textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun PackAccessStatusBadge(
    accessType: PackAccessType,
    isNew: Boolean = false,
    isPopular: Boolean = false,
    eventName: String? = null,
    modifier: Modifier = Modifier
) {
    val badgeType = when {
        isNew -> BadgeType.NEW
        eventName != null || accessType == PackAccessType.EVENT -> BadgeType.EVENT
        isPopular -> BadgeType.POPULAR
        accessType == PackAccessType.PREMIUM -> BadgeType.PREMIUM
        accessType == PackAccessType.TEMPORARY -> BadgeType.LIMITED
        else -> BadgeType.FREE
    }

    PackStatusBadge(badgeType = badgeType, modifier = modifier)
}
