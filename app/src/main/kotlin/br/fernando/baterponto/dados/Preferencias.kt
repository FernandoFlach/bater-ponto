package br.fernando.baterponto.dados

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalTime

/** Tudo o que o app guarda, num SharedPreferences só. */
class Preferencias(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("bater_ponto", Context.MODE_PRIVATE)

    fun horarios(): List<LocalTime> = PADRAO_HORARIOS.indices.map { i ->
        val minutos = prefs.getInt("horario_$i", PADRAO_HORARIOS[i])
        LocalTime.of(minutos / 60, minutos % 60)
    }

    fun salvarHorario(indice: Int, horario: LocalTime) {
        prefs.edit().putInt("horario_$indice", horario.hour * 60 + horario.minute).apply()
    }

    fun dias(): Set<DayOfWeek> {
        val salvos = prefs.getStringSet("dias", null) ?: return PADRAO_DIAS
        return salvos.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }.toSet()
    }

    fun salvarDias(dias: Set<DayOfWeek>) {
        prefs.edit().putStringSet("dias", dias.map { it.name }.toSet()).apply()
    }

    /** Pacote do app de ponto (o Sólides) escolhido nas configurações. */
    var pacoteDoPonto: String?
        get() = prefs.getString("pacote_ponto", null)
        set(valor) = prefs.edit().putString("pacote_ponto", valor).apply()

    var nomeDoPonto: String?
        get() = prefs.getString("nome_ponto", null)
        set(valor) = prefs.edit().putString("nome_ponto", valor).apply()

    /**
     * Fica true do disparo até você passar o tempo pedido dentro do app de ponto.
     * Usa commit para não se perder se o celular desligar logo em seguida.
     */
    var pendente: Boolean
        get() = prefs.getBoolean("pendente", false)
        set(valor) {
            prefs.edit().putBoolean("pendente", valor).commit()
        }

    companion object {
        val PADRAO_HORARIOS = listOf(8 * 60, 12 * 60, 13 * 60, 17 * 60)
        val PADRAO_DIAS = setOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
        )
    }
}
