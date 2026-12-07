package br.fernando.baterponto.alarme

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import br.fernando.baterponto.R
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete

/**
 * Entrada só no Wi-Fi da empresa: se na hora da entrada você ainda não está no Wi-Fi
 * escolhido, o aviso espera em silêncio e só aparece quando o celular conectar nele.
 * Quem acorda o app é o próprio Android, por um pedido de rede registrado com
 * PendingIntent, que funciona mesmo com o app fechado.
 */
object EsperaWifi {
    private const val ID_NOTIFICACAO = 3
    private const val CANAL = "servico"
    const val EXTRA_AGORA = "agora"

    /** Nome do Wi-Fi conectado, ou null se não der para saber (sem Wi-Fi ou sem localização). */
    fun wifiAtual(context: Context): String? {
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
        @Suppress("DEPRECATION")
        val nome = wifi.connectionInfo?.ssid?.removeSurrounding("\"") ?: return null
        return nome.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID.removeSurrounding("\"") && it != "<unknown ssid>" }
    }

    fun naEmpresa(context: Context): Boolean {
        val empresa = Preferencias(context).wifiEmpresa ?: return true
        return wifiAtual(context) == empresa
    }

    /** A entrada deve esperar o Wi-Fi agora? */
    fun deveEsperar(context: Context): Boolean {
        val prefs = Preferencias(context)
        return prefs.entradaSoNoWifi && prefs.wifiEmpresa != null && !naEmpresa(context)
    }

    fun comecar(context: Context) {
        Preferencias(context).esperandoWifi = true
        registrar(context)
        notificar(context)
    }

    /** Pede ao Android para avisar quando um Wi-Fi conectar. Some no reinício: o boot chama de novo. */
    fun registrar(context: Context) {
        val pedido = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        runCatching {
            context.getSystemService(ConnectivityManager::class.java).registerNetworkCallback(pedido, intentDoWifi(context))
        }
    }

    fun terminar(context: Context) {
        Preferencias(context).esperandoWifi = false
        runCatching {
            context.getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(intentDoWifi(context))
        }
        context.getSystemService(NotificationManager::class.java).cancel(ID_NOTIFICACAO)
    }

    fun disparar(context: Context) {
        terminar(context)
        Preferencias(context).entrarNaFila(ServicoLembrete.CHAVE_PONTO)
        ServicoLembrete.iniciar(context, disparou = ServicoLembrete.CHAVE_PONTO)
    }

    private fun intentDoWifi(context: Context) = PendingIntent.getBroadcast(
        context, 2000, Intent(context, ReceptorDeWifi::class.java),
        // Mutável: o Android põe os dados da rede no Intent.
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
    )

    private fun notificar(context: Context) {
        ServicoLembrete.criarCanais(context)
        val agora = PendingIntent.getBroadcast(
            context, 2001, Intent(context, ReceptorDeWifi::class.java).putExtra(EXTRA_AGORA, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacao = Notification.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle("Entrada esperando o Wi-Fi da empresa")
            .setContentText("O aviso aparece quando você conectar no Wi-Fi.")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Tocar agora", agora).build())
            .build()
        context.getSystemService(NotificationManager::class.java).notify(ID_NOTIFICACAO, notificacao)
    }
}

/** Um Wi-Fi conectou (ou você tocou em "Tocar agora"): se for o da empresa, a entrada aparece. */
class ReceptorDeWifi : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Preferencias(context).esperandoWifi) {
            EsperaWifi.terminar(context)
            return
        }
        if (intent.getBooleanExtra(EsperaWifi.EXTRA_AGORA, false) || EsperaWifi.naEmpresa(context)) {
            EsperaWifi.disparar(context)
        }
    }
}
