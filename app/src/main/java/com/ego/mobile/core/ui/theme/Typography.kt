package com.ego.mobile.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ego.mobile.R

private val inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val base = Typography()

val EgoTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = inter),
    displayMedium = base.displayMedium.copy(fontFamily = inter),
    displaySmall = base.displaySmall.copy(fontFamily = inter),
    headlineLarge = base.headlineLarge.copy(
        fontFamily = inter, fontSize = 34.sp, lineHeight = 37.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-0.85).sp,
    ),
    headlineMedium = base.headlineMedium.copy(fontFamily = inter, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineSmall = base.headlineSmall.copy(fontFamily = inter, fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontFamily = inter, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = inter, fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontFamily = inter, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontFamily = inter),
    bodyMedium = base.bodyMedium.copy(fontFamily = inter),
    bodySmall = base.bodySmall.copy(fontFamily = inter),
    labelLarge = base.labelLarge.copy(fontFamily = inter, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = inter),
    labelSmall = base.labelSmall.copy(fontFamily = inter, letterSpacing = 0.sp),
)
