package br.fernando.baterponto.dados

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/**
 * Atualização pelo próprio app: lê o último Release do GitHub (o repositório é
 * público, então não precisa de senha), baixa o APK e entrega ao instalador do
 * Android, que pede a sua confirmação. A assinatura é sempre a mesma, então
 * instala por cima sem perder as configurações.
 */
object Atualizador {

    private const val ULTIMO_RELEASE =
        "https://api.github.com/repos/FernandoFlach/bater-ponto/releases/latest"

    data class Versao(val codigo: Long, val nome: String, val urlApk: String, val notas: String)

    fun versaoInstalada(context: Context): Long =
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode

    fun nomeInstalado(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    /** Bloqueia: chamar fora da thread principal. */
    fun ultimaVersao(): Versao {
        val conexao = abrir(ULTIMO_RELEASE, aceita = "application/vnd.github+json")
        val json = conexao.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        val assets = json.getJSONArray("assets")
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
            .firstOrNull { it.getString("name").endsWith(".apk") }
            ?: error("A última versão não tem APK.")
        return Versao(
            codigo = json.getString("tag_name").removePrefix("v").toLong(),
            nome = json.optString("name", json.getString("tag_name")),
            urlApk = apk.getString("browser_download_url"),
            notas = json.optString("body", ""),
        )
    }

    /** Bloqueia: chamar fora da thread principal. */
    fun baixar(context: Context, versao: Versao): File {
        val destino = File(File(context.cacheDir, "atualizacao"), "bater-ponto.apk")
        destino.parentFile?.mkdirs()
        abrir(versao.urlApk).inputStream.use { entrada ->
            destino.outputStream().use { entrada.copyTo(it) }
        }
        return destino
    }

    /** Na primeira vez o Android pede para liberar instalar apps vindos deste app. */
    fun podeInstalar(context: Context) = context.packageManager.canRequestPackageInstalls()

    fun telaDePermitirInstalar(context: Context) = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
    )

    fun instalar(context: Context, arquivo: File) {
        val endereco = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", arquivo)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(endereco, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun abrir(endereco: String, aceita: String? = null): HttpURLConnection {
        // O GitHub manda o APK por redirecionamento; o HttpURLConnection segue sozinho.
        val conexao = URL(endereco).openConnection() as HttpURLConnection
        conexao.connectTimeout = 15_000
        conexao.readTimeout = 60_000
        // Os cabeçalhos precisam vir antes do responseCode, que é o que abre a conexão.
        conexao.setRequestProperty("User-Agent", "bater-ponto-android")
        if (aceita != null) conexao.setRequestProperty("Accept", aceita)
        if (conexao.responseCode !in 200..299) {
            error("O GitHub respondeu ${conexao.responseCode}.")
        }
        return conexao
    }
}
