package br.fernando.baterponto.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val DIAS = listOf(
    DayOfWeek.MONDAY to "Seg", DayOfWeek.TUESDAY to "Ter", DayOfWeek.WEDNESDAY to "Qua",
    DayOfWeek.THURSDAY to "Qui", DayOfWeek.FRIDAY to "Sex", DayOfWeek.SATURDAY to "Sáb",
    DayOfWeek.SUNDAY to "Dom",
)
private val HORA = DateTimeFormatter.ofPattern("HH:mm")
private val DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val PROXIMO = DateTimeFormatter.ofPattern("EEE dd/MM 'às' HH:mm", Locale("pt", "BR"))

/** A janela do programa: lista de lembretes do PC, edição e ajustes. */
@Composable
fun TelaPrincipal(dados: Dados) {
    // null: lista; 0: novo; outro: editando esse id.
    var editando by remember { mutableStateOf<Int?>(null) }
    val atual = editando
    if (atual != null) {
        Editor(dados, atual, aoVoltar = { editando = null })
    } else {
        Lista(dados, aoEditar = { editando = it })
    }
}

@Composable
private fun Lista(dados: Dados, aoEditar: (Int) -> Unit) {
    var conectada by remember { mutableStateOf(Extensao.conectada) }
    LaunchedEffect(Unit) {
        while (true) {
            conectada = Extensao.conectada
            delay(3000)
        }
    }
    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Bater ponto no PC", style = MaterialTheme.typography.headlineMedium)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.size(10.dp).clip(CircleShape)
                            .background(if (conectada) Cores.Amarelo else Cores.Erro),
                    )
                    Text(
                        if (conectada) "  Extensão do Chrome conectada" else "  Extensão do Chrome não encontrada",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (!conectada) {
                    Text(
                        "Sem ela, lembrete com site fecha digitando o texto. Para instalar: no Chrome, abra " +
                            "chrome://extensions, ligue o Modo do desenvolvedor, clique em \"Carregar sem compactação\" " +
                            "e escolha a pasta extensao-chrome que veio junto com o programa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Cores.TintaFraca,
                    )
                }
            }
        }

        Button(
            onClick = { aoEditar(0) },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Novo lembrete", fontSize = 16.sp) }

        if (dados.lembretes.isEmpty()) {
            Text("Nenhum lembrete ainda.", color = Cores.TintaFraca)
        }
        dados.lembretes.sortedBy { it.horario }.forEach { l ->
            Card(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { aoEditar(l.id) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(l.texto, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(resumo(l), style = MaterialTheme.typography.bodySmall, color = Cores.TintaFraca)
                    }
                    Switch(
                        checked = l.ativo,
                        onCheckedChange = { ligado ->
                            // Religar um de uma vez já vencido: passa para hoje ou amanhã.
                            val data = if (ligado && l.unico) dataValida(l.data, l.horario) else l.data
                            dados.salvarLembrete(l.copy(ativo = ligado, data = data))
                        },
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().clickable { mudarInicio(dados, !dados.iniciarComWindows) }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Abrir junto com o Windows")
                Text(
                    "Fecha a janela e ele continua perto do relógio do Windows.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Cores.TintaFraca,
                )
            }
            Switch(checked = dados.iniciarComWindows, onCheckedChange = { mudarInicio(dados, it) })
        }

        Text("Versão $VERSAO", fontFamily = Fontes.Mono, fontSize = 12.sp, color = Cores.Apagado)
    }
}

private fun mudarInicio(dados: Dados, ligado: Boolean) {
    dados.mudarIniciarComWindows(ligado)
    IniciarComWindows.aplicar(ligado)
}

private fun resumo(l: LembretePc): String {
    val quando = if (l.unico) {
        "${l.data?.format(DATA) ?: "sem data"}, ${HORA.format(l.horario)}, uma vez"
    } else {
        "${HORA.format(l.horario)}, ${DIAS.filter { it.first in l.dias }.joinToString(" ") { it.second }}"
    }
    val proximo = l.proximo(LocalDateTime.now())?.let { ". Próximo: ${PROXIMO.format(it)}" } ?: ""
    val fecha = if (l.link != null) ". Fecha no site" else ". Fecha digitando"
    return quando + fecha + proximo
}

/** Data para lembrete de uma vez: a escolhida se ainda vale, senão hoje ou amanhã. */
private fun dataValida(data: LocalDate?, horario: LocalTime): LocalDate {
    val agora = LocalDateTime.now()
    if (data != null && data.atTime(horario).isAfter(agora)) return data
    val hoje = LocalDate.now()
    return if (hoje.atTime(horario).isAfter(agora)) hoje else hoje.plusDays(1)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Editor(dados: Dados, id: Int, aoVoltar: () -> Unit) {
    val original = remember(id) { dados.lembretes.firstOrNull { it.id == id } }
    var texto by remember { mutableStateOf(original?.texto.orEmpty()) }
    var hora by remember { mutableStateOf(original?.horario?.format(HORA) ?: LocalTime.now().plusHours(1).withMinute(0).format(HORA)) }
    var dias by remember { mutableStateOf(original?.dias ?: emptySet()) }
    var dataTexto by remember {
        mutableStateOf(original?.data?.takeUnless { it.isBefore(LocalDate.now()) }?.format(DATA) ?: "")
    }
    var link by remember { mutableStateOf(original?.link.orEmpty()) }
    var erro by remember { mutableStateOf<String?>(null) }

    val horario = runCatching { LocalTime.parse(hora.trim(), DateTimeFormatter.ofPattern("H:mm")) }.getOrNull()
    val dataDigitada = runCatching { LocalDate.parse(dataTexto.trim(), DATA) }.getOrNull()
    val dataFinal = dataDigitada ?: horario?.let { dataValida(null, it) }

    fun montar(): LembretePc? {
        erro = when {
            texto.isBlank() -> "Escreva o texto do lembrete."
            horario == null -> "Horário no formato 08:30."
            dias.isEmpty() && dataTexto.isNotBlank() && dataDigitada == null -> "Data no formato 25/12/2026."
            else -> null
        }
        if (erro != null || horario == null) return null
        return LembretePc(
            id = original?.id ?: 0,
            texto = texto.trim(),
            horario = horario,
            dias = dias,
            data = if (dias.isEmpty()) dataFinal else null,
            link = link.trim().ifEmpty { null },
            ativo = true,
        )
    }

    Column(Modifier.fillMaxSize().background(Cores.Fundo)) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = aoVoltar) { Text("‹ Voltar") }
            Text(if (original == null) "Novo lembrete" else "Editar lembrete", style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(
            value = texto, onValueChange = { texto = it },
            label = { Text("Texto do lembrete") },
            supportingText = { if (link.isBlank()) Text("É o texto que você vai digitar para fechar.") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = hora, onValueChange = { hora = it },
            label = { Text("Horário (08:30)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Repetir nos dias", style = MaterialTheme.typography.bodyMedium, color = Cores.TintaFraca)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DIAS.forEach { (dia, nome) ->
                FilterChip(
                    selected = dia in dias,
                    onClick = { dias = if (dia in dias) dias - dia else dias + dia },
                    label = { Text(nome) },
                )
            }
        }
        if (dias.isEmpty()) {
            val hoje = LocalDate.now()
            Text(
                "Uma vez só, no dia ${dataFinal?.format(DATA) ?: ""}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = dataFinal == hoje, onClick = { dataTexto = hoje.format(DATA) }, label = { Text("Hoje") })
                FilterChip(
                    selected = dataFinal == hoje.plusDays(1),
                    onClick = { dataTexto = hoje.plusDays(1).format(DATA) },
                    label = { Text("Amanhã") },
                )
                OutlinedTextField(
                    value = dataTexto, onValueChange = { dataTexto = it },
                    label = { Text("Outra data (25/12/2026)") }, singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        OutlinedTextField(
            value = link, onValueChange = { link = it },
            label = { Text("Site (opcional)") }, singleLine = true,
            supportingText = {
                Text(
                    if (link.isBlank()) "Sem site, fecha digitando o texto."
                    else "Com site, fecha depois de $SEGUNDOS_NO_SITE segundos nele. Vale qualquer página que comece por esse endereço.",
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (original != null) {
            TextButton(
                onClick = {
                    dados.apagar(original.id)
                    aoVoltar()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Apagar lembrete", color = Cores.Erro) }
        }
    }

    // Barra fixa embaixo: salvar sem precisar rolar.
    Column(
        Modifier.fillMaxWidth().background(Cores.Superficie).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        erro?.let { Text(it, color = Cores.Erro) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    val novo = montar() ?: return@OutlinedButton
                    val salvo = dados.salvarLembrete(novo)
                    dados.entrarNaFila(salvo.id)
                    aoVoltar()
                },
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cores.Tinta),
                modifier = Modifier.weight(1f),
            ) { Text("Testar") }
            Button(
                onClick = {
                    val novo = montar() ?: return@Button
                    if (novo.unico && novo.proximo(LocalDateTime.now()) == null) {
                        erro = "Esse dia e horário já passaram."
                        return@Button
                    }
                    dados.salvarLembrete(novo)
                    aoVoltar()
                },
                shape = CircleShape,
                modifier = Modifier.weight(1f),
            ) { Text("Salvar") }
        }
    }
    }
}
