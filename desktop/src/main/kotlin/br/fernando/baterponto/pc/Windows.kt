package br.fernando.baterponto.pc

import java.io.File

/** Abrir junto com o Windows: um atalho .vbs na pasta Inicializar, que abre o programa sem janela preta. */
object IniciarComWindows {
    private val ehWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")

    private val atalho: File?
        get() {
            if (!ehWindows) return null
            val appData = System.getenv("APPDATA") ?: return null
            return File(appData, "Microsoft/Windows/Start Menu/Programs/Startup/BaterPonto.vbs")
        }

    /** Caminho do BaterPonto.exe. Só existe no programa instalado, não rodando pelo Gradle. */
    private val executavel: String? get() = System.getProperty("jpackage.app-path")

    fun aplicar(ligado: Boolean) {
        val destino = atalho ?: return
        if (!ligado) {
            destino.delete()
            return
        }
        val exe = executavel ?: return
        runCatching {
            destino.parentFile.mkdirs()
            destino.writeText(
                "Set s = CreateObject(\"WScript.Shell\")\r\n" +
                    "s.Run \"\"\"${exe.replace("\"", "\"\"")}\"\" --bandeja\", 0, False\r\n",
            )
        }
    }
}
