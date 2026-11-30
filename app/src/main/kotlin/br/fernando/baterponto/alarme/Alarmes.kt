package br.fernando.baterponto.alarme

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import br.fernando.baterponto.dados.Agenda
import br.fernando.baterponto.dados.Preferencias
import java.time.LocalDateTime
import java.time.ZoneId

/** Agenda os 4 horários no AlarmManager. Cada horário tem o seu alarme, pelo índice. */
object Alarmes {
    const val EXTRA_INDICE = "indice"

    fun agendarTodos(context: Context) {
        val prefs = Preferencias(context)
        prefs.horarios().indices.forEach { agendar(context, it, prefs) }
    }

    fun agendar(context: Context, indice: Int, prefs: Preferencias = Preferencias(context)) {
        val gerente = context.getSystemService(AlarmManager::class.java)
        val pendente = intentDoAlarme(context, indice)
        gerente.cancel(pendente)

        val horario = prefs.horarios().getOrNull(indice) ?: return
        val proximo = Agenda.proximo(LocalDateTime.now(), horario, prefs.dias()) ?: return
        val quando = proximo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        if (podeAgendarExato(context)) {
            gerente.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pendente)
        } else {
            // Sem a permissão de alarme exato, ainda dispara, só que com alguns minutos de folga.
            gerente.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pendente)
        }
    }

    fun podeAgendarExato(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun intentDoAlarme(context: Context, indice: Int): PendingIntent {
        val intent = Intent(context, ReceptorDeAlarme::class.java).putExtra(EXTRA_INDICE, indice)
        return PendingIntent.getBroadcast(
            context, indice, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
