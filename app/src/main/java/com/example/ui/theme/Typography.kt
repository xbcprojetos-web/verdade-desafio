package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Sprint 6.0 — ETAPA 5: Tipografia e Hierarquia Visual
 */
object VDTypography {
    val HeadlineTitle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Black,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.25.sp,
        color = VDColorPalette.IceWhite
    )

    val SubTitle = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
        color = VDColorPalette.IceWhite
    )

    val BodyDescription = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp,
        color = VDColorPalette.SoftTextSlate
    )

    val ButtonText = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.5.sp,
        color = VDColorPalette.IceWhite
    )

    val BadgeText = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.75.sp
    )

    val MicroText = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        color = VDColorPalette.SoftTextSlate
    )
}

val Typography = Typography(
    headlineLarge = VDTypography.HeadlineTitle,
    titleMedium = VDTypography.SubTitle,
    bodyMedium = VDTypography.BodyDescription,
    labelLarge = VDTypography.ButtonText,
    labelSmall = VDTypography.BadgeText
)
