package br.fernando.baterponto.dados

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

/** Como o lembrete sai da tela. */
enum class Fechamento { TEXTO, APP, LINK }

data class Lembrete(
    val id: Int,
    val texto: String,
    val horario: LocalTime,
    /** Vazio quando é de uma vez só; aí vale a [data]. */
    val dias: Set<DayOfWeek>,
    val data: LocalDate?,
    val vibrar: Boolean = true,
    val som: Boolean = false,
    /** true: acende a tela na hora. false: aparece quando você ligar a tela. */
    val acender: Boolean = true,
    val fechamento: Fechamento = Fechamento.TEXTO,
    val pacote: String? = null,
    val nomeApp: String? = null,
    val link: String? = null,
    val ativo: Boolean = true,
) {
    val unico get() = dias.isEmpty()
    val chave get() = "l$id"
}

/** Lista de lembretes guardada como JSON no SharedPreferences. */
class Lembretes(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("lembretes", Context.MODE_PRIVATE)

    fun todos(): List<Lembrete> {
        val texto = prefs.getString("lista", null) ?: return emptyList()
        val lista = JSONArray(texto)
        return (0 until lista.length()).mapNotNull { runCatching { ler(lista.getJSONObject(it)) }.getOrNull() }
    }

    fun buscar(id: Int): Lembrete? = todos().firstOrNull { it.id == id }

    fun salvar(lembrete: Lembrete): Lembrete {
        val lista = todos().toMutableList()
        val final = if (lembrete.id <= 0) lembrete.copy(id = proximoId()) else lembrete
        val i = lista.indexOfFirst { it.id == final.id }
        if (i >= 0) lista[i] = final else lista += final
        gravar(lista)
        return final
    }

    fun apagar(id: Int) = gravar(todos().filter { it.id != id })

    private fun proximoId(): Int {
        val id = prefs.getInt("proximo_id", 1)
        prefs.edit().putInt("proximo_id", id + 1).commit()
        return id
    }

    private fun gravar(lista: List<Lembrete>) {
        val json = JSONArray()
        lista.forEach { json.put(escrever(it)) }
        prefs.edit().putString("lista", json.toString()).commit()
    }

    private fun escrever(l: Lembrete) = JSONObject().apply {
        put("id", l.id)
        put("texto", l.texto)
        put("horario", l.horario.toString())
        put("dias", JSONArray(l.dias.map { it.name }))
        put("data", l.data?.toString())
        put("vibrar", l.vibrar)
        put("som", l.som)
        put("acender", l.acender)
        put("fechamento", l.fechamento.name)
        put("pacote", l.pacote)
        put("nomeApp", l.nomeApp)
        put("link", l.link)
        put("ativo", l.ativo)
    }

    private fun ler(o: JSONObject): Lembrete {
        val dias = o.optJSONArray("dias") ?: JSONArray()
        fun textoOuNulo(chave: String) = if (o.isNull(chave)) null else o.optString(chave)
        return Lembrete(
            id = o.getInt("id"),
            texto = o.getString("texto"),
            horario = LocalTime.parse(o.getString("horario")),
            dias = (0 until dias.length()).map { DayOfWeek.valueOf(dias.getString(it)) }.toSet(),
            data = textoOuNulo("data")?.let(LocalDate::parse),
            vibrar = o.optBoolean("vibrar", true),
            som = o.optBoolean("som", false),
            acender = o.optBoolean("acender", true),
            fechamento = Fechamento.valueOf(o.optString("fechamento", "TEXTO")),
            pacote = textoOuNulo("pacote"),
            nomeApp = textoOuNulo("nomeApp"),
            link = textoOuNulo("link"),
            ativo = o.optBoolean("ativo", true),
        )
    }
}
