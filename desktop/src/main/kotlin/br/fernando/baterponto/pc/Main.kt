package br.fernando.baterponto.pc

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import javax.swing.JOptionPane
import javax.swing.SwingUtilities
import kotlinx.coroutines.delay
import org.jetbrains.skia.Image

/**
 * O programa fica perto do relógio do Windows (bandeja). Confere os lembretes a cada
 * 10 segundos e, quando um toca, cobre a tela de amarelo. "--bandeja" (usado ao abrir
 * com o Windows) começa sem mostrar a janela.
 */
fun main(args: Array<String>) {
    val naBandeja = "--bandeja" in args
    // A porta da extensão também garante que só um programa fica aberto. Se já tem um,
    // este pede a ele para mostrar a janela e sai (é o caso do ícone fixado na barra).
    if (!Extensao.iniciar()) {
        if (naBandeja || Extensao.pedirParaAbrir()) return
        JOptionPane.showMessageDialog(
            null,
            "O Bater ponto já está aberto. Procure o ícone perto do relógio do Windows.",
            "Bater ponto",
            JOptionPane.INFORMATION_MESSAGE,
        )
        return
    }
    val dados = Dados()
    IniciarComWindows.aplicar(dados.iniciarComWindows)
    val icone = Dados::class.java.classLoader.getResourceAsStream("icone.png")
        ?.use { BitmapPainter(Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap()) }

    // Fora do application para o pedido de outro programa (vindo de outra thread) alcançar.
    var janelaAberta by mutableStateOf(!naBandeja)
    var trazerParaFrente by mutableStateOf(0)
    Extensao.aoPedirAbrir = {
        SwingUtilities.invokeLater {
            janelaAberta = true
            trazerParaFrente++
        }
    }

    application {

        LaunchedEffect(Unit) {
            while (true) {
                dados.verificar()
                delay(10_000)
            }
        }

        if (icone != null) {
            Tray(
                icon = icone,
                tooltip = "Bater ponto",
                onAction = { janelaAberta = true },
                menu = {
                    Item("Abrir", onClick = { janelaAberta = true })
                    Item("Sair", onClick = ::exitApplication)
                },
            )
        }

        if (janelaAberta) {
            Window(
                // Fechar só esconde: o programa segue na bandeja para os lembretes tocarem.
                onCloseRequest = { janelaAberta = false },
                title = "Bater ponto",
                icon = icone,
                state = rememberWindowState(size = DpSize(560.dp, 820.dp), position = WindowPosition(Alignment.Center)),
            ) {
                LaunchedEffect(trazerParaFrente) {
                    window.isMinimized = false
                    window.toFront()
                    window.requestFocus()
                }
                TemaPc { TelaPrincipal(dados) }
            }
        }

        TemaPc { AvisoDaVez(dados) }
    }
}
