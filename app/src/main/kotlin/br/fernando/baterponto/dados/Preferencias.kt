package br.fernando.baterponto.dados

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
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

    /** Entrada só no Wi-Fi da empresa: liga a espera e guarda o nome da rede. */
    var entradaSoNoWifi: Boolean
        get() = prefs.getBoolean("entrada_so_no_wifi", false)
        set(valor) = prefs.edit().putBoolean("entrada_so_no_wifi", valor).apply()

    var wifiEmpresa: String?
        get() = prefs.getString("wifi_empresa", null)
        set(valor) = prefs.edit().putString("wifi_empresa", valor).apply()

    /** Último dia em que a entrada tocou pelo Wi-Fi (ou pela reserva), para tocar uma vez por dia. */
    var ultimaEntrada: LocalDate?
        get() = prefs.getString("ultima_entrada", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        set(valor) {
            prefs.edit().putString("ultima_entrada", valor?.toString()).commit()
        }

    /** A entrada disparou fora do Wi-Fi e está esperando conectar. */
    var esperandoWifi: Boolean
        get() = prefs.getBoolean("esperando_wifi", false)
        set(valor) {
            prefs.edit().putBoolean("esperando_wifi", valor).commit()
        }

    /**
     * Avisos disparados que ainda não foram resolvidos, na ordem em que dispararam.
     * "ponto" é o ponto; "l<id>" é um lembrete. Usa commit para não se perder se o
     * celular desligar logo em seguida.
     */
    fun fila(): List<String> =
        prefs.getString("fila", "").orEmpty().split(",").filter { it.isNotBlank() }

    fun entrarNaFila(chave: String) {
        val atual = fila()
        if (chave !in atual) prefs.edit().putString("fila", (atual + chave).joinToString(",")).commit()
    }

    fun sairDaFila(chave: String) {
        prefs.edit().putString("fila", (fila() - chave).joinToString(",")).commit()
    }

    companion object {
        val PADRAO_HORARIOS = listOf(8 * 60, 12 * 60, 13 * 60, 17 * 60)
        val PADRAO_DIAS = setOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
        )
    }
}
