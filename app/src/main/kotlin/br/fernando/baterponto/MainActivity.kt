package br.fernando.baterponto

import android.Manifest
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.dados.Agenda
import br.fernando.baterponto.dados.Atualizador
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.AppDoPonto
import br.fernando.baterponto.lembrete.ServicoLembrete
import br.fernando.baterponto.ui.Permissoes
import br.fernando.baterponto.ui.theme.TemaBaterPonto
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = Preferencias(this)
        if (prefs.pacoteDoPonto == null) {
            AppDoPonto.sugerirSolides(this)?.let {
                prefs.pacoteDoPonto = it.pacote
                prefs.nomeDoPonto = it.nome
            }
        }
        Alarmes.agendarTodos(this)
        if (prefs.pendente) ServicoLembrete.iniciar(this, disparoNovo = false)
        setContent { TemaBaterPonto { TelaInicial() } }
    }
}

private val NOMES_HORARIOS = listOf("Entrada", "Saída para o almoço", "Volta do almoço", "Saída")
private val DIAS = listOf(
    DayOfWeek.MONDAY to "Seg", DayOfWeek.TUESDAY to "Ter", DayOfWeek.WEDNESDAY to "Qua",
    DayOfWeek.THURSDAY to "Qui", DayOfWeek.FRIDAY to "Sex", DayOfWeek.SATURDAY to "Sáb",
    DayOfWeek.SUNDAY to "Dom",
)
private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm")
private val FORMATO_PROXIMO = DateTimeFormatter.ofPattern("EEE dd/MM 'às' HH:mm", Locale("pt", "BR"))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaInicial() {
    val context = LocalContext.current
    val prefs = remember { Preferencias(context) }
    // Muda a cada volta para o app, para reler permissões e estado.
    var versao by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        versao++
        onPauseOrDispose { }
    }
    val pedirNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { versao++ }

    var horarios by remember { mutableStateOf(prefs.horarios()) }
    var dias by remember { mutableStateOf(prefs.dias()) }
    var escolhendoApp by remember { mutableStateOf(false) }

    fun salvouAlgo() {
        Alarmes.agendarTodos(context)
        versao++
    }

    val permissoes = remember(versao) { Permissoes.todas(context) }
    val faltando = permissoes.filter { !it.liberada }
    val pendente = remember(versao) { prefs.pendente }
    val nomeApp = remember(versao) { prefs.nomeDoPonto }
    val proximo = remember(versao, horarios, dias) {
        horarios.mapNotNull { Agenda.proximo(LocalDateTime.now(), it, dias) }.minOrNull()
    }

    Scaffold { espaco ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espaco)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Bater ponto", style = MaterialTheme.typography.headlineMedium)
            Text(
                when {
                    pendente -> "Ponto pendente agora."
                    proximo != null -> "Próximo lembrete: ${FORMATO_PROXIMO.format(proximo)}"
                    else -> "Nenhum dia marcado, nenhum lembrete agendado."
                },
                style = MaterialTheme.typography.bodyLarge,
            )

            if (faltando.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Faltam permissões", style = MaterialTheme.typography.titleMedium)
                        faltando.forEach { p ->
                            Column {
                                Text(p.nome, fontWeight = FontWeight.SemiBold)
                                Text(p.explicacao, style = MaterialTheme.typography.bodyMedium)
                                Button(
                                    onClick = {
                                        val tela = p.tela
                                        if (tela == null) {
                                            pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            runCatching { context.startActivity(tela) }
                                        }
                                    },
                                    modifier = Modifier.padding(top = 4.dp),
                                ) { Text("Liberar") }
                            }
                        }
                    }
                }
            }

            Secao("Horários") {
                horarios.forEachIndexed { i, horario ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                TimePickerDialog(context, { _, h, m ->
                                    prefs.salvarHorario(i, LocalTime.of(h, m))
                                    horarios = prefs.horarios()
                                    salvouAlgo()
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DIAS.forEach { (dia, nome) ->
                        FilterChip(
                            selected = dia in dias,
                            onClick = {
                                dias = if (dia in dias) dias - dia else dias + dia
                                prefs.salvarDias(dias)
                                salvouAlgo()
                            },
                            label = { Text(nome) },
                        )
                    }
                }
            }

            Secao("App de ponto") {
                Text(
                    nomeApp ?: "Nenhum escolhido",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "O amarelo só some depois de ${ServicoLembrete.SEGUNDOS_NO_PONTO} segundos dentro dele.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { escolhendoApp = true },
                    modifier = Modifier.padding(top = 8.dp),
                ) { Text("Escolher app") }
            }

            SecaoAtualizar()

            OutlinedButton(
                onClick = {
                    prefs.pendente = true
                    ServicoLembrete.iniciar(context, disparoNovo = true)
                    versao++
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Testar lembrete agora") }
        }
    }

    if (escolhendoApp) {
        val apps = remember { AppDoPonto.instalados(context) }
        AlertDialog(
            onDismissRequest = { escolhendoApp = false },
            title = { Text("Escolha o app de ponto") },
            text = {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(apps, key = { it.pacote }) { app ->
                        Text(
                            app.nome,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    prefs.pacoteDoPonto = app.pacote
                                    prefs.nomeDoPonto = app.nome
                                    escolhendoApp = false
                                    versao++
                                }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { escolhendoApp = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun SecaoAtualizar() {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val instalada = remember { Atualizador.versaoInstalada(context) }
    var status by remember { mutableStateOf("") }
    var trabalhando by remember { mutableStateOf(false) }

    Secao("Versão ${Atualizador.nomeInstalado(context)}") {
        if (status.isNotEmpty()) {
            Text(status, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
        Button(
            enabled = !trabalhando,
            modifier = Modifier.padding(top = 8.dp),
            onClick = {
                if (!Atualizador.podeInstalar(context)) {
                    status = "Libere \"instalar apps desconhecidos\" para o Bater ponto e toque de novo."
                    runCatching { context.startActivity(Atualizador.telaDePermitirInstalar(context)) }
                    return@Button
                }
                trabalhando = true
                status = "Procurando versão nova..."
                escopo.launch {
                    try {
                        val ultima = withContext(Dispatchers.IO) { Atualizador.ultimaVersao() }
                        if (ultima.codigo <= instalada) {
                            status = "Você já está na última versão."
                        } else {
                            status = "Baixando a versão ${ultima.nome}..."
                            val arquivo = withContext(Dispatchers.IO) { Atualizador.baixar(context, ultima) }
                            status = "Versão ${ultima.nome} baixada. Confirme a instalação."
                            Atualizador.instalar(context, arquivo)
                        }
                    } catch (e: Exception) {
                        status = "Não deu para atualizar: ${e.message ?: "erro de conexão"}"
                    } finally {
                        trabalhando = false
                    }
                }
            },
        ) { Text("Atualizar") }
    }
}

@Composable
private fun Secao(titulo: String, conteudo: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            conteudo()
        }
    }
}
