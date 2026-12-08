package br.fernando.baterponto.dados

import java.text.Normalizer
import java.util.Locale

object Texto {
    /** Tira acentos e maiúsculas. Espaços do meio contam; só os das pontas somem. */
    fun normalizar(texto: String): String =
        Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)

    fun confere(digitado: String, esperado: String) = normalizar(digitado) == normalizar(esperado)
}
