package br.fernando.baterponto.alarme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete

/** Hora de bater o ponto: marca pendente, agenda o próximo e liga o lembrete. */
class ReceptorDeAlarme : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val indice = intent.getIntExtra(Alarmes.EXTRA_INDICE, -1)
        if (indice >= 0) Alarmes.agendar(context, indice)
        Preferencias(context).pendente = true
        ServicoLembrete.iniciar(context, disparoNovo = true)
    }
}

/**
 * Celular ligou, app foi atualizado ou a hora mudou: os alarmes somem nesses casos,
 * então agenda tudo de novo. Se tinha ponto pendente, o quadrado amarelo volta.
 */
class ReceptorDeSistema : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarmes.agendarTodos(context)
        if (Preferencias(context).pendente) ServicoLembrete.iniciar(context, disparoNovo = false)
    }
}
