package br.fernando.baterponto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.alarme.EsperaWifi
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.Apps
import br.fernando.baterponto.lembrete.ServicoLembrete
import br.fernando.baterponto.ui.TelaCapa
import br.fernando.baterponto.ui.TelaEditarLembrete
import br.fernando.baterponto.ui.TelaLembretes
import br.fernando.baterponto.ui.TelaPonto
import br.fernando.baterponto.ui.theme.TemaBaterPonto

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Preferencias(this)
        if (prefs.pacoteDoPonto == null) {
            Apps.sugerirSolides(this)?.let {
                prefs.pacoteDoPonto = it.pacote
                prefs.nomeDoPonto = it.nome
            }
        }
        Alarmes.agendarTodos(this)
        // O pedido de aviso do Wi-Fi some se o app for forçado a parar; renova sempre que abre.
        EsperaWifi.registrar(this)
        if (prefs.fila().isNotEmpty()) ServicoLembrete.iniciar(this)
        setContent { TemaBaterPonto { Navegacao() } }
    }
}

/** "capa", "ponto", "lembretes" ou "editar:<id>" (id 0 é lembrete novo). */
@Composable
private fun Navegacao() {
    var destino by rememberSaveable { mutableStateOf("capa") }
    val voltar = {
        destino = if (destino.startsWith("editar:")) "lembretes" else "capa"
    }
    BackHandler(enabled = destino != "capa", onBack = voltar)

    when {
        destino == "ponto" -> TelaPonto(aoVoltar = voltar)
        destino == "lembretes" -> TelaLembretes(aoVoltar = voltar, aoEditar = { destino = "editar:$it" })
        destino.startsWith("editar:") ->
            TelaEditarLembrete(id = destino.removePrefix("editar:").toInt(), aoVoltar = voltar)
        else -> TelaCapa(
            aoAbrirPonto = { destino = "ponto" },
            aoAbrirLembretes = { destino = "lembretes" },
            aoEditarLembrete = { destino = "editar:$it" },
        )
    }
}
