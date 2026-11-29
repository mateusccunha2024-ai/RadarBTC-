package com.cunhac.btcradar.desktop

import com.cunhac.btcradar.engine.CORE_VENUES
import com.cunhac.btcradar.engine.OI_VENUES
import com.cunhac.btcradar.engine.Venue
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Toda lista indexada por corretora precisa ter uma posição para cada uma. Foi esse erro (listas do tamanho antigo)
 * que fechava o app quando Bitget, Hyperliquid e Coinbase entraram. Corretora nova → este teste avisa antes do build.
 */
class VenueArraysTest {
    @Test fun venueColorsCoverEveryVenue() {
        Look.useDark(true); assertTrue(VENUE_COLORS.size >= Venue.entries.size)
        Look.useDark(false); assertTrue(VENUE_COLORS.size >= Venue.entries.size)
        Look.useDark(true)
    }

    @Test fun orderflowShortLabelsCoverCoreVenues() {
        // Colunas do livro: toda corretora principal precisa de sigla (senão a coluna mostra o nome inteiro e corta).
        assertTrue(CORE_VENUES.all { it.label.isNotBlank() })
    }

    @Test fun openInterestTotalIgnoresSpotVenues() {
        // Coinbase é à vista (sem open interest): se entrasse na soma, o "OI somado" nunca apareceria.
        assertTrue(Venue.COINBASE !in OI_VENUES)
        assertTrue(OI_VENUES.all { !it.spot } && OI_VENUES.isNotEmpty())
    }
}
