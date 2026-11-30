package br.fernando.baterponto.alarme

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import br.fernando.baterponto.dados.Agenda
import br.fernando.baterponto.dados.Lembrete
import br.fernando.baterponto.dados.Lembretes
import br.fernando.baterponto.dados.Preferencias
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Agenda os alarmes no AlarmManager. Cada horário do ponto tem o seu (códigos 0 a 3),
 * e cada lembrete também (código 1000 + id).
 */
object Alarmes {
    const val EXTRA_INDICE = "indice"
    const val EXTRA_LEMBRETE = "lembrete"
    private const val BASE_LEMBRETE = 1000

    fun agendarTodos(context: Context) {
        val prefs = Preferencias(context)
        prefs.horarios().indices.forEach { agendarPonto(context, it, prefs) }
        Lembretes(context).todos().forEach { agendarLembrete(context, it) }
    }

    fun agendarPonto(context: Context, indice: Int, prefs: Preferencias = Preferencias(context)) {
        val intent = Intent(context, ReceptorDeAlarme::class.java).putExtra(EXTRA_INDICE, indice)
        val pendente = PendingIntent.getBroadcast(
            context, indice, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val horario = prefs.horarios().getOrNull(indice)
        val proximo = horario?.let { Agenda.proximo(LocalDateTime.now(), it, prefs.dias()) }
        programar(context, pendente, proximo)
    }

    fun agendarLembrete(context: Context, lembrete: Lembrete) {
        val pendente = intentDoLembrete(context, lembrete.id)
        val agora = LocalDateTime.now()
        val proximo = when {
            !lembrete.ativo -> null
            lembrete.unico -> Agenda.unico(agora, lembrete.horario, lembrete.data)
            else -> Agenda.proximo(agora, lembrete.horario, lembrete.dias)
        }
        programar(context, pendente, proximo)
    }

    fun cancelarLembrete(context: Context, id: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(intentDoLembrete(context, id))
    }

    /** O próximo disparo de um lembrete, para mostrar na lista. */
    fun proximoDoLembrete(lembrete: Lembrete): LocalDateTime? {
        val agora = LocalDateTime.now()
        return when {
            !lembrete.ativo -> null
            lembrete.unico -> Agenda.unico(agora, lembrete.horario, lembrete.data)
            else -> Agenda.proximo(agora, lembrete.horario, lembrete.dias)
        }
    }

    fun podeAgendarExato(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun programar(context: Context, pendente: PendingIntent, quando: LocalDateTime?) {
        val gerente = context.getSystemService(AlarmManager::class.java)
        gerente.cancel(pendente)
        quando ?: return
        val milis = quando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (podeAgendarExato(context)) {
            gerente.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, milis, pendente)
        } else {
            // Sem a permissão de alarme exato, ainda dispara, só que com alguns minutos de folga.
            gerente.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, milis, pendente)
        }
    }

    private fun intentDoLembrete(context: Context, id: Int): PendingIntent {
        val intent = Intent(context, ReceptorDeAlarme::class.java).putExtra(EXTRA_LEMBRETE, id)
        return PendingIntent.getBroadcast(
            context, BASE_LEMBRETE + id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
