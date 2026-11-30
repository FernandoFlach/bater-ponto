package br.fernando.baterponto.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.lembrete.ServicoLembrete

/** Cada permissão que o app precisa, com o jeito de conferir e a tela onde liberar. */
data class Permissao(
    val nome: String,
    val explicacao: String,
    val liberada: Boolean,
    /** null quando é pedida pelo diálogo do sistema (notificações). */
    val tela: Intent?,
)

object Permissoes {

    fun todas(context: Context): List<Permissao> {
        val pacote = Uri.parse("package:${context.packageName}")
        val lista = mutableListOf(
            Permissao(
                "Sobrepor outros apps",
                "Para mostrar o quadrado amarelo por cima de tudo.",
                Settings.canDrawOverlays(context),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote),
            ),
            Permissao(
                "Acesso ao uso",
                "Para saber quando você está dentro do app de ponto.",
                ServicoLembrete.temAcessoAoUso(context),
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
            ),
            Permissao(
                "Ignorar otimização de bateria",
                "Para o Android não atrasar nem matar o lembrete.",
                context.getSystemService(PowerManager::class.java)
                    .isIgnoringBatteryOptimizations(context.packageName),
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pacote),
            ),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            lista += Permissao(
                "Notificações",
                "O lembrete fica preso numa notificação enquanto o ponto está pendente.",
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED,
                null,
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            lista += Permissao(
                "Alarmes exatos",
                "Para o lembrete tocar na hora certa.",
                Alarmes.podeAgendarExato(context),
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pacote),
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            lista += Permissao(
                "Tela cheia",
                "Para acender a tela e mostrar o amarelo com o celular bloqueado.",
                context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent(),
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pacote),
            )
        }
        return lista
    }
}
