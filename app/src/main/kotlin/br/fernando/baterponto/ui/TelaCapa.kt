package br.fernando.baterponto.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.dados.Agenda
import br.fernando.baterponto.dados.Lembretes
import br.fernando.baterponto.dados.Preferencias
import java.time.LocalDateTime

@Composable
fun TelaCapa(aoAbrirPonto: () -> Unit, aoAbrirLembretes: () -> Unit) {
    val context = LocalContext.current
    val voltas = rememberVoltas()
    val prefs = remember { Preferencias(context) }
    val pendentes = remember(voltas) { prefs.fila().size }
    val proximoPonto = remember(voltas) {
        prefs.horarios().mapNotNull { Agenda.proximo(LocalDateTime.now(), it, prefs.dias()) }.minOrNull()
    }
    val lembretes = remember(voltas) { Lembretes(context).todos() }
    val proximoLembrete = remember(voltas) { lembretes.mapNotNull { Alarmes.proximoDoLembrete(it) }.minOrNull() }

    Tela("Bater ponto", aoVoltar = null) {
        if (pendentes > 0) {
            Text(
                if (pendentes == 1) "1 aviso pendente agora." else "$pendentes avisos pendentes agora.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        CartaoPermissoes(voltas)

        CartaoGrande(
            titulo = "Ponto",
            detalhe = proximoPonto?.let { "Próximo: ${FORMATO_PROXIMO.format(it)}" } ?: "Nenhum horário agendado.",
            aoTocar = aoAbrirPonto,
        )
        CartaoGrande(
            titulo = "Lembretes",
            detalhe = when {
                lembretes.isEmpty() -> "Nenhum lembrete criado."
                proximoLembrete != null -> "Próximo: ${FORMATO_PROXIMO.format(proximoLembrete)}"
                else -> "Nenhum lembrete ativo."
            },
            aoTocar = aoAbrirLembretes,
        )

        SecaoAtualizar()
    }
}

@Composable
private fun CartaoGrande(titulo: String, detalhe: String, aoTocar: () -> Unit) {
    Card(
        onClick = aoTocar,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(titulo, style = MaterialTheme.typography.headlineSmall)
            Text(detalhe, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
