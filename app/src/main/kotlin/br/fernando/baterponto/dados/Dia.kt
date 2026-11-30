package br.fernando.baterponto.dados

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** Um aviso que cai num dia, para o relógio e a lista da capa. */
data class EventoDoDia(
    val horario: LocalTime,
    val titulo: String,
    val ehPonto: Boolean,
    /** Chave na fila de avisos ("ponto" ou "l<id>"). */
    val chave: String,
)

object Dia {
    val NOMES_PONTO = listOf("Entrada", "Saída para o almoço", "Volta do almoço", "Saída")

    /** Tudo o que dispara em [data], em ordem de horário. Puro, para dar para testar. */
    fun eventos(
        data: LocalDate,
        horariosPonto: List<LocalTime>,
        diasPonto: Set<DayOfWeek>,
        lembretes: List<Lembrete>,
    ): List<EventoDoDia> {
        val lista = mutableListOf<EventoDoDia>()
        if (data.dayOfWeek in diasPonto) {
            horariosPonto.forEachIndexed { i, h ->
                lista += EventoDoDia(h, NOMES_PONTO.getOrElse(i) { "Ponto" }, ehPonto = true, chave = "ponto")
            }
        }
        lembretes.forEach { l ->
            // O de uma vez se desliga sozinho ao disparar, mas continua no dia dele.
            val cai = if (l.unico) l.data == data else l.ativo && data.dayOfWeek in l.dias
            if (cai) lista += EventoDoDia(l.horario, l.texto, ehPonto = false, chave = l.chave)
        }
        return lista.sortedBy { it.horario }
    }
}
