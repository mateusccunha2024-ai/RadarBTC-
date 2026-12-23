package com.cunhac.btcradar.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.cunhac.btcradar.ui.theme.RadarTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/** Verifica o evento de clique no mesmo componente usado pela barra de abas desktop. */
@OptIn(ExperimentalComposeUiApi::class)
class TerminalNavigationInteractionTest {
    @Test fun clickingFilterChipReportsTheSelectedOption() {
        var selectedOption = -1
        val scene = ImageComposeScene(320, 80, Density(1f)) {
            RadarTheme {
                androidx.compose.runtime.CompositionLocalProvider(LocalCompact provides false) {
                    Chips(label = null, options = listOf("15m", "1h", "4h"), selected = 0) {
                        selectedOption = it
                    }
                }
            }
        }
        try {
            scene.render(0L)
            // A segunda opção começa após a primeira etiqueta e o espaçamento horizontal do FlowRow.
            val point = Offset(52f, 12f)
            scene.sendPointerEvent(PointerEventType.Move, point, timeMillis = 1L)
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = 2L)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = 3L)
            scene.render(16_000_000L)
            assertEquals("O clique no segundo filtro deve reportar o índice 1.", 1, selectedOption)
        } finally {
            scene.close()
        }
    }

    @Test fun clickingDesktopTabButtonRequestsTheSelectedModule() {
        var requestedTab: String? = null
        val scene = ImageComposeScene(240, 80, Density(1f)) {
            RadarTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    TerminalTabButton("LIQUIDITY WALLS", selected = false) { requestedTab = it }
                }
            }
        }
        try {
            scene.render(0L)
            val point = Offset(120f, 40f)
            scene.sendPointerEvent(PointerEventType.Move, point, timeMillis = 1L)
            scene.sendPointerEvent(PointerEventType.Press, point, timeMillis = 2L)
            scene.sendPointerEvent(PointerEventType.Release, point, timeMillis = 3L)
            scene.render(16_000_000L)
            assertEquals("O clique na aba deve solicitar o módulo correto.", "LIQUIDITY WALLS", requestedTab)
        } finally {
            scene.close()
        }
    }
}
