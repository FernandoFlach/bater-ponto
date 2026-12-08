import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/*
 * A versão de PC: só lembretes, separados dos do celular. Usa o código sem Android
 * de app/src/comum (agenda e comparação de texto) e as mesmas fontes IBM Plex.
 */
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.desktop)
}

val gradleDoApp = rootProject.file("app/build.gradle.kts")
val versaoDoApp: String = Regex("""versionName\s*=\s*"([^"]+)"""")
    .find(gradleDoApp.readText())?.groupValues?.get(1) ?: "0"

sourceSets {
    main {
        kotlin.srcDir(rootProject.file("app/src/comum/kotlin"))
        kotlin.srcDir(layout.buildDirectory.dir("gerado/kotlin"))
        resources.srcDir(rootProject.file("app/src/main/res/font"))
    }
}

/** A versão mostrada no PC é a mesma do celular, lida do app/build.gradle.kts. */
val gerarVersao by tasks.registering {
    val saida = layout.buildDirectory.dir("gerado/kotlin")
    inputs.file(gradleDoApp)
    outputs.dir(saida)
    doLast {
        val arquivo = saida.get().file("br/fernando/baterponto/pc/Versao.kt").asFile
        arquivo.parentFile.mkdirs()
        arquivo.writeText(
            "package br.fernando.baterponto.pc\n\n/** Gerado pelo desktop/build.gradle.kts. */\n" +
                "const val VERSAO = \"$versaoDoApp\"\n",
        )
    }
}
tasks.named("compileKotlin") { dependsOn(gerarVersao) }

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(libs.desktop.coroutines.swing)
    implementation(libs.desktop.org.json)
    testImplementation(libs.junit)
}

compose.desktop {
    application {
        mainClass = "br.fernando.baterponto.pc.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb)
            packageName = "BaterPonto"
            packageVersion = "1.0.0"
            // O servidorzinho que recebe da extensão do Chrome qual site está aberto.
            modules("jdk.httpserver")
            windows {
                iconFile.set(project.file("icone/bater-ponto.ico"))
                menu = true
                shortcut = true
                upgradeUuid = "3c1f7a52-9d0e-4b6a-8f3e-2a7b9c4d1e60"
            }
        }
    }
}
