package br.fernando.baterponto.lembrete

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import br.fernando.baterponto.R
import br.fernando.baterponto.dados.Preferencias

/**
 * Fica rodando em primeiro plano enquanto houver aviso na fila (ponto ou lembrete).
 * Mostra um aviso por vez, na ordem em que dispararam: tela inteira amarela por cima
 * de tudo, vibração a cada 5 segundos e som, conforme o aviso. Sai digitando o texto
 * ou ficando [SEGUNDOS_NO_APP] segundos seguidos dentro do app ou link do aviso.
 */
class ServicoLembrete : Service() {

    private val prefs by lazy { Preferencias(this) }
    private val janelas by lazy { getSystemService(WindowManager::class.java) }
    private val energia by lazy { getSystemService(PowerManager::class.java) }
    private val bloqueio by lazy { getSystemService(KeyguardManager::class.java) }
    private val notificacoes by lazy { getSystemService(NotificationManager::class.java) }
    private val laco = Handler(Looper.getMainLooper())
    private var naFrente: AppNaFrente? = null

    private var aviso: Aviso? = null
    private var amarela: View? = null
    private var faixa: TextView? = null
    private var tocador: MediaPlayer? = null
    private var segundosNoApp = 0
    private var segundosAmarelo = 0

    private val passo = object : Runnable {
        override fun run() {
            tique()
            laco.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        entrarEmPrimeiroPlano()
        if (prefs.fila().isEmpty()) {
            encerrar()
            return START_NOT_STICKY
        }
        if (naFrente == null && temAcessoAoUso(this)) naFrente = AppNaFrente(this)

        // Aviso que acabou de disparar e é o da vez: com a tela liberada, já abre o app.
        val disparou = intent?.getStringExtra(EXTRA_DISPAROU)
        if (disparou != null && disparou == prefs.fila().firstOrNull() && telaLiberada()) {
            Aviso.de(this, disparou)?.takeIf { it.fechaPorApp }?.abrir(this)
        }
        // Força remontar a tela, porque o aviso pode ter mudado (texto digitado, edição).
        aviso = null
        laco.removeCallbacks(passo)
        laco.post(passo)
        // Se o Android matar o serviço, ele volta sozinho e lê a fila salva.
        return START_STICKY
    }

    private fun tique() {
        val chave = prefs.fila().firstOrNull()
        if (chave == null) {
            encerrar()
            return
        }
        if (chave != aviso?.chave) {
            val novo = Aviso.de(this, chave)
            if (novo == null) {
                prefs.sairDaFila(chave)
                return
            }
            trocarAviso(novo)
        }
        val atual = aviso ?: return

        val noApp = atual.fechaPorApp && telaLiberada() && naFrente?.pacote() == atual.pacoteAlvo
        if (noApp) {
            segundosNoApp++
            segundosAmarelo = 0
            esconderAmarela()
            pararSom()
            if (segundosNoApp >= SEGUNDOS_NO_APP) {
                Aviso.resolver(this, atual.chave)
                mostrarFaixa("Pronto, pode sair")
                // Deixa o "pode sair" na tela um instante antes de seguir.
                laco.removeCallbacks(passo)
                laco.postDelayed(passo, 2000)
                return
            }
            mostrarFaixa(textoDaFaixa(atual))
        } else {
            segundosNoApp = 0
            esconderFaixa()
            mostrarAmarela(atual)
            if (atual.som) tocarSom()
            if (atual.vibrar && segundosAmarelo % INTERVALO_VIBRACAO == 0) vibrar()
            segundosAmarelo++
        }
    }

    private fun textoDaFaixa(aviso: Aviso): String {
        val falta = "Pode sair em ${SEGUNDOS_NO_APP - segundosNoApp} s"
        return if (aviso.chave == CHAVE_PONTO) falta else "${aviso.titulo}\n$falta"
    }

    private fun trocarAviso(novo: Aviso) {
        aviso = novo
        segundosNoApp = 0
        segundosAmarelo = 0
        esconderAmarela()
        esconderFaixa()
        pararSom()
        notificarTelaCheia(novo)
    }

    /** Resolvido pelo texto digitado (ou "Já bati"): sai da fila e segue para o próximo. */
    private fun resolver(chave: String) {
        Aviso.resolver(this, chave)
        aviso = null
        tique()
    }

    private fun telaLiberada() = energia.isInteractive && !bloqueio.isKeyguardLocked

    private fun mostrarAmarela(aviso: Aviso) {
        if (amarela != null || !Settings.canDrawOverlays(this)) return
        // Com texto para digitar a janela precisa de foco, senão o teclado não abre.
        var bandeiras = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (aviso.textoParaDigitar == null) bandeiras = bandeiras or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            bandeiras,
            PixelFormat.OPAQUE,
        ).apply { softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE }

        val view = TelaAmarela.criar(
            this, aviso,
            aoAbrir = { aviso.abrir(this) },
            aoResolver = { resolver(aviso.chave) },
        )
        runCatching { janelas.addView(view, params) }.onSuccess { amarela = view }
    }

