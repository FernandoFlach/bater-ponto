package br.fernando.baterponto.alarme

import android.app.AlarmManager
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
import br.fernando.baterponto.dados.JanelaEntrada
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Entrada pelo Wi-Fi da empresa:
 *  - conectou no Wi-Fi da empresa de manhã (de 3 horas antes da entrada até a saída
 *    para o almoço), a entrada toca na hora, uma vez por dia;
 *  - no horário da entrada, se ainda não tocou e você não está no Wi-Fi, espera com
 *    uma notificação discreta;
 *  - reserva: 10 minutos depois da entrada, se ainda não tocou, toca mesmo sem Wi-Fi.
 * Quem acorda o app ao conectar é o Android, por um pedido de rede com PendingIntent,
 * que funciona com o app fechado. Fica registrado enquanto a opção estiver ligada.
 */
object EsperaWifi {
    private const val ID_NOTIFICACAO = 3
    private const val CANAL = "servico"
    private const val CODIGO_RESERVA = 4
    const val EXTRA_AGORA = "agora"
    const val EXTRA_RESERVA = "reserva_entrada"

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

    /** A opção está ligada e já tem um Wi-Fi escolhido. */
    fun ativa(context: Context): Boolean {
        val prefs = Preferencias(context)
        return prefs.entradaSoNoWifi && prefs.wifiEmpresa != null
    }

    private fun tocouHoje(context: Context) = Preferencias(context).ultimaEntrada == LocalDate.now()

    /** Um Wi-Fi conectou: se for o da empresa, na janela da manhã, toca a entrada. */
    fun aoConectar(context: Context) {
        if (!ativa(context) || !naEmpresa(context)) return
        val prefs = Preferencias(context)
        val horarios = prefs.horarios()
        val pode = JanelaEntrada.podeTocar(
            agora = LocalDateTime.now(),
            entrada = horarios[0],
            limite = horarios.getOrElse(1) { horarios[0].plusHours(4) },
            dias = prefs.dias(),
            ultimaEntrada = prefs.ultimaEntrada,
        )
        if (pode) disparar(context)
    }

    /** Chegou o horário da entrada. */
    fun naHoraDaEntrada(context: Context) {
        if (tocouHoje(context)) return
        if (naEmpresa(context)) {
            disparar(context)
            return
        }
        Preferencias(context).esperandoWifi = true
        notificar(context)
        agendarReserva(context)
    }

    /** Reserva: 10 minutos depois da entrada, toca se ainda não tocou. */
    fun naHoraDaReserva(context: Context) {
        if (tocouHoje(context)) {
            encerrarEspera(context)
            return
        }
        disparar(context)
    }

    fun disparar(context: Context) {
        encerrarEspera(context)
        val prefs = Preferencias(context)
        prefs.ultimaEntrada = LocalDate.now()
        prefs.entrarNaFila(ServicoLembrete.CHAVE_PONTO)
        ServicoLembrete.iniciar(context, disparou = ServicoLembrete.CHAVE_PONTO)
    }

    /** Tira a notificação de espera e cancela a reserva. */
    fun encerrarEspera(context: Context) {
        Preferencias(context).esperandoWifi = false
        context.getSystemService(NotificationManager::class.java).cancel(ID_NOTIFICACAO)
        context.getSystemService(AlarmManager::class.java).cancel(intentDaReserva(context))
    }

    /** Pede ao Android para avisar quando um Wi-Fi conectar. Some no reinício: o boot chama de novo. */
    fun registrar(context: Context) {
        if (!ativa(context)) return
        val pedido = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        runCatching {
            context.getSystemService(ConnectivityManager::class.java).registerNetworkCallback(pedido, intentDoWifi(context))
        }
    }

    /** Opção desligada: para de ouvir o Wi-Fi e limpa a espera. */
    fun desligar(context: Context) {
        encerrarEspera(context)
        runCatching {
            context.getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(intentDoWifi(context))
        }
    }

    private fun agendarReserva(context: Context) {
        val quando = System.currentTimeMillis() + JanelaEntrada.MINUTOS_RESERVA * 60_000
        val gerente = context.getSystemService(AlarmManager::class.java)
        if (Alarmes.podeAgendarExato(context)) {
            gerente.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, intentDaReserva(context))
        } else {
            gerente.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, intentDaReserva(context))
        }
    }

    private fun intentDaReserva(context: Context) = PendingIntent.getBroadcast(
        context, CODIGO_RESERVA,
        Intent(context, ReceptorDeAlarme::class.java).putExtra(EXTRA_RESERVA, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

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
            .setContentText("Toca quando você conectar, ou em ${JanelaEntrada.MINUTOS_RESERVA} minutos.")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Tocar agora", agora).build())
            .build()
        context.getSystemService(NotificationManager::class.java).notify(ID_NOTIFICACAO, notificacao)
    }
}

/** Um Wi-Fi conectou, ou você tocou em "Tocar agora". */
class ReceptorDeWifi : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra(EsperaWifi.EXTRA_AGORA, false)) {
            EsperaWifi.disparar(context)
        } else {
            EsperaWifi.aoConectar(context)
        }
    }
}
