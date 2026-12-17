import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Assinatura do APK de produção: lida de keystore.properties (local) ou de variáveis de ambiente (GitHub Actions).
val chaves = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun chave(nome: String, env: String): String? = chaves.getProperty(nome) ?: System.getenv(env)

// Repositório do GitHub onde o publicador envia o estoque (dono/nome).
// No GitHub Actions vem automaticamente; no Android Studio, defina estoque.repositorio em gradle.properties.
val repositorio: String = System.getenv("GITHUB_REPOSITORY")
    ?: (project.findProperty("estoque.repositorio") as String?) ?: ""

android {
    namespace = "br.com.inovacao.estoque"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.inovacao.estoque"
        minSdk = 26
        targetSdk = 35
        versionCode = 9
        versionName = "3.5.0"
        buildConfigField("String", "ESTOQUE_REPOSITORIO", "\"$repositorio\"")
        buildConfigField("String", "ESTOQUE_TAG", "\"dados\"")
    }

    signingConfigs {
        create("producao") {
            val arquivo = chave("storeFile", "ESTOQUE_KEYSTORE")
            if (arquivo != null) {
                storeFile = file(arquivo)
                storeType = if (arquivo.endsWith(".p12")) "pkcs12" else "jks"
                storePassword = chave("storePassword", "ESTOQUE_KEYSTORE_PASSWORD")
                keyAlias = chave("keyAlias", "ESTOQUE_KEY_ALIAS")
                keyPassword = chave("keyPassword", "ESTOQUE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val cfg = signingConfigs.getByName("producao")
            if (cfg.storeFile != null) signingConfig = cfg
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.security:security-crypto:1.0.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
