package br.fernando.baterponto.dados

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextoTest {
    @Test
    fun ignoraAcentoEMaiuscula() {
        assertTrue(Texto.confere("TOMAR remedio", "Tomar remédio"))
        assertTrue(Texto.confere("ação", "ACAO"))
    }

    @Test
    fun espacoDoMeioConta() {
        assertFalse(Texto.confere("tomarremedio", "Tomar remédio"))
        assertFalse(Texto.confere("tomar  remedio", "Tomar remédio"))
    }

    @Test
    fun espacoDasPontasNaoConta() {
        assertTrue(Texto.confere("tomar remedio ", "Tomar remédio"))
    }

    @Test
    fun unicoNoFuturo() {
        val agora = LocalDateTime.of(2026, 11, 30, 10, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 2, 9, 0),
            Agenda.unico(agora, LocalTime.of(9, 0), LocalDate.of(2026, 12, 2)),
        )
        assertNull(Agenda.unico(agora, LocalTime.of(9, 0), LocalDate.of(2026, 11, 30)))
    }
}
