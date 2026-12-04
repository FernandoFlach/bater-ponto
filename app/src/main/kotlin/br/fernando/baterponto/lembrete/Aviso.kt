package br.fernando.baterponto.lembrete

import android.content.Context
import br.fernando.baterponto.dados.Fechamento
import br.fernando.baterponto.dados.Lembretes
import br.fernando.baterponto.dados.Preferencias

/**
 * O que aparece na tela amarela, montado a partir do ponto ou de um lembrete.
 * Sai da tela digitando [textoParaDigitar] ou passando 15 segundos em [pacoteAlvo].
 */
data class Aviso(
    val chave: String,
    val etiqueta: String,
    val titulo: String,
    val vibrar: Boolean,
    val som: Boolean,
    val acender: Boolean,
    val textoParaDigitar: String? = null,
    val pacoteAlvo: String? = null,
    val nomeAlvo: String? = null,
    val link: String? = null,
) {
    val fechaPorApp get() = textoParaDigitar == null && pacoteAlvo != null

    fun abrir(context: Context): Boolean = when {
        link != null -> Apps.abrirLink(context, link, pacoteAlvo)
        pacoteAlvo != null -> Apps.abrir(context, pacoteAlvo)
        else -> false
    }

    companion object {
        /**
         * Aviso resolvido (texto digitado ou tempo no app): sai da fila. Lembrete de uma
         * vez só que já disparou (o receptor o desliga) cumpriu o papel e some da lista.
         * Um teste não apaga, porque o lembrete testado continua ligado.
         */
        fun resolver(context: Context, chave: String) {
            Preferencias(context).sairDaFila(chave)
            val id = chave.removePrefix("l").toIntOrNull() ?: return
            val lembretes = Lembretes(context)
            val lembrete = lembretes.buscar(id) ?: return
            if (lembrete.unico && !lembrete.ativo) lembretes.apagar(id)
        }

        /** null quando o lembrete foi apagado depois de disparar. */
        fun de(context: Context, chave: String): Aviso? {
            if (chave == ServicoLembrete.CHAVE_PONTO) {
                val prefs = Preferencias(context)
                return Aviso(
                    chave = chave,
                    etiqueta = "PONTO",
                    titulo = "BATER O PONTO",
                    vibrar = true,
                    som = false,
                    acender = true,
                    pacoteAlvo = prefs.pacoteDoPonto,
                    nomeAlvo = prefs.nomeDoPonto,
                )
            }
            val id = chave.removePrefix("l").toIntOrNull() ?: return null
            val l = Lembretes(context).buscar(id) ?: return null
            val base = Aviso(
                chave = chave,
                etiqueta = "LEMBRETE",
                titulo = l.texto,
                vibrar = l.vibrar,
                som = l.som,
                acender = l.acender,
            )
            return when (l.fechamento) {
                Fechamento.TEXTO -> base.copy(textoParaDigitar = l.texto)
                Fechamento.APP -> if (l.pacote != null) {
                    base.copy(pacoteAlvo = l.pacote, nomeAlvo = l.nomeApp)
                } else {
                    base.copy(textoParaDigitar = l.texto)
                }
                Fechamento.LINK -> {
                    val navegador = Apps.navegador(context)
                    if (l.link.isNullOrBlank() || navegador == null) {
                        base.copy(textoParaDigitar = l.texto)
                    } else {
                        base.copy(
                            link = Apps.normalizarLink(l.link),
                            pacoteAlvo = navegador,
                            nomeAlvo = Apps.nomeDoApp(context, navegador) ?: "navegador",
                        )
                    }
                }
            }
        }
    }
}
