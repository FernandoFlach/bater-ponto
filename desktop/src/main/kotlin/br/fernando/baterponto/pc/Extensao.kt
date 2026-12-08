package br.fernando.baterponto.pc

import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors

/**
 * Recebe da extensão do Chrome o endereço da aba ativa. A extensão manda a cada
 * troca de aba, de página ou de janela, e manda vazio quando o Chrome perde o foco.
 * Só escuta no próprio PC (127.0.0.1).
 */
object Extensao {
    const val PORTA = 47823

    @Volatile
    var abaAtual: String = ""
        private set

    @Volatile
    private var ultimoContato = 0L

    /** A extensão manda um sinal de vida a cada 30 s; 2 minutos sem nada é desconectada. */
    val conectada get() = System.currentTimeMillis() - ultimoContato < 120_000

    /** Chamado quando outro BaterPonto.exe pede para mostrar a janela (ícone fixado clicado de novo). */
    @Volatile
    var aoPedirAbrir: (() -> Unit)? = null

    /**
     * Outro programa já está aberto: pede a ele para mostrar a janela. Devolve false
     * se não conseguiu falar com ele.
     */
    fun pedirParaAbrir(): Boolean = runCatching {
        val conexao = java.net.URI("http://127.0.0.1:$PORTA/abrir").toURL().openConnection() as java.net.HttpURLConnection
        conexao.requestMethod = "POST"
        conexao.connectTimeout = 2000
        conexao.readTimeout = 2000
        conexao.setRequestProperty("X-Bater-Ponto", "1")
        conexao.doOutput = true
        conexao.outputStream.close()
        conexao.responseCode == 204
    }.getOrDefault(false)

    /** Liga o servidor. Devolve false se a porta já está em uso: o programa já está aberto. */
    fun iniciar(): Boolean {
        val servidor = runCatching {
            HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), PORTA), 0)
        }.getOrNull() ?: return false
        servidor.createContext("/aba") { troca ->
            troca.use {
                // O cabeçalho próprio impede que uma página qualquer finja ser a extensão:
                // o navegador não deixa site mandar cabeçalho inventado para outro endereço.
                val valido = troca.requestMethod == "POST" && troca.requestHeaders.getFirst("X-Bater-Ponto") == "1"
                if (!valido) {
                    troca.sendResponseHeaders(403, -1)
                    return@use
                }
                val corpo = troca.requestBody.readNBytes(8192).toString(Charsets.UTF_8).trim()
                abaAtual = corpo
                ultimoContato = System.currentTimeMillis()
                troca.sendResponseHeaders(204, -1)
            }
        }
        servidor.createContext("/abrir") { troca ->
            troca.use {
                val valido = troca.requestMethod == "POST" && troca.requestHeaders.getFirst("X-Bater-Ponto") == "1"
                if (!valido) {
                    troca.sendResponseHeaders(403, -1)
                    return@use
                }
                aoPedirAbrir?.invoke()
                troca.sendResponseHeaders(204, -1)
            }
        }
        servidor.executor = Executors.newSingleThreadExecutor { r -> Thread(r, "extensao").apply { isDaemon = true } }
        servidor.start()
        return true
    }
}
