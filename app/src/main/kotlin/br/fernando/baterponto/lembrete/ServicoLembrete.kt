package br.fernando.baterponto.lembrete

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
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationAttributes
import android.os.PowerManager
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
import kotlin.math.min

/**
 * Fica rodando em primeiro plano enquanto o ponto está pendente. Mostra o quadrado
 * amarelo por cima de tudo, vibra a cada 5 segundos e some só depois de você ficar
 * [SEGUNDOS_NO_PONTO] segundos seguidos dentro do app de ponto.
 */
class ServicoLembrete : Service() {

    private val prefs by lazy { Preferencias(this) }
    private val janelas by lazy { getSystemService(WindowManager::class.java) }
    private val energia by lazy { getSystemService(PowerManager::class.java) }
    private val bloqueio by lazy { getSystemService(KeyguardManager::class.java) }
    private val laco = Handler(Looper.getMainLooper())
    private var naFrente: AppNaFrente? = null

    private var quadrado: View? = null
    private var contador: TextView? = null
    private var segundosNoPonto = 0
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
        if (!prefs.pendente) {
            encerrar()
            return START_NOT_STICKY
        }
        if (naFrente == null && temAcessoAoUso(this)) naFrente = AppNaFrente(this)

        val disparoNovo = intent?.getBooleanExtra(EXTRA_DISPARO_NOVO, false) ?: false
        if (disparoNovo && telaLiberada()) AppDoPonto.abrir(this)

        laco.removeCallbacks(passo)
        laco.post(passo)
        // Se o Android matar o serviço, ele volta sozinho e lê o "pendente" salvo.
        return START_STICKY
    }

    private fun tique() {
        if (!prefs.pendente) {
            encerrar()
            return
        }
        val pacotePonto = prefs.pacoteDoPonto
        val noPonto = pacotePonto != null && telaLiberada() &&
            naFrente?.pacote() == pacotePonto

        if (noPonto) {
            segundosNoPonto++
            segundosAmarelo = 0
            esconderQuadrado()
            if (segundosNoPonto >= SEGUNDOS_NO_PONTO) {
                prefs.pendente = false
                mostrarContador("Pronto, pode sair")
                // Deixa o "pode sair" na tela um instante antes de sumir tudo.
                laco.removeCallbacks(passo)
                laco.postDelayed({ encerrar() }, 2000)
                return
            }
            mostrarContador("Pode sair em ${SEGUNDOS_NO_PONTO - segundosNoPonto} s")
        } else {
            segundosNoPonto = 0
            esconderContador()
            mostrarQuadrado()
            if (segundosAmarelo % INTERVALO_VIBRACAO == 0) vibrar()
            segundosAmarelo++
        }
    }

    private fun telaLiberada() = energia.isInteractive && !bloqueio.isKeyguardLocked

    private fun mostrarQuadrado() {
        if (quadrado != null || !Settings.canDrawOverlays(this)) return
        val tela = resources.displayMetrics
        val lado = (min(tela.widthPixels, tela.heightPixels) * 0.85f).toInt()
        val params = WindowManager.LayoutParams(
            lado,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Sem foco e sem prender o toque: o resto do celular continua usável.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.CENTER }

        val view = QuadradoAmarelo.criar(
            this,
            aoAbrir = { AppDoPonto.abrir(this) },
            aoConfirmarSemApp = {
                prefs.pendente = false
                encerrar()
            },
        )
        runCatching { janelas.addView(view, params) }.onSuccess { quadrado = view }
    }

    /** Faixa pequena no alto da tela, por cima do app de ponto, sem pegar toque. */
    private fun mostrarContador(texto: String) {
        contador?.let {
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
            setPadding(dp(20), dp(10), dp(20), dp(10))
            background = GradientDrawable().apply {
                setColor(QuadradoAmarelo.AMARELO)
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
        runCatching { janelas.addView(view, params) }.onSuccess { contador = view }
    }

    private fun esconderContador() {
        contador?.let { runCatching { janelas.removeView(it) } }
        contador = null
    }

    private fun esconderQuadrado() {
        quadrado?.let { runCatching { janelas.removeView(it) } }
        quadrado = null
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

    private fun entrarEmPrimeiroPlano() {
        criarCanal(this)
        val abrirAmarela = PendingIntent.getActivity(
            this, 0,
            Intent(this, TelaAmarelaActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // O fullScreenIntent é o que acende a tela e mostra o amarelo por cima do bloqueio.
        val notificacao = Notification.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle("Bater o ponto")
            .setContentText("Abra o app de ponto para liberar o celular.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setContentIntent(abrirAmarela)
            .setFullScreenIntent(abrirAmarela, true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(ID_NOTIFICACAO, notificacao, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID_NOTIFICACAO, notificacao)
        }
    }

    private fun encerrar() {
        laco.removeCallbacks(passo)
        esconderQuadrado()
        esconderContador()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        laco.removeCallbacks(passo)
        esconderQuadrado()
        esconderContador()
        super.onDestroy()
    }

    companion object {
        const val SEGUNDOS_NO_PONTO = 15
        private const val INTERVALO_VIBRACAO = 5
        private const val CANAL = "lembrete"
        private const val ID_NOTIFICACAO = 1
        private const val EXTRA_DISPARO_NOVO = "disparo_novo"

        fun iniciar(context: Context, disparoNovo: Boolean) {
            val intent = Intent(context, ServicoLembrete::class.java)
                .putExtra(EXTRA_DISPARO_NOVO, disparoNovo)
            context.startForegroundService(intent)
        }

        fun temAcessoAoUso(context: Context): Boolean {
            val ops = context.getSystemService(android.app.AppOpsManager::class.java)
            val modo = ops.unsafeCheckOpNoThrow(
                android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName,
            )
            return modo == android.app.AppOpsManager.MODE_ALLOWED
        }

        fun criarCanal(context: Context) {
            val canal = NotificationChannel(CANAL, "Lembrete de ponto", NotificationManager.IMPORTANCE_HIGH)
                .apply {
                    setSound(null, null)
                    enableVibration(false)
                }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }
}
