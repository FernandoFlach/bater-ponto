package br.fernando.baterponto.lembrete

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import br.fernando.baterponto.dados.Texto

/** A tela amarela, igual no overlay e na tela de bloqueio. Feita com View comum. */
object TelaAmarela {
    const val AMARELO = 0xFFFFD600.toInt()

    /**
     * [aoAbrir]: botão do app ou link. [aoResolver]: texto digitado certo, ou "Já bati"
     * no ponto sem app escolhido.
     */
    fun criar(context: Context, aviso: Aviso, aoAbrir: () -> Unit, aoResolver: () -> Unit): View {
        fun dp(valor: Int) = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, valor.toFloat(), context.resources.displayMetrics,
        ).toInt()

        fun texto(conteudo: String, tamanho: Float, negrito: Boolean = false) = TextView(context).apply {
            text = conteudo
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanho)
            if (negrito) typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        fun botao(rotulo: String, acao: () -> Unit) = Button(context).apply {
            text = rotulo
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(24), dp(14), dp(24), dp(14))
            setOnClickListener { acao() }
        }

        val nomeAlvo = aviso.nomeAlvo ?: "app"
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(32), dp(32), dp(32))
            setBackgroundColor(AMARELO)

            if (aviso.etiqueta != "PONTO") addView(texto(aviso.etiqueta, 16f, negrito = true))
            addView(texto(aviso.titulo, if (aviso.titulo.length > 40) 28f else 40f, negrito = true))

            val explicacao = texto("", 16f).apply { setPadding(0, dp(12), 0, dp(20)) }
            addView(explicacao)

            when {
                aviso.textoParaDigitar != null -> {
                    explicacao.text = "Digite o texto acima para fechar."
                    val campo = EditText(context).apply {
                        setTextColor(Color.BLACK)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                        imeOptions = EditorInfo.IME_ACTION_DONE
                        background = GradientDrawable().apply {
                            setColor(Color.WHITE)
                            cornerRadius = dp(8).toFloat()
                            setStroke(dp(2), Color.BLACK)
                        }
                        setPadding(dp(12), dp(12), dp(12), dp(12))
                    }
                    fun conferir() {
                        if (Texto.confere(campo.text.toString(), aviso.textoParaDigitar)) {
                            aoResolver()
                        } else {
                            campo.error = "Texto diferente"
                        }
                    }
                    campo.setOnEditorActionListener { _, _, _ -> conferir(); true }
                    addView(campo, LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { bottomMargin = dp(16) })
                    addView(botao("OK") { conferir() })
                }
                aviso.pacoteAlvo != null -> {
                    explicacao.text = "Só some depois de ${ServicoLembrete.SEGUNDOS_NO_APP} segundos dentro do $nomeAlvo."
                    addView(botao("Abrir $nomeAlvo") { aoAbrir() })
                }
                else -> {
                    explicacao.text = "Nenhum app de ponto escolhido."
                    addView(botao("Já bati") { aoResolver() })
                }
            }
        }
    }
}
