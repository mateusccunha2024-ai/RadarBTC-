package com.cunhac.btcradar.desktop

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.cunhac.btcradar.ui.theme.RadarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Interação real de ponteiro no ComposeScene; não apenas renderização de screenshots. */
@OptIn(ExperimentalComposeUiApi::class)
class LearningGuideInteractionTest {
    private fun click(scene: ImageComposeScene, x: Float, y: Float) {
        val point = Offset(x, y)
        scene.sendPointerEvent(PointerEventType.Move, point, timeMillis = 1L)
        scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = 2L)
        scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = 3L)
        scene.render(16_000_000L)
    }

    @Test fun nextChapterClickPersistsTheNewChapter() {
        val key = "guide.MACRO.chapter"
        SettingsStore.put(key, 0)
        val scene = ImageComposeScene(900, 900, Density(1f)) {
            RadarTheme {
                androidx.compose.runtime.CompositionLocalProvider(LocalCompact provides false) {
                    LearningSheet("MACRO") {}
                }
            }
        }
        try {
            scene.render(0L)
            // Painel desktop encosta à direita (520 dp); "Próximo" fica à direita na linha inferior.
            click(scene, x = 846f, y = 828f)
            assertEquals("O clique em Próximo deve avançar e persistir o capítulo.", 1, SettingsStore.i(key, -1))
        } finally {
            scene.close()
            SettingsStore.put(key, 0)
        }
    }

    @Test fun clickingOutsideTheGuideClosesTheOverlay() {
        var closed = false
        val scene = ImageComposeScene(900, 900, Density(1f)) {
            RadarTheme {
                androidx.compose.runtime.CompositionLocalProvider(LocalCompact provides false) {
                    LearningSheet("ORDERFLOW") { closed = true }
                }
            }
        }
        try {
            scene.render(0L)
            // O overlay cobre a tela; a área à esquerda do painel é o alvo para fechar.
            click(scene, x = 120f, y = 450f)
            assertTrue("Clique fora do painel deve chamar onClose.", closed)
        } finally {
            scene.close()
        }
    }
}
