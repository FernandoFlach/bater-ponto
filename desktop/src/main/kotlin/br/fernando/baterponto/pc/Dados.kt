package br.fernando.baterponto.pc

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.fernando.baterponto.dados.Agenda
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONObject

/** Lembrete do PC. Com [link], fecha ficando 15 s no site; sem link, fecha digitando o texto. */
data class LembretePc(
    val id: Int,
    val texto: String,
    val horario: LocalTime,
    /** Vazio quando é de uma vez só; aí vale a [data]. */
    val dias: Set<DayOfWeek>,
    val data: LocalDate?,
    val link: String? = null,
    val ativo: Boolean = true,
) {
    val unico get() = dias.isEmpty()

    fun proximo(desde: LocalDateTime): LocalDateTime? = when {
        !ativo -> null
        unico -> Agenda.unico(desde, horario, data)
        else -> Agenda.proximo(desde, horario, dias)
    }
}

/** Onde o PC guarda tudo: %APPDATA%\BaterPonto no Windows. */
object Pasta {
    val pasta: File by lazy {
        val casa = File(System.getProperty("user.home"))
        val sistema = System.getProperty("os.name").orEmpty().lowercase()
        (
            if (sistema.contains("win")) {
                File(System.getenv("APPDATA") ?: File(casa, "AppData/Roaming").path, "BaterPonto")
            } else {
                File(casa, ".local/share/bater-ponto")
            }
            ).apply { mkdirs() }
    }
}

/**
 * Estado do programa, lido e salvo num JSON. Só é mexido na thread da interface,
 * então não precisa de trava.
 */
class Dados {
    private val arquivo = File(Pasta.pasta, "dados.json")

    var lembretes by mutableStateOf(listOf<LembretePc>())
        private set

    /** Lembretes que tocaram e ainda não foram resolvidos, na ordem. */
    var fila by mutableStateOf(listOf<Int>())
        private set

    var iniciarComWindows by mutableStateOf(true)
        private set

    private var proximoId = 1
    private var ultimaVerificacao: LocalDateTime = LocalDateTime.now()

    init {
        ler()
    }

    fun salvarLembrete(l: LembretePc): LembretePc {
        val final = if (l.id <= 0) l.copy(id = proximoId++) else l
        val i = lembretes.indexOfFirst { it.id == final.id }
        lembretes = if (i >= 0) lembretes.toMutableList().also { it[i] = final } else lembretes + final
        gravar()
        return final
    }

    fun apagar(id: Int) {
        lembretes = lembretes.filter { it.id != id }
        fila = fila - id
        gravar()
    }

    fun mudarIniciarComWindows(ligado: Boolean) {
        iniciarComWindows = ligado
        gravar()
    }

    fun entrarNaFila(id: Int) {
        if (id !in fila) fila = fila + id
        gravar()
    }

    /** Resolvido: sai da fila. O de uma vez só que já tocou some da lista. */
    fun resolver(id: Int) {
        fila = fila - id
        val l = lembretes.firstOrNull { it.id == id }
        if (l != null && l.unico && !l.ativo) lembretes = lembretes.filter { it.id != id }
        gravar()
    }

    /**
     * Confere o que tocou desde a última olhada. Pega também o que passou com o PC
     * desligado, desde que tenha sido nas últimas 12 horas.
     */
    fun verificar(agora: LocalDateTime = LocalDateTime.now()) {
        val desde = maxOf(ultimaVerificacao, agora.minusHours(12))
        lembretes.forEach { l ->
            val quando = l.proximo(desde) ?: return@forEach
            if (quando.isAfter(agora)) return@forEach
            if (l.id !in fila) fila = fila + l.id
            if (l.unico) {
                // Já tocou: fica desligado até ser resolvido, aí some.
                lembretes = lembretes.map { if (it.id == l.id) it.copy(ativo = false) else it }
            }
        }
        // Grava sempre, para a hora da última olhada sobreviver ao PC desligar.
        ultimaVerificacao = agora
        gravar()
    }

    private fun ler() {
        if (!arquivo.exists()) return
        runCatching {
            val o = JSONObject(arquivo.readText())
            proximoId = o.optInt("proximoId", 1)
            iniciarComWindows = o.optBoolean("iniciarComWindows", true)
            o.optString("ultimaVerificacao").takeIf { it.isNotBlank() }?.let {
                ultimaVerificacao = LocalDateTime.parse(it)
            }
            val lista = o.optJSONArray("lembretes") ?: JSONArray()
            lembretes = (0 until lista.length()).mapNotNull { runCatching { lerLembrete(lista.getJSONObject(it)) }.getOrNull() }
            val f = o.optJSONArray("fila") ?: JSONArray()
            fila = (0 until f.length()).map { f.getInt(it) }.filter { id -> lembretes.any { it.id == id } }
        }
    }

    private fun gravar() {
        val o = JSONObject()
        o.put("proximoId", proximoId)
        o.put("iniciarComWindows", iniciarComWindows)
        o.put("ultimaVerificacao", ultimaVerificacao.toString())
        o.put("lembretes", JSONArray().apply { lembretes.forEach { put(escreverLembrete(it)) } })
        o.put("fila", JSONArray(fila))
        // Grava num arquivo ao lado e troca, para não corromper se o PC desligar no meio.
        val temp = File(arquivo.parentFile, "dados.json.tmp")
        temp.writeText(o.toString(2))
        if (!temp.renameTo(arquivo)) {
            arquivo.delete()
            temp.renameTo(arquivo)
        }
    }

    private fun escreverLembrete(l: LembretePc) = JSONObject().apply {
        put("id", l.id)
        put("texto", l.texto)
        put("horario", l.horario.toString())
        put("dias", JSONArray(l.dias.map { it.name }))
        put("data", l.data?.toString() ?: JSONObject.NULL)
        put("link", l.link ?: JSONObject.NULL)
        put("ativo", l.ativo)
    }

    private fun lerLembrete(o: JSONObject): LembretePc {
        val dias = o.optJSONArray("dias") ?: JSONArray()
        fun textoOuNulo(chave: String) = if (o.isNull(chave)) null else o.optString(chave).takeIf { it.isNotBlank() }
        return LembretePc(
            id = o.getInt("id"),
            texto = o.getString("texto"),
            horario = LocalTime.parse(o.getString("horario")),
            dias = (0 until dias.length()).map { DayOfWeek.valueOf(dias.getString(it)) }.toSet(),
            data = textoOuNulo("data")?.let(LocalDate::parse),
            link = textoOuNulo("link"),
            ativo = o.optBoolean("ativo", true),
        )
    }
}
