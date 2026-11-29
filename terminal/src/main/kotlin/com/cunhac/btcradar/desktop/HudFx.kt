package com.cunhac.btcradar.desktop

import androidx.compose.animation.Animatable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Efeitos do HUD holográfico do Jarvis. Tudo é desenho leve em Canvas (sem imagens) e respeita a
 * opção "Movimento reduzido" (⚙): com ela ligada, os desenhos ficam parados.
 * O ciano holográfico é exclusivo do Jarvis — o resto do app segue com o acento dourado.
 */
object Hud {
    /** Cor do Jarvis (ciano holográfico), legível nos dois temas. */
    val Holo: Color get() = if (Look.dark) Color(0xFF4FD8EB) else Color(0xFF0A7E96)
    val HoloDim: Color get() = Holo.copy(alpha = if (Look.dark) 0.35f else 0.45f)
}

/**
 * Núcleo do Jarvis: anéis concêntricos com segmentos que giram; mais rápido e mais brilhante quando ele
 * está pensando, ouvindo ou falando ([energy] 0 → 1).
 */
@Composable
fun JarvisCore(size: Dp, energy: Float, modifier: Modifier = Modifier) {
    val still = Look.reducedMotion
    val t = rememberInfiniteTransition(label = "core")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(if (energy > 0.5f) 2600 else 9000, easing = LinearEasing)), label = "spin")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(if (energy > 0.5f) 700 else 1800), RepeatMode.Reverse), label = "pulse")
    val holo = Hud.Holo
    Canvas(modifier.size(size)) {
        val c = center; val r = this.size.minDimension / 2f
        val a = if (still) 0f else spin
        val p = if (still) 0.5f else pulse
        // Brilho de fundo
        drawCircle(Brush.radialGradient(listOf(holo.copy(alpha = 0.10f + 0.25f * energy * p), Color.Transparent), c, r), r, c)
        // Anel externo segmentado (gira num sentido)
        rotate(a, c) {
            for (i in 0 until 12) drawArc(holo.copy(alpha = 0.55f + 0.35f * energy), i * 30f, 18f, false,
                Offset(c.x - r * 0.92f, c.y - r * 0.92f), Size(r * 1.84f, r * 1.84f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
        }
        // Anel do meio (gira no outro sentido, mais rápido)
        rotate(-a * 1.6f, c) {
            for (i in 0 until 3) drawArc(holo.copy(alpha = 0.8f), i * 120f, 70f, false,
                Offset(c.x - r * 0.66f, c.y - r * 0.66f), Size(r * 1.32f, r * 1.32f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))
        }
        // Marcas radiais finas
        for (i in 0 until 24) {
            val ang = (i * 15f + a * 0.25f) * PI.toFloat() / 180f
            val r1 = r * 0.42f; val r2 = r * (if (i % 2 == 0) 0.50f else 0.46f)
            drawLine(holo.copy(alpha = 0.45f), Offset(c.x + cos(ang) * r1, c.y + sin(ang) * r1), Offset(c.x + cos(ang) * r2, c.y + sin(ang) * r2), r * 0.025f)
        }
        // Núcleo que pulsa
        drawCircle(holo.copy(alpha = 0.35f + 0.5f * p * (0.4f + 0.6f * energy)), r * (0.22f + 0.06f * p * energy), c)
        drawCircle(Color.White.copy(alpha = 0.55f + 0.35f * energy * p), r * 0.10f, c)
    }
}

/** Cantos de mira (HUD) desenhados por cima do conteúdo, como molduras holográficas. */
fun Modifier.hudCorners(color: Color, len: Dp = 10.dp, width: Dp = 1.5.dp): Modifier = drawWithContent {
    drawContent()
    val l = len.toPx(); val w = width.toPx(); val s = size
    fun corner(x: Float, y: Float, dx: Float, dy: Float) {
        drawLine(color, Offset(x, y), Offset(x + dx * l, y), w)
        drawLine(color, Offset(x, y), Offset(x, y + dy * l), w)
    }
    corner(w / 2, w / 2, 1f, 1f); corner(s.width - w / 2, w / 2, -1f, 1f)
    corner(w / 2, s.height - w / 2, 1f, -1f); corner(s.width - w / 2, s.height - w / 2, -1f, -1f)
}

/** Fundo de grade holográfica fina (só no tema escuro). */
fun Modifier.hudGrid(color: Color, step: Dp = 22.dp): Modifier = drawWithContent {
    if (Look.dark) {
        val st = step.toPx()
        var x = 0f; while (x < size.width) { drawLine(color, Offset(x, 0f), Offset(x, size.height), 1f); x += st }
        var y = 0f; while (y < size.height) { drawLine(color, Offset(0f, y), Offset(size.width, y), 1f); y += st }
    }
    drawContent()
}

/**
 * Varredura de confirmação: quando o Jarvis faz uma ação na tela ([AppControl.actedAt]), uma faixa
 * holográfica desce pela área uma vez (~0,7 s). Não bloqueia cliques.
 */
@Composable
fun ActionSweep(modifier: Modifier = Modifier) {
    val at = AppControl.actedAt
    val prog = remember { Animatable(1f) }
    LaunchedEffect(at) {
        if (at == 0L || Look.reducedMotion) return@LaunchedEffect
        prog.snapTo(0f); prog.animateTo(1f, tween(700, easing = LinearEasing))
    }
    val holo = Hud.Holo
    Canvas(modifier.fillMaxSize()) {
        val p = prog.value
        if (p >= 1f) return@Canvas
        val y = size.height * p
        val band = 90.dp.toPx()
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, holo.copy(alpha = 0.10f * (1 - p)), Color.Transparent), y - band, y + 4f),
            Offset(0f, y - band), Size(size.width, band))
        drawLine(holo.copy(alpha = 0.85f * (1 - p)), Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
    }
}

/** Cor que acende ao mudar ([key]) e volta ao normal: preço sobe → verde, cai → vermelho. */
@Composable
fun flashColor(value: Double?, base: Color, up: Color, down: Color): Color {
    val anim = remember { Animatable(base) }
    val prev = remember { doubleArrayOf(Double.NaN) }
    LaunchedEffect(value, base) {
        val v = value ?: return@LaunchedEffect
        val last = prev[0]; prev[0] = v
        if (last.isNaN() || v == last || Look.reducedMotion) { anim.snapTo(base); return@LaunchedEffect }
        anim.snapTo(if (v > last) up else down)
        anim.animateTo(base, tween(900))
    }
    return anim.value
}

/** Caixa com o núcleo do Jarvis centralizado (estado vazio do painel). */
@Composable
fun JarvisCoreHero(energy: Float) = Box(Modifier.size(132.dp)) { JarvisCore(132.dp, energy) }
