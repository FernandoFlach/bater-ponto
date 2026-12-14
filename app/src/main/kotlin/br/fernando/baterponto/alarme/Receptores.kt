package br.fernando.baterponto.alarme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.fernando.baterponto.dados.Lembretes
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete

/** Hora de um aviso: põe na fila, agenda o próximo e liga o serviço. */
class ReceptorDeAlarme : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Preferencias(context)
        val indice = intent.getIntExtra(Alarmes.EXTRA_INDICE, -1)
        val idLembrete = intent.getIntExtra(Alarmes.EXTRA_LEMBRETE, -1)
        if (intent.getBooleanExtra(EsperaWifi.EXTRA_RESERVA, false)) {
            EsperaWifi.naHoraDaReserva(context)
            return
        }
        val chave = when {
            indice >= 0 -> {
                Alarmes.agendarPonto(context, indice)
                if (indice == 0 && EsperaWifi.ativa(context)) {
                    // Entrada pelo Wi-Fi: toca se já está nele, senão espera (com reserva).
                    EsperaWifi.naHoraDaEntrada(context)
                    return
                }
                // Chegou o próximo horário e a entrada ainda esperava: deixa de esperar.
                if (prefs.esperandoWifi) EsperaWifi.encerrarEspera(context)
                ServicoLembrete.CHAVE_PONTO
            }
            idLembrete > 0 -> {
                val lembretes = Lembretes(context)
                val lembrete = lembretes.buscar(idLembrete) ?: return
                if (lembrete.unico) {
                    // Já disparou: fica desligado até ser resolvido, aí some da lista.
                    lembretes.salvar(lembrete.copy(ativo = false))
                } else {
                    Alarmes.agendarLembrete(context, lembrete)
                }
                lembrete.chave
            }
            else -> return
        }
        prefs.entrarNaFila(chave)
        ServicoLembrete.iniciar(context, disparou = chave)
    }
}

/**
 * Celular ligou, app foi atualizado ou a hora mudou: os alarmes somem nesses casos,
 * então agenda tudo de novo. Se tinha aviso pendente, o amarelo volta.
 */
class ReceptorDeSistema : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarmes.agendarTodos(context)
        EsperaWifi.registrar(context)
        if (Preferencias(context).fila().isNotEmpty()) ServicoLembrete.iniciar(context)
    }
}
