package br.fernando.baterponto.dados

import java.util.Locale

object Links {
    /** Tira "https://", "www." e a barra do fim, e deixa o endereço do site em minúsculas. */
    fun normalizar(link: String): String {
        var s = link.trim()
        s = s.replace(Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://"), "")
        val barra = s.indexOfFirst { it == '/' || it == '?' || it == '#' }
        val site = (if (barra >= 0) s.substring(0, barra) else s).lowercase(Locale.ROOT).removePrefix("www.")
        val resto = if (barra >= 0) s.substring(barra) else ""
        return (site + resto).trimEnd('/')
    }

    /**
     * A aba aberta vale se começa pelo link cadastrado: "app.solides.com.br" vale para
     * qualquer página dele, e um detalhe no fim do endereço da aba não atrapalha.
     */
    fun mesmoSite(abaAberta: String, cadastrado: String): Boolean {
        val alvo = normalizar(cadastrado)
        if (alvo.isEmpty()) return false
        val aba = normalizar(abaAberta)
        if (!aba.startsWith(alvo)) return false
        // "solides.com" não pode valer para "solides.com.evil.net".
        val depois = aba.getOrNull(alvo.length)
        return depois == null || depois == '/' || depois == '?' || depois == '#' || alvo.contains('/')
    }

    /** Link digitado sem "https://" também abre. */
    fun paraAbrir(link: String): String {
        val limpo = link.trim()
        return if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(limpo)) limpo else "https://$limpo"
    }
}
