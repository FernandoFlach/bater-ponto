package br.fernando.baterponto.dados

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DiaTest {
    private val pontos = listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(13, 0), LocalTime.of(17, 0))
    private val semana = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    private val segunda = LocalDate.of(2026, 11, 30)

    private fun lembrete(id: Int, h: Int, dias: Set<DayOfWeek> = emptySet(), data: LocalDate? = null, ativo: Boolean = true) =
        Lembrete(id, "L$id", LocalTime.of(h, 30), dias, data, ativo = ativo)

    @Test
    fun misturaPontoELembreteEmOrdem() {
        val eventos = Dia.eventos(segunda, pontos, semana, listOf(lembrete(1, 15, dias = setOf(DayOfWeek.MONDAY))))
        assertEquals(listOf("08:00", "12:00", "13:00", "15:30", "17:00"), eventos.map { it.horario.toString() })
        assertEquals("l1", eventos[3].chave)
    }

    @Test
    fun fimDeSemanaSemPonto() {
        val sabado = LocalDate.of(2026, 12, 5)
        assertEquals(0, Dia.eventos(sabado, pontos, semana, emptyList()).size)
    }

    @Test
    fun lembreteUnicoSoNaData() {
        val l = lembrete(2, 9, data = segunda.plusDays(1), ativo = false)
        assertEquals(0, Dia.eventos(segunda, pontos, emptySet(), listOf(l)).size)
        assertEquals(1, Dia.eventos(segunda.plusDays(1), pontos, emptySet(), listOf(l)).size)
    }

    @Test
    fun recorrenteDesligadoNaoAparece() {
        val l = lembrete(3, 9, dias = setOf(DayOfWeek.MONDAY), ativo = false)
        assertEquals(0, Dia.eventos(segunda, pontos, emptySet(), listOf(l)).size)
    }
}
