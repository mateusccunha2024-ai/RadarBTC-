package com.cunhac.btcradar.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Autoajuste diário: calibração pelo placar e ativos com muito stop. Sem rede. */
class JarvisTuneTest {
    @Test fun noCalibrationWithFewPlans() {
        assertNull(JarvisTune.fit(List(9) { 0.5 to true }))
    }

    @Test fun optimisticForecastsAreLowered() {
        // Previu 60% de alvo, mas só 20% bateram: o ajuste tem de baixar a chance.
        val pairs = List(40) { i -> 0.6 to (i % 5 == 0) }
        val c = JarvisTune.fit(pairs)!!
        val adj = c.apply(0.6)
        assertTrue("ajustada $adj", adj < 0.6 && adj > 0.2)
        assertEquals(40.0 / 60.0, c.w, 1e-9)
    }

    @Test fun staysInsideBounds() {
        val c = JarvisTune.fit(List(30) { i -> (i / 30.0) to (i > 15) })!!
        for (p in listOf(0.0, 0.5, 1.0)) assertTrue(c.apply(p) in 0.01..0.99)
    }

    @Test fun flagsSymbolsThatKeepHittingStop() {
        fun e(sym: String, i: Int, out: String) = ScoreEntry("$sym|$i", sym, "US", "2026-11-0$i", 10.0, 9.0, 12.0, 0, false, 0.5, 0.3, 0L, out)
        val list = List(8) { e("TSLA", it, if (it < 6) "stop" else "target") } + List(8) { e("NVDA", it, if (it < 3) "stop" else "target") } +
            List(5) { e("AMD", it, "stop") }
        assertEquals(listOf("TSLA"), JarvisTune.weak(list))
    }
}
