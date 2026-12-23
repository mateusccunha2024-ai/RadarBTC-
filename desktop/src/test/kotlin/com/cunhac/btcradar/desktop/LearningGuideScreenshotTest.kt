package com.cunhac.btcradar.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.cunhac.btcradar.ui.theme.RadarTheme
import org.jetbrains.skia.EncodedImageFormat
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.imageio.ImageIO

/** Renderização de regressão dos tutoriais em dimensões desktop e mobile, sem feeds externos. */
@OptIn(ExperimentalComposeUiApi::class)
class LearningGuideScreenshotTest {
    @Test fun rendersMacroAndOrderBookGuidesOnDesktopAndMobile() {
        val output = File("build/guide-screenshots").apply { mkdirs() }

        fun render(name: String, tab: String, width: Int, height: Int, compact: Boolean) {
            val scene = ImageComposeScene(width, height, Density(1f)) {
                RadarTheme {
                    CompositionLocalProvider(LocalCompact provides compact) {
                        LearningSheet(tab) {}
                    }
                }
            }
            try {
                val data = scene.render(0L).encodeToData(EncodedImageFormat.PNG)
                    ?: error("Compose não conseguiu codificar a captura $name")
                val target = File(output, "$name.png")
                target.writeBytes(data.bytes)
                val image = ImageIO.read(target) ?: error("PNG inválido: $target")
                assertTrue("Captura vazia: $name", target.length() > 2_000L)
                assertTrue("Largura incorreta: $name", image.width == width)
                assertTrue("Altura incorreta: $name", image.height == height)
            } finally {
                scene.close()
            }
        }

        render("macro-desktop", "MACRO", 900, 900, compact = false)
        render("orderbook-desktop", "ORDERFLOW", 900, 900, compact = false)
        render("macro-mobile", "MACRO", 412, 840, compact = true)
        render("orderbook-mobile", "ORDERFLOW", 412, 840, compact = true)
    }
}

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]