package br.fernando.baterponto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.dados.Fechamento
import br.fernando.baterponto.dados.Lembrete
import br.fernando.baterponto.dados.Lembretes

@Composable
fun TelaLembretes(aoVoltar: () -> Unit, aoEditar: (Int) -> Unit) {
    val context = LocalContext.current
    val repositorio = remember { Lembretes(context) }
    val voltas = rememberVoltas()
    var lista by remember(voltas) { mutableStateOf(repositorio.todos()) }

    Tela("Lembretes", aoVoltar) {
        Button(onClick = { aoEditar(0) }, modifier = Modifier.fillMaxWidth()) { Text("Novo lembrete") }
        if (lista.isEmpty()) {
            Text("Nenhum lembrete ainda.", style = MaterialTheme.typography.bodyLarge)
        }
        lista.sortedBy { it.horario }.forEach { lembrete ->
            Card(onClick = { aoEditar(lembrete.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            lembrete.texto,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(resumo(lembrete), style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = lembrete.ativo,
                        onCheckedChange = { ligado ->
                            val salvo = repositorio.salvar(lembrete.copy(ativo = ligado))
                            Alarmes.agendarLembrete(context, salvo)
                            lista = repositorio.todos()
                        },
                    )
                }
            }
        }
    }
}

private fun resumo(l: Lembrete): String {
    val quando = if (l.unico) {
        "${l.data?.format(FORMATO_DATA) ?: "sem data"}, ${FORMATO_HORA.format(l.horario)}, uma vez"
    } else {
        "${FORMATO_HORA.format(l.horario)}, ${nomesDosDias(l.dias)}"
    }
    val fecha = when (l.fechamento) {
        Fechamento.TEXTO -> "fecha digitando"
        Fechamento.APP -> "abre ${l.nomeApp ?: "app"}"
        Fechamento.LINK -> "abre link"
    }
    return "$quando. $fecha"
}
