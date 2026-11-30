package br.fernando.baterponto.lembrete

import android.app.Activity
import android.app.KeyguardManager
import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import br.fernando.baterponto.dados.Preferencias
import kotlin.math.min

/**
 * Aparece pela notificação de tela cheia: acende a tela e mostra o amarelo mesmo
 * com o celular bloqueado. O botão pede o desbloqueio e abre o app de ponto.
 */
class TelaAmarelaActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)

        val tela = resources.displayMetrics
        val lado = (min(tela.widthPixels, tela.heightPixels) * 0.85f).toInt()
        val quadrado = QuadradoAmarelo.criar(
            this,
            aoAbrir = { desbloquearEAbrir() },
            aoConfirmarSemApp = {
                Preferencias(this).pendente = false
                ServicoLembrete.iniciar(this, disparoNovo = false)
                finish()
            },
        )
        setContentView(FrameLayout(this).apply {
            setBackgroundColor(0xFF000000.toInt())
            addView(quadrado, FrameLayout.LayoutParams(lado, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        })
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
