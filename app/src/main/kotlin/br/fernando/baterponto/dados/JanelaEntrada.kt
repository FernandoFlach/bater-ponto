package br.fernando.baterponto.dados

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Quando conectar no Wi-Fi da empresa pode tocar a entrada. Puro, para dar para testar. */
object JanelaEntrada {
    /** Quanto antes da entrada já vale chegar e tocar. */
    const val HORAS_ANTES = 3L

    /** Reserva: se não tocou até esse tanto depois da entrada, toca mesmo sem o Wi-Fi. */
    const val MINUTOS_RESERVA = 10L

    /**
     * Toca ao conectar se: é dia de ponto, ainda não tocou hoje e está entre 3 horas
     * antes da entrada e o horário seguinte do ponto (a saída para o almoço).
     */
    fun podeTocar(
        agora: LocalDateTime,
        entrada: LocalTime,
        limite: LocalTime,
        dias: Set<DayOfWeek>,
        ultimaEntrada: LocalDate?,
    ): Boolean {
        if (agora.dayOfWeek !in dias) return false
        if (ultimaEntrada == agora.toLocalDate()) return false
        val hora = agora.toLocalTime()
        val inicio = entrada.minusHours(HORAS_ANTES).takeIf { it.isBefore(entrada) } ?: LocalTime.MIN
        return !hora.isBefore(inicio) && hora.isBefore(limite)
    }
}
