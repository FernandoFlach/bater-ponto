package br.fernando.baterponto.lembrete

import android.app.Activity
import android.app.KeyguardManager
import android.os.Bundle
import android.view.WindowManager
import br.fernando.baterponto.dados.Preferencias

/**
 * Aparece pela notificação de tela cheia: acende a tela e mostra o aviso da vez
 * mesmo com o celular bloqueado. Dá para digitar o texto aqui mesmo; o botão do
 * app pede o desbloqueio e abre o app.
 */
class TelaAmarelaActivity : Activity() {

    private var chaveMostrada: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    override fun onResume() {
        super.onResume()
        val chave = Preferencias(this).fila().firstOrNull()
        val aviso = chave?.let { Aviso.de(this, it) }
        if (aviso == null) {
            finish()
            return
        }
        if (chave == chaveMostrada) return
        chaveMostrada = chave
        setContentView(
            TelaAmarela.criar(
                this, aviso,
                aoAbrir = { desbloquearEAbrir(aviso) },
                aoResolver = {
                    Preferencias(this).sairDaFila(aviso.chave)
                    ServicoLembrete.iniciar(this)
                    chaveMostrada = null
                    onResume()
                },
            ),
        )
    }

    private fun desbloquearEAbrir(aviso: Aviso) {
        val bloqueio = getSystemService(KeyguardManager::class.java)
        if (!bloqueio.isKeyguardLocked) {
            aviso.abrir(this)
            finish()
            return
        }
        bloqueio.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                aviso.abrir(this@TelaAmarelaActivity)
                finish()
            }
        })
    }
}
