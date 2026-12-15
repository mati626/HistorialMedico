package com.example.historialmedico.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.historialmedico.R

//un archivo por grosor: con minSdk 24 Android no lee la fuente variable
val nunitoFontFamily = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold)
)

private val base = Typography()

//los 15 estilos usan Nunito, que se ve mas chica que Inter: por eso el texto sube un punto y va en Medium
val Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = nunitoFontFamily),
    displayMedium = base.displayMedium.copy(fontFamily = nunitoFontFamily),
    displaySmall = base.displaySmall.copy(fontFamily = nunitoFontFamily),
    headlineLarge = base.headlineLarge.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.ExtraBold),
    titleLarge = base.titleLarge.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.ExtraBold),
    titleMedium = base.titleMedium.copy(
        fontFamily = nunitoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    titleSmall = base.titleSmall.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(
        fontFamily = nunitoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = base.bodyMedium.copy(
        fontFamily = nunitoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = base.bodySmall.copy(
        fontFamily = nunitoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = base.labelLarge.copy(
        fontFamily = nunitoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    labelMedium = base.labelMedium.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontFamily = nunitoFontFamily, fontWeight = FontWeight.SemiBold)
)
