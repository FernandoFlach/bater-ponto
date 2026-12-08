package br.fernando.baterponto.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.fernando.baterponto.R
import br.fernando.baterponto.alarme.Alarmes
import br.fernando.baterponto.dados.Agenda
import br.fernando.baterponto.dados.Dia
import br.fernando.baterponto.dados.EventoDoDia
import br.fernando.baterponto.dados.Lembretes
import br.fernando.baterponto.dados.Preferencias
import br.fernando.baterponto.lembrete.ServicoLembrete
import br.fernando.baterponto.ui.theme.Cores
import br.fernando.baterponto.ui.theme.Fontes
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val FORMATO_TOPO = DateTimeFormatter.ofPattern("EEE dd MMM", Locale("pt", "BR"))
private val FORMATO_DIA_SEMANA = DateTimeFormatter.ofPattern("EEEE", Locale("pt", "BR"))

@Composable
fun TelaCapa(aoAbrirPonto: () -> Unit, aoAbrirLembretes: () -> Unit, aoEditarLembrete: (Int) -> Unit) {
    val context = LocalContext.current
    val voltas = rememberVoltas()
    val prefs = remember { Preferencias(context) }

    // Relógio da tela: anda sozinho enquanto ela está aberta.
    var agora by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(voltas) {
        while (true) {
            agora = LocalDateTime.now()
            delay(30_000)
        }
    }

    val fila = remember(voltas, agora) { prefs.fila() }
    val lembretes = remember(voltas) { Lembretes(context).todos() }
    val eventos = remember(voltas, agora.toLocalDate()) {
        Dia.eventos(agora.toLocalDate(), prefs.horarios(), prefs.dias(), lembretes)
    }
    // Próximo aviso de verdade, mesmo que seja em outro dia.
    val proximo: Pair<LocalDateTime, String>? = remember(voltas, agora) {
        val doPonto = prefs.horarios().mapIndexedNotNull { i, h ->
            Agenda.proximo(agora, h, prefs.dias())?.let { it to Dia.NOMES_PONTO[i] }
        }
        val dosLembretes = lembretes.mapNotNull { l -> Alarmes.proximoDoLembrete(l)?.let { it to l.texto } }
        (doPonto + dosLembretes).minByOrNull { it.first }
    }
    // Pendente na lista: o último horário já passado de cada aviso que está na fila.
    val pendentes = remember(eventos, fila, agora) {
        fila.mapNotNull { chave ->
            eventos.filter { it.chave == chave && it.horario <= agora.toLocalTime() }.maxByOrNull { it.horario }
        }.toSet()
    }
    val proximoHoje = proximo?.first?.takeIf { it.toLocalDate() == agora.toLocalDate() }?.toLocalTime()

    Scaffold { espaco ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espaco)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Cores.SuperficieAlta),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.ic_relogio_postit), contentDescription = null, modifier = Modifier.size(32.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("Bater ponto", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    FORMATO_TOPO.format(agora).replace(".", "").uppercase(Locale("pt", "BR")),
                    fontFamily = Fontes.Mono,
                    fontSize = 12.sp,
                    color = Cores.Apagado,
                )
            }

            if (fila.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Cores.Amarelo)
                        .clickable { ServicoLembrete.iniciar(context) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (fila.size == 1) "1 aviso pendente" else "${fila.size} avisos pendentes",
                        color = Cores.AmareloTinta,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text("Resolver", color = Cores.AmareloTinta, fontFamily = Fontes.Mono, fontSize = 13.sp)
                }
            }

            CartaoPermissoes(voltas)

            RelogioDoDia(
                eventos = eventos,
                agora = agora.toLocalTime(),
                pendentes = pendentes,
                proximo = proximoHoje,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                CentroDoRelogio(agora, proximo)
            }

            // Tocar num item da lista abre onde ele se edita.
            OrdemDoDia(eventos, agora, pendentes, proximoHoje) { e ->
                val id = e.chave.removePrefix("l").toIntOrNull()
                if (e.ehPonto || id == null) aoAbrirPonto() else aoEditarLembrete(id)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = aoAbrirPonto,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Ponto", fontSize = 16.sp) }
                OutlinedButton(
                    onClick = aoAbrirLembretes,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cores.Tinta),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Lembretes", fontSize = 16.sp) }
            }

            RodapeAtualizar()
        }
    }
}

