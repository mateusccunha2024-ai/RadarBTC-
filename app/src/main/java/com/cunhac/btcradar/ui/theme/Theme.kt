package com.cunhac.btcradar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.cunhac.btcradar.desktop.Look
import com.cunhac.btcradar.desktop.Q

/** Cores compartilhadas com as superfícies do terminal para evitar divergência entre telas. */
object C {
    val Bg get() = Q.Bg
    val Surface get() = Q.Panel
    val Line get() = Q.Line
    val Text get() = Q.Text
    val Muted get() = Q.Muted
    val Up get() = Q.Buy
    val Down get() = Q.Sell
    val Accent get() = Q.Accent
}

val Mono: TextStyle
    get() = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = C.Text)

@Composable
fun RadarTheme(content: @Composable () -> Unit) {
    val scheme = if (Look.dark) {
        darkColorScheme(
            background = C.Bg,
            surface = C.Surface,
            primary = C.Accent,
            secondary = C.Accent,
            error = C.Down,
            onBackground = C.Text,
            onSurface = C.Text,
            onSurfaceVariant = C.Muted,
        )
    } else {
        lightColorScheme(
            background = C.Bg,
            surface = C.Surface,
            primary = C.Accent,
            secondary = C.Accent,
            error = C.Down,
            onBackground = C.Text,
            onSurface = C.Text,
            onSurfaceVariant = C.Muted,
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
