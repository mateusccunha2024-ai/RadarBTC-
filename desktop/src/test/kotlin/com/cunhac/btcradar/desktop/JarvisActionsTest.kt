package com.cunhac.btcradar.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JarvisActionsTest {
    @Test fun questionsAreNotCommands() {
        assertFalse(JarvisActions.isCommand("como está o livro?"))
        assertFalse(JarvisActions.isCommand("o que é funding?"))
        assertNull(JarvisActions.handle(null, "qual o preço do BTC?"))
        // "open interest" não é o verbo "open"; "mostra o funding" não muda a tela → vai para os dados.
        assertFalse(JarvisActions.isCommand("qual o open interest agora?"))
        assertNull(JarvisActions.handle(null, "mostra o funding"))
    }

    @Test fun commandsAreRecognized() {
        assertTrue(JarvisActions.isCommand("abre o livro da Binance"))
        assertTrue(JarvisActions.isCommand("vai para ETFs"))
        assertTrue(JarvisActions.isCommand("tema claro"))
        assertTrue(JarvisActions.isCommand("open the order book"))
        assertTrue(JarvisActions.isCommand("go to ETFs"))
    }

    @Test fun openTabRequestsNavigation() {
        AppControl.tab = null
        val r = JarvisActions.handle(null, "vai para os ETFs")
        assertTrue(r!!.text.contains("ETFs"))
        assertEquals("ETFs", AppControl.tab)
        AppControl.tab = null
        JarvisActions.handle(null, "mostra o histórico de paredes")
        assertEquals("LIQUIDITY HISTORY", AppControl.tab)
        AppControl.tab = null
    }
}
