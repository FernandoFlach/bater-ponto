package br.fernando.baterponto.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.fernando.baterponto.dados.EventoDoDia
import br.fernando.baterponto.ui.theme.Cores
import br.fernando.baterponto.ui.theme.Fontes
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin

/** Ângulo no desenho (graus, horário a partir das 3 horas) com o meio-dia no alto. */
private fun angulo(t: LocalTime): Float = (t.toSecondOfDay() / 3600f - 12f) * 15f - 90f

/**
 * Relógio de 24 horas: meio-dia no alto, então o dia fica na metade de cima.
 * Arco cinza = expediente; trecho amarelo = o que já passou dele; bolinhas =
 * avisos do dia (amarelo ponto, verde-água lembrete); ponteiro = agora.
 */
@Composable
fun RelogioDoDia(
    eventos: List<EventoDoDia>,
    agora: LocalTime,
    pendentes: Set<EventoDoDia>,
    proximo: LocalTime?,
    modifier: Modifier = Modifier,
    centro: @Composable BoxScope.() -> Unit,
) {
    val medidor = rememberTextMeasurer()
    val estiloRotulo = TextStyle(fontFamily = Fontes.Mono, fontSize = 11.sp, color = Cores.Apagado)
    val pontos = eventos.filter { it.ehPonto }
    val inicio = pontos.minOfOrNull { it.horario }
    val fim = pontos.maxOfOrNull { it.horario }

    // O relógio tem tamanho fixo em dp; o texto dentro dele não pode crescer com a
    // fonte grande do sistema, senão invade o anel.
    val densidade = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(densidade.density, fontScale = 1f)) {
    Box(modifier.size(320.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(320.dp)) {
            val c = center
            val raio = size.minDimension / 2f * 0.80f
            val anel = 9.dp.toPx()

            fun ponto(t: LocalTime, r: Float): Offset {
                val a = Math.toRadians(angulo(t).toDouble())
                return Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
            }

            fun arco(de: LocalTime, ate: LocalTime, cor: Color) {
                val varredura = (ate.toSecondOfDay() - de.toSecondOfDay()) / 3600f * 15f
                if (varredura <= 0f) return
                drawArc(
                    color = cor,
                    startAngle = angulo(de),
                    sweepAngle = varredura,
                    useCenter = false,
                    topLeft = Offset(c.x - raio, c.y - raio),
                    size = Size(raio * 2, raio * 2),
                    style = Stroke(width = anel, cap = StrokeCap.Round),
                )
            }

            drawCircle(Color(0xFF11151B), radius = raio + 18.dp.toPx(), center = c)
            drawCircle(Cores.Linha, radius = raio, center = c, style = Stroke(anel))

            if (inicio != null && fim != null) {
                arco(inicio, fim, Cores.LinhaForte)
                if (agora > inicio) arco(inicio, minOf(agora, fim), Cores.Amarelo.copy(alpha = 0.85f))
            }

            // Marcas das horas, mais longas nas de 6 em 6.
            for (h in 0 until 24) {
                val t = LocalTime.of(h, 0)
                val longa = h % 6 == 0
                drawLine(
                    Cores.LinhaForte,
                    ponto(t, raio - 16.dp.toPx()),
                    ponto(t, raio - (if (longa) 26 else 21).dp.toPx()),
                    strokeWidth = if (longa) 2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            rotulo(medidor, "12", ponto(LocalTime.NOON, raio + 30.dp.toPx()), estiloRotulo)
            rotulo(medidor, "18", ponto(LocalTime.of(18, 0), raio + 30.dp.toPx()), estiloRotulo)
            rotulo(medidor, "00", ponto(LocalTime.MIDNIGHT, raio + 30.dp.toPx()), estiloRotulo)
            rotulo(medidor, "06", ponto(LocalTime.of(6, 0), raio + 30.dp.toPx()), estiloRotulo)

            eventos.forEach { e ->
                val cor = if (e.ehPonto) Cores.Amarelo else Cores.Lembrete
                val p = ponto(e.horario, raio)
                val pendente = e in pendentes
                when {
                    pendente || e.horario == proximo -> {
                        drawCircle(cor.copy(alpha = 0.22f), radius = 13.dp.toPx(), center = p)
                        drawCircle(cor, radius = 7.5.dp.toPx(), center = p)
                    }
                    e.horario < agora -> {
                        drawCircle(Cores.Fundo, radius = 7.dp.toPx(), center = p)
                        drawCircle(cor, radius = 6.dp.toPx(), center = p, style = Stroke(2.2.dp.toPx()))
                    }
                    else -> drawCircle(cor, radius = 6.5.dp.toPx(), center = p)
                }
            }

            // Ponteiro curto, só na borda, para não cruzar o texto do centro.
            drawLine(
                Cores.Tinta,
                ponto(agora, raio - 30.dp.toPx()),
                ponto(agora, raio),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(Cores.Tinta, radius = 4.dp.toPx(), center = ponto(agora, raio))
        }
        centro()
    }
    }
}

private fun DrawScope.rotulo(
    medidor: androidx.compose.ui.text.TextMeasurer,
    texto: String,
    meio: Offset,
    estilo: TextStyle,
) {
    val medida = medidor.measure(texto, estilo)
    drawText(
        medida,
        topLeft = Offset(meio.x - medida.size.width / 2f, meio.y - medida.size.height / 2f),
    )
}
