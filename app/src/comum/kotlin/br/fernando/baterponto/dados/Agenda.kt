package br.fernando.baterponto.dados

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Cálculo puro do próximo disparo, separado do Android para dar para testar. */
object Agenda {

    /**
     * O próximo momento, depois de [agora], em que [horario] cai num dos [dias].
     * Devolve null se nenhum dia estiver marcado.
     */
    fun proximo(agora: LocalDateTime, horario: LocalTime, dias: Set<DayOfWeek>): LocalDateTime? {
        if (dias.isEmpty()) return null
        var data = agora.toLocalDate()
        repeat(8) {
            val candidato = data.atTime(horario)
            if (candidato.isAfter(agora) && candidato.dayOfWeek in dias) return candidato
            data = data.plusDays(1)
        }
        return null
    }

    /** Lembrete de uma vez só: dispara na [data], se ainda não passou. */
    fun unico(agora: LocalDateTime, horario: LocalTime, data: LocalDate?): LocalDateTime? =
        data?.atTime(horario)?.takeIf { it.isAfter(agora) }
}
