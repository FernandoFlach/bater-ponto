package br.fernando.baterponto.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.dados.Fechamento
import br.fernando.baterponto.dados.Lembrete
import br.fernando.baterponto.dados.Lembretes
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Criar ([id] 0) ou editar um lembrete. */
@Composable
fun TelaEditarLembrete(id: Int, aoVoltar: () -> Unit) {
    val context = LocalContext.current
    val repositorio = remember { Lembretes(context) }
    val original = remember(id) {
        repositorio.buscar(id) ?: Lembrete(
            id = 0,
            texto = "",
            horario = LocalTime.now().withSecond(0).withNano(0).plusHours(1).withMinute(0),
            dias = emptySet(),
            data = null,
        )
    }

    var texto by remember { mutableStateOf(original.texto) }
    var horario by remember { mutableStateOf(original.horario) }
    var dias by remember { mutableStateOf(original.dias) }
    // Lembrete de uma vez com a data já passada: volta para hoje ou amanhã, senão não dava para salvar.
    var data by remember { mutableStateOf(original.data?.takeUnless { it.isBefore(LocalDate.now()) }) }
    var vibrar by remember { mutableStateOf(original.vibrar) }
    var som by remember { mutableStateOf(original.som) }
    var acender by remember { mutableStateOf(original.acender) }
    var fechamento by remember { mutableStateOf(original.fechamento) }
    var pacote by remember { mutableStateOf(original.pacote) }
    var nomeApp by remember { mutableStateOf(original.nomeApp) }
    var link by remember { mutableStateOf(original.link.orEmpty()) }
    var escolhendoApp by remember { mutableStateOf(false) }
    var confirmandoApagar by remember { mutableStateOf(false) }

    /** Data para lembrete de uma vez: a escolhida, ou hoje/amanhã conforme o horário. */
    fun dataEfetiva(): LocalDate = data ?: run {
        val hoje = LocalDate.now()
        if (hoje.atTime(horario).isAfter(LocalDateTime.now())) hoje else hoje.plusDays(1)
    }

    fun montar(): Lembrete? {
        val erro = when {
            texto.isBlank() -> "Escreva o texto do lembrete."
            fechamento == Fechamento.APP && pacote == null -> "Escolha o app."
            fechamento == Fechamento.LINK && link.isBlank() -> "Escreva o link."
            else -> null
        }
        if (erro != null) {
            Toast.makeText(context, erro, Toast.LENGTH_SHORT).show()
            return null
        }
        return original.copy(
            texto = texto.trim(),
            horario = horario,
            dias = dias,
            data = if (dias.isEmpty()) dataEfetiva() else null,
            vibrar = vibrar,
            som = som,
            acender = acender,
            fechamento = fechamento,
            pacote = pacote,
            nomeApp = nomeApp,
            link = link.trim().ifEmpty { null },
            ativo = true,
        )
    }

    Tela(
        if (id == 0) "Novo lembrete" else "Editar lembrete",
        aoVoltar,
        rodape = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        // Salva como está (sem mexer no ativo) e dispara agora.
                        val novo = montar() ?: return@OutlinedButton
                        val salvo = repositorio.salvar(novo.copy(ativo = original.id == 0 || original.ativo))
                        Alarmes.agendarLembrete(context, salvo)
                        Preferencias(context).entrarNaFila(salvo.chave)
                        ServicoLembrete.iniciar(context, disparou = salvo.chave)
                        aoVoltar()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Testar") }
                Button(
                    onClick = {
                        val novo = montar() ?: return@Button
                        if (novo.unico && Alarmes.proximoDoLembrete(novo) == null) {
                            Toast.makeText(context, "Esse dia e horário já passaram.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        Alarmes.agendarLembrete(context, repositorio.salvar(novo))
                        aoVoltar()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("Salvar") }
            }
        },
    ) {
        OutlinedTextField(
            value = texto,
            onValueChange = { texto = it },
            label = { Text("Texto do lembrete") },
            supportingText = {
                if (fechamento == Fechamento.TEXTO) Text("É o texto que você vai digitar para fechar.")
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Secao("Quando") {
            Linha("Horário", FORMATO_HORA.format(horario)) {
                TimePickerDialog(context, { _, h, m -> horario = LocalTime.of(h, m) }, horario.hour, horario.minute, true).show()
            }
            Text("Repetir nos dias", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
            SeletorDeDias(dias) { dias = it }
            if (dias.isEmpty()) {
                val hoje = LocalDate.now()
                val escolhida = dataEfetiva()
                Linha("Uma vez só, no dia", escolhida.format(FORMATO_DATA)) {
                    DatePickerDialog(context, { _, a, m, dia ->
                        data = LocalDate.of(a, m + 1, dia)
                    }, escolhida.year, escolhida.monthValue - 1, escolhida.dayOfMonth).show()
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = escolhida == hoje,
                        onClick = { data = hoje },
                        label = { Text("Hoje") },
                    )
                    FilterChip(
                        selected = escolhida == hoje.plusDays(1),
                        onClick = { data = hoje.plusDays(1) },
                        label = { Text("Amanhã") },
                    )
                    FilterChip(
                        selected = escolhida != hoje && escolhida != hoje.plusDays(1),
                        onClick = {
                            DatePickerDialog(context, { _, a, m, dia ->
                                data = LocalDate.of(a, m + 1, dia)
                            }, escolhida.year, escolhida.monthValue - 1, escolhida.dayOfMonth).show()
                        },
                        label = { Text("Outra data") },
                    )
                }
            }
        }

        Secao("Como avisa") {
            Chave("Vibrar", null, vibrar) { vibrar = it }
            Chave("Som", "Toca o som de alarme, mesmo no silencioso.", som) { som = it }
            Chave(
                "Acender a tela na hora",
                if (acender) "Acende e mostra o amarelo até por cima do bloqueio."
                else "Aparece quando você ligar e desbloquear a tela.",
                acender,
            ) { acender = it }
        }

        Secao("Como fecha") {
            Opcao("Digitando o texto", fechamento == Fechamento.TEXTO) { fechamento = Fechamento.TEXTO }
            Opcao(
                "Abrindo um app (${ServicoLembrete.SEGUNDOS_NO_APP} s dentro dele)",
                fechamento == Fechamento.APP,
            ) { fechamento = Fechamento.APP }
            Opcao(
                "Abrindo um link (${ServicoLembrete.SEGUNDOS_NO_APP} s no navegador)",
                fechamento == Fechamento.LINK,
            ) { fechamento = Fechamento.LINK }

            when (fechamento) {
                Fechamento.APP -> {
                    Text(nomeApp ?: "Nenhum app escolhido", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                    OutlinedButton(onClick = { escolhendoApp = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Text("Escolher app")
                    }
                }
                Fechamento.LINK -> OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Link") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Fechamento.TEXTO -> Unit
            }
        }

        if (id != 0) {
            TextButton(onClick = { confirmandoApagar = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Apagar lembrete", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (escolhendoApp) {
        EscolherApp(
            titulo = "Escolha o app",
            aoEscolher = {
                pacote = it.pacote
                nomeApp = it.nome
                escolhendoApp = false
            },
            aoFechar = { escolhendoApp = false },
        )
    }

    if (confirmandoApagar) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmandoApagar = false },
            title = { Text("Apagar este lembrete?") },
            confirmButton = {
                TextButton(onClick = {
                    Alarmes.cancelarLembrete(context, id)
                    repositorio.apagar(id)
                    Preferencias(context).sairDaFila("l$id")
                    ServicoLembrete.iniciar(context)
                    confirmandoApagar = false
                    aoVoltar()
                }) { Text("Apagar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmandoApagar = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun Linha(rotulo: String, valor: String, aoTocar: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(rotulo)
        Text(valor, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Chave(rotulo: String, detalhe: String?, ligado: Boolean, aoMudar: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { aoMudar(!ligado) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(rotulo)
            if (detalhe != null) Text(detalhe, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = ligado, onCheckedChange = aoMudar)
    }
}

@Composable
private fun Opcao(rotulo: String, marcado: Boolean, aoEscolher: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = aoEscolher).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = marcado, onClick = aoEscolher)
        Text(rotulo)
    }
}
