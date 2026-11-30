package br.fernando.baterponto.lembrete

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import br.fernando.baterponto.dados.Preferencias

/** Abrir o app de ponto e saber se ele está na frente. */
object AppDoPonto {

    data class AppInstalado(val nome: String, val pacote: String)

    fun abrir(context: Context): Boolean {
        val pacote = Preferencias(context).pacoteDoPonto ?: return false
        val intent = context.packageManager.getLaunchIntentForPackage(pacote) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    /** Apps que aparecem na gaveta, para escolher o Sólides. */
    fun instalados(context: Context): List<AppInstalado> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { AppInstalado(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.pacote != context.packageName }
            .distinctBy { it.pacote }
            .sortedBy { it.nome.lowercase() }
    }

    /** Palpite para a primeira vez: algum app com "sólides" ou "solides" no nome. */
    fun sugerirSolides(context: Context): AppInstalado? = instalados(context).firstOrNull {
        val nome = it.nome.lowercase()
        "sólides" in nome || "solides" in nome || "solides" in it.pacote.lowercase()
    }
}

/**
 * Acompanha qual app está na frente pelos eventos de uso do Android. Precisa da
 * permissão "acesso ao uso". Lê só os eventos novos a cada chamada.
 */
class AppNaFrente(context: Context) {
    private val uso = context.getSystemService(UsageStatsManager::class.java)
    private var ultimaLeitura = System.currentTimeMillis() - 10 * 60 * 1000L
    private var pacoteAtual: String? = null

    fun pacote(): String? {
        val agora = System.currentTimeMillis()
        // Pequena sobreposição com a leitura anterior para não perder evento na borda.
        val eventos = uso.queryEvents(ultimaLeitura - 2000, agora)
        val evento = UsageEvents.Event()
        while (eventos.hasNextEvent()) {
            eventos.getNextEvent(evento)
            if (evento.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                pacoteAtual = evento.packageName
            }
        }
        ultimaLeitura = agora
        return pacoteAtual
    }
}
