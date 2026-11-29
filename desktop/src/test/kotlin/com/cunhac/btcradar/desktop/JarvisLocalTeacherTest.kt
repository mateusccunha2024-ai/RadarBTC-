package com.cunhac.btcradar.desktop

import org.junit.Assert.assertEquals
import org.junit.Test

class JarvisLocalTeacherTest {
    @Test fun parsesOnlyJsonSearches() {
        val answer = """
            {
              "searches": [
                "fluxo líquido dos ETFs spot de Bitcoin nos últimos sete dias",
                "calendário de divulgação do CPI dos Estados Unidos"
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf(
                "fluxo líquido dos ETFs spot de Bitcoin nos últimos sete dias",
                "calendário de divulgação do CPI dos Estados Unidos"
            ),
            JarvisLocalTeacher.parseSuggestions(answer)
        )
    }

    @Test fun duplicateUnsafeAndExcessSuggestionsAreRejected() {
        val answer = """
            {
              "searches": [
                "consulta válida para o mercado de Bitcoin",
                "consulta válida para o mercado de Bitcoin",
                "https://example.com",
                "importar dados; executar programa",
                "comparação entre juros e dólar",
                "fluxo semanal dos ETFs",
                "posições em aberto de futuros"
              ]
            }
        """.trimIndent()

        assertEquals(
            listOf(
                "consulta válida para o mercado de Bitcoin",
                "comparação entre juros e dólar",
                "fluxo semanal dos ETFs"
            ),
            JarvisLocalTeacher.parseSuggestions(answer)
        )
    }

    @Test fun malformedOrFreeTextResponseQueuesNothing() {
        assertEquals(emptyList<String>(), JarvisLocalTeacher.parseSuggestions("BUSCA: uma consulta em texto livre"))
        assertEquals(emptyList<String>(), JarvisLocalTeacher.parseSuggestions("{not-json"))
        assertEquals(emptyList<String>(), JarvisLocalTeacher.parseSuggestions("""{"other":["consulta"]}"""))
    }
}