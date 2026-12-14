package br.fernando.baterponto.ui

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.alarme.EsperaWifi
import br.fernando.baterponto.dados.Agenda
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete
import java.time.LocalDateTime
import java.time.LocalTime

private val NOMES_HORARIOS = listOf("Entrada", "Saída para o almoço", "Volta do almoço", "Saída")

@Composable
fun TelaPonto(aoVoltar: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Preferencias(context) }
    val voltas = rememberVoltas()

    var horarios by remember { mutableStateOf(prefs.horarios()) }
    var dias by remember { mutableStateOf(prefs.dias()) }
    var nomeApp by remember { mutableStateOf(prefs.nomeDoPonto) }
    var escolhendoApp by remember { mutableStateOf(false) }
    var soNoWifi by remember { mutableStateOf(prefs.entradaSoNoWifi) }
    var wifiEmpresa by remember { mutableStateOf(prefs.wifiEmpresa) }
    val esperando = remember(voltas) { prefs.esperandoWifi }
    fun mudarSoNoWifi(ligado: Boolean) {
        soNoWifi = ligado
        prefs.entradaSoNoWifi = ligado
        if (ligado) {
            EsperaWifi.registrar(context)
        } else {
            // Desligou com a entrada esperando: avisa agora, para não perder o ponto.
            if (prefs.esperandoWifi) EsperaWifi.disparar(context)
            EsperaWifi.desligar(context)
        }
    }

    val pendente = remember(voltas) { ServicoLembrete.CHAVE_PONTO in prefs.fila() }
    val proximo = remember(horarios, dias, voltas) {
        horarios.mapNotNull { Agenda.proximo(LocalDateTime.now(), it, dias) }.minOrNull()
    }

    Tela("Ponto", aoVoltar) {
        Text(
            when {
                pendente -> "Ponto pendente agora."
                esperando -> "Entrada esperando o Wi-Fi da empresa."
                proximo != null -> "Próximo lembrete: ${FORMATO_PROXIMO.format(proximo)}"
                else -> "Nenhum dia marcado, nenhum lembrete agendado."
            },
            style = MaterialTheme.typography.bodyLarge,
        )

        CartaoPermissoes(voltas + (if (soNoWifi) 1000 else 0))

        Secao("Horários") {
            horarios.forEachIndexed { i, horario ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            TimePickerDialog(context, { _, h, m ->
                                prefs.salvarHorario(i, LocalTime.of(h, m))
                                horarios = prefs.horarios()
                                Alarmes.agendarTodos(context)
                            }, horario.hour, horario.minute, true).show()
                        }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(NOMES_HORARIOS[i])
                    Text(FORMATO_HORA.format(horario), style = MaterialTheme.typography.titleLarge)
                }
                if (i < horarios.lastIndex) HorizontalDivider()
            }
        }

        Secao("Dias da semana") {
            SeletorDeDias(dias) {
                dias = it
                prefs.salvarDias(it)
                Alarmes.agendarTodos(context)
            }
        }

        Secao("App de ponto") {
            Text(nomeApp ?: "Nenhum escolhido", style = MaterialTheme.typography.titleMedium)
            Text(
                "O amarelo só some depois de ${ServicoLembrete.SEGUNDOS_NO_APP} segundos dentro dele.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = { escolhendoApp = true }, modifier = Modifier.padding(top = 8.dp)) {
                Text("Escolher app")
            }
        }

        Secao("Entrada só no Wi-Fi da empresa") {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { mudarSoNoWifi(!soNoWifi) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Tocar a entrada quando eu conectar no Wi-Fi da empresa.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = soNoWifi, onCheckedChange = { mudarSoNoWifi(it) })
            }
            if (soNoWifi) {
                Text(
                    wifiEmpresa?.let { "Wi-Fi da empresa: $it" } ?: "Nenhum Wi-Fi escolhido ainda.",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    "Conectou nele de manhã, a entrada toca na hora, uma vez por dia. Se até 10 minutos depois da entrada você não conectar, toca mesmo assim.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(
                    onClick = {
                        val atual = EsperaWifi.wifiAtual(context)
                        if (atual == null) {
                            Toast.makeText(
                                context,
                                "Não consegui ler o Wi-Fi. Conecte no da empresa e libere a localização.",
                                Toast.LENGTH_LONG,
                            ).show()
                        } else {
                            prefs.wifiEmpresa = atual
                            wifiEmpresa = atual
                            EsperaWifi.registrar(context)
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp),
                ) { Text("Usar o Wi-Fi conectado agora") }
            }
        }

        OutlinedButton(
            onClick = {
                prefs.entrarNaFila(ServicoLembrete.CHAVE_PONTO)
                ServicoLembrete.iniciar(context, disparou = ServicoLembrete.CHAVE_PONTO)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Testar ponto agora") }
    }

    if (escolhendoApp) {
        EscolherApp(
            titulo = "Escolha o app de ponto",
            aoEscolher = {
                prefs.pacoteDoPonto = it.pacote
                prefs.nomeDoPonto = it.nome
                nomeApp = it.nome
                escolhendoApp = false
            },
            aoFechar = { escolhendoApp = false },
        )
    }
}