    private fun esconderAmarela() {
        amarela?.let { runCatching { janelas.removeView(it) } }
        amarela = null
    }

    /** Faixa no alto da tela, por cima do app, sem pegar toque. */
    private fun mostrarFaixa(texto: String) {
        faixa?.let {
            it.text = texto
            return
        }
        if (!Settings.canDrawOverlays(this)) return
        fun dp(valor: Int) = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, valor.toFloat(), resources.displayMetrics,
        ).toInt()
        val view = TextView(this).apply {
            text = texto
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(10), dp(20), dp(10))
            background = GradientDrawable().apply {
                setColor(TelaAmarela.AMARELO)
                cornerRadius = dp(24).toFloat()
                setStroke(dp(2), Color.BLACK)
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(48)
        }
        runCatching { janelas.addView(view, params) }.onSuccess { faixa = view }
    }

    private fun esconderFaixa() {
        faixa?.let { runCatching { janelas.removeView(it) } }
        faixa = null
    }

    /** Som de alarme do celular, em repetição. Toca mesmo no silencioso. */
    private fun tocarSom() {
        if (tocador != null) return
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        tocador = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(this@ServicoLembrete, uri)
                isLooping = true
                prepare()
                start()
            }
        }.getOrNull()
    }

    private fun pararSom() {
        tocador?.let { runCatching { it.stop() }; it.release() }
        tocador = null
    }

    private fun vibrar() {
        val vibrador = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        val efeito = VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE)
        // Como alarme: o Android ignora vibração comum de app que não está na frente.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrador.vibrate(efeito, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrador.vibrate(
                efeito,
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
            )
        }
    }

    private fun intentDaTelaAmarela() = PendingIntent.getActivity(
        this, 0,
        Intent(this, TelaAmarelaActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * Para avisos que acendem a tela: uma notificação com fullScreenIntent, que acende
     * a tela e mostra o amarelo por cima do bloqueio. Cancela e posta de novo a cada
     * aviso, porque só a notificação nova dispara a tela cheia.
     */
    private fun notificarTelaCheia(aviso: Aviso) {
        notificacoes.cancel(ID_TELA_CHEIA)
        if (!aviso.acender) return
        val notificacao = Notification.Builder(this, CANAL_AVISO)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle(aviso.titulo)
            .setContentText("Toque para abrir.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(intentDaTelaAmarela())
            .setFullScreenIntent(intentDaTelaAmarela(), true)
            .build()
        notificacoes.notify(ID_TELA_CHEIA, notificacao)
    }

    private fun entrarEmPrimeiroPlano() {
        criarCanais(this)
        val notificacao = Notification.Builder(this, CANAL_SERVICO)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle("Aviso pendente")
            .setContentText("Resolva o aviso amarelo para liberar o celular.")
            .setOngoing(true)
            .setContentIntent(intentDaTelaAmarela())
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(ID_SERVICO, notificacao, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID_SERVICO, notificacao)
        }
    }

    private fun limpar() {
        laco.removeCallbacks(passo)
        esconderAmarela()
        esconderFaixa()
        pararSom()
        notificacoes.cancel(ID_TELA_CHEIA)
        aviso = null
    }

    private fun encerrar() {
        limpar()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        limpar()
        super.onDestroy()
    }

    companion object {
        const val CHAVE_PONTO = "ponto"
        const val SEGUNDOS_NO_APP = 15
        private const val INTERVALO_VIBRACAO = 5
        private const val CANAL_SERVICO = "servico"
        private const val CANAL_AVISO = "aviso"
        private const val ID_SERVICO = 1
        private const val ID_TELA_CHEIA = 2
        private const val EXTRA_DISPAROU = "disparou"

        /** [disparou]: chave do aviso que acabou de disparar, se for o caso. */
        fun iniciar(context: Context, disparou: String? = null) {
            val intent = Intent(context, ServicoLembrete::class.java)
            if (disparou != null) intent.putExtra(EXTRA_DISPAROU, disparou)
            context.startForegroundService(intent)
        }

        fun temAcessoAoUso(context: Context): Boolean {
            val ops = context.getSystemService(AppOpsManager::class.java)
            val modo = ops.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
            )
            return modo == AppOpsManager.MODE_ALLOWED
        }

        fun criarCanais(context: Context) {
            val gerente = context.getSystemService(NotificationManager::class.java)
            // Canal das versões até a 0.4, substituído pelos dois abaixo.
            gerente.deleteNotificationChannel("lembrete")
            gerente.createNotificationChannel(
                NotificationChannel(CANAL_SERVICO, "Aviso pendente", NotificationManager.IMPORTANCE_LOW),
            )
            gerente.createNotificationChannel(
                NotificationChannel(CANAL_AVISO, "Tela amarela", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(null, null)
                    enableVibration(false)
                },
            )
        }
    }
}
