package br.fernando.baterponto.dados

import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgendaTest {
    private val semana = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)
    private val oito = LocalTime.of(8, 0)

    // 2026-11-30 é uma segunda.
    @Test
    fun antesDoHorarioDisparaHoje() {
        val agora = LocalDateTime.of(2026, 11, 30, 7, 0)
        assertEquals(LocalDateTime.of(2026, 11, 30, 8, 0), Agenda.proximo(agora, oito, semana))
    }

    @Test
    fun noHorarioExatoVaiParaOProximoDia() {
        val agora = LocalDateTime.of(2026, 11, 30, 8, 0)
        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 0), Agenda.proximo(agora, oito, semana))
    }

    @Test
    fun sextaDepoisDoHorarioPulaParaSegunda() {
        val agora = LocalDateTime.of(2026, 12, 4, 9, 0)
        assertEquals(LocalDateTime.of(2026, 12, 7, 8, 0), Agenda.proximo(agora, oito, semana))
    }

    @Test
    fun soSabadoEDomingo() {
        val agora = LocalDateTime.of(2026, 11, 30, 9, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 5, 8, 0),
            Agenda.proximo(agora, oito, setOf(SATURDAY, SUNDAY)),
        )
    }

    @Test
    fun mesmoDiaDaSemanaSemanaQueVem() {
        val agora = LocalDateTime.of(2026, 11, 30, 9, 0)
        assertEquals(LocalDateTime.of(2026, 12, 7, 8, 0), Agenda.proximo(agora, oito, setOf(MONDAY)))
    }

    @Test
    fun semDiasNaoDispara() {
        assertNull(Agenda.proximo(LocalDateTime.of(2026, 11, 30, 7, 0), oito, emptySet()))
    }
}
