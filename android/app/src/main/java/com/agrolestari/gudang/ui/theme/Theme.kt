package com.agrolestari.gudang.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.agrolestari.gudang.R

val AgroPrimary = Color(0xFF14532D)
val AgroPrimaryMid = Color(0xFF166534)
val AgroPrimaryContainer = Color(0xFFDCFCE7)
val AgroOnPrimaryContainer = Color(0xFF052E16)
val AgroBackground = Color(0xFFF8FAFC)
val AgroSurface = Color(0xFFFFFFFF)
val AgroOutline = Color(0xFFE2E8F0)
val AgroSlate500 = Color(0xFF64748B)
val AgroSlate700 = Color(0xFF334155)
val AgroSlate900 = Color(0xFF0F172A)

val AgroRed = Color(0xFFB91C1C)
val AgroRedBg = Color(0xFFFEF2F2)
val AgroRedBorder = Color(0xFFFECACA)

val AgroAmber = Color(0xFFB45309)
val AgroAmberBg = Color(0xFFFFFBEB)
val AgroAmberBorder = Color(0xFFFDE68A)

val AgroEmerald = Color(0xFF047857)
val AgroEmeraldBg = Color(0xFFECFDF5)
val AgroEmeraldBorder = Color(0xFFA7F3D0)

@OptIn(ExperimentalTextApi::class)
val PlusJakartaSans = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800))
    )
)

private val AgroColorScheme = lightColorScheme(
    primary = AgroPrimary,
    onPrimary = Color.White,
    primaryContainer = AgroPrimaryContainer,
    onPrimaryContainer = AgroOnPrimaryContainer,
    secondary = AgroPrimaryMid,
    onSecondary = Color.White,
    background = AgroBackground,
    onBackground = AgroSlate900,
    surface = AgroSurface,
    onSurface = AgroSlate900,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = AgroSlate700,
    outline = AgroOutline,
    error = AgroRed,
    onError = Color.White
)

private val AgroTypography = Typography(
    displaySmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.5.sp)
)

@Composable
fun AgroLestariTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AgroColorScheme,
        typography = AgroTypography,
        content = content
    )
}
