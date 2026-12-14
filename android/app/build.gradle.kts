plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "br.com.robyy2k.droidboost"
    compileSdk = 34

    defaultConfig {
        applicationId = "br.com.robyy2k.droidboost"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "1.4.1"
    }

    signingConfigs {
        // Assinatura de release estável: keystore própria fora do repositório,
        // injetada no CI via secrets (ANDROID_KEYSTORE_*). Sem as variáveis
        // (build local), cai para a chave de debug.
        create("release") {
            val ksPath = System.getenv("ANDROID_KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "droidboost"
                keyPassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            } else {
                storeFile = file(System.getProperty("user.home") + "/.android/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        aidl = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}

// v1.4.0: interface premium
