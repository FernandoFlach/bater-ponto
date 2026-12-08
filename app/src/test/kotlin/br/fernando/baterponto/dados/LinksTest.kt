package br.fernando.baterponto.dados

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinksTest {
    @Test
    fun ignoraEsquemaWwwEBarra() {
        assertTrue(Links.mesmoSite("https://www.solides.com.br/", "solides.com.br"))
        assertTrue(Links.mesmoSite("http://SOLIDES.com.br", "https://solides.com.br/"))
    }

    @Test
    fun paginaDentroDoSiteVale() {
        assertTrue(Links.mesmoSite("https://app.solides.com.br/ponto/registrar?x=1", "app.solides.com.br"))
        assertTrue(Links.mesmoSite("https://app.solides.com.br/ponto/registrar", "https://app.solides.com.br/ponto"))
    }

    @Test
    fun outroSiteNaoVale() {
        assertFalse(Links.mesmoSite("https://google.com", "solides.com.br"))
        assertFalse(Links.mesmoSite("https://solides.com.br.golpe.net", "solides.com.br"))
        assertFalse(Links.mesmoSite("", "solides.com.br"))
        assertFalse(Links.mesmoSite("https://solides.com.br", ""))
    }

    @Test
    fun paginaDiferenteDoMesmoSiteNaoVaiSeOLinkTemCaminho() {
        assertFalse(Links.mesmoSite("https://app.solides.com.br/inicio", "app.solides.com.br/ponto"))
    }

    @Test
    fun abrirColocaHttps() {
        assertTrue(Links.paraAbrir("solides.com.br") == "https://solides.com.br")
        assertTrue(Links.paraAbrir("http://x.com") == "http://x.com")
    }
}
