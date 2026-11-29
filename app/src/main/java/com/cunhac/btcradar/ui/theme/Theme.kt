package com.cunhac.btcradar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

object C {
    // Mesma paleta "terminal noturno âmbar" do terminal (desktop/Ui.kt, objeto Q, tema escuro).
    val Bg = Color(0xFF0E0D0C)
    val Surface = Color(0xFF161513)
    val Line = Color(0xFF2B2825)
    val Text = Color(0xFFEEEAE4)
    val Muted = Color(0xFF9C958C)
    val Up = Color(0xFF22C38E)      // compra / short liquidado / entrada no ETF
    val Down = Color(0xFFF0525C)    // venda / long liquidado / saída do ETF
    val Accent = Color(0xFFF7931A)  // laranja Bitcoin, só para destaque
}

val Mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = C.Text)

@Composable
fun RadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = C.Bg, surface = C.Surface, primary = C.Accent,
            onBackground = C.Text, onSurface = C.Text,
        ),
        content = content,
    )
}
