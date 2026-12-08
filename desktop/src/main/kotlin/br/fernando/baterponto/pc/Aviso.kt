package br.fernando.baterponto.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import br.fernando.baterponto.dados.Links
import br.fernando.baterponto.dados.Texto
import java.awt.Desktop
import java.net.URI
import kotlinx.coroutines.delay

const val SEGUNDOS_NO_SITE = 15
private const val PRETO = 0xFF0B0E12

/**
 * O lembrete da vez: tela inteira amarela, sempre por cima, até digitar o texto ou
 * ficar [SEGUNDOS_NO_SITE] segundos no site. No site, vira uma faixa no alto da tela.
 */
@Composable
fun ApplicationScope.AvisoDaVez(dados: Dados) {
    val id = dados.fila.firstOrNull() ?: return
    val lembrete = dados.lembretes.firstOrNull { it.id == id }
    if (lembrete == null) {
        LaunchedEffect(id) { dados.resolver(id) }
        return
    }

    var segundosNoSite by remember(id) { mutableIntStateOf(0) }
    var abrindoAte by remember(id) { mutableLongStateOf(0L) }
    var pronto by remember(id) { mutableStateOf(false) }
    var conectada by remember { mutableStateOf(Extensao.conectada) }
    var noSite by remember(id) { mutableStateOf(false) }
    // Sobe a cada segundo, para a tela se refazer quando o tempo de abrir o site acaba.
    var tique by remember(id) { mutableIntStateOf(0) }

    LaunchedEffect(id) {
        while (true) {
            conectada = Extensao.conectada
            val link = lembrete.link
            noSite = link != null && conectada && Links.mesmoSite(Extensao.abaAtual, link)
            if (noSite) {
                segundosNoSite++
                if (segundosNoSite >= SEGUNDOS_NO_SITE) {
                    pronto = true
                    delay(2000)
                    dados.resolver(id)
                    return@LaunchedEffect
                }
            } else {
                segundosNoSite = 0
            }
            delay(1000)
            tique++
        }
    }

    val abrindo = tique >= 0 && System.currentTimeMillis() < abrindoAte
    if (noSite || pronto || abrindo) {
        val texto = when {
            pronto -> "Pronto, pode sair"
            noSite -> "${lembrete.texto}\nPode sair em ${SEGUNDOS_NO_SITE - segundosNoSite} s"
            else -> "Abrindo o site..."
        }
        Faixa(texto)
    } else {
        TelaAmarela(
            lembrete = lembrete,
            extensaoConectada = conectada,
            aoAbrirSite = { link ->
                // Dá um tempo para o site carregar antes do amarelo voltar.
                abrindoAte = System.currentTimeMillis() + 10_000
                runCatching { Desktop.getDesktop().browse(URI(Links.paraAbrir(link))) }
            },
            aoResolver = { dados.resolver(id) },
        )
    }
}

@Composable
private fun TelaAmarela(
    lembrete: LembretePc,
    extensaoConectada: Boolean,
    aoAbrirSite: (String) -> Unit,
    aoResolver: () -> Unit,
) {
    val estado = rememberWindowState(placement = WindowPlacement.Maximized)
    Window(
        onCloseRequest = {},
        title = "Bater ponto",
        state = estado,
        undecorated = true,
        alwaysOnTop = true,
        resizable = false,
    ) {
        LaunchedEffect(Unit) {
            window.toFront()
            window.requestFocus()
        }
        val link = lembrete.link
        // Com site e extensão: fecha pelo site. Sem extensão, não dá para conferir, então fecha digitando.
        val fechaPeloSite = link != null && extensaoConectada
        Box(
            Modifier.fillMaxSize().background(Color(0xFFFFD600)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.widthIn(max = 720.dp).padding(32.dp),
            ) {
                Text("LEMBRETE", fontFamily = Fontes.Mono, fontSize = 16.sp, letterSpacing = 3.sp, color = Color(PRETO))
                Text(
                    lembrete.texto,
                    fontFamily = Fontes.Sans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (lembrete.texto.length > 40) 36.sp else 56.sp,
                    color = Color(PRETO),
                    textAlign = TextAlign.Center,
                )
                if (fechaPeloSite) {
                    Text(
                        "Só some depois de $SEGUNDOS_NO_SITE segundos no site.",
                        fontFamily = Fontes.Sans, fontSize = 18.sp, color = Color(PRETO),
                    )
                    BotaoPreto("Abrir o site") { aoAbrirSite(link!!) }
                } else {
                    CampoDoTexto(lembrete.texto, aoResolver)
                    if (link != null) {
                        Text(
                            "A extensão do Chrome não está ligada, então este fecha digitando o texto.",
                            fontFamily = Fontes.Sans, fontSize = 15.sp, color = Color(PRETO), textAlign = TextAlign.Center,
                        )
                        BotaoPreto("Abrir o site") { aoAbrirSite(link) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoDoTexto(esperado: String, aoResolver: () -> Unit) {
    var digitado by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf(false) }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    fun conferir() {
        if (Texto.confere(digitado, esperado)) aoResolver() else erro = true
    }
    Text("Digite o texto acima para fechar.", fontFamily = Fontes.Sans, fontSize = 18.sp, color = Color(PRETO))
    OutlinedTextField(
        value = digitado,
        onValueChange = {
            digitado = it
            erro = false
        },
        singleLine = true,
        isError = erro,
        supportingText = { if (erro) Text("Texto diferente", color = Color(PRETO)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { conferir() }),
        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Fontes.Sans, fontSize = 22.sp, color = Color(PRETO)),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Color(PRETO),
            unfocusedBorderColor = Color(PRETO),
            cursorColor = Color(PRETO),
        ),
        modifier = Modifier.widthIn(min = 420.dp).focusRequester(foco),
    )
    BotaoPreto("OK") { conferir() }
}

@Composable
private fun BotaoPreto(rotulo: String, aoTocar: () -> Unit) {
    Button(
        onClick = aoTocar,
        colors = ButtonDefaults.buttonColors(containerColor = Color(PRETO), contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
    ) {
        Text(rotulo, fontFamily = Fontes.Sans, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
    }
}

/** Faixa pequena no alto da tela, por cima de tudo, sem roubar o foco do navegador. */
@Composable
private fun Faixa(texto: String) {
    val estado = rememberWindowState(
        size = DpSize(480.dp, 96.dp),
        position = WindowPosition(Alignment.TopCenter),
    )
    Window(
        onCloseRequest = {},
        title = "Bater ponto",
        state = estado,
        undecorated = true,
        transparent = true,
        alwaysOnTop = true,
        resizable = false,
        focusable = false,
    ) {
        Box(Modifier.fillMaxSize().padding(top = 16.dp), contentAlignment = Alignment.TopCenter) {
            Text(
                texto,
                fontFamily = Fontes.Sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = Color(PRETO),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color(0xFFFFD600), RoundedCornerShape(24.dp))
                    .border(2.dp, Color(PRETO), RoundedCornerShape(24.dp))
                    .padding(horizontal = 22.dp, vertical = 10.dp),
            )
        }
    }
}