@Composable
private fun CentroDoRelogio(agora: LocalDateTime, proximo: Pair<LocalDateTime, String>?) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(170.dp),
    ) {
        if (proximo == null) {
            Text("NADA AGENDADO", fontFamily = Fontes.Mono, fontSize = 11.sp, letterSpacing = 1.5.sp, color = Cores.Apagado)
            return
        }
        val (quando, titulo) = proximo
        val outroDia = when (quando.toLocalDate()) {
            agora.toLocalDate() -> null
            agora.toLocalDate().plusDays(1) -> "AMANHÃ"
            else -> FORMATO_DIA_SEMANA.format(quando).uppercase(Locale("pt", "BR"))
        }
        Text(
            if (outroDia == null) "PRÓXIMO" else "PRÓXIMO, $outroDia",
            fontFamily = Fontes.Mono, fontSize = 11.sp, letterSpacing = 1.5.sp, color = Cores.Apagado,
        )
        Text(
            FORMATO_HORA.format(quando),
            fontSize = 44.sp, fontWeight = FontWeight.Normal, letterSpacing = (-1).sp, color = Cores.Tinta,
            maxLines = 1, softWrap = false,
        )
        Text(
            titulo,
            fontSize = 14.sp, color = Cores.TintaFraca, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Text(
            faltaPara(agora, quando),
            fontFamily = Fontes.Mono, fontSize = 12.sp, color = Cores.Amarelo,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun faltaPara(agora: LocalDateTime, quando: LocalDateTime): String {
    val minutos = Duration.between(agora, quando).toMinutes().coerceAtLeast(0) + 1
    val h = minutos / 60
    val m = minutos % 60
    return when {
        h == 0L -> "em $m min"
        m == 0L -> "em $h h"
        else -> "em $h h $m min"
    }
}

@Composable
private fun OrdemDoDia(
    eventos: List<EventoDoDia>,
    agora: LocalDateTime,
    pendentes: Set<EventoDoDia>,
    proximo: java.time.LocalTime?,
    aoTocar: (EventoDoDia) -> Unit,
) {
    Column {
        Text(
            "ORDEM DO DIA",
            fontFamily = Fontes.Mono, fontSize = 11.sp, letterSpacing = 1.5.sp, color = Cores.Apagado,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (eventos.isEmpty()) {
            Text("Nada para hoje.", color = Cores.TintaFraca, modifier = Modifier.padding(vertical = 8.dp))
        }
        eventos.forEachIndexed { i, e ->
            val hora = agora.toLocalTime()
            val pendente = e in pendentes
            val passou = e.horario <= hora && !pendente
            val destaque = pendente || e.horario == proximo
            val cor = if (e.ehPonto) Cores.Amarelo else Cores.Lembrete
            if (i > 0 && !destaque) HorizontalDivider(color = Cores.Linha)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (destaque) Cores.SuperficieAlta else Color.Transparent)
                    .clickable { aoTocar(e) }
                    .padding(horizontal = if (destaque) 12.dp else 0.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    FORMATO_HORA.format(e.horario),
                    fontFamily = Fontes.Mono, fontSize = 14.sp,
                    color = when {
                        destaque -> Cores.Amarelo
                        passou -> Cores.Apagado
                        else -> Cores.TintaFraca
                    },
                    // Sem largura fixa: com a fonte grande do sistema o horário quebrava em duas linhas.
                    maxLines = 1, softWrap = false,
                    modifier = Modifier.widthIn(min = 56.dp).padding(end = 8.dp),
                )
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .then(
                            if (passou) Modifier.border(2.dp, cor, CircleShape)
                            else Modifier.background(cor),
                        ),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    e.titulo,
                    fontSize = 15.sp,
                    fontWeight = if (destaque) FontWeight.Medium else FontWeight.Normal,
                    color = if (passou) Cores.Apagado else Cores.Tinta,
                    textDecoration = if (passou) TextDecoration.LineThrough else null,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    when {
                        pendente -> "pendente"
                        passou -> "passou"
                        e.ehPonto -> "ponto"
                        else -> "lembrete"
                    },
                    fontSize = 12.sp,
                    color = if (pendente) Cores.Amarelo else Cores.Apagado,
                )
            }
        }
    }
}
