plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// A chave de assinatura vem dos Secrets do GitHub, pelo workflow. Sem ela (no PC, por
// exemplo) o release sai assinado com a chave de depuração, só para testar.
val keystoreArquivo = System.getenv("BATER_PONTO_KEYSTORE")
val keystoreSenha = System.getenv("BATER_PONTO_KEYSTORE_SENHA")

android {
    namespace = "br.fernando.baterponto"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.fernando.baterponto"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "0.12"
    }

    signingConfigs {
        create("release") {
            if (keystoreArquivo != null && keystoreSenha != null) {
                storeFile = file(keystoreArquivo)
                storePassword = keystoreSenha
                keyAlias = "bater-ponto"
                keyPassword = keystoreSenha
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (keystoreArquivo != null && keystoreSenha != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    // src/comum: código sem Android, usado também pela versão de PC (desktop/).
    sourceSets["main"].java.srcDirs("src/main/kotlin", "src/comum/kotlin")
    sourceSets["test"].java.srcDirs("src/test/kotlin")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
}
