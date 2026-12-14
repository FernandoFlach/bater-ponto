package br.fernando.baterponto.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.LifecycleResumeEffect
import br.fernando.baterponto.dados.Atualizador
import br.fernando.baterponto.dados.Texto
import br.fernando.baterponto.lembrete.Apps
import br.fernando.baterponto.ui.theme.Cores
import br.fernando.baterponto.ui.theme.Fontes
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val DIAS = listOf(
    DayOfWeek.MONDAY to "Seg", DayOfWeek.TUESDAY to "Ter", DayOfWeek.WEDNESDAY to "Qua",
    DayOfWeek.THURSDAY to "Qui", DayOfWeek.FRIDAY to "Sex", DayOfWeek.SATURDAY to "Sáb",
    DayOfWeek.SUNDAY to "Dom",
)
val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
val FORMATO_DATA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
val FORMATO_PROXIMO: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE dd/MM 'às' HH:mm", Locale("pt", "BR"))

fun nomesDosDias(dias: Set<DayOfWeek>): String =
    DIAS.filter { it.first in dias }.joinToString(" ") { it.second }

/** Número que sobe toda vez que o app volta para a frente, para reler o que mudou lá fora. */
@Composable
fun rememberVoltas(): Int {
    var voltas by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        voltas++
        onPauseOrDispose { }
    }
    return voltas
}

/** Esqueleto das telas: título, botão de voltar e conteúdo com rolagem. */
@Composable
fun Tela(
    titulo: String,
    aoVoltar: (() -> Unit)?,
    /** Barra fixa embaixo (botões de salvar), sempre visível e acima do teclado. */
    rodape: (@Composable () -> Unit)? = null,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        bottomBar = {
            if (rodape != null) {
                Surface(color = Cores.Superficie) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) { rodape() }
                }
            }
        },
    ) { espaco ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espaco)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (aoVoltar != null) TextButton(onClick = aoVoltar) { Text("‹ Voltar") }
                Text(titulo, style = MaterialTheme.typography.headlineMedium)
            }
            conteudo()
        }
    }
}

@Composable
fun Secao(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)
            conteudo()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeletorDeDias(dias: Set<DayOfWeek>, aoMudar: (Set<DayOfWeek>) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DIAS.forEach { (dia, nome) ->
            FilterChip(
                selected = dia in dias,
                onClick = { aoMudar(if (dia in dias) dias - dia else dias + dia) },
                label = { Text(nome) },
            )
        }
    }
}

@Composable
fun CartaoPermissoes(voltas: Int) {
    val context = LocalContext.current
    var pedidas by remember { mutableIntStateOf(0) }
    val pedirNotificacao = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { pedidas++ }
    val faltando = remember(voltas, pedidas) { Permissoes.todas(context).filter { !it.liberada } }
    if (faltando.isEmpty()) return

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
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
                                p.pedir?.let { pedirNotificacao.launch(it) }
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

private class AppComIcone(val app: Apps.AppInstalado, val icone: ImageBitmap?)

/** Lista de apps com ícone e busca pelo nome. */
@Composable
fun EscolherApp(titulo: String, aoEscolher: (Apps.AppInstalado) -> Unit, aoFechar: () -> Unit) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppComIcone>?>(null) }
    var busca by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val tamanho = (40 * context.resources.displayMetrics.density).toInt()
            Apps.instalados(context).map { app ->
                val icone = runCatching {
                    pm.getApplicationIcon(app.pacote).toBitmap(tamanho, tamanho).asImageBitmap()
                }.getOrNull()
                AppComIcone(app, icone)
            }
        }
    }

    Dialog(onDismissRequest = aoFechar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth().padding(16.dp).height(560.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    label = { Text("Pesquisar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                )
                val lista = apps
                if (lista == null) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val termo = Texto.normalizar(busca)
                    val filtrados = lista.filter { termo.isEmpty() || termo in Texto.normalizar(it.app.nome) }
                    LazyColumn(Modifier.weight(1f)) {
                        items(filtrados, key = { it.app.pacote }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { aoEscolher(item.app) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val icone = item.icone
                                if (icone != null) {
                                    Image(icone, contentDescription = null, modifier = Modifier.size(40.dp))
                                } else {
                                    Spacer(Modifier.size(40.dp))
                                }
                                Spacer(Modifier.width(16.dp))
                                Text(item.app.nome)
                            }
                        }
                    }
                }
                TextButton(onClick = aoFechar, modifier = Modifier.align(Alignment.End)) { Text("Cancelar") }
            }
        }
    }
}

/** Rodapé da capa: versão instalada e o botão de atualizar pelo GitHub. */
@Composable
fun RodapeAtualizar() {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val instalada = remember { Atualizador.versaoInstalada(context) }
    var status by remember { mutableStateOf("") }
    var trabalhando by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Versão ${Atualizador.nomeInstalado(context)}",
                fontFamily = Fontes.Mono,
                fontSize = 12.sp,
                color = Cores.Apagado,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                enabled = !trabalhando,
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cores.Tinta),
                onClick = {
                    if (!Atualizador.podeInstalar(context)) {
                        status = "Libere \"instalar apps desconhecidos\" para o Bater ponto e toque de novo."
                        runCatching { context.startActivity(Atualizador.telaDePermitirInstalar(context)) }
                        return@OutlinedButton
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
        if (status.isNotEmpty()) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = Cores.TintaFraca, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
