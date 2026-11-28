package com.voicefinance.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EmeraldIncome = Color(0xFF059669)
val EmeraldIncomeLight = Color(0xFFD1FAE5)
val CoralExpense = Color(0xFFE11D48)
val CoralExpenseLight = Color(0xFFFFE4E6)
val SlatePrimary = Color(0xFF0F172A)
val IndigoAccent = Color(0xFF2563EB)
val SurfaceBackground = Color(0xFFF8FAFC)
val CardSurface = Color(0xFFFFFFFF)

private val LightColorScheme = lightColorScheme(
    primary = IndigoAccent,
    onPrimary = Color.White,
    secondary = EmeraldIncome,
    onSecondary = Color.White,
    tertiary = CoralExpense,
    background = SurfaceBackground,
    onBackground = SlatePrimary,
    surface = CardSurface,
    onSurface = SlatePrimary
)

@Composable
fun VoiceFinanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content
    )
}
