package com.voicefinance.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NavyDeep = Color(0xFF0B1F2A)
val NavyEmerald = Color(0xFF065F46)
val EmeraldIncome = Color(0xFF059669)
val EmeraldSoft = Color(0xFFECFDF5)
val EmeraldBorder = Color(0xFFA7F3D0)

val CoralExpense = Color(0xFFE11D48)
val CoralSoft = Color(0xFFFFF1F2)
val CoralBorder = Color(0xFFFECDD3)

val GoldSaving = Color(0xFFD97706)
val GoldSoft = Color(0xFFFFFBEB)
val GoldBorder = Color(0xFFFDE68A)

val TealSaving = Color(0xFF0D9488)
val IndigoAccent = Color(0xFF4F46E5)

val SurfaceCanvas = Color(0xFFF4F6FA)
val CardSurface = Color(0xFFFFFFFF)
val CardOutline = Color(0xFFE2E8F0)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF64748B)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldIncome,
    onPrimary = Color.White,
    secondary = GoldSaving,
    onSecondary = Color.White,
    tertiary = CoralExpense,
    background = SurfaceCanvas,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = TextSecondary,
    outline = CardOutline
)

@Composable
fun VoiceFinanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
