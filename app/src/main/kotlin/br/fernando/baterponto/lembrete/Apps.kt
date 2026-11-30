package br.fernando.baterponto.lembrete

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

/** Apps instalados: listar, abrir e achar o navegador. */
object Apps {

    data class AppInstalado(val nome: String, val pacote: String)

    private const val CHROME = "com.android.chrome"

    fun abrir(context: Context, pacote: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pacote) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun abrirLink(context: Context, link: String, pacote: String?): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (pacote != null) intent.setPackage(pacote)
        return runCatching { context.startActivity(intent) }.isSuccess ||
            runCatching { context.startActivity(intent.setPackage(null)) }.isSuccess
    }

    /** Chrome, se tiver; senão o navegador padrão. */
    fun navegador(context: Context): String? {
        val pm = context.packageManager
        if (pm.getLaunchIntentForPackage(CHROME) != null) return CHROME
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
        return pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName?.takeIf { it != "android" }
    }

    fun nomeDoApp(context: Context, pacote: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationInfo(pacote, 0).loadLabel(pm).toString()
    }.getOrNull()

    /** Apps que aparecem na gaveta. */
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

    /** Link digitado sem "https://" também vale. */
    fun normalizarLink(link: String): String {
        val limpo = link.trim()
        return if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(limpo)) limpo else "https://$limpo"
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
