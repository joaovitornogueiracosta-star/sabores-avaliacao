plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "pt.saboresdavo.avaliacao"
    compileSdk = 36

    defaultConfig {
        applicationId = "pt.saboresdavo.avaliacao"
        minSdk = 26
        targetSdk = 36
        versionCode = (project.findProperty("vCode") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("vName") as String?) ?: "1.0"
    }

    // Chave de assinatura fixa (vem dos segredos do GitHub). Com a mesma chave, cada versão
    // nova instala por cima da anterior e os dados mantêm-se.
    val ksFile = System.getenv("KS_FILE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (ksFile != null) create("fixed") {
            storeFile = ksFile
            storePassword = System.getenv("KS_PASSWORD")
            keyAlias = "sda"
            keyPassword = System.getenv("KS_PASSWORD")
        }
    }

    buildTypes {
        debug {
            if (ksFile != null) signingConfig = signingConfigs.getByName("fixed")
        }
        release {
            isMinifyEnabled = false
            // Assina com a chave de debug para poder instalar já; troque por uma chave própria se publicar.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.webkit:webkit:1.14.0")
}
