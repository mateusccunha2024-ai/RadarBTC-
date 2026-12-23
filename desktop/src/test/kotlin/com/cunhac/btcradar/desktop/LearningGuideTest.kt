package com.cunhac.btcradar.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class LearningGuideTest {
    @Test fun everyVisibleTerminalModuleHasASevenPartGuide() {
        val expected = listOf(
            "ORDERFLOW", "FOOTPRINT", "LIQUIDITY WALLS", "LIQUIDITY HISTORY", "MAGNET ZONES",
            "LONG & SHORT FLOW", "MARKET FLOW CORRELATION", "LARGE TRADES", "LIQUIDATION RADAR",
            "ETFs", "ALERTAS", "STATUS", "MACRO",
        )
        expected.forEach { tab ->
            val guide = LEARNING_GUIDES[tab]
            assertNotNull("Guia ausente para $tab", guide)
            assertEquals("Guia incompleto para $tab", 7, guide!!.sections.size)
        }
    }
}

[executed on device: Mateus-Pedro (35582f1b-200c-4dc9-aaee-1ba0f976d1da)]