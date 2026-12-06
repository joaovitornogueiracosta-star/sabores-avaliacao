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

    buildTypes {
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
