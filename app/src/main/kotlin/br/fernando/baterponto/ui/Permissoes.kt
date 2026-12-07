package br.fernando.baterponto.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete

/** Cada permissão que o app precisa, com o jeito de conferir e a tela onde liberar. */
data class Permissao(
    val nome: String,
    val explicacao: String,
    val liberada: Boolean,
    /** Tela do sistema onde liberar; null quando é pedida pelo diálogo do sistema. */
    val tela: Intent?,
    /** Permissão pedida pelo diálogo do sistema, quando [tela] é null. */
    val pedir: String? = null,
)

object Permissoes {

    fun localizacaoLigada(context: Context): Boolean {
        val gerente = context.getSystemService(LocationManager::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            gerente.isLocationEnabled
        } else {
            gerente.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                gerente.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    fun todas(context: Context): List<Permissao> {
        val pacote = Uri.parse("package:${context.packageName}")
        val lista = mutableListOf(
            Permissao(
                "Sobrepor outros apps",
                "Para mostrar a tela amarela por cima de tudo.",
                Settings.canDrawOverlays(context),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote),
            ),
            Permissao(
                "Acesso ao uso",
                "Para saber quando você está dentro do app do aviso.",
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
                "O aviso fica preso numa notificação enquanto estiver pendente.",
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED,
                null,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            lista += Permissao(
                "Alarmes exatos",
                "Para os avisos tocarem na hora certa.",
                Alarmes.podeAgendarExato(context),
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pacote),
            )
        }
        if (Preferencias(context).entradaSoNoWifi) {
            val fina = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            lista += Permissao(
                "Localização",
                "O Android só mostra o nome do Wi-Fi para apps com localização.",
                fina,
                null,
                Manifest.permission.ACCESS_FINE_LOCATION,
            )
            if (fina) {
                lista += Permissao(
                    "Localização o tempo todo",
                    "Em Permissões, Localização, escolha \"Permitir o tempo todo\", para ver o Wi-Fi com o app fechado.",
                    context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED,
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote),
                )
            }
            lista += Permissao(
                "Localização do celular ligada",
                "Sem ela o Android esconde o nome do Wi-Fi.",
                localizacaoLigada(context),
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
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
