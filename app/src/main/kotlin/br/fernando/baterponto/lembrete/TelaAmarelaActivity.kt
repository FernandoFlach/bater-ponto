package br.fernando.baterponto.lembrete

import android.app.Activity
import android.app.KeyguardManager
import android.os.Bundle
import br.fernando.baterponto.dados.Preferencias

/**
 * Aparece pela notificação de tela cheia: acende a tela e mostra o amarelo mesmo
 * com o celular bloqueado. O botão pede o desbloqueio e abre o app de ponto.
 */
class TelaAmarelaActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val amarela = QuadradoAmarelo.criar(
            this,
            aoAbrir = { desbloquearEAbrir() },
            aoConfirmarSemApp = {
                Preferencias(this).pendente = false
                ServicoLembrete.iniciar(this, disparoNovo = false)
                finish()
            },
        )
        setContentView(amarela)
    }

    override fun onResume() {
        super.onResume()
        if (!Preferencias(this).pendente) finish()
    }

    private fun desbloquearEAbrir() {
        val bloqueio = getSystemService(KeyguardManager::class.java)
        if (!bloqueio.isKeyguardLocked) {
            AppDoPonto.abrir(this)
            finish()
            return
        }
        bloqueio.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                AppDoPonto.abrir(this@TelaAmarelaActivity)
                finish()
            }
        })
    }
}
