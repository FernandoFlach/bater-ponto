package br.fernando.baterponto.lembrete

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import br.fernando.baterponto.dados.Preferencias

/** O quadrado amarelo, igual no overlay e na tela de bloqueio. Feito com View comum. */
object QuadradoAmarelo {
    const val AMARELO = 0xFFFFD600.toInt()

    fun criar(context: Context, aoAbrir: () -> Unit, aoConfirmarSemApp: () -> Unit): View {
        val prefs = Preferencias(context)
        val nomeApp = prefs.nomeDoPonto
        val temApp = prefs.pacoteDoPonto != null

        fun dp(valor: Int) = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, valor.toFloat(), context.resources.displayMetrics,
        ).toInt()

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(32), dp(24), dp(32))
            background = GradientDrawable().apply {
                setColor(AMARELO)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(4), Color.BLACK)
            }

            addView(TextView(context).apply {
                text = "BATER O PONTO"
                setTextColor(Color.BLACK)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })

            addView(TextView(context).apply {
                text = if (temApp) {
                    "Só some depois de ${ServicoLembrete.SEGUNDOS_NO_PONTO} segundos dentro do ${nomeApp ?: "app de ponto"}."
                } else {
                    "Nenhum app de ponto escolhido nas configurações."
                }
                setTextColor(Color.BLACK)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, dp(20))
            })

            addView(Button(context).apply {
                text = if (temApp) "Abrir ${nomeApp ?: "app de ponto"}" else "Já bati"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.BLACK)
                    cornerRadius = dp(12).toFloat()
                }
                setPadding(dp(24), dp(14), dp(24), dp(14))
                setOnClickListener { if (temApp) aoAbrir() else aoConfirmarSemApp() }
            })
        }
    }
}
