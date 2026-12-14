package br.fernando.baterponto.dados

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JanelaEntradaTest {
    private val semana = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    private val entrada = LocalTime.of(7, 35)
    private val almoco = LocalTime.of(12, 0)
    // 2026-12-14 é uma segunda.
    private fun em(h: Int, m: Int) = LocalDateTime.of(2026, 12, 14, h, m)

    @Test
    fun chegarAntesDaEntradaToca() {
        assertTrue(JanelaEntrada.podeTocar(em(7, 25), entrada, almoco, semana, null))
    }

    @Test
    fun cedoDemaisNaoToca() {
        assertFalse(JanelaEntrada.podeTocar(em(4, 0), entrada, almoco, semana, null))
    }

    @Test
    fun depoisDoAlmocoNaoToca() {
        assertFalse(JanelaEntrada.podeTocar(em(13, 0), entrada, almoco, semana, null))
    }

    @Test
    fun soUmaVezPorDia() {
        assertFalse(JanelaEntrada.podeTocar(em(8, 0), entrada, almoco, semana, LocalDate.of(2026, 12, 14)))
        assertTrue(JanelaEntrada.podeTocar(em(8, 0), entrada, almoco, semana, LocalDate.of(2026, 12, 11)))
    }

    @Test
    fun fimDeSemanaNaoToca() {
        assertFalse(JanelaEntrada.podeTocar(LocalDateTime.of(2026, 12, 12, 7, 30), entrada, almoco, semana, null))
    }
}
